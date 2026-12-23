package io.github.crystalbound.story.arena;

import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Skaelor's land: the court of a temple in the clouds. Between the round middle and the outer ring float six platforms, with gaps that
 * one can jump over. He can break them, and after a while they come back.
 */
public final class SkyArena extends StoryArena {
	public static final int PLATFORMS = 6;
	/** The platforms lie between these two circles. */
	private static final double INNER = 14.5;
	private static final double OUTER = 32;
	private static final double MIDDLE = 11.6;
	private static final double RING = 34.8;
	/** Half of the gap between two platforms. */
	private static final double GAP = 1.5;
	private static final int DEEP = 9;

	private static final Paint WHITE = Shapes.blend(Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.CALCITE, Blocks.POLISHED_DIORITE);
	private static final Paint ROCK = Shapes.blend(Blocks.STONE, Blocks.ANDESITE, Blocks.CALCITE, Blocks.STONE);
	private static final Paint RED = Shapes.blend(Blocks.MANGROVE_PLANKS, Blocks.STRIPPED_MANGROVE_WOOD, Blocks.MANGROVE_PLANKS);
	private static final Paint CLOUD = Shapes.blend(Blocks.WHITE_WOOL, Blocks.SNOW_BLOCK, Blocks.WHITE_WOOL, Blocks.WHITE_CONCRETE_POWDER);
	private static final Paint LEAVES = (x, y, z) -> (Shapes.hash(x, y, z) % 5 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.CHERRY_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	private static final BlockState GOLD = Blocks.BAMBOO_MOSAIC.defaultBlockState();

	// ---- platforms ----
	/** On which platform something lies, seen from the middle of the arena, or -1. */
	public static int platform(double x, double z) {
		double radius = Math.hypot(x, z);
		if (radius < INNER || radius > OUTER) {
			return -1;
		}
		double sector = Math.PI * 2 / PLATFORMS;
		double angle = Math.atan2(z, x) / sector;
		int n = Math.floorMod((int) Math.round(angle), PLATFORMS);
		double half = (0.5 - Math.abs(angle - Math.round(angle))) * sector * radius;
		return half < GAP ? -1 : n;
	}

	public static Vec3 middle(int platform) {
		double angle = platform * Math.PI * 2 / PLATFORMS;
		return new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale((INNER + OUTER) / 2);
	}

	/** What belongs to a place of a platform, null for nothing. */
	private static BlockState tile(int x, int y, int z) {
		if (platform(x, z) < 0) {
			return null;
		}
		double radius = Math.hypot(x, z);
		double sector = Math.PI * 2 / PLATFORMS;
		double angle = Math.atan2(z, x) / sector;
		double side = (0.5 - Math.abs(angle - Math.round(angle))) * sector * radius - GAP;
		double in = Math.min(side, Math.min(radius - INNER, OUTER - radius));
		if (y < -(2 + in * 0.7 + Shapes.noise(x / 2.5, 7, z / 2.5) * 3)) {
			return null;
		}
		if (y < 0) {
			return in < 1 && y == -1 ? GOLD : y > -3 ? WHITE.at(x, y, z) : ROCK.at(x, y, z);
		}
		if (in < 1) {
			return Blocks.CYAN_TERRACOTTA.defaultBlockState();
		}
		if (in < 2) {
			return WHITE.at(x, y, z);
		}
		double patch = Shapes.noise(x / 5.0, 1, z / 5.0);
		if (patch > 0.6) {
			return Blocks.GRASS_BLOCK.defaultBlockState();
		}
		return Shapes.hash(x, 3, z) % 13 == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : (Math.floorMod(x + z, 5) == 0 ? Blocks.LIGHT_GRAY_TERRACOTTA : Blocks.POLISHED_ANDESITE).defaultBlockState();
	}

	/** Every place of a platform that is filled, in the arena around {@code center}. */
	private static List<BlockPos> places(Vec3 center, int platform) {
		BlockPos origin = BlockPos.containing(center.x, Cosmos.FLOOR - 1, center.z);
		List<BlockPos> places = new ArrayList<>();
		int far = (int) OUTER + 1;
		for (int x = -far; x <= far; x++) {
			for (int z = -far; z <= far; z++) {
				if (platform(x, z) != platform) {
					continue;
				}
				for (int y = 0; y > -DEEP * 2 && tile(x, y, z) != null; y--) {
					places.add(origin.offset(x, y, z));
				}
			}
		}
		return places;
	}

	/** Takes a platform away or puts it back. */
	public static void set(ServerLevel level, Vec3 center, int platform, boolean there) {
		BlockPos origin = BlockPos.containing(center.x, Cosmos.FLOOR - 1, center.z);
		for (BlockPos pos : places(center, platform)) {
			BlockPos at = pos.subtract(origin);
			BlockState state = there ? tile(at.getX(), at.getY(), at.getZ()) : Blocks.AIR.defaultBlockState();
			if (level.getBlockState(pos) != state) {
				level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		}
	}

	@Override
	public void prepare(ServerLevel level, Vec3 center) {
		for (int i = 0; i < PLATFORMS; i++) {
			set(level, center, i, true);
		}
	}

	// ---- everything ----
	@Override
	public void build(Land land) {
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				double radius = Math.hypot(x, z);
				if (radius < MIDDLE) {
					middle(land, x, z, radius);
				} else if (radius >= RING && radius < edge(Math.atan2(z, x))) {
					ring(land, x, z, radius);
				} else {
					for (int y = 0; y > -DEEP * 2; y--) {
						land.set(x, y, z, tile(x, y, z));
					}
				}
			}
		}
		rubble(land, WHITE, ROCK);
		clouds(land);
		ring(4, 42, Math.PI / 4, (i, at) -> gate(land, at));
		ring(12, 38.5, 0.13, (i, at) -> lantern(land, at));
		ring(7, 44, 0.32, (i, at) -> {
			if (Math.abs(Math.abs(at.x()) - Math.abs(at.z())) > 14) {
				tree(land, i, at);
			}
		});
		undergrowth(land);
		moon(land, 25, Shapes.blend(Blocks.PEARLESCENT_FROGLIGHT, Blocks.SEA_LANTERN, Blocks.QUARTZ_BLOCK, Blocks.SEA_LANTERN), Blocks.SMOOTH_QUARTZ.defaultBlockState());
	}

	private static void middle(Land land, int x, int z, double radius) {
		int bottom = (int) -(3 + (MIDDLE - radius) * 1.7 + Shapes.noise(x / 2.5, 7, z / 2.5) * 4);
		land.column(x, z, bottom, -3, ROCK);
		land.column(x, z, Math.max(bottom, -2), -1, WHITE);
		double petal = Math.cos(Math.atan2(z, x) * 8) * 1.6;
		BlockState top = radius < 1.6 ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState()
				: radius < 5 + petal ? Blocks.CYAN_TERRACOTTA.defaultBlockState()
				: radius < 6 + petal ? GOLD
				: radius > MIDDLE - 1 ? Blocks.CYAN_TERRACOTTA.defaultBlockState()
				: radius > MIDDLE - 2 ? GOLD : WHITE.at(x, 0, z);
		land.set(x, 0, z, top);
	}

	private static void ring(Land land, int x, int z, double radius) {
		double in = Math.min(radius - RING, edge(Math.atan2(z, x)) - radius);
		int bottom = (int) -(3 + in * 2.2 + Shapes.noise(x / 2.5, 7, z / 2.5) * 5);
		land.column(x, z, bottom, -3, ROCK);
		land.column(x, z, Math.max(bottom, -2), -1, Shapes.blend(Blocks.DIRT, Blocks.STONE));
		boolean way = radius < 40.4;
		BlockState top = radius < RING + 1 ? Blocks.CYAN_TERRACOTTA.defaultBlockState()
				: way ? (Shapes.hash(x, 3, z) % 9 == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : WHITE.at(x, 0, z))
				: (Shapes.noise(x / 6.0, 1, z / 6.0) > 0.68 ? Blocks.STONE : Blocks.GRASS_BLOCK).defaultBlockState();
		land.set(x, 0, z, top);
	}

	/** Far below, so that nobody sees where the ground would be. */
	private static void clouds(Land land) {
		for (int i = 0; i < 34; i++) {
			double angle = i * 2.399963;
			double radius = 8 + 62 * Math.sqrt((i + 0.5) / 34);
			double size = 5 + Shapes.chance(i, 1, 61) * 6;
			land.blob(Vec.polar(radius, angle, -27 - Shapes.chance(i, 2, 61) * 7), size, 2.2, size * 0.8, 0.5, CLOUD);
		}
	}

	/** Two red pillars with two beams, and the roof of a temple above them. Looks at the middle. */
	private static void gate(Land land, Vec at) {
		double length = Math.hypot(at.x(), at.z());
		double inX = -at.x() / length;
		double inZ = -at.z() / length;
		for (int x = Math.max(land.minX, (int) at.x() - 11); x <= Math.min(land.maxX, (int) at.x() + 11); x++) {
			for (int z = Math.max(land.minZ, (int) at.z() - 11); z <= Math.min(land.maxZ, (int) at.z() + 11); z++) {
				double depth = (x - at.x()) * inX + (z - at.z()) * inZ;
				double side = Math.abs((x - at.x()) * inZ - (z - at.z()) * inX);
				if (Math.abs(side - 5) < 1 && Math.abs(depth) < 1) {
					land.column(x, z, 1, 11, RED);
					land.set(x, 1, z, Blocks.POLISHED_ANDESITE);
				}
				if (side < 7 && Math.abs(depth) < 0.8) {
					land.set(x, 8, z, RED.at(x, 8, z));
				}
				// A roof with a rim of gold that bends up at its ends.
				double wide = Math.abs(depth);
				if (side < 9.5 && wide < 3.6) {
					int up = side > 8 ? 1 : 0;
					land.set(x, 12 + up, z, wide > 2.5 || side > 8.5 ? GOLD : WHITE.at(x, 12, z));
				}
				if (side < 7.5 && wide < 2.4) {
					land.set(x, 13, z, Blocks.CYAN_TERRACOTTA);
				}
				if (side < 6 && wide < 1.2) {
					land.set(x, 14, z, Blocks.CYAN_TERRACOTTA);
				}
				if (side < 0.8 && wide < 0.8) {
					land.set(x, 15, z, GOLD);
				}
			}
		}
	}

	private static void lantern(Land land, Vec at) {
		int x = (int) Math.round(at.x());
		int z = (int) Math.round(at.z());
		if (!land.has(x, z) || land.get(x, 0, z).isAir()) {
			return;
		}
		land.set(x, 1, z, Blocks.POLISHED_ANDESITE);
		land.set(x, 2, z, Blocks.DIORITE_WALL);
		land.set(x, 3, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
	}

	/** A cherry tree that the wind has bent. */
	private static void tree(Land land, int i, Vec foot) {
		double high = 6 + Shapes.chance(i, 1, 62) * 4;
		double angle = Math.atan2(foot.z(), foot.x()) + 0.9;
		Shapes.Curve trunk = Shapes.bend(foot, foot.add(0, high * 0.7, 0), foot.add(Math.cos(angle) * 4, high, Math.sin(angle) * 4));
		land.tube(trunk, t -> 1 - 0.4 * t, 24, Shapes.blend(Blocks.CHERRY_WOOD));
		land.blob(trunk.at(1).add(0, 0.5, 0), 4.5, 1.8, 4.5, 0.4, LEAVES);
		land.blob(trunk.at(0.75).add(-Math.cos(angle) * 2, 1, -Math.sin(angle) * 2), 3, 1.4, 3, 0.4, LEAVES);
	}

	private static void undergrowth(Land land) {
		Block[] plants = {Blocks.SHORT_GRASS, Blocks.SHORT_GRASS, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY, Blocks.PINK_PETALS};
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				if (Math.hypot(x, z) > 40 && Shapes.hash(x, 21, z) % 5 == 0 && land.get(x, 1, z).isAir() && land.get(x, 0, z).is(Blocks.GRASS_BLOCK)) {
					land.set(x, 1, z, plants[Shapes.hash(x, 22, z) % plants.length]);
				}
			}
		}
	}
}
