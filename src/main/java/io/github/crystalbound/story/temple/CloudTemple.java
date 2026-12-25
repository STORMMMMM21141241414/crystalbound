package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Block;

/** Skaelor's temple: an open pagoda on a bank of clouds. Steps of cloud wind around its curved roofs up to the ring on its tip. */
final class CloudTemple implements TempleDesign {
	private static final int Z = TemplePlan.MIDDLE.getZ();
	private static final Paint CLOUD = Shapes.blend(WHITE_CONCRETE, SNOW_BLOCK, CALCITE);
	private static final Block TILE = WAXED_OXIDIZED_CUT_COPPER;
	private static final Block TILE_SLAB = WAXED_OXIDIZED_CUT_COPPER_SLAB;

	/** The distance to the middle of an octagon. */
	private static double oct(double x, double z) {
		double a = Math.abs(x);
		double b = Math.abs(z - Z);
		return Math.max(Math.max(a, b), (a + b) / 1.38);
	}

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Mason mason = new Mason(plan, look);
		mason.ground();
		clouds(mason);
		mason.form(1, 1, (x, y, z) -> oct(x, z) <= 14 || Math.abs(x) <= 5 && z >= -13 && z < 0, look.stone());
		mason.form(2, 2, (x, y, z) -> oct(x, z) <= 13 || Math.abs(x) <= 4 && z >= -12 && z < 0, look.stone());
		mason.entrance(4, -14);
		mason.form(3, 24, (x, y, z) -> oct(x, z) <= 12.5 || Math.abs(x) <= 4 && z >= -14 && z < 0 && y < 12, TemplePlan.only(AIR));
		halls(mason, look);
		roof(mason, look, 17.6, 9.5, 12, 18);
		roof(mason, look, 13.6, 7, 22, 27.5);
		roof(mason, look, 10.4, 3, 31, 37);
		tip(mason, look);
		inside(mason, look);
		steps(mason, look);
		gate(mason, look);
		mason.join();
		plan.beam = 26;
	}

	/** Around the foot, open to the front. */
	private void clouds(Mason mason) {
		for (int i = 0; i < 26; i++) {
			double angle = -Math.PI / 2 + 0.55 + i / 25.0 * (Math.PI * 2 - 1.1);
			double size = 2.6 + Shapes.hash(i, 1, 7) % 100 / 45.0;
			double far = 15.2 + i % 2 * 1.4;
			mason.ball(Math.cos(angle) * far * 1.08, 0.8 + i % 3 * 0.6, Z + Math.sin(angle) * far, size + 0.6, size * 0.85, size + 0.6, CLOUD);
		}
	}

	private void halls(Mason mason, TemplePalette look) {
		// Eight pairs of pillars carry the first roof, and one looks out between them.
		for (int i = 0; i < 16; i++) {
			double angle = (i + 0.5) * Math.PI / 8;
			int x = (int) Math.rint(Math.sin(angle) * 11.6);
			int z = Z - (int) Math.rint(Math.cos(angle) * 11.6);
			mason.box(x, 3, z, x, 13, z, look.pillar());
			mason.set(x, 3, z, TemplePalette.GOLD);
			mason.set(x, 11, z, TemplePalette.GOLD);
		}
		mason.form(12, 13, (x, y, z) -> oct(x, z) <= 12.4 && oct(x, z) > 10.6, (x, y, z) -> (y == 12 ? TemplePalette.GOLD : TILE).defaultBlockState());
		// Low walls, but not before the door
		mason.form(3, 3, (x, y, z) -> oct(x, z) <= 12.2 && oct(x, z) > 11.2 && !(z < 0 && Math.abs(x) < 4) && mason.free(x, y, z), TemplePlan.only(DIORITE_WALL));
		// The second and the third floor have walls with windows.
		for (int[] floor : new int[][] {{9, 17, 23}, {6, 26, 32}}) {
			mason.form(floor[1], floor[2], (x, y, z) -> oct(x, z) <= floor[0] + 0.5 && oct(x, z) > floor[0] - 0.6, (x, y, z) -> {
				int along = Math.abs(x) > Math.abs(z - Z) ? z - Z : x;
				return y >= floor[2] - 1 ? TemplePalette.GOLD.defaultBlockState() : Math.floorMod(along, 3) == 0 ? look.pillar().defaultBlockState()
						: y > floor[1] + 1 ? LIGHT_BLUE_STAINED_GLASS.defaultBlockState() : look.inner().at(x, y, z);
			});
		}
	}

	/** Hollow, flat at its edge and steep towards the middle. The corners bend up. */
	private void roof(Mason mason, TemplePalette look, double wide, double inner, double low, double top) {
		Mason.Height height = (x, z) -> {
			double far = oct(x, z);
			if (far > wide || far < inner) {
				return Double.NaN;
			}
			double t = (wide - far) / (wide - inner);
			double angle = Math.atan2(z - Z, x) / (Math.PI / 4);
			double corner = 1 - Math.abs(angle - Math.floor(angle) - 0.5) * 2;
			return low + (top - low) * Math.pow(t, 1.5) + Math.pow(corner, 3) * 2.6 * Math.pow(1 - t, 3);
		};
		mason.skin(height, 2, (x, y, z) -> {
			double far = oct(x, z);
			double angle = Math.atan2(z - Z, x) / (Math.PI / 4);
			boolean ridge = Math.abs(angle - Math.floor(angle) - 0.5) * far < 0.5;
			return far > wide - 1 || ridge ? TemplePalette.GOLD.defaultBlockState() : (Shapes.hash(x, y, z) % 5 == 0 ? WAXED_WEATHERED_CUT_COPPER : TILE).defaultBlockState();
		}, TILE_SLAB);
		// Lanterns below the corners
		for (int i = 0; i < 8; i++) {
			double angle = (i + 0.5) * Math.PI / 4;
			int x = (int) Math.rint(Math.cos(angle) * (wide + 0.1));
			int z = Z + (int) Math.rint(Math.sin(angle) * (wide + 0.1));
			for (int y = (int) top; y > low - 2; y--) {
				if (!mason.free(x, y, z)) {
					while (!mason.free(x, y, z)) {
						y--;
					}
					mason.set(x, y, z, IRON_CHAIN);
					mason.lantern(x, y - 1, z, SOUL_LANTERN, true);
					break;
				}
			}
		}
	}

	private void tip(Mason mason, TemplePalette look) {
		mason.form(37, 38, (x, y, z) -> oct(x, z) <= 3.4, TemplePlan.only(TemplePalette.GOLD));
		mason.box(0, 39, Z, 0, 50, Z, look.pillar());
		mason.ball(0, 40, Z, 1.8, 1.8, 1.8, TemplePlan.only(look.light()));
		mason.box(0, 51, Z, 0, 52, Z, END_ROD);
		// A ring stands around it like a sun.
		mason.form(40, 52, (x, y, z) -> z == Z && Math.abs(Math.hypot(x, y - 46) - 5) < 0.62, (x, y, z) -> (Math.abs(x) == Math.abs(y - 46) || x == 0 || y == 46 ? look.light() : TemplePalette.GOLD).defaultBlockState());
		mason.box(-4, 46, Z, 4, 46, Z, (x, y, z) -> x == 0 ? null : TemplePalette.GOLD.defaultBlockState());
		mason.ball(0, 46, Z, 1.3, 1.3, 1.3, TemplePlan.only(look.light()));
	}

	private void inside(Mason mason, TemplePalette look) {
		mason.form(2, 2, (x, y, z) -> oct(x, z) <= 11, (x, y, z) -> {
			double far = Math.hypot(x, z - Z);
			double turn = Math.atan2(z - Z, x) * 4 / Math.PI + far * 0.35;
			return far > 6.5 && far < 7.4 ? TemplePalette.GOLD.defaultBlockState() : far > 7.4 && Math.floorMod((int) Math.floor(turn), 2) == 0 ? TILE.defaultBlockState() : look.floor().at(x, y, z);
		});
		mason.middle();
		// Clouds drift through the open middle, and lamps hang between them.
		int[][] drifting = {{-4, 14, 5}, {4, 17, -1}, {-3, 21, -2}, {3, 25, 5}, {5, 13, 7}};
		for (int[] at : drifting) {
			mason.ball(at[0], at[1], at[2], 2.6, 1, 1.7, (x, y, z) -> mason.free(x, y, z) ? CLOUD.at(x, y, z) : null);
			mason.ball(at[0] + 1, at[1] + 1, at[2], 1.4, 1, 1.2, (x, y, z) -> mason.free(x, y, z) ? CLOUD.at(x, y, z) : null);
		}
		for (int i = 0; i < 8; i++) {
			double angle = i * Math.PI / 4 + 0.4;
			int x = (int) Math.rint(Math.cos(angle) * 8);
			int z = Z + (int) Math.rint(Math.sin(angle) * 8);
			int top = 13;
			while (top < 24 && mason.free(x, top, z)) {
				top++;
			}
			mason.box(x, 11, z, x, top - 1, z, IRON_CHAIN);
			mason.set(x, 10, z, look.light());
			mason.set(x, 9, z, TILE_SLAB.defaultBlockState().setValue(net.minecraft.world.level.block.SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
		}
		// Bowls of light at the edge
		for (int side = -1; side <= 1; side += 2) {
			for (int z = Z - 4; z <= Z + 4; z += 8) {
				mason.set(side * 9, 3, z, look.plain());
				mason.set(side * 9, 4, z, look.light());
				mason.set(side * 9, 5, z, look.slab());
			}
		}
	}

	/** Small clouds, each higher than the last one. Some carry a lantern. */
	private void steps(Mason mason, TemplePalette look) {
		for (int i = 0; i < 9; i++) {
			double angle = Math.PI * 0.1 + i * 0.72;
			double x = Math.cos(angle) * 18;
			double z = Z - 2 + Math.sin(angle) * 16.5;
			double y = 7 + i * 4.3;
			mason.ball(x, y, z, 3.1, 1.2, 2.6, CLOUD);
			mason.ball(x + 1, y + 1, z, 1.7, 1.1, 1.5, CLOUD);
			mason.ball(x - 1.6, y - 0.6, z + 0.5, 1.6, 1, 1.4, CLOUD);
			if (i % 2 == 1) {
				int px = (int) Math.rint(x) - 1;
				int pz = (int) Math.rint(z);
				int top = (int) y + 2;
				while (!mason.free(px, top, pz)) {
					top++;
				}
				mason.box(px, top, pz, px, top + 1, pz, look.pillar());
				mason.set(px, top + 2, pz, look.light());
				mason.set(px, top + 3, pz, TILE_SLAB);
			}
		}
	}

	/** A gate of two pillars that stands before the steps. */
	private void gate(Mason mason, TemplePalette look) {
		for (int side = -1; side <= 1; side += 2) {
			mason.box(side * 5, 0, -18, side * 5, 9, -18, look.pillar());
			mason.set(side * 5, 0, -18, look.plain());
			mason.set(side * 5, 1, -18, TemplePalette.GOLD);
			mason.set(side * 3, 8, -18, IRON_CHAIN);
			mason.lantern(side * 3, 7, -18, SOUL_LANTERN, true);
		}
		mason.box(-7, 9, -18, 7, 9, -18, look.plain());
		mason.branch(Shapes.bend(new Vec(-9, 13, -18), new Vec(0, 10, -18), new Vec(9, 13, -18)), t -> 0, TemplePlan.only(TILE));
		mason.branch(Shapes.bend(new Vec(-9, 12, -18), new Vec(0, 9, -18), new Vec(9, 12, -18)), t -> 0, TemplePlan.only(TemplePalette.GOLD));
		mason.box(0, 10, -18, 0, 10, -18, look.light());
	}
}
