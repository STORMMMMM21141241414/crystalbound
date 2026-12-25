package io.github.crystalbound.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.worldgen.arena.ArenaSite;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** A boss arena in the middle of a rare biome. */
public final class ArenaStructure extends Structure {
	private static final int LOWEST_FLOOR = 65;
	private static final int HIGHEST_FLOOR = 170;
	/** An arena reaches 7 chunks far, a village about 5. */
	private static final int FREE_CHUNKS = 13;

	public static final MapCodec<ArenaStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
			Codec.STRING.xmap(s -> RareBiome.valueOf(s.toUpperCase(Locale.ROOT)), RareBiome::id).fieldOf("arena").forGetter(s -> s.biome))
			.apply(i, ArenaStructure::new));

	private final RareBiome biome;

	private ArenaStructure(StructureSettings settings, RareBiome biome) {
		super(settings);
		this.biome = biome;
	}

	public RareBiome biome() {
		return biome;
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		int x = context.chunkPos().getMiddleBlockX();
		int z = context.chunkPos().getMiddleBlockZ();
		// Measuring the ground is slow, so look at the biome first.
		if (!context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(LOWEST_FLOOR), QuartPos.fromBlock(z),
				context.randomState().sampler()))) {
			return Optional.empty();
		}
		int floor = biome.sea ? LOWEST_FLOOR + 2 : Math.clamp(middleHeight(context, x, z), LOWEST_FLOOR, HIGHEST_FLOOR);
		return Optional.of(new GenerationStub(new BlockPos(x, floor, z), pieces -> pieces.addPiece(new ArenaPiece(new ArenaSite(biome, x, floor, z, rim(context, x, floor, z))))));
	}

	/** Whether an arena stands so close to a chunk that a village there could reach into it. */
	public static boolean near(ChunkGenerator generator, RegistryAccess registries, RandomState random, long seed, ChunkPos chunk) {
		return near(generator, registries, random, seed, chunk, FREE_CHUNKS);
	}

	/** Whether an arena stands less than so many chunks away. They are never closer than 48 chunks to each other. */
	public static boolean near(ChunkGenerator generator, RegistryAccess registries, RandomState random, long seed, ChunkPos chunk, int free) {
		StructureSet arenas = registries.lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Crystalbound.id("arenas")));
		RandomSpreadStructurePlacement placement = (RandomSpreadStructurePlacement) arenas.placement();
		for (int i = -1; i <= 1; i += 2) {
			for (int j = -1; j <= 1; j += 2) {
				ChunkPos arena = placement.getPotentialStructureChunk(seed, chunk.x() + i * free, chunk.z() + j * free);
				if (Math.max(Math.abs(arena.x() - chunk.x()), Math.abs(arena.z() - chunk.z())) > free) {
					continue;
				}
				var biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(arena.getMiddleBlockX()), QuartPos.fromBlock(LOWEST_FLOOR),
						QuartPos.fromBlock(arena.getMiddleBlockZ()), random.sampler());
				if (arenas.structures().stream().anyMatch(s -> s.structure().value().biomes().contains(biome))) {
					return true;
				}
			}
		}
		return false;
	}

	/** Roads and slopes end at these heights. In the sea they go down to its ground. */
	private int[] rim(GenerationContext context, int x, int floor, int z) {
		int[] rim = new int[ArenaSite.SAMPLES];
		for (int i = 0; i < rim.length; i++) {
			double angle = Math.PI * 2 * i / rim.length;
			rim[i] = context.chunkGenerator().getFirstOccupiedHeight(x + (int) Math.rint(Math.cos(angle) * ArenaSite.REACH), z + (int) Math.rint(Math.sin(angle) * ArenaSite.REACH),
					biome.sea ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState()) - floor;
		}
		return rim;
	}

	/** The median keeps cuts and walls of earth small on hilly ground. */
	private static int middleHeight(GenerationContext context, int x, int z) {
		int[] heights = new int[17];
		for (int i = 0; i < heights.length; i++) {
			double angle = Math.PI / 4 * i;
			int radius = i == 16 ? 0 : i < 8 ? 45 : 85;
			heights[i] = context.chunkGenerator().getFirstOccupiedHeight(x + (int) (Math.cos(angle) * radius), z + (int) (Math.sin(angle) * radius),
					Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
		}
		Arrays.sort(heights);
		return heights[heights.length / 2];
	}

	@Override
	public StructureType<?> type() {
		return WorldGen.ARENA;
	}
}
