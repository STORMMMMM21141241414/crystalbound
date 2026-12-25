package io.github.crystalbound.story.temple;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Curve;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.WallSide;

/** Builds round and crooked things in a {@link TemplePlan}. What reaches beyond the plan is cut off. */
final class Mason {
	/** Whether a place belongs to a form. */
	@FunctionalInterface
	interface Form {
		boolean has(int x, int y, int z);
	}

	/** The height of a surface above a place, or NaN where there is none. */
	@FunctionalInterface
	interface Height {
		double at(int x, int z);
	}

	private static final int R = TemplePlan.REACH;
	private final TemplePlan plan;
	private final TemplePalette look;

	Mason(TemplePlan plan, TemplePalette look) {
		this.plan = plan;
		this.look = look;
	}

	static boolean fits(int x, int y, int z) {
		return Math.abs(x) <= R && Math.abs(z) <= R && y >= 0 && y <= TemplePlan.HEIGHT;
	}

	BlockState get(int x, int y, int z) {
		BlockState state = plan.get(x, y, z);
		return state == null ? TemplePlan.AIR : state;
	}

	boolean free(int x, int y, int z) {
		return get(x, y, z).isAir();
	}

	void set(int x, int y, int z, BlockState state) {
		if (fits(x, y, z)) {
			plan.set(x, y, z, state);
		}
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	void box(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
		form(x1, y1, z1, x2, y2, z2, (x, y, z) -> true, paint);
	}

	void box(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		box(x1, y1, z1, x2, y2, z2, TemplePlan.only(block));
	}

	/** The part of a form in a box. */
	void form(int x1, int y1, int z1, int x2, int y2, int z2, Form form, Paint paint) {
		for (int x = Math.max(-R, x1); x <= Math.min(R, x2); x++) {
			for (int y = Math.max(0, y1); y <= Math.min(TemplePlan.HEIGHT, y2); y++) {
				for (int z = Math.max(-R, z1); z <= Math.min(R, z2); z++) {
					if (form.has(x, y, z)) {
						BlockState state = paint.at(x, y, z);
						if (state != null) {
							plan.set(x, y, z, state);
						}
					}
				}
			}
		}
	}

	/** Everywhere in the plan. */
	void form(int y1, int y2, Form form, Paint paint) {
		form(-R, y1, -R, R, y2, R, form, paint);
	}

	/** The ground of the temple with nothing above it. */
	void ground() {
		box(-TemplePlan.WIDE, 1, -TemplePlan.DEEP, TemplePlan.WIDE, TemplePlan.HEIGHT, TemplePlan.DEEP, Blocks.AIR);
		box(-TemplePlan.WIDE, 0, -TemplePlan.DEEP, TemplePlan.WIDE, 0, TemplePlan.DEEP, look.path());
	}

	/** One round slab of stone. */
	void disc(int cx, int cz, double radius, int y1, int y2, Paint paint) {
		form(y1, y2, (x, y, z) -> Math.hypot(x - cx, z - cz) <= radius, paint);
	}

	void ball(double cx, double cy, double cz, double rx, double ry, double rz, Paint paint) {
		form((int) Math.floor(cx - rx), (int) Math.floor(cy - ry), (int) Math.floor(cz - rz), (int) Math.ceil(cx + rx), (int) Math.ceil(cy + ry), (int) Math.ceil(cz + rz), (x, y, z) -> {
			double dx = (x - cx) / rx;
			double dy = (y - cy) / ry;
			double dz = (z - cz) / rz;
			return dx * dx + dy * dy + dz * dz <= 1;
		}, paint);
	}

	/** A branch, a horn or a rope. */
	void branch(Curve curve, DoubleUnaryOperator radius, Paint paint) {
		for (int i = 0; i <= 160; i++) {
			double t = i / 160.0;
			Vec at = curve.at(t);
			double r = radius.applyAsDouble(t);
			if (r < 0.75) {
				form(floor(at.x()), floor(at.y()), floor(at.z()), floor(at.x()), floor(at.y()), floor(at.z()), (x, y, z) -> true, paint);
			} else {
				ball(at.x(), at.y(), at.z(), r, r, r, paint);
			}
		}
	}

	private static int floor(double value) {
		return (int) Math.rint(value);
	}

	/** A skin that may be half a block high, for roofs. */
	void skin(Height height, int thick, Paint paint, Block slab) {
		for (int x = -R; x <= R; x++) {
			for (int z = -R; z <= R; z++) {
				double at = height.at(x, z);
				if (Double.isNaN(at)) {
					continue;
				}
				double half = Math.rint(at * 2) / 2;
				int full = (int) Math.floor(half);
				// Steep parts reach down to the next column.
				int down = thick;
				for (Direction way : Direction.Plane.HORIZONTAL) {
					double next = height.at(x + way.getStepX(), z + way.getStepZ());
					if (!Double.isNaN(next)) {
						down = Math.max(down, full - (int) Math.floor(next));
					}
				}
				for (int y = full - down + 1; y <= full; y++) {
					set(x, y, z, paint.at(x, y, z));
				}
				if (half > full) {
					set(x, full + 1, z, slab);
				}
			}
		}
	}

	static BlockState stairs(Block block, Direction rises, boolean hanging) {
		return block.defaultBlockState().setValue(StairBlock.FACING, rises).setValue(StairBlock.HALF, hanging ? Half.TOP : Half.BOTTOM);
	}

	/** Towards a middle. */
	static Direction inwards(double dx, double dz) {
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.WEST : Direction.EAST : dz > 0 ? Direction.NORTH : Direction.SOUTH;
	}

	/** Stairs on all free places of a form that touch something solid at their back. */
	void trim(int y, Form form, int cx, int cz, Block block, boolean hanging) {
		for (int x = -R; x <= R; x++) {
			for (int z = -R; z <= R; z++) {
				if (form.has(x, y, z)) {
					set(x, y, z, stairs(block, inwards(x - cx, z - cz), hanging));
				}
			}
		}
	}

	/** The outermost ring of a round slab as stairs. */
	void rim(int cx, int cz, double radius, int y, Block block, boolean hanging) {
		trim(y, (x, h, z) -> {
			double far = Math.hypot(x - cx, z - cz);
			return far <= radius && far > radius - 1;
		}, cx, cz, block, hanging);
	}

	/** Three steps wide enough for everyone, from the ground up to the floor of the hall. */
	void entrance(int half, int from) {
		for (int x = -half; x <= half; x++) {
			set(x, 1, from, stairs(look.edge(), Direction.SOUTH, false));
			set(x, 1, from + 1, look.stone().at(x, 1, from + 1));
			set(x, 2, from + 1, stairs(look.edge(), Direction.SOUTH, false));
		}
	}

	/** Free space for the way through a wall. */
	void door(int from, int to) {
		box(-1, 3, from, 1, 6, to, Blocks.AIR);
	}

	/** The floor around the stairs is the same in every temple, and nothing stands on it. */
	void middle() {
		int z = TemplePlan.MIDDLE.getZ();
		form(-6, 2, z - 6, 6, 2, z + 6, (x, y, k) -> get(x, y, k).isAir(), look.floor());
		box(-6, 3, z - 6, 6, 10, z + 6, Blocks.AIR);
	}

	void lantern(int x, int y, int z, Block lantern, boolean hanging) {
		set(x, y, z, lantern.defaultBlockState().setValue(LanternBlock.HANGING, hanging));
	}

	/** A lantern on a chain that begins below {@code top}. */
	void hang(int x, int top, int z, int length, Block lantern) {
		box(x, top - length + 1, z, x, top, z, Blocks.IRON_CHAIN);
		lantern(x, top - length, z, lantern, true);
	}

	static Paint leaves(Block... leaves) {
		Paint paint = Shapes.blend(leaves);
		return (x, y, z) -> {
			BlockState state = paint.at(x, y, z);
			return state.hasProperty(LeavesBlock.PERSISTENT) ? state.setValue(LeavesBlock.PERSISTENT, true) : state;
		};
	}

	/** Vines on the outside of walls: where one begins the next ones hang below it. */
	void vines(int y1, int y2, int longest, double share, Form where) {
		for (int x = -R; x <= R; x++) {
			for (int z = -R; z <= R; z++) {
				for (Direction way : Direction.Plane.HORIZONTAL) {
					for (int y = y2; y >= y1; y--) {
						if (Shapes.chance(x + way.ordinal() * 91, y, z) > share || !free(x, y, z) || Math.abs(x) <= 3 && y < 12 && z < 0 || !where.has(x, y, z) || !full(x + way.getStepX(), y, z + way.getStepZ())) {
							continue;
						}
						BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(way), true);
						int length = 1 + Shapes.hash(x, y, z + 7) % longest;
						for (int i = 0; i < length && y - i > 0 && free(x, y - i, z) && !(Math.abs(x) <= 3 && y - i < 12 && z < 0); i++) {
							set(x, y - i, z, vine);
						}
					}
				}
			}
		}
	}

	boolean full(int x, int y, int z) {
		return get(x, y, z).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	/** Joins stairs, fences, panes and walls with their neighbours, which nobody does while a world is made. */
	void join() {
		for (int x = -R; x <= R; x++) {
			for (int z = -R; z <= R; z++) {
				for (int y = 0; y <= TemplePlan.HEIGHT; y++) {
					BlockState state = get(x, y, z);
					if (state.getBlock() instanceof StairBlock) {
						set(x, y, z, state.setValue(StairBlock.SHAPE, shape(state, x, y, z)));
					} else if (state.getBlock() instanceof CrossCollisionBlock) {
						for (var side : CrossCollisionBlock.PROPERTY_BY_DIRECTION.entrySet()) {
							if (side.getKey().getAxis().isHorizontal()) {
								state = state.setValue(side.getValue(), joins(state, x + side.getKey().getStepX(), y, z + side.getKey().getStepZ()));
							}
						}
						set(x, y, z, state);
					} else if (state.getBlock() instanceof WallBlock) {
						set(x, y, z, wall(state, x, y, z));
					}
				}
			}
		}
	}

	private boolean joins(BlockState state, int x, int y, int z) {
		BlockState next = get(x, y, z);
		boolean same = state.getBlock() instanceof FenceBlock ? next.getBlock() instanceof FenceBlock
				: next.getBlock() instanceof WallBlock || next.getBlock() instanceof CrossCollisionBlock && !(next.getBlock() instanceof FenceBlock);
		return same || !(next.getBlock() instanceof LeavesBlock) && full(x, y, z);
	}

	private BlockState wall(BlockState state, int x, int y, int z) {
		boolean covered = full(x, y + 1, z);
		int sides = 0;
		for (Map.Entry<Direction, net.minecraft.world.level.block.state.properties.EnumProperty<WallSide>> side : WallBlock.PROPERTY_BY_DIRECTION.entrySet()) {
			boolean joined = joins(state, x + side.getKey().getStepX(), y, z + side.getKey().getStepZ());
			state = state.setValue(side.getValue(), !joined ? WallSide.NONE : covered ? WallSide.TALL : WallSide.LOW);
			sides |= joined ? 1 << side.getKey().get2DDataValue() : 0;
		}
		return state.setValue(WallBlock.UP, sides != 5 && sides != 10 || !free(x, y + 1, z) && !covered);
	}

	/** Like the game itself does it. */
	private StairsShape shape(BlockState state, int x, int y, int z) {
		Direction facing = state.getValue(StairBlock.FACING);
		BlockState behind = get(x + facing.getStepX(), y, z + facing.getStepZ());
		if (fits(state, behind)) {
			Direction other = behind.getValue(StairBlock.FACING);
			if (other.getAxis() != facing.getAxis() && corner(state, x, y, z, other.getOpposite())) {
				return other == facing.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
			}
		}
		BlockState front = get(x - facing.getStepX(), y, z - facing.getStepZ());
		if (fits(state, front)) {
			Direction other = front.getValue(StairBlock.FACING);
			if (other.getAxis() != facing.getAxis() && corner(state, x, y, z, other)) {
				return other == facing.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
			}
		}
		return StairsShape.STRAIGHT;
	}

	private static boolean fits(BlockState state, BlockState next) {
		return next.getBlock() instanceof StairBlock && next.getValue(StairBlock.HALF) == state.getValue(StairBlock.HALF);
	}

	private boolean corner(BlockState state, int x, int y, int z, Direction side) {
		BlockState next = get(x + side.getStepX(), y, z + side.getStepZ());
		return !(next.getBlock() instanceof StairBlock) || next.getValue(StairBlock.FACING) != state.getValue(StairBlock.FACING) || next.getValue(StairBlock.HALF) != state.getValue(StairBlock.HALF);
	}
}
