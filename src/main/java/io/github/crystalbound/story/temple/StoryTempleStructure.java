package io.github.crystalbound.story.temple;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryPlace;
import io.github.crystalbound.worldgen.WorldBiomes;
import io.github.crystalbound.worldgen.WorldGen;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** The temple of a boss of the story. It looks for a flat place near the middle of its {@link PatchPlacement patch}. */
public final class StoryTempleStructure extends Structure implements StoryPlace.Titled {
	public static final MapCodec<StoryTempleStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
			Codec.STRING.xmap(s -> StoryBoss.valueOf(s.toUpperCase(Locale.ROOT)), StoryBoss::id).fieldOf("boss").forGetter(s -> s.boss),
			Codec.BOOL.optionalFieldOf("cave", false).forGetter(s -> s.cave))
			.apply(i, StoryTempleStructure::new));

	private static final ResourceKey<StructureSet> SET = ResourceKey.create(Registries.STRUCTURE_SET, Crystalbound.id("temples"));
	private static final int SEA_LEVEL = 63;
	private static final int HIGHEST_FLOOR = 200;
	/** A building may reach 8 chunks from its start, the temple itself takes two of them. */
	private static final int SHIFT = 88;
	/** The biome and the patch are the same this far around the temple. */
	private static final int AROUND = 26;
	/** Hills up to this height are cut and filled. */
	private static final int STEEPEST = 20;
	/** Between a temple and the start of a village, which reaches about 5 chunks. */
	private static final int FREE = 150;
	/** Trees as large as houses keep this distance to the steps. */
	private static final double LANDMARKS = 15;

	/** A possible place. {@code quality} is better the lower it is. */
	private record Spot(int x, int floor, int z, Rotation turn, double quality) {
	}

	private final StoryBoss boss;
	private final boolean cave;

	private StoryTempleStructure(StructureSettings settings, StoryBoss boss, boolean cave) {
		super(settings);
		this.boss = boss;
		this.cave = cave;
	}

	@Override
	public String title() {
		return "structure.crystalbound.temple_" + boss.id();
	}

	@Override
	public int titleColor() {
		return boss.color;
	}

	public StoryBoss boss() {
		return boss;
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		int x = context.chunkPos().getMiddleBlockX();
		int z = context.chunkPos().getMiddleBlockZ();
		Spot best = null;
		for (int ring = 0; ring <= 4; ring++) {
			for (int way = 0; way < (ring == 0 ? 1 : 8); way++) {
				double angle = Math.PI / 4 * way + ring * 0.4;
				int sx = x + (int) Math.rint(Math.cos(angle) * ring * SHIFT / 4);
				int sz = z + (int) Math.rint(Math.sin(angle) * ring * SHIFT / 4);
				Spot spot = cave ? below(context, sx, sz) : above(context, sx, sz, ring);
				if (spot != null && (best == null || spot.quality < best.quality)) {
					best = spot;
				}
			}
			if (best != null && best.quality <= 3 + ring * 2) {
				break;
			}
		}
		if (best == null) {
			return Optional.empty();
		}
		TempleSite site = new TempleSite(boss, best.x, best.floor, best.z, best.turn, cave);
		return Optional.of(new GenerationStub(new BlockPos(best.x, best.floor, best.z), pieces -> pieces.addPiece(new StoryTemplePiece(site))));
	}

	/** Whether the whole temple stands in its biome and in one patch, so that two temples never meet. */
	private static boolean fits(GenerationContext context, int x, int y, int z) {
		WorldBiomes biomes = ((WorldBiomes.Carrier) (Object) context.randomState().sampler()).crystalbound$biomes();
		long patch = biomes == null ? 0 : biomes.patch(context.chunkPos().getMiddleBlockX(), context.chunkPos().getMiddleBlockZ());
		for (int i = 0; i < 5; i++) {
			int px = x + (i == 0 ? 0 : (i & 1) == 0 ? AROUND : -AROUND);
			int pz = z + (i == 0 ? 0 : i <= 2 ? AROUND : -AROUND);
			if (!context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(px), QuartPos.fromBlock(y), QuartPos.fromBlock(pz), context.randomState().sampler()))
					|| biomes != null && biomes.patch(px, pz) != patch) {
				return false;
			}
		}
		return true;
	}

	private static Spot above(GenerationContext context, int x, int z, int ring) {
		// Measuring the ground is slow, so look at the biome first.
		if (!fits(context, x, SEA_LEVEL, z)) {
			return null;
		}
		IntBinaryOperator ground = (px, pz) -> context.chunkGenerator().getFirstOccupiedHeight(x + px, z + pz, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
		int[] around = new int[9];
		for (int i = 0; i < 9; i++) {
			around[i] = ground.applyAsInt((i % 3 - 1) * 15, (i / 3 - 1) * 15);
		}
		int[] sorted = around.clone();
		Arrays.sort(sorted);
		int floor = sorted[4];
		if (sorted[1] < SEA_LEVEL - 1 || floor > HIGHEST_FLOOR || sorted[8] - sorted[0] > STEEPEST) {
			return null;
		}
		// The entrance looks to where the ground goes on as flat as possible, rather down than up.
		Rotation turn = Rotation.NONE;
		double least = Double.MAX_VALUE;
		for (Rotation rotation : Rotation.values()) {
			BlockPos before = new BlockPos(0, 0, -30).rotate(rotation);
			int step = ground.applyAsInt(before.getX(), before.getZ()) - floor;
			double effort = step > 0 ? step * 2 : -step;
			if (effort < least) {
				least = effort;
				turn = rotation;
			}
		}
		return new Spot(x, floor, z, turn, sorted[8] - sorted[0] + least * 0.5 + ring * 0.5);
	}

	/** In the rock, far enough below the surface. */
	private static Spot below(GenerationContext context, int x, int z) {
		int surface = Integer.MIN_VALUE;
		for (int floor = context.heightAccessor().getMinY() + 14; floor <= 10; floor += 8) {
			if (!fits(context, x, floor + 6, z)) {
				continue;
			}
			if (surface == Integer.MIN_VALUE) {
				surface = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
			}
			if (floor + TempleSite.CAVERN + 8 < surface) {
				return new Spot(x, floor, z, Rotation.values()[Math.floorMod(x + z, 4)], 0);
			}
		}
		return null;
	}

	/** Whether a temple stands so close to a chunk that a village there could reach into it. */
	public static boolean near(ChunkGenerator generator, RegistryAccess registries, RandomState random, StructureTemplateManager templates, long seed, ChunkPos chunk, LevelHeightAccessor heights) {
		return near(generator, registries, random, templates, seed, chunk, heights, FREE);
	}

	/** Whether a temple stands less than so many blocks away. */
	public static boolean near(ChunkGenerator generator, RegistryAccess registries, RandomState random, StructureTemplateManager templates, long seed, ChunkPos chunk, LevelHeightAccessor heights,
			int free) {
		StructureSet temples = registries.lookupOrThrow(Registries.STRUCTURE_SET).getValue(SET);
		if (temples == null || !(temples.placement() instanceof PatchPlacement placement)) {
			return false;
		}
		for (ChunkPos start : placement.around(seed, chunk, (free + SHIFT >> 4) + 1)) {
			for (StructureSet.StructureSelectionEntry entry : temples.structures()) {
				Structure structure = entry.structure().value();
				Optional<GenerationStub> found = structure.findValidGenerationPoint(new GenerationContext(registries, generator, generator.getBiomeSource(), random, templates, seed, start, heights,
						structure.biomes()::contains));
				if (found.isPresent()) {
					BlockPos temple = found.get().position();
					if (Math.hypot(temple.getX() - chunk.getMiddleBlockX(), temple.getZ() - chunk.getMiddleBlockZ()) < free) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** Whether something large that grows here would reach into a temple. Only while a chunk gets its decoration. */
	public static boolean near(WorldGenLevel level, BlockPos pos) {
		ChunkPos middle = ChunkPos.containing(pos);
		for (int x = middle.x() - 1; x <= middle.x() + 1; x++) {
			for (int z = middle.z() - 1; z <= middle.z() + 1; z++) {
				for (var entry : level.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().entrySet()) {
					if (!(entry.getKey() instanceof StoryTempleStructure)) {
						continue;
					}
					for (long packed : entry.getValue()) {
						ChunkPos at = ChunkPos.unpack(packed);
						StructureStart start = level.getChunk(at.x(), at.z(), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(entry.getKey());
						if (start != null && start.isValid() && start.getPieces().getFirst() instanceof StoryTemplePiece piece && piece.distance(pos) < LANDMARKS) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	@Override
	public StructureType<?> type() {
		return WorldGen.STORY_TEMPLE;
	}
}
