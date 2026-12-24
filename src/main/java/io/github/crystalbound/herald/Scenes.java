package io.github.crystalbound.herald;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Network;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** The scenes between the phases. Whoever sees one cannot move and cannot be hurt. Whoever has seen it before can end it by sneaking. */
public final class Scenes {
	/** Ticks of sneaking until it ends. */
	private static final int SKIP = 6;
	private static final AttributeModifier HOLD = new AttributeModifier(Crystalbound.id("herald_scene"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	/** One bit for each scene. */
	private static final AttachmentType<Integer> SEEN = AttachmentRegistry.create(Crystalbound.id("herald_scenes"), b -> b.persistent(Codec.INT).copyOnDeath());
	private static final Set<UUID> WATCHING = new HashSet<>();

	private final List<ServerPlayer> players;
	private final int scene;
	private int sneaked;

	private Scenes(List<ServerPlayer> players, int scene) {
		this.players = players;
		this.scene = scene;
	}

	static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !WATCHING.contains(entity.getUUID()) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WATCHING.clear());
	}

	private boolean seen(ServerPlayer player) {
		return (player.getAttachedOrElse(SEEN, 0) & 1 << scene) != 0;
	}

	public static Scenes play(List<ServerPlayer> players, int scene, int ticks, Vec3 middle) {
		Scenes scenes = new Scenes(new ArrayList<>(players), scene);
		for (ServerPlayer player : players) {
			WATCHING.add(player.getUUID());
			hold(player, true);
			player.stopRiding();
			player.closeContainer();
			Network.send(player, new Payloads.Scene(scene, ticks, middle, scenes.seen(player)));
		}
		return scenes;
	}

	private static void hold(ServerPlayer player, boolean on) {
		for (var attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
			player.getAttribute(attribute).removeModifier(HOLD.id());
			if (on) {
				player.getAttribute(attribute).addTransientModifier(HOLD);
			}
		}
	}

	/** True if everybody wants to go on. */
	public boolean tick() {
		players.removeIf(ServerPlayer::isRemoved);
		players.forEach(ServerPlayer::resetFallDistance);
		boolean all = !players.isEmpty() && players.stream().allMatch(player -> seen(player) && player.isShiftKeyDown());
		sneaked = all ? sneaked + 1 : 0;
		return sneaked >= SKIP;
	}

	public void end() {
		for (ServerPlayer player : players) {
			WATCHING.remove(player.getUUID());
			hold(player, false);
			player.setAttached(SEEN, player.getAttachedOrElse(SEEN, 0) | 1 << scene);
			Network.send(player, new Payloads.Scene(0, 0, Vec3.ZERO, true));
		}
		players.clear();
	}
}
