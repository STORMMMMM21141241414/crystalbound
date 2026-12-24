package io.github.crystalbound.skill;

import io.github.crystalbound.herald.Pieces;
import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModComponents.Weapon;
import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.combat.Heavy;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.WeaponKind;
import io.github.crystalbound.gear.RealmEffectsC;
import io.github.crystalbound.gear.RealmEffectsE;
import io.github.crystalbound.gear.RealmEffectsH;
import io.github.crystalbound.tier.Tier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What happens when an ability is used with its key. Damage grows with the level like that of weapons. */
public final class Abilities {
	private static final double AIM = 24;

	private Abilities() {
	}

	/** Strength of what is used right now, less than 1 for a mere echo. */
	static double strength = 1;

	/** Returns whether it did something. Otherwise it costs nothing. */
	static boolean use(ServerPlayer player, Skill skill) {
		return switch (skill) {
			case GRAPPLE -> grapple(player);
			case BLINK -> blink(player);
			case RISING_CUT -> risingCut(player);
			case WHIRLWIND -> whirlwind(player);
			case GIANT_STRIKE -> giantStrike(player);
			case SUNBLADE -> sunblade(player);
			case FIRE_BOLT -> fireBolt(player);
			case FROST_RING -> frostRing(player);
			case STONE_SPIKES -> stoneSpikes(player);
			case VINE_SNARE -> vineSnare(player);
			case CHAIN_LIGHTNING -> chainLightning(player);
			case TIDAL_WAVE -> tidalWave(player);
			case INFUSION -> infusion(player);
			case METEOR -> meteor(player);
			case TEMPEST -> tempest(player);
			case SHIELD_BASH -> shieldBash(player);
			case STONE_ARMOR -> stoneArmor(player);
			case TAUNT -> taunt(player);
			case ICE_BASTION -> iceBastion(player);
			case MARK -> mark(player);
			case SNARE_TRAP -> snareTrap(player);
			case TRIPLE_SHOT -> tripleShot(player);
			case SMOKE_BOMB -> smokeBomb(player);
			case SPORE_FIELD -> sporeField(player);
			case CRYSTAL_VOLLEY -> crystalVolley(player);
			default -> false;
		};
	}

	// ---- tools ----

	/** A normal hit with the weapon in the hand, its tier counts. The level of the player alone makes nobody stronger. */
	private static double power(ServerPlayer player) {
		Weapon weapon = player.getMainHandItem().get(ModComponents.WEAPON);
		return CombatMath.weaponDamage(weapon == null ? 1 : weapon.level()) * (1 + Tier.of(player.getMainHandItem()).bonus) * (1 + Progression.get(player).bonus(PlayerStat.ATTACK)) * strength;
	}

	/** Lets {@code factor} be the strength compared to a normal hit. */
	public static boolean hurt(ServerPlayer player, LivingEntity target, Element element, double factor, double posture) {
		if (!target.isAlive()) {
			return false;
		}
		Fighter fighter = Combat.fighter(player);
		fighter.spell = element;
		try {
			target.invulnerableTime = Math.min(target.invulnerableTime, 10);
			boolean hurt = target.hurtServer(player.level(), player.damageSources().indirectMagic(player, player), (float) (power(player) * RealmEffectsE.skill(player, element) * factor));
			if (hurt && target instanceof Mob mob && mob.isAlive()) {
				Combat.hurtPosture(mob, posture * Combat.postureBonus(player));
			}
			if (hurt && element != Element.NEUTRAL) {
				fighter.lastElement = element;
			}
			return hurt;
		} finally {
			fighter.spell = null;
		}
	}

	public static List<LivingEntity> around(ServerPlayer player, Vec3 center, double radius) {
		return Heavy.victims(player, center, radius, e -> e.getBoundingBox().distanceToSqr(center) < radius * radius);
	}

	/** Enemy closest to where the player looks. */
	private static Optional<LivingEntity> aimed(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		return Heavy.victims(player, eye, range, e -> {
			Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
			double along = to.dot(look);
			return along > 0 && along < range && to.subtract(look.scale(along)).length() < 1.2 + e.getBbWidth() / 2 + along * 0.05;
		}).stream().min(Comparator.comparingDouble(e -> e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) * -1));
	}

	/** Ground the player looks at. */
	private static Vec3 ground(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = aimed(player, range).map(LivingEntity::position).orElseGet(() -> player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(range)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation());
		BlockHitResult down = player.level().clip(new ClipContext(end.add(0, 0.6, 0), end.add(0, -20, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		return down.getType() == HitResult.Type.MISS ? end : down.getLocation();
	}

	static void sound(ServerPlayer player, SoundEvent sound, double volume, double pitch) {
		player.level().playSound(null, player, sound, SoundSource.PLAYERS, (float) volume, (float) pitch);
	}

	private static void ring(ServerLevel level, ParticleOptions particle, Vec3 at, double radius, int count) {
		for (int i = 0; i < count; i++) {
			double angle = Math.PI * 2 * i / count;
			level.sendParticles(particle, at.x + Math.cos(angle) * radius, at.y + 0.2, at.z + Math.sin(angle) * radius, 1, 0.05, 0.05, 0.05, 0.01);
		}
	}

	private static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, double step) {
		Vec3 way = to.subtract(from);
		int count = (int) (way.length() / step) + 1;
		for (int i = 0; i <= count; i++) {
			Vec3 at = from.add(way.scale((double) i / count));
			level.sendParticles(particle, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
		}
	}

	private static ParticleOptions block(Block block) {
		return new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState());
	}

	private static void push(ServerPlayer player, Vec3 speed) {
		player.setDeltaMovement(speed);
		player.hurtMarked = true;
	}

	private static Weapon weapon(ServerPlayer player) {
		return player.getMainHandItem().get(ModComponents.WEAPON);
	}

	static Vec3 forward(ServerPlayer player) {
		return Vec3.directionFromRotation(0, player.getYRot());
	}

	// ---- mobility ----

	private static boolean grapple(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		LivingEntity enemy = aimed(player, AIM).orElse(null);
		Vec3 goal;
		if (enemy != null) {
			goal = enemy.getBoundingBox().getCenter();
			boolean small = enemy.getBbWidth() * enemy.getBbHeight() < 1.6;
			Vec3 way = small ? eye.subtract(goal) : goal.subtract(eye);
			Vec3 speed = way.normalize().scale(Math.min(1.9, way.length() * 0.2)).add(0, 0.28, 0);
			if (small) {
				enemy.setDeltaMovement(speed);
				enemy.hurtMarked = true;
			} else {
				push(player, speed);
			}
		} else {
			Vec3 end = eye.add(player.getLookAngle().scale(AIM));
			BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			// Also onto what floats in the last fight.
			Vec3 piece = Pieces.clip(level, eye, end);
			if (hit.getType() == HitResult.Type.MISS && piece == null) {
				return false;
			}
			goal = piece != null && piece.distanceToSqr(eye) < hit.getLocation().distanceToSqr(eye) ? piece : hit.getLocation();
			Vec3 way = goal.subtract(eye);
			push(player, way.normalize().scale(Math.min(2.2, 0.5 + way.length() * 0.12)).add(0, 0.35, 0));
		}
		player.resetFallDistance();
		line(level, ParticleTypes.CRIT, eye.add(0, -0.4, 0), goal, 0.4);
		sound(player, SoundEvents.FISHING_BOBBER_THROW, 1, 0.6);
		return true;
	}

	private static boolean blink(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 look = player.getLookAngle();
		Vec3 from = player.position();
		// The farthest free place on the way that is not behind a wall.
		double reach = level.clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(look.scale(12)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
				.getLocation().distanceTo(player.getEyePosition());
		Vec3 piece = Pieces.clip(level, player.getEyePosition(), player.getEyePosition().add(look.scale(12)));
		reach = piece == null ? reach : Math.min(reach, piece.distanceTo(player.getEyePosition()));
		for (double d = reach; d > 1.5; d -= 0.5) {
			Vec3 to = from.add(look.scale(d));
			for (double up = 0; up <= 1; up += 0.5) {
				if (level.noCollision(player, player.getBoundingBox().move(to.subtract(from)).move(0, up, 0))) {
					level.sendParticles(ParticleTypes.PORTAL, from.x, from.y + 1, from.z, 40, 0.3, 0.6, 0.3, 0.4);
					player.teleportTo(to.x, to.y + up, to.z);
					player.resetFallDistance();
					level.sendParticles(ParticleTypes.PORTAL, to.x, to.y + 1, to.z, 40, 0.3, 0.6, 0.3, 0.4);
					sound(player, SoundEvents.PLAYER_TELEPORT, 0.8, 1.3);
					return true;
				}
			}
		}
		return false;
	}

	// ---- blade ----

	private static boolean risingCut(ServerPlayer player) {
		for (LivingEntity enemy : inFront(player, 3.6, 70)) {
			if (hurt(player, enemy, Combat.element(player), 1.2, 15) && !Combat.isBoss(enemy)) {
				enemy.setDeltaMovement(enemy.getDeltaMovement().x, 0.85, enemy.getDeltaMovement().z);
				enemy.hurtMarked = true;
			}
		}
		Vec3 at = player.position().add(forward(player).scale(1.6));
		for (int i = 0; i < 8; i++) {
			player.level().sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y + 0.4 + i * 0.35, at.z, 1, 0.2, 0, 0.2, 0);
		}
		sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.3);
		return true;
	}

	private static List<LivingEntity> inFront(ServerPlayer player, double range, double angle) {
		return around(player, player.position().add(0, 1, 0), range).stream()
				.filter(e -> CombatMath.inFront(player.getYRot(), e.getX() - player.getX(), e.getZ() - player.getZ(), angle)).toList();
	}

	private static boolean whirlwind(ServerPlayer player) {
		// Two turns.
		Zones.add(age -> {
			if (!player.isAlive() || age > 14) {
				return false;
			}
			double angle = Math.toRadians(player.getYRot()) + age * 0.9;
			for (int i = 0; i < 2; i++) {
				player.level().sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + Math.cos(angle + i * Math.PI) * 2.6, player.getY(0.5),
						player.getZ() + Math.sin(angle + i * Math.PI) * 2.6, 1, 0, 0, 0, 0);
			}
			if (age % 11 == 0) {
				sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8);
				around(player, player.position().add(0, 1, 0), 4).forEach(e -> {
					if (hurt(player, e, Combat.element(player), 0.9, 12)) {
						e.knockback(0.4, player.getX() - e.getX(), player.getZ() - e.getZ());
					}
				});
			}
			return true;
		});
		return true;
	}

	private static boolean giantStrike(ServerPlayer player) {
		Vec3 at = ground(player, 9);
		ServerLevel level = player.level();
		sound(player, SoundEvents.TRIDENT_THUNDER.value(), 0.5, 1.6);
		Zones.add(age -> {
			if (age < 12) {
				// A blade that falls from above, in the shape of a sword.
				double top = at.y + 14 - age * 1.1;
				for (int i = 0; i < 16; i++) {
					level.sendParticles(ParticleTypes.END_ROD, at.x, top - i * 0.5, at.z, 1, i < 4 ? 0.08 : 0.25, 0, i < 4 ? 0.08 : 0.25, 0);
				}
				line(level, ParticleTypes.END_ROD, new Vec3(at.x - 1.6, top - 2, at.z), new Vec3(at.x + 1.6, top - 2, at.z), 0.4);
				ring(level, ParticleTypes.CRIT, at, 4, 16);
				return true;
			}
			around(player, at.add(0, 0.5, 0), 4).forEach(e -> hurt(player, e, Combat.element(player), 4, 80));
			level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
			ring(level, block(Blocks.STONE), at, 3.4, 60);
			level.playSound(null, BlockPos.containing(at), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.4F, 0.7F);
			return false;
		});
		return true;
	}

	private static boolean sunblade(ServerPlayer player) {
		Combat.fighter(player).sunblade = player.tickCount + Sunblade.TICKS;
		ring(player.level(), ParticleTypes.FLAME, player.position(), 1.6, 40);
		sound(player, SoundEvents.FIRECHARGE_USE, 1, 0.7);
		return true;
	}

	// ---- elements ----

	private static boolean fireBolt(ServerPlayer player) {
		Bolt.spell(player, Element.FIRE, power(player) * RealmEffectsE.skill(player, Element.FIRE) * 1.1, 2.2F, target -> {
			target.igniteForSeconds(4);
			Combat.fighter(player).lastElement = Element.FIRE;
		});
		sound(player, SoundEvents.BLAZE_SHOOT, 0.7, 1.3);
		return true;
	}

	private static boolean frostRing(ServerPlayer player) {
		ServerLevel level = player.level();
		around(player, player.position().add(0, 1, 0), 5).forEach(e -> {
			hurt(player, e, Element.WATER, 0.8, 10);
			e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, RealmEffectsC.ice(player, 80), 3), player);
			e.setTicksFrozen(Math.max(e.getTicksFrozen(), RealmEffectsC.ice(player, 200)));
		});
		for (double r = 1; r <= 5; r++) {
			ring(level, ParticleTypes.SNOWFLAKE, player.position(), r, (int) (r * 14));
		}
		sound(player, SoundEvents.PLAYER_HURT_FREEZE, 1, 0.8);
		return true;
	}

	private static boolean stoneSpikes(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 start = player.position();
		Vec3 way = forward(player);
		List<LivingEntity> struck = new ArrayList<>();
		Zones.add(age -> {
			Vec3 at = start.add(way.scale(1.5 + age * 1.1));
			for (int i = 0; i < 6; i++) {
				level.sendParticles(block(Blocks.POINTED_DRIPSTONE), at.x, at.y + 0.1 + i * 0.25, at.z, 4, 0.35 - i * 0.05, 0.05, 0.35 - i * 0.05, 0.02);
			}
			level.playSound(null, BlockPos.containing(at), SoundEvents.POINTED_DRIPSTONE_LAND, SoundSource.PLAYERS, 0.7F, 0.9F);
			for (LivingEntity e : around(player, at.add(0, 0.8, 0), 1.5)) {
				if (!struck.contains(e)) {
					struck.add(e);
					if (hurt(player, e, Element.EARTH, 1.3, 25) && !Combat.isBoss(e)) {
						e.setDeltaMovement(e.getDeltaMovement().add(0, 0.4, 0));
						e.hurtMarked = true;
					}
				}
			}
			return age < 8;
		});
		return true;
	}

	private static boolean vineSnare(ServerPlayer player) {
		LivingEntity enemy = aimed(player, AIM).orElse(null);
		if (enemy == null) {
			return false;
		}
		hurt(player, enemy, Element.PLANT, 0.5, 5);
		bind(player, enemy, 40);
		line(player.level(), ParticleTypes.HAPPY_VILLAGER, player.getEyePosition().add(0, -0.5, 0), enemy.getBoundingBox().getCenter(), 0.4);
		sound(player, SoundEvents.CAVE_VINES_PLACE, 1.2, 0.7);
		return true;
	}

	/** It can still attack, but not move. A boss is only slowed. */
	public static void bind(ServerPlayer player, LivingEntity enemy, int ticks) {
		if (Combat.isBoss(enemy)) {
			enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 1), player);
			return;
		}
		Vec3 place = enemy.position();
		enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 6), player);
		Zones.add(age -> {
			if (!enemy.isAlive() || age >= ticks) {
				return false;
			}
			enemy.setDeltaMovement(0, Math.min(0, enemy.getDeltaMovement().y), 0);
			enemy.setPos(place.x, enemy.getY(), place.z);
			if (age % 5 == 0) {
				ring(player.level(), block(Blocks.VINE), enemy.position(), enemy.getBbWidth() / 2 + 0.2, 12);
			}
			return true;
		});
	}

	private static boolean chainLightning(ServerPlayer player) {
		LivingEntity next = aimed(player, AIM).orElse(null);
		if (next == null) {
			return false;
		}
		Vec3 from = player.getEyePosition().add(0, -0.4, 0);
		List<LivingEntity> struck = new ArrayList<>();
		double factor = 1.4;
		while (next != null && struck.size() < 4) {
			struck.add(next);
			Vec3 at = next.getBoundingBox().getCenter();
			bolt(player, from, at);
			hurt(player, next, Element.LIGHTNING, factor, 10);
			factor *= 0.85;
			from = at;
			next = around(player, at, 6).stream().filter(e -> !struck.contains(e)).min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
		}
		sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5, 1.6);
		return true;
	}

	/** A jagged line. */
	public static void bolt(ServerPlayer player, Vec3 from, Vec3 to) {
		Vec3 last = from;
		for (int i = 1; i <= 5; i++) {
			Vec3 next = from.lerp(to, i / 5.0);
			if (i < 5) {
				next = next.add(player.getRandom().nextDouble() - 0.5, player.getRandom().nextDouble() - 0.5, player.getRandom().nextDouble() - 0.5);
			}
			line(player.level(), ParticleTypes.ELECTRIC_SPARK, last, next, 0.15);
			last = next;
		}
	}

	private static boolean tidalWave(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 start = player.position();
		Vec3 way = forward(player);
		Vec3 side = new Vec3(-way.z, 0, way.x);
		List<LivingEntity> struck = new ArrayList<>();
		Zones.add(age -> {
			Vec3 at = start.add(way.scale(1 + age * 0.8));
			for (double s = -3; s <= 3; s += 0.5) {
				Vec3 p = at.add(side.scale(s));
				level.sendParticles(ParticleTypes.SPLASH, p.x, p.y + 0.8, p.z, 6, 0.2, 0.5, 0.2, 0.1);
				level.sendParticles(ParticleTypes.FALLING_WATER, p.x, p.y + 1.3, p.z, 1, 0.1, 0.3, 0.1, 0);
			}
			for (LivingEntity e : around(player, at.add(0, 1, 0), 4)) {
				Vec3 to = e.position().subtract(at);
				if (Math.abs(to.dot(way)) < 1.2 + e.getBbWidth() / 2 && !struck.contains(e)) {
					struck.add(e);
					e.clearFire();
					if (hurt(player, e, Element.WATER, 1, 20)) {
						e.knockback(2, -way.x, -way.z);
					}
				}
			}
			return age < 12;
		});
		sound(player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1, 0.7);
		return true;
	}

	private static boolean infusion(ServerPlayer player) {
		Fighter fighter = Combat.fighter(player);
		if (weapon(player) == null || fighter.lastElement == null) {
			player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.crystalbound.no_infusion"));
			return false;
		}
		fighter.infused = fighter.lastElement;
		fighter.infusedUntil = player.tickCount + 400;
		ring(player.level(), Bolt.trail(fighter.infused), player.position().add(0, 0.8, 0), 0.9, 30);
		sound(player, SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1.5);
		return true;
	}

	private static boolean meteor(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 at = ground(player, AIM);
		Vec3 from = at.add(-9, 22, -5);
		Zones.add(age -> {
			ring(level, ParticleTypes.FLAME, at, 5, 24);
			if (age < 26) {
				Vec3 p = from.lerp(at, age / 26.0);
				level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 14, 0.7, 0.7, 0.7, 0.02);
				level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 40, 0.6, 0.6, 0.6, 0.05);
				level.sendParticles(ParticleTypes.LAVA, p.x, p.y, p.z, 4, 0.4, 0.4, 0.4, 0);
				return true;
			}
			around(player, at.add(0, 0.5, 0), 5).forEach(e -> {
				hurt(player, e, Element.FIRE, 4.5, 60);
				e.igniteForSeconds(6);
			});
			level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1, at.z, 3, 1.5, 0.5, 1.5, 0);
			level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2, 0.6F);
			TemporaryBlocks.crater(player, at);
			return false;
		});
		sound(player, SoundEvents.BLAZE_SHOOT, 1, 0.5);
		return true;
	}

	private static boolean tempest(ServerPlayer player) {
		Zones.add(age -> {
			if (!player.isAlive() || age > 200) {
				return false;
			}
			ServerLevel level = player.level();
			Vec3 cloud = player.position().add(0, 6, 0);
			level.sendParticles(ParticleTypes.CLOUD, cloud.x, cloud.y, cloud.z, 8, 2.2, 0.25, 2.2, 0);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, cloud.x, cloud.y, cloud.z, 4, 2.2, 0.25, 2.2, 0);
			if (age % 12 == 6) {
				List<LivingEntity> enemies = around(player, player.position(), 9);
				if (!enemies.isEmpty()) {
					LivingEntity e = enemies.get(player.getRandom().nextInt(enemies.size()));
					bolt(player, cloud, e.position());
					hurt(player, e, Element.LIGHTNING, 0.4, 5);
					level.playSound(null, e, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.5F, 1.5F);
				}
			}
			return true;
		});
		sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6, 1.3);
		return true;
	}

	// ---- guardian ----

	private static boolean shieldBash(ServerPlayer player) {
		if (!player.getOffhandItem().has(ModComponents.SHIELD)) {
			return false;
		}
		push(player, forward(player).scale(0.8).add(0, 0.1, 0));
		inFront(player, 3.6, 50).forEach(e -> {
			if (hurt(player, e, Element.NEUTRAL, 0.7, 45)) {
				e.knockback(1.3, player.getX() - e.getX(), player.getZ() - e.getZ());
			}
		});
		sound(player, SoundEvents.SHIELD_BLOCK.value(), 1, 0.6);
		return true;
	}

	private static boolean stoneArmor(ServerPlayer player) {
		Combat.fighter(player).armor = 20;
		ring(player.level(), block(Blocks.STONE), player.position().add(0, 0.8, 0), 0.7, 40);
		sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1, 0.7);
		return true;
	}

	private static boolean taunt(ServerPlayer player) {
		List<LivingEntity> enemies = around(player, player.position().add(0, 1, 0), 16).stream().filter(e -> e instanceof Mob && e instanceof Enemy).toList();
		Zones.add(age -> {
			if (age % 10 == 0) {
				enemies.stream().filter(LivingEntity::isAlive).forEach(e -> ((Mob) e).setTarget(player));
			}
			return age < 120 && player.isAlive();
		});
		enemies.forEach(e -> player.level().sendParticles(ParticleTypes.ANGRY_VILLAGER, e.getX(), e.getBoundingBox().maxY + 0.3, e.getZ(), 3, 0.2, 0.1, 0.2, 0));
		sound(player, SoundEvents.RAVAGER_ROAR, 0.8, 1.3);
		return true;
	}

	private static boolean iceBastion(ServerPlayer player) {
		TemporaryBlocks.wall(player, forward(player));
		sound(player, SoundEvents.GLASS_PLACE, 1.4, 0.6);
		return true;
	}

	// ---- hunter ----

	private static boolean mark(ServerPlayer player) {
		LivingEntity enemy = aimed(player, 32).orElse(null);
		if (enemy == null) {
			return false;
		}
		Combat.mark(enemy, 200);
		enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200), player);
		sound(player, SoundEvents.ARROW_HIT_PLAYER, 0.8, 0.8);
		return true;
	}

	private static boolean snareTrap(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 at = ground(player, 6);
		Zones.add(age -> {
			if (age % 6 == 0) {
				ring(level, age < 20 ? ParticleTypes.SMOKE : ParticleTypes.HAPPY_VILLAGER, at, 0.9, 10);
			}
			LivingEntity enemy = age < 20 ? null : around(player, at.add(0, 0.4, 0), 1.2).stream().findFirst().orElse(null);
			if (enemy != null) {
				hurt(player, enemy, Element.NEUTRAL, 1, 30);
				bind(player, enemy, 60);
				level.playSound(null, enemy, SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 1, 0.7F);
				return false;
			}
			return age < 1200;
		});
		sound(player, SoundEvents.TRIPWIRE_ATTACH, 1, 0.8);
		return true;
	}

	private static boolean tripleShot(ServerPlayer player) {
		Weapon weapon = weapon(player);
		return weapon != null && weapon.kind() == WeaponKind.BOW && Heavy.volley(player, 3, 7);
	}

	private static boolean smokeBomb(ServerPlayer player) {
		Vec3 at = player.position();
		Combat.hide(player, 80 + RealmEffectsH.smoke(player));
		Zones.add(age -> {
			player.level().sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.8, at.z, 14, 1.8, 0.7, 1.8, 0.005);
			return age < 30;
		});
		sound(player, SoundEvents.FIRE_EXTINGUISH, 1, 0.7);
		return true;
	}

	private static boolean sporeField(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 at = ground(player, AIM);
		Zones.add(age -> {
			level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, at.x, at.y + 0.6, at.z, 14, 2.6, 0.5, 2.6, 0);
			if (age % 4 == 0) {
				ring(level, ParticleTypes.HAPPY_VILLAGER, at, 5, 24);
			}
			if (age % 20 == 10) {
				around(player, at.add(0, 0.5, 0), 5).forEach(e -> {
					hurt(player, e, Element.PLANT, 0.55, 4);
					e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1), player);
				});
			}
			return age < 200;
		});
		sound(player, SoundEvents.SPORE_BLOSSOM_PLACE, 1.4, 0.6);
		return true;
	}

	private static boolean crystalVolley(ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 at = ground(player, AIM);
		Zones.add(age -> {
			ring(level, ParticleTypes.END_ROD, at, 5, 8);
			for (int i = 0; i < 4; i++) {
				double angle = player.getRandom().nextDouble() * Math.PI * 2;
				double r = Math.sqrt(player.getRandom().nextDouble()) * 5;
				Vec3 p = at.add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
				line(level, ParticleTypes.END_ROD, p.add(-1, 5, 0), p, 1.2);
				level.sendParticles(block(Blocks.AMETHYST_BLOCK), p.x, p.y + 0.2, p.z, 6, 0.15, 0.1, 0.15, 0.05);
			}
			if (age % 10 == 5) {
				around(player, at.add(0, 0.5, 0), 5).forEach(e -> hurt(player, e, Element.NEUTRAL, 0.9, 10));
				level.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1, 1.1F);
			}
			return age < 60;
		});
		return true;
	}
}
