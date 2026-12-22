package io.github.crystalbound.worldgen.arena;

import io.github.crystalbound.worldgen.RareBiome;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.Vec3;

/** The bells of Echo Canyon ring when somebody walks below them. */
public final class EchoBells {
	private static final int REACH = 12;
	/** So many blocks lie between two strokes. */
	private static final double STRIDE = 3;
	private static final Map<ServerPlayer, Vec3> LAST = new WeakHashMap<>();

	private EchoBells() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if ((server.getTickCount() + player.getId()) % 4 == 0 && player.onGround() && !player.isSpectator() && !player.isShiftKeyDown()) {
					walk(player);
				}
			}
		});
	}

	private static void walk(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 last = LAST.get(player);
		if (last != null && last.distanceToSqr(player.position()) < STRIDE * STRIDE) {
			return;
		}
		LAST.put(player, player.position());
		if (!level.getBiome(player.blockPosition()).is(RareBiome.ECHO_CANYON.key)) {
			return;
		}
		BlockPos head = player.blockPosition().above(4);
		level.getPoiManager().findClosest(kind -> kind.is(PoiTypes.MEETING), head, REACH, PoiManager.Occupancy.ANY).ifPresent(pos -> {
			if (level.getBlockState(pos).getBlock() instanceof BellBlock bell) {
				bell.attemptToRing(level, pos, null);
			}
		});
	}
}
