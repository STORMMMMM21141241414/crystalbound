package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Calligrave's land: a floor of written sheets around a red seal, stacks of paper at its edge, folded cranes, and a pale moon behind it. */
public final class PaperArena extends StoryArena {
	private static final int SHEETS = 74;
	private static final Paint WHITE = Shapes.blend(Blocks.CALCITE, Blocks.WHITE_CONCRETE, Blocks.CALCITE, Blocks.DIORITE);
	private static final Paint GREY = Shapes.blend(Blocks.LIGHT_GRAY_CONCRETE, Blocks.POLISHED_DIORITE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.DIORITE);
	private static final Paint INK = Shapes.blend(Blocks.BLACK_CONCRETE, Blocks.POLISHED_BLACKSTONE, Blocks.BLACK_CONCRETE);

	/** Light between two sheets. */
	private static final Paint LAMPS = (x, y, z) -> Shapes.hash(x, y, z) % 6 == 0 ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : GREY.at(x, y, z);

	/** One stack upon the other: thin dark layers between thick pale ones. */
	private static final Paint LAYERS = (x, y, z) -> (Math.floorMod(y + (int) (Shapes.noise(x / 14.0, 3, z / 14.0) * 3), 4) == 0 ? GREY : WHITE).at(x, y, z);

	@Override
	public void build(Land land) {
		island(land, PaperArena::floor, LAYERS, LAYERS, 30);
		ring(34, 46, 0.05, (i, at) -> stack(land, i));
		for (int i = 0; i < 5; i++) {
			double angle = 0.35 + i * Math.PI * 2 / 5;
			crane(land, Vec.polar(43.5, angle, 13 + i % 2 * 5), angle + 1.2, i % 2 == 0 ? 1 : 0.8);
		}
		ring(4, 40.5, 0.95, (i, at) -> pen(land, at, i));
		sheets(land);
		moon(land, Shapes.blend(Blocks.OCHRE_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT, Blocks.OCHRE_FROGLIGHT), Blocks.END_STONE_BRICKS.defaultBlockState());
	}

	/** Sheets on top of each other, some of them written. */
	private static BlockState floor(int x, int y, int z) {
		double radius = Math.hypot(x, z);
		if (radius < 6.4) {
			return seal(x, z, radius);
		}
		for (int i = SHEETS - 1; i >= 0; i--) {
			double out = 4 + 47 * Math.sqrt((i * 31 % SHEETS + 0.5) / SHEETS);
			Vec middle = Vec.polar(out, i * 2.399963, 0);
			double turn = Shapes.chance(i, 1, 50) * Math.PI;
			double dx = x - middle.x();
			double dz = z - middle.z();
			double u = dx * Math.cos(turn) + dz * Math.sin(turn);
			double v = -dx * Math.sin(turn) + dz * Math.cos(turn);
			double wide = 5 + Shapes.chance(i, 2, 50) * 2.5;
			double high = 7 + Shapes.chance(i, 3, 50) * 3;
			if (Math.abs(u) > wide || Math.abs(v) > high) {
				continue;
			}
			if (Math.abs(u) > wide - 0.9 || Math.abs(v) > high - 0.9) {
				return GREY.at(x, y, z);
			}
			// Lines with gaps between the words.
			int row = (int) Math.floor(v + high);
			boolean word = Shapes.chance(i * 7 + row, (int) Math.floor((u + wide) / 1.6), 51) < 0.62;
			if (i % 3 != 0 && Math.abs(u) < wide - 1.6 && Math.abs(v) < high - 2 && row % 3 == 0 && word) {
				return (i % 3 == 1 ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState();
			}
			return (i % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.CALCITE).defaultBlockState();
		}
		return Blocks.SMOOTH_QUARTZ.defaultBlockState();
	}

	/** Pressed into the paper: a crown without a name below it. */
	private static BlockState seal(int x, int z, double radius) {
		boolean ring = radius > 5.4;
		boolean crown = z >= -3 && z <= 2 && Math.abs(x) <= 3 && (z >= 1 || Math.abs(x) % 3 == 0 || z == 0 && Math.abs(x) != 2);
		Block block = ring || crown ? Blocks.SMOOTH_QUARTZ : radius > 4.6 ? Blocks.RED_TERRACOTTA : Shapes.hash(x, 0, z) % 5 == 0 ? Blocks.RED_TERRACOTTA : Blocks.RED_CONCRETE;
		return block.defaultBlockState();
	}

	/** Slabs of paper, none of them exactly above the one below. */
	private static void stack(Land land, int i) {
		double angle = (i + Shapes.chance(i, 4, 7) * 0.7) * Math.PI * 2 / 34;
		// The view to the moon stays open.
		boolean low = Math.sin(angle) < -0.8;
		int layers = low ? 2 + i % 2 : 3 + Shapes.hash(i, 5, 7) % 6;
		Vec at = Vec.polar(44.6 + Shapes.chance(i, 6, 7) * 3, angle, 0);
		if (at.z() > 0 && Math.abs(at.x()) < 9) {
			// The way in
			return;
		}
		int y = 1;
		for (int n = 0; n < layers; n++) {
			double x = at.x() + (Shapes.chance(i, n, 8) - 0.5) * 2.6;
			double z = at.z() + (Shapes.chance(i, n, 9) - 0.5) * 2.6;
			double half = 3.4 - n * 0.22 + Shapes.chance(i, n, 10);
			int thick = 1 + Shapes.hash(i, n, 11) % 2;
			if (Math.hypot(x, z) - half * 1.2 > 39.5) {
				land.box((int) Math.round(x - half), y, (int) Math.round(z - half * 0.8), (int) Math.round(x + half), y + thick - 1, (int) Math.round(z + half * 0.8), n % 3 == 1 ? GREY : WHITE);
				land.box((int) Math.round(x - half + 1), y + thick, (int) Math.round(z - half * 0.8 + 1), (int) Math.round(x + half - 1), y + thick, (int) Math.round(z + half * 0.8 - 1), n % 4 == 2 ? INK : LAMPS);
			}
			y += thick + 1;
		}
	}

	/** Folded out of one sheet: two wings, a neck with a bent head and a tail. */
	private static void crane(Land land, Vec at, double way, double size) {
		double fx = Math.cos(way);
		double fz = Math.sin(way);
		plane(land, at, fx, fz, size);
		Vec head = at.add(fx * 8 * size, 7 * size, fz * 8 * size);
		land.tube(Shapes.bend(at.add(fx * 2 * size, 0, fz * 2 * size), at.add(fx * 5 * size, 4 * size, fz * 5 * size), head), t -> (1.5 - 0.8 * t) * size, 30, WHITE);
		land.tube(Shapes.bend(head, head.add(fx * 1.5, -0.6, fz * 1.5), head.add(fx * 3.4 * size, -2.4 * size, fz * 3.4 * size)), t -> 0.6, 12, INK);
		land.blob(head, 1.1, 0.9, 1.1, 0, (x, y, z) -> y > head.y() ? Blocks.RED_CONCRETE.defaultBlockState() : WHITE.at(x, y, z));
		land.tube(Shapes.bend(at.add(-fx * 2, 0, -fz * 2), at.add(-fx * 5 * size, 2 * size, -fz * 5 * size), at.add(-fx * 9 * size, 6 * size, -fz * 9 * size)), t -> (1.5 - t) * size, 24, GREY);
	}

	/** Both wings, bent at their middle. */
	private static void plane(Land land, Vec at, double fx, double fz, double size) {
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				double dx = x - at.x();
				double dz = z - at.z();
				double along = (dx * fx + dz * fz) / size;
				double side = Math.abs(dx * -fz + dz * fx) / size;
				if (side > 12 || along > 3.4 - side * 0.16 || along < -3.6 + side * 0.4) {
					continue;
				}
				double up = side < 6 ? side * 0.75 : 4.5 - (side - 6) * 0.35;
				int y = (int) Math.round(at.y() + up * size);
				Paint paint = side > 9.5 ? GREY : WHITE;
				land.column(x, z, side < 1.6 ? y - 2 : y - 1, y, paint);
			}
		}
	}

	/** Stands in the ground with its tip down. */
	private static void pen(Land land, Vec foot, int i) {
		double lean = 1.5 + i % 2;
		Vec top = foot.add(foot.x() / 40.5 * lean, 15 + i * 2, foot.z() / 40.5 * lean);
		land.tube(t -> foot.add((top.x() - foot.x()) * t, top.y() * t, (top.z() - foot.z()) * t), t -> t < 0.16 ? 0.5 : 0.75, 50, (x, y, z) -> y < 3 ? Blocks.GOLD_BLOCK.defaultBlockState() : INK.at(x, y, z));
		land.blob(foot, 2.6, 0.7, 2.6, 0.6, INK);
	}

	/** Single sheets that float around the land, some with the light of the stars in their cracks. */
	private static void sheets(Land land) {
		for (int i = 0; i < 46; i++) {
			double angle = i * 2.399963 + 0.4;
			double radius = 50 + Shapes.chance(i, 1, 60) * 8;
			double y = 8 + Shapes.chance(i, 2, 60) * 26;
			Vec at = Vec.polar(radius, angle, y);
			double tiltX = (Shapes.chance(i, 3, 60) - 0.5) * 1.6;
			double tiltZ = (Shapes.chance(i, 4, 60) - 0.5) * 1.6;
			int wide = 2 + Shapes.hash(i, 5, 60) % 3;
			int high = 2 + Shapes.hash(i, 6, 60) % 2;
			for (int dx = -wide; dx <= wide; dx++) {
				for (int dz = -high; dz <= high; dz++) {
					int x = (int) Math.round(at.x()) + dx;
					int z = (int) Math.round(at.z()) + dz;
					int by = (int) Math.round(y + dx * tiltX * 0.6 + dz * tiltZ * 0.6);
					Paint paint = i % 4 == 0 ? INK : i % 3 == 0 ? GREY : WHITE;
					land.set(x, by, z, i % 5 == 1 && Math.abs(dx - dz) < 1 ? Blocks.SEA_LANTERN.defaultBlockState() : paint.at(x, by, z));
				}
			}
		}
	}
}
