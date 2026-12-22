package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Titan Boneyard: the arena lies inside the rib cage of a titan. Its open jaws are the gate, and its spine leads into the desert. */
public final class TitanBones extends Exterior {
	private static final double EDGE = 74;
	private final Paint bone = stains(5, Blocks.BONE_BLOCK, Blocks.CALCITE, Blocks.BONE_BLOCK, Blocks.BONE_BLOCK, Blocks.WHITE_TERRACOTTA);
	private final Paint sand = blend(Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE);
	private final Paint tooth = blend(Blocks.SMOOTH_QUARTZ, Blocks.CALCITE);

	public TitanBones(ArenaSite site) {
		super(site, EDGE);
		for (int i = -4; i <= 4; i++) {
			rib(i, 1);
			rib(i, -1);
		}
		pelvis();
		for (int along = 78; along <= 108; along += 6) {
			vertebra(along);
		}
		skull();
		hand(-Math.PI * 0.75 + 0.06, 1);
		hand(Math.PI * 0.75, -1);
	}

	/** The ribs rise beside the arena and bend together over it, but they leave a gap from the head to the tail. */
	private void rib(int index, int side) {
		double x = index * 15.5;
		double foot = Math.sqrt(88 * 88 - x * x) - 2;
		double high = 70 * Math.sqrt(1 - Math.pow(x / 105, 2));
		boolean broken = index == 2 && side < 0 || index == -3 && side > 0;
		double end = broken ? 0.55 : Math.toRadians(78);
		double lean = index * 0.9;
		curve(t -> {
			double turn = end * t;
			return new Vec(x + lean * Math.sin(turn) * 2, -6 + (high + 6) * Math.sin(turn), side * foot * Math.pow(Math.cos(turn), 0.92));
		}, t -> 3.7 - (broken ? 0.9 : 2.2) * t, 22, bone);
		if (broken) {
			// What broke off lies on the ground.
			double y = ground(94, Math.atan2(side * 90, x)) + 2;
			curve(bend(new Vec(x - 14, y, side * 86), new Vec(x, y + 7, side * 92), new Vec(x + 16, y, side * 80)), taper(2.8, 1.4), 8, bone);
		}
	}

	private void pelvis() {
		for (int side = -1; side <= 1; side += 2) {
			int s = side;
			// Two wide wings that open towards the ribs.
			Vec at = new Vec(-84, 8, 17 * side);
			part(at.x() - 14, -6, at.z() - 16, at.x() + 14, 34, at.z() + 16, (x, y, z) -> {
				double out = (z - at.z()) * s;
				double i = (x - at.x()) / 13;
				double j = (y - 12) / 19.0;
				double bowl = 8 * i * i + 6 * j * j - 6;
				boolean hole = Math.hypot(x - at.x() - 1, (y - 6) * 0.8) < 3.4;
				return i * i + j * j < 1 && Math.abs(out - bowl) < 2.2 && !hole ? bone.at(x, y, z) : null;
			});
			curve(bend(new Vec(-88, 2, 6 * side), new Vec(-92, 9, 14 * side), new Vec(-86, 12, 20 * side)), taper(3, 3), 6, bone);
			// The thigh bone points away.
			Vec hip = new Vec(-84, 5, 22 * side);
			Vec knee = Vec.polar(100, Math.atan2(52 * side, -84), 6);
			rod(hip, 2.4, knee, 2.6, bone);
			ball(hip, 4.6, 4.4, 4.6, bone);
			ball(knee.add(0, 0, 2), 4, 3.6, 3.6, bone);
			ball(knee.add(1, 0, -3), 4, 3.6, 3.6, bone);
		}
	}

	/** One can walk over the bodies of the vertebrae. Their side arms bend up like a fence of horns. */
	private void vertebra(int along) {
		int y = roadAt(2, along);
		double size = 1 - (along - 78) / 75.0;
		Vec at = new Vec(-along, y - 5 * size, 0);
		rod(at.add(-1.6, 0, 0), 5.4 * size, at.add(1.6, 0, 0), 5.4 * size, bone);
		for (int side = -1; side <= 1; side += 2) {
			double high = 13 * size;
			curve(bend(at.add(0, 2, 4 * side * size), at.add(-2, 3, 14 * side * size), at.add(-3, 6 + high, 11 * side * size)), taper(2 * size + 0.4, 0.6), 9, bone);
		}
	}

	private void skull() {
		Frame f = Frame.at(new Vec(70, 0, 0), 0);
		// Brain case and snout.
		part(f, -4, -3, -20, 38, 44, 20, (u, v, w) -> {
			double side = Math.abs(w);
			double head = Math.pow((u - 11) / 15.5, 2) + Math.pow((v - 24) / 15, 2) + Math.pow(w / 17.5, 2);
			double t = Math.clamp((u - 12) / 25, 0, 1);
			double wide = 14.5 - 5 * t + 1.2 * Math.sin(t * 9);
			double top = 32 - 10 * Math.pow(t, 0.8);
			boolean snout = u > 10 && u < 37 && v > 12.5 - 1.5 * t && v < top - side * side * 0.05 && side < wide;
			if (head > 1 && !snout) {
				return null;
			}
			if (v < 13 && side < 11 && head <= 1 && Math.hypot(side, Math.max(0, v - 5)) < 9.5) {
				return AIR;
			}
			double eye = Math.pow((u - 19) / 5.2, 2) + Math.pow((v - 25.5) / 4.6, 2);
			if (eye < 1 && side > 7) {
				return side < 8.2 ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : AIR;
			}
			if (u > 31 && Math.hypot(side - 2.8, (v - 20) * 0.7) < 1.9) {
				return AIR;
			}
			Vec p = f.point(u, v, w);
			boolean seam = side < 0.6 && u < 22 && v > 30;
			return seam ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : bone.at((int) p.x(), (int) p.y(), (int) p.z());
		});
		for (int side = -1; side <= 1; side += 2) {
			// Brow, cheek, horn and the lower jaw, which lies open on the ground.
			rod(f.point(13, 32, 13 * side), 2.4, f.point(26, 30, 11.5 * side), 1.5, bone);
			curve(bend(f.point(26, 16, 12.5 * side), f.point(16, 13, 20 * side), f.point(4, 20, 16 * side)), taper(2, 2.4), 7, bone);
			curve(bend(f.point(3, 30, 14 * side), f.point(-10, 34, 44 * side), f.point(16, 62, 38 * side)), taper(4.6, 0.5), 18, tooth);
			curve(bend(f.point(3, 14, 15 * side), f.point(6, -3, 15 * side), f.point(20, 0, 12.5 * side)), taper(2.8, 2.6), 8, bone);
			rod(f.point(20, 0, 12.5 * side), 2.6, f.point(37, -1, 8.5 * side), 2, bone);
			for (int i = 0; i < 7; i++) {
				double u = 14 + i * 3.6;
				double wide = 14 - 5 * (u - 12) / 25;
				double length = i == 5 ? 7.5 : 4.2;
				rod(f.point(u, 13, (wide - 1.6) * side), 1.4, f.point(u + 0.6, 13 - length, (wide - 2.2) * side), 0.3, tooth);
				if (i > 0) {
					double low = 12.5 - 4 * (u - 20) / 17;
					rod(f.point(u + 1.6, 1, low * side), 1.3, f.point(u + 1.6, i == 6 ? 7.5 : 5, (low - 0.3) * side), 0.3, tooth);
				}
			}
			for (int w = 5; w <= 8; w += 3) {
				rod(f.point(35, 12, w * side), 1.3, f.point(35.5, 8, w * side), 0.4, tooth);
			}
		}
	}

	/** Fingers that reach out of the sand. */
	private void hand(double a, int side) {
		double r = 93;
		Vec palm = Vec.polar(r, a, ground(r, a) - 1);
		ball(palm, 7, 4, 7, bone);
		for (int i = 0; i < 5; i++) {
			double way = a + side * (i - 2) * 0.62;
			double length = i == 0 ? 0.65 : 1 - Math.abs(i - 2.4) * 0.12;
			Vec base = palm.add(Math.cos(way) * 6, 1, Math.sin(way) * 6);
			Vec first = palm.add(Math.cos(way) * 10, 13 * length, Math.sin(way) * 10);
			Vec second = palm.add(Math.cos(way) * 9, 22 * length, Math.sin(way) * 9);
			Vec tip = palm.add(Math.cos(way) * 3, 27 * length, Math.sin(way) * 3);
			rod(base, 1.8, first, 1.5, bone);
			rod(first, 1.5, second, 1.3, bone);
			rod(second, 1.2, tip, 0.5, tooth);
			ball(first, 2.3, 2.3, 2.3, bone);
			ball(second, 2, 2, 2, bone);
		}
	}

	// ---- ground ----
	@Override
	public boolean open(int gate) {
		return gate == 0 || gate == 2;
	}

	/** Old stands, half buried by the dunes. */
	@Override
	protected int ring(int x, int z, double r, double a) {
		return Math.max(2 + (int) ((r - MOAT) / 3), dune(x, z, r));
	}

	private int dune(double x, double z, double r) {
		return (int) (11 * noise(x / 15, 6, z / 15) * smooth((r - 48) / 18) + 2.5 * Math.sin(x / 6 + z / 9) * smooth((r - 56) / 10));
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		int row = 2 + (int) ((r - MOAT) / 3);
		if (dune(x, z, r) >= row) {
			return (depth == 0 ? Blocks.SAND : Blocks.SANDSTONE).defaultBlockState();
		}
		return depth == 0 && row % 3 == 0 ? look.accent().defaultBlockState() : depth == 0 && (r - MOAT) % 3 < 1 ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : sand.at(x, y, z);
	}

	@Override
	protected double land(double r, double a) {
		double gate = Math.min(1, Math.max(0, Math.abs(Math.sin(a)) * r - 9) / 14);
		return dune(Math.cos(a) * r, Math.sin(a) * r, r) * 0.9 * gate * (1 - smooth((r - 84) / 20));
	}

	@Override
	protected int headroom(double along, int across) {
		return along < EDGE ? 11 - Math.max(0, across - 1) : 6;
	}

	@Override
	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		return x > 0 ? (across == ROAD ? Blocks.CHISELED_SANDSTONE : Blocks.CUT_SANDSTONE).defaultBlockState()
				: along > 76 && along % 6 != 3 ? bone.at(x, y, z) : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
	}

	@Override
	protected Block stairs() {
		return Blocks.SMOOTH_SANDSTONE_STAIRS;
	}
}
