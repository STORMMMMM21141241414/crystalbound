package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Tzakuru's land: a court of jade in the jungle. Five great masks look at the middle, one for each element. */
public final class JadeArena extends StoryArena {
	private static final Paint STONE = Shapes.blend(Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.CRACKED_STONE_BRICKS);
	private static final Paint JADE = Shapes.blend(Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.WAXED_OXIDIZED_COPPER, Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.DARK_PRISMARINE);
	private static final Paint LEAVES = (x, y, z) -> (Shapes.hash(x, y, z) % 4 == 0 ? Blocks.AZALEA_LEAVES : Blocks.JUNGLE_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	private static final BlockState GOLD = Blocks.BAMBOO_MOSAIC.defaultBlockState();
	/** In the order of the elements: the mask, its light. */
	private static final Block[][] MASKS = {{Blocks.RED_TERRACOTTA, Blocks.SHROOMLIGHT}, {Blocks.GREEN_TERRACOTTA, Blocks.VERDANT_FROGLIGHT}, {Blocks.BROWN_TERRACOTTA, Blocks.SHROOMLIGHT},
			{Blocks.YELLOW_TERRACOTTA, Blocks.OCHRE_FROGLIGHT}, {Blocks.BLUE_TERRACOTTA, Blocks.SEA_LANTERN}};
	/** Seen from the middle: # stone of the mask, o eye, + mouth, - gold. */
	private static final String[] FACE = {
			"..-...-...-..",
			".--..---..--.",
			".-----------.",
			"#############",
			"#############",
			"##ooo###ooo##",
			"##+oo###oo+##",
			"######-######",
			"######-######",
			"#####---#####",
			"#############",
			".##+++++++##.",
			".##+#+#+#+##.",
			"..#########..",
			"...-------..."};
	private static final double FAR = 43;

	@Override
	public void build(Land land) {
		island(land, JadeArena::floor, Shapes.blend(Blocks.DIRT, Blocks.ROOTED_DIRT, Blocks.CLAY), Shapes.blend(Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.TUFF), 27);
		// The first one stands behind the boss, seen from where players arrive.
		ring(MASKS.length, FAR, -Math.PI / 2, (i, at) -> mask(land, i, at));
		ring(MASKS.length, 37, -Math.PI / 2 + Math.PI / MASKS.length, (i, at) -> brazier(land, i, at));
		ring(MASKS.length * 2, 44, -Math.PI / 2 + Math.PI / MASKS.length - 0.14, (i, at) -> {
			if (i % 2 == 0) {
				tree(land, i, at);
			}
		});
		ring(MASKS.length, 46, -Math.PI / 2 + Math.PI / MASKS.length + 0.16, (i, at) -> tree(land, i + 20, at));
		undergrowth(land);
	}

	/** Rings of jade in old stone, five ways from the middle to the masks, and more and more moss towards the edge. */
	private static BlockState floor(int x, int y, int z) {
		double radius = Math.hypot(x, z);
		int chance = Shapes.hash(x, 3, z);
		double moss = Shapes.noise(x / 6.0, 1, z / 6.0) + Math.max(0, radius - 27) * 0.035;
		if (radius > 36 || moss > 0.72 && radius > 8) {
			return (chance % 7 == 0 ? Blocks.ROOTED_DIRT : moss > 0.95 && chance % 3 == 0 ? Blocks.GRASS_BLOCK : Blocks.MOSS_BLOCK).defaultBlockState();
		}
		double angle = Math.atan2(z, x) + Math.PI / 2;
		double sector = Math.PI * 2 / MASKS.length;
		double off = Math.abs(angle - Math.round(angle / sector) * sector) * radius;
		if (radius < 7.5) {
			return radius < 2.2 ? Blocks.VERDANT_FROGLIGHT.defaultBlockState() : radius > 6.4 || radius < 3.3 ? GOLD : JADE.at(x, 0, z);
		}
		if (radius > 19.4 && radius < 20.6 || radius > 31.4 && radius < 32.6) {
			return chance % 9 == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : JADE.at(x, 0, z);
		}
		if (off < 1.5) {
			return off < 0.6 && chance % 5 != 0 ? GOLD : JADE.at(x, 0, z);
		}
		return STONE.at(x, 0, z);
	}

	/** Leans on nothing and looks at the middle. */
	private static void mask(Land land, int n, Vec at) {
		double length = Math.hypot(at.x(), at.z());
		double inX = -at.x() / length;
		double inZ = -at.z() / length;
		int wide = FACE[0].length() / 2;
		int high = FACE.length + 2;
		for (int x = Math.max(land.minX, (int) at.x() - 12); x <= Math.min(land.maxX, (int) at.x() + 12); x++) {
			for (int z = Math.max(land.minZ, (int) at.z() - 12); z <= Math.min(land.maxZ, (int) at.z() + 12); z++) {
				double dx = x - at.x();
				double dz = z - at.z();
				double depth = dx * inX + dz * inZ;
				int side = (int) Math.round(dx * inZ - dz * inX);
				if (land.get(x, 0, z).isAir()) {
					continue;
				}
				// A base with a step in front of it.
				if (Math.abs(side) <= 8 && depth > -4 && depth < 4) {
					land.set(x, 1, z, STONE.at(x, 1, z));
					if (Math.abs(side) <= 7 && depth < 2.6) {
						land.set(x, 2, z, depth > 1.6 ? GOLD : STONE.at(x, 2, z));
					}
				}
				if (Math.abs(side) > wide || depth <= -2.6 || depth > 1.5) {
					continue;
				}
				for (int y = 3; y <= high; y++) {
					char what = FACE[high - y].charAt(side + wide);
					if (what == '.') {
						continue;
					}
					boolean front = depth > 0.5;
					// The eyes and the mouth lie deeper than the rest, the nose stands out.
					if (front && (what == 'o' || what == '+')) {
						continue;
					}
					BlockState state = switch (what) {
						case 'o' -> MASKS[n][1].defaultBlockState();
						case '+' -> Blocks.BLACK_CONCRETE.defaultBlockState();
						case '-' -> GOLD;
						default -> depth < -1.4 ? JADE.at(x, y, z) : Shapes.hash(x, y, z) % 11 == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : MASKS[n][0].defaultBlockState();
					};
					land.set(x, y, z, state);
				}
			}
		}
	}

	/** A stepped column of jade with a fire that never goes out. */
	private static void brazier(Land land, int i, Vec at) {
		int cx = (int) Math.round(at.x());
		int cz = (int) Math.round(at.z());
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				int far = Math.max(Math.abs(dx), Math.abs(dz));
				int high = far == 2 ? 1 : far == 1 ? 4 : 5;
				for (int y = 1; y <= high && land.has(cx + dx, cz + dz) && !land.get(cx + dx, 0, cz + dz).isAir(); y++) {
					land.set(cx + dx, y, cz + dz, y == 4 ? GOLD : far == 2 ? STONE.at(cx + dx, y, cz + dz) : JADE.at(cx + dx, y, cz + dz));
				}
			}
		}
		if (land.has(cx, cz) && !land.get(cx, 0, cz).isAir()) {
			land.set(cx, 5, cz, MASKS[i][1].defaultBlockState());
		}
	}

	/** Slim, with a flat crown and vines that hang from it. */
	private static void tree(Land land, int i, Vec foot) {
		double high = 13 + Shapes.chance(i, 1, 52) * 7;
		double angle = Math.atan2(foot.z(), foot.x());
		Shapes.Curve trunk = Shapes.bend(foot, foot.add(0, high * 0.5, 0), foot.add(Math.cos(angle) * 3, high, Math.sin(angle) * 3));
		land.tube(trunk, t -> 1.5 - 0.6 * t, 34, Shapes.blend(Blocks.JUNGLE_WOOD, Blocks.JUNGLE_WOOD, Blocks.MOSS_BLOCK));
		for (int n = 0; n < 4; n++) {
			double turn = angle + n * 1.7;
			Vec from = trunk.at(0.7 + n * 0.08);
			Vec end = from.add(Math.cos(turn) * 4, 2, Math.sin(turn) * 4);
			land.tube(Shapes.bend(from, from.add(Math.cos(turn) * 3, 0, Math.sin(turn) * 3), end), t -> 0.6, 12, Shapes.blend(Blocks.JUNGLE_WOOD));
			land.blob(end, 4, 1.7, 4, 0.4, LEAVES);
		}
		land.blob(trunk.at(1).add(0, 0.5, 0), 5, 2.3, 5, 0.4, LEAVES);
	}

	private static void undergrowth(Land land) {
		Block[] plants = {Blocks.FERN, Blocks.SHORT_GRASS, Blocks.MOSS_CARPET, Blocks.AZALEA, Blocks.FLOWERING_AZALEA, Blocks.FERN};
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				double radius = Math.hypot(x, z);
				BlockState ground = land.get(x, 0, z);
				if (radius > 34 && Shapes.hash(x, 21, z) % 5 == 0 && land.get(x, 1, z).isAir() && (ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.ROOTED_DIRT))) {
					land.set(x, 1, z, plants[Shapes.hash(x, 22, z) % plants.length]);
				}
			}
		}
	}
}
