package io.github.crystalbound.village.town;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** All villages somebody has been to, and who knows which of them. */
public final class Hamlets {
	/** On the Overworld, by key. */
	private static final AttachmentType<List<Hamlet>> ALL = AttachmentRegistry.createPersistent(Crystalbound.id("hamlets"), Hamlet.CODEC.listOf());
	private static final AttachmentType<List<Long>> KNOWN = AttachmentRegistry.create(Crystalbound.id("known_hamlets"), b -> b.persistent(Codec.LONG.listOf()).copyOnDeath());

	/** On the Overworld: the village that was found for a city, or 0. */
	private static final AttachmentType<Map<City, Long>> NEAREST = AttachmentRegistry.createPersistent(Crystalbound.id("city_villages"), Codec.unboundedMap(City.CODEC, Codec.LONG));

	private Hamlets() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 7) {
				server.getPlayerList().getPlayers().forEach(Hamlets::visit);
			}
		});
	}

	private static void visit(ServerPlayer player) {
		if (player.isSpectator()) {
			return;
		}
		Hamlet here = at(player.level(), player.blockPosition());
		if (here != null) {
			learn(player, here);
		}
	}

	/** From now on the caravans take this player there. */
	public static void learn(ServerPlayer player, Hamlet hamlet) {
		List<Long> known = player.getAttachedOrElse(KNOWN, List.of());
		if (!known.contains(hamlet.key())) {
			List<Long> more = new ArrayList<>(known);
			more.add(hamlet.key());
			player.setAttached(KNOWN, List.copyOf(more));
		}
	}

	public static List<Hamlet> known(ServerPlayer player) {
		ServerLevel level = player.level().getServer().overworld();
		return player.getAttachedOrElse(KNOWN, List.of()).stream().map(key -> byKey(level, key)).filter(Objects::nonNull).toList();
	}

	public static Hamlet byKey(ServerLevel level, long key) {
		return level.getServer().overworld().getAttachedOrElse(ALL, List.of()).stream().filter(hamlet -> hamlet.key() == key).findFirst().orElse(null);
	}

	/** The village somebody stands in, or null. */
	public static Hamlet at(ServerLevel level, BlockPos pos) {
		if (level.dimension() != Level.OVERWORLD) {
			return null;
		}
		StructureStart start = level.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE);
		return !start.isValid() || start.getPieces().isEmpty() ? null : of(level, start);
	}

	private static Hamlet of(ServerLevel level, StructureStart start) {
		long key = start.getChunkPos().pack();
		Hamlet known = byKey(level, key);
		if (known == null) {
			known = new Hamlet(key, start.getPieces().getFirst().getBoundingBox().getCenter(), 0);
			save(level, known);
		}
		return known;
	}

	/** A contract for this village is done. */
	public static void finished(ServerLevel level, long key) {
		Hamlet hamlet = byKey(level, key);
		if (hamlet != null) {
			save(level, new Hamlet(key, hamlet.center(), hamlet.done() + 1));
		}
	}

	/** A village not far from a city, or null. It is searched only once in a world, because that takes a moment. */
	public static Hamlet nearest(ServerLevel level, CitySite site) {
		Map<City, Long> found = level.getAttachedOrElse(NEAREST, Map.of());
		if (!found.containsKey(site.city())) {
			Hamlet hamlet = search(level, site);
			found = new HashMap<>(found);
			found.put(site.city(), hamlet == null ? 0 : hamlet.key());
			level.setAttached(NEAREST, Map.copyOf(found));
		}
		long key = found.get(site.city());
		return key == 0 ? null : byKey(level, key);
	}

	private static Hamlet search(ServerLevel level, CitySite site) {
		// Not from the city itself, because villages that would have stood too close to it do not exist.
		for (Direction way : Direction.Plane.HORIZONTAL) {
			BlockPos pos = level.findNearestMapStructure(StructureTags.VILLAGE, site.center().relative(way, 700), 24, false);
			if (pos != null && !Cities.blocks(pos.getX(), pos.getZ())) {
				StructureStart start = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values().stream()
						.filter(each -> each.isValid() && level.registryAccess().lookupOrThrow(Registries.STRUCTURE).wrapAsHolder(each.getStructure()).is(StructureTags.VILLAGE)).findFirst().orElse(null);
				if (start != null) {
					return of(level, start);
				}
			}
		}
		return null;
	}

	public static void save(ServerLevel level, Hamlet hamlet) {
		Map<Long, Hamlet> all = new HashMap<>();
		level.getServer().overworld().getAttachedOrElse(ALL, List.of()).forEach(each -> all.put(each.key(), each));
		all.put(hamlet.key(), hamlet);
		level.getServer().overworld().setAttached(ALL, List.copyOf(all.values()));
	}
}
