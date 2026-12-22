package io.github.crystalbound.gear;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.skill.Abilities;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What sets, weapons and accessories do. All of it runs on the server. */
public final class GearEffects {
	private static final double MAGNET = 8;

	private GearEffects() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(GearEffects::tick));
	}

	private static void tick(ServerPlayer player) {
		if (player.tickCount % 10 == 0) {
			Accessories.tick(player);
			String set = Gear.fullSet(player);
			modify(player, "bogmaw", set, Attributes.WATER_MOVEMENT_EFFICIENCY, 0.6, Operation.ADD_VALUE);
			modify(player, "bogmaw", set, Attributes.KNOCKBACK_RESISTANCE, 0.4, Operation.ADD_VALUE);
			modify(player, "stormlord", set, Attributes.MOVEMENT_SPEED, 0.1, Operation.ADD_MULTIPLIED_BASE);
		}
		if (player.isAlive() && !player.isSpectator() && Accessories.wears(player, "lantern_rod")) {
			for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(MAGNET), e -> !e.hasPickUpDelay())) {
				Vec3 way = player.position().add(0, 0.6, 0).subtract(item.position());
				if (way.lengthSqr() > 1) {
					item.setDeltaMovement(way.normalize().scale(0.35));
					item.needsSync = true;
				}
			}
		}
	}

	private static void modify(ServerPlayer player, String wanted, String set, Holder<Attribute> attribute, double amount, Operation operation) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		var id = Crystalbound.id("set_" + wanted);
		if (wanted.equals(set)) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
		} else if (instance.hasModifier(id)) {
			instance.removeModifier(id);
		}
	}

	/** Damage of any hit of the player compared to one without gear. */
	public static double factor(ServerPlayer player, LivingEntity victim) {
		return victim.isOnFire() && Gear.fullSet(player).equals("sunfire") ? 1.1 : 1;
	}

	/** Before a player is hurt. Returns whether the hit does nothing. */
	public static boolean ignores(ServerPlayer player, DamageSource source, float damage) {
		if (source.is(DamageTypeTags.IS_FIRE)) {
			if (Accessories.wears(player, "halo_shard")) {
				if (player.invulnerableTime <= 10) {
					player.heal(Math.min(2, damage));
					player.invulnerableTime = 20;
				}
				return true;
			}
			if (Gear.fullSet(player).equals("sunfire")) {
				player.clearFire();
				return true;
			}
		}
		if (source.is(DamageTypeTags.IS_LIGHTNING) && Accessories.wears(player, "bolt_prong") && player.invulnerableTime <= 10) {
			Combat.addFocus(player, 50);
		}
		return false;
	}

	/**
	 * After a full hit with a weapon.
	 *
	 * @param third whether it ended a combo
	 */
	public static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, Element element, boolean third, boolean heavy, boolean melee) {
		if (element == Element.LIGHTNING && Accessories.wears(player, "bolt_prong")) {
			Combat.addFocus(player, 3);
		}
		if (third && Gear.is(weapon, "tonguelash")) {
			Vec3 way = player.position().subtract(victim.position()).multiply(1, 0, 1);
			if (!Combat.isBoss(victim) && way.length() > 2.2) {
				// It lands right before the player.
				victim.setDeltaMovement(way.normalize().scale(Math.min(1.1, (way.length() - 1.8) * 0.2)).add(0, 0.25, 0));
				victim.needsSync = true;
			}
			player.level().playSound(null, victim, SoundEvents.FROG_TONGUE, SoundSource.PLAYERS, 1.5F, 0.7F);
		}
		if (heavy && !melee && Gear.is(weapon, "daybreak")) {
			Vec3 at = victim.getBoundingBox().getCenter();
			player.level().sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 50, 0.3, 0.3, 0.3, 0.18);
			player.level().sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 25, 0.2, 0.2, 0.2, 0.2);
			player.level().playSound(null, victim, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1, 1.3F);
			for (LivingEntity enemy : Abilities.around(player, at, 3.5)) {
				enemy.igniteForSeconds(4);
				if (enemy != victim) {
					Abilities.hurt(player, enemy, Element.FIRE, 0.6, 10);
				}
			}
		}
		if (third && Gear.is(weapon, "nightbolt")) {
			strike(player, victim, 0.5);
		}
	}

	/** Lightning into an enemy and up to two others beside it. */
	private static void strike(ServerPlayer player, LivingEntity victim, double factor) {
		Vec3 at = victim.getBoundingBox().getCenter();
		player.level().playSound(null, victim, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.7F, 1.4F);
		Abilities.around(player, at, 4.5).stream().limit(3).forEach(enemy -> {
			Abilities.bolt(player, enemy.getBoundingBox().getCenter().add(0, 6, 0), enemy.getBoundingBox().getCenter());
			Abilities.hurt(player, enemy, Element.LIGHTNING, factor, 8);
		});
	}

	/** After a dodge has started. */
	public static void dodged(ServerPlayer player, Fighter fighter) {
		if (Gear.fullSet(player).equals("stormlord")) {
			Abilities.around(player, player.position().add(0, 1, 0), 3.5).stream().limit(3).forEach(enemy -> {
				Abilities.bolt(player, player.position().add(0, 1, 0), enemy.getBoundingBox().getCenter());
				Abilities.hurt(player, enemy, Element.LIGHTNING, 0.4, 8);
			});
		}
	}

	public static boolean lucky(ServerPlayer player, boolean relic, String boss) {
		var luck = player.getAttachedOrElse(ModAttachments.BOSS_LUCK, BossLuck.NONE);
		boolean lucky = relic ? luck.relic(boss, player.getRandom()::nextDouble) : luck.crown(player.getRandom()::nextDouble);
		player.setAttached(ModAttachments.BOSS_LUCK, relic ? luck.afterRelic(boss, lucky) : luck.afterCrown(lucky));
		return lucky;
	}
}
