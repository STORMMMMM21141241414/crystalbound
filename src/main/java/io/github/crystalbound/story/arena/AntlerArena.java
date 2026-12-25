package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Cervane's land: a clearing with a ring of standing stones, antlers that grow out of the ground, dark firs around it and a cold moon. */
public final class AntlerArena extends StoryArena {
	private static final int STONES = 14;
	private static final double RADIUS = 40;
	private static final Paint STONE = Shapes.blend(Blocks.STONE, Blocks.ANDESITE, Blocks.STONE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE);
	private static final Paint ROCK = Shapes.blend(Blocks.DEEPSLATE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE);
	private static final Paint HORN = Shapes.blend(Blocks.BONE_BLOCK, Blocks.BONE_BLOCK, Blocks.STRIPPED_OAK_WOOD);
	private static final Paint TRUNK = Shapes.blend(Blocks.SPRUCE_LOG, Blocks.SPRUCE_WOOD);

	@Override
	public void build(Land land) {
		island(land, AntlerArena::floor, Shapes.blend(Blocks.DIRT, Blocks.ROOTED_DIRT, Blocks.COARSE_DIRT), ROCK, 30);
		ring(STONES, RADIUS, 0.12, (i, at) -> stone(land, i, at));
		for (int i = 0; i < 62; i++) {
			double angle = i * 2.399963;
			double radius = 44.4 + Shapes.chance(i, 1, 30) * 3.4;
			// The moon can be seen between the trees behind the stag.
			boolean open = Math.sin(angle) < -0.9;
			Vec at = Vec.polar(radius, angle, 0);
			if (blocks(at)) {
				continue;
			}
			fir(land, i, at, open ? 7 : 13 + Shapes.chance(i, 2, 30) * 12);
		}
		ring(4, 42, 0.62, (i, at) -> antler(land, i, at));
		undergrowth(land);
		moon(land, Shapes.blend(Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.SEA_LANTERN, Blocks.PACKED_ICE, Blocks.SEA_LANTERN), Blocks.PRISMARINE_BRICKS.defaultBlockState());
	}

	/** Grass with patches of moss, snow in the shade of the firs, and tracks where the herd has run for ever. */
	private static BlockState floor(int x, int y, int z) {
		double radius = Math.hypot(x, z);
		double patch = Shapes.noise(x / 7.0, 1, z / 7.0);
		// Two tracks that cross in the middle.
		double bend = (Shapes.noise(x / 11.0, 2, z / 11.0) - 0.5) * 7;
		double track = Math.min(Math.abs(x * 0.8 + z * 0.6 + bend), Math.abs(x * 0.55 - z * 0.83 + bend));
		if (radius < 4.6) {
			return (radius > 3.4 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE).defaultBlockState();
		}
		if (track < 1.5 && Shapes.hash(x, 3, z) % 5 != 0) {
			return (Shapes.hash(x, 4, z) % 3 == 0 ? Blocks.COARSE_DIRT : Blocks.PODZOL).defaultBlockState();
		}
		if (radius > 37 && patch > 0.52) {
			return Blocks.SNOW_BLOCK.defaultBlockState();
		}
		return (patch > 0.6 ? Blocks.MOSS_BLOCK : patch < 0.3 ? Blocks.PODZOL : Blocks.GRASS_BLOCK).defaultBlockState();
	}

	/** Leans a little, and every third one still glows. */
	private static void stone(Land land, int i, Vec at) {
		int high = 6 + Shapes.hash(i, 1, 31) % 5;
		double angle = Math.atan2(at.z(), at.x());
		double lean = (Shapes.chance(i, 2, 31) - 0.5) * 0.3;
		for (int y = 0; y <= high; y++) {
			double thin = y == high ? 0.6 : y > high - 2 ? 0.85 : 1;
			for (int x = land.minX; x <= land.maxX; x++) {
				for (int z = land.minZ; z <= land.maxZ; z++) {
					double dx = x - at.x() + Math.sin(angle) * lean * y;
					double dz = z - at.z() - Math.cos(angle) * lean * y;
					double out = dx * Math.cos(angle) + dz * Math.sin(angle);
					double side = -dx * Math.sin(angle) + dz * Math.cos(angle);
					if (Math.abs(out) < 1.1 * thin && Math.abs(side) < 2.1 * thin) {
						boolean sign = i % 3 == 0 && out < -0.2 && Math.abs(side) < 0.6 && y > 1 && y < high - 1 && y != 4;
						land.set(x, y, z, sign ? Blocks.SEA_LANTERN.defaultBlockState() : STONE.at(x, y, z));
					}
				}
			}
		}
	}

	private static void fir(Land land, int i, Vec foot, double high) {
		Paint needles = Shapes.blend(Blocks.SPRUCE_LEAVES, Blocks.SPRUCE_LEAVES, Blocks.DARK_OAK_LEAVES);
		land.tube(t -> foot.add(0, t * high, 0), t -> high > 10 && t < 0.35 ? 0.8 : 0.5, (int) high * 2, TRUNK);
		int reach = 5;
		for (int x = Math.max(land.minX, (int) foot.x() - reach); x <= Math.min(land.maxX, foot.x() + reach); x++) {
			for (int z = Math.max(land.minZ, (int) foot.z() - reach); z <= Math.min(land.maxZ, foot.z() + reach); z++) {
				double r = Math.hypot(x - foot.x(), z - foot.z());
				for (int y = 3; y <= high + 1; y++) {
					// Storeys of branches, each wider at its lower end.
					double wide = (1 - y / (high + 2)) * 4 * (0.65 + 0.5 * (1 - y % 3 / 2.0)) + 0.4;
					if (r < wide - Shapes.chance(x, y, z) * 0.9 && land.get(x, y, z).isAir()) {
						land.set(x, y, z, needles.at(x, y, z).setValue(LeavesBlock.PERSISTENT, true));
						if (y % 3 == 0 && i % 4 == 0 && r > wide - 1.6 && land.get(x, y + 1, z).isAir()) {
							land.set(x, y + 1, z, Blocks.SNOW.defaultBlockState());
						}
					}
				}
			}
		}
	}

	/** As large as a tree. Its tips shine. */
	private static void antler(Land land, int i, Vec foot) {
		double angle = Math.atan2(foot.z(), foot.x());
		for (int s = -1; s <= 1; s += 2) {
			double sx = -Math.sin(angle) * s;
			double sz = Math.cos(angle) * s;
			Vec base = foot.add(sx, 0, sz);
			Vec elbow = foot.add(sx * 6 + Math.cos(angle) * 2, 8, sz * 6 + Math.sin(angle) * 2);
			Vec top = foot.add(sx * 4.5 + Math.cos(angle), 17 + i % 2 * 3, sz * 4.5 + Math.sin(angle));
			Shapes.Curve beam = Shapes.bend(base, elbow, top);
			land.tube(beam, t -> 1.3 - 0.8 * t, 44, HORN);
			tip(land, top);
			for (int n = 0; n < 4; n++) {
				Vec from = beam.at(0.22 + n * 0.2);
				double reach = 5.5 - n * 0.6;
				double inward = n % 2 == 0 ? -0.75 : 0.7;
				Vec end = from.add(sx * inward * reach - Math.cos(angle) * (n % 2) * 1.5, reach * 0.9, sz * inward * reach - Math.sin(angle) * (n % 2) * 1.5);
				land.tube(Shapes.bend(from, from.add((end.x() - from.x()) * 0.7, reach * 0.2, (end.z() - from.z()) * 0.7), end), t -> 0.8 - 0.3 * t, 16, HORN);
				tip(land, end);
			}
		}
	}

	private static void tip(Land land, Vec at) {
		land.set((int) Math.round(at.x()), (int) Math.round(at.y()), (int) Math.round(at.z()), Blocks.SEA_LANTERN);
	}

	private static void undergrowth(Land land) {
		Block[] plants = {Blocks.FERN, Blocks.SHORT_GRASS, Blocks.FERN, Blocks.SWEET_BERRY_BUSH, Blocks.BLUE_ORCHID, Blocks.FIREFLY_BUSH};
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				double radius = Math.hypot(x, z);
				BlockState ground = land.get(x, 0, z);
				if (radius < 27 || Shapes.hash(x, 21, z) % (radius > 37 ? 4 : 13) != 0 || !land.get(x, 1, z).isAir()
						|| !(ground.is(Blocks.PODZOL) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.MOSS_BLOCK))) {
					continue;
				}
				int kind = Shapes.hash(x, 22, z) % plants.length;
				// No thorns where people fight.
				land.set(x, 1, z, plants[radius < 42.5 && kind == 3 ? 0 : kind]);
			}
		}
	}
}
