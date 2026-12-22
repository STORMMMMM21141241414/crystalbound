package io.github.crystalbound.boss;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Craters, scorched ground, flying stones and broken pillars. Follows the game rule for damage by mobs. */
public final class Wreckage {
	/** Holes are at most two blocks deep, because strikes do not reach further down. */
	private static final int DEEPEST = 2;
	/** The altar with its steps, and the edge of the fighting ground, stay as they are. */
	private static final double ALTAR = 9.3;
	private static final double EDGE = 45.3;
	private static final double PILLAR_RADIUS = 37;
	/** Pillars lose their tops, but this much always remains to hide behind. */
	private static final int COVER = 6;
	private static final int STONES_PER_TICK = 26;
	/** Within this many ticks the ground closes again when a boss awakens. */
	private static final int REPAIR_TICKS = 60;
	private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
	private static final List<Block> BURNT = List.of(Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.COBBLED_DEEPSLATE);
	private static final List<Block> CHARGED = List.of(Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT, Blocks.GILDED_BLACKSTONE, Blocks.BLACKSTONE, Blocks.OBSIDIAN);
	private static final List<Block> CHURNED = List.of(Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.MUD, Blocks.PACKED_MUD, Blocks.MUD);

	private final ServerLevel level;
	private final Vec3 home;
	private final boolean arena;
	private final boolean sun;
	private final BattleScars saved;
	private final Map<BlockPos, BlockState> before;
	private final List<Block> scorched;
	private final Block hot;
	private long stonesAt;
	private int stones;
	private long heardAt;
	private int heard;
	private int warned;

	Wreckage(ServerLevel level, Vec3 home, boolean arena, BossKind kind) {
		this.level = level;
		this.home = home;
		this.arena = arena;
		sun = kind == BossKind.SOLARETH;
		saved = arena ? BattleScars.of(level) : null;
		before = arena ? saved.before : new HashMap<>();
		scorched = kind == BossKind.GULGRATH ? CHURNED : sun ? BURNT : CHARGED;
		hot = kind == BossKind.GULGRATH ? Blocks.MOSS_BLOCK : sun ? Blocks.MAGMA_BLOCK : Blocks.OCHRE_FROGLIGHT;
	}

	private boolean allowed() {
		return level.getGameRules().get(GameRules.MOB_GRIEFING);
	}

	// ---- ground ----
	/** A bowl with burnt ground, from which stones fly. */
	void crater(Vec3 at, double radius, double depth, int throwing) {
		if (!allowed()) {
			return;
		}
		int reach = (int) Math.ceil(radius * 1.35);
		int seed = level.getRandom().nextInt();
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				BlockPos top = ground(BlockPos.containing(at.x + x, at.y, at.z + z));
				double r = top == null ? 9 : Math.hypot(top.getX() + 0.5 - at.x, top.getZ() + 0.5 - at.z) / radius * (0.85 + 0.3 * chance(seed, top));
				if (r > 1.25) {
					continue;
				}
				int dig = before.containsKey(top.above()) ? 0 : (int) Math.min(DEEPEST, Math.round(depth * (1 - r * r)));
				for (int i = 0; i < dig; i++) {
					BlockPos pos = top.below(i);
					if (!breakable(pos) || !breakable(pos.below())) {
						dig = i;
						break;
					}
					BlockState old = level.getBlockState(pos);
					change(pos, Blocks.AIR.defaultBlockState());
					if (i == 0 && level.getRandom().nextInt(100) < throwing) {
						hurl(pos.above(), old, at, 1);
					}
				}
				if (r < 1 || chance(seed + 1, top) < 0.45) {
					scorch(top.below(dig), r < 0.5 ? 0.3 : 0.06);
				}
			}
		}
	}

	/** Burns the surface along a line, with a few holes. */
	void trench(Vec3 from, Vec3 way, double start, double length, double width) {
		for (double along = start; along < length; along += width) {
			crater(from.add(way.scale(along)), width * 0.75, level.getRandom().nextInt(3) == 0 ? 1.2 : 0, 22);
		}
	}

	/** Without a hole. */
	void burn(Vec3 at, double radius) {
		crater(at, radius, 0, 0);
	}

	/** Part of a wave of fire that comes from {@code sun}. What lies behind a pillar keeps its colour, like a shadow. */
	void burnRing(Vec3 sun, double inner, double outer) {
		if (!allowed()) {
			return;
		}
		int reach = (int) Math.ceil(outer);
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				double radius = Math.hypot(x, z);
				if (radius < inner || radius >= outer) {
					continue;
				}
				BlockPos top = ground(BlockPos.containing(home.x + x, home.y, home.z + z));
				if (top != null && level.getRandom().nextFloat() < 0.95 - radius / 110 && !shaded(sun, top)) {
					scorch(top, 0.05);
				}
			}
		}
	}

	private boolean shaded(Vec3 sun, BlockPos top) {
		Vec3 spot = Vec3.atBottomCenterOf(top.above()).add(0, 0.3, 0);
		return level.clip(new ClipContext(sun, spot, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() != HitResult.Type.MISS;
	}

	/** The highest block of the ground, or null where nothing may break: under pillars, at the altar, at the edge and in water. */
	private BlockPos ground(BlockPos near) {
		if (arena) {
			double radius = Math.hypot(near.getX() + 0.5 - home.x, near.getZ() + 0.5 - home.z);
			if (radius < ALTAR || radius > EDGE) {
				return null;
			}
			near = near.atY((int) Math.floor(home.y));
			return solid(near) || !breakable(near.below()) ? null : near.below();
		}
		BlockPos pos = near.above(3);
		for (int i = 0; i < 7; i++, pos = pos.below()) {
			if (solid(pos)) {
				return i == 0 || !breakable(pos) ? null : pos;
			}
		}
		return null;
	}

	private boolean solid(BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	private boolean breakable(BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.isAir() && state.getDestroySpeed(level, pos) >= 0 && !state.hasBlockEntity() && state.getFluidState().isEmpty();
	}

	private void scorch(BlockPos pos, double glowing) {
		BlockState state = level.getBlockState(pos);
		if (breakable(pos) && !state.is(hot) && !scorched.contains(state.getBlock())) {
			Block block = level.getRandom().nextDouble() < glowing * (sun ? 1 : 0.2) ? hot : scorched.get(level.getRandom().nextInt(scorched.size()));
			change(pos, block.defaultBlockState());
			// Grass and flowers have nothing to stand on any more.
			BlockState above = level.getBlockState(pos.above());
			if (!above.isAir() && above.getFluidState().isEmpty() && !solid(pos.above())) {
				change(pos.above(), Blocks.AIR.defaultBlockState());
			}
		}
	}

	private void change(BlockPos pos, BlockState state) {
		if (before.putIfAbsent(pos.immutable(), level.getBlockState(pos)) == null && saved != null) {
			saved.setDirty();
		}
		level.setBlock(pos, state, SILENT);
	}

	private static double chance(int seed, BlockPos pos) {
		int h = (seed ^ pos.getX() * 73428767 ^ pos.getZ() * 43828971) * 1274126177;
		return ((h ^ h >>> 15) & 0xFFFF) / 65535.0;
	}

	// ---- noise ----
	/** Eight bolts at once are three times as loud as one, not eight times. */
	boolean mayBeHeard(boolean warning) {
		if (level.getGameTime() != heardAt) {
			heardAt = level.getGameTime();
			heard = 0;
			warned = 0;
		}
		return warning ? warned++ < 2 : heard++ < 3;
	}

	// ---- stones ----
	/** Throws a block into the air, away from {@code from}. It is gone when it lands. */
	private void hurl(BlockPos pos, BlockState state, Vec3 from, double power) {
		if (level.getGameTime() != stonesAt) {
			stonesAt = level.getGameTime();
			stones = 0;
		}
		if (stones >= STONES_PER_TICK || !level.getBlockState(pos).isAir()) {
			return;
		}
		stones++;
		RandomSource random = level.getRandom();
		FallingBlockEntity stone = FallingBlockEntity.fall(level, pos, state);
		stone.disableDrop();
		stone.dropItem = false;
		Vec3 out = Vec3.atCenterOf(pos).subtract(from).multiply(1, 0, 1).normalize().scale((0.12 + random.nextDouble() * 0.38) * power);
		stone.setDeltaMovement(out.x + random.nextGaussian() * 0.06, (0.45 + random.nextDouble() * 0.6) * power, out.z + random.nextGaussian() * 0.06);
		stone.hurtMarked = true;
	}

	// ---- pillars ----
	/** The pillar next to this place breaks down to a stump. False if there is none. */
	boolean breakPillar(Vec3 near, Vec3 from) {
		if (!arena || !allowed()) {
			return false;
		}
		for (Vec3 pillar : pillars()) {
			if (Math.hypot(pillar.x - near.x, pillar.z - near.z) < 7) {
				cut(pillar, 1, from, 34, 1.1);
				crater(pillar, 5, 1, 30);
				return true;
			}
		}
		return false;
	}

	/** The blast of the nova takes the tops off. */
	void breakTops(Vec3 from) {
		if (arena && allowed()) {
			pillars().forEach(pillar -> cut(pillar, COVER, from, 14, 1));
		}
	}

	private List<Vec3> pillars() {
		List<Vec3> pillars = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			double angle = (i + 0.5) / 8 * Math.PI * 2;
			pillars.add(home.add(Math.cos(angle) * PILLAR_RADIUS, 0, Math.sin(angle) * PILLAR_RADIUS));
		}
		return pillars;
	}

	private void cut(Vec3 pillar, int keep, Vec3 from, int throwing, double power) {
		BlockPos foot = BlockPos.containing(pillar);
		for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-3, keep, -3), foot.offset(3, 15, 3))) {
			// A ragged edge, only downwards for the highest cover.
			if (!breakable(pos) || pos.getY() < foot.getY() + keep + level.getRandom().nextInt(2)) {
				continue;
			}
			BlockState old = level.getBlockState(pos);
			change(pos, Blocks.AIR.defaultBlockState());
			if (level.getRandom().nextInt(100) < throwing) {
				hurl(pos.immutable(), old, from, power * 0.8);
			}
		}
	}

	// ---- repair ----
	/** Called every tick while a boss awakens: the arena puts itself back together. */
	void repair(int age) {
		if (!arena || before.isEmpty() || age >= REPAIR_TICKS) {
			return;
		}
		double limit = age == REPAIR_TICKS - 1 ? 0 : 46 - 46.0 * age / REPAIR_TICKS;
		restore(limit);
	}

	/** Everything of this fight that is at least {@code from} blocks away from the middle. */
	public void restore(double from) {
		List<LivingEntity> standing = level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(home, 96, 6, 96), e -> e.getY() < home.y - 0.1 && !(e instanceof Boss));
		for (Iterator<Map.Entry<BlockPos, BlockState>> i = before.entrySet().iterator(); i.hasNext();) {
			Map.Entry<BlockPos, BlockState> entry = i.next();
			BlockPos pos = entry.getKey();
			double radius = Math.hypot(pos.getX() + 0.5 - home.x, pos.getZ() + 0.5 - home.z);
			if (radius < from || radius > 60) {
				continue;
			}
			i.remove();
			if (saved != null) {
				saved.setDirty();
			}
			if (level.getBlockState(pos) != entry.getValue()) {
				level.setBlock(pos, entry.getValue(), SILENT);
				// Nobody gets stuck in the ground.
				for (LivingEntity e : standing) {
					if (e.getY() < home.y - 0.1 && e.getBoundingBox().intersects(new AABB(pos))) {
						e.teleportTo(e.getX(), home.y, e.getZ());
					}
				}
			}
		}
	}

	/** For tests: how many blocks are different now. */
	public int size() {
		return (int) before.keySet().stream().filter(p -> Math.hypot(p.getX() - home.x, p.getZ() - home.z) < 60).count();
	}
}
