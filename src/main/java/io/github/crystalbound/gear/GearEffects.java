package io.github.crystalbound.gear;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.Progression;
import io.github.crystalbound.boss.Sporeling;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.nether.NetherGear;
import io.github.crystalbound.skill.Abilities;
import io.github.crystalbound.tier.TierEffects;
import io.github.crystalbound.trophy.TrophyEffects;
import java.util.Comparator;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What sets, weapons and accessories do. All of it runs on the server. */
public final class GearEffects {
	private static final double MAGNET = 8;

	private GearEffects() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(GearEffects::tick));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !survives(player, source));
	}

	private static void tick(ServerPlayer player) {
		if (player.tickCount % 10 == 0) {
			Accessories.tick(player);
			String set = Gear.fullSet(player);
			RealmEffects.tick(player, set);
			RealmEffectsB.tick(player, set);
			RealmEffectsD.tick(player, set);
			modify(player, "whisper", RealmEffects.onGrass(player) ? set : "", Attributes.MOVEMENT_SPEED, 0.05, Operation.ADD_MULTIPLIED_BASE);
			modify(player, "bloom_foil", Gear.is(player.getMainHandItem(), "bloom_foil") ? "bloom_foil" : "", Attributes.ATTACK_SPEED, 0.2, Operation.ADD_MULTIPLIED_BASE);
			reach(player);
			modify(player, "origami", set, Attributes.FALL_DAMAGE_MULTIPLIER, -0.3, Operation.ADD_MULTIPLIED_BASE);
			modify(player, "skybound", set, Attributes.FALL_DAMAGE_MULTIPLIER, -0.5, Operation.ADD_MULTIPLIED_BASE);
			modify(player, "upside", set, Attributes.FALL_DAMAGE_MULTIPLIER, -1, Operation.ADD_MULTIPLIED_TOTAL);
			modify(player, "bogmaw", set, Attributes.WATER_MOVEMENT_EFFICIENCY, 0.6, Operation.ADD_VALUE);
			modify(player, "bogmaw", set, Attributes.KNOCKBACK_RESISTANCE, 0.4, Operation.ADD_VALUE);
			modify(player, "stormlord", set, Attributes.MOVEMENT_SPEED, 0.1, Operation.ADD_MULTIPLIED_BASE);
			modify(player, "colossus", set, Attributes.MAX_HEALTH, 6, Operation.ADD_VALUE);
			modify(player, "colossus", set, Attributes.KNOCKBACK_RESISTANCE, 1, Operation.ADD_VALUE);
			if (player.getHealth() > player.getMaxHealth()) {
				player.setHealth(player.getMaxHealth());
			}
			if (set.equals("drowned_keep")) {
				player.setAirSupply(player.getMaxAirSupply());
			}
			if (set.equals("matron")) {
				player.removeEffect(MobEffects.POISON);
			}
		}
		NetherGear.tick(player);
		RealmEffectsA.tick(player);
		RealmEffectsB.always(player);
		RealmEffectsC.tick(player);
		RealmEffectsE.tick(player);
		RealmEffectsF.tick(player);
		RealmEffectsG.tick(player);
		RealmEffectsH.tick(player);
		if (player.getTicksFrozen() > 0 && Gear.fullSet(player).equals("moonsnow")) {
			player.setTicksFrozen(0);
		}
		if (player.tickCount % 5 == 0 && Accessories.wears(player, "sixth_eye")) {
			for (LivingEntity enemy : Abilities.around(player, player.position().add(0, 1, 0), 12)) {
				if (enemy instanceof Enemy) {
					Vec3 way = weakSide(enemy);
					Vec3 at = enemy.position().add(way.scale(enemy.getBbWidth() * 0.6 + 0.15));
					player.level().sendParticles(player, ParticleTypes.END_ROD, true, true, at.x, at.y + enemy.getBbHeight() * 0.55, at.z, 2, 0.05, 0.12, 0.05, 0.005);
				}
			}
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

	/** Where an enemy is soft. Changes every six seconds and is the same for everybody. */
	static Vec3 weakSide(LivingEntity enemy) {
		double angle = Math.floorMod(enemy.getId() * 97L + enemy.level().getGameTime() / 120 * 137, 360) * Math.PI / 180;
		return new Vec3(Math.cos(angle), 0, Math.sin(angle));
	}

	static void modify(ServerPlayer player, String wanted, String set, Holder<Attribute> attribute, double amount, Operation operation) {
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

	/** Ribbon Rapier: more reach for the hit that ends a combo. */
	static void reach(ServerPlayer player) {
		modify(player, "ribbon_rapier", Gear.is(player.getMainHandItem(), "ribbon_rapier") && Combat.finishesNext(player) ? "ribbon_rapier" : "", Attributes.ENTITY_INTERACTION_RANGE, 1.5, Operation.ADD_VALUE);
		String folded = !Gear.is(player.getMainHandItem(), "foldblade") ? "" : Combat.fighter(player).folded ? "fold_short" : "fold_long";
		modify(player, "fold_long", folded, Attributes.ENTITY_INTERACTION_RANGE, 1.5, Operation.ADD_VALUE);
		modify(player, "fold_short", folded, Attributes.ATTACK_SPEED, 0.25, Operation.ADD_MULTIPLIED_BASE);
	}

	/** Damage of any hit of the player compared to one without gear. */
	public static double factor(ServerPlayer player, LivingEntity victim) {
		double factor = switch (Gear.fullSet(player)) {
			case "sunfire" -> victim.isOnFire() ? 1.1 : 1;
			case "weaver" -> victim.hasEffect(MobEffects.SLOWNESS) ? 1.15 : 1;
			case "hollow" -> player.tickCount - Combat.fighter(player).dodgedAt <= 40 ? 1.35 : 1;
			default -> 1;
		};
		factor *= RealmEffectsB.factor(player, victim) * NetherGear.factor(player);
		if (player.getHealth() >= player.getMaxHealth()) {
			factor *= 1 + 0.05 * Accessories.power(player, "khans_tooth");
		}
		if (player.level().isDarkOutside() && Gear.is(player.getMainHandItem(), "crescent_saber")) {
			factor *= 1.1;
		}
		if (victim.hasEffect(MobEffects.SLOWNESS)) {
			factor *= 1 + 0.08 * Accessories.power(player, "moon_locket");
		}
		factor *= RealmEffectsC.factor(player, victim) * RealmEffectsD.factor(player, victim) * RealmEffectsE.factor(player, victim) * RealmEffectsF.factor(player) * RealmEffectsG.factor(player, victim) * RealmEffectsH.factor(player, victim);
		Vec3 way = player.position().subtract(victim.position()).multiply(1, 0, 1).normalize();
		factor *= TrophyEffects.factor(player, victim);
		return way.dot(weakSide(victim)) > 0.64 ? factor * (1 + 0.25 * Accessories.power(player, "sixth_eye")) : factor;
	}

	/** Before a player is hurt. Returns whether the hit does nothing. */
	public static boolean ignores(ServerPlayer player, DamageSource source, float damage) {
		if (RealmEffectsA.ignores(player, source) || NetherGear.ignores(player, source)) {
			return true;
		}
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
		if (RealmEffectsC.ignores(player, source) || RealmEffectsE.ignores(player, source) || RealmEffectsB.ignores(player, source, damage) || RealmEffectsG.ignores(player, source, damage)) {
			return true;
		}
		if (damage >= 2 && player.invulnerableTime <= 10 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && ready(player, "tiny_temple", 600)) {
			player.invulnerableTime = 20;
			burst(player, player.position().add(0, 1, 0), ParticleTypes.NAUTILUS, 40, 0.7);
			player.level().playSound(null, player, ModSounds.SHELL, SoundSource.PLAYERS, 1, 1.4F);
			return true;
		}
		return false;
	}

	/** Whether an accessory is worn and has rested long enough. Then it has to rest again. */
	public static boolean ready(ServerPlayer player, String relic, int ticks) {
		ItemStack stack = new ItemStack(ModItems.byName(relic));
		if (!Accessories.wears(player, relic) || player.getCooldowns().isOnCooldown(stack)) {
			return false;
		}
		player.getCooldowns().addCooldown(stack, ticks);
		return true;
	}

	/** Before a player dies. Returns whether they do not. */
	private static boolean survives(ServerPlayer player, DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !ready(player, "still_heart", 6000)) {
			return false;
		}
		player.setHealth(1);
		player.invulnerableTime = 40;
		burst(player, player.position().add(0, 1, 0), ParticleTypes.DAMAGE_INDICATOR, 20, 0.5);
		player.level().playSound(null, player, ModSounds.HEARTBEAT, SoundSource.PLAYERS, 2, 1);
		return true;
	}

	/** After a player was hurt by the body of a creature. */
	public static void bitten(ServerPlayer player, Mob mob) {
		RealmEffectsH.bitten(player, mob);
		if (Gear.fullSet(player).equals("ash_king")) {
			mob.igniteForSeconds(4);
		}
		if (Accessories.wears(player, "frozen_breath")) {
			freeze(player, mob, 2, 60);
		}
	}

	/** After a player was hurt by anybody. */
	public static void hurt(ServerPlayer player, DamageSource source) {
		NetherGear.hurt(player, source);
		if (source.getEntity() instanceof Enemy && player.isAlive() && ready(player, "spore_child", 400)) {
			Sporeling child = ModEntities.SPORELING.create(player.level(), EntitySpawnReason.MOB_SUMMONED);
			Vec3 at = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(1.5));
			child.snapTo(at.x, player.getY(), at.z, player.getYRot(), 0);
			child.protect(player);
			player.level().addFreshEntity(child);
			burst(player, at.add(0, 0.8, 0), ParticleTypes.WARPED_SPORE, 40, 0.4);
			player.level().playSound(null, child, ModSounds.SPORE_STRIKE, SoundSource.PLAYERS, 0.7F, 1.6F);
		}
	}

	private static void freeze(ServerPlayer player, LivingEntity enemy, int strength, int ticks) {
		if (!Combat.isBoss(enemy)) {
			enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, strength));
		}
		burst(player, enemy.getBoundingBox().getCenter(), ParticleTypes.SNOWFLAKE, 14, 0.35);
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.1);
	}

	/** What a weapon does to all others around the enemy that was hit. */
	private static void splash(ServerPlayer player, LivingEntity victim, double radius, Element element, double factor, int most, Consumer<LivingEntity> effect) {
		Abilities.around(player, victim.getBoundingBox().getCenter(), radius).stream().sorted(Comparator.comparingDouble(victim::distanceToSqr)).limit(most).forEach(enemy -> {
			effect.accept(enemy);
			if (enemy != victim) {
				Abilities.hurt(player, enemy, element, factor, 10);
			}
		});
	}

	// ---- shields ----

	/** After a shield has stopped damage in the usual way. */
	public static void blocked(ServerPlayer player, float stopped) {
		if (Gear.is(player.getUseItem(), "slag_bulwark")) {
			Fighter fighter = Combat.fighter(player);
			fighter.slag = Math.min(40, fighter.slag + stopped);
			burst(player, player.getEyePosition().add(player.getLookAngle().scale(0.8)), ParticleTypes.LAVA, 3, 0.2);
		}
	}

	/** After a block at the very last moment. */
	public static void parried(ServerPlayer player, DamageSource source) {
		RealmEffects.parried(player, source);
		RealmEffectsE.parried(player, source);
		RealmEffectsG.parried(player, source);
		TrophyEffects.parried(player, source);
		TierEffects.parried(player);
	}

	/** How near an enemy has to be to notice somebody, compared to usual. */
	public static double visibility(ServerPlayer player) {
		return (Gear.fullSet(player).equals("fenwalker") ? 0.6 : NetherGear.visibility(player)) * TrophyEffects.visibility(player);
	}

	/** Whether nothing pushes somebody back right now. */
	public static boolean rooted(ServerPlayer player) {
		return player.isBlocking() && Gear.is(player.getUseItem(), "keystone_shield");
	}

	/** What an effect becomes for this player before it starts. */
	public static MobEffectInstance effect(ServerPlayer player, MobEffectInstance effect) {
		return effect.is(MobEffects.POISON) && !effect.isInfiniteDuration() && Gear.fullSet(player).equals("hexbound")
				? new MobEffectInstance(effect.getEffect(), effect.getDuration() / 2, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()) : effect;
	}

	/** Whether a companion is too weak to attack this player on its own. */
	public static boolean frightens(ServerPlayer player, PalEntity pal) {
		return pal.getLastHurtByMob() != player && !pal.species().alpha() && Progression.get(player).level() - pal.palLevel() >= 5 && Accessories.wears(player, "hunt_horn");
	}

	/** How much essence a companion leaves compared to usual. */
	public static double essence(ServerPlayer player, PalEntity pal) {
		return pal.hasEffect(MobEffects.POISON) ? 1 + 0.5 * Accessories.power(player, "hex_charm") : 1;
	}

	/** Element of the next bolt from a staff. */
	public static Element bolt(ServerPlayer player, Element usual) {
		return Gear.is(player.getMainHandItem(), "brewstaff") ? Element.values()[player.getRandom().nextInt(Element.NEUTRAL.ordinal())] : RealmEffectsF.bolt(player, usual);
	}

	/** Whether the push of a sound does nothing. */
	public static boolean deaf(LivingEntity victim) {
		return victim instanceof ServerPlayer player && Gear.fullSet(player).equals("resonance");
	}

	/** Focus for a dodge at the very last moment. */
	public static int dodgeFocus(ServerPlayer player) {
		return (int) Math.round(5 * Accessories.power(player, "echo_bell"));
	}

	/** How fast somebody swims compared to usual. Asked on both sides. */
	public static float swimming(Player player) {
		return Gear.fullSet(player).equals("tidesong") ? 1.2F : 1;
	}

	/** Ticks somebody can dive longer. Asked on both sides. */
	public static int breath(Player player) {
		return (int) (600 * Accessories.power(player, "pearl_diadem"));
	}

	/** After somebody has lost their balance through a blow of the player. */
	public static void broken(ServerPlayer player, Mob mob) {
		RealmEffectsF.broken(player, mob);
		if (Gear.is(player.getMainHandItem(), "resonant_edge")) {
			Vec3 at = mob.getBoundingBox().getCenter();
			player.level().sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y, at.z, 1, 0, 0, 0, 0);
			player.level().playSound(null, mob, ModSounds.VESPERGONG_CALL, SoundSource.PLAYERS, 0.8F, 1.5F);
			for (LivingEntity enemy : Abilities.around(player, at, 5)) {
				if (enemy != mob && enemy instanceof Mob other && enemy instanceof Enemy && !Combat.isBoss(enemy)) {
					Combat.stagger(other, 40);
				}
			}
		}
	}

	public static int cooldown(ServerPlayer player, int ticks) {
		return player.level().isRainingAt(player.blockPosition().above()) && Gear.fullSet(player).equals("riverbound") ? ticks * 9 / 10 : RealmEffectsH.cooldown(player, ticks);
	}

	/** How hungry something makes compared to usual. */
	public static float hunger(ServerPlayer player) {
		return player.isSprinting() && Gear.fullSet(player).equals("steppe") ? 0.5F : 1;
	}

	/** How much of the usual health food gives back. */
	public static float meal(ServerPlayer player) {
		return (float) (1 + 0.2 * Accessories.power(player, "spring_prayer"));
	}

	public static int experience(ServerPlayer player, int amount) {
		if (!Accessories.wears(player, "wish_locket")) {
			return amount;
		}
		double more = amount * 0.05 * Accessories.power(player, "wish_locket");
		// Small amounts would be rounded away, so the rest becomes a chance.
		return amount + (int) more + (player.getRandom().nextDouble() < more - (int) more ? 1 : 0);
	}

	/** How much posture a block costs compared to one without gear. */
	public static double posture(ServerPlayer player) {
		String set = Gear.fullSet(player);
		return set.equals("drowned_keep") ? 0.67 : set.equals("antlerguard") ? 1 / 1.15 : RealmEffectsD.posture(set);
	}

	public static double recovery(ServerPlayer player) {
		return 1 + Accessories.power(player, "living_slag");
	}

	/** Whether the shield stops even what nothing else stops. */
	public static boolean blocksRed(ServerPlayer player) {
		Fighter fighter = Combat.fighter(player);
		if (!Gear.is(player.getUseItem(), "ivory_wall") || player.tickCount - fighter.ivory < 600) {
			return false;
		}
		fighter.ivory = player.tickCount;
		burst(player, player.getEyePosition().add(player.getLookAngle()), ParticleTypes.SNOWFLAKE, 60, 0.5);
		player.level().playSound(null, player, ModSounds.FROST_STRIKE, SoundSource.PLAYERS, 1, 1.2F);
		return true;
	}

	/** Before the posture of a player breaks. Returns whether a wave comes instead. */
	public static boolean holds(ServerPlayer player, ItemStack shield) {
		Fighter fighter = Combat.fighter(player);
		if (!Gear.is(shield, "temple_gate") || player.tickCount - fighter.temple < 1200) {
			return false;
		}
		fighter.temple = player.tickCount;
		wave(player, 6, 1.2);
		return true;
	}

	static void wave(ServerPlayer player, double radius, double factor) {
		ServerLevel level = player.level();
		for (int i = 0; i < 48; i++) {
			double angle = Math.PI * 2 * i / 48;
			for (double r = 1.5; r < radius; r += 1.5) {
				level.sendParticles(ParticleTypes.SPLASH, player.getX() + Math.cos(angle) * r, player.getY() + 0.3, player.getZ() + Math.sin(angle) * r, 3, 0.1, 0.3, 0.1, 0.1);
			}
		}
		level.playSound(null, player, ModSounds.TIDE_STRIKE, SoundSource.PLAYERS, 1, 1.2F);
		for (LivingEntity enemy : Abilities.around(player, player.position().add(0, 1, 0), radius)) {
			Abilities.hurt(player, enemy, Element.WATER, factor, 15);
			enemy.knockback(1.3, player.getX() - enemy.getX(), player.getZ() - enemy.getZ());
		}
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
		special(player, victim, weapon, third, heavy, melee);
		NetherGear.afterHit(player, victim, weapon, element, third, heavy, melee);
		RealmEffects.afterHit(player, victim, weapon, third, heavy, melee);
		RealmEffectsA.afterHit(player, victim, weapon, third, heavy, melee);
		RealmEffectsB.afterHit(player, victim, weapon, heavy, melee);
		RealmEffectsC.afterHit(player, victim, weapon, element, third, heavy, melee);
		RealmEffectsD.afterHit(player, victim, weapon, element, third, heavy, melee);
		RealmEffectsE.afterHit(player, victim, weapon, element, third, heavy, melee);
		RealmEffectsF.afterHit(player, victim, weapon, melee);
		RealmEffectsG.afterHit(player, victim, weapon, heavy, melee);
		RealmEffectsH.afterHit(player, victim, weapon, third, melee);
		TrophyEffects.afterHit(player, victim, weapon, element, third, heavy, melee);
		TierEffects.afterHit(player, victim, weapon, heavy, melee);
		if (third && Gear.is(weapon, "nightbolt")) {
			strike(player, victim, 0.5);
		}
	}

	/** After an enemy was defeated in any way. */
	public static void defeated(ServerPlayer player) {
		RealmEffectsB.defeated(player);
		RealmEffectsD.defeated(player);
		RealmEffectsE.defeated(player);
		if (Gear.fullSet(player).equals("matron")) {
			player.heal(4);
			burst(player, player.position().add(0, 1, 0), ParticleTypes.HAPPY_VILLAGER, 10, 0.4);
		}
	}

	private static void special(ServerPlayer player, LivingEntity victim, ItemStack weapon, boolean third, boolean heavy, boolean melee) {
		ServerLevel level = player.level();
		Vec3 at = victim.getBoundingBox().getCenter();
		String set = Gear.fullSet(player);
		if (set.equals("tusk") && (third || heavy)) {
			freeze(player, victim, 6, 30);
		}
		Fighter fighter = Combat.fighter(player);
		if (heavy && melee && fighter.slag > 0 && Gear.is(player.getOffhandItem(), "slag_bulwark")) {
			double stored = fighter.slag;
			fighter.slag = 0;
			victim.invulnerableTime = Math.min(victim.invulnerableTime, 10);
			fighter.spell = Element.FIRE;
			try {
				victim.hurtServer(level, player.damageSources().indirectMagic(player, player), (float) stored);
			} finally {
				fighter.spell = null;
			}
			victim.igniteForSeconds(4);
			burst(player, at, ParticleTypes.LAVA, 25, 0.4);
			level.playSound(null, victim, ModSounds.ASH_STRIKE, SoundSource.PLAYERS, 0.7F, 1.3F);
		}
		if (heavy && Gear.is(weapon, "echobow")) {
			burst(player, at, ParticleTypes.END_ROD, 40, 1.2);
			level.playSound(null, victim, ModSounds.VESPERGONG_CALL, SoundSource.PLAYERS, 0.8F, 1.3F);
			splash(player, victim, 5, Element.NEUTRAL, 0.6, 4, enemy -> { });
		} else if (heavy && Gear.is(weapon, "shardweaver")) {
			burst(player, at, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AMETHYST_BLOCK.defaultBlockState()), 60, 1);
			level.playSound(null, victim, ModSounds.WEB, SoundSource.PLAYERS, 0.8F, 1.2F);
			splash(player, victim, 4, Element.EARTH, 0.7, 6, enemy -> enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 3)));
		} else if (heavy && Gear.is(weapon, "sporecaller")) {
			burst(player, at, ParticleTypes.WARPED_SPORE, 80, 1.2);
			level.playSound(null, victim, ModSounds.SPORE_STRIKE, SoundSource.PLAYERS, 0.8F, 1.3F);
			splash(player, victim, 4, Element.PLANT, 0.6, 6, enemy -> enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1)));
		} else if (heavy && Gear.is(weapon, "hrimtusk")) {
			burst(player, at, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), 60, 0.8);
			level.playSound(null, victim, ModSounds.FROST_STRIKE, SoundSource.PLAYERS, 0.8F, 1.3F);
			splash(player, victim, 3.5, Element.WATER, 0.8, 6, enemy -> freeze(player, enemy, 3, 60));
		} else if (heavy && Gear.is(weapon, "gazebreaker")) {
			Vec3 way = at.subtract(player.getEyePosition()).normalize();
			for (double far = 0; far < 14; far += 0.5) {
				burst(player, at.add(way.scale(far)), ParticleTypes.REVERSE_PORTAL, 4, 0.1);
			}
			level.playSound(null, victim, ModSounds.VOID_STRIKE, SoundSource.PLAYERS, 0.7F, 1.6F);
			for (LivingEntity enemy : Abilities.around(player, at.add(way.scale(7)), 9)) {
				double along = enemy.getBoundingBox().getCenter().subtract(at).dot(way);
				if (enemy != victim && along > 0 && along < 14 && enemy.getBoundingBox().getCenter().subtract(at).subtract(way.scale(along)).length() < 1.2 + enemy.getBbWidth() / 2) {
					Abilities.hurt(player, enemy, Element.NEUTRAL, 1.2, 15);
				}
			}
		} else if (third && Gear.is(weapon, "crownbrand")) {
			burst(player, at, ParticleTypes.LAVA, 20, 0.5);
			level.playSound(null, victim, ModSounds.ASH_STRIKE, SoundSource.PLAYERS, 0.6F, 1.5F);
			splash(player, victim, 3.5, Element.FIRE, 0.6, 5, enemy -> enemy.igniteForSeconds(4));
		} else if (third && Gear.is(weapon, "keeptide")) {
			wave(player, 4.5, 0.5);
		} else if (third && Gear.is(weapon, "bonepillar")) {
			Vec3 way = victim.position().subtract(player.position()).multiply(1, 0, 1).normalize();
			for (int i = 0; i < 8; i++) {
				burst(player, victim.position().add(way.scale(i * 0.7)).add(0, 0.3, 0), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), 12, 0.3);
			}
			level.playSound(null, victim, ModSounds.BONE_STRIKE, SoundSource.PLAYERS, 0.7F, 1.4F);
			for (LivingEntity enemy : Abilities.around(player, victim.position().add(way.scale(2.5)).add(0, 0.5, 0), 3)) {
				if (enemy != victim) {
					Abilities.hurt(player, enemy, Element.EARTH, 0.7, 15);
				}
				if (!Combat.isBoss(enemy)) {
					enemy.setDeltaMovement(enemy.getDeltaMovement().multiply(0.4, 0, 0.4).add(0, 0.55, 0));
					enemy.needsSync = true;
				}
			}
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
		if (Accessories.wears(player, "silent_chime")) {
			Combat.hide(player, 60);
		}
		RealmEffects.dodged(player);
		RealmEffectsA.dodged(player);
		RealmEffectsH.dodged(player);
		TierEffects.dodged(player);
		if (Gear.fullSet(player).equals("shriek")) {
			burst(player, player.position().add(0, 1, 0), ParticleTypes.END_ROD, 30, 1);
			player.level().playSound(null, player, ModSounds.VESPERGONG_CALL, SoundSource.PLAYERS, 0.6F, 1.6F);
			for (LivingEntity enemy : Abilities.around(player, player.position().add(0, 1, 0), 4)) {
				Abilities.hurt(player, enemy, Element.NEUTRAL, 0.3, 10);
				enemy.knockback(0.9, player.getX() - enemy.getX(), player.getZ() - enemy.getZ());
			}
		}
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
