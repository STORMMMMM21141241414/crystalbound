package io.github.crystalbound.guild;

import io.github.crystalbound.Crystalbound;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Looks for the nearest structure without holding up the server. Where a structure stands follows from the seed alone, and the threads
 * that generate the world ask the same, so a thread of its own can find it out. Only the last look into the saved chunk is done by the server.
 */
public final class Finder {
	/** All structures of one set that fit. */
	public record Goal(String set, Predicate<Structure> which) {
	}

	public record Found(String set, BlockPos pos, ChunkPos start, Structure structure) {
	}

	/** One possible place. */
	private record Place(String set, RandomSpreadStructurePlacement placement, List<Structure> structures, ChunkPos chunk, double distance) {
	}

	private static final Logger LOGGER = LoggerFactory.getLogger(Finder.class);
	private static final ExecutorService THREAD = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "Hunter Guild search");
		thread.setDaemon(true);
		thread.setPriority(Thread.MIN_PRIORITY);
		return thread;
	});
	/** A structure can stand this far from the place that was tried. */
	private static final int SLACK = 160;
	private static final int TRIES = 12;

	private Finder() {
	}

	static List<Structure> structures(ServerLevel level, Goal goal) {
		StructureSet set = set(level, goal);
		return set == null ? List.of() : set.structures().stream().map(StructureSet.StructureSelectionEntry::structure).map(Holder::value).filter(goal.which).toList();
	}

	private static StructureSet set(ServerLevel level, Goal goal) {
		return level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValue(ResourceKey.create(Registries.STRUCTURE_SET, Crystalbound.id(goal.set)));
	}

	/** The nearest one within {@code reach} blocks that the server finds {@code good}, or nothing. */
	public static CompletableFuture<Optional<Found>> nearest(ServerLevel level, List<Goal> goals, BlockPos from, int reach, Predicate<Found> good) {
		return look(level, goals, from, reach, good, new HashMap<>(), TRIES);
	}

	private static CompletableFuture<Optional<Found>> look(ServerLevel level, List<Goal> goals, BlockPos from, int reach, Predicate<Found> good, Map<String, Optional<Found>> known, int tries) {
		return CompletableFuture.supplyAsync(() -> {
			long begin = System.nanoTime();
			Found found = search(level, goals, from, reach, known);
			LOGGER.info("{} from {}: {} after {} ms, {} places", goals.getFirst().set, from, found == null ? null : found.pos, (System.nanoTime() - begin) / 1_000_000, known.size());
			return found;
		}, THREAD).exceptionally(problem -> {
			LOGGER.warn("The search for {} failed", goals, problem);
			return null;
		}).thenComposeAsync(found -> {
			if (found == null || tries == 0 || !level.getServer().isRunning()) {
				return CompletableFuture.completedFuture(Optional.<Found>empty());
			}
			if (stands(level, goals, found) && good.test(found)) {
				return CompletableFuture.completedFuture(Optional.of(found));
			}
			known.put(found.set + found.start, Optional.empty());
			return look(level, goals, from, reach, good, known, tries - 1);
		}, level.getServer()).whenComplete((found, problem) -> {
			if (problem != null) {
				LOGGER.warn("The look at the found structure failed", problem);
			}
		});
	}

	/** The chunk may be older than the structure. */
	private static boolean stands(ServerLevel level, List<Goal> goals, Found found) {
		for (Goal goal : goals) {
			if (structures(level, goal).contains(found.structure)) {
				return level.structureManager().checkStructurePresence(found.start, found.structure, set(level, goal).placement(), false) != StructureCheckResult.START_NOT_PRESENT;
			}
		}
		return false;
	}

	/** In rings of fields around the start. */
	private static Found search(ServerLevel level, List<Goal> goals, BlockPos from, int reach, Map<String, Optional<Found>> known) {
		Found best = null;
		double least = reach;
		for (Goal goal : goals) {
			List<Structure> structures = structures(level, goal);
			if (structures.isEmpty() || !(set(level, goal).placement() instanceof RandomSpreadStructurePlacement placement)) {
				continue;
			}
			int size = placement.spacing() * 16;
			for (int ring = 0; (ring - 1) * size - SLACK < least; ring++) {
				for (Place place : ring(level, goal.set, placement, structures, from, ring)) {
					if (place.distance - SLACK > least) {
						break;
					}
					if (!level.getServer().isRunning()) {
						return null;
					}
					Found found = known.computeIfAbsent(place.set + place.chunk, key -> at(level, place)).orElse(null);
					if (found != null && distance(found.pos, from) < least) {
						least = distance(found.pos, from);
						best = found;
					}
				}
			}
		}
		return best;
	}

	/** The nearest first. */
	private static List<Place> ring(ServerLevel level, String set, RandomSpreadStructurePlacement placement, List<Structure> structures, BlockPos from, int ring) {
		int spacing = placement.spacing();
		int fieldX = Math.floorDiv(from.getX() >> 4, spacing);
		int fieldZ = Math.floorDiv(from.getZ() >> 4, spacing);
		List<Place> places = new ArrayList<>();
		for (int x = -ring; x <= ring; x++) {
			for (int z = -ring; z <= ring; z += Math.abs(x) == ring || ring == 0 ? 1 : ring * 2) {
				ChunkPos chunk = placement.getPotentialStructureChunk(level.getSeed(), (fieldX + x) * spacing, (fieldZ + z) * spacing);
				if (placement.isStructureChunk(level.getChunkSource().getGeneratorState(), chunk.x(), chunk.z())) {
					places.add(new Place(set, placement, structures, chunk, Math.hypot(chunk.getMiddleBlockX() - from.getX(), chunk.getMiddleBlockZ() - from.getZ())));
				}
			}
		}
		places.sort(Comparator.comparingDouble(Place::distance));
		return places;
	}

	private static Optional<Found> at(ServerLevel level, Place place) {
		for (Structure structure : place.structures) {
			var generator = level.getChunkSource().getGenerator();
			var point = structure.findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), level.getChunkSource().randomState(),
					level.getServer().getStructureManager(), level.getSeed(), place.chunk, level, structure.biomes()::contains));
			if (point.isPresent()) {
				return Optional.of(new Found(place.set, point.get().position(), place.chunk, structure));
			}
		}
		return Optional.empty();
	}

	private static double distance(BlockPos a, BlockPos b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
	}
}
