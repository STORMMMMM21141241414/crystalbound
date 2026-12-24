package io.github.crystalbound.village.town;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.guild.contract.Standing;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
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
			Growth.tick(server.overworld());
			HamletLife.tick(server.overworld());
			Raids.tick(server.overworld());
			Rumors.tick(server);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Growth.forget();
			HamletLife.forget();
			Raids.forget();
			Rumors.forget();
		});
		HamletRules.register();
	}

	private static void visit(ServerPlayer player) {
		if (player.isSpectator()) {
			return;
		}
		Hamlet here = at(player.level(), player.blockPosition());
		if (here != null) {
			learn(player, here);
		}
		int sale = here != null && here.isCheap(player.level()) ? Hamlet.SALE : 0;
		if (player.getAttachedOrElse(Standing.SALE, 0) != sale) {
			player.setAttached(Standing.SALE, sale);
		}
	}

	/** Where the caravans of a village stop, if it has such a place already. */
	public static Optional<BlockPos> stop(ServerLevel level, long key) {
		Hamlet hamlet = key == 0 ? null : byKey(level, key);
		return Optional.ofNullable(hamlet == null ? null : hamlet.post("stop")).map(Hamlet.Post::pos);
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

	static List<Hamlet> all(ServerLevel level) {
		return level.getServer().overworld().getAttachedOrElse(ALL, List.of());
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
		if (start.isValid() && !start.getPieces().isEmpty()) {
			return of(level, start);
		}
		// Some of the new buildings may stand a little outside.
		return all(level).stream().filter(hamlet -> hamlet.center().closerThan(pos, 200) && hamlet.state().posts().stream().anyMatch(post -> post.pos().closerThan(pos, 12))).findFirst().orElse(null);
	}

	private static Hamlet of(ServerLevel level, StructureStart start) {
		long key = start.getChunkPos().pack();
		Hamlet known = byKey(level, key);
		if (known == null) {
			known = new Hamlet(key, start.getPieces().getFirst().getBoundingBox().getCenter(), 0, Hamlet.State.NEW.withDay(Growth.day(level)));
			save(level, known);
		}
		return known;
	}

	/** A contract for this village is done. */
	public static void finished(ServerLevel level, long key) {
		Hamlet hamlet = byKey(level, key);
		if (hamlet != null) {
			int done = hamlet.done() + 1;
			save(level, new Hamlet(key, hamlet.center(), done, hamlet.state()));
			for (Stage stage : Stage.values()) {
				if (stage.needs == done) {
					level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.crystalbound.village.stage", hamlet.name(), Component.translatable("village.crystalbound.stage." + stage.id())), false);
				}
			}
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

	/** The structure of a village: its houses and streets, and the lots between them. Null if it is gone. */
	static StructureStart structure(ServerLevel level, Hamlet hamlet) {
		var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		return level.getChunk(ChunkPos.getX(hamlet.key()), ChunkPos.getZ(hamlet.key()), ChunkStatus.STRUCTURE_STARTS).getAllStarts().values().stream()
				.filter(each -> each.isValid() && structures.wrapAsHolder(each.getStructure()).is(StructureTags.VILLAGE)).findFirst().orElse(null);
	}

	/** The middle of the place that is kept for a building, one block above the ground, or null. For the tests. */
	public static BlockPos place(ServerLevel level, Hamlet hamlet, Building building) {
		Lots.Lot lot = Lots.find(level, hamlet, building);
		return lot == null ? null : lot.at(5, 5).above();
	}

	/** What stands in the way of a building. For the tests. */
	public static List<String> inTheWay(ServerLevel level, Hamlet hamlet, Building building) {
		Lots.Lot lot = Lots.find(level, hamlet, building);
		return lot == null ? List.of("no place") : Lots.obstacles(level, lot).stream().limit(6).map(pos -> pos.toShortString() + " " + level.getBlockState(pos)).toList();
	}

	private static Hamlet search(ServerLevel level, CitySite site) {
		BlockPos best = null;
		// Not from the city itself, because villages that would have stood too close to it do not exist.
		for (Direction way : Direction.Plane.HORIZONTAL) {
			BlockPos pos = level.findNearestMapStructure(StructureTags.VILLAGE, site.center().relative(way, 600), 16, false);
			if (pos != null && !Cities.blocks(pos.getX(), pos.getZ()) && Cities.nearest(pos).equals(site) && (best == null || site.distance(pos.getX(), pos.getZ()) < site.distance(best.getX(), best.getZ()))) {
				best = pos;
			}
		}
		if (best == null) {
			return null;
		}
		StructureStart start = level.getChunk(best.getX() >> 4, best.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values().stream()
				.filter(each -> each.isValid() && level.registryAccess().lookupOrThrow(Registries.STRUCTURE).wrapAsHolder(each.getStructure()).is(StructureTags.VILLAGE)).findFirst().orElse(null);
		return start == null ? null : of(level, start);
	}

	public static void save(ServerLevel level, Hamlet hamlet) {
		Map<Long, Hamlet> all = new HashMap<>();
		level.getServer().overworld().getAttachedOrElse(ALL, List.of()).forEach(each -> all.put(each.key(), each));
		all.put(hamlet.key(), hamlet);
		level.getServer().overworld().setAttached(ALL, List.copyOf(all.values()));
	}
}
