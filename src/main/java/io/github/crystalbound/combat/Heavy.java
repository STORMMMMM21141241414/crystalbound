package io.github.crystalbound.combat;

import io.github.crystalbound.boss.BossPart;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModComponents.Weapon;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.WeaponKind;
import io.github.crystalbound.gear.RealmEffectsA;
import io.github.crystalbound.gear.RealmEffectsD;
import io.github.crystalbound.gear.RealmEffectsE;
import io.github.crystalbound.gear.RealmEffectsF;
import io.github.crystalbound.gear.RealmEffectsH;
import io.github.crystalbound.mixin.AbstractArrowAccessor;
import io.github.crystalbound.gear.RealmEffectsB;
import java.util.List;
import java.util.function.Predicate;
import io.github.crystalbound.tier.TierEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What the attack button does besides a normal hit: heavy hits after holding it, and the shots of a staff. */
public final class Heavy {
	private static final double SWEEP = 3.6;
	private static final double LUNGE = 6;
	/** The network may shorten the time between two messages. */
	private static final int TOLERANCE = 3;

	private Heavy() {
	}

	private static Weapon ready(ServerPlayer player) {
		return player.isSpectator() || !player.isAlive() || player.isUsingItem() ? null : player.getMainHandItem().get(ModComponents.WEAPON);
	}

	public static void charge(ServerPlayer player) {
		Combat.fighter(player).chargeStart = player.tickCount;
	}

	/** Returns whether the hit was allowed. */
	public static boolean release(ServerPlayer player) {
		Fighter fighter = Combat.fighter(player);
		Weapon weapon = ready(player);
		int charged = player.tickCount - fighter.chargeStart;
		fighter.chargeStart = Integer.MAX_VALUE / 2;
		if (weapon == null || charged < CombatMath.CHARGE_TICKS - TOLERANCE || charged > 1200) {
			return false;
		}
		fighter.combo = 0;
		player.resetAttackStrengthTicker();
		fighter.heavy = true;
		try {
			switch (weapon.kind()) {
				case SWORD -> sweep(player);
				case SPEAR -> {
					lunge(player);
					RealmEffectsF.lunged(player);
					RealmEffectsH.lunged(player);
				}
				case BOW -> pierce(player);
				case STAFF -> {
					Bolt.shoot(player, weapon, damage(player) * WeaponKind.STAFF.heavy, true);
					RealmEffectsE.charged(player);
				}
			}
		} finally {
			fighter.heavy = false;
		}
		for (LivingEntity enemy : fighter.pulled) {
			// It lands right before the player, who moves on as well.
			Vec3 way = player.position().subtract(enemy.position()).multiply(1, 0, 1);
			enemy.setDeltaMovement(way.normalize().scale(Math.min(1.1, (way.length() - 1) * 0.2)).add(0, 0.25, 0));
			enemy.needsSync = true;
		}
		fighter.pulled.clear();
		TierEffects.released(player, weapon.kind());
		return true;
	}

	/** The normal hit of a staff. */
	public static void cast(ServerPlayer player) {
		Weapon weapon = ready(player);
		if (weapon == null || weapon.kind() != WeaponKind.STAFF || player.getAttackStrengthScale(0.5F) < 0.9) {
			return;
		}
		player.resetAttackStrengthTicker();
		Fighter fighter = Combat.fighter(player);
		boolean running = player.tickCount - fighter.lastCast <= CombatMath.COMBO_TICKS;
		int finish = Combat.comboLength(player);
		boolean finisher = running && fighter.combo >= finish - 1;
		fighter.combo = finisher ? 0 : running ? fighter.combo + 1 : 1;
		fighter.lastCast = player.tickCount;
		Bolt.shoot(player, weapon, damage(player) * (finisher ? CombatMath.FINISHER : 1), false);
		player.getMainHandItem().hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
	}

	private static double damage(Player player) {
		return player.getAttributeValue(Attributes.ATTACK_DAMAGE);
	}

	private static List<LivingEntity> victims(ServerPlayer player, double range, Predicate<LivingEntity> where) {
		return victims(player, player.position(), range, where);
	}

	/** Whom an attack of the player may hit around a point. */
	public static List<LivingEntity> victims(ServerPlayer player, Vec3 center, double range, Predicate<LivingEntity> where) {
		return player.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, range * 2 + 2, range * 2 + 2, range * 2 + 2), e -> e != player && e.isAlive() && e.isAttackable()
				&& !(e instanceof OwnableEntity pet && pet.getOwner() == player) && (!(e instanceof Player other) || player.canHarmPlayer(other)) && where.test(e) && player.hasLineOfSight(e));
	}

	private static double gap(Player player, LivingEntity enemy) {
		return Math.sqrt(BossPart.distanceToSqr(enemy, player.position().add(0, 1, 0)));
	}

	private static void hit(ServerPlayer player, List<LivingEntity> victims, double factor, double push) {
		ServerLevel level = player.level();
		for (LivingEntity enemy : victims) {
			// The light hit that started the charge must not swallow this one.
			enemy.invulnerableTime = Math.min(enemy.invulnerableTime, 10);
			if (enemy.hurtServer(level, player.damageSources().playerAttack(player), (float) (damage(player) * factor))) {
				enemy.knockback(push, player.getX() - enemy.getX(), player.getZ() - enemy.getZ());
				player.setLastHurtMob(enemy);
			}
		}
		if (!victims.isEmpty()) {
			player.getMainHandItem().hurtAndBreak(2, player, EquipmentSlot.MAINHAND);
		}
	}

	private static void sweep(ServerPlayer player) {
		hit(player, victims(player, SWEEP + 2, e -> gap(player, e) <= SWEEP && CombatMath.inFront(player.getYRot(), e.getX() - player.getX(), e.getZ() - player.getZ(), 90)),
				WeaponKind.SWORD.heavy, 0.8);
		ServerLevel level = player.level();
		for (int i = -2; i <= 2; i++) {
			double angle = Math.toRadians(player.getYRot() + i * 36);
			level.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() - Math.sin(angle) * 2.3, player.getY(0.55), player.getZ() + Math.cos(angle) * 2.3, 1, 0, 0, 0, 0);
		}
		level.playSound(null, player, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1, 0.6F);
	}

	private static void lunge(ServerPlayer player) {
		if (RealmEffectsA.lunge(player)) {
			return;
		}
		Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
		double reach = RealmEffectsD.lunge(player, LUNGE);
		hit(player, victims(player, reach, e -> {
			Vec3 to = e.position().subtract(player.position());
			double along = to.dot(way);
			return along > -0.5 && along < reach + e.getBbWidth() / 2 && Math.abs(to.x * way.z - to.z * way.x) < 0.9 + e.getBbWidth() / 2 && Math.abs(to.y) < 3;
		}), WeaponKind.SPEAR.heavy, 0.5);
		player.setDeltaMovement(way.x * 1.3, Math.max(0.1, player.getDeltaMovement().y), way.z * 1.3);
		RealmEffectsB.lunge(player);
		player.hurtMarked = true;
		ServerLevel level = player.level();
		for (int i = 1; i <= 10; i++) {
			Vec3 at = player.position().add(way.scale(i * reach / 10));
			level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 1.1, at.z, 2, 0.05, 0.05, 0.05, 0.02);
		}
		level.playSound(null, player, SoundEvents.SPEAR_ATTACK.value(), SoundSource.PLAYERS, 1, 0.7F);
	}

	private static void pierce(ServerPlayer player) {
		shoot(player, 0, WeaponKind.BOW.heavy, true, true);
	}

	/** Arrows side by side for one, {@code spread} degrees apart. */
	public static boolean volley(ServerPlayer player, int count, double spread) {
		boolean any = false;
		for (int i = 0; i < count; i++) {
			// The last one is paid, otherwise a single arrow would not be enough for all.
			any |= shoot(player, (i - (count - 1) / 2.0) * spread, 1, false, i == count - 1);
		}
		return any;
	}

	private static boolean shoot(ServerPlayer player, double turn, double factor, boolean heavy, boolean pays) {
		ItemStack bow = player.getMainHandItem();
		ItemStack ammunition = player.getProjectile(bow);
		if (ammunition.isEmpty()) {
			return false;
		}
		ServerLevel level = player.level();
		ArrowItem item = ammunition.getItem() instanceof ArrowItem arrow ? arrow : (ArrowItem) Items.ARROW;
		AbstractArrow arrow = item.createArrow(level, ammunition, player, bow);
		arrow.shootFromRotation(player, player.getXRot(), player.getYRot() + (float) turn, 0, 3.4F, 0.2F);
		arrow.setBaseDamage(2 * 3 / 3.4 * factor);
		RealmEffectsA.shot(player, bow, arrow);
		if (heavy) {
			((AbstractArrowAccessor) arrow).crystalbound$setPierceLevel((byte) 4);
			arrow.setAttached(ModAttachments.HEAVY_ARROW, true);
		}
		if (player.hasInfiniteMaterials() || !pays) {
			arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
		} else {
			ammunition.shrink(1);
		}
		level.addFreshEntity(arrow);
		if (pays) {
			bow.hurtAndBreak(2, player, InteractionHand.MAIN_HAND.asEquipmentSlot());
		}
		level.playSound(null, player, SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1, 0.7F);
		return true;
	}
}
