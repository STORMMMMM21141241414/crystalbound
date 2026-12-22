package io.github.crystalbound.boss;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.Progression;
import io.github.crystalbound.Teams;
import io.github.crystalbound.entity.PalEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** One of the two dragons. It ignores the usual physics: {@link DragonFight} moves it and decides what it does. */
public final class DragonBoss extends Monster {
	public static final int LEVEL = 50;
	public static final int EXPERIENCE = 1000;
	private static final double HEALTH = 1000;
	private static final float COMPANION_DAMAGE = 0.4F;
	private static final int MOVE_BITS = 5;
	/** Number of the move, then one bit for mirrored, then a counter, so that a repeated move starts again. */
	/** World time at which the move began. Has to come before {@link #MOVE}, so that it is there when the move arrives. */
	private static final EntityDataAccessor<Integer> MOVE_START = SynchedEntityData.defineId(DragonBoss.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(DragonBoss.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(DragonBoss.class, EntityDataSerializers.BOOLEAN);

	private final DragonKind kind;
	private final ServerBossEvent bar;
	private final DragonFight fight = new DragonFight(this);
	private int current;
	private int currentStart;
	private int previous;
	private int previousStart;
	private DamageSource killedBy;

	public DragonBoss(EntityType<? extends DragonBoss> type, Level level, DragonKind kind) {
		super(type, level);
		this.kind = kind;
		noPhysics = true;
		setNoGravity(true);
		setPersistenceRequired();
		xpReward = 400;
		lookControl = new LookControl(this) {
			@Override
			public void tick() {
			}
		};
		bar = new ServerBossEvent(Mth.createInsecureUUID(random), Component.translatable("hud.crystalbound.name_level", type.getDescription(), LEVEL),
				kind == DragonKind.SOLARETH ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_12);
		bar.setDarkenScreen(kind == DragonKind.NOCTYRR);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.ARMOR, 10).add(Attributes.ARMOR_TOUGHNESS, 6)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(MOVE_START, 0);
		data.define(MOVE, 0);
		data.define(ENRAGED, false);
	}

	// ---- What the client shows ----
	public DragonKind kind() {
		return kind;
	}

	public DragonMove move() {
		return moveOf(current);
	}

	public boolean mirrored() {
		return mirrored(current);
	}

	/** Ticks since the move began. */
	public float moveTime(float partialTick) {
		return tickCount - currentStart + partialTick;
	}

	public DragonMove previousMove() {
		return moveOf(previous);
	}

	public boolean previousMirrored() {
		return mirrored(previous);
	}

	/** Keeps counting after the move has ended. */
	public float previousMoveTime(float partialTick) {
		return tickCount - previousStart + partialTick;
	}

	public boolean enraged() {
		return entityData.get(ENRAGED);
	}

	void setEnraged(boolean enraged) {
		entityData.set(ENRAGED, enraged);
	}

	private static DragonMove moveOf(int data) {
		return DragonMove.values()[data & (1 << MOVE_BITS) - 1];
	}

	private static boolean mirrored(int data) {
		return (data >> MOVE_BITS & 1) == 1;
	}

	void play(DragonMove move, boolean mirrored) {
		int counter = (entityData.get(MOVE) >> MOVE_BITS + 1) + 1 & 0xFFFF;
		entityData.set(MOVE_START, (int) level().getGameTime());
		entityData.set(MOVE, counter << MOVE_BITS + 1 | (mirrored ? 1 << MOVE_BITS : 0) | move.ordinal());
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (MOVE.equals(accessor)) {
			previous = current;
			previousStart = currentStart;
			current = entityData.get(MOVE);
			// Somebody who comes later joins in the middle of the move.
			int late = (int) level().getGameTime() - entityData.get(MOVE_START);
			currentStart = tickCount - (level().isClientSide() && late > 5 ? late : 0);
		}
	}

	// ---- Hitting and being hit ----
	public boolean canHit(LivingEntity target) {
		return target.isAlive() && (target instanceof Player player ? !player.isCreative() && !player.isSpectator() : target instanceof PalEntity pal && pal.isTame());
	}

	/** A hit by this dragon or one of its effects. Without damage nothing happens, for effects that only warn. */
	public boolean strike(ServerLevel level, LivingEntity target, float damage, double knockback) {
		if (damage <= 0 || !canHit(target) || !target.hurtServer(level, damageSources().mobAttack(this), target instanceof PalEntity ? damage * COMPANION_DAMAGE : damage)) {
			return false;
		}
		push(target, knockback);
		return true;
	}

	/** Away from the dragon. */
	void push(LivingEntity target, double strength) {
		if (strength > 0) {
			target.knockback(strength, getX() - target.getX(), getZ() - target.getZ());
			// Heavy blows also lift off the ground.
			target.push(0, Math.min(0.4, strength * 0.22), 0);
			target.hurtMarked = true;
		}
	}

	private boolean helpless() {
		return move() == DragonMove.STAGGER || move() == DragonMove.STUNNED;
	}

	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.isInvulnerableTo(level, source);
		}
		return move() == DragonMove.AWAKEN || !(source.getEntity() instanceof LivingEntity) || source.getEntity() == this || super.isInvulnerableTo(level, source);
	}

	private record Hit(int tick, float damage) {
	}

	private final Map<UUID, Hit> hits = new HashMap<>();

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			damage *= AttackChoice.damageFactor(helpless(), fight.playerCount());
		}
		if (source.is(DamageTypeTags.BYPASSES_COOLDOWN) || source.getEntity() == null) {
			return super.hurtServer(level, source, damage);
		}
		// Everybody has their own pause between two hits. Otherwise friends would only take each other's hits away.
		Hit before = hits.get(source.getEntity().getUUID());
		boolean soon = before != null && tickCount - before.tick < 10;
		invulnerableTime = soon ? 20 - (tickCount - before.tick) : 0;
		lastHurt = soon ? before.damage : 0;
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			hits.put(source.getEntity().getUUID(), new Hit(soon ? before.tick : tickCount, damage));
		}
		return hurt;
	}

	@Override
	public void die(DamageSource source) {
		if (level() instanceof ServerLevel && !dead) {
			killedBy = source;
			play(DragonMove.DEATH, false);
			for (ServerPlayer player : fight.participants()) {
				Progression.addExperience(player, EXPERIENCE);
				PalEntity helper = Teams.active(player);
				if (helper != null) {
					helper.addPalExperience(EXPERIENCE / 2);
				}
			}
		}
		super.die(source);
	}

	/** Everything drops when the dragon vanishes, not when it starts to fall. */
	@Override
	protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
	}

	@Override
	protected void tickDeath() {
		deathTime++;
		if (level() instanceof ServerLevel level) {
			bar.setProgress(0);
			fight.fall(deathTime);
			if (move() != DragonMove.DEATH) {
				play(DragonMove.DEATH, false);
			}
			if (deathTime == (kind == DragonKind.SOLARETH ? 73 : 83)) {
				sound(ModSounds.SHOCKWAVE, 0.8F);
				fight.wreckage(level).crater(position(), 7, 1, 30);
			}
			if (deathTime >= DragonMove.DEATH.length(kind) && !isRemoved()) {
				sound(kind == DragonKind.SOLARETH ? ModSounds.NOVA : ModSounds.OVERLOAD, 0.9F);
				level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, getX(), getY() + 3, getZ(), 6, 3, 2, 3, 0);
				level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, getX(), getY() + 1, getZ(), 60, 3, 1, 3, 0.03);
				fight.wreckage(level).crater(position(), 8, 2, 45);
				super.dropAllDeathLoot(level, killedBy != null ? killedBy : damageSources().generic());
				level.broadcastEntityEvent(this, (byte) 60);
				remove(RemovalReason.KILLED);
			}
		}
	}

	// ---- Weight ----
	private double walked;

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			feelWeight();
		} else {
			// Time stands still for it while nobody is near.
			entityData.set(MOVE_START, (int) level().getGameTime() - (tickCount - currentStart));
		}
	}

	/** On the client: steps shake the ground, and so do the great moments of the animations. */
	private void feelWeight() {
		DragonMove move = move();
		int age = (int) moveTime(0);
		if (move == DragonMove.IDLE || move == DragonMove.CHARGE) {
			walked += Math.min(2, Math.hypot(getX() - xo, getZ() - zo));
			double stride = move == DragonMove.CHARGE ? 7 : 5;
			if (walked > stride) {
				walked = 0;
				level().playLocalSound(getX(), getY(), getZ(), ModSounds.STEP, getSoundSource(), 4, 0.9F + random.nextFloat() * 0.2F, false);
				BossEffect.clientStrike.strike(position(), move == DragonMove.CHARGE ? 1.1F : 0.45F);
				dust(12, 0.1);
			}
		}
		boolean sun = kind == DragonKind.SOLARETH;
		if (move == DragonMove.ROAR && age >= 24 && age < 48 && age % 3 == 0) {
			BossEffect.clientStrike.strike(position(), 1.4F);
			dust(16, 0.45);
		} else if (move == DragonMove.AWAKEN && (age == (sun ? 62 : 40) || age == 68)) {
			BossEffect.clientStrike.strike(position(), 2.2F);
			dust(60, 0.5);
		} else if (move == DragonMove.TAKEOFF && age == 15) {
			dust(60, 0.55);
		} else if (move == DragonMove.DEATH && (age == (sun ? 73 : 83) || age == DragonMove.DEATH.length(kind) - 2)) {
			BossEffect.clientStrike.strike(position(), 4);
			dust(90, 0.6);
		}
	}

	/** Bits of the ground fly out in a ring. */
	private void dust(int count, double speed) {
		BlockPos below = BlockPos.containing(getX(), getY() - 0.5, getZ());
		var ground = level().getBlockState(below);
		for (int i = 0; i < count; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double x = Math.cos(angle);
			double z = Math.sin(angle);
			var particle = i % 2 == 0 && !ground.isAir() ? new BlockParticleOption(ParticleTypes.BLOCK, ground) : ParticleTypes.CAMPFIRE_COSY_SMOKE;
			double push = particle == ParticleTypes.CAMPFIRE_COSY_SMOKE ? speed * 0.4 : speed;
			level().addAlwaysVisibleParticle(particle, true, getX() + x * 3, getY() + 0.3, getZ() + z * 3, x * push, 0.05 + speed * 0.1, z * push);
		}
	}

	@Override
	protected boolean isAlwaysExperienceDropper() {
		return true;
	}

	// ---- Fight ----
	/** Called by the altar. The middle of the arena is {@code center} on the fighting ground. */
	void enterArena(Vec3 center, boolean paid) {
		fight.enterArena(center, paid);
	}

	public DragonFight fight() {
		return fight;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		bar.setProgress(getHealth() / getMaxHealth());
		fight.tick(level);
	}

	/** All players are gone: the dragon leaves and gives the sigil back. */
	void leave(ServerLevel level, Vec3 altar, boolean paid) {
		if (paid) {
			ItemEntity sigil = new ItemEntity(level, altar.x, altar.y, altar.z, new ItemStack(kind == DragonKind.SOLARETH ? ModItems.SUN_SIGIL : ModItems.STORM_SIGIL), 0, 0.1, 0);
			sigil.setUnlimitedLifetime();
			level.addFreshEntity(sigil);
		}
		discard();
	}

	void roar(float pitch) {
		sound(kind == DragonKind.SOLARETH ? ModSounds.SOLARETH_ROAR : ModSounds.NOCTYRR_ROAR, pitch);
	}

	void sound(SoundEvent sound, float pitch) {
		level().playSound(null, getX(), getY(0.6), getZ(), sound, getSoundSource(), 6, pitch);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.DRAGON_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.DRAGON_DEATH;
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		bar.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bar.removePlayer(player);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		fight.save(output);
	}

	/** An interrupted fight does not go on: without an arena it starts again, in an arena the dragon leaves. */
	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		fight.load(input);
		if (getHealth() > 0) {
			setHealth(getMaxHealth());
		}
	}

	// ---- No ordinary mob ----
	@Override
	protected BodyRotationControl createBodyControl() {
		return new BodyRotationControl(this) {
			@Override
			public void clientTick() {
				yBodyRot = getYRot();
			}
		};
	}

	@Override
	public void travel(Vec3 input) {
	}

	@Override
	public void checkDespawn() {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity entity) {
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public boolean startRiding(Entity vehicle, boolean force, boolean sendEvent) {
		return false;
	}

	@Override
	public void makeStuckInBlock(net.minecraft.world.level.block.state.BlockState state, Vec3 speed) {
	}

	@Override
	protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
	}
}
