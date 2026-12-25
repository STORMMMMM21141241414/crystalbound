package io.github.crystalbound.gear;

import io.github.crystalbound.ModComponents;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.combat.Heavy;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.WeaponKind;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.mixin.AbstractArrowAccessor;
import io.github.crystalbound.skill.Abilities;
import io.github.crystalbound.skill.Zones;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** What the gear of Kiln Barrens, Mirage Sea, Kite Highlands and Rootlight Caverns does. */
public final class RealmEffectsA {
	/** The jet of the Bellows Staff: from when to when while it is charged, and how far. */
	private static final int JET_FROM = 6;
	private static final int JET_UNTIL = 66;
	private static final double JET = 5.5;
	private static final int DUCKING = 12;
	private static final int THROW_TICKS = 9;
	private static final double THROW = 14;
	/** How long an arrow of the Galebow flies straight. */
	private static final int STRAIGHT = 60;
	private static final int SEEING = 300;

	private RealmEffectsA() {
	}

	/** Every tick. */
	static void tick(ServerPlayer player) {
		Fighter fighter = Combat.fighter(player);
		int charged = player.tickCount - fighter.chargeStart;
		if (charged >= JET_FROM && charged <= JET_UNTIL && charged % 3 == 0 && player.isAlive() && !player.isSpectator() && Gear.is(player.getMainHandItem(), "bellows_staff")) {
			jet(player, charged);
		}
		// The fire goes out as soon as they step out of it.
		if (fighter.groundFire > 0 && player.tickCount - fighter.groundFire < 20 && player.isOnFire()) {
			player.clearFire();
		}
		if (player.tickCount % 20 == 0) {
			MobEffectInstance sight = player.getEffect(MobEffects.NIGHT_VISION);
			boolean ours = sight != null && sight.isAmbient() && !sight.isVisible() && !sight.isInfiniteDuration() && sight.getDuration() <= SEEING;
			if (Gear.fullSet(player).equals("rootlight")) {
				if (sight == null || ours) {
					player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, SEEING, 0, true, false, false));
				}
			} else if (ours) {
				player.removeEffect(MobEffects.NIGHT_VISION);
			}
		}
	}

	private static void jet(ServerPlayer player, int charged) {
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 from = player.getEyePosition().add(look.scale(0.6)).add(0, -0.25, 0);
		double reach = JET;
		var wall = level.clip(new ClipContext(from, from.add(look.scale(JET)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		reach = Math.min(reach, wall.getLocation().distanceTo(from));
		for (int i = 0; i < 14; i++) {
			double far = player.getRandom().nextDouble() * reach;
			Vec3 at = from.add(look.scale(far));
			double wide = 0.08 + far * 0.13;
			level.sendParticles(i % 5 == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME, at.x, at.y, at.z, 1, wide, wide, wide, 0.01);
		}
		if (charged % 9 == 0) {
			level.playSound(null, player, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.35F, 0.7F);
		}
		if (charged % 6 != 0) {
			return;
		}
		for (LivingEntity enemy : Heavy.victims(player, from, JET, e -> {
			Vec3 to = e.getBoundingBox().getCenter().subtract(from);
			double along = to.dot(look);
			return along > 0 && along < JET + e.getBbWidth() / 2 && to.subtract(look.scale(along)).length() < 0.4 + along * 0.3 + e.getBbWidth() / 2;
		})) {
			Abilities.hurt(player, enemy, Element.FIRE, 0.18, 3);
			enemy.igniteForSeconds(3);
		}
	}

	/** After a full hit, see {@link GearEffects#afterHit}. */
	static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, boolean third, boolean heavy, boolean melee) {
		Fighter fighter = Combat.fighter(player);
		if (heavy && melee && Gear.is(weapon, "kilnfire_sword") && fighter.foam != player.tickCount) {
			// Once for a blow, however many it hits.
			fighter.foam = player.tickCount;
			embers(player, victim.position());
		} else if (third && melee && Gear.is(weapon, "rootpiercer")) {
			Abilities.bind(player, victim, 20);
			player.level().playSound(null, victim, SoundEvents.CAVE_VINES_PLACE, SoundSource.PLAYERS, 1, 0.7F);
		}
	}

	/** Embers on the ground for three seconds. */
	private static void embers(ServerPlayer player, Vec3 at) {
		ServerLevel level = player.level();
		level.playSound(null, player, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 0.8F);
		Zones.add(age -> {
			if (age >= 60 || !player.isAlive() || player.level() != level) {
				return false;
			}
			if (age % 2 == 0) {
				level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.1, at.z, 5, 1, 0.05, 1, 0.005);
				level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.1, at.z, age % 10 == 0 ? 2 : 0, 0.9, 0, 0.9, 0);
			}
			if (age % 10 == 9) {
				for (LivingEntity enemy : Abilities.around(player, at.add(0, 0.5, 0), 2.4)) {
					Abilities.hurt(player, enemy, Element.FIRE, 0.15, 2);
					enemy.igniteForSeconds(2);
				}
			}
			return true;
		});
	}

	/** Before a player is hurt. Returns whether the hit does nothing. */
	static boolean ignores(ServerPlayer player, DamageSource source) {
		Fighter fighter = Combat.fighter(player);
		if (source.is(DamageTypeTags.IS_FIRE) && Gear.fullSet(player).equals("terracotta")) {
			if (source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.CAMPFIRE) || source.is(DamageTypes.HOT_FLOOR)) {
				fighter.groundFire = player.tickCount;
				player.clearFire();
				return true;
			}
			if (source.is(DamageTypes.ON_FIRE) && fighter.groundFire > 0 && player.tickCount - fighter.groundFire < 20) {
				return true;
			}
		}
		// Dunebreaker: like somebody who slides
		return player.tickCount - fighter.ducking <= DUCKING && source.getDirectEntity() != null && !source.is(DamageTypeTags.IS_EXPLOSION)
				&& !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
	}

	/** Glazed Shield. */
	public static double factor(ServerPlayer player, DamageSource source) {
		if (!player.isBlocking() || !Gear.is(player.getUseItem(), "glazed_shield")) {
			return 1;
		}
		boolean fire = source.is(DamageTypeTags.IS_FIRE) || source.getDirectEntity() instanceof Bolt bolt && bolt.element() == Element.FIRE
				|| source.getDirectEntity() instanceof PalEntity pal && pal.species().element() == Element.FIRE;
		return fire ? 0.5 : 1;
	}

	/** Essences a step at the forge costs this player. Asked on both sides. */
	public static int essences(Player player, int usual) {
		return usual > 1 && Accessories.wears(player, "potters_ring") ? usual - 1 : usual;
	}

	/** When a dodge starts. */
	static void dodged(ServerPlayer player) {
		if (Gear.fullSet(player).equals("mirage")) {
			Combat.hide(player, 30);
			player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, false));
			burst(player, player.position().add(0, 1, 0), ParticleTypes.END_ROD, 16, 0.4);
		}
	}

	/** Before the lunge of a spear. Returns whether something else happens instead. */
	public static boolean lunge(ServerPlayer player) {
		if (Gear.is(player.getMainHandItem(), "dunebreaker")) {
			Combat.fighter(player).ducking = player.tickCount;
			burst(player, player.position().add(0, 0.2, 0), ParticleTypes.POOF, 14, 0.3);
		}
		if (!Gear.is(player.getMainHandItem(), "tether_spear")) {
			return false;
		}
		throwSpear(player);
		return true;
	}

	/** It flies to its farthest point, then back to wherever the player is by then. Everybody is hit once on each way. */
	private static void throwSpear(ServerPlayer player) {
		ServerLevel level = player.level();
		ItemStack spear = player.getMainHandItem();
		Vec3 look = player.getLookAngle();
		Vec3 from = player.getEyePosition().add(0, -0.3, 0);
		Vec3 end = level.clip(new ClipContext(from, from.add(look.scale(THROW)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation().subtract(look.scale(0.3));
		// Only to be seen
		ItemEntity shown = new ItemEntity(level, from.x, from.y, from.z, spear.copyWithCount(1), 0, 0, 0);
		shown.setNeverPickUp();
		shown.setNoGravity(true);
		shown.noPhysics = true;
		level.addFreshEntity(shown);
		player.getCooldowns().addCooldown(spear, THROW_TICKS * 2);
		level.playSound(null, player, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1, 1.1F);
		Set<LivingEntity> out = new HashSet<>();
		Set<LivingEntity> back = new HashSet<>();
		Vec3[] last = {from};
		Zones.add(age -> {
			boolean returns = age >= THROW_TICKS;
			if (age >= THROW_TICKS * 2 || !player.isAlive() || player.level() != level || !Gear.is(player.getMainHandItem(), "tether_spear")) {
				shown.discard();
				if (age >= THROW_TICKS * 2) {
					level.playSound(null, player, SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.8F, 1.3F);
				}
				return false;
			}
			Vec3 hand = player.getEyePosition().add(0, -0.3, 0);
			double part = (age % THROW_TICKS + 1.0) / THROW_TICKS;
			Vec3 at = returns ? end.lerp(hand, part) : from.lerp(end, part);
			shown.setPos(at);
			shown.setDeltaMovement(at.subtract(last[0]));
			shown.needsSync = true;
			for (double t = 0; t < 1; t += 0.12) {
				Vec3 cord = hand.lerp(at, t);
				level.sendParticles(ParticleTypes.WAX_OFF, cord.x, cord.y, cord.z, 1, 0, 0, 0, 0);
			}
			strike(player, last[0], at, returns ? 0.4 : WeaponKind.SPEAR.heavy, returns ? back : out);
			last[0] = at;
			return true;
		});
	}

	/** Everybody between two points who has not been hit yet. */
	private static void strike(ServerPlayer player, Vec3 from, Vec3 to, double factor, Set<LivingEntity> done) {
		Vec3 way = to.subtract(from);
		double length = Math.max(0.01, way.length());
		Vec3 step = way.scale(1 / length);
		List<LivingEntity> victims = Heavy.victims(player, from.lerp(to, 0.5), length / 2 + 2, e -> {
			double along = Math.clamp(e.getBoundingBox().getCenter().subtract(from).dot(step), 0, length);
			return e.getBoundingBox().inflate(0.5).contains(from.add(step.scale(along)));
		});
		Fighter fighter = Combat.fighter(player);
		fighter.heavy = true;
		try {
			for (LivingEntity enemy : victims) {
				if (done.add(enemy)) {
					enemy.invulnerableTime = Math.min(enemy.invulnerableTime, 10);
					if (enemy.hurtServer(player.level(), player.damageSources().playerAttack(player), (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * factor))) {
						player.setLastHurtMob(enemy);
						player.level().playSound(null, enemy, SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.8F, 1);
					}
				}
			}
		} finally {
			fighter.heavy = false;
		}
	}

	/** When a bow makes an arrow, before it flies. */
	public static void shot(LivingEntity shooter, ItemStack bow, Projectile projectile) {
		if (!(projectile instanceof AbstractArrow arrow) || !(shooter instanceof ServerPlayer player)) {
			return;
		}
		if (Gear.is(bow, "galebow")) {
			arrow.setNoGravity(true);
			Zones.later(STRAIGHT, () -> arrow.setNoGravity(false));
		} else if (Gear.is(bow, "mirage_bow")) {
			// Its way is only known when it has been shot.
			Zones.later(0, () -> phantom(player, bow, arrow));
		}
	}

	private static void phantom(ServerPlayer player, ItemStack bow, AbstractArrow arrow) {
		if (arrow.isRemoved() || player.level() != arrow.level()) {
			return;
		}
		ServerLevel level = player.level();
		AbstractArrow second = ((ArrowItem) Items.ARROW).createArrow(level, new ItemStack(Items.ARROW), player, bow);
		Vec3 way = arrow.getDeltaMovement();
		// So close that it hits somebody narrow, too, although bows are never quite exact.
		Vec3 side = new Vec3(-way.z, 0, way.x).normalize().scale(player.getRandom().nextBoolean() ? 0.14 : -0.14);
		second.setPos(arrow.position().add(side));
		second.setDeltaMovement(way);
		second.setYRot(arrow.getYRot());
		second.setXRot(arrow.getXRot());
		second.setBaseDamage(((AbstractArrowAccessor) arrow).crystalbound$baseDamage() * 0.4);
		second.setCritArrow(arrow.isCritArrow());
		second.pickup = AbstractArrow.Pickup.DISALLOWED;
		second.setGlowingTag(true);
		level.addFreshEntity(second);
		// It is only air: where it lands, nothing stays.
		Zones.add(age -> {
			if (second.isRemoved()) {
				return false;
			}
			level.sendParticles(ParticleTypes.END_ROD, second.getX(), second.getY(), second.getZ(), 1, 0.02, 0.02, 0.02, 0);
			if (age > 40) {
				second.discard();
				return false;
			}
			return true;
		});
	}

	/** Both arrows of the Mirage Bow count, although they arrive together. */
	public static void twins(LivingEntity victim, DamageSource source) {
		if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getWeaponItem() != null && Gear.is(arrow.getWeaponItem(), "mirage_bow")) {
			victim.invulnerableTime = Math.min(victim.invulnerableTime, 10);
		}
	}

	/** How much Second Wind heals compared to usual. */
	public static float wind(ServerPlayer player) {
		return (float) (1 + 0.25 * Accessories.power(player, "oasis_eye"));
	}

	/** Speed of the second jump in the air. Asked by the client. */
	public static double jump(Player player, double usual) {
		// 1.4 times as high
		return usual * (1 + 0.19 * Accessories.power(player, "wind_knot"));
	}

	/** How much a player is healed compared to usual. */
	public static float healing(ServerPlayer player) {
		return (float) (1 + 0.12 * Accessories.power(player, "glowvein_pin"));
	}

	/** Whether a bolt splits where it hits. */
	public static boolean splits(ServerPlayer player) {
		ItemStack staff = player.getMainHandItem();
		return staff.has(ModComponents.WEAPON) && Gear.is(staff, "gleamrod");
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.05);
	}
}
