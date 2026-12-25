package io.github.crystalbound.nether;

import io.github.crystalbound.Crystalbound;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * For whom up is down. Such a player falls to the ceiling, walks and jumps there and looks at the world the other way round. The pull itself
 * is the gravity of Minecraft with a minus. What else has to be turned is in the mixins with this name.
 */
public final class Upside {
	private static final net.minecraft.resources.Identifier PULL = Crystalbound.id("upside");
	/** So long after it ends nobody is hurt by the way back to the floor. */
	private static final int SOFT = 60;

	/** Only there while it lasts. Everybody sees it. */
	private static final AttachmentType<Boolean> TURNED = AttachmentRegistry.create(Crystalbound.id("upside"), b -> b.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
	/** On the server: the last tick, by the age of the player. */
	private static final AttachmentType<Integer> UNTIL = AttachmentRegistry.create(Crystalbound.id("upside_until"));

	private Upside() {
	}

	public static boolean is(Entity entity) {
		return entity instanceof Player && entity.hasAttached(TURNED);
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Upside::tick));
	}

	private static void tick(ServerPlayer player) {
		Integer until = player.getAttached(UNTIL);
		if (until == null) {
			return;
		}
		player.resetFallDistance();
		boolean over = player.tickCount >= until || !player.isAlive() || player.isSpectator() || player.getAbilities().flying;
		if (over && is(player)) {
			end(player);
		}
		if (player.tickCount >= until + SOFT) {
			player.removeAttached(UNTIL);
		}
	}

	/** Turns somebody around, or keeps them that way for longer. */
	public static void turn(ServerPlayer player, int ticks) {
		player.setAttached(UNTIL, player.tickCount + ticks);
		if (is(player)) {
			return;
		}
		player.setAttached(TURNED, true);
		var gravity = player.getAttribute(Attributes.GRAVITY);
		if (gravity != null) {
			gravity.addOrUpdateTransientModifier(new AttributeModifier(PULL, -2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
		whoosh(player, 0.7F);
	}

	public static void end(ServerPlayer player) {
		if (!is(player)) {
			return;
		}
		player.removeAttached(TURNED);
		player.setAttached(UNTIL, player.tickCount);
		var gravity = player.getAttribute(Attributes.GRAVITY);
		if (gravity != null) {
			gravity.removeModifier(PULL);
		}
		whoosh(player, 1);
	}

	private static void whoosh(ServerPlayer player, float pitch) {
		player.level().sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.9, 0.4, 0.02);
		player.level().playSound(null, player, SoundEvents.BREEZE_INHALE, SoundSource.PLAYERS, 0.8F, pitch);
	}
}
