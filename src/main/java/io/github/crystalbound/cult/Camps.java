package io.github.crystalbound.cult;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.PlaceLevel;
import io.github.crystalbound.core.WorldLevel;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.temple.StoryTemplePiece;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Fills the camps and the temples of the bosses when somebody comes near, and remembers who has fallen. */
public final class Camps {
	private static final int INTERVAL = 20;
	private static final int CHUNKS = 7;
	/** From the edge of a camp. */
	private static final int NEAR = 56;
	private static final int TEMPLE_NEAR = 70;
	/** The guards of a temple are gone when nobody is this close any more. */
	private static final int TEMPLE_FAR = 130;
	/** The cult returns to large camps after so many ticks. */
	public static final long RETURN = 7 * 24000L;

	/** The guards of a temple around which somebody is right now. */
	private record Guarded(BlockPos middle, List<Cultist> guards) {
	}

	private static final Map<Long, Guarded> TEMPLES = new HashMap<>();

	private Camps() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == Level.OVERWORLD && level.getGameTime() % INTERVAL == 0) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TEMPLES.clear());
	}

	private static void tick(ServerLevel level) {
		leave(level);
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		Set<ChunkPos> seen = new HashSet<>();
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || !player.isAlive()) {
				continue;
			}
			ChunkPos middle = player.chunkPosition();
			for (int x = middle.x() - CHUNKS; x <= middle.x() + CHUNKS; x++) {
				for (int z = middle.z() - CHUNKS; z <= middle.z() + CHUNKS; z++) {
					LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
					if (chunk == null || chunk.getAllStarts().isEmpty()) {
						continue;
					}
					for (StructureStart start : chunk.getAllStarts().values()) {
						if (!start.isValid() || start.getPieces().isEmpty()) {
							continue;
						}
						if (start.getPieces().getFirst() instanceof CampPiece camp && camp.distance(player.blockPosition()) < NEAR && seen.add(chunk.getPos())) {
							enter(level, new CampKey(camp.kind(), chunk.getPos().pack()), camp);
						} else if (start.getPieces().getFirst() instanceof StoryTemplePiece temple && temple.middle().closerThan(player.blockPosition(), TEMPLE_NEAR)) {
							guard(level, chunk.getPos().pack(), temple);
						}
					}
				}
			}
		}
	}

	// ---- camps ----

	private static Map<CampKey, CampState> states(ServerLevel level) {
		return level.getAttachedOrCreate(ModAttachments.CAMPS, HashMap::new);
	}

	private static void put(ServerLevel level, CampKey key, CampState state) {
		Map<CampKey, CampState> states = new HashMap<>(states(level));
		if (state == null) {
			states.remove(key);
		} else {
			states.put(key, state);
		}
		level.setAttached(ModAttachments.CAMPS, states);
	}

	public static CampState state(ServerLevel level, CampKey key) {
		return states(level).get(key);
	}

	private static void enter(ServerLevel level, CampKey key, CampPiece camp) {
		CampState state = state(level, key);
		boolean again = state != null && state.cleared() >= 0 && camp.kind().large && level.getGameTime() - state.cleared() >= RETURN;
		if (state != null && !again) {
			return;
		}
		List<BlockPos> places = camp.plan().people.stream().map(spot -> camp.world(spot.pos())).toList();
		// All at once, or not yet.
		if (!places.stream().allMatch(level::isLoaded)) {
			return;
		}
		populate(level, key, camp);
		if (again) {
			camp.plan().chests.stream().map(camp::world).filter(level::isLoaded).forEach(chest -> camp.fill(level, chest));
		}
	}

	/** Puts everybody at their place. */
	public static List<Cultist> populate(ServerLevel level, CampKey key, CampPiece camp) {
		int around = Math.max(1, PlaceLevel.at(level, camp.middle()));
		List<Cultist> people = new ArrayList<>();
		for (CampPlan.Spot spot : camp.plan().people) {
			Cultist cultist = appear(level, spot.type(), free(level, spot.type(), camp.world(spot.pos())), around, spot.rank());
			cultist.join(key, camp.middle(), camp.kind().reach + 14);
			people.add(cultist);
		}
		// First written down, then in the world: nobody may fall before.
		put(level, key, new CampState(people.stream().map(Cultist::getUUID).toList(), -1));
		people.forEach(level::addFreshEntity);
		return people;
	}

	/** Somebody who is never saved, at the nearest free place. */
	public static Cultist guard(ServerLevel level, EntityType<Cultist> type, BlockPos at, int around, Cultist.Rank rank, int radius) {
		Cultist guard = appear(level, type, free(level, type, at), around, rank);
		guard.guard(at, radius);
		level.addFreshEntity(guard);
		return guard;
	}

	private static Cultist appear(ServerLevel level, EntityType<Cultist> type, BlockPos at, int around, Cultist.Rank rank) {
		Cultist cultist = type.create(level, EntitySpawnReason.STRUCTURE);
		cultist.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
		int own = around + (rank == Cultist.Rank.MEMBER ? level.getRandom().nextIntBetweenInclusive(-1, 1) : rank.ordinal() + 1);
		cultist.setPalLevel(Math.clamp(own, 1, WorldLevel.MAX));
		cultist.setRank(rank);
		return cultist;
	}

	/** @param fallen false if the game took it away, as in a peaceful world. Then it comes back with the others. */
	static void lost(ServerLevel level, CampKey key, UUID who, boolean fallen) {
		CampState state = state(level, key);
		if (state == null || !state.alive().contains(who)) {
			return;
		}
		List<UUID> left = state.alive().stream().filter(id -> !id.equals(who)).toList();
		put(level, key, !left.isEmpty() ? new CampState(left, -1) : fallen ? new CampState(left, level.getGameTime()) : null);
		if (left.isEmpty() && fallen) {
			io.github.crystalbound.guild.contract.Contracts.cleared(level, key);
		}
	}

	// ---- temples ----

	/** Ends the watch where nobody is any more. */
	private static void leave(ServerLevel level) {
		TEMPLES.values().removeIf(temple -> {
			if (level.players().stream().anyMatch(player -> player.blockPosition().closerThan(temple.middle, TEMPLE_FAR))) {
				return false;
			}
			temple.guards.forEach(Cultist::discard);
			return true;
		});
	}

	private static void guard(ServerLevel level, long key, StoryTemplePiece temple) {
		StoryBoss boss = temple.boss();
		BlockPos middle = temple.middle();
		if (TEMPLES.containsKey(key) || beaten(level, boss, middle) || !level.isLoaded(temple.world(new BlockPos(-20, 0, -20))) || !level.isLoaded(temple.world(new BlockPos(20, 0, 12)))) {
			return;
		}
		// Even where everything else is weak they prepare for the boss.
		int around = Math.max(boss.level - 2, PlaceLevel.at(level, middle));
		List<Cultist> guards = new ArrayList<>();
		// Two in front, two at the door, the others around the middle
		BlockPos[] places = {new BlockPos(-6, 1, -19), new BlockPos(6, 1, -19), new BlockPos(-4, 3, -7), new BlockPos(4, 3, -7), new BlockPos(-8, 3, 0), new BlockPos(8, 3, 0),
				new BlockPos(-9, 3, 5), new BlockPos(9, 3, 5), new BlockPos(0, 3, -6), new BlockPos(-2, 3, -12)};
		int count = 6 + Math.min(4, boss.ordinal() / 2);
		for (int i = 0; i < count; i++) {
			EntityType<Cultist> type = i == 8 || i == 4 ? ModEntities.CULT_BRUTE : i < 2 || i == 7 ? ModEntities.CULT_ARCHER : ModEntities.CULTIST;
			Cultist guard = guard(level, type, temple.world(places[i]), around, Cultist.Rank.MEMBER, 30);
			guard.guard(middle, 30);
			guards.add(guard);
		}
		TEMPLES.put(key, new Guarded(middle, guards));
	}

	/** Beaten by everybody who is here. */
	private static boolean beaten(ServerLevel level, StoryBoss boss, BlockPos middle) {
		return level.players().stream().filter(player -> !player.isSpectator() && player.blockPosition().closerThan(middle, TEMPLE_FAR)).allMatch(player -> Story.progress(player).hasBeaten(boss));
	}

	/** The nearest place with a floor and enough room, because trees may have grown there. */
	private static BlockPos free(ServerLevel level, EntityType<Cultist> type, BlockPos wanted) {
		BlockPos best = wanted;
		double least = Double.MAX_VALUE;
		for (BlockPos at : BlockPos.betweenClosed(wanted.offset(-4, -4, -4), wanted.offset(4, 4, 4))) {
			double far = at.distSqr(wanted);
			if (far < least && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)
					&& level.noCollision(type.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))) {
				least = far;
				best = at.immutable();
			}
		}
		return best;
	}

	/** The guards that stand around a temple now. */
	public static List<Cultist> guards(StoryTemplePiece temple) {
		return TEMPLES.values().stream().filter(guarded -> guarded.middle.equals(temple.middle())).findFirst().map(Guarded::guards).orElse(List.of());
	}
}
