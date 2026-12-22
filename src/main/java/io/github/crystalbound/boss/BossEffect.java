package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One attack: a warning on the ground together with the strike that follows, or a wave, a beam or a projectile. The entity itself never
 * moves. Everything follows from its age and the synced numbers, so what the client draws is what the server hits.
 */
public class BossEffect extends Entity {
	/** What {@link #size()}, {@link #length()}, {@link #yaw()} and {@link #extra()} mean is written behind each kind. */
	public enum Kind {
		/** size: radius, extra: 1 for a blow of the dragon itself, which does not come from the sky. */
		CIRCLE,
		/** size: width, length, yaw, extra: 1 for a lance that starts between the prongs of the tail. */
		LINE,
		/** size: speed, length: largest radius. */
		RING,
		/** size: inner radius, length: outer radius. */
		DONUT,
		/** yaw: first, extra: last direction, length: duration. */
		BEAM,
		/** size: speed, yaw, extra: pitch in degrees, down is positive. */
		FEATHER,
		/** size: radius of the explosion. */
		NOVA
	}

	/** Called on the client when something hits: where, and how strong (1 is a lightning bolt). Set by the renderer. */
	public interface StrikeListener {
		void strike(Vec3 where, float strength);
	}

	public static StrikeListener clientStrike = (where, strength) -> { };

	/** How long strikes stay visible. */
	public static final int STRIKE_TICKS = 12;
	public static final int NOVA_TICKS = 18;
	private static final int FEATHER_LIFE = 60;
	private static final int BURST_TICKS = 6;
	private static final int BEAM_HIT_INTERVAL = 10;
	/** The breath shakes the view most this far from the dragon. */
	private static final double BREATH_SHAKE = 18;

	private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> STYLE = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DELAY = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> EXTRA = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.FLOAT);
	/** Without damage it is only a warning, for example for the path of a dive. */
	private static final EntityDataAccessor<Boolean> HARMLESS = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.BOOLEAN);
	/** Age at which a feather hit something, or -1. */
	private static final EntityDataAccessor<Integer> BURST = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.INT);

	private static final Set<DragonMove> BLOWS = EnumSet.of(DragonMove.BITE, DragonMove.TAIL_WHIP, DragonMove.CLAWS, DragonMove.LEAP, DragonMove.TAIL_SWEEP);

	private DragonBoss owner;
	private float damage;
	private final Map<Integer, Integer> lastHits = new HashMap<>();

	public BossEffect(EntityType<? extends BossEffect> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	// ---- making them ----
	public static BossEffect circle(DragonBoss owner, Vec3 ground, float radius, int delay, float damage) {
		return spawn(owner, Kind.CIRCLE, ground, delay, damage, radius, 0, 0, BLOWS.contains(owner.move()) ? 1 : 0);
	}

	public static BossEffect line(DragonBoss owner, Vec3 ground, float yaw, float length, float width, int delay, float damage) {
		return spawn(owner, Kind.LINE, ground, delay, damage, width, length, yaw, owner.move() == DragonMove.LANCE ? 1 : 0);
	}

	/** {@code speed} in blocks per tick. */
	public static BossEffect ring(DragonBoss owner, Vec3 ground, float speed, float maxRadius, int delay, float damage) {
		return spawn(owner, Kind.RING, ground, delay, damage, speed, maxRadius, 0, 0);
	}

	public static BossEffect donut(DragonBoss owner, Vec3 ground, float inner, float outer, int delay, float damage) {
		return spawn(owner, Kind.DONUT, ground, delay, damage, inner, outer, 0, 0);
	}

	/** Sweeps evenly from one direction to the other, not over the shorter way around. */
	public static BossEffect beam(DragonBoss owner, float fromYaw, float toYaw, int delay, int duration, float damage) {
		return spawn(owner, Kind.BEAM, owner.position(), delay, damage, 0, duration, fromYaw, toYaw);
	}

	public static BossEffect feather(DragonBoss owner, Vec3 origin, Vec3 direction, float speed, float damage) {
		float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
		return spawn(owner, Kind.FEATHER, origin, 0, damage, speed, 0, yaw, pitch);
	}

	public static BossEffect nova(DragonBoss owner, Vec3 center, float radius, int delay, float damage) {
		return spawn(owner, Kind.NOVA, center, delay, damage, radius, 0, 0, 0);
	}

	private static BossEffect spawn(DragonBoss owner, Kind kind, Vec3 pos, int delay, float damage, float size, float length, float yaw, float extra) {
		BossEffect effect = new BossEffect(ModEntities.BOSS_EFFECT, owner.level());
		effect.owner = owner;
		effect.damage = damage;
		SynchedEntityData data = effect.entityData;
		data.set(KIND, kind.ordinal());
		data.set(STYLE, owner.kind().ordinal());
		data.set(DELAY, delay);
		data.set(SIZE, size);
		data.set(LENGTH, length);
		data.set(YAW, yaw);
		data.set(EXTRA, extra);
		data.set(HARMLESS, damage <= 0);
		effect.setPos(pos);
		owner.level().addFreshEntity(effect);
		return effect;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		data.define(KIND, 0);
		data.define(STYLE, 0);
		data.define(DELAY, 0);
		data.define(SIZE, 1F);
		data.define(LENGTH, 1F);
		data.define(YAW, 0F);
		data.define(EXTRA, 0F);
		data.define(HARMLESS, false);
		data.define(BURST, -1);
	}

	// ---- numbers for hitting and drawing ----
	public Kind effectKind() {
		return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
	}

	public DragonKind style() {
		return DragonKind.values()[Math.floorMod(entityData.get(STYLE), DragonKind.values().length)];
	}

	public int delay() {
		return entityData.get(DELAY);
	}

	public float size() {
		return entityData.get(SIZE);
	}

	public float length() {
		return entityData.get(LENGTH);
	}

	public float yaw() {
		return entityData.get(YAW);
	}

	public float extra() {
		return entityData.get(EXTRA);
	}

	public boolean harmless() {
		return entityData.get(HARMLESS);
	}

	public int burst() {
		return entityData.get(BURST);
	}

	/** Direction of the breath, {@code age} may be between two ticks. */
	public float beamYaw(float age) {
		return Mth.lerp(Mth.clamp((age - delay()) / Math.max(1, length()), 0, 1), yaw(), extra());
	}

	public float waveRadius(float age) {
		return Math.max(0, age - delay()) * size();
	}

	/** How far a feather has flown, relative to where it started. */
	public Vec3 flown(float age) {
		float stop = burst() >= 0 ? Math.min(age, burst()) : age;
		return Vec3.directionFromRotation(extra(), yaw()).scale(size() * stop);
	}

	/** Middle of the sweep. */
	public float beamMiddle() {
		return (yaw() + extra()) / 2;
	}

	/** How far from the mouth the breath gets before a pillar stops it. */
	public double beamReach(float yaw) {
		Vec3 way = new Vec3(EffectMath.directionX(yaw), 0, EffectMath.directionZ(yaw));
		Vec3 from = position().add(EffectMath.mouthX(yaw, beamMiddle()), EffectMath.BREATH_COVER, EffectMath.mouthZ(yaw, beamMiddle()));
		Vec3 to = from.add(way.scale(EffectMath.BREATH_LENGTH));
		HitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		return hit.getType() == HitResult.Type.MISS ? EffectMath.BREATH_LENGTH : hit.getLocation().distanceTo(from);
	}

	/** Age at which nothing is left to see. */
	public int end() {
		return delay() + switch (effectKind()) {
			case CIRCLE, LINE, DONUT -> harmless() ? 0 : STRIKE_TICKS;
			case RING -> (int) Math.ceil(length() / Math.max(0.05F, size())) + 1;
			case BEAM -> (int) length();
			case FEATHER -> burst() >= 0 ? burst() + BURST_TICKS : FEATHER_LIFE;
			case NOVA -> NOVA_TICKS;
		};
	}

	// ---- life ----
	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			boolean stopped = owner == null || owner.isRemoved() || owner.move() == DragonMove.DEATH
					// What has already struck may fade out, but a breath ends at once.
					|| (owner.move() == DragonMove.STAGGER || owner.move() == DragonMove.STUNNED) && (tickCount < delay() || effectKind() == Kind.BEAM);
			if (stopped || tickCount > end()) {
				discard();
				return;
			}
			if (tickCount == 1) {
				warn(level);
			}
			hit(level);
		} else {
			sparkle();
		}
	}

	private void warn(ServerLevel level) {
		boolean sun = style() == DragonKind.SOLARETH;
		switch (effectKind()) {
			case CIRCLE, LINE, DONUT -> {
				if (delay() > 4) {
					sound(level, position(), sun ? SoundEvents.FIRECHARGE_USE : SoundEvents.BREEZE_CHARGE, 0.7F, sun ? 0.6F : 1.4F);
				}
			}
			case BEAM -> sound(level, position(), SoundEvents.BREEZE_INHALE, 4, 0.5F);
			case FEATHER -> sound(level, position(), SoundEvents.BLAZE_SHOOT, 0.6F, 1.5F);
			case NOVA -> sound(level, position(), SoundEvents.BEACON_ACTIVATE, 6, 0.5F);
			case RING -> { }
		}
	}

	private void hit(ServerLevel level) {
		boolean strikes = tickCount == Math.max(1, delay());
		if (strikes && !harmless()) {
			strikeSound(level);
		}
		if (harmless() && effectKind() != Kind.FEATHER) {
			return;
		}
		switch (effectKind()) {
			case CIRCLE -> {
				if (strikes) {
					near(level, size()).stream().filter(e -> EffectMath.circle(dx(e), dy(e), dz(e), half(e), size())).forEach(e -> strike(level, e, 0.9));
				}
			}
			case LINE -> {
				if (strikes) {
					near(level, length()).stream().filter(e -> EffectMath.line(dx(e), dy(e), dz(e), half(e), yaw(), length(), size())).forEach(e -> strike(level, e, 0.7));
				}
			}
			case DONUT -> {
				if (strikes) {
					near(level, length()).stream().filter(e -> EffectMath.donut(dx(e), dy(e), dz(e), size(), length())).forEach(e -> strike(level, e, 0.5));
				}
			}
			case RING -> {
				if (tickCount >= delay()) {
					float radius = waveRadius(tickCount);
					for (LivingEntity e : near(level, radius + 2)) {
						if (EffectMath.wave(dx(e), dy(e), dz(e), half(e), radius) && lastHits.put(e.getId(), tickCount) == null) {
							strike(level, e, 0.8);
						}
					}
				}
			}
			case BEAM -> breathe(level);
			case FEATHER -> fly(level);
			case NOVA -> {
				if (strikes) {
					near(level, size()).stream().filter(e -> e.distanceToSqr(this) < size() * size() && !covered(e)).forEach(e -> strike(level, e, 1.6));
				} else if (tickCount < delay() && tickCount % 16 == 0) {
					float grown = (float) tickCount / delay();
					sound(level, position(), SoundEvents.BLAZE_BURN, 4, 0.5F + grown);
					sound(level, position(), SoundEvents.RESPAWN_ANCHOR_CHARGE, 4, 0.5F + grown);
				}
			}
		}
	}

	private void breathe(ServerLevel level) {
		if (tickCount < delay()) {
			return;
		}
		float yaw = beamYaw(tickCount);
		double reach = beamReach(yaw);
		if (tickCount % 6 == 0) {
			sound(level, position().add(0, EffectMath.MOUTH_UP, 0), SoundEvents.BLAZE_SHOOT, 2.5F, 0.5F + random.nextFloat() * 0.2F);
		}
		for (LivingEntity e : near(level, EffectMath.BREATH_LENGTH + 10)) {
			if (EffectMath.breath(dx(e), dy(e), dz(e), half(e), yaw, beamMiddle(), reach)) {
				Integer last = lastHits.get(e.getId());
				if (last == null || tickCount - last >= BEAM_HIT_INTERVAL) {
					lastHits.put(e.getId(), tickCount);
					strike(level, e, 0.3);
				}
			}
		}
	}

	private void fly(ServerLevel level) {
		if (burst() >= 0) {
			return;
		}
		Vec3 from = position().add(flown(tickCount - 1));
		Vec3 to = position().add(flown(tickCount));
		boolean stop = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(3), owner::canHit)) {
			Vec3 middle = e.getBoundingBox().getCenter();
			double reach = 0.7 + Math.max(half(e), e.getBbHeight() / 2 * 0.8);
			if (EffectMath.toSegment(middle.x, middle.y, middle.z, from.x, from.y, from.z, to.x, to.y, to.z) < reach) {
				strike(level, e, 0.3);
				stop = true;
			}
		}
		if (stop) {
			entityData.set(BURST, tickCount);
			sound(level, to, SoundEvents.FIRECHARGE_USE, 0.8F, 1.3F);
		}
	}

	private boolean covered(LivingEntity e) {
		return level().clip(new ClipContext(position(), e.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
	}

	private void strike(ServerLevel level, LivingEntity target, double knockback) {
		if (damage > 0) {
			owner.strike(level, target, damage, knockback);
		}
	}

	private List<LivingEntity> near(ServerLevel level, double radius) {
		return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position(), radius * 2 + 2, Math.max(40, radius * 2), radius * 2 + 2), owner::canHit);
	}

	private double dx(Entity e) {
		return e.getX() - getX();
	}

	private double dy(Entity e) {
		return e.getY() - getY();
	}

	private double dz(Entity e) {
		return e.getZ() - getZ();
	}

	private static double half(Entity e) {
		return e.getBbWidth() / 2;
	}

	private void strikeSound(ServerLevel level) {
		boolean sun = style() == DragonKind.SOLARETH;
		switch (effectKind()) {
			case CIRCLE -> {
				if (extra() == 1) {
					sound(level, position(), SoundEvents.MACE_SMASH_GROUND, 2, sun ? 0.7F : 0.6F);
					return;
				}
				sound(level, position(), sun ? SoundEvents.DRAGON_FIREBALL_EXPLODE : SoundEvents.LIGHTNING_BOLT_IMPACT, 1.6F, sun ? 0.9F : 1.1F);
				sound(level, position(), sun ? SoundEvents.BLAZE_SHOOT : SoundEvents.TRIDENT_THUNDER.value(), 1.2F, sun ? 0.6F : 1.5F);
			}
			case LINE -> sound(level, position(), sun ? SoundEvents.DRAGON_FIREBALL_EXPLODE : SoundEvents.TRIDENT_THUNDER.value(), 2.5F, sun ? 0.8F : 1.6F);
			case DONUT -> sound(level, position(), sun ? SoundEvents.GENERIC_EXPLODE.value() : SoundEvents.LIGHTNING_BOLT_IMPACT, 4, 0.7F);
			case RING -> sound(level, position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 4, 0.6F);
			case NOVA -> {
				sound(level, position(), SoundEvents.GENERIC_EXPLODE.value(), 8, 0.5F);
				sound(level, position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 8, 0.7F);
			}
			case BEAM -> sound(level, position(), SoundEvents.ENDER_DRAGON_SHOOT, 4, 0.6F);
			case FEATHER -> { }
		}
	}

	private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
	}

	// ---- client: particles and shaking ----
	private void sparkle() {
		boolean sun = style() == DragonKind.SOLARETH;
		boolean strikes = tickCount == Math.max(1, delay()) && !harmless();
		switch (effectKind()) {
			case CIRCLE -> {
				if (strikes) {
					clientStrike.strike(position(), sun ? 0.7F : 1);
					for (int i = 0; i < 26; i++) {
						Vec3 p = onDisc(size());
						particle(i % 5 == 0 ? ParticleTypes.LARGE_SMOKE : spark(sun), p, 0.12, 0.25 + random.nextDouble() * 0.4);
					}
				} else if (tickCount < delay() && tickCount % 2 == 0) {
					particle(ember(sun), onDisc(size()), 0, 0.08);
				}
			}
			case LINE -> {
				Vec3 way = new Vec3(EffectMath.directionX(yaw()), 0, EffectMath.directionZ(yaw()));
				Vec3 side = new Vec3(way.z, 0, -way.x);
				int count = strikes ? (int) Math.min(50, length() * 1.5) : tickCount < delay() ? 1 : 0;
				for (int i = 0; i < count; i++) {
					Vec3 p = position().add(way.scale(random.nextDouble() * length())).add(side.scale((random.nextDouble() - 0.5) * size()));
					particle(strikes ? spark(sun) : ember(sun), p, strikes ? 0.15 : 0, strikes ? 0.3 : 0.08);
				}
				if (strikes) {
					clientStrike.strike(position().add(way.scale(length() / 2)), 0.9F);
				}
			}
			case DONUT -> {
				if (strikes) {
					clientStrike.strike(position(), 1.6F);
					for (int i = 0; i < 70; i++) {
						particle(spark(sun), onRing(Mth.lerp(random.nextDouble(), size(), length())), 0.1, 0.3 + random.nextDouble() * 0.3);
					}
				}
			}
			case RING -> {
				if (strikes) {
					clientStrike.strike(position(), 1.5F);
				}
				if (tickCount >= delay()) {
					for (int i = 0; i < 8; i++) {
						particle(i % 3 == 0 ? ParticleTypes.CLOUD : spark(sun), onRing(waveRadius(tickCount)), 0.03, 0.12);
					}
				}
			}
			case BEAM -> {
				if (tickCount >= delay()) {
					float yaw = beamYaw(tickCount);
					double reach = beamReach(yaw);
					Vec3 way = new Vec3(EffectMath.directionX(yaw), 0, EffectMath.directionZ(yaw));
					Vec3 mouth = position().add(EffectMath.mouthX(yaw, beamMiddle()), 0.2, EffectMath.mouthZ(yaw, beamMiddle()));
					for (int i = 0; i < 9; i++) {
						double along = EffectMath.BREATH_FLOOR + random.nextDouble() * Math.max(0, reach - EffectMath.BREATH_FLOOR);
						Vec3 p = mouth.add(way.scale(Math.min(along, reach)));
						particle(i % 4 == 0 ? ParticleTypes.LAVA : i % 4 == 1 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, p, 0.2, 0.15 + random.nextDouble() * 0.2);
					}
					if (tickCount % 4 == 0) {
						clientStrike.strike(position().add(way.scale(BREATH_SHAKE)), 0.35F);
					}
				}
			}
			case FEATHER -> {
				Vec3 p = position().add(flown(tickCount));
				if (burst() == -1) {
					particle(ParticleTypes.FLAME, p, 0.02, 0);
				} else if (tickCount <= burst() + 1) {
					for (int i = 0; i < 10; i++) {
						particle(ParticleTypes.FLAME, p, 0.14, 0.08);
					}
				}
			}
			case NOVA -> {
				if (strikes) {
					clientStrike.strike(position(), 4);
				} else if (tickCount < delay()) {
					// Sucks light in from all around.
					for (int i = 0; i < 6; i++) {
						Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(9 + random.nextDouble() * 5);
						Vec3 p = position().add(out);
						Vec3 in = out.scale(-0.08);
						level().addAlwaysVisibleParticle(ParticleTypes.FLAME, true, p.x, p.y, p.z, in.x, in.y, in.z);
					}
				}
			}
		}
	}

	private static ParticleOptions spark(boolean sun) {
		return sun ? ParticleTypes.FLAME : ParticleTypes.ELECTRIC_SPARK;
	}

	private static ParticleOptions ember(boolean sun) {
		return sun ? ParticleTypes.SMALL_FLAME : ParticleTypes.ELECTRIC_SPARK;
	}

	private Vec3 onDisc(double radius) {
		return onRing(Math.sqrt(random.nextDouble()) * radius);
	}

	private Vec3 onRing(double radius) {
		double angle = random.nextDouble() * Math.PI * 2;
		return position().add(Math.cos(angle) * radius, 0.15, Math.sin(angle) * radius);
	}

	private void particle(ParticleOptions particle, Vec3 at, double spread, double up) {
		level().addAlwaysVisibleParticle(particle, true, at.x, at.y, at.z, random.nextGaussian() * spread, up, random.nextGaussian() * spread);
	}

	// ---- entity ----
	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 200 * 200;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
