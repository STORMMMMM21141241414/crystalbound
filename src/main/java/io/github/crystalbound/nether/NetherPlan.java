package io.github.crystalbound.nether;

import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/** All blocks of a structure of the Nether. Height 0 is the floor, people walk on height 1. What the eight look like is in {@link NetherBuilder}. */
final class NetherPlan {
	/** Where somebody lives from the beginning. */
	record Spot(BlockPos pos, Supplier<? extends EntityType<?>> type) {
	}

	static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final Map<NetherKind, NetherPlan> PLANS = new ConcurrentHashMap<>();
	private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

	final NetherKind kind;
	final List<Spot> people = new ArrayList<>();
	final List<BlockPos> chests = new ArrayList<>();
	/** Lowest blocks of pillars that go on until they meet the ground. */
	final List<BlockPos> feet = new ArrayList<>();
	private final int size;
	private final int height;
	private final BlockState[] blocks;

	private NetherPlan(NetherKind kind) {
		this.kind = kind;
		size = kind.reach * 2 + 1;
		height = kind.up + kind.down + 1;
		blocks = new BlockState[size * size * height];
	}

	static NetherPlan of(NetherKind kind) {
		return PLANS.computeIfAbsent(kind, k -> {
			NetherPlan plan = new NetherPlan(k);
			NetherBuilder.build(plan);
			plan.join();
			return plan;
		});
	}

	private boolean inside(int x, int y, int z) {
		return Math.abs(x) <= kind.reach && Math.abs(z) <= kind.reach && y >= -kind.down && y <= kind.up;
	}

	private int index(int x, int y, int z) {
		return ((z + kind.reach) * size + x + kind.reach) * height + y + kind.down;
	}

	/** Null where the landscape stays. */
	BlockState get(int x, int y, int z) {
		return inside(x, y, z) ? blocks[index(x, y, z)] : null;
	}

	// ---- drawing ----
	void set(int x, int y, int z, BlockState state) {
		if (inside(x, y, z)) {
			blocks[index(x, y, z)] = state;
		}
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
				for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
					BlockState state = paint.at(x, y, z);
					if (state != null) {
						set(x, y, z, state);
					}
				}
			}
		}
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		fill(x1, y1, z1, x2, y2, z2, (x, y, z) -> block.defaultBlockState());
	}

	/** A round slab between two distances from an axis. */
	void ring(double cx, double cz, double inner, double outer, int y1, int y2, Paint paint) {
		int far = (int) Math.ceil(outer);
		fill((int) cx - far, y1, (int) cz - far, (int) cx + far, y2, (int) cz + far, (x, y, z) -> {
			double d = Math.hypot(x - cx, z - cz);
			return d >= inner && d < outer ? paint.at(x, y, z) : null;
		});
	}

	/** A closed round hall: floor, wall and a ceiling whose height follows from the distance to the middle. */
	void hall(double radius, DoubleUnaryOperator ceiling, Paint floor, Paint wall, Paint roof) {
		int out = (int) Math.ceil(radius) + 2;
		fill(-out, -2, -out, out, kind.up, out, (x, y, z) -> {
			double d = Math.hypot(x, z);
			if (d >= radius + 2) {
				return null;
			}
			int top = (int) Math.round(ceiling.applyAsDouble(Math.min(d, radius)));
			if (y <= 0) {
				return floor.at(x, y, z);
			}
			if (y > top + 2) {
				return null;
			}
			return d >= radius ? wall.at(x, y, z) : y > top ? roof.at(x, y, z) : AIR;
		});
	}

	/** A way out through the wall and a piece into the rock, to the side {@code side}: 0 is north, then clockwise. */
	void door(int side, double radius, int half, int high, Paint floor, Paint frame) {
		Direction way = SIDES[side];
		Direction across = way.getClockWise();
		for (int out = (int) radius - 1; out <= kind.reach; out++) {
			boolean wall = out <= radius + 2;
			for (int s = -half - 1; s <= half + 1; s++) {
				for (int y = 0; y <= high + 1; y++) {
					int x = way.getStepX() * out + across.getStepX() * s;
					int z = way.getStepZ() * out + across.getStepZ() * s;
					boolean edge = Math.abs(s) == half + 1 || y == high + 1 || Math.abs(s) == half && y == high;
					if (y == 0) {
						set(x, y, z, floor.at(x, y, z));
						set(x, -1, z, floor.at(x, -1, z));
					} else if (!edge) {
						set(x, y, z, AIR);
					} else if (wall && out >= radius) {
						set(x, y, z, frame.at(x, y, z));
					}
				}
			}
		}
	}

	void chest(int x, int y, int z, Direction facing) {
		set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
		chests.add(new BlockPos(x, y, z));
	}

	void settler(int x, int y, int z, Supplier<? extends EntityType<?>> type) {
		people.add(new Spot(new BlockPos(x, y, z), type));
	}

	/** The mark in the floor by which everything finds the middle of a hall again. */
	void heart() {
		set(0, -1, 0, NetherPlaces.HEART.defaultBlockState().setValue(NetherBlocks.KIND, kind));
	}

	static BlockState axis(Block block, Direction.Axis axis) {
		return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
	}

	static BlockState stairs(Block block, Direction facing, boolean top) {
		return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
	}

	static BlockState facing(Block block, Direction facing) {
		return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
	}

	static BlockState hanging(Block lantern) {
		return lantern.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
	}

	/** The side that looks from a place to the middle. */
	static Direction inward(double x, double z) {
		return Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
	}

	/** Fences, bars and walls hold on to their neighbours. */
	private void join() {
		for (int x = -kind.reach; x <= kind.reach; x++) {
			for (int z = -kind.reach; z <= kind.reach; z++) {
				for (int y = -kind.down; y <= kind.up; y++) {
					BlockState state = get(x, y, z);
					if (state == null || !(state.getBlock() instanceof FenceBlock) && !(state.getBlock() instanceof IronBarsBlock)) {
						continue;
					}
					for (Direction side : SIDES) {
						BlockState next = get(x + side.getStepX(), y, z + side.getStepZ());
						boolean holds = next != null && (next.is(state.getBlock()) || next.isSolidRender());
						state = state.setValue(switch (side) {
							case NORTH -> BlockStateProperties.NORTH;
							case EAST -> BlockStateProperties.EAST;
							case SOUTH -> BlockStateProperties.SOUTH;
							default -> BlockStateProperties.WEST;
						}, holds);
					}
					set(x, y, z, state);
				}
			}
		}
	}

	/** Without the arms of a wall, so that it is only a post. */
	static BlockState post(Block wall) {
		return wall.defaultBlockState().setValue(WallBlock.UP, true);
	}
}
