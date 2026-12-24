package io.github.crystalbound.skill;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsG;
import io.github.crystalbound.gear.RealmEffectsH;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;

/** The server's side of Mobility. The client moves the player and tells what it does. */
public final class Movement {
	public static final int DODGE_COOLDOWN = 40;
	/** Ticks a dodge protects. */
	public static final int DODGE_TICKS = 8;
	public static final int MOMENTUM_TICKS = 60;
	public static final int SLIDE_TICKS = 14;

	private Movement() {
	}

	static void register() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof net.minecraft.world.entity.projectile.Projectile && !entity.hasAttached(ModAttachments.SHOT_FROM)) {
				entity.setAttached(ModAttachments.SHOT_FROM, entity.position());
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !avoids(player, source) && !GearEffects.ignores(player, source, amount));
	}

	private static boolean avoids(ServerPlayer player, DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() == null) {
			return false;
		}
		Fighter fighter = Combat.fighter(player);
		if (player.tickCount - fighter.dodgedAt <= DODGE_TICKS) {
			if (!fighter.dodgeRewarded) {
				fighter.dodgeRewarded = true;
				RealmEffectsH.evaded(player, source);
				Combat.addFocus(player, CombatMath.FOCUS_DODGE + GearEffects.dodgeFocus(player));
				player.level().playSound(null, player, SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1, 1.6F);
				player.level().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY(0.5), player.getZ(), 10, 0.3, 0.4, 0.3, 0.05);
				// A dodge in the last moment can be seen: everything purple flashes up.
				player.level().sendParticles(new DustParticleOptions(0xD9A6FF, 1.6F), player.getX(), player.getY(0.5), player.getZ(), 28, 0.5, 0.6, 0.5, 0);
				player.level().playSound(null, player, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, 1.5F);
			}
			return true;
		}
		// Bites, blows and shots go over somebody who slides.
		return player.tickCount - fighter.slidAt <= SLIDE_TICKS && source.getDirectEntity() != null && !source.is(DamageTypeTags.IS_EXPLOSION);
	}

	public static void handle(ServerPlayer player, String move) {
		Fighter fighter = Combat.fighter(player);
		ServerLevel level = player.level();
		switch (move) {
			case "dodge" -> {
				// The network may bring two messages closer together.
				if (Skills.has(player, Skill.DASH) && (player.onGround() || Skills.has(player, Skill.AIR_DASH))
						&& (player.tickCount - fighter.dodgedAt >= DODGE_COOLDOWN - 4 || RealmEffectsG.dashesAgain(player, fighter.dodgedAt))) {
					fighter.dodgedAt = player.tickCount;
					fighter.dodgeRewarded = false;
					GearEffects.dodged(player, fighter);
					player.resetFallDistance();
					level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 10, 0.3, 0.1, 0.3, 0.03);
					level.playSound(null, player, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5F, 1.7F);
				}
			}
			case "double_jump" -> {
				if (Skills.has(player, Skill.DOUBLE_JUMP) || Accessories.wears(player, "cloud_sandal")) {
					player.resetFallDistance();
					level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 12, 0.3, 0.02, 0.3, 0.02);
					level.playSound(null, player, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.35F, 1.6F);
				}
			}
			case "slide" -> {
				if (Skills.has(player, Skill.SLIDE) && player.tickCount - fighter.slidAt >= SLIDE_TICKS) {
					fighter.slidAt = player.tickCount;
					player.setAttached(ModAttachments.SLIDING, true);
				}
			}
			case "wall_run" -> {
				if (Skills.has(player, Skill.WALL_RUN)) {
					player.resetFallDistance();
				}
			}
			case "glide" -> {
				if (Skills.has(player, Skill.GLIDE)) {
					player.resetFallDistance();
				}
			}
			default -> { }
		}
	}

	static void tick(ServerPlayer player, Fighter fighter) {
		if (player.hasAttached(ModAttachments.LOST_SCREEN) && player.tickCount >= Combat.fighter(player).screenUntil) {
			player.removeAttached(ModAttachments.LOST_SCREEN);
		}
		if (player.onGround() && player.hasAttached(ModAttachments.GROUNDED)) {
			player.removeAttached(ModAttachments.GROUNDED);
		}
		if (player.hasAttached(ModAttachments.SLIDING) && player.tickCount - fighter.slidAt > SLIDE_TICKS) {
			player.removeAttached(ModAttachments.SLIDING);
		}
	}
}
