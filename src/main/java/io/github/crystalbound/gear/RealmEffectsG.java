package io.github.crystalbound.gear;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.skill.Abilities;
import io.github.crystalbound.skill.Zones;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Effects of the gear from Thunder Steps, Shattered Moor and Starfall Crater, and the stars that fall there. */
public final class RealmEffectsG {
	/** Ticks a glide with the Cloud Feather goes up first. */
	public static final int LIFT = 14;
	/** Ticks between two dashes in the air with the Thunderstep Set. */
	public static final int AGAIN = 6;
	private static final int MISS_REST = 400;
	private static final int RETURN_REST = 6000;
	private static final int STARS = 5;
	private static final int STARS_FADE = 200;
	private static final double ORBIT = 1.9;
	private static final ResourceKey<Biome> CRATER = ResourceKey.create(Registries.BIOME, Crystalbound.id("starfall_crater"));

	private static final class State {
		private boolean again;
		private int missed = -MISS_REST;
		private int gathered = -1;
		private Vec3 ground;
		private ResourceKey<Level> world;
		private int returned = -RETURN_REST;
		private final List<Star> stars = new ArrayList<>();
		private int starred;
		private final Map<Integer, Integer> circled = new HashMap<>();
	}

	private record Star(LivingEntity enemy, Vec3 at) {
	}

	private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

	private RealmEffectsG() {
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
	}

	private static void line(ServerPlayer player, Vec3 from, Vec3 to, ParticleOptions particle) {
		double far = from.distanceTo(to);
		for (double t = 0; t < far; t += 0.35) {
			Vec3 at = from.lerp(to, t / far);
			player.level().sendParticles(particle, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		}
	}

	/** Every tick. */
	static void tick(ServerPlayer player) {
		State state = state(player);
		if (player.onGround()) {
			state.again = false;
			if (player.tickCount % 10 == 0) {
				state.ground = player.position();
				state.world = player.level().dimension();
			}
		}
		if (!state.stars.isEmpty() && player.tickCount - state.starred > STARS_FADE) {
			state.stars.clear();
		}
		for (Star star : state.stars) {
			if (player.tickCount % 4 == 0) {
				burst(player, star.at, ParticleTypes.END_ROD, 1, 0);
			}
		}
		if (player.isAlive() && !player.isSpectator() && Accessories.wears(player, "orbit_ring")) {
			orbit(player, state);
		}
		if (player.tickCount % 20 == 0 && player.level().isDarkOutside() && player.getRandom().nextInt(16) == 0 && player.level().getBiome(player.blockPosition()).is(CRATER)) {
			starfall(player);
		}
	}

	/** Two stars around the player. They leave everybody alone who wants nothing. */
	private static void orbit(ServerPlayer player, State state) {
		for (int i = 0; i < 2; i++) {
			double angle = player.tickCount * 0.22 + i * Math.PI;
			Vec3 at = player.position().add(Math.cos(angle) * ORBIT, 1 + Math.sin(angle * 0.5) * 0.25, Math.sin(angle) * ORBIT);
			player.level().sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0, 0, 0, 0);
			player.level().sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0);
			for (LivingEntity enemy : Abilities.around(player, at, 0.9)) {
				boolean fights = Combat.isBoss(enemy) || enemy == player.getLastHurtMob() || enemy instanceof Mob mob && mob.getTarget() != null;
				if (fights && player.tickCount - state.circled.getOrDefault(enemy.getId(), -20) >= 20) {
					state.circled.put(enemy.getId(), player.tickCount);
					Abilities.hurt(player, enemy, Element.NEUTRAL, 0.25 * Accessories.power(player, "orbit_ring"), 3);
					burst(player, at, ParticleTypes.CRIT, 8, 0.15);
					player.level().playSound(null, enemy, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.6F);
				}
			}
		}
		if (player.tickCount % 200 == 0) {
			state.circled.clear();
		}
	}

	/** One of the stars that come down in Starfall Crater every night. It leaves a piece of itself. */
	public static void starfall(ServerPlayer player) {
		ServerLevel level = player.level();
		double angle = player.getRandom().nextDouble() * Math.PI * 2;
		double far = 12 + player.getRandom().nextDouble() * 14;
		int x = (int) Math.floor(player.getX() + Math.cos(angle) * far);
		int z = (int) Math.floor(player.getZ() + Math.sin(angle) * far);
		Vec3 end = new Vec3(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z + 0.5);
		Vec3 start = end.add(30, 46, 12);
		Zones.add(age -> {
			Vec3 from = start.lerp(end, age / 24.0);
			for (int i = 0; i < 8; i++) {
				Vec3 at = from.lerp(start.lerp(end, (age + 1) / 24.0), i / 8.0);
				level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0.01);
				level.sendParticles(ParticleTypes.FLAME, true, true, at.x, at.y, at.z, 1, 0.15, 0.15, 0.15, 0.01);
			}
			if (age < 23) {
				return true;
			}
			level.sendParticles(ParticleTypes.EXPLOSION, true, true, end.x, end.y + 0.5, end.z, 2, 0.5, 0.2, 0.5, 0);
			level.sendParticles(ParticleTypes.END_ROD, true, true, end.x, end.y + 0.5, end.z, 50, 0.3, 0.2, 0.3, 0.25);
			level.playSound(null, end.x, end.y, end.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 1.5F, 1.4F);
			level.addFreshEntity(new ItemEntity(level, end.x, end.y + 0.5, end.z, new ItemStack(ModItems.byName("star_iron"))));
			return false;
		});
	}

	/** Whether the Thunderstep Set allows one more dash in the air. Asked on both sides. */
	public static boolean dashesAgain(Player player) {
		return !player.onGround() && Gear.fullSet(player).equals("thunderstep");
	}

	/** The same for the server, which has to count. */
	public static boolean dashesAgain(ServerPlayer player, int dodgedAt) {
		if (state(player).again || player.tickCount - dodgedAt < AGAIN - 3 || !dashesAgain((Player) player)) {
			return false;
		}
		state(player).again = true;
		burst(player, player.position().add(0, 1, 0), ParticleTypes.ELECTRIC_SPARK, 20, 0.4);
		return true;
	}

	/** Damage of any hit of the player compared to usual. */
	static double factor(ServerPlayer player, LivingEntity victim) {
		if (!Combat.fighter(player).heavy) {
			return 1;
		}
		ItemStack weapon = player.getMainHandItem();
		if (Gear.is(weapon, "thunderspear") && !player.onGround()) {
			return 2;
		}
		return Gear.is(weapon, "comet_spear") ? 1 + 0.12 * Math.clamp(player.distanceTo(victim) - 1, 0, 5) : 1;
	}

	/** Before a player is hurt. Returns whether the hit does nothing. */
	static boolean ignores(ServerPlayer player, DamageSource source, float damage) {
		State state = state(player);
		if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
			return comesBack(player, state);
		}
		if (damage <= 0 || player.tickCount - state.missed < MISS_REST || player.invulnerableTime > 10 || source.getEntity() == null
				|| source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !Gear.fullSet(player).equals("shattered")) {
			return false;
		}
		state.missed = player.tickCount;
		player.invulnerableTime = 20;
		burst(player, player.position().add(0, 1, 0), ParticleTypes.REVERSE_PORTAL, 50, 0.5);
		player.level().playSound(null, player, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8F, 1.6F);
		return true;
	}

	private static boolean comesBack(ServerPlayer player, State state) {
		int rest = player.tickCount - state.returned;
		if (rest < 20) {
			return true;
		}
		if (rest < RETURN_REST || state.ground == null || state.world != player.level().dimension() || !Gear.fullSet(player).equals("starfall")) {
			return false;
		}
		state.returned = player.tickCount;
		// Not in the middle of the damage
		Zones.later(1, () -> {
			player.teleportTo(player.level(), state.ground.x, state.ground.y, state.ground.z, Set.of(), player.getYRot(), player.getXRot(), true);
			player.setDeltaMovement(Vec3.ZERO);
			player.resetFallDistance();
			burst(player, player.position().add(0, 1, 0), ParticleTypes.END_ROD, 80, 0.6);
			player.level().playSound(null, player, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 0.7F);
		});
		return true;
	}

	/** Basalt Buckler: after a block at the very last moment. */
	static void parried(ServerPlayer player, DamageSource source) {
		if (!Gear.is(player.getUseItem(), "basalt_buckler")) {
			return;
		}
		LivingEntity enemy = source.getEntity() instanceof LivingEntity living && living != player ? living
				: Abilities.around(player, player.position().add(0, 1, 0), 6).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
		if (enemy != null && enemy.isAlive()) {
			Vec3 at = enemy.getBoundingBox().getCenter();
			// The hit that was stopped is still being worked on.
			Zones.later(0, () -> {
				Abilities.bolt(player, at.add(0, 9, 0), at);
				Abilities.hurt(player, enemy, Element.LIGHTNING, 0.9, 15);
				player.level().playSound(null, enemy, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1, 1.1F);
			});
		}
	}

	/** Pulls everybody around to one place. */
	private static void gather(ServerPlayer player, Vec3 to, double radius) {
		State state = state(player);
		if (state.gathered == player.tickCount) {
			return;
		}
		state.gathered = player.tickCount;
		// After the push of the blow itself
		Zones.later(1, () -> {
			for (LivingEntity enemy : Abilities.around(player, to, radius)) {
				Vec3 way = to.subtract(enemy.getBoundingBox().getCenter()).multiply(1, 0, 1);
				if (!Combat.isBoss(enemy)) {
					enemy.setDeltaMovement(way.scale(Math.min(0.24, 0.9 / Math.max(0.1, way.length()))).add(0, 0.15, 0));
					enemy.needsSync = true;
				}
			}
		});
		for (int i = 0; i < 24; i++) {
			double angle = i * Math.PI / 12;
			Vec3 at = to.add(Math.cos(angle) * radius * 0.8, 0, Math.sin(angle) * radius * 0.8);
			Vec3 way = to.subtract(at);
			player.level().sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 0, way.x, way.y, way.z, 0.12);
		}
		player.level().playSound(null, to.x, to.y, to.z, SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.25F, 2);
	}

	static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, boolean heavy, boolean melee) {
		Vec3 at = victim.getBoundingBox().getCenter();
		if (heavy && Accessories.wears(player, "gravity_bead")) {
			gather(player, at, 4.5);
		}
		if (heavy && melee && Gear.is(weapon, "riftsword")) {
			Vec3 foot = victim.position();
			Zones.later(20, () -> {
				if (victim.isAlive() && victim.level() == player.level()) {
					Vec3 now = victim.getBoundingBox().getCenter();
					Abilities.hurt(player, victim, Combat.element(player), 1, 12);
					burst(player, now, ParticleTypes.SWEEP_ATTACK, 2, 0.4);
					burst(player, now, ParticleTypes.REVERSE_PORTAL, 24, 0.4);
					player.level().playSound(null, victim, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1, 0.5F);
				}
			});
			line(player, foot.add(0, 0.2, 0), foot.add(0, victim.getBbHeight() + 0.4, 0), ParticleTypes.REVERSE_PORTAL);
		}
		if (melee) {
			return;
		}
		if (Gear.is(weapon, "gravity_staff")) {
			gather(player, at, heavy ? 7 : 5);
		} else if (Gear.is(weapon, "stormstring_bow")) {
			Abilities.around(player, at, 7).stream().filter(e -> e != victim).sorted(Comparator.comparingDouble(victim::distanceToSqr)).limit(3).forEach(enemy -> {
				Abilities.bolt(player, at, enemy.getBoundingBox().getCenter());
				Abilities.hurt(player, enemy, Element.LIGHTNING, 0.4, 6);
			});
			player.level().playSound(null, victim, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.35F, 1.8F);
		} else if (Gear.is(weapon, "zodiac_bow")) {
			star(player, victim, at);
		}
	}

	private static void star(ServerPlayer player, LivingEntity victim, Vec3 at) {
		State state = state(player);
		state.starred = player.tickCount;
		state.stars.add(new Star(victim, at.add(0, victim.getBbHeight() * 0.6, 0)));
		player.level().playSound(null, victim, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1, 0.7F + state.stars.size() * 0.2F);
		if (state.stars.size() < STARS) {
			return;
		}
		List<Star> stars = List.copyOf(state.stars);
		state.stars.clear();
		Map<LivingEntity, Integer> hits = new LinkedHashMap<>();
		for (int i = 0; i < stars.size(); i++) {
			hits.merge(stars.get(i).enemy, 1, Integer::sum);
			line(player, stars.get(i).at, stars.get((i + 1) % STARS).at, ParticleTypes.END_ROD);
			burst(player, stars.get(i).at, ParticleTypes.WAX_ON, 12, 0.3);
		}
		player.level().playSound(null, victim, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2, 1.2F);
		// The arrow that completed it must not swallow this.
		Zones.later(0, () -> hits.forEach((enemy, count) -> {
			if (enemy.isAlive() && enemy.level() == player.level()) {
				Abilities.hurt(player, enemy, Element.NEUTRAL, 0.4 * count, 5 * count);
				burst(player, enemy.getBoundingBox().getCenter(), ParticleTypes.END_ROD, 20, 0.4);
			}
		}));
	}

	/** Whether a glide goes up for a moment first. Asked by the client. */
	public static boolean lifts(Player player) {
		return Accessories.wears(player, "cloud_feather");
	}
}
