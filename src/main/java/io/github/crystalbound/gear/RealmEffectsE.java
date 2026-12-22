package io.github.crystalbound.gear;

import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.skill.Abilities;
import io.github.crystalbound.skill.Skills;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Effects of the gear from Sunken Library, Ember Orchard and Bloodrose Thicket. Only the server asks here. */
public final class RealmEffectsE {
	private static final int TOME_REST = 120;
	private static final int THORNS = 60;
	private static final int PATCHES = 3;

	private static final class State {
		private final List<Later> later = new ArrayList<>();
		private final List<Thorns> thorns = new ArrayList<>();
		private int echoed = -1000;
	}

	private record Later(int time, Runnable action) {
	}

	private record Thorns(Vec3 at, int from) {
	}

	private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

	private RealmEffectsE() {
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.05);
	}

	/** Every tick. */
	static void tick(ServerPlayer player) {
		State state = STATES.get(player);
		if (state == null) {
			return;
		}
		// An action may add another one.
		List<Later> due = state.later.stream().filter(l -> player.tickCount >= l.time).toList();
		state.later.removeAll(due);
		due.forEach(l -> l.action.run());
		state.thorns.removeIf(t -> player.tickCount - t.from > THORNS || t.at.distanceTo(player.position()) > 40);
		for (Thorns thorns : List.copyOf(state.thorns)) {
			if ((player.tickCount - thorns.from) % 15 == 5) {
				burst(player, thorns.at.add(0, 0.3, 0), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SWEET_BERRY_BUSH.defaultBlockState()), 30, 0.7);
				burst(player, thorns.at.add(0, 0.2, 0), ParticleTypes.CRIMSON_SPORE, 8, 0.7);
				for (LivingEntity enemy : Abilities.around(player, thorns.at.add(0, 0.5, 0), 1.8)) {
					Abilities.hurt(player, enemy, Element.PLANT, 0.12, 3);
					if (!Combat.isBoss(enemy)) {
						enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1), player);
					}
				}
			}
		}
	}

	private static void later(ServerPlayer player, int ticks, Runnable action) {
		state(player).later.add(new Later(player.tickCount + ticks, action));
	}

	static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, Element element, boolean third, boolean heavy, boolean melee) {
		if (Combat.bleeds(victim) && Accessories.wears(player, "rose_signet")) {
			Combat.addFocus(player, CombatMath.FOCUS_HIT);
		}
		if (!melee && Gear.is(weapon, "quillbow")) {
			later(player, 20, () -> explode(player, victim, element));
		} else if (!melee && Gear.is(weapon, "phoenix_bow")) {
			Vec3 from = victim.getBoundingBox().getCenter();
			later(player, 10, () -> comeBack(player, from));
		} else if (third && melee && Gear.is(weapon, "bloodrose_blade")) {
			Combat.bleed(player, victim);
		} else if (melee && Gear.is(weapon, "briar_spear")) {
			List<Thorns> thorns = state(player).thorns;
			thorns.add(new Thorns(victim.position(), player.tickCount));
			if (thorns.size() > PATCHES) {
				thorns.removeFirst();
			}
			player.level().playSound(null, victim, SoundEvents.SWEET_BERRY_BUSH_PLACE, SoundSource.PLAYERS, 1, 0.7F);
		}
	}

	private static void explode(ServerPlayer player, LivingEntity victim, Element element) {
		if (victim.isRemoved() || victim.level() != player.level()) {
			return;
		}
		Vec3 at = victim.getBoundingBox().getCenter();
		burst(player, at, ParticleTypes.EXPLOSION, 1, 0);
		burst(player, at, ParticleTypes.SQUID_INK, 24, 0.5);
		player.level().playSound(null, victim, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.5F, 1.7F);
		for (LivingEntity enemy : Abilities.around(player, at, 2.5)) {
			Abilities.hurt(player, enemy, element, 0.5, 12);
		}
	}

	/** From an enemy back into the hand of the player. */
	private static void comeBack(ServerPlayer player, Vec3 from) {
		Vec3 to = player.getBoundingBox().getCenter();
		Vec3 way = to.subtract(from);
		if (way.length() > 64) {
			return;
		}
		int steps = Math.max(1, (int) (way.length() / 0.5));
		Set<LivingEntity> burnt = new HashSet<>();
		for (int i = 0; i <= steps; i++) {
			Vec3 at = from.add(way.scale((double) i / steps));
			burst(player, at, ParticleTypes.FLAME, 3, 0.1);
			if (i % 2 == 0) {
				burnt.addAll(Abilities.around(player, at, 1.1));
			}
		}
		burnt.forEach(enemy -> {
			Abilities.hurt(player, enemy, Element.FIRE, 0.4, 8);
			enemy.igniteForSeconds(3);
		});
		player.level().playSound(null, player, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.6F, 1.6F);
	}

	/** After a charged bolt of a staff. */
	public static void charged(ServerPlayer player) {
		State state = state(player);
		if (player.tickCount - state.echoed >= TOME_REST && Gear.is(player.getMainHandItem(), "tome_staff") && Skills.echo(player, 0.5)) {
			state.echoed = player.tickCount;
			burst(player, player.getEyePosition(), ParticleTypes.ENCHANT, 40, 0.8);
			player.level().playSound(null, player, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.4F, 0.8F);
		}
	}

	static void defeated(ServerPlayer player) {
		if (Gear.is(player.getMainHandItem(), "harvest_sword")) {
			Skills.refresh(player);
			burst(player, player.position().add(0, 1, 0), ParticleTypes.FLAME, 14, 0.5);
		}
		if (Gear.fullSet(player).equals("bloodrose")) {
			player.heal(player.getMaxHealth() * 0.03F);
			burst(player, player.position().add(0, 1.2, 0), ParticleTypes.HEART, 2, 0.4);
		}
	}

	/** Damage of a skill compared to usual. */
	public static double skill(ServerPlayer player, Element element) {
		return (Gear.fullSet(player).equals("archivist") ? 1.1 : 1) * (element == Element.FIRE && Accessories.wears(player, "ember_seal") ? 1.12 : 1);
	}

	/** Damage to this enemy compared to usual. */
	static double factor(ServerPlayer player, LivingEntity victim) {
		return Combat.isBoss(victim) && Accessories.wears(player, "royal_seal") ? 1.05 : 1;
	}

	/** Whether this does nothing to the player. */
	static boolean ignores(ServerPlayer player, DamageSource source) {
		if (!source.is(DamageTypeTags.IS_FIRE) || !Gear.fullSet(player).equals("orchard")) {
			return false;
		}
		player.clearFire();
		return true;
	}

	/** How long wounds from this player bleed compared to usual. */
	public static int bleeding(ServerPlayer player) {
		return Gear.is(player.getMainHandItem(), "bloodrose_blade") ? 2 : 1;
	}

	/** After a shield has caught a blow, at the last moment or not. */
	public static void blocked(ServerPlayer player, DamageSource source) {
		if (source.getDirectEntity() instanceof Projectile && Gear.is(player.getUseItem(), "volume_shield")) {
			Combat.addFocus(player, 5);
			burst(player, player.getEyePosition().add(player.getLookAngle()), ParticleTypes.ENCHANT, 14, 0.4);
		}
	}

	static void parried(ServerPlayer player, DamageSource source) {
		blocked(player, source);
		if (Gear.is(player.getUseItem(), "rosewindow_shield")) {
			player.heal(player.getMaxHealth() * 0.03F);
			burst(player, player.getEyePosition().add(player.getLookAngle()), ParticleTypes.HEART, 2, 0.3);
		}
	}
}
