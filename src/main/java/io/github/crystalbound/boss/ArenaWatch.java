package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.nether.Halls;
import io.github.crystalbound.nether.NetherPlaces;
import io.github.crystalbound.worldgen.ArenaPiece;
import io.github.crystalbound.worldgen.ArenaStructure;
import io.github.crystalbound.worldgen.RareBiome;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Puts the boss of an arena in its middle as soon as somebody comes near. There it stands still, see {@link Boss#waiting}, until somebody
 * comes in. Such a boss is never saved: it is put there anew with every visit. Those of the story are in {@link io.github.crystalbound.story.Cosmos}.
 */
public final class ArenaWatch {
	/** A beaten boss stays away until nobody is this close to the middle of its arena anymore. */
	private static final double LEFT = 60;
	private static final double LEFT_NETHER = 42;
	/** From the block of the altar down to the fighting ground. */
	static final int ALTAR_HEIGHT = 3;
	/** So many chunks around a player are looked at. */
	private static final int CHUNKS = 9;
	private static final double SIGHT = 140;
	/** Who was told already that nobody is here. */
	private static final Map<ServerPlayer, BlockPos> TOLD = new WeakHashMap<>();
	private static final Map<RareBiome, BossKind> KINDS = new EnumMap<>(RareBiome.class);

	private ArenaWatch() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % 20 != 7) {
				return;
			}
			leave(level);
			if (level.getDifficulty() == Difficulty.PEACEFUL) {
				return;
			}
			for (ServerPlayer player : level.players()) {
				if (player.isSpectator() || !player.isAlive()) {
					continue;
				}
				if (level.dimension() == Level.OVERWORLD) {
					arenas(level, player);
				} else if (level.dimension() == Level.NETHER) {
					Halls.watch(level, player);
				}
			}
		});
	}

	/** Who lives in the arena of a rare biome. */
	public static BossKind kind(RareBiome biome) {
		if (KINDS.isEmpty()) {
			ModItems.sigils().forEach(sigil -> KINDS.put(sigil.home, sigil.kind));
		}
		return KINDS.get(biome);
	}

	private static void arenas(ServerLevel level, ServerPlayer player) {
		int cx = SectionPos.blockToSectionCoord(player.getBlockX());
		int cz = SectionPos.blockToSectionCoord(player.getBlockZ());
		for (int x = cx - CHUNKS; x <= cx + CHUNKS; x++) {
			for (int z = cz - CHUNKS; z <= cz + CHUNKS; z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk == null || chunk.getAllStarts().isEmpty()) {
					continue;
				}
				chunk.getAllStarts().forEach((structure, start) -> {
					if (structure instanceof ArenaStructure arena && start.isValid() && piece(start) instanceof ArenaPiece piece && piece.hasAltar(chunk)) {
						watch(level, player, piece.getLocatorPosition(), kind(arena.biome()));
					}
				});
			}
		}
	}

	private static Object piece(StructureStart start) {
		return start.getPieces().getFirst();
	}

	private static void watch(ServerLevel level, ServerPlayer player, BlockPos altar, BossKind kind) {
		double far = Math.hypot(player.getX() - altar.getX() - 0.5, player.getZ() - altar.getZ() - 0.5);
		if (far > SIGHT || !level.isPositionEntityTicking(altar)) {
			return;
		}
		if (level.getEntitiesOfClass(Boss.class, new AABB(altar).inflate(70), boss -> !boss.isRemoved()).isEmpty() && !rests(level, player, altar, kind, far < 47)) {
			put(level, kind, center(altar), ALTAR_HEIGHT, player);
		}
	}

	static Vec3 center(BlockPos altar) {
		return Vec3.atBottomCenterOf(altar.below(ALTAR_HEIGHT));
	}

	/** Lets a boss wait in the middle of its arena. {@code up}: so far above the fighting ground, on its altar. */
	public static Boss put(ServerLevel level, BossKind kind, Vec3 center, int up, ServerPlayer near) {
		Boss boss = ModEntities.boss(kind).create(level, EntitySpawnReason.TRIGGERED);
		float yaw = near == null ? 0 : (float) Math.toDegrees(Math.atan2(center.x - near.getX(), near.getZ() - center.z));
		boss.snapTo(center.x, center.y + up, center.z, yaw, 0);
		boss.setYBodyRot(yaw);
		boss.setYHeadRot(yaw);
		boss.waitIn(center);
		level.addFreshEntity(boss);
		return boss;
	}

	// ---- after a victory ----
	private static String key(BlockPos middle) {
		return middle.getX() + " " + middle.getY() + " " + middle.getZ();
	}

	/** Whether the boss of an arena is beaten and somebody is still there. */
	public static boolean beaten(ServerLevel level, BlockPos middle) {
		return level.getAttachedOrElse(NetherPlaces.QUIET, Map.of()).containsKey(key(middle));
	}

	/** Whether the boss is still away. {@code inside}: then the player hears about it, once with every visit. */
	public static boolean rests(ServerLevel level, ServerPlayer player, BlockPos middle, BossKind kind, boolean inside) {
		boolean beaten = beaten(level, middle);
		if (!inside) {
			TOLD.remove(player, middle);
		} else if (beaten && !middle.equals(TOLD.put(player, middle))) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.arena.back", ModEntities.boss(kind).getDescription()));
		}
		return beaten;
	}

	public static void won(ServerLevel level, BlockPos middle) {
		Map<String, Long> quiet = new HashMap<>(level.getAttachedOrElse(NetherPlaces.QUIET, Map.of()));
		quiet.put(key(middle), level.getGameTime());
		level.setAttached(NetherPlaces.QUIET, Map.copyOf(quiet));
	}

	/** Once everybody has left an arena, its boss may come back. */
	private static void leave(ServerLevel level) {
		Map<String, Long> quiet = level.getAttachedOrElse(NetherPlaces.QUIET, Map.of());
		if (quiet.isEmpty()) {
			return;
		}
		double far = level.dimension() == Level.NETHER ? LEFT_NETHER : LEFT;
		Map<String, Long> left = new HashMap<>(quiet);
		left.keySet().removeIf(key -> {
			String[] at = key.split(" ");
			double x = Integer.parseInt(at[0]) + 0.5;
			double z = Integer.parseInt(at[2]) + 0.5;
			return level.players().stream().noneMatch(player -> Math.hypot(player.getX() - x, player.getZ() - z) < far);
		});
		if (left.size() < quiet.size()) {
			level.setAttached(NetherPlaces.QUIET, Map.copyOf(left));
		}
	}
}
