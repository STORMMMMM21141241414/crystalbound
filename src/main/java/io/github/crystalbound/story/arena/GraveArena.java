package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Mournhild's land: a graveyard with bare trees, four crypts, rows of stones behind them and a pale moon. */
public final class GraveArena extends StoryArena {
	private static final Paint STONE = Shapes.blend(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS);
	private static final Paint SLAB = Shapes.blend(Blocks.ANDESITE, Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.TUFF);
	private static final Paint BARK = Shapes.blend(Blocks.PALE_OAK_WOOD, Blocks.DARK_OAK_WOOD, Blocks.DARK_OAK_WOOD);
	private static final Paint ROCK = Shapes.blend(Blocks.DEEPSLATE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE);
	private static final int CRYPTS = 4;

	@Override
	public void build(Land land) {
		island(land, GraveArena::floor, Shapes.blend(Blocks.DIRT, Blocks.SOUL_SOIL, Blocks.COARSE_DIRT), ROCK, 29);
		ring(CRYPTS, 42.5, Math.PI / 4, (i, at) -> crypt(land, at));
		ring(30, 38.5, 0.1, (i, at) -> {
			if (!nearCrypt(at, 7)) {
				grave(land, i, at);
			}
		});
		ring(38, 44.5, 0.04, (i, at) -> {
			if (nearCrypt(at, 6)) {
				return;
			}
			if (i % 3 == 0) {
				tree(land, i, at);
			} else {
				grave(land, i + 50, at);
			}
		});
		for (int i = 0; i < 8; i++) {
			lamp(land, Vec.polar(33.5, (i + 0.5) * Math.PI / 4, 0));
		}
		undergrowth(land);
		moon(land, 24, Shapes.blend(Blocks.WHITE_CONCRETE, Blocks.SEA_LANTERN, Blocks.CALCITE, Blocks.SEA_LANTERN), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
	}

	private static boolean nearCrypt(Vec at, double within) {
		for (int i = 0; i < CRYPTS; i++) {
			Vec crypt = Vec.polar(42.5, Math.PI / 4 + i * Math.PI * 2 / CRYPTS, 0);
			if (Math.hypot(crypt.x() - at.x(), crypt.z() - at.z()) < within) {
				return true;
			}
		}
		return false;
	}

	/** Dead grass, two paved ways that cross, and a round place in the middle. */
	private static BlockState floor(int x, int y, int z) {
		double radius = Math.hypot(x, z);
		double patch = Shapes.noise(x / 7.0, 1, z / 7.0);
		int chance = Shapes.hash(x, 3, z);
		boolean way = Math.min(Math.abs(x), Math.abs(z)) <= 1 && radius < 41;
		if (radius < 6.5) {
			return (radius > 5.3 ? Blocks.POLISHED_ANDESITE : chance % 3 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS).defaultBlockState();
		}
		if (way && chance % 6 != 0) {
			return (chance % 4 == 0 ? Blocks.MOSSY_COBBLESTONE : chance % 4 == 1 ? Blocks.CRACKED_STONE_BRICKS : Blocks.COBBLESTONE).defaultBlockState();
		}
		return (patch > 0.62 ? Blocks.PALE_MOSS_BLOCK : patch < 0.32 ? Blocks.COARSE_DIRT : patch < 0.42 ? Blocks.PODZOL : Blocks.GRASS_BLOCK).defaultBlockState();
	}

	/** Stands with its back to the edge and looks at the middle. */
	private static void grave(Land land, int i, Vec at) {
		boolean alongX = Math.abs(at.z()) > Math.abs(at.x());
		int x = (int) Math.round(at.x());
		int z = (int) Math.round(at.z());
		int in = alongX ? -(int) Math.signum(at.z()) : -(int) Math.signum(at.x());
		int high = 1 + Shapes.hash(i, 1, 41) % 3;
		for (int side = -1; side <= 1; side++) {
			for (int y = 0; y <= high; y++) {
				if (side != 0 && y == high && high > 1) {
					continue;
				}
				set(land, alongX ? x + side : x, y, alongX ? z : z + side, SLAB.at(x + side, y, z));
			}
		}
		// A mound in front of it, here and there with a light.
		for (int n = 1; n <= 2; n++) {
			set(land, alongX ? x : x + in * n, 0, alongX ? z + in * n : z, Blocks.ROOTED_DIRT.defaultBlockState());
		}
		if (i % 5 == 0) {
			set(land, alongX ? x : x + in, 1, alongX ? z + in : z, Blocks.SOUL_LANTERN.defaultBlockState());
		}
	}

	private static void set(Land land, int x, int y, int z, BlockState state) {
		if (land.has(x, z) && !land.get(x, 0, z).isAir()) {
			land.set(x, y, z, state);
		}
	}

	/** A small house of stone with a door that is only shadow. */
	private static void crypt(Land land, Vec at) {
		int x = (int) Math.round(at.x());
		int z = (int) Math.round(at.z());
		int inX = -(int) Math.signum(at.x());
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				set(land, x + dx, 0, z + dz, Blocks.POLISHED_ANDESITE.defaultBlockState());
				int far = Math.max(Math.abs(dx), Math.abs(dz));
				boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
				for (int y = 1; y <= 6; y++) {
					// Towards the middle there is the door.
					boolean door = dx == inX * 3 && Math.abs(dz) <= 1 && y <= 4;
					if (far <= 3 && y <= 5) {
						set(land, x + dx, y, z + dz, door ? Blocks.BLACK_CONCRETE.defaultBlockState() : corner ? Blocks.POLISHED_BASALT.defaultBlockState() : STONE.at(x + dx, y, z + dz));
					}
				}
				if (far <= 4) {
					set(land, x + dx, 6, z + dz, Blocks.STONE_BRICK_SLAB.defaultBlockState());
				}
				if (far <= 2) {
					set(land, x + dx, 6, z + dz, STONE.at(x + dx, 6, z + dz));
					set(land, x + dx, 7, z + dz, (far == 2 ? Blocks.STONE_BRICK_SLAB : Blocks.CHISELED_STONE_BRICKS).defaultBlockState());
				}
			}
		}
		set(land, x, 8, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
		set(land, x, 9, z, Blocks.SOUL_LANTERN.defaultBlockState());
		for (int side = -1; side <= 1; side += 2) {
			set(land, x + inX * 4, 1, z + side * 2, Blocks.STONE_BRICK_WALL.defaultBlockState());
			set(land, x + inX * 4, 2, z + side * 2, Blocks.SOUL_LANTERN.defaultBlockState());
		}
	}

	/** Bare, with branches like fingers. */
	private static void tree(Land land, int i, Vec foot) {
		double high = 9 + Shapes.chance(i, 1, 42) * 8;
		double angle = Math.atan2(foot.z(), foot.x()) + (Shapes.chance(i, 2, 42) - 0.5) * 1.6;
		Shapes.Curve trunk = Shapes.bend(foot, foot.add(Math.cos(angle) * 2, high * 0.6, Math.sin(angle) * 2), foot.add(-Math.cos(angle) * 1.5, high, -Math.sin(angle) * 1.5));
		land.tube(trunk, t -> 1.2 - 0.8 * t, 36, BARK);
		for (int n = 0; n < 5; n++) {
			Vec from = trunk.at(0.42 + n * 0.13);
			double turn = angle + n * 2.4;
			double reach = 5.5 - n * 0.6;
			Vec end = from.add(Math.cos(turn) * reach, reach * 0.55, Math.sin(turn) * reach);
			land.tube(Shapes.bend(from, from.add(Math.cos(turn) * reach * 0.7, 0, Math.sin(turn) * reach * 0.7), end), t -> 0.65 - 0.25 * t, 16, BARK);
		}
	}

	private static void lamp(Land land, Vec at) {
		int x = (int) Math.round(at.x());
		int z = (int) Math.round(at.z());
		if (!land.has(x, z)) {
			return;
		}
		land.set(x, 1, z, Blocks.POLISHED_BASALT.defaultBlockState());
		land.set(x, 2, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
		land.set(x, 3, z, Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState());
		land.set(x, 4, z, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
	}

	private static void undergrowth(Land land) {
		Block[] plants = {Blocks.DEAD_BUSH, Blocks.SHORT_GRASS, Blocks.PALE_MOSS_CARPET, Blocks.FERN, Blocks.WITHER_ROSE, Blocks.LEAF_LITTER};
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				double radius = Math.hypot(x, z);
				BlockState ground = land.get(x, 0, z);
				if (radius < 30 || Shapes.hash(x, 21, z) % (radius > 37 ? 4 : 11) != 0 || !land.get(x, 1, z).isAir()
						|| !(ground.is(Blocks.PODZOL) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.PALE_MOSS_BLOCK))) {
					continue;
				}
				int kind = Shapes.hash(x, 22, z) % plants.length;
				// Nobody should wither because of a flower.
				land.set(x, 1, z, plants[radius < 46 && kind == 4 ? 1 : kind]);
			}
		}
	}
}
