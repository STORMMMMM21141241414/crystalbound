package io.github.crystalbound.combat;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModComponents.Weapon;
import io.github.crystalbound.Progression;
import io.github.crystalbound.boss.DragonBoss;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.core.Role;
import io.github.crystalbound.core.ShieldKind;
import io.github.crystalbound.core.WeaponKind;
import io.github.crystalbound.entity.PalEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Combos, posture, focus and shields. Everything is decided on the server. */
public final class Combat {
	/** An arrow at full speed deals this much in Minecraft. */
	private static final double ARROW = 6;

	private Combat() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
			if (taken > 0) {
				afterHit(victim, source);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register(Combat::afterHit);
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Combat::tick));
		UseItemCallback.EVENT.register((player, level, hand) -> player.getItemInHand(hand).has(ModComponents.SHIELD) && !mayBlock(player, hand)
				? InteractionResult.FAIL : InteractionResult.PASS);
	}

	/** A shield needs a sword or spear in the other hand. */
	private static boolean mayBlock(Player player, InteractionHand hand) {
		Weapon weapon = player.getMainHandItem().get(ModComponents.WEAPON);
		return hand == InteractionHand.OFF_HAND && weapon != null && weapon.kind().allowsShield();
	}

	public static Fighter fighter(Player player) {
		return player.getAttachedOrCreate(ModAttachments.FIGHTER, Fighter::new);
	}

	// ---- damage ----

	/** Weapon a blow or shot of a player was made with, or null. */
	private static Weapon weapon(DamageSource source, Player player) {
		if (source.getDirectEntity() == player) {
			return player.getMainHandItem().get(ModComponents.WEAPON);
		}
		return switch (source.getDirectEntity()) {
			case Bolt bolt -> bolt.weapon();
			case AbstractArrow arrow when arrow.getWeaponItem() != null -> arrow.getWeaponItem().get(ModComponents.WEAPON);
			case null, default -> null;
		};
	}

	/** Changes damage before armour and shields. May be asked for hits that are then refused, so it only prepares. */
	public static float incoming(LivingEntity victim, DamageSource source, float damage) {
		if (victim instanceof ServerPlayer player) {
			return behindTower(player, source, damage);
		}
		if (!(source.getEntity() instanceof ServerPlayer player)) {
			return damage;
		}
		Fighter fighter = fighter(player);
		Weapon weapon = weapon(source, player);
		double result = damage;
		if (source.getDirectEntity() instanceof AbstractArrow && weapon != null) {
			result *= weapon.damage() / ARROW * (1 + Progression.get(player).bonus(PlayerStat.ATTACK));
		}
		boolean melee = source.getDirectEntity() == player;
		fighter.full = !melee || damage >= player.getAttributeValue(Attributes.ATTACK_DAMAGE) * CombatMath.FULL_HIT;
		if (melee && weapon != null && !fighter.heavy && fighter.full && finishes(player, fighter)) {
			result *= CombatMath.FINISHER;
		}
		if (weapon != null && victim instanceof PalEntity pal) {
			result *= weapon.element().multiplierAgainst(pal.species().element());
		}
		EnemyState state = victim.getAttached(ModAttachments.ENEMY);
		if (state != null && state.staggered > 0) {
			result *= CombatMath.STAGGERED;
		} else if (victim instanceof PalEntity pal && pal.guards(player.position()) && !heavy(source, fighter)) {
			result *= CombatMath.GUARDED;
		}
		return (float) result;
	}

	private static boolean finishes(Player player, Fighter fighter) {
		return fighter.combo == CombatMath.COMBO - 1 && player.tickCount - fighter.lastHit <= CombatMath.COMBO_TICKS;
	}

	private static boolean heavy(DamageSource source, Fighter fighter) {
		return fighter.heavy || source.getDirectEntity() instanceof Bolt bolt && bolt.charged()
				|| source.getDirectEntity() instanceof AbstractArrow arrow && arrow.hasAttached(ModAttachments.HEAVY_ARROW);
	}

	private static void afterHit(LivingEntity victim, DamageSource source) {
		if (!(source.getEntity() instanceof ServerPlayer player) || !(victim instanceof Mob)) {
			return;
		}
		Fighter fighter = fighter(player);
		Weapon weapon = weapon(source, player);
		boolean melee = source.getDirectEntity() == player;
		if (weapon == null || !fighter.full) {
			return;
		}
		WeaponKind kind = weapon.kind();
		boolean heavy = heavy(source, fighter);
		boolean finisher = melee && !heavy && finishes(player, fighter);
		if (!heavy && melee && fighter.lastHit != player.tickCount) {
			fighter.combo = finisher ? 0 : player.tickCount - fighter.lastHit <= CombatMath.COMBO_TICKS ? fighter.combo + 1 : 1;
		}
		if (fighter.lastHit != player.tickCount) {
			fighter.lastHit = player.tickCount;
			addFocus(player, CombatMath.FOCUS_HIT);
		}
		if (finisher) {
			ServerLevel level = player.level();
			level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 14, 0.3, 0.3, 0.3, 0.4);
			level.playSound(null, victim, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8F, 0.8F);
		}
		if (victim.isAlive()) {
			hurtPosture((Mob) victim, heavy ? kind.heavyPosture : finisher ? kind.posture * 2 : kind.posture);
		}
	}

	// ---- posture of enemies ----

	public static EnemyState enemy(Mob mob) {
		return mob.getAttachedOrCreate(ModAttachments.ENEMY, () -> new EnemyState(
				mob instanceof DragonBoss ? 600 : CombatMath.enemyPosture(mob instanceof PalEntity pal ? pal.species().role() : Role.CHARGER)));
	}

	public static boolean staggered(LivingEntity mob) {
		EnemyState state = mob.getAttached(ModAttachments.ENEMY);
		return state != null && state.staggered > 0;
	}

	public static void hurtPosture(Mob mob, double amount) {
		if (!(mob instanceof Enemy)) {
			return;
		}
		EnemyState state = enemy(mob);
		state.sinceHit = 0;
		if (state.staggered > 0) {
			return;
		}
		state.posture -= amount;
		if (state.posture <= 0) {
			stagger(mob, CombatMath.STAGGER_TICKS);
		} else {
			mob.setAttached(ModAttachments.POSTURE, state.shown());
		}
	}

	/** It can do nothing for a while and takes more damage. */
	public static void stagger(Mob mob, int ticks) {
		EnemyState state = enemy(mob);
		state.staggered = Math.max(state.staggered, ticks);
		state.posture = state.max;
		mob.setAttached(ModAttachments.POSTURE, state.shown());
		if (mob instanceof PalEntity pal) {
			pal.interrupt();
		}
		mob.level().playSound(null, mob, SoundEvents.SHIELD_BREAK.value(), SoundSource.HOSTILE, 0.8F, 0.7F);
	}

	/** Every tick before an enemy thinks. Returns whether it is unable to. */
	public static boolean tickEnemy(Mob mob) {
		EnemyState state = mob.getAttached(ModAttachments.ENEMY);
		if (state == null) {
			return false;
		}
		if (state.staggered > 0) {
			if (--state.staggered == 0) {
				mob.setAttached(ModAttachments.POSTURE, state.shown());
			} else if (state.staggered % 8 == 0) {
				((ServerLevel) mob.level()).sendParticles(ParticleTypes.CRIT, mob.getX(), mob.getBoundingBox().maxY + 0.3, mob.getZ(), 4, 0.3, 0.05, 0.3, 0.02);
			}
			// A dragon goes on, but it is hurt more.
			if (!(mob instanceof DragonBoss)) {
				mob.getNavigation().stop();
				mob.setJumping(false);
				mob.setXxa(0);
				mob.setYya(0);
				mob.setZza(0);
				return true;
			}
			return false;
		}
		if (++state.sinceHit > CombatMath.ENEMY_REST && state.posture < state.max) {
			state.posture = Math.min(state.max, state.posture + CombatMath.ENEMY_RECOVERY * state.max / 100);
			if (state.sinceHit % 5 == 0 || state.posture == state.max) {
				mob.setAttached(ModAttachments.POSTURE, state.shown());
			}
		}
		return false;
	}

	// ---- players ----

	public static int focus(Player player) {
		return player.getAttachedOrElse(ModAttachments.FOCUS, 0);
	}

	public static void addFocus(ServerPlayer player, int amount) {
		int next = Math.clamp(focus(player) + amount, 0, CombatMath.MAX_FOCUS);
		if (next != focus(player)) {
			player.setAttached(ModAttachments.FOCUS, next);
		}
	}

	private static void tick(ServerPlayer player) {
		Fighter fighter = fighter(player);
		ItemStack shield = player.isUsingItem() ? player.getUseItem() : ItemStack.EMPTY;
		boolean raised = shield.has(ModComponents.SHIELD);
		if (raised && !mayBlock(player, player.getUsedItemHand())) {
			player.stopUsingItem();
			raised = false;
		}
		if (raised != fighter.raised) {
			fighter.raised = raised;
			if (raised) {
				fighter.fresh = player.tickCount - fighter.loweredAt >= CombatMath.PERFECT_PAUSE;
				fighter.raisedAt = player.tickCount;
			} else {
				fighter.loweredAt = player.tickCount;
			}
		}
		if (fighter.posture < CombatMath.MAX_POSTURE && player.tickCount - fighter.lastBlock > CombatMath.GUARD_REST) {
			fighter.posture = Math.min(CombatMath.MAX_POSTURE, fighter.posture + CombatMath.GUARD_RECOVERY);
		}
		int shown = (int) Math.ceil(fighter.posture);
		if (shown != player.getAttachedOrElse(ModAttachments.GUARD, (int) CombatMath.MAX_POSTURE)) {
			player.setAttached(ModAttachments.GUARD, shown);
		}
	}

	/** Called with what the shield stops of a hit. Returns what it really stops. */
	public static float blocked(ServerPlayer player, DamageSource source, float damage, float blocked) {
		ShieldKind kind = player.getUseItem().get(ModComponents.SHIELD);
		if (blocked <= 0 || kind == null) {
			return blocked;
		}
		// Minecraft would ignore the hit anyway.
		if (player.invulnerableTime > 10 && damage <= 0) {
			return blocked;
		}
		Fighter fighter = fighter(player);
		if (!fighter.raised) {
			// Raised since the last tick.
			fighter.raised = true;
			fighter.fresh = player.tickCount - fighter.loweredAt >= CombatMath.PERFECT_PAUSE;
			fighter.raisedAt = player.tickCount;
		}
		ServerLevel level = player.level();
		if (fighter.fresh && player.tickCount - fighter.raisedAt <= kind.perfectTicks) {
			addFocus(player, CombatMath.FOCUS_PERFECT_BLOCK);
			Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(0.8));
			level.sendParticles(ParticleTypes.END_ROD, at.x, at.y - 0.3, at.z, 12, 0.25, 0.25, 0.25, 0.12);
			level.playSound(null, player, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35F, 1.9F);
			return damage;
		}
		payGuard(player, blocked * kind.posture);
		return blocked;
	}

	private static void payGuard(ServerPlayer player, double cost) {
		Fighter fighter = fighter(player);
		fighter.lastBlock = player.tickCount;
		fighter.posture -= cost;
		if (fighter.posture <= 0) {
			fighter.posture = CombatMath.MAX_POSTURE;
			ItemStack shield = player.getUseItem();
			player.stopUsingItem();
			player.getCooldowns().addCooldown(shield, CombatMath.GUARD_BREAK_TICKS);
			player.level().playSound(null, player, SoundEvents.SHIELD_BREAK.value(), SoundSource.PLAYERS, 1, 0.8F);
		}
	}

	/** Who stands right behind a raised tower shield is protected by it. */
	private static float behindTower(ServerPlayer player, DamageSource source, float damage) {
		Vec3 from = source.getSourcePosition();
		if (from == null || source.getEntity() == null) {
			return damage;
		}
		for (Player holder : player.level().players()) {
			if (holder != player && holder instanceof ServerPlayer shield && holder.isBlocking() && holder.getUseItem().get(ModComponents.SHIELD) == ShieldKind.TOWER
					&& holder.distanceToSqr(player) < 2.5 * 2.5
					&& CombatMath.inFront(holder.getYHeadRot(), from.x - holder.getX(), from.z - holder.getZ(), 90)
					&& CombatMath.inFront(holder.getYHeadRot() + 180, player.getX() - holder.getX(), player.getZ() - holder.getZ(), 60)) {
				double stopped = damage * ShieldKind.TOWER.blocked;
				if (player.invulnerableTime <= 10) {
					payGuard(shield, stopped * ShieldKind.TOWER.posture);
				}
				return (float) (damage - stopped);
			}
		}
		return damage;
	}
}
