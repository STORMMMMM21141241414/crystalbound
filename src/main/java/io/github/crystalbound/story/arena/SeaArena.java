package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Where the beings of the cosmos wait: no land, only a dark mirror full of stars with tall pillars around it. They never belonged to a world. */
abstract class SeaArena extends StoryArena {
	/** Where the mirror ends. */
	protected static final double SHORE = 47;
	private static final int PILLARS = 12;
	/** Rings of light that run over the mirror. */
	private static final double[] RINGS = {12, 21, 30, 39};
	private static final Paint DARK = Shapes.blend(Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_BLACKSTONE);

	/** What shines between the stars. */
	private final Block light;
	/** The bands of the pillars. */
	private final Paint metal;

	SeaArena(Block light, Paint metal) {
		this.light = light;
		this.metal = metal;
	}

	/** Something of its own at a place of the mirror, or null for the stars. */
	protected abstract BlockState sign(int x, int z, double radius, double angle);

	@Override
	public void build(Land land) {
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				double radius = Math.hypot(x, z);
				double angle = Math.atan2(z, x);
				if (radius < SHORE) {
					BlockState sign = sign(x, z, radius, angle);
					land.set(x, 0, z, sign != null ? sign : mirror(x, z, radius, angle));
					land.set(x, -1, z, Blocks.BLACK_CONCRETE);
				} else if (radius < SHORE + 7 && Shapes.noise(x / 3.0, 3, z / 3.0) > 0.56 + (radius - SHORE) * 0.05) {
					// The shore breaks into pieces.
					land.set(x, 0, z, stars(x, z));
				}
			}
		}
		ring(PILLARS, 57, -Math.PI / 2 + Math.PI / PILLARS, (i, at) -> pillar(land, i, at));
		cubes(land);
	}

	private BlockState mirror(int x, int z, double radius, double angle) {
		for (double ring : RINGS) {
			if (Math.abs(radius - ring) < 0.5 && Math.floorMod((int) Math.floor(angle * ring / 2.6), 2) == 0) {
				return light.defaultBlockState();
			}
		}
		return radius > SHORE - 1.6 ? DARK.at(x, 0, z) : stars(x, z);
	}

	/** Its small lights move slowly. */
	private static BlockState stars(int x, int z) {
		double cloud = Shapes.noise(x / 9.0, 11, z / 9.0);
		return (cloud > 0.62 ? Blocks.BLUE_CONCRETE : cloud < 0.3 ? Blocks.BLACK_CONCRETE : Blocks.SCULK).defaultBlockState();
	}

	/** Stands in nothing, and a light floats above it. */
	private void pillar(Land land, int i, Vec at) {
		int cx = (int) Math.round(at.x());
		int cz = (int) Math.round(at.z());
		int high = 15 + Shapes.hash(i, 4, 1) % 13;
		int deep = -20 - Shapes.hash(i, 5, 1) % 14;
		land.box(cx - 2, deep, cz - 2, cx + 2, high, cz + 2, DARK);
		for (int band : new int[] {-9, 7, high - 1}) {
			land.box(cx - 3, band, cz - 3, cx + 3, band + (band == high - 1 ? 1 : 0), cz + 3, metal);
		}
		land.box(cx - 1, high + 4, cz - 1, cx + 1, high + 6, cz + 1, (x, y, z) -> light.defaultBlockState());
	}

	/** Pieces of the sky itself. */
	private static void cubes(Land land) {
		for (int i = 0; i < 22; i++) {
			Vec at = Vec.polar(62 + Shapes.chance(i, 1, 7) * 20, i * 2.399963, -16 + Shapes.chance(i, 2, 7) * 50);
			int size = 1 + Shapes.hash(i, 3, 7) % 3;
			int x = (int) at.x();
			int y = (int) at.y();
			int z = (int) at.z();
			land.box(x - size, y - size, z - size, x + size, y + size, z + size, i % 3 == 0 ? (px, py, pz) -> Blocks.SCULK.defaultBlockState() : DARK);
		}
	}
}
