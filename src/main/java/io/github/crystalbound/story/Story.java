package io.github.crystalbound.story;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.story.end.Ending;
import io.github.crystalbound.story.last.BlackoutPayload;
import io.github.crystalbound.story.last.EyesPayload;
import io.github.crystalbound.story.last.HeartAnswerPayload;
import io.github.crystalbound.story.last.HeartPayload;
import io.github.crystalbound.story.last.LastTemple;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;

/** What is saved about the story, and what a win changes. */
public final class Story {
	/** The place whose title a player has seen last, until the player leaves it. */
	private static final Map<UUID, StoryPlace> PLACES = new HashMap<>();

	private Story() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(StoryText.Payload.TYPE, StoryText.Payload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StoryText.Clear.TYPE, StoryText.Clear.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StoryTravel.Payload.TYPE, StoryTravel.Payload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(EyesPayload.TYPE, EyesPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(HeartPayload.TYPE, HeartPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BlackoutPayload.TYPE, BlackoutPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(HeartAnswerPayload.TYPE, HeartAnswerPayload.CODEC);
		// The client needs the progress for the sky of the arenas.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> progress(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PLACES.remove(handler.player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 10 == 0) {
				server.getPlayerList().getPlayers().forEach(Story::titles);
			}
		});
		Cosmos.register();
		StoryTravel.register();
		LastTemple.register();
		Ending.register();
	}

	// ---- saved data ----
	public static StoryWorld world(MinecraftServer server) {
		return server.overworld().getAttachedOrElse(ModAttachments.STORY_WORLD, StoryWorld.EMPTY);
	}

	public static void setWorld(MinecraftServer server, StoryWorld world) {
		server.overworld().setAttached(ModAttachments.STORY_WORLD, world);
	}

	/** Somebody who was away while the cycle began again starts again, too. */
	public static StoryProgress progress(ServerPlayer player) {
		StoryProgress saved = player.getAttachedOrElse(ModAttachments.STORY, StoryProgress.EMPTY);
		StoryProgress now = saved.inCycle(world(player.level().getServer()).cycle());
		if (now != saved || !player.hasAttached(ModAttachments.STORY)) {
			setProgress(player, now);
		}
		if (now.cycle() != saved.cycle()) {
			// The twelfth win of the new cycle gives another one.
			player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ModItems.UNKNOWN_COMPASS), -1, player.inventoryMenu.getCraftSlots());
		}
		return now;
	}

	public static void setProgress(ServerPlayer player, StoryProgress progress) {
		player.setAttached(ModAttachments.STORY, progress);
	}

	// ---- course of the story ----
	/** For everybody who took part in the fight. */
	public static void win(StoryBoss story, Collection<ServerPlayer> fighters) {
		for (ServerPlayer player : fighters) {
			setProgress(player, progress(player).beat(story));
			// A lost compass comes back with any further win.
			if (progress(player).complete() && LastTemple.place() != null && !player.getInventory().contains(stack -> stack.is(ModItems.UNKNOWN_COMPASS))) {
				setProgress(player, progress(player).withCompass(true));
				player.getInventory().placeItemBackInInventory(compass(player.level().getServer()));
			}
		}
	}

	/** What every player gets for a win. Keystones only until the portal is lit. */
	public static List<ItemStack> loot(MinecraftServer server, StoryBoss boss, RandomSource random) {
		List<ItemStack> loot = new ArrayList<>();
		if (!world(server).lit()) {
			loot.add(keystone(server, boss));
		}
		loot.add(new ItemStack(ModItems.MEMORY_SHARD, 2 + boss.level / 10 + random.nextInt(3)));
		loot.add(new ItemStack(ModItems.essence(boss.element), 4 + boss.level / 6 + random.nextInt(4)));
		return loot;
	}

	/** A Keystone that belongs to the present cycle. */
	public static ItemStack keystone(MinecraftServer server, StoryBoss boss) {
		return KeystoneItem.stamped(new ItemStack(ModItems.byName(boss.keystone())), world(server).cycle());
	}

	/** Points to the last temple. */
	public static ItemStack compass(MinecraftServer server) {
		ItemStack stack = new ItemStack(ModItems.UNKNOWN_COMPASS);
		stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(Level.OVERWORLD, LastTemple.place())), false));
		return stack;
	}

	/** Everything about the story begins again, for the whole world. */
	public static void repeat(MinecraftServer server) {
		setWorld(server, world(server).next());
		server.getPlayerList().getPlayers().forEach(Story::progress);
	}

	// ---- titles of places ----
	private static void titles(ServerPlayer player) {
		StoryPlace here = player.isSpectator() ? null : StoryPlace.at((ServerLevel) player.level(), player.blockPosition());
		StoryPlace before = here == null ? PLACES.remove(player.getUUID()) : PLACES.put(player.getUUID(), here);
		if (here != null && !here.equals(before)) {
			StoryText.show(player, StoryText.Kind.PLACE, here.color(), here.title());
		}
	}
}
