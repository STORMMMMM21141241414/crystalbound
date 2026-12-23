package io.github.crystalbound.cult;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.story.StoryPlace;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import io.github.crystalbound.worldgen.ArenaStructure;
import io.github.crystalbound.worldgen.WorldBiomes;
import io.github.crystalbound.worldgen.WorldGen;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** A shrine, a camp or a fortress of the cult. */
public final class CampStructure extends Structure implements StoryPlace.Titled {
	public static final MapCodec<CampStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
			CampKind.CODEC.fieldOf("kind").forGetter(s -> s.kind)).apply(i, CampStructure::new));

	/** New players are safe near the middle of the world. */
	public static final int LOWEST_LEVEL = 5;
	/** To villages, arenas and temples, from edge to edge. */
	public static final int APART = 200;
	private static final int SEA_LEVEL = 63;
	private static final int HIGHEST = 180;
	private static final int VILLAGE = 50;
	private static final int TEMPLE = 30;
	private static final int ARENA = 75;
	private static final int LAST_TEMPLE = 90;

	private final CampKind kind;

	private CampStructure(StructureSettings settings, CampKind kind) {
		super(settings);
		this.kind = kind;
	}

	public CampKind kind() {
		return kind;
	}

	@Override
	public String title() {
		return "structure.crystalbound.camp_" + kind.id();
	}

	@Override
	public int titleColor() {
		return 0x6F8CFF;
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		int x = context.chunkPos().getMiddleBlockX();
		int z = context.chunkPos().getMiddleBlockZ();
		WorldBiomes biomes = ((WorldBiomes.Carrier) (Object) context.randomState().sampler()).crystalbound$biomes();
		if (biomes == null || biomes.level.surface(x, z) < LOWEST_LEVEL) {
			return Optional.empty();
		}
		Holder<Biome> biome = context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(SEA_LEVEL), QuartPos.fromBlock(z), context.randomState().sampler());
		if (!context.validBiome().test(biome)) {
			return Optional.empty();
		}
		// The middle of the chunk or a flatter place next to it
		BlockPos best = null;
		int least = kind.steepest + 1;
		for (int way = 0; way < 5 && least > 2; way++) {
			int shift = kind.reach / 2 + 6;
			int[] spot = flat(context, x + (way == 1 ? shift : way == 2 ? -shift : 0), z + (way == 3 ? shift : way == 4 ? -shift : 0));
			if (spot[1] < least) {
				least = spot[1];
				best = new BlockPos(x + (way == 1 ? shift : way == 2 ? -shift : 0), spot[0], z + (way == 3 ? shift : way == 4 ? -shift : 0));
			}
		}
		if (best == null || crowded(context, best)) {
			return Optional.empty();
		}
		BlockPos middle = best;
		CampPlan.Wood wood = biome.value().getBaseTemperature() < 0.4F ? CampPlan.Wood.SPRUCE : biome.value().getBaseTemperature() > 1 ? CampPlan.Wood.ACACIA : CampPlan.Wood.DARK_OAK;
		int variant = context.random().nextInt(CampPlan.VARIANTS);
		Rotation turn = Rotation.getRandom(context.random());
		return Optional.of(new GenerationStub(middle, pieces -> pieces.addPiece(new CampPiece(kind, wood, variant, middle, turn))));
	}

	/** Height of the ground around a place and the steps in it. Water counts as too steep. */
	private int[] flat(GenerationContext context, int x, int z) {
		int samples = kind == CampKind.SHRINE ? 5 : 9;
		int[] heights = new int[samples];
		for (int i = 0; i < samples; i++) {
			double angle = Math.PI * 2 * i / (samples - 1);
			double radius = i == samples - 1 ? 0 : kind.reach;
			int px = x + (int) Math.rint(Math.cos(angle) * radius);
			int pz = z + (int) Math.rint(Math.sin(angle) * radius);
			heights[i] = context.chunkGenerator().getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
			if (heights[i] < SEA_LEVEL - 1 || heights[i] > HIGHEST) {
				return new int[] {0, Integer.MAX_VALUE};
			}
		}
		Arrays.sort(heights);
		return new int[] {heights[samples / 2], heights[samples - 1] - heights[0]};
	}

	private boolean crowded(GenerationContext context, BlockPos middle) {
		ChunkPos chunk = ChunkPos.containing(middle);
		if (LastTemple.place() != null && LastTemple.place().atY(0).closerThan(middle.atY(0), APART + kind.reach + LAST_TEMPLE)) {
			return true;
		}
		// The larger one stays.
		for (CampKind other : CampKind.values()) {
			if (other.ordinal() > kind.ordinal() && placed(context, "camp_" + other.id(), middle, kind.reach + other.reach + 60)) {
				return true;
			}
		}
		return ArenaStructure.near(context.chunkGenerator(), context.registryAccess(), context.randomState(), context.seed(), chunk, (APART + kind.reach + ARENA >> 4) + 1)
				|| villageNear(context, middle)
				|| StoryTempleStructure.near(context.chunkGenerator(), context.registryAccess(), context.randomState(), context.structureTemplateManager(), context.seed(), chunk,
						context.heightAccessor(), APART + kind.reach + TEMPLE);
	}

	private static boolean placed(GenerationContext context, String name, BlockPos middle, int distance) {
		StructureSet set = context.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(ResourceKey.create(Registries.STRUCTURE_SET, Crystalbound.id(name)));
		return set != null && !around(context, set, middle, distance).isEmpty();
	}

	/** The chunks around a place in which one of a set may start. */
	private static java.util.Set<ChunkPos> around(GenerationContext context, StructureSet set, BlockPos middle, int distance) {
		java.util.Set<ChunkPos> found = new java.util.HashSet<>();
		if (!(set.placement() instanceof RandomSpreadStructurePlacement placement)) {
			return found;
		}
		int step = placement.spacing() * 16;
		for (int x = middle.getX() - distance; x < middle.getX() + distance + step; x += step) {
			for (int z = middle.getZ() - distance; z < middle.getZ() + distance + step; z += step) {
				ChunkPos start = placement.getPotentialStructureChunk(context.seed(), Math.min(x, middle.getX() + distance) >> 4, Math.min(z, middle.getZ() + distance) >> 4);
				if (Math.hypot(start.getMiddleBlockX() - middle.getX(), start.getMiddleBlockZ() - middle.getZ()) < distance) {
					found.add(start);
				}
			}
		}
		return found;
	}

	private boolean villageNear(GenerationContext context, BlockPos middle) {
		StructureSet villages = context.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(BuiltinStructureSets.VILLAGES);
		if (villages == null) {
			return false;
		}
		for (ChunkPos start : around(context, villages, middle, APART + kind.reach + VILLAGE)) {
			for (StructureSet.StructureSelectionEntry entry : villages.structures()) {
				Structure village = entry.structure().value();
				if (village.findValidGenerationPoint(new GenerationContext(context.registryAccess(), context.chunkGenerator(), context.biomeSource(), context.randomState(),
						context.structureTemplateManager(), context.seed(), start, context.heightAccessor(), village.biomes()::contains)).isPresent()) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether a tree as large as a house would reach into a camp. Only while a chunk gets its decoration. */
	public static boolean near(WorldGenLevel level, BlockPos pos) {
		ChunkPos middle = ChunkPos.containing(pos);
		for (int x = middle.x() - 1; x <= middle.x() + 1; x++) {
			for (int z = middle.z() - 1; z <= middle.z() + 1; z++) {
				for (var entry : level.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().entrySet()) {
					if (!(entry.getKey() instanceof CampStructure)) {
						continue;
					}
					for (long packed : entry.getValue()) {
						ChunkPos at = ChunkPos.unpack(packed);
						StructureStart start = level.getChunk(at.x(), at.z(), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(entry.getKey());
						if (start != null && start.isValid() && start.getPieces().getFirst() instanceof CampPiece camp && camp.distance(pos) < 10) {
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
		return WorldGen.CAMP;
	}
}
