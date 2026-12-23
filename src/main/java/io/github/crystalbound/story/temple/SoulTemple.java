package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.state.BlockState;

/** Lethewyn: an island in still water without any walls. One willow is its roof, and pictures nobody remembers stand around it. */
final class SoulTemple implements TempleDesign {
	private static final Paint BARK = Shapes.blend(STRIPPED_WARPED_HYPHAE, WARPED_HYPHAE);
	private static final Paint PALE = Shapes.blend(CALCITE, POLISHED_DIORITE);
	private static final int Z = TemplePlan.MIDDLE.getZ();
	/** Of the crown. */
	private static final double LOW = 19;
	private static final double WIDE = 18;

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Forms f = new Forms(plan);
		f.ground(look.stone());
		// Still water between a rim and the island
		f.box(-18, 1, -14, 18, 1, 14, (x, y, z) -> Math.abs(x) == 18 || Math.abs(z) == 14 ? look.plain().defaultBlockState() : WATER.defaultBlockState());
		for (int x = -18; x <= 18; x += 36) {
			for (int z = -14; z <= 14; z += 28) {
				f.box(x, 1, z, x, 2, z, look.plain());
				f.set(x, 3, z, look.light());
			}
		}
		f.round(0, Z, 1, 1, y -> 11.6, 99, look.stone());
		f.round(0, Z, 2, 2, y -> 10.6, 99, look.floor());
		f.round(0, Z, 2, 2, y -> 10.6, 1, TemplePlan.only(TemplePalette.GOLD));
		f.round(0, Z, 2, 2, y -> 8.2, 0.9, TemplePlan.only(look.light()));
		f.round(0, Z, 2, 2, y -> 7.3, 1, TemplePlan.only(look.plain()));
		for (int[] pad : new int[][] {{-14, -9}, {-15, 1}, {-13, 11}, {14, -5}, {15, 6}, {12, -11}, {13, 12}, {-9, -12}, {-16, -3}, {16, 1}}) {
			f.set(pad[0], 2, pad[1], LILY_PAD);
		}
		willow(f, look);
		pictures(f, look);
		f.entry(2, -8, look.edge(), look.floor());
		for (int side : new int[] {-1, 1}) {
			f.box(side * 2, 2, -12, side * 2, 2, -8, TemplePalette.GOLD);
			f.box(side * 3, 1, -14, side * 3, 2, -13, look.plain());
			weeping(f, look, side * 11, -10);
		}
		gate(f, look);
		f.clear();
		f.round(0, Z, 11, 52, y -> 2.4, 99, TemplePlan.only(AIR));
		plan.beam = 60;
	}

	/** Two trunks grow around the hall and become one crown, with a hole where the light goes up. */
	private static void willow(Forms f, TemplePalette look) {
		for (int side : new int[] {-1, 1}) {
			f.tube(Shapes.bend(new Vec(side * 7, 0, 13), new Vec(side * 13, 12, 10), new Vec(side * 4, 24, 3)), t -> 2.6 - t * 1.2, 90, BARK);
			f.tube(Shapes.bend(new Vec(side * 3, 0, 14), new Vec(side * 2, 13, 13), new Vec(side * 1, 25, 7)), t -> 2.2 - t, 90, BARK);
			for (int n = 0; n < 5; n++) {
				double angle = -0.4 + n * 0.62;
				Vec tip = new Vec(side * Math.cos(angle) * 14, 22 - n % 2 * 2, Z - 1 - Math.sin(angle) * 12);
				f.tube(Shapes.bend(new Vec(side * 5, 20, 5), new Vec(tip.x() * 0.6, 27, tip.z() * 0.6), tip), t -> 1.3 - t * 0.7, 60, BARK);
			}
			for (int n = 0; n < 4; n++) {
				f.tube(Shapes.bend(new Vec(side * 7, 4, 12), new Vec(side * (9 + n * 2), 4, 12 - n), new Vec(side * (11 + n * 1.5), 0, 13 - n * 4)), t -> 1 - t * 0.4, 30, BARK);
			}
		}
		// The crown: flat below, round above
		for (int x = -20; x <= 20; x++) {
			for (int z = -19; z <= 20; z++) {
				double far = Math.hypot(x, (z - 1) * 1.05) / WIDE;
				double hole = Math.hypot(x, z - Z);
				if (far > 1.08 || hole < 3) {
					continue;
				}
				double rough = Shapes.noise(x / 4.0, 3, z / 4.0);
				double top = LOW + 3 + Math.sqrt(Math.max(0, 1.1 - far * far)) * 10 + rough * 3;
				double low = LOW + 6 * Math.sqrt(Math.max(0, 1 - far * far)) - rough * 2;
				for (int y = (int) low; y <= top; y++) {
					if (f.empty(x, y, z) && Shapes.hash(x, y, z) % 11 != 0) {
						f.set(x, y, z, leaf(x, y, z));
					}
				}
				// What hangs down: long outside, short above the hall
				double chance = Shapes.chance(x, 7, z);
				boolean front = Math.abs(x) < 5 && z < 0;
				boolean figure = Math.abs(Math.abs(x) - 11) < 5 && z < -5;
				if (far > 0.72 && chance < 0.42 || hole > 7 && chance < 0.1) {
					int end = (int) (front || figure ? 13 + chance * 9 : far > 0.72 ? 4 + chance * 26 : 13 + chance * 40);
					for (int y = (int) low; y >= end && (f.empty(x, y, z) || y == (int) low); y--) {
						f.set(x, y, z, y == end ? look.light().defaultBlockState() : y < end + 3 ? LIGHT_BLUE_STAINED_GLASS.defaultBlockState() : leaf(x, y, z));
					}
				}
			}
		}
	}

	private static BlockState leaf(int x, int y, int z) {
		int n = Shapes.hash(x, y, z) % 12;
		return n < 5 ? WARPED_WART_BLOCK.defaultBlockState() : n < 9 ? Forms.leaves(SPRUCE_LEAVES) : n < 11 ? CYAN_WOOL.defaultBlockState() : LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
	}

	/** High frames around the hall. In some a face without features is left, others are only dark. */
	private static void pictures(Forms f, TemplePalette look) {
		for (int side : new int[] {-1, 1}) {
			for (int n = 0; n < 4; n++) {
				double angle = 0.72 + n * 0.62;
				double cx = side * Math.sin(angle) * 9.9;
				double cz = Z - Math.cos(angle) * 9.9;
				boolean face = (n + (side < 0 ? 1 : 0)) % 2 == 0;
				for (double u = -2.4; u <= 2.4; u += 0.3) {
					int x = (int) Math.round(cx + side * Math.cos(angle) * u);
					int z = (int) Math.round(cz + Math.sin(angle) * u);
					for (int y = 3; y <= 11; y++) {
						boolean edge = Math.abs(u) > 1.75 || y == 3 || y == 11;
						double v = Math.hypot(u / 1.5, (y - 7.4) / 2.6);
						BlockState state = edge ? TemplePalette.GOLD.defaultBlockState() : face && v < 1 ? PALE.at(x, y, z) : (face ? DARK_PRISMARINE : TINTED_GLASS).defaultBlockState();
						f.set(x, y, z, state);
					}
				}
				f.set((int) Math.round(cx), 12, (int) Math.round(cz), look.light());
			}
		}
		// The last picture shows her: only hair, no face.
		f.box(-3, 3, 12, 3, 14, 12, TemplePalette.GOLD);
		f.box(-2, 4, 12, 2, 13, 12, look.inner());
		f.box(-1, 7, 12, 1, 11, 12, PALE);
		f.box(-2, 4, 11, 2, 13, 11, (x, y, z) -> y >= 11 || Math.abs(x) == 2 && y > 5 || x == 1 && y > 7 ? Forms.leaves(SPRUCE_LEAVES) : null);
		f.set(0, 14, 11, look.light());
		// Slender columns that carry nothing
		for (int side : new int[] {-1, 1}) {
			for (int[] at : new int[][] {{5, -7, 9}, {10, 9, 6}, {15, -4, 7}, {16, 8, 4}}) {
				f.box(side * at[0], 1, at[1], side * at[0], at[2] + (side < 0 ? 2 : 0), at[1], look.pillar());
				f.set(side * at[0], at[2] + (side < 0 ? 3 : 1), at[1], at[0] < 11 ? look.light().defaultBlockState() : look.slab().defaultBlockState());
			}
		}
	}

	/** She stands in the water with her face in her hands, and her hair covers the rest. */
	private static void weeping(Forms f, TemplePalette look, int x, int z) {
		f.round(x, z, 1, 9, y -> 3 - y * 0.16, 99, look.statue());
		f.blob(x, 11, z - 0.6, 1.9, 2.1, 1.9, PALE);
		f.blob(x, 11.7, z + 0.3, 2.5, 2.4, 2.3, (px, py, pz) -> leaf(px, py, pz));
		for (int side : new int[] {-1, 1}) {
			f.tube(Shapes.bend(new Vec(x + side * 2, 9, z), new Vec(x + side * 3, 6.5, z - 2), new Vec(x + side * 0.8, 10, z - 2.4)), t -> 0.75, 24, PALE);
			f.tube(Shapes.bend(new Vec(x + side * 2, 12, z), new Vec(x + side * 3, 9, z), new Vec(x + side * 2.7, 3, z - 0.4)), t -> 0.7, 24, (px, py, pz) -> leaf(px, py, pz));
		}
		f.set(x, 3, z - 3, look.light());
	}

	/** A round gate over the way in. */
	private static void gate(Forms f, TemplePalette look) {
		for (int x = -6; x <= 6; x++) {
			for (int y = 1; y <= 14; y++) {
				double far = Math.hypot(x, y - 6.5);
				if (far > 4.3 && far <= 6 && (y > 2 || Math.abs(x) > 2)) {
					f.box(x, y, -12, x, y, -11, far > 5.2 ? look.stone() : TemplePlan.only(TemplePalette.GOLD));
				}
			}
		}
		f.box(-1, 12, -13, 1, 12, -10, look.plain());
		f.set(0, 13, -12, look.light());
		f.set(0, 13, -11, look.light());
	}
}
