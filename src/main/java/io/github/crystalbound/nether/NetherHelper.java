package io.github.crystalbound.nether;

import io.github.crystalbound.boss.Boss;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A small slime of the Vatmother or a hound made of roots. Serves a boss, or for a while whoever wears the right thing. */
public final class NetherHelper extends Monster {
	private static final double SIGHT = 14;

	private Boss master;
	private LivingEntity friend;
	private int life = Integer.MAX_VALUE;
	/** Everything runs together here: it only goes there and hurts whoever is in the way. */
	private Vec3 goal;
	private float strength;

	public NetherHelper(EntityType<? extends NetherHelper> type, Level level) {
		super(type, level);
		xpReward = 0;
	}

	static AttributeSupplier.Builder attributes(double health, double speed) {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.1);
	}

	public boolean slime() {
		return getType() == NetherCreatures.VAT_SLIME;
	}

	/** Puts one into the world that belongs to a boss. */
	public static NetherHelper of(EntityType<NetherHelper> type, Boss master, Vec3 at) {
		NetherHelper helper = add(type, (ServerLevel) master.level(), at);
		helper.master = master;
		return helper;
	}

	/** Puts one into the world that fights for somebody. */
	public static NetherHelper of(EntityType<NetherHelper> type, LivingEntity friend, Vec3 at, int life) {
		NetherHelper helper = add(type, (ServerLevel) friend.level(), at);
		helper.friend = friend;
		helper.life = life;
		return helper;
	}

	private static NetherHelper add(EntityType<NetherHelper> type, ServerLevel level, Vec3 at) {
		NetherHelper helper = new NetherHelper(type, level);
		helper.snapTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360, 0);
		level.addFreshEntity(helper);
		level.sendParticles(helper.bits(), at.x, at.y + 0.5, at.z, 24, 0.4, 0.4, 0.4, 0.08);
		return helper;
	}

	public boolean serves(Boss boss) {
		return master == boss;
	}

	public boolean helps(LivingEntity player) {
		return friend == player;
	}

	/** Lets it run to a place and hurt whoever it meets on its way. */
	public void gather(Vec3 goal, float strength) {
		this.goal = goal;
		this.strength = strength;
	}

	public ParticleOptions bits() {
		return slime() ? ParticleTypes.ITEM_SLIME : new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.Items.CRIMSON_ROOTS);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level) || !isAlive()) {
			return;
		}
		boolean alone = friend != null ? !friend.isAlive() || friend.level() != level || tickCount > life : master == null || master.isRemoved() || master.isDeadOrDying();
		if (alone && tickCount > 5) {
			vanish(level);
			return;
		}
		if (goal != null) {
			gathering(level);
		} else if (tickCount % 10 == 0 && (getTarget() == null || !getTarget().isAlive() || friend == null)) {
			setTarget(prey(level));
		}
		if (slime() && onGround() && getDeltaMovement().horizontalDistanceSqr() > 0.004 && tickCount % 12 == 0) {
			// Slime does not walk, it hops.
			push(0, 0.32, 0);
			playSound(SoundEvents.SLIME_JUMP_SMALL, 0.5F, 1);
		}
	}

	private LivingEntity prey(ServerLevel level) {
		if (friend == null) {
			return level.getNearestPlayer(getX(), getY(), getZ(), 48, e -> e instanceof LivingEntity player && master.canHit(player));
		}
		return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SIGHT), e -> e instanceof Enemy && e.isAlive() && !(e instanceof NetherHelper other && other.friend != null)).stream()
				.min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
	}

	private void gathering(ServerLevel level) {
		setTarget(null);
		getNavigation().stop();
		Vec3 way = goal.subtract(position()).multiply(1, 0, 1);
		setDeltaMovement(way.normalize().scale(0.62).add(0, getDeltaMovement().y, 0));
		needsSync = true;
		level.sendParticles(bits(), getX(), getY() + 0.3, getZ(), 3, 0.3, 0.2, 0.3, 0.02);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35), master::canHit)) {
			master.strike(level, victim, strength, 0.6);
		}
		if (way.length() < 2.4) {
			vanish(level);
		}
	}

	private void vanish(ServerLevel level) {
		level.sendParticles(bits(), getX(), getY() + 0.5, getZ(), 30, 0.4, 0.4, 0.4, 0.1);
		discard();
	}

	/** The attacks of its master go through it, and so do those of its friend. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		Entity attacker = source.getEntity();
		return !(attacker instanceof Boss && friend == null) && (friend == null || attacker != friend) && super.hurtServer(level, source, damage);
	}

	@Override
	public boolean isAttackable() {
		return friend == null;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return slime() ? SoundEvents.SLIME_HURT_SMALL : SoundEvents.NETHER_WOOD_HIT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return slime() ? SoundEvents.SLIME_DEATH_SMALL : SoundEvents.NETHER_WOOD_BREAK;
	}
}
