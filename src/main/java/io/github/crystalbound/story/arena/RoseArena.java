package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Rosmarrow's land: a tiltyard full of roses. Swords of those who lost stand at its edge, taller than houses, and thorns grow around them. */
public final class RoseArena extends StoryArena {
	private static final Paint STONE = Shapes.blend(Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DEEPSLATE_TILES);
	private static final Paint THORN = Shapes.blend(Blocks.MANGROVE_ROOTS, Blocks.DARK_OAK_WOOD, Blocks.MOSS_BLOCK, Blocks.DARK_OAK_WOOD);
	private static final Paint STEEL = Shapes.blend(Blocks.LIGHT_GRAY_CONCRETE, Blocks.POLISHED_ANDESITE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_STONE);
	private static final Paint RED = Shapes.blend(Blocks.RED_CONCRETE, Blocks.RED_WOOL, Blocks.NETHER_WART_BLOCK, Blocks.RED_CONCRETE);
	private static final BlockState GOLD = Blocks.BAMBOO_MOSAIC.defaultBlockState();
	private static final int SWORDS = 9;

	@Override
	public void build(Land land) {
		island(land, RoseArena::floor, Shapes.blend(Blocks.ROOTED_DIRT, Blocks.DIRT, Blocks.COARSE_DIRT), Shapes.blend(Blocks.DEEPSLATE, Blocks.BLACKSTONE, Blocks.COBBLED_DEEPSLATE), 27);
		ring(SWORDS, 43, -Math.PI / 2 + Math.PI / SWORDS, (i, at) -> sword(land, i, at));
		ring(7, 41, -Math.PI / 2, (i, at) -> thorns(land, i, at));
		ring(10, 36.5, 0.2, (i, at) -> lamp(land, at));
		roses(land);
		moon(land, 26, Shapes.blend(Blocks.RED_CONCRETE, Blocks.SHROOMLIGHT, Blocks.RED_TERRACOTTA, Blocks.SHROOMLIGHT), Blocks.RED_NETHER_BRICKS.defaultBlockState());
	}

	/** A great rose of dark and red stone, a ring for the duel around it, and grass outside. */
	private static BlockState floor(int x, int y, int z) {
		double radius = Math.hypot(x, z);
		double angle = Math.atan2(z, x);
		int chance = Shapes.hash(x, 3, z);
		if (radius > 34.6 || Shapes.noise(x / 6.0, 1, z / 6.0) + Math.max(0, radius - 24) * 0.03 > 0.82) {
			return (chance % 7 == 0 ? Blocks.COARSE_DIRT : chance % 7 == 1 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState();
		}
		if (radius > 32.6 || radius > 19.5 && radius < 20.5) {
			return chance % 8 == 0 ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState() : GOLD;
		}
		if (radius < 14) {
			// Three rings of petals that turn against each other.
			int ring = (int) (radius / 4.7);
			double petal = Math.abs(Math.sin((angle + ring * 0.6) * (ring + 3) / 2.0));
			double edge = radius % 4.7 / 4.7;
			if (radius < 1.8) {
				return Blocks.SHROOMLIGHT.defaultBlockState();
			}
			return edge < petal * 0.95 ? (edge > petal * 0.95 - 0.24 ? Blocks.RED_NETHER_BRICKS.defaultBlockState() : RED.at(x, 0, z)) : Blocks.POLISHED_BLACKSTONE.defaultBlockState();
		}
		return STONE.at(x, 0, z);
	}

	/** Stands with its point in the ground, a little crooked. */
	private static void sword(Land land, int i, Vec at) {
		double high = 15 + Shapes.chance(i, 1, 82) * 9;
		double turn = Math.atan2(at.z(), at.x()) + Math.PI / 2;
		Vec lean = new Vec((Shapes.chance(i, 2, 82) - 0.5) * 9, 0, (Shapes.chance(i, 3, 82) - 0.5) * 9);
		double wx = Math.cos(turn);
		double wz = Math.sin(turn);
		int steps = (int) (high * 2);
		for (int n = 0; n <= steps; n++) {
			double t = n / (double) steps;
			Vec p = at.add(lean.x() * t, high * t, lean.z() * t);
			boolean guard = Math.abs(t - 0.74) < 0.04;
			double wide = guard ? 4 : t < 0.74 ? 1.1 : 0.4;
			for (double w = -wide; w <= wide; w += 0.5) {
				int x = (int) Math.round(p.x() + wx * w);
				int y = (int) Math.round(p.y());
				int z = (int) Math.round(p.z() + wz * w);
				land.set(x, y, z, guard || t > 0.96 ? GOLD : t > 0.74 ? Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() : STEEL.at(x, y, z));
			}
		}
		// A torn banner on some of them.
		if (i % 2 == 0) {
			Vec p = at.add(lean.x() * 0.72, high * 0.72, lean.z() * 0.72);
			for (int k = 0; k < 6; k++) {
				for (int w = 2; w <= 3; w++) {
					if (k < 4 || Shapes.hash(i, k, w) % 2 == 0) {
						int x = (int) Math.round(p.x() + wx * w);
						int y = (int) Math.round(p.y()) - 1 - k;
						int z = (int) Math.round(p.z() + wz * w);
						land.set(x, y, z, RED.at(x, y, z));
					}
				}
			}
		}
	}

	/** An arch of thorns with roses on it. */
	private static void thorns(Land land, int i, Vec at) {
		double angle = Math.atan2(at.z(), at.x()) + Math.PI / 2;
		double reach = 6 + Shapes.chance(i, 1, 83) * 3;
		Vec one = at.add(Math.cos(angle) * reach, -1, Math.sin(angle) * reach);
		Vec other = at.add(-Math.cos(angle) * reach, -1, -Math.sin(angle) * reach);
		Shapes.Curve arch = Shapes.bend(one, at.add(at.x() * 0.12, 15 + i % 3 * 4, at.z() * 0.12), other);
		land.tube(arch, t -> 1.4 - Math.abs(t - 0.5) * 0.5, 70, THORN);
		for (int n = 1; n < 12; n++) {
			Vec p = arch.at(n / 12.0);
			double out = n % 2 == 0 ? 1 : -1;
			Vec tip = p.add(Math.cos(angle + n) * 2 * out, 2, Math.sin(angle + n) * 2 * out);
			land.tube(Shapes.bend(p, p.add(0, 1, 0), tip), t -> 0.5, 8, THORN);
			if (n % 3 == 1) {
				land.blob(tip, 1.6, 1.3, 1.6, 0.2, (x, y, z) -> Shapes.hash(x, y, z) % 9 == 0 ? Blocks.SHROOMLIGHT.defaultBlockState() : RED.at(x, y, z));
			}
		}
	}

	private static void lamp(Land land, Vec at) {
		int x = (int) Math.round(at.x());
		int z = (int) Math.round(at.z());
		if (land.has(x, z) && !land.get(x, 0, z).isAir()) {
			land.set(x, 1, z, Blocks.POLISHED_DEEPSLATE);
			land.set(x, 2, z, Blocks.DEEPSLATE_BRICK_WALL);
			land.set(x, 3, z, Blocks.DEEPSLATE_BRICK_WALL);
			land.set(x, 4, z, Blocks.LANTERN);
		}
	}

	private static void roses(Land land) {
		Block[] plants = {Blocks.POPPY, Blocks.POPPY, Blocks.RED_TULIP, Blocks.SHORT_GRASS, Blocks.POPPY, Blocks.FERN};
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				if (Math.hypot(x, z) > 33 && Shapes.hash(x, 21, z) % 3 == 0 && land.get(x, 1, z).isAir() && (land.get(x, 0, z).is(Blocks.GRASS_BLOCK) || land.get(x, 0, z).is(Blocks.MOSS_BLOCK))) {
					land.set(x, 1, z, plants[Shapes.hash(x, 22, z) % plants.length]);
				}
			}
		}
	}
}
