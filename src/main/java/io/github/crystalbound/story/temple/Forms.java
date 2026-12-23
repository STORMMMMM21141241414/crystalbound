package io.github.crystalbound.story.temple;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Curve;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/** Round and bent forms for the buildings. What reaches beyond the space of a {@link TemplePlan} is left out. */
final class Forms {
	/** In which direction the axle of a wheel points. */
	enum Axle {
		X, Y, Z
	}

	private final TemplePlan plan;

	Forms(TemplePlan plan) {
		this.plan = plan;
	}

	void set(int x, int y, int z, BlockState state) {
		if (state != null && Math.abs(x) <= TemplePlan.REACH && Math.abs(z) <= TemplePlan.REACH && y >= 0 && y <= TemplePlan.HEIGHT) {
			plan.set(x, y, z, state);
		}
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	/** Nothing stands there, or only the landscape. */
	boolean empty(int x, int y, int z) {
		BlockState state = plan.get(x, y, z);
		return state == null || state.isAir();
	}

	void box(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int y = y1; y <= y2; y++) {
				for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
					set(x, y, z, paint.at(x, y, z));
				}
			}
		}
	}

	void box(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		box(x1, y1, z1, x2, y2, z2, TemplePlan.only(block));
	}

	void blob(double cx, double cy, double cz, double rx, double ry, double rz, Paint paint) {
		for (int x = (int) Math.floor(cx - rx); x <= cx + rx + 1; x++) {
			for (int y = (int) Math.floor(cy - ry); y <= cy + ry + 1; y++) {
				for (int z = (int) Math.floor(cz - rz); z <= cz + rz + 1; z++) {
					double u = (x - cx) / rx;
					double v = (y - cy) / ry;
					double w = (z - cz) / rz;
					if (u * u + v * v + w * w <= 1) {
						set(x, y, z, paint.at(x, y, z));
					}
				}
			}
		}
	}

	void blob(Vec at, double radius, Paint paint) {
		blob(at.x(), at.y(), at.z(), radius, radius, radius, paint);
	}

	void tube(Curve curve, DoubleUnaryOperator radius, int steps, Paint paint) {
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			blob(curve.at(t), Math.max(0.5, radius.applyAsDouble(t)), paint);
		}
	}

	void line(Vec from, Vec to, double radius, Paint paint) {
		tube(t -> new Vec(Shapes.mix(from.x(), to.x(), t), Shapes.mix(from.y(), to.y(), t), Shapes.mix(from.z(), to.z(), t)), t -> radius, 60, paint);
	}

	/** A tower, a dome or a floor: {@code radius} by height, {@code thick} from outside to inside. */
	void round(double cx, double cz, int y1, int y2, DoubleUnaryOperator radius, double thick, Paint paint) {
		oval(cx, cz, 1, y1, y2, radius, thick, paint);
	}

	/** {@code deep}: its size along z compared to x. */
	void oval(double cx, double cz, double deep, int y1, int y2, DoubleUnaryOperator radius, double thick, Paint paint) {
		for (int y = y1; y <= y2; y++) {
			double r = radius.applyAsDouble(y);
			for (int x = (int) Math.floor(cx - r); x <= cx + r + 1; x++) {
				for (int z = (int) Math.floor(cz - r * deep); z <= cz + r * deep + 1; z++) {
					double far = Math.hypot(x - cx, (z - cz) / deep);
					if (far <= r && far > r - thick) {
						set(x, y, z, paint.at(x, y, z));
					}
				}
			}
		}
	}

	/** With teeth, a rim, spokes and a hub. {@code turn} in teeth. */
	void wheel(double cx, double cy, double cz, Axle axle, double radius, int thick, int teeth, double turn, Paint rim, Paint spokes) {
		int reach = (int) Math.ceil(radius + 2);
		for (int u = -reach; u <= reach; u++) {
			for (int v = -reach; v <= reach; v++) {
				double far = Math.hypot(u, v);
				double angle = Math.atan2(v, u) / (Math.PI * 2);
				double tooth = (angle * teeth + turn) % 1;
				tooth = tooth < 0 ? tooth + 1 : tooth;
				double spoke = (angle * 6 + turn * 6 / teeth) % 1;
				spoke = Math.abs(spoke - Math.rint(spoke)) / 6 * Math.PI * 2 * far;
				boolean edge = far <= radius && far > radius - Math.max(1.6, radius * 0.28) || far > radius && far <= radius + 1.45 && tooth < 0.5;
				boolean inside = far <= radius && (far < radius * 0.25 + 0.6 || spoke < 0.75);
				if (!edge && !inside) {
					continue;
				}
				for (int k = 0; k < thick; k++) {
					int x = (int) Math.rint(cx + (axle == Axle.X ? k : u));
					int y = (int) Math.rint(cy + (axle == Axle.Y ? k : v));
					int z = (int) Math.rint(cz + (axle == Axle.Z ? k : axle == Axle.X ? u : v));
					set(x, y, z, (edge ? rim : spokes).at(x, y, z));
				}
			}
		}
	}

	/** Hangs from a height down to a lantern or another block. */
	void hang(int x, int from, int z, int to, Block end) {
		for (int y = to + 1; y <= from; y++) {
			set(x, y, z, Blocks.IRON_CHAIN);
		}
		BlockState state = end.defaultBlockState();
		set(x, to, z, state.hasProperty(LanternBlock.HANGING) ? state.setValue(LanternBlock.HANGING, true) : state);
	}

	/** They stay without a tree. */
	static BlockState leaves(Block leaves) {
		return leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	}

	static BlockState stairs(Block stairs, Direction up, boolean hanging) {
		return stairs.defaultBlockState().setValue(StairBlock.FACING, up).setValue(StairBlock.HALF, hanging ? Half.TOP : Half.BOTTOM);
	}

	/** Empty space on a ground, for everything above it. */
	void ground(Paint stone) {
		box(-TemplePlan.WIDE, 1, -TemplePlan.DEEP, TemplePlan.WIDE, TemplePlan.HEIGHT, TemplePlan.DEEP, Blocks.AIR);
		box(-TemplePlan.WIDE, 0, -TemplePlan.DEEP, TemplePlan.WIDE, 0, TemplePlan.DEEP, stone);
	}

	/** Two steps before the door, then the floor of the hall as far as {@code to}. */
	void entry(int wide, int to, Block stairs, Paint floor) {
		int z = -TemplePlan.DEEP;
		box(-wide, 1, z, wide, 8, to, Blocks.AIR);
		box(-wide, 1, z, wide, 1, z, (x, y, k) -> stairs(stairs, Direction.SOUTH, false));
		box(-wide, 1, z + 1, wide, 1, to, floor);
		box(-wide, 2, z + 1, wide, 2, z + 1, (x, y, k) -> stairs(stairs, Direction.SOUTH, false));
		box(-wide, 2, z + 2, wide, 2, to, floor);
	}

	/** Keeps the place of the stairs and the way to it free, whatever has been built there. */
	void clear() {
		int mx = TemplePlan.MIDDLE.getX();
		int mz = TemplePlan.MIDDLE.getZ();
		for (int x = -6; x <= 6; x++) {
			for (int z = -6; z <= 6; z++) {
				if (Math.hypot(x, z) < 6.2) {
					box(mx + x, 3, mz + z, mx + x, 10, mz + z, Blocks.AIR);
				}
			}
		}
		box(-1, 3, -TemplePlan.DEEP, 1, 6, -4, Blocks.AIR);
	}
}
