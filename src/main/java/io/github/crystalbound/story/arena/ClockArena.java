package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Horolith's sea of stars: the mirror is the dial of a clock, and wheels of a far larger one float around it. */
public final class ClockArena extends SeaArena {
	private static final Paint COPPER = Shapes.blend(Blocks.WAXED_CUT_COPPER, Blocks.WAXED_COPPER_BLOCK, Blocks.WAXED_CUT_COPPER, Blocks.WAXED_EXPOSED_CUT_COPPER);
	private static final Paint OLD = Shapes.blend(Blocks.WAXED_WEATHERED_CUT_COPPER, Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.WAXED_OXIDIZED_CUT_COPPER);
	private static final Paint GOLD = Shapes.blend(Blocks.BAMBOO_MOSAIC);

	/** @param tilt how far it is turned out of the direction to the middle, and {@code lean} out of the upright */
	private record Wheel(double angle, double far, double high, double radius, int teeth, double tilt, double lean, Paint paint) {
	}

	private static final Wheel[] WHEELS = {
			new Wheel(-1.57, 72, 20, 17, 18, 0, 0.12, COPPER), new Wheel(-1.18, 67, 6, 8, 10, 0.2, -0.1, OLD), new Wheel(-2.05, 66, 33, 9, 11, -0.3, 0.2, GOLD),
			new Wheel(0.1, 70, 12, 12, 14, 0.4, 0.3, OLD), new Wheel(0.75, 68, -14, 9, 11, 0, 1.2, COPPER), new Wheel(1.9, 72, 24, 8, 10, 0.7, -0.4, GOLD),
			new Wheel(2.6, 68, -8, 12, 14, -0.2, 0.9, COPPER), new Wheel(3.35, 70, 16, 10, 12, -0.5, 0.15, OLD)};

	ClockArena() {
		super(Blocks.SEA_LANTERN, GOLD);
	}

	@Override
	public void build(Land land) {
		super.build(land);
		for (Wheel wheel : WHEELS) {
			wheel(land, wheel);
		}
	}

	/** Twelve hours on the edge, four of them longer, and a hub in the middle. */
	@Override
	protected BlockState sign(int x, int z, double radius, double angle) {
		if (radius < 4.5) {
			return radius < 1.5 ? Blocks.SEA_LANTERN.defaultBlockState() : radius > 3.4 ? COPPER.at(x, 0, z) : GOLD.at(x, 0, z);
		}
		if (radius > 44 && radius < 45.4) {
			return COPPER.at(x, 0, z);
		}
		double sector = Math.PI / 6;
		long hour = Math.round(angle / sector);
		double off = Math.abs(angle - hour * sector) * radius;
		boolean large = Math.floorMod(hour, 3) == 0;
		if (radius < 44 && radius > (large ? 33.5 : 40) && off < (large ? 1.5 : 0.8)) {
			return large && off < 0.6 ? GOLD.at(x, 0, z) : COPPER.at(x, 0, z);
		}
		return null;
	}

	/** Teeth, a rim, six spokes and a hub. */
	private static void wheel(Land land, Wheel wheel) {
		Vec at = Vec.polar(wheel.far, wheel.angle, wheel.high);
		double yaw = wheel.angle + wheel.tilt;
		double reach = wheel.radius + 3;
		// The axis, and two directions in the plane of the wheel.
		double nx = Math.cos(yaw) * Math.cos(wheel.lean);
		double ny = Math.sin(wheel.lean);
		double nz = Math.sin(yaw) * Math.cos(wheel.lean);
		double ux = -Math.sin(yaw);
		double uz = Math.cos(yaw);
		double vx = -uz * ny;
		double vy = uz * nx - ux * nz;
		double vz = ux * ny;
		for (int x = Math.max(land.minX, (int) (at.x() - reach)); x <= Math.min(land.maxX, (int) (at.x() + reach)); x++) {
			for (int z = Math.max(land.minZ, (int) (at.z() - reach)); z <= Math.min(land.maxZ, (int) (at.z() + reach)); z++) {
				for (int y = (int) (at.y() - reach); y <= at.y() + reach; y++) {
					double dx = x - at.x();
					double dy = y - at.y();
					double dz = z - at.z();
					double u = dx * ux + dz * uz;
					double v = dx * vx + dy * vy + dz * vz;
					double thick = Math.abs(dx * nx + dy * ny + dz * nz);
					double radius = Math.hypot(u, v);
					if (thick > 1.3 || radius > reach) {
						continue;
					}
					double turn = Math.atan2(v, u) / (Math.PI * 2);
					double tooth = turn * wheel.teeth - Math.floor(turn * wheel.teeth);
					double spoke = Math.abs(turn * 6 - Math.round(turn * 6)) * Math.PI / 3 * radius;
					double rim = wheel.radius * 0.76;
					boolean solid = radius < wheel.radius ? radius > rim || radius < wheel.radius * 0.26 || spoke < wheel.radius * 0.07 + 0.4 : tooth < 0.5 && radius < wheel.radius + 2.2;
					if (solid && radius > 1.2) {
						land.set(x, y, z, wheel.paint.at(x, y, z));
					}
				}
			}
		}
	}
}
