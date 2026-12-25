package io.github.crystalbound.worldgen;

import io.github.crystalbound.Crystalbound;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Up to version 1.0.4 the arenas of the rare biomes could be saved but not read again. The game then forgot them: no boss could be
 * called there any more, and chunks that were made afterwards got no part of the arena. An arena follows from the seed alone, so
 * it is worked out once more, and what is missing of it is built, but only where nobody can have built anything.
 */
public final class LostArenas {
	private static final Logger LOGGER = LoggerFactory.getLogger("crystalbound");

	/** What the landscape is made of. */
	private static final TagKey<Block> NATURAL = TagKey.create(Registries.BLOCK, Crystalbound.id("natural_ground"));
	/** What landmarks are made of, and players build with, too. */
	private static final TagKey<Block> LANDMARK = TagKey.create(Registries.BLOCK, Crystalbound.id("landmark_stuff"));
	/** Ticks somebody was close to a chunk. After the first nobody knows any more who placed a block that landmarks have, too. */
	private static final long PASSED_BY = 20 * 60;
	private static final long STAYED = 20 * 60 * 10;
	/** Of the time of a tick, in nanoseconds. */
	private static final long BUDGET = 12_000_000;

	private static final Queue<Job> FOUND = new ConcurrentLinkedQueue<>();
	private static final Deque<Job> JOBS = new ArrayDeque<>();

	private enum Look { THERE, MISSING, TAKEN }

	private static final class Job {
		final ServerLevel level;
		final ArenaStructure arena;
		final ArenaPiece piece;
		final ChunkPos home;
		final String name;
		/** Chunks still to look at. The one with the altar is the last: as long as it is missing, all of this starts anew with the next visit. */
		final Deque<ChunkPos> open = new ArrayDeque<>();
		final List<ChunkPos> missing = new ArrayList<>();
		boolean building;
		int built;
		/** Why somebody may have built there. */
		String why = "";

		Job(ServerLevel level, ArenaStructure arena, ArenaPiece piece, ChunkPos home, String name) {
			this.level = level;
			this.arena = arena;
			this.piece = piece;
			this.home = home;
			this.name = name;
			BoundingBox box = piece.getBoundingBox();
			for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
				for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
					if (x != home.x() || z != home.z()) {
						open.add(new ChunkPos(x, z));
					}
				}
			}
			open.add(home);
		}

		boolean same(Job other) {
			return level == other.level && home.equals(other.home);
		}
	}

	private LostArenas() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(LostArenas::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			FOUND.clear();
			JOBS.clear();
		});
	}

	/** A chunk was read from the disk. */
	public static void restore(ServerLevel level, ChunkAccess chunk) {
		if (chunk.getAllStarts().isEmpty()) {
			return;
		}
		Registry<Structure> structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (Map.Entry<Structure, StructureStart> entry : List.copyOf(chunk.getAllStarts().entrySet())) {
			if (!(entry.getKey() instanceof ArenaStructure arena)) {
				continue;
			}
			ChunkPos pos = chunk.getPos();
			String name = structures.getKey(arena) + " at " + pos.getMiddleBlockX() + " " + pos.getMiddleBlockZ();
			StructureStart start = entry.getValue();
			boolean lost = !start.isValid();
			if (lost) {
				var generator = level.getChunkSource().getGenerator();
				start = arena.generate(structures.wrapAsHolder(arena), level.dimension(), level.registryAccess(), generator, generator.getBiomeSource(),
						level.getChunkSource().randomState(), level.getStructureManager(), level.getSeed(), pos, 0, level, biome -> true);
				if (!start.isValid()) {
					LOGGER.warn("Cannot restore the lost arena {}", name);
					continue;
				}
				chunk.setStartForStructure(arena, start);
				LOGGER.info("Restored the lost arena {}", name);
			}
			// The middle of a new arena may not be finished yet. That of a lost one never got its part, because the chunk may already have
			// asked which structures reach into it. Versions 1.0.5 and 1.0.6 brought back arenas without looking whether they are there.
			if (start.getPieces().getFirst() instanceof ArenaPiece piece && (lost || chunk instanceof LevelChunk && !piece.hasAltar(chunk))) {
				FOUND.add(new Job(level, arena, piece, pos, name));
			}
		}
	}

	private static void tick(MinecraftServer server) {
		for (Job job = FOUND.poll(); job != null; job = FOUND.poll()) {
			if (JOBS.stream().noneMatch(job::same)) {
				// Reading a chunk does not count as a change of it.
				job.level.getChunk(job.home.x(), job.home.z()).markUnsaved();
				JOBS.add(job);
			}
		}
		long end = System.nanoTime() + BUDGET;
		while (!JOBS.isEmpty() && System.nanoTime() < end) {
			Job job = JOBS.poll();
			// Whoever stands in the arena is not walled in. Others have their turn meanwhile.
			boolean waits = job.building && job.level.players().stream().anyMatch(player -> job.piece.getBoundingBox().inflatedBy(8).isInside(player.blockPosition()));
			if (waits || step(job)) {
				JOBS.add(job);
			}
			if (waits) {
				return;
			}
		}
	}

	/** One chunk. Returns whether there is more to do. */
	private static boolean step(Job job) {
		ChunkPos pos = job.open.poll();
		LevelChunk chunk = job.level.getChunk(pos.x(), pos.z());
		Map<BlockPos, BlockState> plan = job.piece.plan(job.level, chunk);
		Look look = look(job, chunk, plan);
		if (look == Look.TAKEN) {
			giveUp(job, pos);
			return false;
		}
		if (!plan.isEmpty()) {
			// A chunk that was made while the arena was lost does not know that it belongs to one.
			chunk.addReferenceForStructure(job.arena, job.home.pack());
		}
		if (look == Look.MISSING) {
			if (job.building) {
				plan.forEach((at, state) -> job.level.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS));
				job.built++;
			} else {
				job.missing.add(pos);
			}
		}
		if (!job.open.isEmpty()) {
			return true;
		}
		if (job.building) {
			LOGGER.info("Built {} missing chunks of the arena {}", job.built, job.name);
			return false;
		}
		if (job.missing.isEmpty()) {
			LOGGER.info("Nothing is missing of the arena {}", job.name);
			return false;
		}
		LOGGER.info("{} chunks of the arena {} are missing and nobody has built there: they are built as soon as nobody stands there", job.missing.size(), job.name);
		job.building = true;
		job.open.addAll(job.missing);
		return true;
	}

	/** Without its altar an arena is of no use, so nothing shall lead there. */
	private static void giveUp(Job job, ChunkPos where) {
		LevelChunk chunk = job.level.getChunk(job.home.x(), job.home.z());
		String near = where.getMiddleBlockX() + " " + where.getMiddleBlockZ() + " (" + job.why + ")";
		if (job.piece.hasAltar(chunk)) {
			LOGGER.info("Parts of the arena {} are missing. They are not built, because somebody may have built something near {}. Its altar works", job.name, near);
			return;
		}
		Map<Structure, StructureStart> starts = new HashMap<>(chunk.getAllStarts());
		starts.remove(job.arena);
		chunk.setAllStarts(starts);
		chunk.markUnsaved();
		LOGGER.info("The arena {} is missing. It is not built, because somebody may have built something near {}. The world forgets it", job.name, near);
	}

	private static Look look(Job job, LevelChunk chunk, Map<BlockPos, BlockState> plan) {
		int telling = 0;
		int found = 0;
		int same = 0;
		Set<Block> strange = new HashSet<>();
		for (Map.Entry<BlockPos, BlockState> entry : plan.entrySet()) {
			BlockState there = chunk.getBlockState(entry.getKey());
			boolean match = there.is(entry.getValue().getBlock());
			same += match ? 1 : 0;
			if (!entry.getValue().is(NATURAL)) {
				telling++;
				found += match ? 1 : 0;
			}
			// Nobody has opened a chest whose loot is not decided, so nobody placed it.
			if (!match && !there.is(NATURAL) && !(chunk.getBlockEntity(entry.getKey()) instanceof RandomizableContainerBlockEntity chest && chest.getLootTable() != null)) {
				strange.add(there.getBlock());
			}
		}
		// Every chunk was built as a whole or not at all. Earth and stone alone say little.
		if (telling >= 8 ? found * 2 >= telling : same * 2 >= plan.size()) {
			return Look.THERE;
		}
		long time = chunk.getInhabitedTime();
		if (time < PASSED_BY) {
			strange.removeIf(block -> block.builtInRegistryHolder().is(LANDMARK));
		}
		if (time < STAYED && strange.isEmpty()) {
			return Look.MISSING;
		}
		job.why = strange.isEmpty() ? "somebody was there for long" : strange.toString();
		return Look.TAKEN;
	}

	/** For tests: whether arenas are still looked at or built. */
	public static boolean busy() {
		return !FOUND.isEmpty() || !JOBS.isEmpty();
	}
}
