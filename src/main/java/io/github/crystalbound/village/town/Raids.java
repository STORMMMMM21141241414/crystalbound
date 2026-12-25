package io.github.crystalbound.village.town;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.PlaceLevel;
import io.github.crystalbound.Progression;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.life.CityGuard;
import io.github.crystalbound.city.life.CityLife;
import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.city.life.Job;
import io.github.crystalbound.cult.Camps;
import io.github.crystalbound.cult.Cultist;
import io.github.crystalbound.story.StoryText;
import io.github.crystalbound.village.Townsman;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.AABB;

/** At night the cult of the cosmos comes to a village: first the small ones, then archers, then a Brute. */
public final class Raids {
	public static final int LEVEL = 15;
	/** Only while a player is this near. */
	private static final int NEAR = 96;
	/** Once in so many nights at most. */
	private static final int NIGHTS = 5;
	private static final int DAY = 24000;
	private static final int WAVES = 3;
	private static final int PAUSE = 100;
	/** Whoever has lost the way to the houses for so long is brought near. */
	private static final int LOST = 600;
	private static final int ALONE = 600;
	private static final int LONGEST = 18000;
	private static final int GUARDS = 6;
	private static final int COLOR = 0x9A4FC0;

	private static final class Raid {
		private final long key;
		private final BlockPos center;
		private final ServerBossEvent bar;
		private final List<Cultist> wave = new ArrayList<>();
		private final List<CityPerson> guards = new ArrayList<>();
		private int number;
		private int size = 1;
		private int ticks;
		private int next = PAUSE;
		private int since;
		private int alone;

		private Raid(ServerLevel level, Hamlet hamlet) {
			key = hamlet.key();
			center = hamlet.center();
			bar = new ServerBossEvent(Mth.createInsecureUUID(level.getRandom()), Component.translatable("hud.crystalbound.raid", hamlet.name()), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_6);
		}
	}

	private static final Map<Long, Raid> RUNNING = new HashMap<>();
	/** The last night in which a village was thought of, so that the dice roll once. */
	private static final Map<Long, Long> ROLLED = new HashMap<>();

	private Raids() {
	}

	static void forget() {
		RUNNING.clear();
		ROLLED.clear();
	}

	public static boolean isRunning(Hamlet hamlet) {
		return RUNNING.containsKey(hamlet.key());
	}

	static boolean isNear(ServerLevel level, BlockPos pos) {
		return RUNNING.values().stream().anyMatch(raid -> raid.center.closerThan(pos, 160));
	}

	private static List<ServerPlayer> players(ServerLevel level, BlockPos center) {
		return level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && Math.hypot(player.getX() - center.getX(), player.getZ() - center.getZ()) < NEAR).toList();
	}

	static void tick(ServerLevel level) {
		if (level.getServer().getTickCount() % 100 == 31) {
			long time = level.getOverworldClockTime() % DAY;
			if (time > 13500 && time < 20000 && level.getDifficulty() != Difficulty.PEACEFUL) {
				roll(level);
			}
		}
		if (!RUNNING.isEmpty() && level.getServer().getTickCount() % 10 == 1) {
			List.copyOf(RUNNING.values()).forEach(raid -> step(level, raid));
		}
	}

	private static void roll(ServerLevel level) {
		long night = Growth.day(level);
		for (Hamlet hamlet : Hamlets.all(level)) {
			if (isRunning(hamlet) || ROLLED.getOrDefault(hamlet.key(), -1L) == night || hamlet.state().raided() >= 0 && night - hamlet.state().raided() < NIGHTS
					|| players(level, hamlet.center()).stream().noneMatch(player -> Progression.get(player).level() >= LEVEL)) {
				continue;
			}
			ROLLED.put(hamlet.key(), night);
			if (new Random(hamlet.key() * 31 + night * 7919).nextInt(3) == 0) {
				start(level, hamlet);
			}
		}
	}

	/** Also used by the tests. */
	public static void start(ServerLevel level, Hamlet hamlet) {
		if (isRunning(hamlet)) {
			return;
		}
		Hamlets.save(level, hamlet.raided(Growth.day(level)));
		Raid raid = new Raid(level, hamlet);
		RUNNING.put(hamlet.key(), raid);
		ring(level, hamlet);
		StoryText.show(players(level, raid.center), StoryText.Kind.PLACE, COLOR, Component.translatable("message.crystalbound.raid"), Component.translatable("message.crystalbound.raid.text", hamlet.name()));
		if (hamlet.stage() == Stage.TOWN) {
			City city = hamlet.city();
			for (int i = 0; i < GUARDS; i++) {
				double angle = Math.PI * 2 * i / GUARDS;
				BlockPos at = floor(level, raid.center.offset((int) (Math.cos(angle) * 9), 0, (int) (Math.sin(angle) * 9)));
				raid.guards.add(CityLife.appear(level, city, hamlet.key(), Job.GUARD, at, (float) Math.toDegrees(angle) - 90));
			}
		}
	}

	private static void ring(ServerLevel level, Hamlet hamlet) {
		Hamlet.Post tower = hamlet.post("bell");
		BlockPos at = tower != null ? tower.pos() : hamlet.center();
		if (level.getBlockState(at).getBlock() instanceof BellBlock bell) {
			bell.attemptToRing(level, at, null);
		}
		level.playSound(null, at, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 6, 0.8F);
	}

	private static BlockPos floor(ServerLevel level, BlockPos pos) {
		return new BlockPos(pos.getX(), level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()), pos.getZ());
	}

	private static void step(ServerLevel level, Raid raid) {
		Hamlet hamlet = Hamlets.byKey(level, raid.key);
		List<ServerPlayer> players = players(level, raid.center);
		raid.ticks += 10;
		raid.since += 10;
		raid.alone = players.isEmpty() ? raid.alone + 10 : 0;
		if (hamlet == null || raid.alone > ALONE || raid.ticks > LONGEST) {
			end(level, raid, hamlet, false);
			return;
		}
		List.copyOf(raid.bar.getPlayers()).stream().filter(player -> !players.contains(player)).forEach(raid.bar::removePlayer);
		players.forEach(raid.bar::addPlayer);
		if (raid.ticks <= 200 && raid.ticks % 40 == 0) {
			ring(level, hamlet);
		}
		if (raid.ticks % 200 == 10) {
			// They stay in their houses.
			level.getEntitiesOfClass(Villager.class, AABB.ofSize(raid.center.getCenter(), 220, 80, 220)).forEach(villager -> villager.getBrain().setMemory(MemoryModuleType.HEARD_BELL_TIME, level.getGameTime()));
		}
		raid.wave.removeIf(cultist -> !cultist.isAlive() || cultist.isRemoved());
		raid.bar.setProgress(Math.clamp((WAVES - raid.number + (float) raid.wave.size() / raid.size) / WAVES, 0, 1));
		if (raid.wave.isEmpty()) {
			raid.next -= 10;
			if (raid.next <= 0) {
				if (raid.number == WAVES) {
					end(level, raid, hamlet, true);
				} else if (!players.isEmpty()) {
					wave(level, raid, hamlet, players);
				}
			}
			return;
		}
		raid.next = PAUSE;
		for (Cultist cultist : raid.wave) {
			lead(level, raid, cultist);
		}
	}

	/** Out of the dark in front of a gate, or beside the houses. */
	private static void wave(ServerLevel level, Raid raid, Hamlet hamlet, List<ServerPlayer> players) {
		raid.number++;
		raid.since = 0;
		int strongest = players.stream().mapToInt(player -> Progression.get(player).level()).max().orElse(LEVEL);
		int around = Math.max(PlaceLevel.at(level, raid.center), strongest - 2);
		List<Hamlet.Post> gates = hamlet.state().posts().stream().filter(post -> post.what().equals("gate")).toList();
		BlockPos from;
		if (!gates.isEmpty()) {
			from = gates.get(level.getRandom().nextInt(gates.size())).pos();
		} else {
			BlockPos city = Cities.nearest(raid.center).center();
			double angle = Math.atan2(city.getZ() - raid.center.getZ(), city.getX() - raid.center.getX()) + raid.number * 2.1;
			from = raid.center.offset((int) (Math.cos(angle) * 44), 0, (int) (Math.sin(angle) * 44));
		}
		List<EntityType<Cultist>> kinds = switch (raid.number) {
			case 1 -> List.of(ModEntities.CULTIST, ModEntities.CULTIST, ModEntities.CULTIST, ModEntities.CULTIST, ModEntities.CULTIST);
			case 2 -> List.of(ModEntities.CULT_ARCHER, ModEntities.CULT_ARCHER, ModEntities.CULT_ARCHER, ModEntities.CULT_ARCHER, ModEntities.CULTIST);
			default -> List.of(ModEntities.CULT_BRUTE, ModEntities.CULTIST, ModEntities.CULTIST, ModEntities.CULT_ARCHER);
		};
		for (int i = 0; i < kinds.size(); i++) {
			boolean chief = kinds.get(i) == ModEntities.CULT_BRUTE;
			Cultist cultist = Camps.guard(level, kinds.get(i), floor(level, from.offset(i % 3 * 2 - 2, 0, i / 3 * 2)), raid.number == 1 ? around - 2 : around, chief ? Cultist.Rank.LEADER : Cultist.Rank.MEMBER, 70);
			cultist.guard(raid.center, 90);
			raid.wave.add(cultist);
		}
		raid.size = raid.wave.size();
		players.forEach(player -> player.sendOverlayMessage(Component.translatable("message.crystalbound.raid.wave", raid.number, WAVES)));
		level.playSound(null, raid.center, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 20, 0.8F);
	}

	/** To the houses, or to whoever stands in the way. */
	private static void lead(ServerLevel level, Raid raid, Cultist cultist) {
		if (raid.since > LOST && raid.since % 200 == 0) {
			cultist.addEffect(new MobEffectInstance(MobEffects.GLOWING, 220, 0, false, false));
		}
		LivingEntity target = cultist.getTarget();
		if (target != null && target.isAlive() && cultist.distanceTo(target) < 40) {
			return;
		}
		LivingEntity found = null;
		for (LivingEntity each : level.getEntitiesOfClass(LivingEntity.class, cultist.getBoundingBox().inflate(24, 10, 24), Raids::fights)) {
			if (found == null || cultist.distanceToSqr(each) < cultist.distanceToSqr(found)) {
				found = each;
			}
		}
		if (found != null) {
			cultist.setTarget(found);
			return;
		}
		double dx = raid.center.getX() - cultist.getX();
		double dz = raid.center.getZ() - cultist.getZ();
		double far = Math.hypot(dx, dz);
		if (far < 8) {
			return;
		}
		if (raid.since > LOST && raid.since % LOST == 0 && far > 24) {
			BlockPos near = floor(level, raid.center.offset((int) (-dx / far * 18), 0, (int) (-dz / far * 18)));
			cultist.teleportTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5);
		} else if (cultist.getNavigation().isDone()) {
			double step = Math.min(18, far);
			BlockPos way = floor(level, BlockPos.containing(cultist.getX() + dx / far * step, 0, cultist.getZ() + dz / far * step));
			cultist.getNavigation().moveTo(way.getX() + 0.5, way.getY(), way.getZ() + 0.5, 1);
		}
	}

	private static boolean fights(LivingEntity who) {
		return who.isAlive() && (who instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator() || who instanceof Townsman man && man.role() == Townsman.Role.GUARD || who instanceof CityGuard);
	}

	private static void end(ServerLevel level, Raid raid, Hamlet hamlet, boolean saved) {
		RUNNING.remove(raid.key);
		raid.bar.removeAllPlayers();
		raid.wave.forEach(Cultist::discard);
		raid.guards.forEach(CityPerson::discard);
		if (hamlet == null) {
			return;
		}
		long until = level.getGameTime() + DAY;
		Hamlets.save(level, saved ? hamlet.after(0, until) : hamlet.after(until, 0));
		if (saved) {
			Hamlets.finished(level, raid.key);
		}
		Component news = Component.translatable(saved ? "message.crystalbound.raid.saved" : "message.crystalbound.raid.lost", hamlet.name());
		level.players().forEach(player -> player.sendSystemMessage(news));
		List<ServerPlayer> here = players(level, raid.center);
		if (saved) {
			StoryText.show(here, StoryText.Kind.PLACE, 0xF0C860, Component.translatable("message.crystalbound.raid.won"), Component.translatable("message.crystalbound.raid.won.text", Hamlet.SALE));
			here.forEach(player -> level.playSound(null, player, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1, 1));
		}
	}
}
