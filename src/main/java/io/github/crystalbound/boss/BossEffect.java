package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
		/** size: radius, extra: 1 for a blow of the boss itself, which does not come from the sky. */
		CIRCLE,
		/** size: width, length, yaw, extra: 1 for a lance that starts between the prongs of the tail. */
		LINE,
		/** size: speed, length: largest radius, extra: 1 for the small wave of a blow, which already has its own blast, 2 for a wave without a blast. */
		RING,
		/** size: inner radius, length: outer radius. */
		DONUT,
		/** yaw: first, extra: last direction, length: duration. */
		BEAM,
		/** size: speed, yaw, extra: pitch in degrees, down is positive. */
		FEATHER,
		/** size: radius of the explosion. */
		NOVA,
		/** size: radius, length: how long the light stays after the strike. */
		PILLAR,
		/** size: radius, length: how long the puddle stays, yaw: direction of the flight, extra: its length. */
		SPIT,
		/** size: radius, length: duration. Where and when its bolts strike follows from {@link #stormSeed()}. */
		TEMPEST,
		/** yaw: first, extra: last direction, length: duration. The rest is {@link EffectMath#jet}. */
		JET,
		/** Something that stands there and does nothing. extra: 0 for a mirror, 1 for a shadow, length: how long it stays. */
		PROP,
		/** Ghosts that run along a lane, size: width, length, yaw, extra: ticks from the first one at its beginning to the last one at its end. */
		HERD
	}

	/** Called on the client when something hits: where, and how strong (1 is a lightning bolt). Set by the renderer. */
	public interface StrikeListener {
		void strike(Vec3 where, float strength);
	}

	public static StrikeListener clientStrike = (where, strength) -> { };
	/** Draws the warning on the ground, called every tick on the client. */
	public static java.util.function.Consumer<BossEffect> clientMark = effect -> { };

	/** How long strikes stay visible. */
	public static final int STRIKE_TICKS = 12;
	public static final int NOVA_TICKS = 18;
	/** Fire and smoke above the place that was hit. */
	public static final int BLAST_TICKS = 44;
	/** Craters go on smoking. */
	private static final int SMOKE_TICKS = 160;
	private static final int FEATHER_LIFE = 60;
	/** The blizzard gathers this high above the ground. */
	static final double NOVA_UP = 8;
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
	/** Marked red: no shield helps against it. */
	private static final EntityDataAccessor<Boolean> UNBLOCKABLE = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.BOOLEAN);
	/** Without damage it is only a warning, for example for the path of a dive. */
	private static final EntityDataAccessor<Boolean> HARMLESS = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.BOOLEAN);
	/** Age at which a feather hit something, or -1. */
	private static final EntityDataAccessor<Integer> BURST = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.INT);

	private static final EntityDataAccessor<Integer> TELL = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> START = SynchedEntityData.defineId(BossEffect.class, EntityDataSerializers.INT);

	private Boss owner;
	private float damage;
	private final Map<Integer, Integer> lastHits = new HashMap<>();

	public BossEffect(EntityType<? extends BossEffect> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	// ---- making them ----
	public static BossEffect circle(Boss owner, Vec3 ground, float radius, int delay, float damage) {
		return circle(owner, ground, radius, delay, damage, false);
	}

	public static BossEffect circle(Boss owner, Vec3 ground, float radius, int delay, float damage, boolean unblockable) {
		return spawn(owner, Kind.CIRCLE, ground, delay, damage, radius, 0, 0, owner.move().blow() ? 1 : 0, unblockable);
	}

	public static BossEffect line(Boss owner, Vec3 ground, float yaw, float length, float width, int delay, float damage) {
		return spawn(owner, Kind.LINE, ground, delay, damage, width, length, yaw, owner.move() == DragonMove.LANCE ? 1 : 0);
	}

	/** {@code speed} in blocks per tick. */
	public static BossEffect ring(Boss owner, Vec3 ground, float speed, float maxRadius, int delay, float damage) {
		return spawn(owner, Kind.RING, ground, delay, damage, speed, maxRadius, 0, 0);
	}

	/** A wave alone, without the blast in its middle. */
	public static BossEffect wave(Boss owner, Vec3 ground, float speed, float maxRadius, int delay, float damage) {
		return spawn(owner, Kind.RING, ground, delay, damage, speed, maxRadius, 0, 2);
	}

	/** {@code middle}: where the boss looks. Turns from its left to its right, or the other way round if the move is mirrored. */
	public static BossEffect jet(Boss owner, Vec3 ground, float middle, int delay, int duration, float damage) {
		float side = EffectMath.jet(owner.bossKind()).side() * (owner.mirrored() ? 1 : -1);
		return spawn(owner, Kind.JET, ground, delay, damage, 1, duration, middle + side, middle - side);
	}

	public static BossEffect prop(Boss owner, Vec3 ground, int kind, int stay) {
		return spawn(owner, Kind.PROP, ground, 0, 0, 1, stay, 0, kind);
	}

	/** @param run how many ticks it takes until all of them are through */
	public static BossEffect herd(Boss owner, Vec3 ground, float yaw, float length, float width, int delay, int run, float damage) {
		return spawn(owner, Kind.HERD, ground, delay, damage, width, length, yaw, run);
	}

	/** A blow of the boss with the small wave that runs out from it. */
	public static void blow(Boss owner, Vec3 ground, float radius, int delay, float damage) {
		circle(owner, ground, radius, delay, damage);
		spawn(owner, Kind.RING, ground, delay, damage * 0.4F, 0.6F, radius + 8, 0, 1);
	}

	public static BossEffect donut(Boss owner, Vec3 ground, float inner, float outer, int delay, float damage, boolean unblockable) {
		return spawn(owner, Kind.DONUT, ground, delay, damage, inner, outer, 0, 0, unblockable);
	}

	/** Sweeps evenly from one direction to the other, not over the shorter way around. */
	public static BossEffect beam(Boss owner, float fromYaw, float toYaw, int delay, int duration, float damage) {
		return spawn(owner, Kind.BEAM, owner.position(), delay, damage, 0, duration, fromYaw, toYaw);
	}

	public static BossEffect feather(Boss owner, Vec3 origin, Vec3 direction, float speed, float damage) {
		float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
		return spawn(owner, Kind.FEATHER, origin, 0, damage, speed, 0, yaw, pitch);
	}

	/** Never blockable. */
	public static BossEffect nova(Boss owner, Vec3 center, float radius, int delay, float damage) {
		return spawn(owner, Kind.NOVA, center, delay, damage, radius, 0, 0, 0, true);
	}

	/** Strikes like a circle and then stays for a while as a burning column. */
	public static BossEffect pillar(Boss owner, Vec3 ground, float radius, int delay, int stay, float damage, boolean unblockable) {
		return spawn(owner, Kind.PILLAR, ground, delay, damage, radius, stay, 0, 0, unblockable);
	}

	public static BossEffect tempest(Boss owner, Vec3 ground, float radius, int duration, float damage) {
		return spawn(owner, Kind.TEMPEST, ground, 0, damage, radius, duration, 0, 0);
	}

	/** A ball of mud that flies from {@code mouth} in a high arc, bursts on the mark and leaves a puddle for {@code stay} ticks. */
	public static BossEffect spit(Boss owner, Vec3 mouth, Vec3 ground, float radius, int flight, int stay, float damage) {
		Vec3 way = ground.subtract(mouth);
		return spawn(owner, Kind.SPIT, ground, flight, damage, radius, stay, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) way.horizontalDistance());
	}

	private static BossEffect spawn(Boss owner, Kind kind, Vec3 pos, int delay, float damage, float size, float length, float yaw, float extra) {
		return spawn(owner, kind, pos, delay, damage, size, length, yaw, extra, false);
	}

	private static BossEffect spawn(Boss owner, Kind kind, Vec3 pos, int delay, float damage, float size, float length, float yaw, float extra, boolean unblockable) {
		BossEffect effect = new BossEffect(ModEntities.BOSS_EFFECT, owner.level());
		effect.owner = owner;
		effect.damage = damage;
		SynchedEntityData data = effect.entityData;
		data.set(KIND, kind.ordinal());
		data.set(STYLE, owner.fight().look().ordinal());
		// The warning belongs to the animation, also if that is played faster or slower.
		data.set(DELAY, Math.round(delay / owner.pace()));
		data.set(TELL, owner.fight().tell(owner.move()).ordinal());
		data.set(SIZE, size);
		data.set(LENGTH, kind == Kind.BEAM || kind == Kind.JET ? length / owner.pace() : length);
		data.set(YAW, yaw);
		data.set(EXTRA, extra);
		data.set(HARMLESS, damage <= 0);
		data.set(UNBLOCKABLE, unblockable);
		data.set(START, (int) owner.level().getGameTime());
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
		data.define(UNBLOCKABLE, false);
		data.define(BURST, -1);
		data.define(START, 0);
		data.define(TELL, 0);
	}

	// ---- numbers for hitting and drawing ----
	public Kind effectKind() {
		return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
	}

	/** Whose attack it is, for colours and sounds. */
	public BossKind style() {
		return BossKind.values()[Math.floorMod(entityData.get(STYLE), BossKind.values().length)];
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

	public boolean unblockable() {
		return entityData.get(UNBLOCKABLE);
	}

	public Tell tell() {
		return Tell.values()[Math.floorMod(entityData.get(TELL), Tell.values().length)];
	}

	/** Announces itself in another way than the rest of the move. */
	public BossEffect tell(Tell tell) {
		entityData.set(TELL, tell.ordinal());
		return this;
	}

	public int burst() {
		return entityData.get(BURST);
	}

	public int stormSeed() {
		return getId() * 31 + 7;
	}

	private Vec3 bolt(int n) {
		return position().add(EffectMath.tempestX(stormSeed(), n, size()), 0, EffectMath.tempestZ(stormSeed(), n, size()));
	}

	/** Radius of the column while it stays. */
	public float columnRadius() {
		return size() * 0.6F;
	}

	/** From the first ghost to the last one. */
	public static final float HERD_DEPTH = 12;

	/** How far the first ghost of a herd has come. */
	public float herdFront(float age) {
		return (age - delay()) / Math.max(1, extra()) * (length() + HERD_DEPTH);
	}

	private boolean trampled(double x, double y, double z, double half, int age) {
		double along = x * EffectMath.directionX(yaw()) + z * EffectMath.directionZ(yaw());
		double front = herdFront(age);
		return age >= delay() && along < front + 1 && along > front - HERD_DEPTH && EffectMath.line(x, y, z, half, yaw(), length(), size());
	}

	/** For tests: whether somebody with these feet would be hit {@code ahead} ticks from now by what is already announced. */
	public boolean threatens(Vec3 feet, double half, int ahead) {
		if (harmless()) {
			return false;
		}
		int age = tickCount + ahead;
		boolean strikes = age == Math.max(1, delay());
		double x = feet.x - getX();
		double y = feet.y - getY();
		double z = feet.z - getZ();
		return switch (effectKind()) {
			case CIRCLE, SPIT -> strikes && EffectMath.circle(x, y, z, half, size());
			case LINE -> strikes && EffectMath.line(x, y, z, half, yaw(), length(), size());
			case DONUT -> strikes && EffectMath.donut(x, y, z, size(), length());
			case JET -> age >= delay() - 1 && age <= delay() + length() + 1 && EffectMath.jet(EffectMath.jet(style()), x, y, z, half + 0.4, beamYaw(age), jetReach(beamYaw(age)));
			case HERD -> trampled(x, y, z, half, age - 1) || trampled(x, y, z, half, age + 1);
			case RING -> age >= delay() - 1 && waveRadius(age) <= length() + size() && EffectMath.wave(x, y, z, half + 0.3, waveRadius(age), y);
			case PILLAR -> strikes && EffectMath.circle(x, y, z, half, size()) || age > delay() && age <= delay() + length() && EffectMath.circle(x, y, z, half, columnRadius());
			case TEMPEST -> {
				for (int n = 0; n < EffectMath.TEMPEST_BOLTS; n++) {
					// Only what already has its mark.
					if (ahead <= EffectMath.TEMPEST_WARNING && EffectMath.tempestTick(n, length()) == age
							&& EffectMath.circle(feet.x - bolt(n).x, y, feet.z - bolt(n).z, half, EffectMath.TEMPEST_HIT)) {
						yield true;
					}
				}
				yield false;
			}
			default -> false;
		};
	}

	/** Some place that will be hit. */
	Vec3 sample(net.minecraft.util.RandomSource random) {
		double angle = random.nextDouble() * Math.PI * 2;
		double far = Math.sqrt(random.nextDouble());
		return switch (effectKind()) {
			case CIRCLE, SPIT, PILLAR, NOVA -> position().add(Math.cos(angle) * far * size(), 0, Math.sin(angle) * far * size());
			case DONUT -> {
				double radius = Math.sqrt(size() * size() + random.nextDouble() * (length() * length() - size() * size()));
				yield position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
			}
			case LINE, HERD -> along(yaw(), random.nextDouble() * length(), (random.nextDouble() - 0.5) * size());
			case JET -> {
				EffectMath.Jet jet = EffectMath.jet(style());
				yield along(Mth.lerp(random.nextFloat(), yaw(), extra()), Mth.lerp(random.nextDouble(), jet.near(), jet.reach()), 0);
			}
			case BEAM -> along(yaw(), 6 + random.nextDouble() * 20, 0);
			case TEMPEST -> bolt(random.nextInt(EffectMath.TEMPEST_BOLTS));
			case RING -> position().add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3);
			case FEATHER, PROP -> position();
		};
	}

	private Vec3 along(float yaw, double along, double across) {
		double x = EffectMath.directionX(yaw);
		double z = EffectMath.directionZ(yaw);
		return position().add(x * along + z * across, 0, z * along - x * across);
	}

	/** Whether something that players have built is hit right now. */
	private boolean crushes(Vec3 block) {
		return switch (effectKind()) {
			case NOVA -> tickCount == Math.max(1, delay()) && block.distanceTo(position()) < size();
			case BEAM -> tickCount >= delay() && EffectMath.breath(block.x - getX(), Math.min(1, block.y - getY()), block.z - getZ(), 0.5, beamYaw(tickCount), beamMiddle(), EffectMath.BREATH_LENGTH);
			case FEATHER -> block.distanceTo(position().add(flown(tickCount))) < 1 + size();
			// A tower falls with its lowest block.
			case RING -> tickCount >= delay() && waveRadius(tickCount) <= length() + size() && block.y - getY() < 4 && Math.abs(Math.hypot(block.x - getX(), block.z - getZ()) - waveRadius(tickCount)) < 1.3;
			default -> threatens(block.subtract(0, 0.5, 0), 0.5, 0);
		};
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

	/** Where the ball of mud is while it flies, in the world. */
	public Vec3 mud(float age) {
		double t = Mth.clamp(age / Math.max(1, delay()), 0, 1);
		double back = extra() * (1 - t);
		return position().add(-EffectMath.directionX(yaw()) * back, EffectMath.spitHeight(t, extra(), EffectMath.spitUp(style())), -EffectMath.directionZ(yaw()) * back);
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

	/** How far a jet gets before a pillar stops it, from its pivot. */
	public double jetReach(float yaw) {
		EffectMath.Jet jet = EffectMath.jet(style());
		Vec3 way = new Vec3(EffectMath.directionX(yaw), 0, EffectMath.directionZ(yaw));
		Vec3 from = position().add(way.scale(jet.near())).add(0, EffectMath.BREATH_COVER, 0);
		HitResult hit = level().clip(new ClipContext(from, from.add(way.scale(jet.reach() - jet.near())), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		return hit.getType() == HitResult.Type.MISS ? jet.reach() : jet.near() + hit.getLocation().distanceTo(from);
	}

	/** Age at which nothing is left to see. */
	public int end() {
		return delay() + switch (effectKind()) {
			case CIRCLE, LINE, DONUT -> harmless() ? 0 : SMOKE_TICKS;
			case RING -> Math.max(BLAST_TICKS, (int) Math.ceil(length() / Math.max(0.05F, size())) + 1);
			case BEAM, JET, PROP -> (int) length();
			case HERD -> (int) extra() + 1;
			case FEATHER -> burst() >= 0 ? burst() + BURST_TICKS : FEATHER_LIFE;
			case NOVA -> BLAST_TICKS;
			case PILLAR -> Math.max(SMOKE_TICKS, (int) length() + 12);
			case TEMPEST -> (int) length() + 10;
			case SPIT -> Math.max(24, (int) length());
		};
	}

	// ---- life ----
	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide() && tickCount == 1 && level().getGameTime() - entityData.get(START) > 5) {
			// Somebody who comes later sees it as far as it is, not from the beginning.
			tickCount = (int) level().getGameTime() - entityData.get(START);
		}
		if (level() instanceof ServerLevel level) {
			// Time stands still for it while nobody is near.
			entityData.set(START, (int) level.getGameTime() - tickCount);
			boolean stopped = owner == null || owner.isRemoved() || owner.move().ordinal() == BossMove.DEATH
					// What has already struck may fade out, but a breath ends at once.
					|| owner.move().helpless() && (tickCount < delay() || effectKind() == Kind.BEAM || effectKind() == Kind.JET || effectKind() == Kind.PROP || effectKind() == Kind.TEMPEST);
			if (stopped || tickCount > end()) {
				discard();
				return;
			}
			if (tickCount == 1) {
				warn(level);
			}
			if (tickCount < delay()) {
				owner.fight().announce(level, this);
			}
			hit(level);
			destroy(level);
			if (!harmless()) {
				owner.fight().placed(level).smash(this::crushes);
			}
		} else {
			clientMark.accept(this);
			sparkle();
			if (effectKind() == Kind.CIRCLE || effectKind() == Kind.LINE || effectKind() == Kind.DONUT || effectKind() == Kind.PILLAR) {
				smoulder();
			}
		}
	}

	private void warn(ServerLevel level) {
		switch (effectKind()) {
			case CIRCLE, LINE, DONUT -> {
				if (delay() > 4 && owner.fight().wreckage(level).mayBeHeard(true)) {
					sound(level, position(), theme().warning(), 2.5F, 0.9F + random.nextFloat() * 0.2F);
				}
			}
			case NOVA -> sound(level, position(), style() == BossKind.HRIMGARD ? ModSounds.BLIZZARD : ModSounds.NOVA_CHARGE, 7, 1);
			case PILLAR -> {
				if (owner.fight().wreckage(level).mayBeHeard(true)) {
					sound(level, position(), ModSounds.SUN_WARNING, size() > 5 ? 6 : 3, size() > 5 ? 0.5F : 0.8F + random.nextFloat() * 0.2F);
				}
			}
			case TEMPEST -> sound(level, position(), ModSounds.TEMPEST, 7, Math.min(2, 172 / length()));
			case BEAM, JET, PROP, HERD, FEATHER, RING, SPIT -> { }
		}
	}

	private Theme theme() {
		return Theme.of(style());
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
			case PILLAR -> {
				boolean stays = tickCount > delay() && tickCount <= delay() + length();
				if (strikes || stays) {
					for (LivingEntity e : near(level, size())) {
						if (EffectMath.circle(dx(e), dy(e), dz(e), half(e), strikes ? size() : columnRadius())
								&& tickCount - lastHits.getOrDefault(e.getId(), -99) >= BEAM_HIT_INTERVAL) {
							lastHits.put(e.getId(), tickCount);
							owner.strike(level, e, strikes ? damage : damage * 0.35F, strikes ? 0.9 : 0.4, unblockable());
						}
					}
				}
			}
			case SPIT -> {
				if (strikes) {
					near(level, size()).stream().filter(e -> EffectMath.circle(dx(e), dy(e), dz(e), half(e), size())).forEach(e -> strike(level, e, 0.3));
				}
				if (tickCount > delay() && tickCount < delay() + length() && tickCount % 5 == 0) {
					near(level, size()).stream().filter(e -> dy(e) < 1 && EffectMath.circle(dx(e), dy(e), dz(e), 0, size())).forEach(e -> wade(level, e));
				}
			}
			case TEMPEST -> {
				for (int n = 0; n < EffectMath.TEMPEST_BOLTS; n++) {
					if (EffectMath.tempestTick(n, length()) != tickCount) {
						continue;
					}
					Vec3 at = bolt(n);
					near(level, size()).stream().filter(e -> EffectMath.circle(e.getX() - at.x, dy(e), e.getZ() - at.z, half(e), EffectMath.TEMPEST_HIT)).forEach(e -> strike(level, e, 0.4));
					if (n % 5 == 0) {
						sound(level, at, ModSounds.STORM_STRIKE, 3, 0.8F + random.nextFloat() * 0.5F);
					}
				}
			}
			case RING -> {
				if (tickCount >= delay() && waveRadius(tickCount) <= length() + size()) {
					float radius = waveRadius(tickCount);
					for (LivingEntity e : near(level, radius + 2)) {
						if (EffectMath.wave(dx(e), dy(e), dz(e), half(e), radius, jump(level, e)) && lastHits.put(e.getId(), tickCount) == null) {
							strike(level, e, 0.8);
						}
					}
				}
			}
			case BEAM -> breathe(level);
			case JET -> {
				if (tickCount >= delay()) {
					EffectMath.Jet jet = EffectMath.jet(style());
					float yaw = beamYaw(tickCount);
					double reach = jetReach(yaw);
					for (LivingEntity e : near(level, jet.reach() + 2)) {
						if (EffectMath.jet(jet, dx(e), dy(e), dz(e), half(e), yaw, reach) && tickCount - lastHits.getOrDefault(e.getId(), -99) >= BEAM_HIT_INTERVAL) {
							lastHits.put(e.getId(), tickCount);
							strike(level, e, style() == BossKind.KARKATHEL ? 0.9 : 0.3);
						}
					}
				}
			}
			case PROP -> { }
			case HERD -> {
				for (LivingEntity e : near(level, length())) {
					if (trampled(dx(e), dy(e), dz(e), half(e), tickCount) && lastHits.put(e.getId(), tickCount) == null) {
						strike(level, e, 1.1);
					}
				}
			}
			case FEATHER -> fly(level);
			case NOVA -> {
				if (strikes) {
					near(level, size()).stream().filter(e -> e.distanceToSqr(this) < size() * size() && !covered(e)).forEach(e -> strike(level, e, 1.6));
				}
			}
		}
	}

	/** Somebody stands in what is left of a shot. */
	private void wade(ServerLevel level, LivingEntity e) {
		switch (style()) {
			case CINDRAK, MYCELIA -> {
				if (tickCount % 10 == 0) {
					owner.strike(level, e, damage * 0.35F, 0);
				}
			}
			case VIPRESSA -> {
				if (tickCount % 10 == 0) {
					owner.strike(level, e, damage * 0.3F, 0);
				}
				if (!e.hasEffect(MobEffects.POISON)) {
					e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0, false, true, true));
				}
			}
			// A net holds much tighter than mud.
			default -> e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 15, style() == BossKind.PRISMARA ? 4 : 2, false, false, true));
		}
	}

	/** What stays: craters, scorched ground and broken pillars. */
	private void destroy(ServerLevel level) {
		if (harmless() || owner.isRemoved()) {
			return;
		}
		Wreckage wreckage = owner.fight().wreckage(level);
		boolean strikes = tickCount == Math.max(1, delay());
		switch (effectKind()) {
			case CIRCLE -> {
				if (strikes) {
					// Wide blows only crack the ground, everything else digs.
					wreckage.crater(position(), size() * (size() > 8 ? 0.6 : 0.85), size() > 8 ? 0.6 : 2, size() > 8 ? 6 : 30);
				}
			}
			case LINE -> {
				if (strikes) {
					wreckage.trench(position(), new Vec3(EffectMath.directionX(yaw()), 0, EffectMath.directionZ(yaw())), style() == BossKind.SOLARETH ? 1 : 6, length(), size() * 0.7);
				}
			}
			case DONUT -> {
				if (strikes) {
					for (int i = 0; i < 12; i++) {
						wreckage.crater(onRing(Mth.lerp(random.nextDouble(), Math.max(10, size()), Math.min(44, length()))), 1.6 + random.nextDouble() * 1.4, 1.6, 35);
					}
				}
			}
			case RING -> {
				if (strikes && extra() == 0) {
					wreckage.crater(position(), 5.5, 1.6, 40);
				}
			}
			case BEAM -> {
				if (tickCount >= delay()) {
					float yaw = beamYaw(tickCount);
					double reach = beamReach(yaw);
					Vec3 mouth = position().add(EffectMath.mouthX(yaw, beamMiddle()), 0, EffectMath.mouthZ(yaw, beamMiddle()));
					Vec3 way = new Vec3(EffectMath.directionX(yaw), 0, EffectMath.directionZ(yaw));
					for (double along = EffectMath.BREATH_FLOOR + random.nextDouble() * 2; along < reach; along += 2.4) {
						wreckage.burn(mouth.add(way.scale(along)), 1.2);
					}
					if (tickCount % 5 == 0) {
						wreckage.crater(mouth.add(way.scale(Mth.lerp(random.nextDouble(), EffectMath.BREATH_FLOOR, Math.max(EffectMath.BREATH_FLOOR, reach)))), 2, 1.3, 30);
					}
				}
			}
			case NOVA -> {
				int after = tickCount - delay();
				if (after >= 0 && after < 12) {
					wreckage.burnRing(position(), after * 4, after * 4 + 4);
				}
				if (after == 12) {
					wreckage.breakTops(position());
				}
				if (after >= 1 && after <= 9) {
					wreckage.crater(onRing(8 + after * 4).with(net.minecraft.core.Direction.Axis.Y, owner.getY() - 9), 2 + random.nextDouble() * 1.5, 2, 45);
				}
			}
			case PILLAR -> {
				if (strikes) {
					wreckage.crater(position(), size() * 0.9, 2, 35);
				}
			}
			case TEMPEST -> {
				for (int n = 0; n < EffectMath.TEMPEST_BOLTS; n++) {
					if (EffectMath.tempestTick(n, length()) == tickCount) {
						wreckage.crater(bolt(n), 1.4, n % 3 == 0 ? 1.2 : 0, 14);
					}
				}
			}
			case SPIT -> {
				if (strikes) {
					wreckage.crater(position(), size() * 0.8, 0.8, 22);
				}
			}
			case JET -> {
				if (tickCount >= delay() && style() != BossKind.KARKATHEL) {
					float yaw = beamYaw(tickCount);
					Vec3 way = new Vec3(EffectMath.directionX(yaw), 0, EffectMath.directionZ(yaw));
					double start = EffectMath.jet(style()).near() + EffectMath.JET_FLOOR;
					for (double along = start + random.nextDouble() * 3; along < jetReach(yaw); along += 3.4) {
						wreckage.burn(position().add(way.scale(along)), 1.1);
					}
				}
			}
			case HERD -> {
				// Hoofprints.
				if (tickCount > delay() && tickCount % 4 == 0 && herdFront(tickCount) < length()) {
					Vec3 way = new Vec3(EffectMath.directionX(yaw()), 0, EffectMath.directionZ(yaw()));
					double across = (random.nextDouble() - 0.5) * size();
					wreckage.burn(position().add(way.scale(herdFront(tickCount))).add(way.z * across, 0, -way.x * across), 0.8);
				}
			}
			case FEATHER, PROP -> { }
		}
	}

	private void breathe(ServerLevel level) {
		if (tickCount < delay()) {
			return;
		}
		float yaw = beamYaw(tickCount);
		double reach = beamReach(yaw);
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
			sound(level, to, theme().strike(), 1.2F, 1.5F);
			owner.fight().wreckage(level).crater(to, 1.5, 1, 30);
		}
	}

	private boolean covered(LivingEntity e) {
		return level().clip(new ClipContext(position(), e.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
	}

	private void strike(ServerLevel level, LivingEntity target, double knockback) {
		if (damage > 0) {
			owner.strike(level, target, damage, knockback, unblockable());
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

	/** How far the feet are above the floor right below them. */
	private double jump(ServerLevel level, Entity e) {
		if (e.onGround()) {
			return 0;
		}
		Vec3 feet = e.position().add(0, 0.05, 0);
		HitResult hit = level.clip(new ClipContext(feet, feet.add(0, -4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		return hit.getType() == HitResult.Type.MISS ? 4 : feet.y - hit.getLocation().y;
	}

	private static double half(Entity e) {
		return e.getBbWidth() / 2;
	}

	private void strikeSound(ServerLevel level) {
		boolean sun = style() == BossKind.SOLARETH;
		boolean bog = style() == BossKind.GULGRATH;
		boolean dragon = sun || style() == BossKind.NOCTYRR;
		float pitch = 0.9F + random.nextFloat() * 0.2F;
		if ((effectKind() == Kind.CIRCLE || effectKind() == Kind.LINE || effectKind() == Kind.PILLAR && size() < 5) && !owner.fight().wreckage(level).mayBeHeard(false)) {
			return;
		}
		switch (effectKind()) {
			case CIRCLE -> {
				if (bog) {
					sound(level, position(), ModSounds.SPLAT, 4, pitch * 0.8F);
				} else if (extra() == 1) {
					sound(level, position(), ModSounds.SLAM, 4, sun ? pitch * 1.1F : pitch * 0.85F);
					if (!dragon) {
						sound(level, position(), theme().strike(), 2, pitch * 0.9F);
					}
				} else {
					sound(level, position(), theme().strike(), 3.5F, pitch);
				}
			}
			case LINE -> sound(level, position(), extra() == 1 ? ModSounds.LANCE : theme().strike(), 4, pitch);
			case DONUT -> {
				sound(level, position(), dragon ? ModSounds.OVERLOAD : theme().strike(), 7, dragon ? pitch : pitch * 0.7F);
				sound(level, position(), SoundEvents.GENERIC_EXPLODE.value(), 5, 0.6F);
			}
			case RING -> sound(level, position(), extra() == 2 ? theme().strike() : ModSounds.SHOCKWAVE, extra() == 1 ? 2.5F : 6, extra() == 1 ? pitch * 1.3F : pitch);
			case SPIT -> sound(level, position(), theme().splash(), 3, pitch * 1.1F);
			case JET -> sound(level, position(), theme().jet(), 6, 1);
			case NOVA -> {
				sound(level, position(), ModSounds.NOVA, 9, 1);
				sound(level, position(), SoundEvents.GENERIC_EXPLODE.value(), 8, 0.5F);
			}
			case BEAM -> sound(level, position().add(0, EffectMath.MOUTH_UP, 0), ModSounds.BREATH, 6, 1);
			case PILLAR -> {
				if (size() > 5) {
					sound(level, position(), ModSounds.GREAT_PILLAR, 9, 1);
					sound(level, position(), SoundEvents.GENERIC_EXPLODE.value(), 7, 0.55F);
				} else {
					sound(level, position(), ModSounds.SUN_PILLAR, 5, pitch);
				}
			}
			case FEATHER, TEMPEST, PROP, HERD -> { }
		}
	}

	private void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		if (owner != null && owner.isSilent()) {
			return;
		}
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
	}

	// ---- client: particles and shaking ----
	private void sparkle() {
		boolean strikes = tickCount == Math.max(1, delay()) && !harmless();
		switch (effectKind()) {
			case CIRCLE -> {
				if (strikes) {
					clientStrike.strike(position(), extra() == 1 ? 1.8F : 1.3F);
					blast();
					for (int i = 0; i < 40; i++) {
						Vec3 p = onDisc(size());
						particle(i % 5 == 0 ? ParticleTypes.LARGE_SMOKE : spark(), p, 0.12, 0.25 + random.nextDouble() * 0.4);
					}
				}
			}
			case LINE -> {
				Vec3 way = new Vec3(EffectMath.directionX(yaw()), 0, EffectMath.directionZ(yaw()));
				Vec3 side = new Vec3(way.z, 0, -way.x);
				int count = strikes ? (int) Math.min(50, length() * 1.5) : 0;
				for (int i = 0; i < count; i++) {
					Vec3 p = position().add(way.scale(random.nextDouble() * length())).add(side.scale((random.nextDouble() - 0.5) * size()));
					particle(spark(), p, 0.15, 0.3);
				}
				if (strikes) {
					clientStrike.strike(position().add(way.scale(length() / 2)), 1.5F);
					flash();
				}
			}
			case DONUT -> {
				if (strikes) {
					clientStrike.strike(position(), 2.6F);
					flash();
					for (int i = 0; i < 70; i++) {
						particle(spark(), onRing(Mth.lerp(random.nextDouble(), size(), length())), 0.1, 0.3 + random.nextDouble() * 0.3);
					}
				}
			}
			case RING -> {
				if (strikes && extra() != 1) {
					clientStrike.strike(position(), extra() == 2 ? 0.8F : 2.4F);
					if (extra() == 0) {
						blast();
					}
				}
				if (tickCount >= delay() && waveRadius(tickCount) <= length()) {
					for (int i = 0; i < 14; i++) {
						particle(i % 3 == 0 ? ParticleTypes.CLOUD : spark(), onRing(waveRadius(tickCount)), 0.03, 0.12);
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
					particle(spark(), p, 0.02, 0);
				} else if (tickCount <= burst() + 1) {
					for (int i = 0; i < 10; i++) {
						particle(spark(), p, 0.14, 0.08);
					}
				}
			}
			case SPIT -> {
				if (strikes) {
					clientStrike.strike(position(), 0.9F);
					for (int i = 0; i < 60; i++) {
						particle(spark(), onDisc(size()), 0.25, 0.3 + random.nextDouble() * 0.6);
					}
				} else if (tickCount < delay()) {
					Vec3 p = mud(tickCount);
					for (int i = 0; i < 4; i++) {
						particle(spark(), p, 0.06, 0);
					}
				} else if (tickCount % 6 == 0 && tickCount < delay() + length()) {
					particle(random.nextBoolean() && theme().wet() ? ParticleTypes.BUBBLE_POP : spark(), onDisc(size() * 0.8), 0.02, 0.05);
				}
			}
			case JET -> {
				if (tickCount >= delay()) {
					EffectMath.Jet jet = EffectMath.jet(style());
					float yaw = beamYaw(tickCount);
					Vec3 way = new Vec3(EffectMath.directionX(yaw), 0, EffectMath.directionZ(yaw));
					double reach = jetReach(yaw);
					for (int i = 0; i < 9; i++) {
						double along = Math.min(reach, jet.near() + EffectMath.JET_FLOOR + random.nextDouble() * jet.reach());
						double across = (random.nextDouble() * 2 - 1) * (jet.half() + jet.spread() * along);
						particle(i % 5 == 0 ? ParticleTypes.CLOUD : spark(), position().add(way.x * along + way.z * across, 0.4, way.z * along - way.x * across), 0.12, 0.1 + random.nextDouble() * 0.2);
					}
					if (tickCount % 4 == 0) {
						clientStrike.strike(position().add(way.scale(reach * 0.7)), 0.3F);
					}
				}
			}
			case HERD -> {
				if (tickCount >= delay()) {
					Vec3 way = new Vec3(EffectMath.directionX(yaw()), 0, EffectMath.directionZ(yaw()));
					for (int i = 0; i < 4; i++) {
						double along = herdFront(tickCount) - random.nextDouble() * HERD_DEPTH;
						double across = (random.nextDouble() - 0.5) * size();
						if (along > 0 && along < length()) {
							particle(i == 0 ? ParticleTypes.CLOUD : spark(), position().add(way.x * along + way.z * across, 0.2, way.z * along - way.x * across), 0.05, 0.08);
						}
					}
				}
			}
			case PROP -> {
				if (tickCount < 4 || tickCount > length() - 3) {
					for (int i = 0; i < 12; i++) {
						particle(spark(), onDisc(1).add(0, random.nextDouble() * 3, 0), 0.05, 0.05);
					}
				}
			}
			case PILLAR -> {
				boolean great = size() > 5;
				int after = tickCount - delay();
				if (strikes) {
					clientStrike.strike(position(), great ? 5 : 1.8F);
					blast();
					if (great) {
						flash();
					}
				} else if (after < 0) {
					// Sparks are drawn up into the light.
					particle(ParticleTypes.SMALL_FLAME, onDisc(size()), 0, 0.25);
				} else if (after <= length()) {
					for (int i = 0; i < (great ? 6 : 2); i++) {
						particle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.FLAME, onRing(size() * 0.8), 0.02, 0.35 + random.nextDouble() * 0.3);
					}
				} else if (after <= length() + 1) {
					clientStrike.strike(position(), great ? 1.5F : 0.7F);
					for (int i = 0; i < 25; i++) {
						particle(ParticleTypes.END_ROD, onDisc(size()).add(0, random.nextDouble() * 6, 0), 0.25, 0.1);
					}
				}
			}
			case TEMPEST -> {
				for (int n = 0; n < EffectMath.TEMPEST_BOLTS; n++) {
					if (EffectMath.tempestTick(n, length()) != tickCount) {
						continue;
					}
					Vec3 at = bolt(n);
					clientStrike.strike(at, 1);
					for (int i = 0; i < 5; i++) {
						particle(i == 0 ? ParticleTypes.LARGE_SMOKE : spark(), at, 0.25, 0.25);
					}
				}
				// Not with every bolt: at most two flashes in a second.
				if (tickCount % 12 == 0 && tickCount > EffectMath.TEMPEST_WARNING && tickCount < length()) {
					flash();
				}
			}
			case NOVA -> {
				if (strikes) {
					clientStrike.strike(position(), 6);
					flash();
				} else if (tickCount < delay()) {
					// Sucks light in from all around.
					for (int i = 0; i < 6; i++) {
						Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(9 + random.nextDouble() * 5);
						Vec3 p = position().add(out);
						Vec3 in = out.scale(-0.08);
						if (style() == BossKind.HRIMGARD) {
							// Snow drives over the whole arena, thicker and thicker.
							for (int n = 0; n < 1 + tickCount / 12; n++) {
								Vec3 flake = onRing(6 + 34 * random.nextDouble()).add(0, random.nextDouble() * 7 - NOVA_UP, 0);
								Vec3 way = flake.subtract(position()).multiply(1, 0, 1).normalize();
								level().addAlwaysVisibleParticle(n % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SNOWFLAKE, true, flake.x, flake.y, flake.z, -way.z * 0.9, -0.05, way.x * 0.9);
							}
						}
						level().addAlwaysVisibleParticle(spark(), true, p.x, p.y, p.z, in.x, in.y, in.z);
					}
				}
			}
		}
	}

	/** The sky lights up, unless the player has turned that off. */
	private void flash() {
		level().setSkyFlashTime(3);
	}

	/** Pieces of the ground and smoke that rises. */
	private void blast() {
		var ground = level().getBlockState(net.minecraft.core.BlockPos.containing(getX(), getY() - 0.5, getZ()));
		for (int i = 0; i < 50 && !ground.isAir(); i++) {
			particle(new BlockParticleOption(ParticleTypes.BLOCK, ground), onDisc(size()), 0.3, 0.5 + random.nextDouble() * 0.6);
		}
		particle(ParticleTypes.EXPLOSION_EMITTER, position().add(0, 1, 0), 0, 0);
	}

	/** What was hit goes on smoking and glowing. */
	private void smoulder() {
		int after = tickCount - delay();
		if (harmless() || after < 6 || after > SMOKE_TICKS || random.nextInt(SMOKE_TICKS) < after) {
			return;
		}
		Vec3 at = effectKind() == Kind.LINE
				? position().add(new Vec3(EffectMath.directionX(yaw()), 0, EffectMath.directionZ(yaw())).scale(length() * random.nextDouble()))
				: effectKind() == Kind.DONUT ? onRing(Mth.lerp(random.nextDouble(), Math.max(10, size()), Math.min(44, length()))) : onDisc(size() * 0.6);
		if (after % 4 == 0) {
			particle(ParticleTypes.CAMPFIRE_COSY_SMOKE, at, 0.008, 0.05);
		} else if (after % 3 == 0) {
			particle(style() == BossKind.SOLARETH ? ParticleTypes.LAVA : spark(), at, 0.1, 0.1);
		}
	}

	private ParticleOptions spark() {
		return random.nextInt(4) == 0 ? theme().other() : theme().spark();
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
