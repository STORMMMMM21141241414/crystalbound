package io.github.crystalbound.story.last;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.boss.Beast;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.cult.Camps;
import io.github.crystalbound.cult.Cultist;
import io.github.crystalbound.story.Story;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

/** The cult at the last temple and the Saint who leads it. Never saved: they come when somebody is near, until the Saint is beaten. */
public final class Faithful {
	/** Where the Saint waits. */
	static final BlockPos SAINT = new BlockPos(0, LastTemplePlan.FLOOR + 1, -38);
	private static final int NEAR = 84;
	private static final int FAR = 170;
	private static final int LEVEL = 47;
	/** Ticks between the first player in the forecourt and the Saint. */
	private static final int CALM = 30;

	private record Spot(EntityType<Cultist> type, BlockPos at, Cultist.Rank rank, boolean kneels) {
	}

	private enum Area {
		CAMP(-88), STAIR(-52);

		private final BlockPos middle;
		private final List<Cultist> people = new ArrayList<>();
		private boolean filled;

		Area(int z) {
			middle = new BlockPos(0, 1, z);
		}

		private List<Spot> spots() {
			List<Spot> spots = new ArrayList<>();
			for (int side = -1; side <= 1; side += 2) {
				if (this == CAMP) {
					for (int[] mat : new int[][] {{2, -97}, {4, -97}, {2, -94}, {4, -94}}) {
						spots.add(new Spot(ModEntities.CULTIST, new BlockPos(mat[0] * side, 1, mat[1]), Cultist.Rank.MEMBER, true));
					}
					for (int[] at : new int[][] {{17, -90}, {24, -83}, {28, -76}}) {
						spots.add(new Spot(ModEntities.CULTIST, new BlockPos(at[0] * side, 1, at[1]), Cultist.Rank.MEMBER, false));
					}
					spots.add(new Spot(ModEntities.CULT_ARCHER, new BlockPos(20 * side, 1, -73), Cultist.Rank.MEMBER, false));
				} else {
					spots.add(new Spot(ModEntities.CULT_BRUTE, new BlockPos(3 * side, 6, -58), Cultist.Rank.MEMBER, false));
					spots.add(new Spot(ModEntities.CULT_BRUTE, new BlockPos(3 * side, 11, -50), Cultist.Rank.MEMBER, false));
					for (int x : new int[] {12, 17, 26}) {
						spots.add(new Spot(ModEntities.CULT_ARCHER, new BlockPos(x * side, LastTemplePlan.FLOOR + 1, -43), Cultist.Rank.MEMBER, false));
					}
				}
			}
			if (this == CAMP) {
				spots.add(new Spot(ModEntities.CULTIST, new BlockPos(0, 1, -72), Cultist.Rank.LEADER, false));
			}
			return spots;
		}
	}

	private static final List<Cultist> HELPERS = new ArrayList<>();
	private static int calm;

	private Faithful() {
	}

	static void forget() {
		HELPERS.clear();
		calm = 0;
		for (Area area : Area.values()) {
			area.people.clear();
			area.filled = false;
		}
	}

	/** Every second while somebody is near the temple. */
	static void tick(ServerLevel level, List<ServerPlayer> players) {
		if (level.getDifficulty() == Difficulty.PEACEFUL || Story.world(level.getServer()).saint()) {
			return;
		}
		for (Area area : Area.values()) {
			if (!area.filled && players.stream().anyMatch(player -> !player.isSpectator() && LastTemple.flat(player.blockPosition(), LastTemple.at(area.middle)) < NEAR)) {
				fill(level, area);
			}
		}
		boolean called = players.stream().anyMatch(player -> player.isAlive() && !player.isSpectator() && inForecourt(player.blockPosition().subtract(LastTemple.place())));
		if (saint(level) != null) {
			calm = 0;
		} else {
			dismiss(level);
			calm = called ? calm + 20 : 0;
			if (calm > CALM) {
				calm = 0;
				appear(level);
			}
		}
	}

	private static boolean inForecourt(BlockPos plan) {
		return Math.abs(plan.getX()) <= 34 && plan.getZ() >= -46 && plan.getZ() <= -29 && plan.getY() >= LastTemplePlan.FLOOR && plan.getY() < LastTemplePlan.FLOOR + 8;
	}

	/** Called while nobody is near: whoever is left goes. */
	static void leave(ServerLevel level) {
		if (level.players().stream().anyMatch(player -> LastTemple.flat(player.blockPosition(), LastTemple.place()) < FAR)) {
			return;
		}
		for (Area area : Area.values()) {
			area.people.forEach(Cultist::discard);
			area.people.clear();
			area.filled = false;
		}
		HELPERS.forEach(Cultist::discard);
		HELPERS.clear();
	}

	private static void fill(ServerLevel level, Area area) {
		List<Spot> spots = area.spots();
		if (!spots.stream().allMatch(spot -> level.isLoaded(LastTemple.at(spot.at)))) {
			return;
		}
		area.filled = true;
		for (Spot spot : spots) {
			Cultist cultist = Camps.guard(level, spot.type, LastTemple.at(spot.at), LEVEL, spot.rank, spot.kneels ? 40 : 14);
			if (spot.kneels) {
				cultist.kneel(0);
			}
			area.people.add(cultist);
		}
	}

	public static List<Cultist> people() {
		List<Cultist> all = new ArrayList<>(HELPERS);
		for (Area area : Area.values()) {
			all.addAll(area.people);
		}
		return all.stream().filter(LivingEntity::isAlive).toList();
	}

	// ---- the Saint ----
	public static Beast saint(ServerLevel level) {
		return level.getEntities(EntityTypeTest.forClass(Beast.class), beast -> beast.bossKind() == BossKind.SAINT && !beast.isRemoved()).stream().findFirst().orElse(null);
	}

	private static void appear(ServerLevel level) {
		Vec3 spot = Vec3.atBottomCenterOf(LastTemple.at(SAINT));
		Beast saint = (Beast) ModEntities.boss(BossKind.SAINT).create(level, EntitySpawnReason.TRIGGERED);
		saint.snapTo(spot.x, spot.y, spot.z, 180, 0);
		saint.enterArena(spot, false);
		level.addFreshEntity(saint);
	}

	/** How many of those he called are still there. */
	public static int helpers(ServerLevel level) {
		HELPERS.removeIf(cultist -> !cultist.isAlive() || cultist.level() != level);
		return HELPERS.size();
	}

	/** The first group is small, the next ones bring a Brute. */
	public static void help(ServerLevel level, Vec3 around, LivingEntity target, int group) {
		List<EntityType<Cultist>> types = group == 1 ? List.of(ModEntities.CULTIST, ModEntities.CULTIST, ModEntities.CULT_ARCHER) : List.of(ModEntities.CULTIST, ModEntities.CULT_BRUTE, ModEntities.CULT_ARCHER);
		for (int i = 0; i < types.size(); i++) {
			BlockPos at = BlockPos.containing(around.x + (i - 1) * 5, around.y, around.z + (i == 1 ? 3 : 1));
			Cultist helper = Camps.guard(level, types.get(i), at, LEVEL, Cultist.Rank.MEMBER, 30);
			helper.setTarget(target);
			HELPERS.add(helper);
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, true, true, helper.getX(), helper.getY() + 1, helper.getZ(), 50, 0.3, 0.8, 0.3, 0.1);
		}
	}

	public static void dismiss(ServerLevel level) {
		for (Cultist helper : HELPERS) {
			if (helper.isAlive()) {
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, true, true, helper.getX(), helper.getY() + 1, helper.getZ(), 40, 0.3, 0.8, 0.3, 0.1);
				helper.discard();
			}
		}
		HELPERS.clear();
	}

	/** The gate opens for everybody and stays open until the cycle begins again. */
	public static void won(ServerLevel level, Beast saint) {
		dismiss(level);
		if (level == level.getServer().overworld() && LastTemple.flat(saint.blockPosition(), LastTemple.place()) < LastTemplePlan.HEIGHT) {
			Story.setWorld(level.getServer(), Story.world(level.getServer()).withSaint(true));
			LastTemple.refresh(level);
		}
	}
}
