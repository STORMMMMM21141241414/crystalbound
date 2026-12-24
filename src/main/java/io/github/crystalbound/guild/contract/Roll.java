package io.github.crystalbound.guild.contract;

import io.github.crystalbound.PlaceLevel;
import io.github.crystalbound.Progression;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.core.Quest;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.guild.contract.Contract.Kind;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.village.town.Hamlet;
import io.github.crystalbound.village.town.Hamlets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;

/** Writes the six contracts of a board for one player and one day. Asked again on the same day it writes the same ones. */
final class Roll {
	static final int CARDS = 6;
	/** A contract is at most this much harder or easier than its hunter. */
	private static final int SPREAD = 5;
	private static final int TRIES = 90;
	private static final double BOUNTY = 0.1;
	private static final String[] FIRST = {"Old", "Red", "Blind", "Silent", "Grim", "Broken", "Hungry", "Pale", "Black", "Mad"};
	private static final String[] LAST = {"Fang", "Horn", "Claw", "Shade", "Maw", "Thorn", "Hide", "Ember", "Howl", "Scar"};
	/** What a fight must be like. */
	static final List<String> CONDITIONS = List.of("no_shield", "no_ability", "quick", "steady");
	/** What nobody expects of an Alpha. */
	static final List<String> QUIRKS = List.of("swift", "leech", "thorns", "brood", "stone");

	private final ServerLevel level;
	private final ServerPlayer player;
	private final Random random;
	private final BlockPos board;
	private final String day;
	private final int own;

	private Roll(ServerPlayer player, BlockPos board, long seed, String day) {
		this.level = player.level().getServer().overworld();
		this.player = player;
		this.board = board;
		this.day = day;
		random = new Random(seed);
		own = Progression.get(player).level();
	}

	static List<Contract> of(ServerPlayer player, City city, Hamlet hamlet, int number) {
		long today = Guild.today(player);
		String place = city != null ? city.id : Long.toString(hamlet.key(), 36) + (number > 0 ? "b" : "");
		String day = today + "/" + place + "/" + player.getUUID().toString().substring(0, 8);
		Roll roll = new Roll(player, city != null ? Cities.site(city).center() : hamlet.center(), day.hashCode() * 0x9E3779B97F4A7C15L, day);
		List<Kind> kinds = new ArrayList<>(city == null ? List.of(Kind.HUNT, Kind.HUNT, Kind.SUPPLY, Kind.SUPPLY, Kind.SURVEY, Kind.ESCORT) : switch (city) {
			case CAIRNHOLD -> List.of(Kind.SUPPLY, Kind.SUPPLY, Kind.HUNT, Kind.HUNT, Kind.ESCORT, Kind.CULT);
			case THORNWALL -> List.of(Kind.HUNT, Kind.HUNT, Kind.CULT, Kind.ALPHA, Kind.ALPHA, Kind.BOSS);
			case BELLMERE -> List.of(Kind.SURVEY, Kind.SURVEY, Kind.SURVEY, Kind.SUPPLY, Kind.HUNT, Kind.ESCORT);
		});
		List<Contract> cards = new ArrayList<>();
		for (int i = 0; i < CARDS; i++) {
			boolean bounty = city != null && roll.random.nextDouble() < BOUNTY;
			cards.add(roll.write(bounty ? Kind.ALPHA : kinds.get(i), bounty, city, hamlet, i));
		}
		return cards;
	}

	private Contract write(Kind kind, boolean bounty, City city, Hamlet hamlet, int number) {
		String id = day + "/" + number;
		long here = hamlet == null ? 0 : hamlet.key();
		return switch (kind) {
			case HUNT -> {
				Spot spot = find(biome -> !Alphas.kinds(biome.value(), false).isEmpty());
				List<EntityType<?>> kinds = Alphas.kinds(spot.biome.value(), false);
				yield new Contract(id, kind, spot.level, BuiltInRegistries.ENTITY_TYPE.getKey(kinds.get(random.nextInt(kinds.size()))).getPath(), "", Contract.HUNTED, 0, Optional.of(spot.pos), here, false);
			}
			case SUPPLY -> {
				String part = Quest.MATERIALS.get(random.nextInt(Quest.MATERIALS.size()));
				// The smiths of Cairnhold need parts themselves, and without a village far and wide a city takes them.
				Hamlet goal = hamlet != null ? hamlet : city == City.CAIRNHOLD && number == 0 ? null : village();
				yield goal != null ? new Contract(id, kind, own, part, goal.name(), Contract.PARTS, 0, Optional.of(goal.center()), goal.key(), false)
						: new Contract(id, kind, own, part, city.id, Contract.PARTS, 0, Optional.of(board), 0, false);
			}
			case SURVEY -> {
				Holder<Biome> home = biome(board);
				Spot spot = find(biome -> !biome.equals(home) && biome.unwrapKey().isPresent());
				yield new Contract(id, kind, spot.level, spot.biome.unwrapKey().get().identifier().toString(), "", 1, 0, Optional.of(spot.pos), here, false);
			}
			case ESCORT -> {
				Hamlet from = hamlet != null ? hamlet : village();
				if (from == null) {
					yield write(Kind.HUNT, false, city, null, number);
				}
				City to = city != null ? city : from.city();
				yield new Contract(id, kind, own, to.id, from.name(), 2, 0, Optional.of(from.center()), from.key(), false);
			}
			case CULT -> new Contract(id, kind, own, "", "", 1, 0, Optional.empty(), here, false);
			case ALPHA -> {
				Spot spot = find(biome -> !Alphas.kinds(biome.value(), true).isEmpty());
				List<EntityType<?>> kinds = Alphas.kinds(spot.biome.value(), true);
				String name = FIRST[random.nextInt(FIRST.length)] + " " + LAST[random.nextInt(LAST.length)];
				yield new Contract(id, kind, spot.level, BuiltInRegistries.ENTITY_TYPE.getKey(kinds.get(random.nextInt(kinds.size()))).getPath(),
						bounty ? name + "/" + QUIRKS.get(random.nextInt(QUIRKS.size())) : name, 1, 0, Optional.of(spot.pos), here, bounty);
			}
			case BOSS -> {
				List<StoryBoss> bosses = new ArrayList<>(Arrays.stream(StoryBoss.values()).filter(boss -> boss.kind() != null).toList());
				Collections.shuffle(bosses, random);
				// Within the usual five levels if there is one, else the nearest.
				StoryBoss boss = bosses.stream().min(Comparator.comparingInt(each -> Math.max(SPREAD, Math.abs(each.level - own)))).orElse(StoryBoss.MORROWICK);
				yield new Contract(id, kind, boss.level, boss.id(), CONDITIONS.get(random.nextInt(CONDITIONS.size())), 1, 0, Optional.empty(), 0, false);
			}
		};
	}

	private record Spot(BlockPos pos, Holder<Biome> biome, int level) {
	}

	/** Never loads a chunk: seed and position say which biome and level a place will have. */
	private Holder<Biome> biome(BlockPos pos) {
		return level.getUncachedNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(pos.getY()), QuartPos.fromBlock(pos.getZ()));
	}

	/** A place with such a biome whose level fits, the nearer ones first. If none fits, the one that comes closest. */
	private Spot find(Predicate<Holder<Biome>> good) {
		Spot best = null;
		for (int i = 0; i < TRIES; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double far = 350 + (i * 45 + random.nextInt(500));
			BlockPos pos = new BlockPos((int) (board.getX() + Math.cos(angle) * far), 80, (int) (board.getZ() + Math.sin(angle) * far));
			if (Cities.blocks(pos.getX(), pos.getZ())) {
				continue;
			}
			int danger = PlaceLevel.of(level).surface(pos.getX(), pos.getZ());
			if (best != null && off(danger) >= off(best.level)) {
				continue;
			}
			Holder<Biome> biome = biome(pos);
			if (good.test(biome)) {
				best = new Spot(pos, biome, danger);
				if (off(danger) <= SPREAD) {
					break;
				}
			}
		}
		return best != null ? best : fallback(good);
	}

	/** Far out in the sea: search until something is found. */
	private Spot fallback(Predicate<Holder<Biome>> good) {
		for (int ring = 1; ; ring++) {
			for (int i = 0; i < 16; i++) {
				BlockPos pos = board.offset((int) (Math.cos(i * Math.PI / 8) * ring * 300), 80 - board.getY(), (int) (Math.sin(i * Math.PI / 8) * ring * 300));
				Holder<Biome> biome = biome(pos);
				if (good.test(biome) || ring > 200) {
					return new Spot(pos, biome, PlaceLevel.of(level).surface(pos.getX(), pos.getZ()));
				}
			}
		}
	}

	private int off(int danger) {
		return Math.abs(danger - own);
	}

	/** One of the villages this player knows near the board, else the nearest there is. */
	private Hamlet village() {
		List<Hamlet> known = Hamlets.known(player).stream().filter(each -> each.center().closerThan(board, 2500)).toList();
		if (!known.isEmpty()) {
			return known.get(random.nextInt(known.size()));
		}
		CitySite site = Cities.nearest(board);
		return Hamlets.nearest(level, site);
	}
}
