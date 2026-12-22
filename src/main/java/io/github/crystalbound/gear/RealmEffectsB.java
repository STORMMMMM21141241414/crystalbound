package io.github.crystalbound.gear;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.BossDamage;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.skill.Abilities;
import java.util.Comparator;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What the gear of Dream Meadow, Gravewood, Idol Jungle and Bubble Marsh does. Called by {@link GearEffects} and the fights. */
public final class RealmEffectsB {
	private static final int SLEEP = 60;
	private static final int DREAM_HITS = 5;
	private static final int MARKED = 200;
	private static final int BUBBLE = 30;
	private static final int BUBBLE_REST = 120;
	private static final int GUARD_REST = 400;
	private static final double SIGHT = 20;
	private static final double SEEK = 14;

	private RealmEffectsB() {
	}

	/** Every tick. */
	static void always(ServerPlayer player) {
		if (Gear.is(player.getMainHandItem(), "raven_bow")) {
			for (AbstractArrow arrow : player.level().getEntitiesOfClass(AbstractArrow.class, player.getBoundingBox().inflate(48), a -> a.getOwner() == player && from(a, "raven_bow"))) {
				seek(player, arrow);
			}
		}
	}

	private static boolean from(AbstractArrow arrow, String bow) {
		return arrow.getWeaponItem() != null && Gear.is(arrow.getWeaponItem(), bow);
	}

	/** Every ten ticks. */
	static void tick(ServerPlayer player, String set) {
		GearEffects.modify(player, "gravewood", set, Attributes.SNEAKING_SPEED, 0.2, Operation.ADD_VALUE);
		if (player.isSpectator()) {
			return;
		}
		if (player.tickCount % 40 < 10 && Accessories.wears(player, "dreamcatcher")) {
			Combat.addFocus(player, 1);
		}
		if (player.tickCount % 20 < 10 && Accessories.wears(player, "raven_eye")) {
			for (LivingEntity enemy : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SIGHT), e -> e instanceof Enemy && e.isAlive() && !player.hasLineOfSight(e))) {
				enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
			}
		}
		Fighter fighter = Combat.fighter(player);
		if (set.equals("bubbleguard") && fighter.bubble != 0 && player.tickCount - fighter.bubble >= GUARD_REST) {
			fighter.bubble = 0;
			burst(player, player.position().add(0, 1, 0), ParticleTypes.BUBBLE_POP, 30, 0.6);
			player.level().playSound(null, player, SoundEvents.BUBBLE_POP, SoundSource.PLAYERS, 1, 0.8F);
		}
	}

	/** Raven Bow: an arrow turns towards the nearest marked enemy in front of it. */
	private static void seek(ServerPlayer player, AbstractArrow arrow) {
		Vec3 way = arrow.getDeltaMovement();
		double speed = way.length();
		if (speed < 0.4 || arrow.tickCount > 100) {
			return;
		}
		Vec3 ahead = way.scale(1 / speed);
		player.level().getEntitiesOfClass(LivingEntity.class, arrow.getBoundingBox().inflate(SEEK), e -> e.isAlive() && Combat.marked(e)
						&& e.getBoundingBox().getCenter().subtract(arrow.position()).normalize().dot(ahead) > 0.3)
				.stream().min(Comparator.comparingDouble(arrow::distanceToSqr)).ifPresent(enemy -> {
					Vec3 to = enemy.getBoundingBox().getCenter().subtract(arrow.position()).normalize();
					arrow.setDeltaMovement(ahead.scale(0.45).add(to.scale(0.55)).normalize().scale(speed));
					arrow.needsSync = true;
					burst(player, arrow.position(), ParticleTypes.SQUID_INK, 1, 0.02);
				});
	}

	/** Damage of a hit compared to usual. */
	static double factor(ServerPlayer player, LivingEntity victim) {
		if (!Gear.is(player.getMainHandItem(), "threshold_blade")) {
			return 1;
		}
		Vec3 way = player.position().subtract(victim.position()).multiply(1, 0, 1).normalize();
		return way.dot(Vec3.directionFromRotation(0, victim.yBodyRot)) < -0.35 ? 1.3 : 1;
	}

	/** Dreamer Set: what never gets hold of a player. */
	public static boolean immune(LivingEntity entity, MobEffectInstance effect) {
		return entity instanceof ServerPlayer player && (effect.is(MobEffects.SLOWNESS) || effect.is(MobEffects.NAUSEA) || effect.is(MobEffects.BLINDNESS) || effect.is(MobEffects.DARKNESS))
				&& Gear.fullSet(player).equals("dreamer");
	}

	/** Bubbleguard Set: whether the bubble catches the hit. */
	static boolean ignores(ServerPlayer player, DamageSource source, float damage) {
		Fighter fighter = Combat.fighter(player);
		// Zero stands for a bubble that is ready.
		if (damage <= 0 || fighter.bubble != 0 && player.tickCount - fighter.bubble < GUARD_REST || player.invulnerableTime > 10 || source.getEntity() == null
				|| source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !Gear.fullSet(player).equals("bubbleguard")) {
			return false;
		}
		fighter.bubble = Math.max(1, player.tickCount);
		player.invulnerableTime = 20;
		burst(player, player.position().add(0, 1, 0), ParticleTypes.BUBBLE_POP, 60, 0.7);
		burst(player, player.position().add(0, 1, 0), ParticleTypes.SPLASH, 40, 0.6);
		player.level().playSound(null, player, SoundEvents.BUBBLE_POP, SoundSource.PLAYERS, 2, 0.5F);
		return true;
	}

	/** Jade Set: damage of an ability of an enemy compared to usual. */
	public static double ability(LivingEntity victim) {
		return victim instanceof ServerPlayer player && Gear.fullSet(player).equals("jade") ? 0.9 : 1;
	}

	/** The same for the attacks of bosses, all of which are abilities. */
	public static double ability(LivingEntity victim, DamageSource source) {
		return source instanceof BossDamage ? ability(victim) : 1;
	}

	/** Idol Bead: ticks somebody stays off balance longer. */
	public static int longer(Mob mob) {
		return mob.getLastHurtByMob() instanceof ServerPlayer player && Accessories.wears(player, "idol_bead") ? 20 : 0;
	}

	/** Bubble Ring: focus a skill costs. Asked on both sides. */
	public static int focus(Player player, int cost) {
		return Accessories.wears(player, "bubble_ring") ? (int) Math.floor(cost * 0.95) : cost;
	}

	/** How far behind a tower shield somebody is safe, and in which angle. */
	public static double shelter(Player holder) {
		return Gear.is(holder.getUseItem(), "castle_gate") ? 5 : 2.5;
	}

	public static double shelterAngle(Player holder) {
		return Gear.is(holder.getUseItem(), "castle_gate") ? 90 : 60;
	}

	/** Totem Staff. */
	public static boolean triple(ServerPlayer player) {
		return Gear.is(player.getMainHandItem(), "totem_staff");
	}

	/** Plumed Spear: a lunge in the air follows the look. */
	public static void lunge(ServerPlayer player) {
		if (!player.onGround() && Gear.is(player.getMainHandItem(), "plumed_spear")) {
			player.setDeltaMovement(player.getLookAngle().scale(1.5).add(0, 0.15, 0));
			player.resetFallDistance();
			burst(player, player.position(), ParticleTypes.GUST, 1, 0);
			player.level().playSound(null, player, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.7F, 1.4F);
		}
	}

	/** Popping Bow: when an arrow has hit a block. */
	public static void landed(AbstractArrow arrow) {
		if (arrow.getOwner() instanceof ServerPlayer player && arrow.level() instanceof ServerLevel && from(arrow, "popping_bow")) {
			pop(player, arrow.position(), null, false);
			arrow.discard();
		}
	}

	private static void pop(ServerPlayer player, Vec3 at, LivingEntity hit, boolean heavy) {
		burst(player, at, ParticleTypes.FLAME, 24, 0.5);
		burst(player, at, ParticleTypes.BUBBLE_POP, 40, 0.9);
		burst(player, at, ParticleTypes.EXPLOSION, 1, 0);
		player.level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.5F, 1.7F);
		for (LivingEntity enemy : Abilities.around(player, at, heavy ? 3.5 : 2.5)) {
			if (enemy != hit) {
				Abilities.hurt(player, enemy, Element.FIRE, 0.5, 8);
			}
		}
	}

	static void defeated(ServerPlayer player) {
		if (Gear.is(player.getMainHandItem(), "stitchblade") && player.getHealth() < player.getMaxHealth()) {
			player.heal(player.getMaxHealth() * 0.08F);
			burst(player, player.position().add(0, 1, 0), ParticleTypes.HEART, 4, 0.4);
			player.level().playSound(null, player, SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1, 1.3F);
		}
	}

	static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, boolean heavy, boolean melee) {
		if (melee) {
			return;
		}
		Vec3 at = victim.getBoundingBox().getCenter();
		Fighter fighter = Combat.fighter(player);
		if (Gear.is(weapon, "slumber_staff") && ++fighter.dreams >= DREAM_HITS) {
			fighter.dreams = 0;
			if (victim instanceof Mob mob && !Combat.isBoss(mob)) {
				Combat.hold(mob, SLEEP);
			}
			burst(player, at.add(0, victim.getBbHeight() * 0.6, 0), ParticleTypes.NOTE, 8, 0.4);
			burst(player, at, ParticleTypes.CLOUD, 16, 0.4);
			player.level().playSound(null, victim, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1, 0.6F);
		} else if (Gear.is(weapon, "bubble_wand") && victim instanceof Mob mob && !Combat.isBoss(mob) && Combat.bubble(mob, BUBBLE_REST)) {
			Combat.hold(mob, BUBBLE);
			mob.setDeltaMovement(0, 0.1, 0);
			mob.addEffect(new MobEffectInstance(MobEffects.LEVITATION, BUBBLE, 0, false, false));
			burst(player, at, ParticleTypes.BUBBLE_POP, 60, victim.getBbWidth() * 0.6);
			player.level().playSound(null, victim, SoundEvents.BUBBLE_POP, SoundSource.PLAYERS, 1.5F, 0.7F);
		} else if (Gear.is(weapon, "popping_bow")) {
			pop(player, at, victim, heavy);
		} else if (heavy && Gear.is(weapon, "raven_bow")) {
			Combat.mark(victim, MARKED);
			victim.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARKED, 0, false, false));
			burst(player, at, ParticleTypes.SQUID_INK, 24, 0.4);
			player.level().playSound(null, victim, ModSounds.WEB, SoundSource.PLAYERS, 0.8F, 1.6F);
		}
	}

	/** Shows what holds an enemy: a bubble around it, or little clouds above its head. */
	public static void holding(Mob mob, int left) {
		ServerLevel level = (ServerLevel) mob.level();
		if (mob.hasEffect(MobEffects.LEVITATION)) {
			Vec3 middle = mob.getBoundingBox().getCenter();
			double radius = Math.max(mob.getBbWidth(), mob.getBbHeight()) * 0.5 + 0.35;
			for (int i = 0; i < 16; i++) {
				Vec3 at = middle.add(Vec3.directionFromRotation(mob.getRandom().nextFloat() * 180 - 90, mob.getRandom().nextFloat() * 360).scale(radius));
				level.sendParticles(new DustParticleOptions(i % 3 == 0 ? 0xF6BFE8 : 0xBFEFFA, 0.7F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
			}
		} else if (left % 8 == 0) {
			level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getBoundingBox().maxY + 0.2, mob.getZ(), 1, 0.2, 0.05, 0.2, 0.01);
		}
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.05);
	}
}
