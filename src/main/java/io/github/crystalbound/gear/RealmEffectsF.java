package io.github.crystalbound.gear;

import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.skill.Abilities;
import io.github.crystalbound.skill.Movement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Effects of the gear from Twilight Reach, Frostglass Spires and Soulwillow Valley. Mostly only the server asks here. */
public final class RealmEffectsF {
	private static final int FREE = 100;
	private static final int STILL = 40;
	private static final int ICE_REST = 160;
	private static final int GHOST = 160;
	private static final int GHOSTS = 3;
	private static final int MOURNING = 120;
	private static final double SHADOW = 3;
	private static final double FRIENDS = 8;

	private static final class State {
		private int blinked = -1000;
		private Vec3 place = Vec3.ZERO;
		private int still;
		private boolean ice;
		private int broke = -1000;
		private int won = -1000;
		private final List<Ghost> ghosts = new ArrayList<>();
	}

	/** A soul in the shape of a small cloud. No entity, so that nothing of it is left when the world closes. */
	private static final class Ghost {
		private Vec3 at;
		private final double height;
		private final int from;
		private int struck;

		private Ghost(Vec3 at, double height, int now) {
			this.at = at;
			this.height = height;
			from = now;
			struck = now;
		}
	}

	private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

	private RealmEffectsF() {
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
	}

	/** Every tick. */
	static void tick(ServerPlayer player) {
		State state = state(player);
		if (slips(player)) {
			for (LivingEntity enemy : Abilities.around(player, player.position().add(0, 1, 0), 2)) {
				if (!Combat.isBoss(enemy) && enemy.getBoundingBox().intersects(player.getBoundingBox().inflate(0.4))) {
					enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2), player);
					burst(player, enemy.getBoundingBox().getCenter(), ParticleTypes.PORTAL, 12, 0.3);
				}
			}
		}
		ice(player, state);
		state.ghosts.removeIf(ghost -> player.tickCount - ghost.from > GHOST || ghost.at.distanceTo(player.position()) > 40);
		state.ghosts.forEach(ghost -> haunt(player, ghost));
	}

	private static void ice(ServerPlayer player, State state) {
		if (!Gear.fullSet(player).equals("frostglass")) {
			state.ice = false;
			state.still = 0;
			return;
		}
		state.still = player.position().distanceToSqr(state.place) < 1e-4 ? state.still + 1 : 0;
		state.place = player.position();
		if (!state.ice && state.still >= STILL && player.tickCount - state.broke >= ICE_REST) {
			state.ice = true;
			player.level().playSound(null, player, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1, 1.6F);
		}
		if (state.ice && player.tickCount % 4 == 0) {
			double angle = player.tickCount * 0.25;
			for (int i = 0; i < 3; i++) {
				burst(player, player.position().add(Math.cos(angle + i * 2.1) * 0.9, 1 + Math.sin(angle * 0.7 + i), Math.sin(angle + i * 2.1) * 0.9), ParticleTypes.SNOWFLAKE, 1, 0);
			}
		}
	}

	private static void haunt(ServerPlayer player, Ghost ghost) {
		Abilities.around(player, ghost.at.add(0, 1, 0), 10).stream().filter(e -> e instanceof Enemy).min(Comparator.comparingDouble(e -> e.distanceToSqr(ghost.at))).ifPresent(enemy -> {
			Vec3 way = enemy.position().subtract(ghost.at);
			if (way.length() > 1.3 + enemy.getBbWidth() / 2) {
				ghost.at = ghost.at.add(way.normalize().scale(0.35));
			} else if (player.tickCount - ghost.struck >= 20) {
				ghost.struck = player.tickCount;
				Combat.fighter(player).ghost = true;
				Abilities.hurt(player, enemy, Element.NEUTRAL, 0.35, 6);
				Combat.fighter(player).ghost = false;
				burst(player, enemy.getBoundingBox().getCenter(), ParticleTypes.SOUL, 6, 0.3);
				player.level().playSound(null, enemy, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5F, 1.2F);
			}
		});
		if (player.tickCount % 2 == 0) {
			double sway = Math.sin((player.tickCount - ghost.from) * 0.2) * 0.15;
			player.level().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, ghost.at.x + sway, ghost.at.y + 0.3 + ghost.height * 0.45, ghost.at.z, 5, 0.2, ghost.height * 0.25, 0.2, 0.005);
			player.level().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, ghost.at.x + sway, ghost.at.y + 0.3 + ghost.height, ghost.at.z, 3, 0.12, 0.1, 0.12, 0.002);
		}
	}

	/** Whether nothing stands in the way of a dodge. Asked on both sides. */
	public static boolean slips(Player player) {
		int dodged = player.tickCount - Combat.fighter(player).dodgedAt;
		return dodged >= 0 && dodged <= Movement.DODGE_TICKS && Gear.fullSet(player).equals("twilight");
	}

	/** Focus a skill costs right now. */
	public static int cost(ServerPlayer player, Skill skill) {
		return skill != Skill.BLINK && player.tickCount - state(player).blinked < FREE && Accessories.wears(player, "twilight_thread") ? 0 : RealmEffectsB.focus(player, skill.focus);
	}

	/** After a skill was used and paid. */
	public static void used(ServerPlayer player, Skill skill) {
		state(player).blinked = skill == Skill.BLINK ? player.tickCount : -1000;
	}

	/** After an arrow has hit a block. */
	public static void landed(AbstractArrow arrow, Vec3 at) {
		if (!(arrow.getOwner() instanceof ServerPlayer player) || player.level() != arrow.level() || !Gear.is(arrow.getWeaponItem(), "duskbow")) {
			return;
		}
		Abilities.around(player, at, SHADOW).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).ifPresent(enemy -> {
			for (double t = 0; t <= 1; t += 0.1) {
				burst(player, at.lerp(enemy.position(), t).add(0, 0.15, 0), ParticleTypes.SQUID_INK, 1, 0.05);
			}
			Abilities.hurt(player, enemy, Combat.element(player), 0.8, 10);
			player.level().playSound(null, enemy, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8F, 0.6F);
		});
	}

	/** Element of the next bolt from a staff. */
	static Element bolt(ServerPlayer player, Element usual) {
		return !Gear.is(player.getMainHandItem(), "sunset_staff") ? usual : player.level().isDarkOutside() ? Element.NEUTRAL : Element.FIRE;
	}

	/** Damage of any hit of the player compared to usual. */
	static double factor(ServerPlayer player) {
		ItemStack weapon = player.getMainHandItem();
		if (Gear.is(weapon, "sunset_staff") && player.level().isDarkOutside()) {
			return 1.2;
		}
		return player.isSprinting() && Gear.is(weapon, "hussar_sabre") ? 1.25 : 1;
	}

	/** After the heavy stab of a spear. */
	public static void lunged(ServerPlayer player) {
		if (!Gear.is(player.getMainHandItem(), "frostglass_spear")) {
			return;
		}
		Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
		Vec3 from = player.position();
		for (int i = 0; i < 7; i++) {
			Vec3 at = from.add(way.scale(2 + i * 1.3));
			double high = 1.2 + i * 0.25;
			RealmEffectsE.later(player, 3 + i * 2, () -> spike(player, at, high));
		}
	}

	private static void spike(ServerPlayer player, Vec3 at, double high) {
		for (double y = 0; y < high; y += 0.25) {
			burst(player, at.add(0, y, 0), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), 5, 0.3 * (1 - y / high));
		}
		burst(player, at.add(0, high, 0), ParticleTypes.SNOWFLAKE, 5, 0.15);
		player.level().playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.6F, 1.4F);
		for (LivingEntity enemy : Abilities.around(player, at.add(0, 0.8, 0), 1.3)) {
			if (Abilities.hurt(player, enemy, Element.WATER, 0.5, 8) && !Combat.isBoss(enemy)) {
				enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), player);
			}
		}
	}

	/** Damage a player takes compared to usual. The ice breaks with it. */
	public static double taken(ServerPlayer player, float damage) {
		State state = STATES.get(player);
		if (state == null || !state.ice || damage <= 0 || player.invulnerableTime > 10) {
			return 1;
		}
		state.ice = false;
		state.still = 0;
		state.broke = player.tickCount;
		burst(player, player.position().add(0, 1, 0), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), 50, 0.5);
		player.level().playSound(null, player, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1, 0.9F);
		return 0.5;
	}

	/** After somebody has lost their balance through a blow of the player. */
	static void broken(ServerPlayer player, Mob mob) {
		if (Accessories.wears(player, "royal_snowflake") && !Combat.isBoss(mob)) {
			Combat.stagger(mob, CombatMath.STAGGER_TICKS + 30);
			mob.setTicksFrozen(mob.getTicksRequiredToFreeze() + CombatMath.STAGGER_TICKS * 2);
			burst(player, mob.getBoundingBox().getCenter(), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLUE_ICE.defaultBlockState()), 40, 0.5);
			player.level().playSound(null, mob, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1, 0.7F);
		}
	}

	/** After a victory over this enemy. */
	public static void defeated(ServerPlayer player, LivingEntity victim) {
		State state = state(player);
		state.won = player.tickCount;
		if (Gear.is(player.getMainHandItem(), "ferry_staff")) {
			if (state.ghosts.size() >= GHOSTS) {
				state.ghosts.removeFirst();
			}
			state.ghosts.add(new Ghost(victim.position(), Math.min(2.6, victim.getBbHeight()), player.tickCount));
			player.level().playSound(null, victim, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 3, 0.7F);
		}
	}

	/** How much of any healing arrives compared to usual. */
	public static float healing(ServerPlayer player) {
		State state = STATES.get(player);
		return state != null && player.tickCount - state.won < MOURNING && Gear.fullSet(player).equals("soulwillow") ? 2 : 1;
	}

	/** Part of its health below which Execution works. */
	public static double weak(ServerPlayer player) {
		return 0.25 + 0.05 * Accessories.power(player, "spirit_bell");
	}

	static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, boolean melee) {
		if (melee || !Gear.is(weapon, "willowbow")) {
			return;
		}
		player.heal(player.getMaxHealth() * 0.01F);
		player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().minmax(victim.getBoundingBox()).inflate(FRIENDS), e -> e != player && e.isAlive()
				&& Math.min(e.distanceTo(player), e.distanceTo(victim)) < FRIENDS && (e instanceof ServerPlayer other && !other.isSpectator() || e instanceof OwnableEntity pet && pet.getOwner() == player)).forEach(friend -> {
			if (friend.getHealth() < friend.getMaxHealth()) {
				friend.heal(friend.getMaxHealth() * 0.05F);
				burst(player, friend.position().add(0, friend.getBbHeight() + 0.2, 0), ParticleTypes.HEART, 2, 0.3);
			}
		});
		burst(player, victim.getBoundingBox().getCenter(), ParticleTypes.SOUL, 5, 0.3);
	}
}
