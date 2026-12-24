package io.github.crystalbound.story.end;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.herald.Island;
import io.github.crystalbound.herald.Payloads;
import io.github.crystalbound.mixin.EnderDragonFightAccessor;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryText;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

/** The words after the last fight, once somebody takes the Heart. Whoever hears them can only walk slowly and cannot be hurt. */
public final class Reveal {
	private static final int LINES = 8;
	/** Silence before the first line and after the last one. */
	private static final int BEFORE = 70;
	private static final int AFTER = 80;
	private static final int BETWEEN = 12;
	/** Both lines of the ending. */
	private static final int SAVED = 170;
	/** Somebody who knows it can end it by sneaking this long. */
	private static final int SKIP = 25;
	private static final int WORDS = 0xE8E0FF;
	private static final int GOLD = 0xFFE9A8;
	private static final double LOST_HEART = 60;
	/** Of the usual speed, less than nothing is left of a jump. */
	private static final double SLOW = -0.72;
	/** Those who see all eyes until they leave the End. */
	private static final Set<UUID> SEEING = new HashSet<>();
	private static final AttributeModifier HOLD = new AttributeModifier(Crystalbound.id("reveal"), SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	private static final Map<UUID, Reveal> RUNNING = new LinkedHashMap<>();
	private static boolean opens;

	/** Tick at which each line comes. The last one is the ending. */
	private final int[] times = new int[LINES + 1];
	private int age;
	private int sneaked;

	private Reveal() {
		int at = BEFORE;
		for (int line = 0; line < LINES; line++) {
			times[line] = at;
			at += StoryText.ticks(Language.getInstance().getOrDefault(key(line)).length()) + BETWEEN;
		}
		times[LINES] = at + AFTER;
	}

	private static String key(int line) {
		return "story.crystalbound.reveal." + (line + 1);
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Reveal::tickAll);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RUNNING.clear();
			SEEING.clear();
			opens = false;
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !RUNNING.containsKey(entity.getUUID()) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RUNNING.remove(handler.player.getUUID()));
		// Whoever left in the middle of it hears it again.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.player;
			if (Story.world(server).finished() && !Story.progress(player).reveal() && Story.progress(player).complete() && player.level().dimension() == Level.END) {
				start(List.of(player));
			}
		});
	}

	public static void start(Collection<ServerPlayer> players) {
		for (ServerPlayer player : players) {
			if (!player.isSpectator()) {
				RUNNING.put(player.getUUID(), new Reveal());
				SEEING.add(player.getUUID());
				player.stopRiding();
				player.closeContainer();
				player.connection.send(new ClientboundStopSoundPacket(null, SoundSource.MUSIC));
				Network.send(player, new Payloads.Hush(Payloads.Hush.END));
				hold(player, true);
			}
		}
		opens = true;
		Ending.stare(players);
	}

	public static boolean isRunning() {
		return !RUNNING.isEmpty();
	}

	public static boolean isRunning(ServerPlayer player) {
		return RUNNING.containsKey(player.getUUID());
	}

	/** Whether all eyes are open for this player. Nothing closes them until the player leaves the End. */
	static boolean sees(ServerPlayer player) {
		return SEEING.contains(player.getUUID());
	}

	private static void hold(ServerPlayer player, boolean on) {
		for (var attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
			player.getAttribute(attribute).removeModifier(HOLD.id());
			if (on) {
				player.getAttribute(attribute).addTransientModifier(HOLD);
			}
		}
	}

	private static void tickAll(MinecraftServer server) {
		SEEING.removeIf(id -> {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			return player == null || player.level().dimension() != Level.END;
		});
		for (UUID id : new ArrayList<>(RUNNING.keySet())) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null || !player.isAlive() || RUNNING.get(id).tick(player)) {
				RUNNING.remove(id);
				if (player != null) {
					hold(player, false);
				}
			}
		}
	}

	/** True when it is over for this player. */
	private boolean tick(ServerPlayer player) {
		player.resetFallDistance();
		boolean known = Story.progress(player).reveal();
		sneaked = known && player.isShiftKeyDown() ? sneaked + 1 : 0;
		if (sneaked >= SKIP) {
			Network.send(player, new StoryText.Clear());
			return true;
		}
		for (int line = 0; line < LINES; line++) {
			if (age == times[line]) {
				StoryText.show(player, StoryText.Kind.NARRATOR, WORDS, key(line));
			}
		}
		if (age == times[LINES]) {
			StoryText.show(List.of(player), StoryText.Kind.ENDING, GOLD, Component.translatable("story.crystalbound.saved"), Component.translatable("story.crystalbound.saved.small"));
			Story.setProgress(player, Story.progress(player).withReveal());
			var advancement = player.level().getServer().getAdvancements().get(Crystalbound.id("saved"));
			if (advancement != null) {
				player.getAdvancements().award(advancement, "saved");
			}
		}
		return age++ >= times[LINES] + SAVED;
	}

	/** On the island, while Herald of the Cosmos is beaten. */
	static void tick(ServerLevel end, EnderDragonFightAccessor fight) {
		Island island = Island.of(end);
		if (island.heartWaits()) {
			if (end.getServer().getTickCount() % 10 == 0 && island.whole() && Ending.herald(end) == null) {
				if (end.getPlayers(player -> player.isAlive() && player.getInventory().contains(stack -> stack.is(ModItems.HEART))).isEmpty()) {
					heart(end, Ending.middle(fight));
				} else {
					island.heartWaits(false);
					start(Ending.here(end));
				}
			}
			return;
		}
		if (isRunning()) {
			return;
		}
		if (opens || end.getServer().getTickCount() % 40 == 0 && !fight.crystalbound$isOpen()) {
			opens = false;
			Ending.open(end, fight);
		}
		if (end.getServer().getTickCount() % 40 == 0) {
			heart(end, Ending.middle(fight));
		}
	}

	/** The Heart lies in the middle whenever nobody has it. */
	private static void heart(ServerLevel end, Vec3 middle) {
		if (end.getPlayers(player -> player.position().distanceTo(middle) < LOST_HEART).isEmpty()
				|| end.getServer().getPlayerList().getPlayers().stream().anyMatch(player -> player.getInventory().contains(stack -> stack.is(ModItems.HEART)))
				|| !end.getEntities(EntityTypeTest.forClass(ItemEntity.class), item -> item.getItem().is(ModItems.HEART)).isEmpty()) {
			return;
		}
		// Not into the portal, but next to it.
		BlockPos ground = BlockPos.containing(middle.add(5, 0, 0));
		ItemEntity heart = new ItemEntity(end, ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5, new ItemStack(ModItems.HEART), 0, 0.1, 0);
		heart.setUnlimitedLifetime();
		heart.setInvulnerable(true);
		heart.setGlowingTag(true);
		end.addFreshEntity(heart);
	}
}
