package io.github.crystalbound.gear;

import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.skill.Abilities;
import io.github.crystalbound.skill.Zones;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Effects of the gear from Clockwork Caves, Serpent Mangroves, Silent Deep, Worldroot and Tempest Crown. */
public final class RealmEffectsH {
	private static final int DRAWN = 60;
	private static final int FRESH = 200;
	private static final int STACKS = 5;
	private static final int POISON = 100;
	private static final int MUTE = 60;
	private static final int PETRIFIED = 40;

	private static final class State {
		private int hits;
		private boolean drawn;
		private int sprinted = -1000;
		private final Map<LivingEntity, Integer> known = new WeakHashMap<>();
		private final Map<LivingEntity, Integer> stared = new WeakHashMap<>();
		private final Map<LivingEntity, Poison> poisoned = new HashMap<>();
		private final Map<LivingEntity, Integer> rammed = new WeakHashMap<>();
	}

	private static final class Poison {
		private int stacks;
		private int until;
	}

	private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();
	/** Until when somebody cannot use an ability, in ticks of its own. */
	private static final Map<LivingEntity, Integer> MUTED = new WeakHashMap<>();

	private RealmEffectsH() {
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
		if (player.tickCount % 10 == 0) {
			GearEffects.modify(player, "clockwork", Gear.fullSet(player), Attributes.BLOCK_BREAK_SPEED, 0.2, Operation.ADD_MULTIPLIED_BASE);
		}
		if (player.tickCount % 40 == 0 && player.getHealth() < player.getMaxHealth() && player.isAlive() && player.level().isBrightOutside() && Gear.fullSet(player).equals("worldroot")) {
			player.heal(player.getMaxHealth() * 0.01F);
		}
		poison(player, state);
		if (player.isSprinting()) {
			state.sprinted = player.tickCount;
		}
		if (player.isBlocking() && player.tickCount - state.sprinted <= 10 && Gear.is(player.getUseItem(), "mastwall")) {
			ram(player, state);
		}
	}

	// ---- shields ----

	/** Mastwall: whoever is in the way flies off. */
	private static void ram(ServerPlayer player, State state) {
		Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
		for (LivingEntity enemy : Abilities.around(player, player.position().add(way.scale(1.2)).add(0, 1, 0), 1.6)) {
			if (player.tickCount - state.rammed.getOrDefault(enemy, -1000) < 30) {
				continue;
			}
			state.rammed.put(enemy, player.tickCount);
			Abilities.hurt(player, enemy, Combat.element(player), 0.6, 20);
			enemy.knockback(1.8, -way.x, -way.z);
			// As long as somebody is in the way it goes on.
			state.sprinted = player.tickCount;
			burst(player, enemy.getBoundingBox().getCenter(), ParticleTypes.CLOUD, 12, 0.3);
			player.level().playSound(null, enemy, SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1, 0.6F);
		}
	}

	// ---- poison ----

	/** Every dose makes it worse, up to five. */
	private static void dose(ServerPlayer player, LivingEntity enemy, int count) {
		Poison poison = state(player).poisoned.computeIfAbsent(enemy, e -> new Poison());
		poison.stacks = Math.min(STACKS, poison.stacks + count);
		poison.until = player.tickCount + POISON;
		enemy.addEffect(new MobEffectInstance(MobEffects.POISON, POISON, 0), player);
	}

	private static void poison(ServerPlayer player, State state) {
		if (state.poisoned.isEmpty() || player.tickCount % 20 != 0) {
			return;
		}
		state.poisoned.entrySet().removeIf(e -> !e.getKey().isAlive() || e.getKey().level() != player.level() || player.tickCount > e.getValue().until);
		for (var entry : List.copyOf(state.poisoned.entrySet())) {
			LivingEntity enemy = entry.getKey();
			float before = enemy.getHealth();
			Abilities.hurt(player, enemy, Element.PLANT, 0.07 * entry.getValue().stacks, 1);
			burst(player, enemy.getBoundingBox().getCenter(), ParticleTypes.ITEM_SLIME, 3 * entry.getValue().stacks, 0.3);
			if (Accessories.wears(player, "coil_bracelet")) {
				player.heal(Math.max(0, before - enemy.getHealth()) * 0.02F * (float) Accessories.power(player, "coil_bracelet"));
			}
		}
	}

	/** After a player was hurt by the body of a creature. */
	static void bitten(ServerPlayer player, Mob mob) {
		if (Gear.fullSet(player).equals("serpent")) {
			dose(player, mob, 2);
		}
	}

	// ---- weapons ----

	/** Damage of any hit of the player compared to usual. */
	static double factor(ServerPlayer player, LivingEntity victim) {
		ItemStack weapon = player.getMainHandItem();
		State state = state(player);
		if (Gear.is(weapon, "second_hand") && state.hits % 12 == 11) {
			return 3;
		}
		return Gear.is(weapon, "hushblade") && player.isCrouching() && player.tickCount - state.known.getOrDefault(victim, -FRESH) >= FRESH ? 3 : 1;
	}

	static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, boolean third, boolean melee) {
		State state = state(player);
		Vec3 at = victim.getBoundingBox().getCenter();
		state.known.put(victim, player.tickCount);
		if (melee && Gear.is(weapon, "second_hand")) {
			state.hits++;
			boolean twelve = state.hits % 12 == 0;
			player.level().playSound(null, player, twelve ? SoundEvents.BELL_BLOCK : SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, twelve ? 1.5F : 0.6F, twelve ? 0.8F : 1.6F);
			if (twelve) {
				burst(player, at, ParticleTypes.WAX_ON, 30, 0.5);
			}
		} else if (melee && Gear.is(weapon, "viper_spear")) {
			dose(player, victim, 1);
		} else if (melee && third && Gear.is(weapon, "tempest_katana")) {
			Abilities.bolt(player, at.add(0, 9, 0), at);
			Zones.later(0, () -> Abilities.hurt(player, victim, Element.LIGHTNING, 0.6, 8));
			player.level().playSound(null, victim, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.5F, 1.5F);
		} else if (!melee && Gear.is(weapon, "gaze_staff")) {
			if (state.stared.merge(victim, 1, Integer::sum) % 5 == 0) {
				petrify(player, victim);
			}
		} else if (!melee && Gear.is(weapon, "null_staff") && !Combat.isBoss(victim)) {
			MUTED.put(victim, victim.tickCount + MUTE);
			burst(player, victim.position().add(0, victim.getBbHeight() + 0.3, 0), ParticleTypes.SCULK_SOUL, 5, 0.15);
		}
	}

	private static void petrify(ServerPlayer player, LivingEntity victim) {
		Abilities.bind(player, victim, PETRIFIED);
		if (victim instanceof Mob mob && !Combat.isBoss(victim)) {
			Combat.stagger(mob, PETRIFIED);
		}
		for (int i = 0; i < 4; i++) {
			Zones.later(i * 10, () -> burst(player, victim.getBoundingBox().getCenter(), new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), 24, 0.4));
		}
		player.level().playSound(null, victim, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.5F, 0.6F);
	}

	/** Whether something keeps this one from using an ability. */
	public static boolean muted(PalEntity pal) {
		return MUTED.getOrDefault(pal, 0) > pal.tickCount;
	}

	/** After the heavy stab of a spear. */
	public static void lunged(ServerPlayer player) {
		if (!Gear.is(player.getMainHandItem(), "cyclone_spear")) {
			return;
		}
		Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
		Vec3 at = player.position().add(way.scale(3.5));
		player.level().playSound(null, at.x, at.y, at.z, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.5F, 0.7F);
		Zones.add(age -> {
			for (int i = 0; i < 10; i++) {
				double high = i * 0.35;
				double angle = age * 0.6 + i * 0.75;
				double wide = 0.5 + high * 0.5;
				burst(player, at.add(Math.cos(angle) * wide, high, Math.sin(angle) * wide), i % 3 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CLOUD, 1, 0.05);
			}
			for (LivingEntity enemy : Abilities.around(player, at.add(0, 1, 0), 3.5)) {
				if (!Combat.isBoss(enemy)) {
					Vec3 in = at.subtract(enemy.position()).multiply(1, 0, 1);
					enemy.setDeltaMovement(in.scale(0.18).add(0, enemy.getDeltaMovement().y, 0));
					enemy.needsSync = true;
				}
				if (age % 10 == 5) {
					Abilities.hurt(player, enemy, Combat.element(player), 0.2, 4);
				}
			}
			return age < 60 && player.isAlive();
		});
	}

	/** Oracle Staff: where a bolt has to fly to meet somebody close to the line of sight. Null if there is nobody. */
	public static Vec3 foresees(ServerPlayer player, Vec3 from, double speed) {
		if (!Gear.is(player.getMainHandItem(), "oracle_staff")) {
			return null;
		}
		Vec3 look = player.getLookAngle();
		LivingEntity best = Abilities.around(player, from, 28).stream()
				.filter(e -> e.getBoundingBox().getCenter().subtract(from).normalize().dot(look) > 0.97)
				.max(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().subtract(from).normalize().dot(look))).orElse(null);
		if (best == null) {
			return null;
		}
		Vec3 center = best.getBoundingBox().getCenter();
		Vec3 moved = new Vec3(best.getX() - best.xo, 0, best.getZ() - best.zo);
		// A step that long was no step.
		Vec3 walk = moved.lengthSqr() > 1 ? Vec3.ZERO : moved;
		double time = center.distanceTo(from) / speed;
		time = center.add(walk.scale(time)).distanceTo(from) / speed;
		Vec3 goal = center.add(walk.scale(time));
		burst(player, goal, ParticleTypes.HAPPY_VILLAGER, 6, 0.3);
		return goal.subtract(from);
	}

	// ---- dodges ----

	/** With every dodge. */
	static void dodged(ServerPlayer player) {
		state(player).drawn = true;
		if (Accessories.wears(player, "maelstrom_band")) {
			for (int i = 0; i < 32; i++) {
				double angle = i * Math.PI / 16;
				player.level().sendParticles(ParticleTypes.SPLASH, player.getX() + Math.cos(angle) * 2.6, player.getY() + 0.4, player.getZ() + Math.sin(angle) * 2.6, 3, 0.2, 0.2, 0.2, 0.1);
			}
			player.level().playSound(null, player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.6F, 1.3F);
			for (LivingEntity enemy : Abilities.around(player, player.position().add(0, 1, 0), 3.5)) {
				Abilities.hurt(player, enemy, Element.WATER, 0.4 * Accessories.power(player, "maelstrom_band"), 8);
			}
		}
	}

	/** After a dodge at the very last moment. */
	public static void evaded(ServerPlayer player, DamageSource source) {
		if (!Gear.is(player.getMainHandItem(), "worldleaf_blade") || !(source.getEntity() instanceof LivingEntity enemy)) {
			return;
		}
		// The hit that missed is still being worked on.
		Zones.later(0, () -> {
			if (!enemy.isAlive() || enemy.level() != player.level() || enemy.distanceTo(player) > 8) {
				return;
			}
			Vec3 at = enemy.getBoundingBox().getCenter();
			Abilities.hurt(player, enemy, Combat.element(player), 1.4, 15);
			burst(player, at, ParticleTypes.SWEEP_ATTACK, 3, 0.4);
			burst(player, at, ParticleTypes.CHERRY_LEAVES, 30, 0.6);
			player.level().playSound(null, enemy, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1, 0.8F);
		});
	}

	/** Clockbow: whether this shot needs no time. Only the first one after a dodge. */
	public static boolean drawn(LivingEntity shooter) {
		if (!(shooter instanceof ServerPlayer player) || !Gear.is(player.getUseItem(), "clockbow")) {
			return false;
		}
		Fighter fighter = Combat.fighter(player);
		boolean drawn = state(player).drawn && player.tickCount - fighter.dodgedAt <= DRAWN;
		state(player).drawn = false;
		return drawn;
	}

	// ---- asked by others ----

	/** Whether nobody hears the steps. Asked on both sides. */
	public static boolean silent(Player player) {
		return Gear.fullSet(player).equals("silent");
	}

	/** How much focus somebody can hold. Asked on both sides. */
	public static int mostFocus(Player player) {
		return CombatMath.MAX_FOCUS + (int) (25 * Accessories.power(player, "heartwood_sigil"));
	}

	/** Ticks a Smoke Bomb hides longer. */
	public static int smoke(ServerPlayer player) {
		return (int) (60 * Accessories.power(player, "quiet_collar"));
	}

	static int cooldown(ServerPlayer player, int ticks) {
		return (int) (ticks * (1 - 0.08 * Accessories.power(player, "pocket_hour")));
	}

	/** What the lightning of a companion does to somebody besides the damage. */
	public static void stun(LivingEntity victim, LivingEntity by) {
		if (!(victim instanceof ServerPlayer player) || !Gear.fullSet(player).equals("tempest")) {
			victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 4), by);
		}
	}
}
