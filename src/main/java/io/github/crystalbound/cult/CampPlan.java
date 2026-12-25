package io.github.crystalbound.cult;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/** All blocks and all people of a camp whose entrance looks north. Height 0 is the ground. */
class CampPlan {
	/** Where somebody of the cult stands. */
	record Spot(BlockPos pos, EntityType<Cultist> type, Cultist.Rank rank) {
	}

	/** Trees of the place decide about the wood. */
	enum Wood {
		DARK_OAK(Blocks.DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_FENCE),
		SPRUCE(Blocks.SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_FENCE),
		ACACIA(Blocks.ACACIA_LOG, Blocks.STRIPPED_ACACIA_LOG, Blocks.ACACIA_PLANKS, Blocks.ACACIA_SLAB, Blocks.ACACIA_STAIRS, Blocks.ACACIA_FENCE);

		final Block log;
		final Block beam;
		final Block planks;
		final Block slab;
		final Block stairs;
		final Block fence;

		Wood(Block log, Block beam, Block planks, Block slab, Block stairs, Block fence) {
			this.log = log;
			this.beam = beam;
			this.planks = planks;
			this.slab = slab;
			this.stairs = stairs;
			this.fence = fence;
		}
	}

	private record Key(CampKind kind, Wood wood, int variant) {
	}

	static final int VARIANTS = 4;
	private static final Map<Key, CampPlan> PLANS = new ConcurrentHashMap<>();
	/** Trodden by many feet. Nothing grows on it. */
	private static final Paint TRODDEN = Shapes.stains(3, Blocks.DIRT_PATH, Blocks.PACKED_MUD, Blocks.DIRT_PATH, Blocks.GRAVEL);
	private static final Paint STONE = Shapes.blend(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DEEPSLATE_BRICKS);
	static final Block GOLD = Blocks.BAMBOO_MOSAIC;

	final CampKind kind;
	final int height;
	final Wood wood;
	final int variant;
	final List<Spot> people = new ArrayList<>();
	final List<BlockPos> chests = new ArrayList<>();
	/** Where the banners hang, because their pattern is no part of the block. */
	final List<BlockPos> banners = new ArrayList<>();
	private final int size;
	private final BlockState[] blocks;
	/** Everything is drawn around this place and in this direction. */
	private BlockPos origin = BlockPos.ZERO;
	private Rotation turn = Rotation.NONE;

	static CampPlan of(CampKind kind, Wood wood, int variant) {
		return PLANS.computeIfAbsent(new Key(kind, wood, variant), key -> {
			if (kind == CampKind.FORTRESS) {
				FortressPlan fortress = new FortressPlan(wood, variant);
				fortress.build();
				return fortress;
			}
			CampPlan plan = new CampPlan(kind, wood, variant, switch (kind) {
				case SHRINE -> 9;
				case SMALL -> 9;
				default -> 20;
			});
			switch (kind) {
				case SHRINE -> plan.shrine();
				case SMALL -> plan.small();
				default -> plan.large();
			}
			plan.join();
			return plan;
		});
	}

	CampPlan(CampKind kind, Wood wood, int variant, int height) {
		this.kind = kind;
		this.wood = wood;
		this.variant = variant;
		this.height = height;
		size = kind.reach * 2 + 1;
		blocks = new BlockState[size * size * (height + 1)];
	}

	/** Null where the landscape stays. */
	BlockState get(int x, int y, int z) {
		return Math.abs(x) > kind.reach || Math.abs(z) > kind.reach || y < 0 || y > height ? null : blocks[index(x, y, z)];
	}

	private int index(int x, int y, int z) {
		return ((z + kind.reach) * size + x + kind.reach) * (height + 1) + y;
	}

	// ---- drawing ----

	void at(int x, int z, Rotation turn) {
		origin = new BlockPos(x, 0, z);
		this.turn = turn;
	}

	BlockPos plan(int x, int y, int z) {
		return new BlockPos(x, y, z).rotate(turn).offset(origin);
	}

	void set(int x, int y, int z, BlockState state) {
		BlockPos pos = plan(x, y, z);
		if (Math.abs(pos.getX()) <= kind.reach && Math.abs(pos.getZ()) <= kind.reach && y >= 0 && y <= height) {
			blocks[index(pos.getX(), pos.getY(), pos.getZ())] = state.rotate(turn);
		}
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
		fill(x1, y1, z1, x2, y2, z2, (x, y, z) -> state);
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
		for (int x = x1; x <= x2; x++) {
			for (int y = y1; y <= y2; y++) {
				for (int z = z1; z <= z2; z++) {
					set(x, y, z, paint.at(x, y, z));
				}
			}
		}
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		fill(x1, y1, z1, x2, y2, z2, block.defaultBlockState());
	}

	void person(int x, int y, int z, EntityType<Cultist> type, Cultist.Rank rank) {
		people.add(new Spot(plan(x, y, z), type, rank));
	}

	void cultist(int x, int z) {
		person(x, 1, z, ModEntities.CULTIST, Cultist.Rank.MEMBER);
	}

	void archer(int x, int y, int z) {
		person(x, y, z, ModEntities.CULT_ARCHER, Cultist.Rank.MEMBER);
	}

	void chest(int x, int y, int z, Direction facing) {
		set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
		chests.add(plan(x, y, z));
	}

	void banner(int x, int y, int z, Direction facing) {
		set(x, y, z, Blocks.BLUE_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING, facing));
		banners.add(plan(x, y, z));
	}

	static BlockState lying(Block log, Direction.Axis axis) {
		return log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
	}

	static BlockState stairs(Block block, Direction facing, Half half) {
		return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half);
	}

	static BlockState hanging() {
		return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
	}

	static BlockState candles(Block candle, int count) {
		return candle.defaultBlockState().setValue(CandleBlock.CANDLES, count).setValue(CandleBlock.LIT, true);
	}

	/** Fences reach for each other and for walls. */
	void join() {
		for (int x = -kind.reach; x <= kind.reach; x++) {
			for (int z = -kind.reach; z <= kind.reach; z++) {
				for (int y = 0; y <= height; y++) {
					BlockState state = get(x, y, z);
					if (state == null || !(state.getBlock() instanceof FenceBlock fence)) {
						continue;
					}
					for (Direction way : Direction.Plane.HORIZONTAL) {
						BlockState next = get(x + way.getStepX(), y, z + way.getStepZ());
						state = state.setValue(switch (way) {
							case NORTH -> BlockStateProperties.NORTH;
							case SOUTH -> BlockStateProperties.SOUTH;
							case WEST -> BlockStateProperties.WEST;
							default -> BlockStateProperties.EAST;
						}, next != null && fence.connectsTo(next, next.isSolidRender(), way.getOpposite()));
					}
					blocks[index(x, y, z)] = state;
				}
			}
		}
	}

	/** Bare ground in a circle with a worn edge, and free air above it. */
	void ground(double radius) {
		for (int x = -kind.reach; x <= kind.reach; x++) {
			for (int z = -kind.reach; z <= kind.reach; z++) {
				double out = Math.hypot(x, z) - radius;
				if (out > 0) {
					continue;
				}
				for (int y = 1; y <= height; y++) {
					set(x, y, z, Blocks.AIR);
				}
				if (out < -Shapes.noise(x / 3.0, variant * 9, z / 3.0) * 4) {
					set(x, 0, z, TRODDEN.at(x, 0, z));
				}
			}
		}
	}

	// ---- parts ----

	/** Two slopes of blue cloth with a golden seam. The opening looks north, inside it is 3 wide. */
	void tent(int depth, boolean chest) {
		for (int z = -depth; z <= depth; z++) {
			boolean edge = Math.abs(z) == depth;
			for (int s = -1; s <= 1; s += 2) {
				set(s * 3, 1, z, edge ? GOLD : Blocks.BLUE_WOOL);
				set(s * 2, 2, z, edge ? GOLD : Blocks.BLUE_WOOL);
				set(s * 2, 1, z, Blocks.AIR);
				set(s, 3, z, edge ? GOLD : Blocks.BLUE_WOOL);
			}
			set(0, 4, z, edge ? GOLD.defaultBlockState() : lying(wood.beam, Direction.Axis.Z));
			set(0, 3, z, Blocks.AIR);
			for (int x = -2; x <= 2; x++) {
				set(x, 0, z, (x + z & 1) == 0 ? Blocks.BLUE_WOOL : Blocks.LIGHT_GRAY_WOOL);
			}
		}
		// Closed at the back
		fill(-2, 1, depth, 2, 1, depth, Blocks.BLUE_WOOL);
		fill(-1, 2, depth, 1, 2, depth, Blocks.BLUE_WOOL);
		set(0, 3, depth, Blocks.BLUE_WOOL);
		for (int s = -1; s <= 1; s += 2) {
			set(s * 3, 0, -depth, wood.log);
		}
		set(0, 3, 0, hanging());
		set(-1, 1, depth - 1, Blocks.WHITE_CARPET);
		set(-1, 1, depth - 2, Blocks.BLUE_CARPET);
		if (chest) {
			chest(1, 1, depth - 1, Direction.NORTH);
		} else {
			set(1, 1, depth - 1, Blocks.BARREL);
		}
		set(2, 1, depth - 1, Blocks.AIR);
	}

	/** A fire between flat stones, with logs to sit on. */
	void fire(int seats) {
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				set(x, 0, z, STONE.at(x, 0, z));
			}
		}
		set(0, 1, 0, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		for (int i = 0; i < seats; i++) {
			Direction side = List.of(Direction.WEST, Direction.EAST, Direction.SOUTH).get(i);
			for (int j = -1; j <= 1; j++) {
				set(side.getStepX() * 3 + (side.getAxis() == Direction.Axis.Z ? j : 0), 1, side.getStepZ() * 3 + (side.getAxis() == Direction.Axis.X ? j : 0),
						lying(wood.beam, side.getAxis() == Direction.Axis.Z ? Direction.Axis.X : Direction.Axis.Z));
			}
		}
	}

	/** A pole with a flag on both sides. */
	void pole(int x, int z, int top) {
		fill(x, 1, z, x, top, z, wood.fence);
		set(x, top + 1, z, GOLD);
		set(x, top, z, wood.beam);
		banner(x, top, z - 1, Direction.NORTH);
		banner(x, top, z + 1, Direction.SOUTH);
	}

	void crates(int x, int z) {
		set(x, 1, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
		set(x + 1, 1, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
		set(x, 2, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
		set(x, 1, z + 1, lying(wood.log, Direction.Axis.X));
		set(x + 1, 1, z + 1, lying(wood.log, Direction.Axis.X));
	}

	/** A stone for prayers with a piece of the sky in an arch above it. The front looks north. */
	void altar(boolean chest) {
		for (int x = -3; x <= 3; x++) {
			for (int z = -2; z <= 2; z++) {
				boolean edge = Math.abs(x) == 3 || Math.abs(z) == 2;
				set(x, 0, z, STONE.at(x, 0, z));
				if (!edge) {
					set(x, 1, z, STONE.at(x, 1, z));
				} else if (Math.abs(x) < 3 || Math.abs(z) < 2) {
					Direction in = z == -2 ? Direction.SOUTH : z == 2 ? Direction.NORTH : x < 0 ? Direction.EAST : Direction.WEST;
					set(x, 1, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, in, Half.BOTTOM));
				}
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			fill(s * 2, 2, 1, s * 2, 5, 1, Blocks.POLISHED_DEEPSLATE);
			set(s * 2, 3, 1, GOLD);
			set(s * 2, 6, 1, stairs(Blocks.DEEPSLATE_TILE_STAIRS, s < 0 ? Direction.EAST : Direction.WEST, Half.BOTTOM));
			set(s, 6, 1, Blocks.POLISHED_DEEPSLATE);
			set(s, 5, 1, stairs(Blocks.DEEPSLATE_TILE_STAIRS, s < 0 ? Direction.WEST : Direction.EAST, Half.TOP));
			set(s * 2, 2, 0, candles(Blocks.WHITE_CANDLE, 3));
			banner(s * 2, 5, 0, Direction.NORTH);
		}
		set(0, 6, 1, GOLD);
		set(0, 7, 1, Blocks.DEEPSLATE_TILE_SLAB);
		// The night sky, framed
		set(0, 5, 1, Blocks.LAPIS_BLOCK);
		set(-1, 4, 1, Blocks.SCULK);
		set(0, 4, 1, Blocks.SEA_LANTERN);
		set(1, 4, 1, Blocks.LAPIS_BLOCK);
		set(-1, 3, 1, Blocks.LAPIS_BLOCK);
		set(0, 3, 1, Blocks.SCULK);
		set(1, 3, 1, Blocks.SCULK);
		fill(-1, 2, 1, 1, 2, 1, Blocks.CHISELED_DEEPSLATE);
		if (chest) {
			chest(0, 2, 0, Direction.NORTH);
		} else {
			set(0, 2, 0, candles(Blocks.BLUE_CANDLE, 4));
		}
	}

	// ---- places ----

	private void shrine() {
		at(0, 0, Rotation.NONE);
		altar(true);
		set(-3, 0, -3, TRODDEN.at(0, 0, 0));
		fill(-1, 0, -4, 1, 0, -3, TRODDEN);
		cultist(-1, -3);
		if (variant % 2 == 0) {
			cultist(1, -4);
		}
	}

	private void small() {
		at(0, 0, Rotation.NONE);
		ground(kind.reach);
		fire(variant % 2 == 0 ? 2 : 3);
		at(0, 6, Rotation.NONE);
		tent(2, true);
		at(-6, variant < 2 ? -1 : 1, Rotation.CLOCKWISE_90);
		tent(2, false);
		if (variant != 1) {
			at(6, variant < 2 ? 0 : -1, Rotation.COUNTERCLOCKWISE_90);
			tent(2, false);
		}
		at(0, 0, Rotation.NONE);
		pole(-3, -7, 4);
		pole(3, -7, 4);
		crates(5, 5);
		cultist(-2, -2);
		cultist(2, -3);
		cultist(1, 3);
		archer(-3, 1, 4);
		if (variant != 1) {
			archer(4, 1, -4);
		}
		if (variant == 3) {
			cultist(0, -5);
		}
	}

	private void large() {
		at(0, 0, Rotation.NONE);
		ground(kind.reach);
		palisade();
		fire(0);
		for (int s = -1; s <= 1; s += 2) {
			for (int z = -1; z <= 1; z++) {
				set(s * 4, 1, z, lying(wood.beam, Direction.Axis.Z));
			}
		}
		// The tent of the leader is the largest and opens to the fire.
		at(0, 14, Rotation.NONE);
		hall();
		at(-14, 3, Rotation.CLOCKWISE_90);
		tent(3, true);
		at(14, 3, Rotation.COUNTERCLOCKWISE_90);
		tent(3, false);
		at(-13, -6, Rotation.CLOCKWISE_90);
		tent(2, false);
		at(11, 13, Rotation.COUNTERCLOCKWISE_90);
		tent(2, false);
		at(-12, 12, Rotation.CLOCKWISE_90);
		altar(false);
		at(13, -9, Rotation.NONE);
		tower();
		at(0, 0, Rotation.NONE);
		pole(-5, -15, 6);
		pole(5, -15, 6);
		crates(-8, -14);
		crates(8, 7);
		crates(-6, 17);
		dummy(-6, -8);
		dummy(-9, -10);
		cultist(-2, -4);
		cultist(3, -4);
		cultist(-6, -5);
		cultist(6, 2);
		cultist(-7, 6);
		cultist(2, 5);
		if (variant > 0) {
			cultist(-3, -13);
		}
		archer(4, 1, -13);
		archer(-10, 1, 0);
		archer(8, 1, 11);
		person(-3, 1, 7, ModEntities.CULT_BRUTE, Cultist.Rank.MEMBER);
		if (variant > 1) {
			person(1, 1, -11, ModEntities.CULT_BRUTE, Cultist.Rank.MEMBER);
		}
		person(0, 1, 11, ModEntities.CULT_BRUTE, Cultist.Rank.LEADER);
	}

	void dummy(int x, int z) {
		set(x, 1, z, wood.fence);
		set(x, 2, z, Blocks.HAY_BLOCK);
		set(x, 3, z, Blocks.CARVED_PUMPKIN);
	}

	/** Logs of different height in a circle. The gate is 4 wide. */
	private void palisade() {
		double radius = kind.reach - 1;
		for (int x = -kind.reach; x <= kind.reach; x++) {
			for (int z = -kind.reach; z <= kind.reach; z++) {
				double r = Math.hypot(x, z);
				if (Math.abs(r - radius) > 0.75 || z < 0 && Math.abs(x) <= 3) {
					continue;
				}
				int top = 4 + (Shapes.chance(x, variant, z) < 0.45 ? 1 : 0);
				fill(x, 1, z, x, top, z, wood.log);
				set(x, 0, z, wood.log);
				set(x, top + 1, z, Shapes.chance(x, 7, z) < 0.12 ? Blocks.SOUL_LANTERN : wood.fence);
			}
		}
		int front = -kind.reach + 1;
		for (int s = -1; s <= 1; s += 2) {
			fill(s * 4, 0, front, s * 4, 7, front, wood.beam);
			fill(s * 3, 1, front, s * 3, 7, front, wood.beam);
			set(s * 4, 8, front, GOLD);
			set(s * 3, 8, front, Blocks.SOUL_LANTERN);
			banner(s * 3, 5, front - 1, Direction.NORTH);
			banner(s * 4, 6, front - 1, Direction.NORTH);
			set(s * 2, 5, front, stairs(wood.stairs, s < 0 ? Direction.WEST : Direction.EAST, Half.TOP));
		}
		for (int x = -2; x <= 2; x++) {
			set(x, 6, front, lying(wood.beam, Direction.Axis.X));
			set(x, 7, front, x == 0 ? GOLD : wood.slab);
		}
		banner(0, 6, front - 1, Direction.NORTH);
	}

	/** High enough for a Brute, with a seat for the leader. */
	private void hall() {
		for (int z = -4; z <= 4; z++) {
			boolean edge = Math.abs(z) == 4;
			for (int s = -1; s <= 1; s += 2) {
				fill(s * 5, 1, z, s * 5, 2, z, edge ? wood.beam : Blocks.BLUE_WOOL);
				set(s * 5, 3, z, edge ? GOLD : Blocks.BLUE_WOOL);
				set(s * 4, 4, z, edge ? GOLD : Blocks.BLUE_WOOL);
				set(s * 3, 5, z, edge ? GOLD : Blocks.BLUE_WOOL);
				set(s * 2, 6, z, edge ? GOLD : Blocks.BLUE_WOOL);
				set(s, 7, z, edge ? GOLD : Blocks.BLUE_WOOL);
			}
			set(0, 7, z, lying(wood.beam, Direction.Axis.Z));
			for (int x = -4; x <= 4; x++) {
				set(x, 0, z, Math.abs(x) <= 1 ? Blocks.BLUE_WOOL : wood.planks);
				for (int y = 1; y <= 7 - Math.max(1, Math.abs(x)); y++) {
					set(x, y, z, z == 4 ? Blocks.BLUE_WOOL : Blocks.AIR);
				}
			}
		}
		set(0, 6, 0, hanging());
		set(-3, 4, 1, hanging());
		set(3, 4, 1, hanging());
		banner(0, 5, 3, Direction.NORTH);
		banner(-2, 4, 3, Direction.NORTH);
		banner(2, 4, 3, Direction.NORTH);
		// The seat
		fill(-1, 1, 3, 1, 1, 3, GOLD);
		set(0, 1, 2, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH, Half.BOTTOM));
		set(0, 2, 3, Blocks.POLISHED_DEEPSLATE);
		chest(3, 1, 3, Direction.NORTH);
		chest(-3, 1, 3, Direction.NORTH);
		set(-4, 1, 1, Blocks.CARTOGRAPHY_TABLE);
		set(4, 1, 1, Blocks.BARREL);
	}

	/** Four posts, a ladder and a platform under a roof. */
	private void tower() {
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				fill(sx * 2, 0, sz * 2, sx * 2, 14, sz * 2, wood.log);
				set(sx * 3, 0, sz * 3, STONE.at(sx, 0, sz));
			}
		}
		for (int y = 5; y <= 5; y++) {
			for (int i = -1; i <= 1; i++) {
				set(i, y, -2, lying(wood.beam, Direction.Axis.X));
				set(i, y, 2, lying(wood.beam, Direction.Axis.X));
				set(-2, y, i, lying(wood.beam, Direction.Axis.Z));
				set(2, y, i, lying(wood.beam, Direction.Axis.Z));
			}
		}
		fill(-3, 10, -3, 3, 10, 3, wood.planks);
		for (int i = -3; i <= 3; i++) {
			set(i, 11, -3, wood.fence);
			set(i, 11, 3, wood.fence);
			set(-3, 11, i, wood.fence);
			set(3, 11, i, wood.fence);
		}
		fill(0, 1, 2, 0, 10, 2, wood.beam);
		for (int y = 1; y <= 10; y++) {
			set(0, y, 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
		}
		for (int ring = 0; ring <= 3; ring++) {
			int half = 3 - ring;
			for (int i = -half; i <= half; i++) {
				for (int j = -half; j <= half; j++) {
					if (Math.max(Math.abs(i), Math.abs(j)) == half) {
						set(i, 15 + ring, j, half == 3 ? GOLD : Blocks.BLUE_WOOL);
					}
				}
			}
		}
		set(0, 19, 0, wood.fence);
		set(0, 14, 0, wood.beam);
		set(0, 13, 0, hanging());
		banner(0, 9, -4, Direction.NORTH);
		banner(-2, 9, -4, Direction.NORTH);
		banner(2, 9, -4, Direction.NORTH);
		archer(-1, 11, -1);
		archer(1, 11, -1);
	}
}
