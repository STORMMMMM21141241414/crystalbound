package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;

/** Tzakuru's temple: a stepped pyramid that the jungle has taken back. One enters through the mouth of an idol with a crown of feathers. */
final class JadeTemple implements TempleDesign {
	private static final int Z = 0;
	private static final int STEP = 5;
	private static final int STEPS = 4;
	private static final int SHRINE = STEP * STEPS;
	private static final Paint JADE = Shapes.blend(WAXED_OXIDIZED_CUT_COPPER, WAXED_OXIDIZED_CUT_COPPER, PRISMARINE_BRICKS);
	private static final Paint STONE = Shapes.blend(MOSSY_STONE_BRICKS, STONE_BRICKS, MOSSY_COBBLESTONE, CRACKED_STONE_BRICKS);

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Mason mason = new Mason(plan, look);
		mason.ground();
		pyramid(mason, look);
		shrine(mason, look);
		hall(mason, look);
		idol(mason, look);
		trees(mason);
		fires(mason, look);
		mason.vines(3, 40, 7, 0.022, (x, y, z) -> y > SHRINE || Math.abs(x) > 12 || z > 11 || z < -9 && Math.abs(x) > 7);
		mason.join();
		plan.beam = 11;
	}

	private void pyramid(Mason mason, TemplePalette look) {
		for (int i = 0; i < STEPS; i++) {
			int x = 18 - i * 2;
			int z = 14 - i * 2;
			int low = i * STEP + 1;
			int top = low + STEP - 1;
			mason.box(-x, low, -z, x, top, z, STONE);
			// A band of jade below the edge, and signs in it
			mason.form(low, top, (px, y, pz) -> Math.abs(px) == x && Math.abs(pz) <= z || Math.abs(pz) == z && Math.abs(px) <= x, (px, y, pz) -> {
				int along = Math.abs(pz) == z ? px : pz;
				boolean corner = Math.abs(px) >= x - 1 && Math.abs(pz) >= z - 1;
				if (corner || y == low) {
					return look.plain().defaultBlockState();
				}
				if (y == top - 1) {
					return Math.floorMod(along, 4) == 0 ? TemplePalette.GOLD.defaultBlockState() : JADE.at(px, y, pz);
				}
				return y == low + 2 && Math.floorMod(along, 6) == 3 || y == low + 1 && Math.floorMod(along, 6) != 3 && Math.floorMod(along, 6) != 0 ? DARK_PRISMARINE.defaultBlockState() : STONE.at(px, y, pz);
			});
			mason.trim(top, (px, y, pz) -> Math.abs(px) <= x + 1 && Math.abs(pz) <= z + 1 && (Math.abs(px) == x + 1 || Math.abs(pz) == z + 1), 0, 0, look.edge(), true);
			mason.box(-x - 1, top + 1, -z - 1, x + 1, top + 1, z + 1, (px, y, pz) -> Math.abs(px) == x + 1 || Math.abs(pz) == z + 1 ? look.slab().defaultBlockState() : null);
		}
		// Steep stairs on both sides up to the shrine
		for (int side = -1; side <= 1; side += 2) {
			for (int y = 1; y <= SHRINE; y++) {
				double out = 20.4 - (y - 1) * 0.475;
				int x = (int) out;
				for (int z = Z - 3; z <= Z + 3; z++) {
					boolean rail = Math.abs(z - Z) == 3;
					mason.box(Math.min(side * 9, side * x), y, z, Math.max(side * 9, side * x), y, z, rail ? (y % 5 == 0 ? TemplePlan.only(TemplePalette.GOLD) : TemplePlan.only(look.plain())) : STONE);
					mason.set(side * x, y, z, rail ? look.plain().defaultBlockState() : Mason.stairs(look.edge(), side > 0 ? Direction.WEST : Direction.EAST, false));
				}
			}
		}
	}

	/** The small house on top, with a comb of jade on its roof. */
	private void shrine(Mason mason, TemplePalette look) {
		int y = SHRINE + 1;
		mason.box(-9, y, -6, 9, y, 6, look.plain());
		mason.box(-8, y + 1, -5, 8, y + 7, 5, STONE);
		mason.box(-7, y + 1, -4, 7, y + 7, 4, AIR);
		for (int x = -5; x <= 5; x += 5) {
			mason.box(x - 1, y + 1, -5, x + 1, y + 5, -5, AIR);
			mason.box(x - 1, y + 1, 5, x + 1, y + 5, 5, AIR);
		}
		for (int side = -1; side <= 1; side += 2) {
			mason.box(side * 8, y + 1, -1, side * 8, y + 5, 1, AIR);
			mason.set(side * 3, y + 4, -6, look.light());
			mason.box(side * 3 + (side < 0 ? -1 : 0), y + 1, -5, side * 3 + (side < 0 ? 0 : 1), y + 5, -5, JADE);
		}
		mason.box(-1, y + 1, -1, 1, y + 2, 1, look.plain());
		mason.box(0, y + 3, 0, 0, y + 4, 0, look.light());
		mason.box(-9, y + 6, -6, 9, y + 6, 6, (px, h, pz) -> Math.abs(px) == 9 || Math.abs(pz) == 6 ? TemplePalette.GOLD.defaultBlockState() : null);
		for (int i = 0; i < 4; i++) {
			mason.box(-9 + i, y + 7 + i, -6 + i, 9 - i, y + 7 + i, 6 - i, i == 1 ? JADE : STONE);
		}
		int low = y + 11;
		mason.form(low, low + 15, (px, h, pz) -> Math.abs(pz) <= 1 && Math.abs(px) <= 7 - Math.max(0, h - low - 9) && !(h - low > 1 && (h - low) % 4 >= 2 && Math.floorMod(px, 4) < 2 && Math.abs(px) < 6 && h - low < 13),
				(px, h, pz) -> pz != 0 ? (h - low) % 4 == 1 && Math.abs(px) < 7 ? JADE.at(px, h, pz) : null : (h - low) % 4 == 0 ? TemplePalette.GOLD.defaultBlockState() : JADE.at(px, h, pz));
		mason.box(-1, low + 4, -2, 1, low + 8, -2, TemplePalette.GOLD);
		mason.box(0, low + 5, -2, 0, low + 7, -2, look.light());
		for (int x = -5; x <= 5; x += 5) {
			mason.box(x, low + 14, 0, x, low + (x == 0 ? 17 : 15), 0, look.light());
		}
	}

	/** The steps of the pyramid leave less room above. */
	private static int end(int y) {
		return y < 11 ? 10 : y < 16 ? 8 : 6;
	}

	/** Its walls lean together, one block after the other. */
	private void hall(Mason mason, TemplePalette look) {
		mason.form(3, 17, (x, y, z) -> Math.abs(x) <= 12 && z >= -8 && z <= end(y) + 1, look.inner());
		mason.form(3, 16, (x, y, z) -> z >= -7 && z <= end(y) && Math.abs(x) <= (y < 9 ? 11 : 11 - (y - 8) / 2 * 2), TemplePlan.only(AIR));
		mason.box(-11, 2, -7, 11, 2, 10, (x, y, z) -> Math.abs(x) == 7 ? JADE.at(x, y, z) : look.floor().at(x, y, z));
		mason.middle();
		// Every step of the vault has an edge of jade, and light shines between them.
		mason.form(9, 16, (x, y, z) -> z >= -7 && z <= end(y) && !mason.free(x, y, z) && Math.abs(x) <= 11 && mason.free(x, y - 1, z), (x, y, z) -> y % 2 == 1 && Math.floorMod(z, 6) == 2 ? look.light().defaultBlockState() : y % 4 == 1 ? JADE.at(x, y, z) : TemplePalette.GOLD.defaultBlockState());
		for (int side = -1; side <= 1; side += 2) {
			// Pillars like snakes, wound with gold
			for (int z = -6; z <= 9; z += 5) {
				int x = side * 9;
				mason.box(x, 3, z, x, 10, z, (px, y, pz) -> (y % 3 == 0 ? TemplePalette.GOLD : look.pillar()).defaultBlockState());
				mason.set(x, 3, z, look.plain());
				mason.set(x, 10, z, look.plain());
			}
			// Faces in the walls
			for (int z = -3; z <= 7; z += 5) {
				face(mason, look, side * 12, 5, z, side);
			}
		}
		// A large one at the end
		mason.box(-6, 3, 11, 6, 10, 11, (x, y, z) -> {
			int a = Math.abs(x);
			boolean eye = y >= 8 && y <= 9 && a >= 2 && a <= 3;
			boolean nose = a <= 0 && y >= 6 && y <= 9 || a <= 1 && y == 6;
			boolean mouth = y >= 4 && y <= 5 && a <= 3;
			boolean tooth = mouth && y == 5 && a % 2 == 1;
			return eye ? look.light().defaultBlockState() : tooth ? BONE_BLOCK.defaultBlockState() : mouth ? BLACK_CONCRETE.defaultBlockState() : nose || y == 10 || a == 6 ? TemplePalette.GOLD.defaultBlockState()
					: JADE.at(x, y, z);
		});
		mason.box(-6, 11, 9, 6, 14, 9, (x, y, z) -> Math.abs(x) > 6 - (y - 11) ? null : Math.floorMod(x, 2) == 0 ? (y == 13 ? look.light() : RED_TERRACOTTA).defaultBlockState() : JADE.at(x, y, z));
		for (int side = -1; side <= 1; side += 2) {
			mason.set(side * 10, 3, 9, look.plain());
			mason.set(side * 10, 4, 9, look.light());
			mason.set(side * 10, 3, -7, look.plain());
			mason.set(side * 10, 4, -7, look.light());
		}
	}

	private void face(Mason mason, TemplePalette look, int x, int y, int z, int side) {
		mason.box(x, y - 1, z - 1, x, y + 3, z + 1, JADE);
		mason.set(x, y + 2, z - 1, look.light());
		mason.set(x, y + 2, z + 1, look.light());
		mason.box(x, y, z - 1, x, y, z + 1, BLACK_CONCRETE);
		mason.set(x, y + 1, z, TemplePalette.GOLD);
		mason.box(x, y + 4, z - 1, x, y + 4, z + 1, RED_TERRACOTTA);
	}

	/** The way in leads between its teeth. */
	private void idol(Mason mason, TemplePalette look) {
		// The steps before it have to stay where the ground is always flat.
		int front = -16;
		mason.box(-8, 1, front, 8, 19, -8, STONE);
		mason.box(-8, 1, front, 8, 2, -8, look.stone());
		// Cheeks and forehead are rounded off.
		mason.form(1, 19, (x, y, z) -> Math.abs(x) <= 8 && z >= front && z <= -8 && (Math.abs(x) == 8 && (z == front || z == front + 1 || y < 4) || y == 19 && z < front + 1), TemplePlan.only(AIR));
		mason.form(3, 18, (x, y, z) -> z == front && Math.abs(x) <= 7, (x, y, z) -> {
			int a = Math.abs(x);
			return a == 7 || y >= 17 ? look.plain().defaultBlockState() : a >= 5 && y < 9 ? JADE.at(x, y, z) : STONE.at(x, y, z);
		});
		// Brows, eyes, nose and lips
		for (int side = -1; side <= 1; side += 2) {
			int s = side;
			mason.box(Math.min(s * 2, s * 6), 12, front, Math.max(s * 2, s * 6), 14, front, DARK_PRISMARINE);
			mason.box(Math.min(s * 3, s * 5), 12, front, Math.max(s * 3, s * 5), 13, front, look.light());
			mason.set(s * 4, 12, front, BLACK_CONCRETE);
			mason.box(Math.min(s * 2, s * 7), 15, front - 1, Math.max(s * 2, s * 7), 15, front, TemplePalette.GOLD);
			mason.set(s * 2, 14, front - 1, TemplePalette.GOLD);
			// Rings in the ears
			mason.box(Math.min(s * 8, s * 9), 9, front + 2, Math.max(s * 8, s * 9), 14, front + 4, JADE);
			mason.form(4, 9, (x, y, z) -> x == s * 9 && Math.abs(Math.hypot(y - 6.5, z - front - 3) - 2.2) < 0.7, TemplePlan.only(TemplePalette.GOLD));
			mason.box(s * 4, 3, front - 1, s * 4, 9, front - 1, JADE);
			mason.box(s * 3, 3, front, s * 3, 4, front, BONE_BLOCK);
			mason.box(s * 2, 7, front, s * 2, 8, front, BONE_BLOCK);
			mason.box(s * 3, 6, front, s * 3, 8, front, BONE_BLOCK);
		}
		mason.box(-1, 10, front - 1, 1, 14, front - 1, JADE);
		mason.box(-1, 10, front - 2, 1, 11, front - 2, JADE);
		mason.set(0, 11, front - 2, TemplePalette.GOLD);
		mason.box(-4, 9, front - 1, 4, 9, front - 1, JADE);
		// The mouth
		mason.box(-2, 3, front, 2, 6, -8, AIR);
		mason.box(-1, 7, front, 1, 7, -8, AIR);
		mason.box(-3, 3, front + 1, 3, 8, front + 3, AIR);
		mason.box(-3, 2, front, 3, 2, -8, (x, y, z) -> (Math.abs(x) == 3 ? DARK_PRISMARINE : RED_TERRACOTTA).defaultBlockState());
		for (int z = front + 6; z <= -8; z += 3) {
			mason.box(-3, 3, z, 3, 8, z, (x, y, k) -> mason.free(x, y, k) ? null : TemplePalette.GOLD.defaultBlockState());
			mason.set(-3, 5, z, look.light());
			mason.set(3, 5, z, look.light());
		}
		for (int x = -4; x <= 4; x++) {
			mason.set(x, 1, front - 2, Mason.stairs(look.edge(), Direction.SOUTH, false));
			mason.set(x, 1, front - 1, look.plain());
			if (Math.abs(x) < 4) {
				mason.set(x, 2, front - 1, Mason.stairs(look.edge(), Direction.SOUTH, false));
			}
		}
		feathers(mason, look);
	}

	private void feathers(Mason mason, TemplePalette look) {
		Block[] colors = {WAXED_OXIDIZED_CUT_COPPER, RED_TERRACOTTA, PRISMARINE_BRICKS, TemplePalette.GOLD, DARK_PRISMARINE};
		mason.box(-7, 17, -16, 7, 18, -16, (x, y, z) -> Math.floorMod(x, 3) == 0 && y == 17 ? look.light().defaultBlockState() : TemplePalette.GOLD.defaultBlockState());
		for (int i = -6; i <= 6; i++) {
			double angle = i * 0.215;
			double length = 15.5 - Math.abs(i) * 0.55;
			Block color = colors[Math.floorMod(i, 2) == 0 ? Math.abs(i) / 2 % 2 == 0 ? 0 : 2 : 1];
			for (double far = 3; far <= length; far += 0.4) {
				double wide = far > length - 4 ? 1.1 : 0.45;
				for (double off = -wide; off <= wide; off += 0.5) {
					int x = (int) Math.rint(Math.sin(angle) * far * 1.12 + Math.cos(angle) * off);
					int y = (int) Math.rint(15 + Math.cos(angle) * far - Math.sin(angle) * off);
					int z = -14 + (Math.floorMod(i, 2) == 0 ? 0 : 1);
					if (y > 16 || Math.abs(x) > 8) {
						mason.set(x, y, z, far > length - 3 && far < length - 1.4 && Math.abs(off) < 0.6 ? look.light() : far > length - 4 ? color : far > length - 5 ? TemplePalette.GOLD : color);
					}
				}
			}
		}
	}

	/** Two of them stand on the steps and hold the stones with their roots. */
	private void trees(Mason mason) {
		tree(mason, 15, 6, 12, 12, 1);
		tree(mason, -13, 11, 9, 15, 2);
		tree(mason, -16, 1, -11, 9, 3);
	}

	private void tree(Mason mason, int x, int y, int z, int high, int seed) {
		Paint bark = TemplePlan.only(JUNGLE_WOOD);
		Paint leaves = Mason.leaves(JUNGLE_LEAVES, JUNGLE_LEAVES, AZALEA_LEAVES);
		int lean = x > 0 ? 1 : -1;
		mason.branch(Shapes.bend(new Vec(x, y, z), new Vec(x + lean * 2, y + high * 0.6, z), new Vec(x + lean, y + high, z)), Shapes.taper(1.3, 0.8), bark);
		for (int i = 0; i < 5; i++) {
			double angle = i * 1.257 + seed;
			double far = 4 + i % 2;
			mason.branch(Shapes.bend(new Vec(x, y + 2, z), new Vec(x + Math.cos(angle) * far * 0.7, y + 1, z + Math.sin(angle) * far * 0.7), new Vec(x + Math.cos(angle) * far, y - 5, z + Math.sin(angle) * far)), t -> 0.6, bark);
			double cx = x + lean + Math.cos(angle) * 3;
			double cz = z + Math.sin(angle) * 3;
			double cy = y + high + i % 3 - 1;
			mason.ball(cx, cy, cz, 3.4, 1.9, 3.4, (px, py, pz) -> mason.free(px, py, pz) && Shapes.chance(px, py, pz) < 0.9 ? leaves.at(px, py, pz) : null);
		}
	}

	private void fires(Mason mason, TemplePalette look) {
		for (int side = -1; side <= 1; side += 2) {
			int x = side * 11;
			mason.box(x - 1, 0, -19, x + 1, 1, -17, look.stone());
			mason.box(x, 2, -18, x, 4, -18, look.plain());
			mason.box(x - 1, 5, -19, x + 1, 5, -17, TemplePlan.only(TemplePalette.GOLD));
			mason.box(x, 6, -18, x, 7, -18, look.light());
			for (int k = -1; k <= 1; k += 2) {
				mason.set(x + k, 6, -18, look.slab());
				mason.set(x, 6, -18 + k, look.slab());
			}
		}
	}
}
