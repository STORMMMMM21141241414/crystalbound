package io.github.crystalbound.gear;

import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.skill.Abilities;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.phys.Vec3;

/** Effects of the gear from Mirror Lakes, Aurora Shelf and Saffron Mesas. Only the server asks here. */
public final class RealmEffectsC {
	private static final int MIRROR_DELAY = 12;
	private static final int MIRROR_REST = 40;

	/** What has to be remembered about a player. */
	private static final class State {
		private final List<Echo> echoes = new ArrayList<>();
		private Element last;
		private int mirrored = -1000;
		private int projectiles;
		private int bolts;
	}

	private record Echo(LivingEntity victim, Element element, int time) {
	}

	private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

	private RealmEffectsC() {
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.05);
	}

	static void tick(ServerPlayer player) {
		State state = state(player);
		state.echoes.removeIf(echo -> {
			if (player.tickCount < echo.time) {
				return false;
			}
			LivingEntity victim = echo.victim;
			if (victim.isAlive() && victim.level() == player.level() && victim.distanceTo(player) < 12) {
				Vec3 at = victim.getBoundingBox().getCenter();
				Vec3 way = at.subtract(player.position()).multiply(1, 0, 1).normalize();
				for (int i = -4; i <= 4; i++) {
					burst(player, at.add(-way.z * i * 0.3, Math.abs(i) * -0.12 + 0.3, way.x * i * 0.3), ParticleTypes.END_ROD, 1, 0.02);
				}
				burst(player, at, ParticleTypes.SWEEP_ATTACK, 1, 0);
				player.level().playSound(null, victim, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1, 1.5F);
				Abilities.hurt(player, victim, echo.element, 0.5, 8);
			}
			return true;
		});
	}

	static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, Element element, boolean third, boolean heavy, boolean melee) {
		State state = state(player);
		Vec3 at = victim.getBoundingBox().getCenter();
		if (state.last != null && state.last != element && player.tickCount - state.mirrored >= MIRROR_REST && Accessories.wears(player, "hand_mirror")) {
			state.mirrored = player.tickCount;
			Combat.addFocus(player, 10);
			burst(player, player.position().add(0, 1.2, 0), ParticleTypes.END_ROD, 8, 0.4);
		}
		state.last = element;
		if (third && Gear.is(weapon, "mirrorblade")) {
			state.echoes.add(new Echo(victim, element, player.tickCount + MIRROR_DELAY));
		} else if (heavy && !melee && Gear.is(weapon, "prism_bow")) {
			Abilities.around(player, at, 8).stream().filter(e -> e != victim).sorted(Comparator.comparingDouble(victim::distanceToSqr)).limit(2).forEach(enemy -> {
				Vec3 way = enemy.getBoundingBox().getCenter().subtract(at);
				for (double t = 0; t < 1; t += 0.4 / Math.max(1, way.length())) {
					burst(player, at.add(way.scale(t)), ParticleTypes.END_ROD, 1, 0.02);
				}
				Abilities.hurt(player, enemy, element, 0.6, 10);
			});
			player.level().playSound(null, victim, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1, 1.7F);
		} else if (melee && Gear.is(weapon, "valkyr_lance")) {
			if (frozen(victim)) {
				shatter(player, victim, at);
			} else if (heavy) {
				victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), victim.getTicksRequiredToFreeze() + 160));
				if (!Combat.isBoss(victim)) {
					victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 3), player);
				}
				burst(player, at, ParticleTypes.SNOWFLAKE, 30, 0.4);
				player.level().playSound(null, victim, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1, 0.8F);
			}
		} else if (third && Gear.is(weapon, "dervish_sword")) {
			for (int i = 0; i < 36; i++) {
				double angle = i * Math.PI / 18;
				burst(player, player.position().add(Math.cos(angle) * 2.8, 1, Math.sin(angle) * 2.8), i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.WAX_ON, 1, 0.05);
			}
			player.level().playSound(null, player, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.7F);
			for (LivingEntity enemy : Abilities.around(player, player.position().add(0, 1, 0), 3.8)) {
				if (enemy != victim) {
					Abilities.hurt(player, enemy, element, 0.7, 10);
				}
			}
		}
	}

	private static boolean frozen(LivingEntity victim) {
		return victim.isFullyFrozen();
	}

	private static void shatter(ServerPlayer player, LivingEntity victim, Vec3 at) {
		victim.setTicksFrozen(0);
		victim.removeEffect(MobEffects.SLOWNESS);
		burst(player, at, ParticleTypes.SNOWFLAKE, 60, 0.7);
		burst(player, at, ParticleTypes.ITEM_SNOWBALL, 30, 0.4);
		player.level().playSound(null, victim, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.3F, 0.8F);
		for (LivingEntity enemy : Abilities.around(player, at, 3)) {
			Abilities.hurt(player, enemy, Element.WATER, 0.8, 15);
		}
	}

	/** Whether the bolts of this player change their element. */
	public static boolean shifts(ServerPlayer player) {
		return Gear.is(player.getMainHandItem(), "aurora_staff");
	}

	/** Damage to this enemy compared to usual. */
	static double factor(ServerPlayer player, LivingEntity victim) {
		return victim.getHealth() < victim.getMaxHealth() / 2 && Gear.is(player.getMainHandItem(), "vulture_bow") ? 1.2 : 1;
	}

	/** Damage a player takes compared to usual. */
	public static double taken(ServerPlayer player) {
		return Gear.fullSet(player).equals("saffron") ? 1 - 0.2 * (1 - Math.clamp(player.getHealth() / player.getMaxHealth(), 0, 1)) : 1;
	}

	/** Whether something that flies does nothing to this player. */
	static boolean ignores(ServerPlayer player, DamageSource source) {
		if (!(source.getDirectEntity() instanceof Projectile projectile) || player.invulnerableTime > 10) {
			return false;
		}
		String set = Gear.fullSet(player);
		if (set.equals("reflection") && ++state(player).projectiles % 10 == 0) {
			burst(player, projectile.position(), ParticleTypes.END_ROD, 12, 0.2);
			player.level().playSound(null, player, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.2F, 1.6F);
			return true;
		}
		if (set.equals("aurora") && projectile instanceof Bolt bolt && source.getEntity() instanceof LivingEntity shooter && ++state(player).bolts % 10 == 0) {
			bolt.sendBack(player, shooter);
			burst(player, projectile.position(), ParticleTypes.GLOW, 16, 0.3);
			player.level().playSound(null, player, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 1.2F);
			return true;
		}
		return false;
	}

	/** After a shield has caught a blow. */
	public static void blocked(ServerPlayer player, DamageSource source) {
		if (Gear.is(player.getUseItem(), "runeblock") && source.getEntity() instanceof LivingEntity enemy && !Combat.isBoss(enemy)) {
			enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), player);
			burst(player, enemy.position().add(0, 0.3, 0), ParticleTypes.SNOWFLAKE, 12, 0.4);
		}
	}

	/** How long the ice of a skill lasts. */
	public static int ice(ServerPlayer player, int ticks) {
		return Accessories.wears(player, "northern_tiara") ? ticks + 40 : ticks;
	}

	/** After somebody in a village has bought something. */
	public static void paid(ServerPlayer player, MerchantOffer offer) {
		if (!offer.getResult().is(Items.EMERALD) || !Accessories.wears(player, "gilded_coin")) {
			return;
		}
		double more = offer.getResult().getCount() * 0.15;
		// Small amounts would be rounded away, so the rest becomes a chance.
		int emeralds = (int) more + (player.getRandom().nextDouble() < more - (int) more ? 1 : 0);
		if (emeralds > 0) {
			player.getInventory().placeItemBackInInventory(new ItemStack(Items.EMERALD, emeralds));
		}
	}
}
