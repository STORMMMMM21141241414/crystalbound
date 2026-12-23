package io.github.crystalbound.story.end;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.last.BlackoutPayload;
import io.github.crystalbound.story.last.HeartAnswerPayload;
import io.github.crystalbound.story.last.HeartPayload;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;

/** Begins the cycle again, if everybody in the world wants that. */
public final class HeartItem extends Item {
	private static final double MIDDLE = 45;
	/** The question is forgotten after this. */
	private static final int WAIT = 1200;
	private static final int BLACK = 120;
	/** Under the black screen. */
	private static final int CHANGE = 40;
	private static final Set<UUID> AGREED = new HashSet<>();
	private static int waited;
	private static int black = -1;

	public HeartItem(Properties properties) {
		super(properties);
	}

	static void register() {
		ServerPlayNetworking.registerGlobalReceiver(HeartAnswerPayload.TYPE, (payload, context) -> answer(context.player(), payload.yes()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> AGREED.remove(handler.player.getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> forget());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (black >= 0 && ++black == CHANGE) {
				black = -1;
				again(server);
			} else if (!AGREED.isEmpty() && black < 0 && ++waited > WAIT) {
				forget();
			}
		});
	}

	private static void forget() {
		AGREED.clear();
		waited = 0;
		black = -1;
	}

	/** Whether the Heart works where this player is. */
	private static boolean works(ServerPlayer player) {
		return player.level().dimension() == Level.END && Math.hypot(player.getX(), player.getZ()) < MIDDLE && Story.world(player.level().getServer()).finished() && !Reveal.isRunning();
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer server) {
			if (works(server)) {
				Network.send(server, new HeartPayload(AGREED.size(), level.getServer().getPlayerCount()));
			} else {
				server.sendOverlayMessage(Component.translatable("message.crystalbound.heart.silent"));
			}
		}
		return InteractionResult.SUCCESS;
	}

	private static void answer(ServerPlayer player, boolean yes) {
		MinecraftServer server = player.level().getServer();
		boolean holds = player.getInventory().contains(stack -> stack.is(ModItems.HEART)) && works(player);
		// The first yes has to come from whoever holds it.
		if (black >= 0 || AGREED.isEmpty() && !holds) {
			return;
		}
		if (!yes) {
			boolean asked = !AGREED.isEmpty();
			forget();
			if (asked) {
				server.getPlayerList().getPlayers().forEach(p -> {
					Network.send(p, new HeartPayload(0, 0));
					p.sendOverlayMessage(Component.translatable("message.crystalbound.heart.no", player.getDisplayName()));
				});
			}
			return;
		}
		AGREED.add(player.getUUID());
		waited = 0;
		List<ServerPlayer> all = server.getPlayerList().getPlayers();
		if (all.stream().allMatch(p -> AGREED.contains(p.getUUID()))) {
			black = 0;
			all.forEach(p -> Network.send(p, new BlackoutPayload(BLACK)));
		} else {
			all.forEach(p -> Network.send(p, new HeartPayload(AGREED.size(), all.size())));
		}
	}

	/** Everybody wakes up where they would after a death. */
	public static void again(MinecraftServer server) {
		forget();
		Story.repeat(server);
		ServerLevel end = server.getLevel(Level.END);
		if (end != null) {
			Ending.close(end);
		}
		for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
			player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ModItems.HEART), -1, player.inventoryMenu.getCraftSlots());
			player.stopRiding();
			player.teleport(player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING));
			player.resetFallDistance();
			player.level().playSound(null, player, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1, 0.5F);
		}
	}
}
