package io.github.crystalbound.city.life;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.plan.Canvas;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import io.github.crystalbound.story.StoryText;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;

/**
 * Who lives in the cities. The list comes from the plan, so it is the same in every world. Only those near a player are in the world at all,
 * and only those very near move. The others stay where the hour puts them, which costs nothing.
 */
public final class CityLife {
	/** People appear and disappear at this distance, and move within the smaller one. */
	private static final double SEEN = 88;
	private static final double GONE = 104;
	private static final double AWAKE = 52;
	/** Somebody who appears close to a player would look like magic. */
	private static final double CLOSE = 22;
	private static final int DAY = 24000;
	/** How many may appear at once, so that no tick is long. */
	private static final int AT_ONCE = 6;
	private static final int GROUP = 4;
	private static final int CHILDREN = 12;
	/** On the Overworld: until when somebody is dead, by city and number. */
	private static final AttachmentType<Map<String, Long>> DEAD = AttachmentRegistry.createPersistent(Crystalbound.id("city_dead"), Codec.unboundedMap(Codec.STRING, Codec.LONG));
	private static final String[] NAMES = {"Ada", "Alwin", "Berta", "Bram", "Clara", "Corin", "Dora", "Edda", "Elric", "Emmet", "Fenna", "Gerold", "Greta", "Hanno", "Hilda", "Ida", "Ivo", "Jorin", "Junia",
			"Kaspar", "Lena", "Linus", "Lore", "Magda", "Marek", "Mira", "Nils", "Nora", "Odette", "Osric", "Petra", "Quentin", "Ragna", "Runa", "Selma", "Sten", "Tilda", "Tomas", "Ulla", "Veit", "Wanda",
			"Wilm", "Yrsa", "Zita"};

	/** @param post where somebody works, or null for those who walk around */
	private record Resident(Job job, int skin, String name, BlockPos bed, BlockPos door, BlockPos post, float yaw, int group) {
	}

	/** Somewhere to go in the city: in front of a shop or a stall, and what there is to look at. */
	public record Errand(Job job, BlockPos front, BlockPos look) {
	}

	private static final class Town {
		private final CitySite site;
		/** Kept as long as somebody is here. */
		private final Canvas plan;
		private final List<Resident> residents = new ArrayList<>();
		private final List<BlockPos> walks = new ArrayList<>();
		private final List<BlockPos> busy;
		private final CityPerson[] here;
		private BlockPos captain;
		private final List<Errand> errands = new ArrayList<>();
		private final CityAnimals animals;
		private long lastHour = -1;
		private int strikes;
		private int lamp;

		private Town(CitySite site) {
			this.site = site;
			plan = Cities.plan(site.city());
			plan.walks.forEach(walk -> walks.add(site.at(walk)));
			Random random = new Random(site.city().ordinal() * 31L + 7);
			List<String> names = new ArrayList<>(List.of(NAMES));
			Collections.shuffle(names, random);
			int guards = 0;
			for (Canvas.Spot spot : plan.spots) {
				Job job = Job.parse(spot.what());
				if (job == null || job == Job.ARCHER) {
					continue;
				}
				if (job == Job.CAPTAIN) {
					captain = site.at(spot.pos());
				}
				guards += job == Job.CAPTAIN || job == Job.GUARD ? 1 : 0;
				residents.add(new Resident(job, random.nextInt(8), names.get(residents.size() % names.size()), null, null, site.at(spot.pos()), spot.yaw(), -1));
			}
			// The archers nearest to the gate.
			BlockPos gate = captain == null ? site.center() : captain;
			List<Canvas.Spot> archers = new ArrayList<>(plan.spots.stream().filter(spot -> spot.what().equals("archer")).toList());
			archers.sort(java.util.Comparator.comparingDouble(spot -> site.at(spot.pos()).distSqr(gate)));
			for (int i = 0; i < Math.min(archers.size(), site.city().guards / 4); i++) {
				residents.add(new Resident(Job.ARCHER, random.nextInt(8), names.get(residents.size() % names.size()), null, null, site.at(archers.get(i).pos()), archers.get(i).yaw(), -1));
				guards++;
			}
			for (int i = 0; guards < site.city().guards; i++, guards++) {
				residents.add(new Resident(Job.GUARD, random.nextInt(8), names.get(residents.size() % names.size()), null, null, null, 0, i / GROUP));
			}
			List<Canvas.Home> homes = new ArrayList<>(plan.homes);
			Collections.shuffle(homes, random);
			// Two of three live around the market, so that it is busy in a wide city as well. No bed is taken twice while there are others.
			BlockPos stage = stage(plan);
			List<Canvas.Home> close = homes.stream().filter(home -> home.door().closerThan(stage, 60)).limit(site.city().citizens * 2L / 3).toList();
			homes.removeAll(close);
			homes.addAll(0, close);
			for (int i = 0; i < site.city().citizens; i++) {
				Canvas.Home home = homes.get(i % homes.size());
				residents.add(new Resident(Job.CITIZEN, random.nextInt(8), names.get(random.nextInt(names.size())), site.at(home.bed()), site.at(home.door()), null, 0, -1));
			}
			BlockPos crowd = crowd(plan, stage);
			crowd = crowd == null ? stage.south(4) : crowd;
			residents.add(new Resident(Job.BARD, random.nextInt(8), names.get(residents.size() % names.size()), null, null, site.at(stage), (float) Math.toDegrees(Math.atan2(stage.getX() - crowd.getX(), crowd.getZ() - stage.getZ())), -1));
			for (int i = 0; i < CHILDREN; i++) {
				Canvas.Home home = homes.get((site.city().citizens + i) % homes.size());
				residents.add(new Resident(Job.CHILD, random.nextInt(8), names.get(random.nextInt(names.size())), site.at(home.bed()), site.at(home.door()), null, 0, -1));
			}
			for (Canvas.Spot spot : plan.spots) {
				Job job = Job.parse(spot.what());
				if (job == null || job.fights() || job == Job.CAPTAIN || job == Job.EXAMINER) {
					continue;
				}
				BlockPos front = plan.places.get(spot.what());
				if (job == Job.STALL) {
					net.minecraft.world.phys.Vec3 way = net.minecraft.world.phys.Vec3.directionFromRotation(0, spot.yaw()).scale(3);
					front = spot.pos().offset((int) Math.round(way.x), 0, (int) Math.round(way.z));
				}
				if (front != null && front.closerThan(spot.pos(), 24)) {
					errands.add(new Errand(job, site.at(front), site.at(spot.pos())));
				}
			}
			errands.add(new Errand(Job.BARD, site.at(crowd), site.at(stage)));
			busy = walks.stream().filter(walk -> walk.closerThan(site.at(stage), 55)).toList();
			animals = new CityAnimals(site.city(), walks, site.at(stage));
			here = new CityPerson[residents.size()];
		}

		/** Where the bard plays: on the market, or on the widest place near the inn. */
		private static BlockPos stage(Canvas plan) {
			List<BlockPos> stalls = plan.spots.stream().filter(spot -> spot.what().equals("stall")).map(Canvas.Spot::pos).toList();
			BlockPos inn = plan.places.getOrDefault("inn", BlockPos.ZERO);
			double x = stalls.stream().mapToInt(BlockPos::getX).average().orElse(inn.getX());
			double z = stalls.stream().mapToInt(BlockPos::getZ).average().orElse(inn.getZ());
			return plan.walks.stream().filter(walk -> isOpen(plan, walk) && crowd(plan, walk) != null && stalls.stream().noneMatch(stall -> stall.closerThan(walk, 4)) && !walk.closerThan(inn, 3))
					.min(java.util.Comparator.comparingDouble(walk -> Math.hypot(walk.getX() - x, walk.getZ() - z) - room(plan, walk) * (stalls.isEmpty() ? 0.35 : 0.1))).orElse(inn);
		}

		/** The place with the most room from which the bard can be seen, or null. */
		private static BlockPos crowd(Canvas plan, BlockPos stage) {
			BlockPos best = null;
			int most = 0;
			for (int[] way : new int[][] {{5, 0}, {-5, 0}, {0, 5}, {0, -5}, {4, 4}, {4, -4}, {-4, 4}, {-4, -4}}) {
				BlockPos at = stage.offset(way[0], 0, way[1]);
				if (sees(plan, at, stage) && room(plan, at) > most) {
					most = room(plan, at);
					best = at;
				}
			}
			return best;
		}

		/** Level street without anything on it all the way between two places. */
		private static boolean sees(Canvas plan, BlockPos from, BlockPos to) {
			for (int i = 0; i <= 10; i++) {
				int x = (int) Math.round(from.getX() + (to.getX() - from.getX()) * i / 10.0);
				int z = (int) Math.round(from.getZ() + (to.getZ() - from.getZ()) * i / 10.0);
				if (plan.use(x, z) != Canvas.STREET || plan.ground(x, z) + 1 != to.getY() || !plan.isFree(x, to.getY(), z) || !plan.isFree(x, to.getY() + 1, z)) {
					return false;
				}
			}
			return true;
		}

		/** Nothing but level street right around a place. */
		private static boolean isOpen(Canvas plan, BlockPos at) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					if (plan.use(at.getX() + x, at.getZ() + z) != Canvas.STREET || plan.ground(at.getX() + x, at.getZ() + z) != plan.ground(at.getX(), at.getZ())) {
						return false;
					}
				}
			}
			return Math.abs(plan.ground(at.getX(), at.getZ()) + 1 - at.getY()) < 2;
		}

		/** How much street there is around a place. */
		private static int room(Canvas plan, BlockPos at) {
			int room = 0;
			for (int x = -9; x <= 9; x++) {
				for (int z = -9; z <= 9; z++) {
					room += plan.use(at.getX() + x, at.getZ() + z) == Canvas.STREET ? 1 : 0;
				}
			}
			return room;
		}

		/** Where somebody is right now while nobody looks. Citizens change their place a few times a day. */
		private BlockPos place(int number, long time) {
			Resident who = residents.get(number);
			if (who.post != null) {
				return who.post;
			}
			boolean night = asleep(who.job, number, time);
			if (night && who.bed != null) {
				return who.bed;
			}
			int seed = who.group >= 0 ? 1000 + who.group : who.job == Job.CHILD ? 2000 + number / 3 : number;
			// Three of five spend the day around the market, the others and the patrols are anywhere.
			List<BlockPos> where = who.group < 0 && seed % 5 < 3 && !busy.isEmpty() ? busy : walks;
			return where.get(new Random(seed * 7919L + time / 3000 * 104729L).nextInt(where.size()));
		}
	}

	private static final int AWAY = 1200;

	private record Visit(City city, long when) {
	}

	private static final Map<java.util.UUID, Visit> VISITS = new HashMap<>();
	private static final Map<City, Town> TOWNS = new EnumMap<>(City.class);

	private CityLife() {
	}

	public static void register() {
		CityPeace.register();
		CityAnimals.register();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TOWNS.clear();
			VISITS.clear();
			Statues.forget();
			Crime.forget();
			CityPeace.forget();
			CityAnimals.forget();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel level = server.overworld();
			int now = server.getTickCount();
			if (now % 10 == 3) {
				for (CitySite site : Cities.sites(level)) {
					tick(level, site);
				}
			}
			if (now % 20 == 11) {
				server.getPlayerList().getPlayers().forEach(player -> {
					Crime.tick(player);
					greet(player);
					CityPeace.tick(player);
				});
			}
		});
	}

	/** The name of the city when somebody comes in, unless they have only been outside for a moment. */
	private static void greet(ServerPlayer player) {
		CitySite site = Cities.at(player.level(), player.blockPosition());
		long now = player.level().getGameTime();
		if (site == null) {
			return;
		}
		Visit last = VISITS.put(player.getUUID(), new Visit(site.city(), now));
		if (last == null || last.city != site.city() || now - last.when > AWAY) {
			StoryText.show(List.of(player), StoryText.Kind.PLACE, site.city().color, Component.translatable("city.crystalbound." + site.city().id), Component.translatable("city.crystalbound." + site.city().id + ".entry"));
		}
	}

	private static void tick(ServerLevel level, CitySite site) {
		List<ServerPlayer> near = level.players().stream().filter(player -> !player.isRemoved() && site.distance(player.getX(), player.getZ()) < CitySite.WALLS + GONE).toList();
		Town town = TOWNS.get(site.city());
		if (near.isEmpty()) {
			if (town != null) {
				for (CityPerson person : town.here) {
					if (person != null) {
						person.discard();
					}
				}
				town.animals.leave();
				TOWNS.remove(site.city());
			}
			return;
		}
		if (town == null) {
			if (Cities.planned(site.city()) == null) {
				// It is being drawn beside the game.
				return;
			}
			town = new Town(site);
			TOWNS.put(site.city(), town);
		}
		Statues.tick(level, site, town.plan, near);
		town.animals.tick(level, near);
		ring(level, town);
		shine(level, town, near);
		Map<String, Long> dead = level.getAttachedOrElse(DEAD, Map.of());
		int born = 0;
		for (int i = 0; i < town.here.length; i++) {
			CityPerson person = town.here[i];
			if (person != null && !person.isRemoved() && person.isAlive()) {
				double far = nearest(near, person.getX(), person.getY(), person.getZ());
				boolean lost = far > AWAKE && person.getTarget() == null && person.bed != null && !person.isSleeping() && asleep(person.job(), i, level.getOverworldClockTime()) && person.bed.distToCenterSqr(person.position()) > 9;
				if (far > GONE || lost) {
					// Whoever is too far away to walk home is there already.
					person.discard();
					town.here[i] = null;
				} else {
					person.setNoAi(far > AWAKE && person.getTarget() == null);
				}
				continue;
			}
			if (person != null && !person.isRemoved()) {
				continue;
			}
			town.here[i] = null;
			if (born >= AT_ONCE || dead.getOrDefault(key(site.city(), i), 0L) > level.getGameTime()) {
				continue;
			}
			BlockPos place = town.place(i, level.getOverworldClockTime());
			double far = nearest(near, place.getX(), place.getY(), place.getZ());
			boolean settled = town.residents.get(i).post != null || person == null && level.getServer().getTickCount() % 40 == 3;
			if (far < SEEN && (far > CLOSE || settled) && level.isPositionEntityTicking(place)) {
				town.here[i] = appear(level, town, i, place);
				born++;
			}
		}
	}

	static double nearest(List<ServerPlayer> players, double x, double y, double z) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer player : players) {
			best = Math.min(best, Math.sqrt(player.distanceToSqr(x, y, z)));
		}
		return best;
	}

	/** Whether somebody lies in bed at this hour. Every fourth stays up long, so the streets are never empty in the evening. */
	static boolean asleep(Job job, int number, long time) {
		long hour = time % DAY;
		return hour > (job == Job.CHILD ? 12200 : number % 4 == 0 ? 17500 : 13200) && hour < 23000 + number % 7 * 100;
	}

	/** No street stays dark. Looks at a few places in every round and adds what the lamps do not reach, in cities of older worlds as well. */
	private static void shine(ServerLevel level, Town town, List<ServerPlayer> near) {
		for (int i = 0; i < 12; i++) {
			BlockPos at = town.walks.get(town.lamp = (town.lamp + 1) % town.walks.size()).above(2);
			if (nearest(near, at.getX(), at.getY(), at.getZ()) < SEEN && level.isPositionEntityTicking(at) && level.getBlockState(at).isAir()
					&& level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at) < 7) {
				level.setBlock(at, net.minecraft.world.level.block.Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 10), 2);
			}
		}
	}

	/** The bell of the city: in the morning, at noon and when the evening begins. */
	private static void ring(ServerLevel level, Town town) {
		long hour = level.getOverworldClockTime() / 6000;
		if (town.lastHour != hour) {
			town.strikes = town.lastHour >= 0 && hour % 4 != 3 && hour - town.lastHour == 1 ? 3 : 0;
			town.lastHour = hour;
		}
		if (town.strikes > 0 && level.getServer().getTickCount() % 40 == 3) {
			town.strikes--;
			BlockPos bell = town.plan.places.getOrDefault("bell", town.plan.places.getOrDefault("hall", BlockPos.ZERO));
			level.playSound(null, town.site.at(bell), net.minecraft.sounds.SoundEvents.BELL_BLOCK, net.minecraft.sounds.SoundSource.AMBIENT, 9, 0.7F);
		}
	}

	private static CityPerson appear(ServerLevel level, Town town, int number, BlockPos place) {
		Resident who = town.residents.get(number);
		CityPerson person = (who.job.fights() || who.job == Job.CAPTAIN ? CityEntities.GUARD : CityEntities.PERSON).create(level, EntitySpawnReason.STRUCTURE);
		if (person == null) {
			return null;
		}
		person.number = number;
		person.bed = who.bed;
		person.door = who.door;
		person.post = who.post;
		person.set(town.site.city(), who.job, who.skin);
		person.setCustomName(who.job == Job.CITIZEN || who.job == Job.CHILD ? Component.literal(who.name) : Component.translatable("entity.crystalbound.city_person.named", who.name,
				Component.translatable("entity.crystalbound.city_person." + who.job.id())));
		double beside = who.group >= 0 ? (number % GROUP - 1.5) * 0.8 : 0;
		person.snapTo(place.getX() + 0.5 + beside, place.getY() + (place == who.bed ? 0.6 : 0), place.getZ() + 0.5, who.post != null ? who.yaw : level.getRandom().nextInt(360), 0);
		person.setYHeadRot(person.getYRot());
		person.setYBodyRot(person.getYRot());
		if (person instanceof CityGuard guard) {
			guard.arm();
			if (who.group >= 0) {
				for (int i = 0; i < number; i++) {
					if (town.residents.get(i).group == who.group && town.here[i] instanceof CityGuard first && first.leader == null && first.isAlive()) {
						guard.leader = first;
						break;
					}
				}
			}
		}
		person.dress();
		level.addFreshEntity(person);
		return person;
	}

	/** Somebody of a village: whoever works there, or one of the watch of its city who helps during a raid. */
	public static CityPerson appear(ServerLevel level, City city, long hamlet, Job job, BlockPos place, float yaw) {
		CityPerson person = (job.fights() ? CityEntities.GUARD : CityEntities.PERSON).create(level, EntitySpawnReason.STRUCTURE);
		int hash = (int) (hamlet * 31 + job.ordinal() * 7919L + place.hashCode()) >>> 4;
		person.hamlet = hamlet;
		person.post = place;
		person.yaw = yaw;
		person.set(city, job, hash & 7);
		person.setCustomName(Component.translatable("entity.crystalbound.city_person.named", NAMES[hash % NAMES.length], Component.translatable("entity.crystalbound.city_person." + job.id())));
		person.snapTo(place.getX() + 0.5, place.getY(), place.getZ() + 0.5, yaw, 0);
		person.setYHeadRot(yaw);
		person.setYBodyRot(yaw);
		if (person instanceof CityGuard guard) {
			guard.arm();
		}
		level.addFreshEntity(person);
		return person;
	}

	// ---- for the people themselves ----
	/** How many of the residents before somebody have the same work. */
	static int among(CityPerson person) {
		Town town = TOWNS.get(person.city());
		return town == null || person.number < 0 ? 0 : (int) town.residents.subList(0, person.number).stream().filter(who -> who.job == person.job()).count();
	}

	private static String key(City city, int number) {
		return city.id + ":" + number;
	}

	/** Somebody comes back after one day of Minecraft. */
	static void died(ServerLevel level, CityPerson person) {
		if (person.number < 0) {
			return;
		}
		Map<String, Long> dead = new HashMap<>(level.getAttachedOrElse(DEAD, Map.of()));
		dead.values().removeIf(until -> until <= level.getGameTime());
		dead.put(key(person.city(), person.number), level.getGameTime() + DAY);
		level.setAttached(DEAD, Map.copyOf(dead));
	}

	/** A place on the streets not too far from somebody, or null. */
	static BlockPos walk(CityPerson person, double reach) {
		Town town = TOWNS.get(person.city());
		if (town == null) {
			return null;
		}
		for (int i = 0; i < 12; i++) {
			BlockPos walk = town.walks.get(person.getRandom().nextInt(town.walks.size()));
			double far = Math.sqrt(walk.distToCenterSqr(person.position()));
			if (far < reach && far > 6) {
				return walk;
			}
		}
		return null;
	}

	/** Some place where there is something to see, or null. In the evening many go to the inn or listen to the bard. */
	static Errand errand(CityPerson person, double reach) {
		Town town = TOWNS.get(person.city());
		if (town == null) {
			return null;
		}
		long hour = person.level().getOverworldClockTime() % DAY;
		boolean evening = hour > 10500 && hour < 18000;
		List<Errand> near = town.errands.stream().filter(errand -> errand.front.closerToCenterThan(person.position(), reach) && (!evening || errand.job == Job.INN || errand.job == Job.BARD || errand.job == Job.BAKERY)).toList();
		return near.isEmpty() ? null : near.get(person.getRandom().nextInt(near.size()));
	}

	/** The watch takes care of a monster within the walls: up to three of those who are near, or a patrol from around the corner. */
	static void defend(ServerLevel level, City city, net.minecraft.world.entity.Mob monster) {
		Town town = TOWNS.get(city);
		if (town == null) {
			return;
		}
		List<CityGuard> near = new ArrayList<>();
		for (CityPerson person : town.here) {
			if (person instanceof CityGuard guard && guard.isAlive() && !guard.isRemoved() && guard.job() != Job.CAPTAIN && guard.distanceTo(monster) < CityGuard.ALARM) {
				near.add(guard);
			}
		}
		if (near.stream().filter(guard -> guard.getTarget() == monster).count() >= 3) {
			return;
		}
		if (near.stream().noneMatch(guard -> guard.job() == Job.GUARD && guard.distanceTo(monster) < 36)) {
			call(level, town, monster, 36);
		}
		near.sort(java.util.Comparator.comparingDouble(guard -> guard.distanceToSqr(monster)));
		int sent = 0;
		for (CityGuard guard : near) {
			if (guard.getTarget() == null && sent++ < 3) {
				guard.setNoAi(false);
				guard.setTarget(monster);
			}
		}
	}

	/** Where people go, for tests. The last one is the bard. */
	public static List<Errand> errands(City city) {
		Town town = TOWNS.get(city);
		return town == null ? List.of() : town.errands;
	}

	/** How many animals are in a city right now, for tests. */
	public static int animals(City city) {
		Town town = TOWNS.get(city);
		return town == null ? 0 : town.animals.count();
	}

	static float yaw(CityPerson person) {
		if (person.hamlet != 0) {
			return person.yaw;
		}
		Town town = TOWNS.get(person.city());
		return town == null || person.number < 0 ? person.getYRot() : Mth.wrapDegrees(town.residents.get(person.number).yaw);
	}

	/** Where the fines are paid. */
	static BlockPos captain(City city) {
		Town town = TOWNS.get(city);
		return town == null ? null : town.captain;
	}

	/** Everybody of the watch who is near takes up the chase at once. */
	static void alarm(ServerLevel level, City city, ServerPlayer criminal) {
		Town town = TOWNS.get(city);
		if (town == null) {
			return;
		}
		call(level, town, criminal, CityGuard.ALARM);
		for (CityPerson person : town.here) {
			if (person instanceof CityGuard guard && guard.isAlive() && guard.distanceTo(criminal) <= CityGuard.ALARM && guard.job() != Job.CAPTAIN && Crime.hunts(criminal, guard)) {
				guard.setNoAi(false);
				guard.setTarget(criminal);
			}
		}
	}

	/** Brings a patrol that is far away or nowhere to a corner close to somebody. */
	private static void call(ServerLevel level, Town town, net.minecraft.world.entity.LivingEntity who, double beyond) {
		// Patrols that are only a thought so far come around the next corner.
		int called = 0;
		for (int i = 0; i < town.here.length && called < GROUP; i++) {
			Resident guard = town.residents.get(i);
			if (guard.group >= 0 && (town.here[i] == null || town.here[i].distanceTo(who) > beyond) && level.getAttachedOrElse(DEAD, Map.of()).getOrDefault(key(town.site.city(), i), 0L) <= level.getGameTime()) {
				BlockPos corner = null;
				for (BlockPos walk : town.walks) {
					double far = Math.sqrt(walk.distToCenterSqr(who.position()));
					if (far > 18 && far < 44 && (corner == null || walk.distToCenterSqr(who.position()) < corner.distToCenterSqr(who.position()))) {
						corner = walk;
					}
				}
				if (corner != null && level.isPositionEntityTicking(corner)) {
					if (town.here[i] != null) {
						town.here[i].discard();
					}
					town.here[i] = appear(level, town, i, corner);
					called++;
				}
			}
		}
	}
}
