package io.github.crystalbound.skill;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.gear.RealmEffectsA;
import io.github.crystalbound.core.Skill;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Nodes that work on their own and do not belong to a single hit. */
public final class Passives {
	private static final int SECOND_WIND_PAUSE = 1200;
	private static final int SECOND_WIND_TICKS = 60;
	private static final int LAST_TIDE_PAUSE = 6000;

	private Passives() {
	}

	public static void register() {
		Zones.register();
		Movement.register();
		TemporaryBlocks.register();
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Passives::tick));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player)
				|| source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !lastTide(player));
	}

	private static boolean lastTide(ServerPlayer player) {
		long now = player.level().getGameTime();
		if (!Skills.has(player, Skill.LAST_TIDE) || now < player.getAttachedOrElse(ModAttachments.LAST_TIDE, 0L)) {
			return false;
		}
		player.setAttached(ModAttachments.LAST_TIDE, now + LAST_TIDE_PAUSE);
		player.setHealth(player.getMaxHealth() * 0.3F);
		player.invulnerableTime = 40;
		player.clearFire();
		player.level().sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY(0.5), player.getZ(), 120, 1, 0.8, 1, 0.3);
		player.level().playSound(null, player, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 0.8F);
		return true;
	}

	private static void tick(ServerPlayer player) {
		Fighter fighter = Combat.fighter(player);
		Movement.tick(player, fighter);
		if (fighter.healing > 0) {
			fighter.healing--;
			player.heal(player.getMaxHealth() * 0.4F / SECOND_WIND_TICKS * RealmEffectsA.wind(player));
		} else if (player.isAlive() && player.getHealth() < player.getMaxHealth() * 0.3 && player.tickCount - fighter.secondWind > SECOND_WIND_PAUSE && Skills.has(player, Skill.SECOND_WIND)) {
			fighter.secondWind = player.tickCount;
			fighter.healing = SECOND_WIND_TICKS;
			player.level().sendParticles(ParticleTypes.HEART, player.getX(), player.getY(1), player.getZ(), 6, 0.4, 0.3, 0.4, 0);
		}
	}

	public static void applyAttributes(ServerPlayer player) {
		set(player, Attributes.FALL_DAMAGE_MULTIPLIER, Skill.LIGHT_FEET, -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}

	private static void set(ServerPlayer player, Holder<Attribute> attribute, Skill skill, double amount, AttributeModifier.Operation operation) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance != null && Skills.has(player, skill)) {
			instance.addOrReplacePermanentModifier(new AttributeModifier(Crystalbound.id("skill_" + skill.id()), amount, operation));
		} else if (instance != null) {
			instance.removeModifier(Crystalbound.id("skill_" + skill.id()));
		}
	}
}
