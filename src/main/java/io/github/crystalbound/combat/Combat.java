package io.github.crystalbound.combat;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModComponents.Weapon;
import io.github.crystalbound.Progression;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossDamage;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.core.Role;
import io.github.crystalbound.core.ShieldKind;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.WeaponKind;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.forge.Reinforced;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsA;
import io.github.crystalbound.gear.RealmEffectsB;
import io.github.crystalbound.gear.RealmEffectsC;
import io.github.crystalbound.gear.RealmEffectsE;
import io.github.crystalbound.gear.RealmEffectsF;
import io.github.crystalbound.gear.RealmEffectsH;
import io.github.crystalbound.trophy.TrophyEffects;
import io.github.crystalbound.skill.Movement;
import io.github.crystalbound.skill.Skills;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
				if (victim instanceof ServerPlayer player) {
					fighter(player).lastTaken = taken;
				}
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
			return (float) (armor(player, source, behindTower(player, source, damage)) * RealmEffectsC.taken(player) * RealmEffectsF.taken(player, damage));
		}
		if (!(source.getEntity() instanceof ServerPlayer player)) {
			return damage;
		}
		RealmEffectsA.twins(victim, source);
		Fighter fighter = fighter(player);
		Weapon weapon = weapon(source, player);
		double result = damage;
		if (fighter.spell != null || source.getDirectEntity() instanceof Bolt spell && spell.spellElement() != null) {
			return (float) (damage * elementFactor(player, element(player, source), victim) * bonuses(player, fighter, victim, true));
		}
		if (source.getDirectEntity() instanceof AbstractArrow && weapon != null) {
			result *= weapon.damage() * Reinforced.damage(source.getDirectEntity().getWeaponItem()) / ARROW * (1 + Progression.get(player).bonus(PlayerStat.ATTACK));
		}
		boolean melee = source.getDirectEntity() == player;
		// What a boss withstands does not make a blow a hasty one.
		fighter.full = !melee || (victim instanceof Boss boss ? boss.swung() : damage) >= player.getAttributeValue(Attributes.ATTACK_DAMAGE) * CombatMath.FULL_HIT;
		if (melee && weapon != null && !fighter.heavy && fighter.full && finishes(player, fighter)) {
			result *= CombatMath.FINISHER;
		}
		if (weapon != null) {
			result *= elementFactor(player, element(player, source), victim);
			if (weapon.kind() == WeaponKind.BOW && !melee && Skills.has(player, Skill.WEAK_SPOT)
					&& source.getDirectEntity().getY() > victim.getY() + victim.getBbHeight() * 0.72) {
				result *= 1.4;
			}
		}
		return (float) (result * bonuses(player, fighter, victim, heavy(source, fighter)));
	}

	/** Element of a hit: of an ability, else of the weapon. */
	public static Element element(ServerPlayer player, DamageSource source) {
		Fighter fighter = fighter(player);
		if (fighter.spell != null) {
			return fighter.spell;
		}
		if (source.getDirectEntity() instanceof Bolt spell && spell.spellElement() != null) {
			return spell.spellElement();
		}
		Weapon weapon = weapon(source, player);
		return weapon == null ? Element.NEUTRAL : fighter.infusedUntil > player.tickCount ? fighter.infused : weapon.element();
	}

	private static double elementFactor(ServerPlayer player, Element element, LivingEntity victim) {
		if (victim instanceof Boss boss) {
			return boss.fight().elementFactor(element, Skills.has(player, Skill.OVERFLOW) ? 1.75 : Element.STRONG);
		}
		Element target = victim instanceof PalEntity pal ? pal.species().element() : Element.NEUTRAL;
		return element.beats(target) && Skills.has(player, Skill.OVERFLOW) ? 1.75 : element.multiplierAgainst(target);
	}

	/** What does not depend on the weapon. */
	private static double bonuses(ServerPlayer player, Fighter fighter, LivingEntity victim, boolean heavy) {
		double factor = GearEffects.factor(player, victim) * io.github.crystalbound.city.CityItems.sharpness(player, victim);
		if (player.tickCount - fighter.dodgedAt <= Movement.MOMENTUM_TICKS && Skills.has(player, Skill.MOMENTUM)) {
			factor *= 1.15;
		}
		EnemyState state = victim.getAttached(ModAttachments.ENEMY);
		if (state != null && state.marked > victim.tickCount) {
			factor *= 1.1;
		}
		if (state != null && state.staggered > 0) {
			factor *= CombatMath.STAGGERED;
			if (victim.getHealth() < victim.getMaxHealth() * RealmEffectsF.weak(player) && Skills.has(player, Skill.EXECUTION)) {
				factor *= 2;
			}
		} else if (victim instanceof PalEntity pal && pal.guards(player.position()) && !heavy) {
			factor *= CombatMath.GUARDED;
		}
		return factor;
	}

	public static boolean steadfast(ServerPlayer player) {
		int charged = player.tickCount - fighter(player).chargeStart;
		return charged >= 0 && charged < 200 && Skills.has(player, Skill.STEADFAST);
	}

	/** Whether the next hit ends the combo, if it comes in time. */
	public static boolean finishesNext(ServerPlayer player) {
		return finishes(player, fighter(player));
	}

	public static int comboLength(ServerPlayer player) {
		return Skills.has(player, Skill.LONG_COMBO) ? CombatMath.COMBO + 1 : CombatMath.COMBO;
	}

	public static double postureBonus(ServerPlayer player) {
		return Skills.has(player, Skill.BREAKER) ? 1.3 : 1;
	}

	public static boolean isBoss(LivingEntity entity) {
		return entity instanceof Boss;
	}

	/** Element of the weapon in the hand. */
	public static Element element(ServerPlayer player) {
		Fighter fighter = fighter(player);
		Weapon weapon = player.getMainHandItem().get(ModComponents.WEAPON);
		return fighter.infusedUntil > player.tickCount ? fighter.infused : weapon == null ? Element.NEUTRAL : weapon.element();
	}

	public static void mark(LivingEntity enemy, int ticks) {
		if (enemy instanceof Mob mob) {
			enemy(mob).marked = enemy.tickCount + ticks;
		}
	}

	public static boolean marked(LivingEntity enemy) {
		EnemyState state = enemy.getAttached(ModAttachments.ENEMY);
		return state != null && state.marked > enemy.tickCount;
	}

	/** It can do nothing for a while. Unlike {@link #stagger} it does not take more damage. */
	public static void hold(Mob mob, int ticks) {
		enemy(mob).held = Math.max(enemy(mob).held, ticks);
		if (mob instanceof PalEntity pal) {
			pal.interrupt();
		}
	}

	public static boolean held(LivingEntity mob) {
		EnemyState state = mob.getAttached(ModAttachments.ENEMY);
		return state != null && state.held > 0;
	}

	/** Whether a bubble may catch it. Then none can for a while. */
	public static boolean bubble(Mob mob, int rest) {
		EnemyState state = enemy(mob);
		if (state.bubble > mob.tickCount) {
			return false;
		}
		state.bubble = mob.tickCount + rest;
		return true;
	}

	/** Enemies lose the player for a while. */
	public static void hide(ServerPlayer player, int ticks) {
		fighter(player).hiddenUntil = player.tickCount + ticks;
		for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(40), m -> m.getTarget() == player && !isBoss(m))) {
			mob.setTarget(null);
			mob.setLastHurtByMob(null);
			mob.setLastHurtByPlayer((Player) null, 0);
		}
	}

	/** For a while an enemy cannot find anybody. */
	public static void blind(Mob mob, int ticks) {
		enemy(mob).blind = mob.tickCount + ticks;
		mob.setTarget(null);
		mob.setLastHurtByMob(null);
		mob.getNavigation().stop();
		if (mob instanceof PalEntity pal) {
			pal.interrupt();
		}
	}

	public static boolean blinded(LivingEntity mob) {
		EnemyState state = mob.getAttached(ModAttachments.ENEMY);
		return state != null && state.blind > mob.tickCount;
	}

	public static boolean hidden(LivingEntity target) {
		return target instanceof ServerPlayer player && player.hasAttached(ModAttachments.FIGHTER) && fighter(player).hiddenUntil > player.tickCount;
	}

	private static float armor(ServerPlayer player, DamageSource source, float damage) {
		Fighter fighter = fighter(player);
		double result = damage * RealmEffectsA.factor(player, source) * RealmEffectsB.ability(player, source);
		if (Skills.has(player, Skill.TOUGH_SKIN)) {
			result *= 0.92;
		}
		// Not for hits that are refused, because they come right after another.
		if (fighter.armor > 0 && player.invulnerableTime <= 10 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			double stopped = Math.min(fighter.armor, result);
			fighter.armor -= stopped;
			result -= stopped;
		}
		return (float) result;
	}

	private static boolean finishes(ServerPlayer player, Fighter fighter) {
		if (fighter.cleaving) {
			return fighter.finishing;
		}
		// The third is strong, and with Long Combo the fourth, too.
		return (fighter.combo == CombatMath.COMBO - 1 || fighter.combo == comboLength(player) - 1) && player.tickCount - fighter.lastHit <= CombatMath.COMBO_TICKS;
	}

	/** Whether this hit is a heavy or charged one. */
	public static boolean heavy(ServerPlayer player, DamageSource source) {
		return heavy(source, fighter(player));
	}

	private static boolean heavy(DamageSource source, Fighter fighter) {
		return fighter.heavy || source.getDirectEntity() instanceof Bolt bolt && bolt.charged()
				|| source.getDirectEntity() instanceof AbstractArrow arrow && arrow.hasAttached(ModAttachments.HEAVY_ARROW);
	}

	private static void afterHit(LivingEntity victim, DamageSource source) {
		if (victim instanceof ServerPlayer player) {
			hurtPlayer(player, source);
			return;
		}
		if (!(source.getEntity() instanceof ServerPlayer player) || !(victim instanceof Mob)) {
			return;
		}
		if (!victim.isAlive() && victim instanceof Enemy) {
			GearEffects.defeated(player);
			RealmEffectsF.defeated(player, victim);
			if (Skills.has(player, Skill.BLOOD_FOCUS)) {
				addFocus(player, 15);
			}
		}
		Fighter fighter = fighter(player);
		Weapon weapon = weapon(source, player);
		boolean melee = source.getDirectEntity() == player;
		if (source.getDirectEntity() instanceof Bolt bolt && bolt.spellElement() != null && victim.isAlive()) {
			hurtPosture((Mob) victim, 10 * postureBonus(player));
		}
		if (weapon == null || !fighter.full || fighter.spell != null) {
			return;
		}
		WeaponKind kind = weapon.kind();
		boolean heavy = heavy(source, fighter);
		boolean finisher = melee && !heavy && finishes(player, fighter);
		if (!fighter.cleaving) {
			fighter.finishing = finisher;
		}
		if (!heavy && melee && fighter.lastHit != player.tickCount) {
			fighter.combo = finisher && fighter.combo >= comboLength(player) - 1 ? 0 : player.tickCount - fighter.lastHit <= CombatMath.COMBO_TICKS ? fighter.combo + 1 : 1;
		}
		if (fighter.lastHit != player.tickCount) {
			fighter.lastHit = player.tickCount;
			addFocus(player, CombatMath.FOCUS_HIT);
		}
		// Not for those the blow reaches besides the first.
		if (melee && !heavy && !fighter.cleaving) {
			cleave(player, fighter, victim);
		}
		if (!fighter.cleaving) {
			ItemStack used = melee || source.getDirectEntity() instanceof Bolt ? player.getMainHandItem() : source.getDirectEntity().getWeaponItem();
			// What the gear does to others must not end or start a combo.
			GearEffects.afterHit(player, victim, used, element(player), finisher, heavy, melee);
		}
		if (finisher) {
			if (Skills.has(player, Skill.BLEED)) {
				Bleeding.start(player, victim);
			}
			ServerLevel level = player.level();
			level.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 14, 0.3, 0.3, 0.3, 0.4);
			level.playSound(null, victim, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8F, 0.8F);
		}
		if (victim.isAlive()) {
			boolean stood = enemy((Mob) victim).staggered <= 0;
			hurtPosture((Mob) victim, (heavy ? kind.heavyPosture : finisher ? kind.posture * 2 : kind.posture) * postureBonus(player));
			if (stood && enemy((Mob) victim).staggered > 0) {
				GearEffects.broken(player, (Mob) victim);
			}
		}
	}

	/** Up to two others beside the one that was hit. */
	private static void cleave(ServerPlayer player, Fighter fighter, LivingEntity first) {
		if (!Skills.has(player, Skill.CLEAVE)) {
			return;
		}
		fighter.cleaving = true;
		try {
			Heavy.victims(player, first.position(), 3, e -> e != first && e.distanceTo(player) < 4.5
							&& CombatMath.inFront(player.getYRot(), e.getX() - player.getX(), e.getZ() - player.getZ(), 80)).stream().limit(2)
					.forEach(e -> e.hurtServer(player.level(), player.damageSources().playerAttack(player), (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE)));
		} finally {
			fighter.cleaving = false;
		}
	}

	private static void hurtPlayer(ServerPlayer player, DamageSource source) {
		GearEffects.hurt(player, source);
		if (source.getDirectEntity() instanceof Mob mob && mob == source.getEntity() && !source.is(DamageTypes.THORNS)) {
			GearEffects.bitten(player, mob);
		}
		// Only blows and bites, and not those that were thorns themselves.
		if (source.getDirectEntity() instanceof Mob mob && mob == source.getEntity() && Skills.has(player, Skill.THORNS)) {
			mob.hurtServer(player.level(), player.damageSources().thorns(player), (float) (fighter(player).lastTaken * 0.2));
		}
	}

	// ---- posture of enemies ----

	public static EnemyState enemy(Mob mob) {
		return mob.getAttachedOrCreate(ModAttachments.ENEMY, () -> new EnemyState(
				mob instanceof Boss boss ? 100 + 10 * boss.bossKind().level : CombatMath.enemyPosture(mob instanceof PalEntity pal ? pal.species().role() : Role.CHARGER)));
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

	public static boolean bleeds(LivingEntity victim) {
		EnemyState state = victim.getAttached(ModAttachments.ENEMY);
		return state != null && state.bleeding > 0;
	}

	/** A wound that goes on hurting for four seconds. */
	public static void bleed(ServerPlayer player, LivingEntity victim) {
		Bleeding.start(player, victim);
	}

	/** It can do nothing for a while and takes more damage. */
	public static void stagger(Mob mob, int ticks) {
		EnemyState state = enemy(mob);
		state.staggered = Math.max(state.staggered, ticks + RealmEffectsB.longer(mob));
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
		Bleeding.tick(mob, state);
		if (state.staggered > 0) {
			if (--state.staggered == 0) {
				mob.setAttached(ModAttachments.POSTURE, state.shown());
			} else if (state.staggered % 8 == 0) {
				((ServerLevel) mob.level()).sendParticles(ParticleTypes.CRIT, mob.getX(), mob.getBoundingBox().maxY + 0.3, mob.getZ(), 4, 0.3, 0.05, 0.3, 0.02);
			}
			// A boss goes on, but it is hurt more.
			if (!(mob instanceof Boss)) {
				stop(mob);
				return true;
			}
			return false;
		}
		if (state.held > 0) {
			RealmEffectsB.holding(mob, --state.held);
			stop(mob);
			return true;
		}
		if (++state.sinceHit > CombatMath.ENEMY_REST && state.posture < state.max) {
			state.posture = Math.min(state.max, state.posture + CombatMath.ENEMY_RECOVERY * state.max / 100);
			if (state.sinceHit % 5 == 0 || state.posture == state.max) {
				mob.setAttached(ModAttachments.POSTURE, state.shown());
			}
		}
		return false;
	}

	private static void stop(Mob mob) {
		mob.getNavigation().stop();
		mob.setJumping(false);
		mob.setXxa(0);
		mob.setYya(0);
		mob.setZza(0);
	}

	// ---- players ----

	public static int focus(Player player) {
		return player.getAttachedOrElse(ModAttachments.FOCUS, 0);
	}

	public static void addFocus(ServerPlayer player, int amount) {
		int next = Math.clamp(focus(player) + amount, 0, RealmEffectsH.mostFocus(player));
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
			if (raised) {
				raise(player, fighter, shield);
			} else {
				fighter.raised = false;
				fighter.loweredAt = player.tickCount;
			}
		}
		// The moment for a parry is over, the arm goes down.
		if (raised && shield.get(ModComponents.SHIELD) == ShieldKind.BUCKLER && player.tickCount - fighter.raisedAt > ShieldKind.BUCKLER.perfectTicks) {
			player.stopUsingItem();
		}
		if (fighter.posture < CombatMath.MAX_POSTURE && player.tickCount - fighter.lastBlock > CombatMath.GUARD_REST) {
			fighter.posture = Math.min(CombatMath.MAX_POSTURE, fighter.posture + CombatMath.GUARD_RECOVERY * GearEffects.recovery(player));
		}
		int shown = (int) Math.ceil(fighter.posture);
		if (shown != player.getAttachedOrElse(ModAttachments.GUARD, (int) CombatMath.MAX_POSTURE)) {
			player.setAttached(ModAttachments.GUARD, shown);
		}
	}

	private static void raise(ServerPlayer player, Fighter fighter, ItemStack shield) {
		fighter.raised = true;
		fighter.fresh = player.tickCount - fighter.loweredAt >= CombatMath.PERFECT_PAUSE;
		fighter.raisedAt = player.tickCount;
		if (shield.get(ModComponents.SHIELD) == ShieldKind.BUCKLER) {
			// Each try counts, so nobody can parry by clicking all the time.
			fighter.fresh = true;
			player.getCooldowns().addCooldown(shield, ShieldKind.BUCKLER.perfectTicks + CombatMath.PARRY_PAUSE);
		}
	}

	/** Called with what the shield stops of a hit. Returns what it really stops. */
	public static float blocked(ServerPlayer player, DamageSource source, float damage, float blocked) {
		ShieldKind kind = player.getUseItem().get(ModComponents.SHIELD);
		if (blocked <= 0 || kind == null) {
			return blocked;
		}
		// Red marks go through every shield.
		if (source instanceof BossDamage boss && boss.unblockable() && !GearEffects.blocksRed(player)) {
			return 0;
		}
		// Minecraft would ignore the hit anyway.
		if (player.invulnerableTime > 10 && damage <= 0) {
			return blocked;
		}
		Fighter fighter = fighter(player);
		if (!fighter.raised) {
			// Raised since the last tick.
			raise(player, fighter, player.getUseItem());
		}
		ServerLevel level = player.level();
		if (fighter.fresh && player.tickCount - fighter.raisedAt <= kind.perfectTicks) {
			addFocus(player, CombatMath.FOCUS_PERFECT_BLOCK);
			GearEffects.parried(player, source);
			if (source instanceof BossDamage && source.getEntity() instanceof Boss boss) {
				boss.fight().parried(player);
			}
			if (kind == ShieldKind.BUCKLER) {
				player.getCooldowns().addCooldown(player.getUseItem(), kind.perfectTicks + CombatMath.PARRY_AGAIN);
			}
			Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(0.8));
			level.sendParticles(ParticleTypes.END_ROD, at.x, at.y - 0.3, at.z, 12, 0.25, 0.25, 0.25, 0.12);
			level.playSound(null, player, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35F, 1.9F);
			if (source.getDirectEntity() instanceof Mob mob && Skills.has(player, Skill.PARRY)) {
				if (isBoss(mob)) {
					hurtPosture(mob, 60);
				} else {
					stagger(mob, CombatMath.STAGGER_TICKS);
				}
			}
			return damage;
		}
		if (kind == ShieldKind.BUCKLER) {
			return 0;
		}
		GearEffects.blocked(player, blocked);
		RealmEffectsC.blocked(player, source);
		TrophyEffects.blocked(player, source);
		RealmEffectsE.blocked(player, source);
		payGuard(player, blocked * kind.posture * Reinforced.posture(player.getUseItem()));
		return blocked;
	}

	private static void payGuard(ServerPlayer player, double cost) {
		Fighter fighter = fighter(player);
		fighter.lastBlock = player.tickCount;
		fighter.posture -= cost * GearEffects.posture(player);
		if (fighter.posture <= 0) {
			fighter.posture = CombatMath.MAX_POSTURE;
			ItemStack shield = player.getUseItem();
			if (GearEffects.holds(player, shield)) {
				return;
			}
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
					&& holder.distanceToSqr(player) < Math.pow(RealmEffectsB.shelter(holder), 2)
					&& CombatMath.inFront(holder.getYHeadRot(), from.x - holder.getX(), from.z - holder.getZ(), 90)
					&& CombatMath.inFront(holder.getYHeadRot() + 180, player.getX() - holder.getX(), player.getZ() - holder.getZ(), RealmEffectsB.shelterAngle(holder))) {
				double stopped = damage * ShieldKind.TOWER.blocked;
				if (player.invulnerableTime <= 10) {
					payGuard(shield, stopped * ShieldKind.TOWER.posture * Reinforced.posture(shield.getUseItem()));
				}
				return (float) (damage - stopped);
			}
		}
		return damage;
	}
}
