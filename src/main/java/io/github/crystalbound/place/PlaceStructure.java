package io.github.crystalbound.place;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.cult.CampStructure;
import io.github.crystalbound.story.StoryPlace;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import io.github.crystalbound.worldgen.ArenaStructure;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** One of the {@link PlaceKind}s. It looks around the middle of its chunk for a spot that suits it. */
public final class PlaceStructure extends Structure implements StoryPlace.Titled {
	public static final MapCodec<PlaceStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
			PlaceKind.CODEC.fieldOf("kind").forGetter(s -> s.kind)).apply(i, PlaceStructure::new));
	static final StructureType<PlaceStructure> TYPE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Crystalbound.id("place"), () -> CODEC);
	static final StructurePieceType PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Crystalbound.id("place"), PlacePiece::new);

	private static final int SEA_LEVEL = 63;
	private static final int HIGHEST = 230;
	/** So far from the middle of its chunk a place can stand. All its chunks must stay within eight of the first one. */
	private static final int SEARCH = 88;
	/** Measuring the ground is slow, so only so many spots are tried. */
	private static final int TRIES = 14;
	private static final int START = 48;
	private static final int VILLAGE = 62;
	private static final int ARENA = 90;
	private static final int TEMPLE = 45;
	private static final int BESIDE = 24;

	private record Key(long seed, PlaceKind kind, long chunk) {
	}

	private record Spot(BlockPos middle, Rotation turn) {
	}

	/** Neighbours ask for the same spots again and again. */
	private static final Map<Key, Optional<Spot>> SPOTS = new ConcurrentHashMap<>();
	private static final int REMEMBERED = 20000;

	private final PlaceKind kind;

	private PlaceStructure(StructureSettings settings, PlaceKind kind) {
		super(settings);
		this.kind = kind;
	}

	/** Loading this class registers everything else. */
	static void register() {
	}

	public PlaceKind kind() {
		return kind;
	}

	@Override
	public String title() {
		return "structure.crystalbound.place_" + kind.id();
	}

	@Override
	public int titleColor() {
		return kind.color;
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		Spot spot = spot(context).orElse(null);
		if (spot == null || crowded(context, spot.middle)) {
			return Optional.empty();
		}
		float warmth = biome(context, spot.middle.getX(), spot.middle.getZ()).value().getBaseTemperature();
		PlacePlan.Wood wood = warmth < 0.4F ? PlacePlan.Wood.SPRUCE : warmth > 1 ? PlacePlan.Wood.ACACIA : PlacePlan.Wood.OAK;
		int variant = context.random().nextInt(PlacePlan.VARIANTS);
		// The biome is asked for at the surface, because that is where one looks for the place.
		return Optional.of(new GenerationStub(spot.middle, pieces -> pieces.addPiece(new PlacePiece(kind, wood, variant, spot.middle, spot.turn))));
	}

	/** Where it would stand if nothing else was in the way. */
	private Optional<Spot> spot(GenerationContext context) {
		if (SPOTS.size() > REMEMBERED) {
			SPOTS.clear();
		}
		Key key = new Key(context.seed(), kind, context.chunkPos().pack());
		Optional<Spot> known = SPOTS.get(key);
		if (known == null) {
			known = Optional.ofNullable(switch (kind.ground) {
				case FLAT -> flat(context, spots(context, 16));
				case RIVER -> river(context);
				case WATER -> wreck(context);
				case HIDDEN -> hidden(context);
			});
			SPOTS.put(key, known);
		}
		return known;
	}

	private static Holder<Biome> biome(GenerationContext context, int x, int z) {
		return context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(SEA_LEVEL + 40), QuartPos.fromBlock(z), context.randomState().sampler());
	}

	/** All spots in the right biome, the nearest first. */
	private static List<int[]> spots(GenerationContext context, int step) {
		int x = context.chunkPos().getMiddleBlockX();
		int z = context.chunkPos().getMiddleBlockZ();
		List<int[]> spots = new ArrayList<>();
		for (int dx = -SEARCH; dx <= SEARCH; dx += step) {
			for (int dz = -SEARCH; dz <= SEARCH; dz += step) {
				if (Math.hypot(x + dx, z + dz) > START && context.validBiome().test(biome(context, x + dx, z + dz))) {
					spots.add(new int[] {x + dx, z + dz, dx * dx + dz * dz});
				}
			}
		}
		spots.sort(Comparator.comparingInt(s -> s[2]));
		return spots;
	}

	private static int height(GenerationContext context, int x, int z) {
		return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
	}

	private Rotation turn(GenerationContext context) {
		return Rotation.values()[(int) Math.floorMod(context.seed() ^ context.chunkPos().pack() * 31 + kind.ordinal(), 4L)];
	}

	private Spot flat(GenerationContext context, List<int[]> spots) {
		int step = Math.max(1, spots.size() / TRIES);
		Spot best = null;
		int least = kind.steepest + 1;
		for (int i = 0; i < spots.size() && least > 3; i += step) {
			int[] heights = new int[9];
			boolean dry = true;
			for (int j = 0; j < 9 && dry; j++) {
				double angle = Math.PI * 2 * j / 8;
				int radius = j == 8 ? 0 : kind.pad;
				heights[j] = height(context, spots.get(i)[0] + (int) Math.rint(Math.cos(angle) * radius), spots.get(i)[1] + (int) Math.rint(Math.sin(angle) * radius));
				dry = heights[j] >= SEA_LEVEL - 1 && heights[j] <= HIGHEST;
			}
			if (!dry) {
				continue;
			}
			Arrays.sort(heights);
			if (heights[8] - heights[0] < least) {
				least = heights[8] - heights[0];
				best = new Spot(new BlockPos(spots.get(i)[0], heights[4], spots.get(i)[1]), turn(context));
			}
		}
		return best;
	}

	/** Water in the middle and a bank on both sides. */
	private Spot river(GenerationContext context) {
		List<int[]> spots = spots(context, 8);
		int step = Math.max(1, spots.size() / (TRIES * 2));
		int end = kind.reach - 3;
		for (int i = 0; i < spots.size(); i += step) {
			int x = spots.get(i)[0];
			int z = spots.get(i)[1];
			if (height(context, x, z) > SEA_LEVEL - 4) {
				continue;
			}
			for (Rotation turn : List.of(Rotation.NONE, Rotation.CLOCKWISE_90)) {
				boolean along = turn == Rotation.NONE;
				int a = height(context, along ? x : x + end, along ? z + end : z);
				int b = height(context, along ? x : x - end, along ? z - end : z);
				if (a >= SEA_LEVEL - 1 && b >= SEA_LEVEL - 1 && a <= SEA_LEVEL + 7 && b <= SEA_LEVEL + 7 && Math.abs(a - b) <= 5) {
					return new Spot(new BlockPos(x, Math.max(SEA_LEVEL, (a + b) / 2), z), turn);
				}
			}
		}
		return null;
	}

	/** Deep enough to dive, but not in the middle of the sea. */
	private Spot wreck(GenerationContext context) {
		List<int[]> spots = spots(context, 16);
		int step = Math.max(1, spots.size() / (TRIES * 2));
		for (int i = 0; i < spots.size(); i += step) {
			int x = spots.get(i)[0];
			int z = spots.get(i)[1];
			int[] heights = {height(context, x, z), 0, 0, 0, 0};
			if (heights[0] > SEA_LEVEL - 7 || heights[0] < SEA_LEVEL - 24) {
				continue;
			}
			for (int j = 0; j < 4; j++) {
				heights[j + 1] = height(context, x + (j == 0 ? 7 : j == 1 ? -7 : 0), z + (j == 2 ? 7 : j == 3 ? -7 : 0));
			}
			Arrays.sort(heights);
			if (heights[4] - heights[0] <= 6 && heights[4] <= SEA_LEVEL - 5) {
				return new Spot(new BlockPos(x, heights[1], z), turn(context));
			}
		}
		return null;
	}

	/** Behind the houses of a village, or at the beach. */
	private Spot hidden(GenerationContext context) {
		BlockPos middle = context.chunkPos().getMiddleBlockPosition(0);
		List<int[]> beside = new ArrayList<>();
		for (BlockPos village : stands(context, BuiltinStructureSets.VILLAGES, middle, SEARCH + VILLAGE, 0)) {
			for (int i = 0; i < 10; i++) {
				int x = village.getX() + (int) Math.rint(Math.cos(i * 0.63) * (VILLAGE + 4));
				int z = village.getZ() + (int) Math.rint(Math.sin(i * 0.63) * (VILLAGE + 4));
				if (Math.max(Math.abs(x - middle.getX()), Math.abs(z - middle.getZ())) <= SEARCH) {
					beside.add(new int[] {x, z, i});
				}
			}
		}
		Spot spot = flat(context, beside);
		return spot != null ? spot : flat(context, spots(context, 8).stream().filter(s -> biome(context, s[0], s[1]).is(PlaceMaps.BEACHES)).toList());
	}

	// ---- neighbours ----

	private boolean crowded(GenerationContext context, BlockPos middle) {
		ChunkPos chunk = ChunkPos.containing(middle);
		if (LastTemple.place() != null && LastTemple.place().atY(0).closerThan(middle.atY(0), 260)) {
			return true;
		}
		var sets = context.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
		// The rarer one stays.
		for (PlaceKind other : PlaceKind.values()) {
			StructureSet set = other.ordinal() < kind.ordinal() ? sets.getValue(set("place_" + other.id())) : null;
			if (set == null || !(set.structures().getFirst().structure().value() instanceof PlaceStructure place)) {
				continue;
			}
			int apart = kind.reach + other.reach + BESIDE;
			for (ChunkPos start : CampStructure.around(context, set, middle, apart + SEARCH * 2)) {
				Spot spot = place.spot(at(context, start, place)).orElse(null);
				if (spot != null && spot.middle.atY(0).closerThan(middle.atY(0), apart)) {
					return true;
				}
			}
		}
		return ArenaStructure.near(context.chunkGenerator(), context.registryAccess(), context.randomState(), context.seed(), chunk, (kind.reach + ARENA >> 4) + 1)
				|| StoryTempleStructure.near(context.chunkGenerator(), context.registryAccess(), context.randomState(), context.structureTemplateManager(), context.seed(), chunk,
						context.heightAccessor(), kind.reach + TEMPLE)
				|| !stands(context, BuiltinStructureSets.VILLAGES, middle, kind == PlaceKind.SMUGGLERS_DEN ? VILLAGE - 4 : VILLAGE + kind.reach, 0).isEmpty()
				|| List.of("camp_shrine", "camp_small", "camp_large", "camp_fortress").stream().anyMatch(camp -> !stands(context, set(camp), middle, kind.reach + 14, 40).isEmpty());
	}

	private static ResourceKey<StructureSet> set(String name) {
		return ResourceKey.create(Registries.STRUCTURE_SET, Crystalbound.id(name));
	}

	private static GenerationContext at(GenerationContext context, ChunkPos chunk, Structure structure) {
		return new GenerationContext(context.registryAccess(), context.chunkGenerator(), context.biomeSource(), context.randomState(), context.structureTemplateManager(), context.seed(),
				chunk, context.heightAccessor(), structure.biomes()::contains);
	}

	/** Where structures of one set really stand around a place. They can be {@code slack} blocks off the middle of their chunk. */
	private static List<BlockPos> stands(GenerationContext context, ResourceKey<StructureSet> name, BlockPos middle, int distance, int slack) {
		StructureSet set = context.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(name);
		if (set == null) {
			return List.of();
		}
		List<BlockPos> found = new ArrayList<>();
		for (ChunkPos start : CampStructure.around(context, set, middle, distance + slack)) {
			for (StructureSet.StructureSelectionEntry entry : set.structures()) {
				Structure structure = entry.structure().value();
				var point = structure.findValidGenerationPoint(at(context, start, structure));
				if (point.isPresent()) {
					if (point.get().position().atY(0).closerThan(middle.atY(0), distance + (slack > 0 ? 9 : 0))) {
						found.add(point.get().position());
					}
					break;
				}
			}
		}
		return found;
	}

	/** Whether a tree as large as a house would reach into a place. Only while a chunk gets its decoration. */
	public static boolean near(WorldGenLevel level, BlockPos pos) {
		ChunkPos middle = ChunkPos.containing(pos);
		for (int x = middle.x() - 1; x <= middle.x() + 1; x++) {
			for (int z = middle.z() - 1; z <= middle.z() + 1; z++) {
				for (var entry : level.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().entrySet()) {
					if (!(entry.getKey() instanceof PlaceStructure)) {
						continue;
					}
					for (long packed : entry.getValue()) {
						ChunkPos at = ChunkPos.unpack(packed);
						StructureStart start = level.getChunk(at.x(), at.z(), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(entry.getKey());
						if (start != null && start.isValid() && start.getPieces().getFirst() instanceof PlacePiece place && place.distance(pos) < 10) {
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
		return TYPE;
	}
}
