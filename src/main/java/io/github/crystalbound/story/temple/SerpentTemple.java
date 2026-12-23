package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Curve;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.state.BlockState;

/** Vipressa: a cobra as large as a hill lies around its nest and rears up over it. One walks in through a mouth. */
final class SerpentTemple implements TempleDesign {
	private static final Paint BACK = Shapes.blend(GREEN_TERRACOTTA, MOSS_BLOCK, GREEN_CONCRETE);
	private static final Paint STRIPE = Shapes.blend(LIME_TERRACOTTA, MOSS_BLOCK);
	private static final Paint BELLY = Shapes.blend(END_STONE_BRICKS, SMOOTH_SANDSTONE, BONE_BLOCK);
	private static final Paint ROOT = Shapes.blend(MANGROVE_WOOD, MUDDY_MANGROVE_ROOTS);
	private static final Paint BONE = TemplePlan.only(BONE_BLOCK);
	/** Of the hall. */
	private static final double WIDE = 11.4;
	private static final double DEEP = 9.2;
	private static final double HIGH = 17;
	private static final double MIDDLE = 0.4;
	private static final double TURNS = 4.6;

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Forms f = new Forms(plan);
		f.ground(look.path());
		f.oval(0, 0, 0.78, 1, 1, y -> 17.8, 99, look.stone());
		f.oval(0, 0, 0.78, 2, 2, y -> 16.6, 99, look.stone());
		// Venom around the nest
		f.oval(0, 0, 0.78, 1, 1, y -> 16.7, 1, (x, y, z) -> look.light().defaultBlockState());
		f.oval(0, 0, 0.78, 2, 2, y -> 17.8, 1.5, (x, y, z) -> LIME_STAINED_GLASS.defaultBlockState());
		f.oval(0, 0, 0.78, 2, 2, y -> 18.4, 0.8, look.stone());
		f.box(-18, 1, -14, 18, 2, 14, (x, y, z) -> f.empty(x, y, z) && Shapes.noise(x / 3.0, y, z / 3.0) > 0.35 + y * 0.1 ? look.stone().at(x, y, z) : null);

		// The nest
		shell(f, 1.8, look.stone());
		// Its body: every turn is a little smaller.
		Curve body = SerpentTemple::body;
		f.tube(body, t -> t < 0.12 ? 0.8 + t * 13 : 2.4 - t * 0.4, 900, SerpentTemple::scales);
		shell(f, 0.9, look.inner());
		hollow(f);
		neck(f, look);
		trees(f, look);
		inside(f, look);
		mouth(f, plan, look);
		f.clear();
		plan.beam = 14;
	}

	private static Vec body(double t) {
		double angle = Math.PI * 2 * (t * TURNS + 0.33);
		double in = Shapes.smooth(t) * 0.35 + t * 0.65;
		return new Vec(Math.sin(angle) * Shapes.mix(14.4, 4, in), 4.2 + t * 18.5, -Math.cos(angle) * Shapes.mix(11.2, 3.6, in) + 0.3);
	}

	/** A net of light scales on a dark back. */
	private static BlockState scales(int x, int y, int z) {
		int along = (int) Math.round(Math.atan2(x, z) * 9);
		return Math.floorMod(along + y, 6) == 0 || Math.floorMod(along - y, 6) == 0 ? STRIPE.at(x, y, z) : BACK.at(x, y, z);
	}

	private static void shell(Forms f, double thick, Paint paint) {
		f.blob(0, 2, MIDDLE, WIDE + thick, HIGH + thick, DEEP + thick, (x, y, z) -> y < 3 ? null : paint.at(x, y, z));
	}

	private static void hollow(Forms f) {
		f.blob(0, 2, MIDDLE, WIDE, HIGH, DEEP, (x, y, z) -> y < 3 ? null : TemplePlan.AIR);
	}

	/** It rises from the last turn, spreads its hood and looks down at whoever comes. */
	private static void neck(Forms f, TemplePalette look) {
		Vec from = body(1);
		f.blob(0, 20.5, 0.5, 5, 3, 4.5, SerpentTemple::scales);
		f.tube(Shapes.bend(from, new Vec(0, 27, 8), new Vec(0, 34, 1.5)), t -> 2.3, 80, SerpentTemple::scales);
		f.tube(Shapes.bend(new Vec(0, 34, 1.5), new Vec(0, 41, -1), new Vec(0, 42, -6)), t -> 2.2, 50, SerpentTemple::scales);
		for (int x = -8; x <= 8; x++) {
			for (int y = 23; y <= 42; y++) {
				double wide = y < 34 ? 7.6 * Shapes.smooth((y - 22) / 11.0) : 7.6 * Math.sqrt(Math.max(0, 1 - Math.pow((y - 34) / 8.5, 2)));
				if (Math.abs(x) > wide) {
					continue;
				}
				int z = (int) Math.round(1.2 - Math.abs(x) * 0.28 + Math.abs(y - 33) * 0.08);
				// Two eyes on the hood
				double eye = Math.hypot(Math.abs(x) - 4.3, (y - 35) * 0.8);
				BlockState front = eye < 0.9 ? look.light().defaultBlockState() : eye < 2.1 ? BLACK_TERRACOTTA.defaultBlockState() : eye < 3 ? TemplePalette.GOLD.defaultBlockState()
						: Math.abs(x) <= 2 ? (Math.floorMod(y, 3) == 0 ? TemplePalette.GOLD.defaultBlockState() : BELLY.at(x, y, z)) : Math.abs(x) > wide - 1.2 ? STRIPE.at(x, y, z) : scales(x, y, z);
				f.set(x, y, z - 1, front);
				f.set(x, y, z, scales(x, y, z));
				f.set(x, y, z + 1, scales(x, y, z + 1));
			}
		}
		for (int y = 24; y <= 33; y++) {
			f.box(-1, y, -1, 1, y, 0, Math.floorMod(y, 3) == 0 ? TemplePlan.only(TemplePalette.GOLD) : BELLY);
		}
		head(f, look, 43, -8, 1);
	}

	/** Seen from the front it looks to the north. {@code y} is the middle of the skull. */
	private static void head(Forms f, TemplePalette look, int y, int z, int turn) {
		f.blob(0, y, z + 1, 3.6, 2.4, 4, SerpentTemple::scales);
		f.blob(0, y - 0.3, z - 2.5, 2.6, 1.6, 3.2, SerpentTemple::scales);
		f.blob(0, y - 3, z - 0.5, 2.3, 1.1, 3.8, BELLY);
		f.box(-1, y - 2, z - 4, 1, y - 2, z, RED_TERRACOTTA);
		for (int side : new int[] {-1, 1}) {
			f.box(side * 3, y + 1, z - 1, side * 3, y + 1, z, look.light());
			f.box(side * 3, y + 2, z - 2, side * 3, y + 2, z + 1, TemplePalette.GOLD);
			f.set(side, y, z - 6, BLACK_TERRACOTTA);
			f.box(side * 2, y - 3, z - 4, side * 2, y - 2, z - 4, SMOOTH_QUARTZ);
		}
		f.box(0, y - 3, z - 6, 0, y - 3, z - 4, RED_CONCRETE);
		f.set(-1, y - 4, z - 7, RED_CONCRETE);
		f.set(1, y - 4, z - 7, RED_CONCRETE);
	}

	/** The door: an upper jaw with fangs hangs over the way, the tongue lies on the steps. */
	private static void mouth(Forms f, TemplePlan plan, TemplePalette look) {
		f.blob(0, 8.5, -9.5, 6.2, 4.4, 4.6, (x, y, z) -> y < 7 ? null : scales(x, y, z));
		f.blob(0, 8, -12.5, 4.8, 2.6, 4, (x, y, z) -> y < 7 ? null : scales(x, y, z));
		for (int side : new int[] {-1, 1}) {
			f.tube(Shapes.bend(new Vec(side * 5, 7, -8), new Vec(side * 5.5, 2, -10), new Vec(side * 3.6, 3, -14)), t -> 1.4 - t * 0.3, 40, SerpentTemple::scales);
			f.blob(side * 4, 11, -11, 1.8, 1.8, 1.8, TemplePlan.only(TemplePalette.GOLD));
			f.blob(side * 4.3, 11, -12, 1.4, 1.2, 1.4, TemplePlan.only(look.light()));
			f.box(side * 4, 10, -13, side * 4, 12, -13, BLACK_TERRACOTTA);
			f.box(side, 9, -16, side, 9, -16, BLACK_TERRACOTTA);
			// Fangs and teeth
			f.box(side * 3, 4, -15, side * 3, 6, -15, SMOOTH_QUARTZ);
			f.box(side * 3, 6, -14, side * 3, 6, -14, SMOOTH_QUARTZ);
			f.set(side * 3, 3, -15, POINTED_DRIPSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.PointedDripstoneBlock.TIP_DIRECTION, net.minecraft.core.Direction.DOWN));
			for (int z = -13; z <= -9; z += 2) {
				f.set(side * 3, 6, z, SMOOTH_QUARTZ);
				f.set(side * 3, 4, z, SMOOTH_QUARTZ);
			}
			f.box(side * 2, 3, -10, side * 3, 7, -9, look.inner());
			// A smaller snake with a light beside the way
			Vec foot = new Vec(side * 12, 0, -18);
			f.tube(Shapes.bend(foot, new Vec(side * 13, 8, -14), new Vec(side * 10, 7, -18)), t -> 1.5 - t * 0.5, 40, SerpentTemple::scales);
			f.blob(side * 10, 7, -18.5, 1.6, 1.2, 1.8, SerpentTemple::scales);
			f.set(side * 10, 5, -20, look.light());
			f.set(side * 10, 6, -20, BLACK_TERRACOTTA);
		}
		f.entry(2, -9, look.edge(), look.floor());
		f.box(-2, 7, -14, 2, 7, -9, RED_TERRACOTTA);
		f.box(-1, 1, -13, 1, 1, -13, RED_TERRACOTTA);
		f.box(-1, 2, -12, 1, 2, -7, RED_CONCRETE);
	}

	/** Mangroves have grown over the oldest coils. */
	private static void trees(Forms f, TemplePalette look) {
		double[][] at = {{-14, 11, 15}, {15, 9, 19}, {14.5, -9, 10}};
		for (int i = 0; i < at.length; i++) {
			double x = at[i][0];
			double z = at[i][1];
			double high = at[i][2];
			for (int n = 0; n < 6; n++) {
				double angle = n * Math.PI / 3 + i;
				f.tube(Shapes.bend(new Vec(x + Math.cos(angle) * 4.2, 0, z + Math.sin(angle) * 3.4), new Vec(x + Math.cos(angle) * 3, 5, z + Math.sin(angle) * 2.6), new Vec(x, 7, z)), t -> 0.6, 30, ROOT);
			}
			f.line(new Vec(x, 6, z), new Vec(x, high, z), 1, ROOT);
			f.blob(x, high + 1, z, 5, 2.4, 4.6, (px, py, pz) -> f.empty(px, py, pz) && Shapes.hash(px, py, pz) % 7 != 0 ? Forms.leaves(MANGROVE_LEAVES) : null);
			for (int n = 0; n < 9; n++) {
				double angle = n * 2.4;
				int px = (int) Math.round(x + Math.cos(angle) * 4);
				int pz = (int) Math.round(z + Math.sin(angle) * 3.6);
				for (int y = (int) high; y > high - 2 - Shapes.hash(n, i, 3) % 4 && f.empty(px, y, pz); y--) {
					f.set(px, y, pz, Forms.leaves(MANGROVE_LEAVES));
				}
			}
		}
		// Roots creep over the back.
		for (int i = 0; i < 5; i++) {
			double angle = -1 + i * 0.5;
			Vec foot = new Vec(Math.sin(angle) * 17, 1, Math.cos(angle) * 13.6);
			f.tube(Shapes.bend(foot, new Vec(foot.x(), 14, foot.z() * 0.95), new Vec(Math.sin(angle) * 6, 19 + i % 2 * 3, Math.cos(angle) * 6)), t -> 1 - t * 0.4, 50, ROOT);
		}
	}

	private static void inside(Forms f, TemplePalette look) {
		hollow(f);
		// A spiral of scales on the floor
		f.oval(0, MIDDLE, DEEP / WIDE, 2, 2, y -> WIDE + 1, 99, (x, y, z) -> {
			int k = z - TemplePlan.MIDDLE.getZ();
			double far = Math.hypot(x, k);
			double turn = far / 3.4 - Math.atan2(x, k) / (Math.PI * 2);
			turn -= Math.floor(turn);
			return turn < 0.18 ? TemplePalette.GOLD.defaultBlockState() : turn < 0.62 ? BACK.at(x, y, z) : look.floor().at(x, y, z);
		});
		// Ribs, as if one stood inside of it
		for (int i = 0; i < 10; i++) {
			double angle = (i + 0.5) * Math.PI * 2 / 10;
			for (int n = 0; n <= 60; n++) {
				double up = n / 60.0 * Math.PI / 2;
				double x = Math.sin(angle) * WIDE * Math.cos(up) * 0.97;
				double z = MIDDLE + Math.cos(angle) * DEEP * Math.cos(up) * 0.97;
				if (Math.abs(x) > 2.6 || z > 0) {
					f.blob(x, 2.6 + Math.sin(up) * (HIGH - 1), z, 0.85, 0.85, 0.85, n > 20 && n < 23 ? TemplePlan.only(look.light()) : BONE);
				}
			}
		}
		// Its spine runs along the ceiling
		for (int n = 0; n <= 60; n++) {
			double up = 0.8 + n / 60.0 * (Math.PI - 1.6);
			f.blob(0, 2.6 + Math.sin(up) * (HIGH - 0.8), MIDDLE - Math.cos(up) * DEEP, 1.2, 1, 1, n % 6 < 3 ? BONE : TemplePlan.only(TemplePalette.GOLD));
		}
		// Eyes in the walls watch the hall.
		for (int side : new int[] {-1, 1}) {
			for (double z : new double[] {-3.4, 3.8}) {
				double wide = WIDE * Math.sqrt(1 - Math.pow((z - MIDDLE) / DEEP, 2) - 0.13);
				f.blob(side * wide, 8, z, 1, 1.7, 2, TemplePlan.only(TemplePalette.GOLD));
				f.blob(side * (wide - 0.4), 8, z, 1, 1.1, 1.3, TemplePlan.only(look.light()));
				f.box((int) Math.round(side * (wide - 1)), 7, (int) Math.round(z), (int) Math.round(side * (wide - 1)), 9, (int) Math.round(z), BLACK_TERRACOTTA);
			}
			// Eggs in the corners
			for (int n = 0; n < 5; n++) {
				double x = side * (7.4 + n % 3 * 1.4);
				double z = n < 3 ? -4.8 + n * 0.8 : 5.4 + n % 2;
				f.blob(x, 3.4, z, 0.9, 1.4, 0.9, n % 2 == 0 ? TemplePlan.only(look.light()) : BELLY);
			}
		}
		// The back wall: a great snake of gold winds up.
		for (int y = 3; y <= 13; y++) {
			double z = MIDDLE + DEEP * Math.sqrt(Math.max(0, 1 - Math.pow((y - 2) / HIGH, 2)));
			int x = (int) Math.round(Math.sin(y * 0.9) * 2.4);
			f.box(x - 1, y, (int) Math.floor(z) , x + 1, y, (int) Math.floor(z) + 1, TemplePalette.GOLD);
		}
		f.box(-3, 3, 8, 3, 3, 9, look.stone());
	}
}
