package io.github.crystalbound.story.temple;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Chamber;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** The temple of a boss of the story. It looks for a flat place near the middle of its {@link PatchPlacement patch}. */
public final class StoryTempleStructure extends Structure implements StoryPlace.Titled {
	public static final MapCodec<StoryTempleStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
			Codec.STRING.xmap(s -> StoryBoss.valueOf(s.toUpperCase(Locale.ROOT)), StoryBoss::id).fieldOf("boss").forGetter(s -> s.boss),
			Codec.BOOL.optionalFieldOf("cave", false).forGetter(s -> s.cave))
			.apply(i, StoryTempleStructure::new));

	private static final ResourceKey<StructureSet> SET = ResourceKey.create(Registries.STRUCTURE_SET, Crystalbound.id("temples"));
	private static final int SEA_LEVEL = 63;
	private static final int HIGHEST_FLOOR = 250;
	/** So high above the ground there is never a biome of the caves. */
	private static final int SKY = 250;
	/** A building may reach 8 chunks from its start. The arena is in the north of the temple, so the temple is searched so far south of the start, */
	public static final int SOUTH = 52;
	/** and from there so far to the east and west, */
	private static final int SHIFT_X = 68;
	/** and to the north and south, which is less for a temple behind its arena. */
	private static final int SHIFT_Z = 54;
	private static final int SHIFT_CAVE = 42;
	/** No temple is further from its start. */
	private static final int SHIFT = SOUTH + SHIFT_Z;
	/** From the ground down to the floor of the arena, with some rock between them. */
	static final int BELOW = Chamber.UP + 8;
	/** The biome and the patch are the same this far around the temple. */
	private static final int AROUND = 26;
	/** Hills up to this height are cut and filled. The flattest place of the patch comes first. */
	private static final int STEEPEST = 44;
	/** The hall itself never reaches into another biome. */
	private static final int INNER = 9;
	/** So many of the corners may lie in another biome. */
	private static final int CORNERS = 2;
	/** Between a temple and the start of a village, which reaches about 5 chunks. */
	private static final int FREE = 150;
	/** Below the ground the biome counts so far above the floor. */
	private static final int HALL = 6;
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
		int z = context.chunkPos().getMiddleBlockZ() + SOUTH;
		Spot best = null;
		for (int ring = 0; ring <= 4; ring++) {
			for (int way = 0; way < (ring == 0 ? 1 : 8); way++) {
				double angle = Math.PI / 4 * way + ring * 0.4;
				int sx = x + (int) Math.rint(Math.cos(angle) * ring * SHIFT_X / 4);
				int sz = z + (int) Math.rint(Math.sin(angle) * ring * (cave ? SHIFT_CAVE : SHIFT_Z) / 4);
				Spot spot = cave ? below(context, sx, sz, ring) : above(context, sx, sz, ring);
				if (spot != null && (best == null || spot.quality < best.quality)) {
					best = spot;
				}
			}
			if (best != null && best.quality <= 6 + ring * 3) {
				break;
			}
		}
		if (best == null) {
			return Optional.empty();
		}
		TempleSite site = new TempleSite(boss, best.x, best.floor, best.z, best.turn, cave, cave ? best.floor + 3 : lowest(context, best.x, best.floor, best.z) - BELOW);
		return Optional.of(new GenerationStub(new BlockPos(best.x, cave ? best.floor + HALL : best.floor, best.z), pieces -> {
			pieces.addPiece(new StoryTemplePiece(site));
			pieces.addPiece(new ArenaPiece(site.arena(), site.turn()));
		}));
	}

	/** How many corners of the temple lie outside of its biome, or -1 if it does not fit here. It always stands in one patch, so that two temples never meet. */
	private static int outside(GenerationContext context, int x, int y, int z) {
		WorldBiomes biomes = ((WorldBiomes.Carrier) (Object) context.randomState().sampler()).crystalbound$biomes();
		long patch = biomes == null ? 0 : biomes.patch(context.chunkPos().getMiddleBlockX(), context.chunkPos().getMiddleBlockZ() + SOUTH);
		int outside = 0;
		// The middle, the hall around it, and the corners
		for (int i = 0; i < 9; i++) {
			int far = i == 0 ? 0 : i <= 4 ? INNER : AROUND;
			int px = x + ((i & 1) == 0 ? far : -far);
			int pz = z + ((i & 3) == 1 || (i & 3) == 2 ? far : -far);
			if (!biome(context, px, y, pz) && (i <= 4 || ++outside > CORNERS) || biomes != null && biomes.patch(px, pz) != patch) {
				return -1;
			}
		}
		return outside;
	}

	private static boolean biome(GenerationContext context, int x, int y, int z) {
		return context.validBiome().test(context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), context.randomState().sampler()));
	}

	/** The lowest ground above the arena in the north of a temple. */
	private static int lowest(GenerationContext context, int x, int floor, int z) {
		int lowest = floor;
		for (int px = -2; px <= 2; px++) {
			for (int pz = -2; pz <= 2; pz++) {
				double far = Math.hypot(px, pz) * 28;
				if (far <= Chamber.RADIUS) {
					int ground = context.chunkGenerator().getFirstOccupiedHeight(x + px * 28, z - ArenaSite.STAIRS + pz * 28, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
					// Its ceiling comes down towards the edge.
					lowest = Math.min(lowest, ground + (far > 50 ? 8 : 0));
				}
			}
		}
		return lowest;
	}

	private static Spot above(GenerationContext context, int x, int z, int ring) {
		// Measuring the ground is slow, so look at the biome first.
		int outside = outside(context, x, SKY, z);
		if (outside < 0) {
			return null;
		}
		IntBinaryOperator ground = (px, pz) -> context.chunkGenerator().getFirstOccupiedHeight(x + px, z + pz, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
		int[] around = new int[9];
		for (int i = 0; i < 9; i++) {
			around[i] = ground.applyAsInt((i % 3 - 1) * 15, (i / 3 - 1) * 15);
		}
		int[] sorted = around.clone();
		Arrays.sort(sorted);
		// In the sea and in swamps it gets an island of its own, just above the water.
		int floor = Math.max(sorted[4], SEA_LEVEL);
		int hills = Math.max(sorted[8], SEA_LEVEL - 1) - Math.max(sorted[0], SEA_LEVEL - 1);
		int water = Math.max(0, SEA_LEVEL - 1 - sorted[0]);
		if (floor > HIGHEST_FLOOR || hills > STEEPEST || !biome(context, x, floor, z)) {
			return null;
		}
		// The entrance looks to where the ground goes on as flat as possible, rather down than up.
		Rotation turn = Rotation.NONE;
		double least = Double.MAX_VALUE;
		for (Rotation rotation : Rotation.values()) {
			BlockPos before = new BlockPos(0, 0, -30).rotate(rotation);
			int step = Math.max(ground.applyAsInt(before.getX(), before.getZ()), SEA_LEVEL - 1) - floor;
			double effort = step > 0 ? step * 2 : -step;
			if (effort < least) {
				least = effort;
				turn = rotation;
			}
		}
		return new Spot(x, floor, z, turn, hills + water * 0.15 + least * 0.5 + outside * 3 + ring * 0.5);
	}

	/** In the rock, far enough below the surface. */
	private static Spot below(GenerationContext context, int x, int z, int ring) {
		int surface = Integer.MIN_VALUE;
		Spot best = null;
		for (int floor = -44; floor <= 10; floor += 4) {
			int outside = outside(context, x, floor + HALL, z);
			// The biomes of the caves also lie above each other.
			if (outside < 0 || best != null && best.quality <= outside * 3 + ring * 0.5 || !biome(context, x, floor + HALL - 5, z) || !biome(context, x, floor + HALL + 5, z)) {
				continue;
			}
			if (surface == Integer.MIN_VALUE) {
				surface = lowest(context, x, 400, z - 24);
			}
			if (floor + BELOW + 3 >= surface) {
				break;
			}
			best = new Spot(x, floor, z, Rotation.CLOCKWISE_180, outside * 3 + ring * 0.5);
		}
		return best;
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
						// A neighbour may know a temple that starts too far away to be asked for here.
						if (!level.hasChunk(at.x(), at.z())) {
							continue;
						}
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

	/** What comes after it, like geodes, springs and trees, stays out. */
	@Override
	public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, PiecesContainer pieces) {
		if (pieces.pieces().getFirst() instanceof StoryTemplePiece piece && piece.space().intersects(chunkBox)) {
			level.getChunk(chunk.x(), chunk.z()).setAttached(ModAttachments.TEMPLE, piece.space());
		}
	}

	@Override
	public StructureType<?> type() {
		return WorldGen.STORY_TEMPLE;
	}
}
