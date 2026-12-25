package io.github.crystalbound.place;

import io.github.crystalbound.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Finds the places around the players and lets {@link PlaceTasks} do the rest. */
public final class Places {
	private static final int LOOK = 20;
	static final int INTERVAL = 5;
	private static final int CHUNKS = 3;
	/** From the edge of a place. */
	private static final int NEAR = 40;
	/** Everything is over at a place that nobody is this close to any more. */
	private static final int FAR = 64;

	private static final Map<String, Site> SITES = new HashMap<>();
	/** Places that a test has put somewhere without a structure. */
	private static final List<PlacePiece> LOOSE = new ArrayList<>();

	private Places() {
	}

	public static void register() {
		PlaceStructure.register();
		PlaceBlocks.register();
		PlaceTasks.CARGO.asItem();
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != Level.OVERWORLD) {
				return;
			}
			if (level.getGameTime() % LOOK == 0) {
				look(level);
			}
			if (level.getGameTime() % INTERVAL == 0) {
				List.copyOf(SITES.values()).forEach(PlaceTasks::tick);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			SITES.clear();
			LOOSE.clear();
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			String key = key(entity);
			if (key != null && entity.level() instanceof ServerLevel level) {
				PlaceState.of(level, key).without(entity.getUUID()).save(level, key);
				Site site = SITES.get(key);
				if (site != null && source.getEntity() instanceof ServerPlayer) {
					PlaceTasks.hurt(site);
				}
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, dealt, taken, blocked) -> {
			String key = source.getEntity() instanceof ServerPlayer ? key(entity) : null;
			if (key != null && SITES.containsKey(key)) {
				PlaceTasks.hurt(SITES.get(key));
			}
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			for (Site site : List.copyOf(SITES.values())) {
				if (site.level == level && site.piece.marks("gate").contains(pos)) {
					PlaceTasks.hurt(site);
				}
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !(entity instanceof LivingEntity living)) {
				return InteractionResult.PASS;
			}
			if (entity instanceof AbstractVillager && player.getMainHandItem().is(PlaceTasks.CARGO)) {
				if (player instanceof ServerPlayer server) {
					PlaceTasks.deliver(server, living);
				}
				return InteractionResult.SUCCESS;
			}
			return player instanceof ServerPlayer server && key(living) != null && SITES.containsKey(key(living)) && PlaceTasks.talk(SITES.get(key(living)), server, living)
					? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
	}

	/** The place somebody belongs to, or null. */
	private static String key(LivingEntity entity) {
		for (String tag : entity.entityTags()) {
			if (tag.startsWith(Site.TAG)) {
				return tag.substring(Site.TAG.length());
			}
		}
		return null;
	}

	private static void look(ServerLevel level) {
		Map<String, PlacePiece> near = new HashMap<>();
		for (ServerPlayer player : level.players()) {
			ChunkPos middle = player.chunkPosition();
			for (int x = middle.x() - CHUNKS; x <= middle.x() + CHUNKS; x++) {
				for (int z = middle.z() - CHUNKS; z <= middle.z() + CHUNKS; z++) {
					if (level.getChunkSource().getChunkNow(x, z) != null) {
						in(level, new ChunkPos(x, z)).forEach(piece -> near.put(piece.key(), piece));
					}
				}
			}
		}
		LOOSE.forEach(piece -> near.put(piece.key(), piece));
		near.forEach((key, piece) -> {
			if (level.players().stream().anyMatch(player -> there(player) && piece.distance(player.blockPosition()) < NEAR)) {
				SITES.computeIfAbsent(key, k -> new Site(level, piece));
			}
		});
		SITES.values().removeIf(site -> {
			site.players.clear();
			level.players().stream().filter(player -> there(player) && site.piece.distance(player.blockPosition()) < FAR).forEach(site.players::add);
			if (!site.players.isEmpty()) {
				return false;
			}
			PlaceTasks.leave(site);
			return true;
		});
	}

	private static boolean there(ServerPlayer player) {
		return player.isAlive() && !player.isSpectator();
	}

	private static List<PlacePiece> in(ServerLevel level, ChunkPos chunk) {
		List<PlacePiece> pieces = new ArrayList<>();
		for (StructureStart start : level.structureManager().startsForStructure(chunk, structure -> structure instanceof PlaceStructure)) {
			if (start.isValid() && !start.getPieces().isEmpty() && start.getPieces().getFirst() instanceof PlacePiece piece) {
				pieces.add(piece);
			}
		}
		return pieces;
	}

	/** The place that covers this block, or null. */
	public static PlacePiece at(ServerLevel level, BlockPos pos) {
		if (level.dimension() != Level.OVERWORLD) {
			return null;
		}
		List<PlacePiece> all = new ArrayList<>(LOOSE);
		all.addAll(in(level, ChunkPos.containing(pos)));
		return all.stream().filter(piece -> piece.getBoundingBox().isInside(pos)).findFirst().orElse(null);
	}

	private static Site site(ServerLevel level, BlockPos pos) {
		PlacePiece piece = at(level, pos);
		return piece == null ? null : SITES.computeIfAbsent(piece.key(), key -> new Site(level, piece));
	}

	/** A click on one of the blocks that belong to a place. */
	static void use(ServerPlayer player, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Site site = site(player.level(), pos);
		if (site != null) {
			PlaceTasks.use(site, player, pos, state);
		}
	}

	/** Whether the task of the place is done. Tells the player what is missing. */
	static boolean mayOpen(ServerPlayer player, BlockPos pos) {
		Site site = site(player.level(), pos);
		if (site == null || PlaceTasks.open(site)) {
			return true;
		}
		PlaceTasks.touched(site, player);
		return false;
	}

	/** For tests: a piece that stands in the world without a structure. */
	public static void loose(PlacePiece piece) {
		LOOSE.add(piece);
	}

	/** For tests. */
	public static PlaceState state(ServerLevel level, PlacePiece piece) {
		return PlaceState.of(level, piece.key());
	}

	/** For tests: kinds that are awake right now. */
	public static Set<PlaceKind> awake() {
		return SITES.values().stream().map(site -> site.piece.kind()).collect(Collectors.toSet());
	}
}
