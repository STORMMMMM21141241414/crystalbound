package io.github.crystalbound.city.life;

import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.shop.Shops;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.village.town.HamletShops;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Somebody who lives in a city. They are never saved: {@link CityLife} knows who lives where and lets those appear who are near a player.
 * By day citizens walk through the streets, at night they go home to bed.
 */
public class CityPerson extends PathfinderMob {
	private static final EntityDataAccessor<Integer> JOB = SynchedEntityData.defineId(CityPerson.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(CityPerson.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CITY = SynchedEntityData.defineId(CityPerson.class, EntityDataSerializers.INT);
	/** The number in the list of {@link CityLife}. */
	int number = -1;
	BlockPos bed;
	BlockPos door;
	BlockPos post;
	/** The key of the village somebody belongs to, or 0 in a city. There is no watch in a village that would punish a crime, so nobody can hurt them. */
	long hamlet;
	float yaw;
	/** Until when somebody runs away. */
	private int scared;

	public CityPerson(EntityType<? extends CityPerson> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		getNavigation().setCanOpenDoors(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(JOB, 0);
		data.define(SKIN, 0);
		data.define(CITY, 0);
	}

	public Job job() {
		return Job.values()[Math.floorMod(entityData.get(JOB), Job.values().length)];
	}

	public City city() {
		return City.values()[Math.floorMod(entityData.get(CITY), City.values().length)];
	}

	/** One of several faces. */
	public int skin() {
		return entityData.get(SKIN);
	}

	public long hamlet() {
		return hamlet;
	}

	/** Which of the stalls on the market this one has. */
	public int stall() {
		return CityLife.among(this);
	}

	public void set(City city, Job job, int skin) {
		entityData.set(CITY, city.ordinal());
		entityData.set(JOB, job.ordinal());
		entityData.set(SKIN, skin);
	}

	@Override
	protected Component getTypeName() {
		return Component.translatable("entity.crystalbound.city_person." + job().id());
	}

	// ---- life ----
	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new OpenDoorGoal(this, true));
		goalSelector.addGoal(2, new Walk());
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	boolean isNight() {
		long time = level().getOverworldClockTime() % 24000;
		return time > 12800 && time < 23200;
	}

	/** From here on they run for a while. */
	void frighten() {
		scared = tickCount + 160;
		getNavigation().stop();
		if (isSleeping()) {
			stopSleeping();
		}
	}

	boolean isScared() {
		return tickCount < scared;
	}

	/** Through the streets, to the post or home, whatever the hour asks for. */
	private final class Walk extends Goal {
		private int pause;
		private Vec3 goal;

		private Walk() {
			setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		private Vec3 next() {
			if (isScared()) {
				return Vec3.atBottomCenterOf(door != null ? door : blockPosition().offset(random.nextInt(20) - 10, 0, random.nextInt(20) - 10));
			}
			if (job().stays()) {
				return post != null && post.distToCenterSqr(position()) > 2 ? Vec3.atBottomCenterOf(post) : null;
			}
			if (isNight() && bed != null) {
				return Vec3.atBottomCenterOf(bed.distToCenterSqr(position()) > 200 && door != null ? door : bed);
			}
			BlockPos walk = CityLife.walk(CityPerson.this, 30);
			return walk == null ? null : Vec3.atBottomCenterOf(walk);
		}

		@Override
		public boolean canUse() {
			if (isSleeping() || !isScared() && pause-- > 0) {
				return false;
			}
			if (isNight() && !job().stays() && bed != null && bed.distToCenterSqr(position()) < 5 && !isScared()) {
				if (level().getBlockState(bed).getBlock() instanceof BedBlock && !level().getBlockState(bed).getValue(BedBlock.OCCUPIED)) {
					startSleeping(bed);
				}
				pause = 200;
				return false;
			}
			goal = next();
			pause = 60 + random.nextInt(200);
			return goal != null && getNavigation().moveTo(goal.x, goal.y, goal.z, isScared() ? 1.3 : 0.62);
		}

		@Override
		public boolean canContinueToUse() {
			return !getNavigation().isDone() && !isSleeping();
		}

		@Override
		public void stop() {
			getNavigation().stop();
			pause = isNight() ? 10 : 60 + random.nextInt(240);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isSleeping() && !isNight()) {
			stopSleeping();
		}
		if (tickCount % 40 == 0 && getHealth() < getMaxHealth() && !job().fights()) {
			heal(1);
		}
		if (job().stays() && post != null && getNavigation().isDone() && getTarget() == null && post.distToCenterSqr(position()) < 2 && tickCount % 60 == 0 && level.getNearestPlayer(this, 7) == null) {
			setYRot(CityLife.yaw(this));
			setYHeadRot(getYRot());
			setYBodyRot(getYRot());
		}
	}

	// ---- in danger ----
	/** Only a blow or a shot that was meant for them counts. Whoever swings a wide blade or calls a storm beside them hurts nobody here. */
	static boolean isMeant(DamageSource source, Entity victim) {
		Entity direct = source.getDirectEntity();
		return direct instanceof ServerPlayer player ? Crime.aimed(player, victim) : direct instanceof AbstractArrow || direct instanceof Bolt bolt && bolt.isPlainShot();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() instanceof Player player) {
			if (hamlet != 0) {
				return false;
			}
			if (!isMeant(source, this) || !(player instanceof ServerPlayer attacker)) {
				return false;
			}
			boolean hurt = super.hurtServer(level, source, damage);
			if (hurt && isAlive()) {
				Crime.hit(attacker, this);
			}
			return hurt;
		}
		return (isHarmful(source) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurtServer(level, source, damage);
	}

	/** Whether something that is not a player can hurt them. They do not fall off a wall or drown while nobody looks. */
	protected boolean isHarmful(DamageSource source) {
		return false;
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (level() instanceof ServerLevel level) {
			CityLife.died(level, this);
			if (source.getEntity() instanceof ServerPlayer player) {
				Crime.killed(player, this);
			}
		}
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected boolean shouldDropLoot(ServerLevel level) {
		return false;
	}

	@Override
	public boolean shouldDropExperience() {
		return false;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return job().fights() && super.canBeSeenAsEnemy();
	}

	/** People make way instead of pushing whoever stands in the door. */
	@Override
	public boolean isPushable() {
		return !job().stays() && !isSleeping() && super.isPushable();
	}

	// ---- talk ----
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!isAlive() || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer server) {
			if (isSleeping()) {
				say(server, "sleeps");
				return InteractionResult.SUCCESS;
			}
			getLookControl().setLookAt(player);
			if (hamlet != 0) {
				HamletShops.open(server, this);
				return InteractionResult.SUCCESS;
			}
			CitySite site = Cities.site(city());
			if (job() != Job.CAPTAIN && site != null && Crime.of(server, city()) != null) {
				say(server, job().fights() ? "wanted_guard" : "wanted");
			} else {
				Shops.open(server, this);
			}
		}
		return InteractionResult.SUCCESS;
	}

	public void say(ServerPlayer player, String text, Object... with) {
		player.sendSystemMessage(Component.translatable("message.crystalbound.townsman", getDisplayName(), Component.translatable("message.crystalbound.city." + text, with)));
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.VILLAGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.VILLAGER_DEATH;
	}
}
