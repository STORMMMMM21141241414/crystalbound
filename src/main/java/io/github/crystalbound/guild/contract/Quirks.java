package io.github.crystalbound.guild.contract;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.entity.PalEntity;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

/** The one thing about the Alpha of a bounty that no other Alpha can do. */
final class Quirks {
	/** Its name, and after a brood how often it has called for help. */
	private static final AttachmentType<String> QUIRK = AttachmentRegistry.createPersistent(Crystalbound.id("quirk"), Codec.STRING);
	private static final AttachmentType<Integer> CALLS = AttachmentRegistry.createPersistent(Crystalbound.id("quirk_calls"), Codec.INT);
	private static final double SWIFT = 0.45;
	private static final float LEECH = 0.6F;
	private static final float THORNS = 0.25F;
	/** It is stone for the first part of every so many ticks. */
	private static final int STONE_EVERY = 160;
	private static final int STONE = 45;

	private Quirks() {
	}

	static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) -> {
			if (!"stone".equals(victim.getAttached(QUIRK)) || source.getEntity() == null || victim.tickCount % STONE_EVERY >= STONE) {
				return true;
			}
			ServerLevel level = (ServerLevel) victim.level();
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), victim.getX(), victim.getY(0.5), victim.getZ(), 30, 0.5, 0.6, 0.5, 0);
			level.playSound(null, victim, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.5F, 1.4F);
			return false;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
			if (source.getEntity() instanceof LivingEntity attacker && "leech".equals(attacker.getAttached(QUIRK))) {
				attacker.heal(taken * LEECH * 4);
				((ServerLevel) attacker.level()).sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY(1), attacker.getZ(), 5, 0.4, 0.3, 0.4, 0);
			}
			String quirk = victim.getAttached(QUIRK);
			if (quirk == null || !(source.getEntity() instanceof ServerPlayer player)) {
				return;
			}
			if (quirk.equals("thorns") && source.getDirectEntity() == player) {
				player.hurtServer(player.level(), player.damageSources().thorns(victim), Math.min(6, taken * THORNS));
			} else if (quirk.equals("brood")) {
				int calls = victim.getAttachedOrElse(CALLS, 0);
				if (calls < 2 && victim.getHealth() < victim.getMaxHealth() * (calls == 0 ? 0.66 : 0.33)) {
					victim.setAttached(CALLS, calls + 1);
					call(player, victim);
				}
			}
		});
	}

	private static void call(ServerPlayer player, LivingEntity alpha) {
		ServerLevel level = player.level();
		List<EntityType<?>> kinds = Alphas.kinds(level.getBiome(alpha.blockPosition()).value(), false);
		level.playSound(null, alpha, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2, 1.3F);
		for (int i = 0; i < 3 && !kinds.isEmpty(); i++) {
			PalEntity help = Alphas.appear(level, player, kinds.get(player.getRandom().nextInt(kinds.size())), 8, 16);
			if (help != null) {
				help.setTarget(player);
			}
		}
	}

	static void give(PalEntity alpha, String quirk) {
		alpha.setAttached(QUIRK, quirk);
		if (quirk.equals("swift")) {
			alpha.getAttribute(Attributes.MOVEMENT_SPEED).addOrReplacePermanentModifier(new AttributeModifier(Crystalbound.id("swift"), SWIFT, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}
}
