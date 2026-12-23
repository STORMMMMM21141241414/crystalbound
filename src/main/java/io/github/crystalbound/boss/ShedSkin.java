package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** An empty skin that Vipressa has left behind. Bursts into poison when somebody hits it. From half of her health on it moves and spits as well. */
public final class ShedSkin extends Monster {
	/** So long it opens up after it was left. */
	public static final int RISE = 10;
	private static final int LIFE = 500;
	/** Ticks between two attacks of one that moves. */
	private static final int EVERY = 90;
	private static final int BURST = 24;

	private static final EntityDataAccessor<Boolean> REAL = SynchedEntityData.defineId(ShedSkin.class, EntityDataSerializers.BOOLEAN);

	/** One of five that all look like the queen. */
	private boolean disguise;
	private Boss queen;
	private int first;
	private boolean moves;
	private boolean broken;

	public ShedSkin(EntityType<? extends ShedSkin> type, Level level) {
		super(type, level);
		xpReward = 0;
		setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	/** @param first ticks until its first attack, if it {@code moves} */
	void belongTo(Boss queen, boolean moves, int first) {
		this.queen = queen;
		this.moves = moves;
		this.first = first;
	}

	/** One of the five. The real one breathes and has a shadow. */
	void pretend(Boss queen, boolean real) {
		this.queen = queen;
		disguise = true;
		entityData.set(REAL, real);
	}

	public boolean real() {
		return entityData.get(REAL);
	}

	public boolean disguised() {
		return disguise;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(REAL, false);
	}

	boolean isSkinOf(Boss boss) {
		return queen == boss;
	}

	public boolean moves() {
		return moves;
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level) || isRemoved()) {
			return;
		}
		if (queen == null || queen.isRemoved() || queen.isDeadOrDying() || queen.move() == VipressaFight.Move.NEST || tickCount > LIFE) {
			crumble(level);
			return;
		}
		if (disguise) {
			if (queen.move() != VipressaFight.Move.FIVE) {
				crumble(level);
			} else if (queen.fight().target != null) {
				turn(BossFight.yaw(queen.fight().target.position().subtract(position())));
			}
			return;
		}
		LivingEntity victim = queen.fight().target;
		if (!moves || victim == null) {
			return;
		}
		Vec3 way = victim.position().subtract(position()).multiply(1, 0, 1);
		turn(BossFight.yaw(way));
		if (tickCount > RISE && way.length() > 9) {
			Vec3 step = way.normalize().scale(0.09);
			setPos(getX() + step.x, getY(), getZ() + step.z);
		}
		int age = tickCount - first;
		if (age >= 0 && age % EVERY == 0) {
			((VipressaFight) queen.fight()).skinAttack(this, victim, way.length() < 13);
		}
	}

	private void turn(float yaw) {
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	/** The first hit shows whoever stands here that this is not her. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() == queen || source.getEntity() == null || broken || queen == null) {
			return false;
		}
		broken = true;
		if (real()) {
			((VipressaFight) queen.fight()).found();
			return true;
		}
		((VipressaFight) queen.fight()).burst(this, BURST);
		crumble(level);
		return true;
	}

	private void crumble(ServerLevel level) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BIRCH_LOG.defaultBlockState()), true, true, getX(), getY() + 4, getZ(), 160, 1.6, 2.6, 1.6, 0.05);
		level.playSound(null, blockPosition(), ModSounds.SKIN_BREAK, getSoundSource(), 2.5F, 0.9F + random.nextFloat() * 0.2F);
		discard();
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
