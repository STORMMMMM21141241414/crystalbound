package io.github.crystalbound.worldgen.arena;

import static org.junit.jupiter.api.Assertions.*;

import io.github.crystalbound.worldgen.RareBiome;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.IntBinaryOperator;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Builds every arena on made-up landscapes, without a world. */
class ArenaTest {
	private static final int X = 1192;
	private static final int FLOOR = 67;
	private static final int Z = -2024;
	private static final int REACH = ArenaSite.REACH;
	/** The fighting ground with altar, pillars and moat as it was when the boss fights were made. */
	private static final Map<String, Integer> GROUND = Map.ofEntries(Map.entry("ASH_BASIN", 841230247), Map.entry("MIST_MARSH", 976183002),
			Map.entry("ECHO_CANYON", -1397477040), Map.entry("ELDER_GROVE", 1875487180), Map.entry("VOID_RIFT", -424643825),
			Map.entry("CRYSTAL_FOREST", -2013275393), Map.entry("GLACIER_CROWN", -1373920772), Map.entry("GLOWSHROOM_HOLLOW", -1097870167),
			Map.entry("TITAN_BONEYARD", -1177002581), Map.entry("SUNKEN_KINGDOM", -1860111577), Map.entry("STORM_REEF", 1959808057));

	@BeforeAll
	static void start() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static int hills(double x, double z, double high) {
		return (int) Math.round(high * (Math.sin(x / 31 + 1) * Math.cos(z / 27) * 0.6 + Math.sin(x / 13 + z / 17) * 0.2 + Math.sin(z / 61 + 2) * 0.5));
	}

	private static List<IntBinaryOperator> landscapes(RareBiome biome) {
		return biome.sea ? List.of((x, z) -> -27 + hills(x, z, 5), (x, z) -> -16 + hills(x, z, 4), (x, z) -> -24 + x / 8)
				: List.of((x, z) -> 0, (x, z) -> hills(x, z, 18), (x, z) -> (x - z) / 6);
	}

	/** A piece of the world around an arena, in coordinates of the arena. */
	private static final class World {
		private static final int SIDE = REACH + 8;
		private static final int WIDE = SIDE * 2 + 1;
		private static final int LOW = -70;
		private static final int HIGH = 120;
		private final BlockState[] blocks = new BlockState[WIDE * WIDE * (HIGH - LOW)];
		private final int[] ground = new int[WIDE * WIDE];
		private final int[] surface = new int[WIDE * WIDE];
		private final int[] top = new int[WIDE * WIDE];
		private final RareBiome biome;
		private BoundingBox allowed;
		final Exterior exterior;

		World(RareBiome biome, IntBinaryOperator land) {
			this.biome = biome;
			Arrays.fill(blocks, Blocks.AIR.defaultBlockState());
			int sea = biome.sea ? 62 - FLOOR : LOW;
			for (int x = -SIDE; x <= SIDE; x++) {
				for (int z = -SIDE; z <= SIDE; z++) {
					int height = land.applyAsInt(x, z);
					for (int y = LOW; y <= Math.max(height, sea); y++) {
						blocks[index(x, y, z)] = (y > height ? Blocks.WATER : Blocks.STONE).defaultBlockState();
					}
					ground[column(x, z)] = height;
					surface[column(x, z)] = top[column(x, z)] = Math.max(height, sea);
				}
			}
			int[] rim = new int[ArenaSite.SAMPLES];
			for (int i = 0; i < rim.length; i++) {
				double angle = Math.PI * 2 * i / rim.length;
				rim[i] = land.applyAsInt((int) Math.rint(Math.cos(angle) * REACH), (int) Math.rint(Math.sin(angle) * REACH));
			}
			exterior = biome.arena.exterior().apply(new ArenaSite(biome, X, FLOOR, Z, rim));
		}

		private static int column(int x, int z) {
			return (x + SIDE) * WIDE + z + SIDE;
		}

		private static int index(int x, int y, int z) {
			return column(x, z) * (HIGH - LOW) + y - LOW;
		}

		BlockState get(int x, int y, int z) {
			return blocks[index(x, y, z)];
		}

		private boolean set(BlockPos pos, BlockState state) {
			int x = pos.getX() - X;
			int y = pos.getY() - FLOOR;
			int z = pos.getZ() - Z;
			if (!allowed.isInside(pos) || x * x + z * z > REACH * REACH || y < Canvas.LOWEST - 8 || y > Canvas.HIGHEST) {
				fail("a chunk only changes itself, and only inside the arena: " + x + " " + y + " " + z);
			}
			blocks[index(x, y, z)] = state;
			int column = column(x, z);
			if (!state.isAir()) {
				top[column] = Math.max(top[column], y);
			}
			while (get(x, top[column], z).isAir()) {
				top[column]--;
			}
			return true;
		}

		World build(Random order) {
			WorldGenLevel level = (WorldGenLevel) Proxy.newProxyInstance(ArenaTest.class.getClassLoader(), new Class[] {WorldGenLevel.class}, (proxy, method, args) -> switch (method.getName()) {
				case "getHeight" -> (args[0] == Heightmap.Types.OCEAN_FLOOR_WG ? ground : args[0] == Heightmap.Types.WORLD_SURFACE_WG ? surface : top)[column((int) args[1] - X, (int) args[2] - Z)] + 1 + FLOOR;
				case "getBlockState" -> get(((BlockPos) args[0]).getX() - X, ((BlockPos) args[0]).getY() - FLOOR, ((BlockPos) args[0]).getZ() - Z);
				case "setBlock" -> set((BlockPos) args[0], (BlockState) args[1]);
				default -> throw new UnsupportedOperationException(method.toString());
			});
			List<BoundingBox> chunks = new ArrayList<>();
			for (int x = X - REACH >> 4; x <= X + REACH >> 4; x++) {
				for (int z = Z - REACH >> 4; z <= Z + REACH >> 4; z++) {
					chunks.add(new BoundingBox(x * 16, -64, z * 16, x * 16 + 15, 319, z * 16 + 15));
				}
			}
			Collections.shuffle(chunks, order);
			for (BoundingBox chunk : chunks) {
				allowed = chunk;
				exterior.build(level, chunk);
			}
			return this;
		}

		private boolean free(int x, int y, int z) {
			BlockState state = get(x, y, z);
			return !state.is(Blocks.LAVA) && state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
		}

		private boolean stands(int x, int y, int z) {
			return free(x, y, z) && free(x, y + 1, z) && (!free(x, y - 1, z) || get(x, y, z).is(Blocks.WATER));
		}

		/** Whether one can walk, jump and swim from the landscape to the fighting ground without leaving the way through this gate. */
		boolean walkable(int gate) {
			ArrayDeque<int[]> next = new ArrayDeque<>();
			boolean[] seen = new boolean[blocks.length];
			int dx = gate == 0 ? 1 : gate == 2 ? -1 : 0;
			int dz = gate == 1 ? 1 : gate == 3 ? -1 : 0;
			for (int side = -3; side <= 3; side++) {
				int x = dx * (REACH + 5) + dz * side;
				int z = dz * (REACH + 5) + dx * side;
				next.add(new int[] {x, surface[column(x, z)] + (biome.sea ? 0 : 1), z});
			}
			while (!next.isEmpty()) {
				int[] at = next.poll();
				int along = at[0] * dx + at[2] * dz;
				int across = Math.abs(at[0] * dz) + Math.abs(at[2] * dx);
				if (along > REACH + 6 || across > 14 || at[1] < LOW + 2 || at[1] > 100 || seen[index(at[0], at[1], at[2])] || !stands(at[0], at[1], at[2])) {
					continue;
				}
				seen[index(at[0], at[1], at[2])] = true;
				if (along < 44) {
					return at[1] == 1;
				}
				boolean water = get(at[0], at[1], at[2]).is(Blocks.WATER);
				for (int way = 0; way < 4; way++) {
					int x = at[0] + (way == 0 ? 1 : way == 1 ? -1 : 0);
					int z = at[2] + (way == 2 ? 1 : way == 3 ? -1 : 0);
					for (int y = 1; y >= -3; y--) {
						if (y < 1 || free(at[0], at[1] + 2, at[2])) {
							next.add(new int[] {x, at[1] + y, z});
						}
						if (y < 1 && !free(x, at[1] + y, z)) {
							break;
						}
					}
				}
				if (water) {
					next.add(new int[] {at[0], at[1] + 1, at[2]});
					next.add(new int[] {at[0], at[1] - 1, at[2]});
				}
			}
			return false;
		}
	}

	@ParameterizedTest
	@EnumSource(RareBiome.class)
	void groundIsTheSameAsAlwaysAndGatesAreOpen(RareBiome biome) {
		for (IntBinaryOperator land : landscapes(biome)) {
			World world = new World(biome, land).build(new Random(1));
			int hash = 1;
			for (int x = -51; x <= 51; x++) {
				for (int z = -51; z <= 51; z++) {
					double r = Math.sqrt(x * x + z * z);
					if (r > 50.5) {
						continue;
					}
					for (int y = -3; y <= 20; y++) {
						hash = hash * 31 + BuiltInRegistries.BLOCK.getKey(world.get(x, y, z).getBlock()).getPath().hashCode();
					}
					for (int y = 21; y < (r < 15 ? World.HIGH : Canvas.AIRSPACE); y++) {
						if (!world.get(x, y, z).isAir()) {
							fail("no free air over the fighting ground at " + x + " " + y + " " + z);
						}
					}
				}
			}
			assertEquals(GROUND.get(biome.name()), hash, "altar, floor, pillars and moat");
			int gates = 0;
			for (int gate = 0; gate < 4; gate++) {
				if (world.exterior.open(gate)) {
					gates++;
					assertTrue(world.walkable(gate), "one can walk through gate " + gate);
				}
			}
			assertTrue(gates >= 2);
		}
	}

	/** Neighbouring chunks have to fit together, whichever comes first. */
	@ParameterizedTest
	@EnumSource(RareBiome.class)
	void orderOfTheChunksDoesNotMatter(RareBiome biome) {
		IntBinaryOperator land = landscapes(biome).get(1);
		assertArrayEquals(new World(biome, land).build(new Random(1)).blocks, new World(biome, land).build(new Random(2)).blocks);
	}
}
