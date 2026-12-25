package io.github.crystalbound.entity;

import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.core.DangerMath;
import io.github.crystalbound.Loot;
import io.github.crystalbound.MobScaling;
import io.github.crystalbound.ModData;
import io.github.crystalbound.PlaceLevel;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.gear.RealmEffectsB;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Leveling;
import io.github.crystalbound.core.PalSpecies;
import io.github.crystalbound.core.Role;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared by all species; each species has its own entity type, model and data file. */
public class PalEntity extends PathfinderMob implements Enemy {
	private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(PalEntity.class, EntityDataSerializers.INT);
	private static final byte ATTACK_EVENT = 4;
	public static final int ATTACK_ANIMATION_TICKS = 10;
	/** Weaker ones only fight back. */
	/** In places of this level and above everybody attacks, elsewhere they only fight back. */
	public static final int WILD_PLACE = 30;
	/** How far they notice a player on their own. */
	private static final double SIGHT = 14;

	/** The attack values stem from fights between companions; players have less health. */
	private static final double DAMAGE = 0.6;

	/** An Alpha is a small boss. */
	private static final double ALPHA_HEALTH = 2;
	/** But never more than this share of a real boss of its level. */
	private static final double ALPHA_MOST = 0.6;

	private int attackAnimation;
	private CompanionFight fight;

	private final Habitat habitat;

	public PalEntity(EntityType<? extends PalEntity> type, Level level, Habitat habitat) {
		super(type, level);
		this.habitat = habitat;
		if (habitat == Habitat.WATER) {
			setPathfindingMalus(PathType.WATER, 0);
			moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.3F, 1, false);
			navigation = new AmphibiousPathNavigation(this, level);
			goalSelector.removeAllGoals(goal -> goal instanceof FloatGoal || goal instanceof WaterAvoidingRandomStrollGoal);
			goalSelector.addGoal(6, new RandomStrollGoal(this, 1.0, 40) {
				@Override
				protected Vec3 getPosition() {
					return isInWater() ? BehaviorUtils.getRandomSwimmablePos(mob, 10, 7) : super.getPosition();
				}
			});
		}
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes().add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 24);
	}

	public static boolean canSpawn(EntityType<PalEntity> type, Habitat habitat, LevelAccessor level, EntitySpawnReason reason, BlockPos pos) {
		if (habitat == Habitat.WATER) {
			if (level.getFluidState(pos).is(FluidTags.WATER)) {
				return true;
			}
			if (!SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, type)) {
				return false;
			}
		}
		return needsNoLight(habitat) || EntitySpawnReason.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > 8;
	}

	private static boolean needsNoLight(Habitat habitat) {
		return habitat == Habitat.CAVE || habitat == Habitat.NETHER || habitat == Habitat.END;
	}

	public Habitat habitat() {
		return habitat;
	}

	@Override
	public boolean checkSpawnObstruction(LevelReader level) {
		return habitat == Habitat.WATER ? level.isUnobstructed(this) : super.checkSpawnObstruction(level);
	}

	@Override
	public boolean isPushedByFluid() {
		return habitat != Habitat.WATER;
	}

	@Override
	protected void travelInWater(Vec3 input, double gravity, boolean falling, double oldY) {
		if (habitat != Habitat.WATER) {
			super.travelInWater(input, gravity, falling, oldY);
			return;
		}
		moveRelative(getSpeed(), input);
		move(MoverType.SELF, getDeltaMovement());
		setDeltaMovement(getDeltaMovement().scale(0.9));
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		fight = new CompanionFight(this);
		goalSelector.addGoal(3, fight);
		goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
		goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this) {
			@Override
			public void start() {
				super.start();
				// Nobody attacks one of a swarm alone.
				if (species().role() == Role.SWARM) {
					alertOthers();
				}
			}

			@Override
			protected void alertOther(Mob other, LivingEntity attacker) {
				if (other.getType() == PalEntity.this.getType()) {
					super.alertOther(other, attacker);
				}
			}
		});
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (target, level) -> distanceTo(target) < SIGHT * target.getVisibilityPercent(this)) {
			@Override
			public boolean canUse() {
				return super.canUse() && aggressive();
			}
		});
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(LEVEL, 1);
	}

	public String speciesId() {
		return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();
	}

	/** Server only: species data is not sent to clients. */
	public PalSpecies species() {
		return ModData.species(speciesId());
	}

	public int palLevel() {
		return entityData.get(LEVEL);
	}

	/** Whether it attacks players on its own. The night does not count, it makes them stronger but not wilder. */
	public boolean aggressive() {
		return furious || level() instanceof ServerLevel server && PlaceLevel.at(server, blockPosition()) >= WILD_PLACE;
	}

	/** Base health with which a creature has this share of the health of a boss of its level, after the danger of the place is added. */
	protected static double most(int level, double share) {
		return BossKind.health(level) * share / DangerMath.health(level);
	}

	public void setPalLevel(int level) {
		float share = getHealth() / getMaxHealth();
		entityData.set(LEVEL, level);
		PalSpecies species = species();
		double scale = Leveling.companionScale(level);
		double health = species.health() * scale;
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(species.alpha() ? Math.min(health * ALPHA_HEALTH, most(level, ALPHA_MOST)) : health);
		getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(species.attack() * DAMAGE * scale);
		getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(species.speed());
		setHealth(getMaxHealth() * share);
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData group) {
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group);
		int danger = MobScaling.dangerAt(level, blockPosition());
		setPalLevel(Math.clamp(danger + random.nextIntBetweenInclusive(-2, 2), 1, Leveling.MAX_LEVEL));
		return result;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("PalLevel", palLevel());
		output.putBoolean("Furious", furious);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		float health = getHealth();
		setPalLevel(input.getIntOr("PalLevel", 1));
		furious = input.getBooleanOr("Furious", false);
		setHealth(input.getFloatOr("Health", health));
	}

	/** For one that has a reason to attack no matter where it is, such as the prey of a contract. */
	public void enrage() {
		furious = true;
	}

	private boolean furious;

	/** Whether what it does right now is an ability. */
	boolean casting;

	/** Whether its slam is marked red and goes through a shield. */
	public boolean breaksShields() {
		return false;
	}

	/** {@code factor} scales the attack value. */
	public boolean strike(ServerLevel level, LivingEntity target, double factor) {
		return strike(level, target, factor, damageSources().mobAttack(this));
	}

	boolean strike(ServerLevel level, LivingEntity target, double factor, DamageSource source) {
		return target.hurtServer(level, source, (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * factor * (casting ? RealmEffectsB.ability(target) : 1)));
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		level.broadcastEntityEvent(this, ATTACK_EVENT);
		if (!(target instanceof LivingEntity living) || !strike(level, living, 1)) {
			return false;
		}
		setLastHurtMob(target);
		return true;
	}

	public List<LivingEntity> enemiesAround(Vec3 center, double radius) {
		return level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, radius * 2, radius * 2, radius * 2),
				e -> e != this && e.isAlive() && (e == getTarget() || e instanceof Player && canAttack(e) && hasLineOfSight(e)));
	}

	/** Ends the attack it is preparing. */
	public void interrupt() {
		fight.interrupt();
	}

	/** Those with a shield hold it up between their attacks. */
	public boolean guards(Vec3 from) {
		return species().shield() && fight.guarding() && CombatMath.inFront(yBodyRot, from.x - getX(), from.z - getZ(), 75);
	}

	void showAttack(ServerLevel level) {
		level.broadcastEntityEvent(this, ATTACK_EVENT);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean diving = fight.diving();
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			fight.noticeHit();
			if (diving && isAlive() && source.getEntity() instanceof Player) {
				Combat.stagger(this, CombatMath.STAGGER_TICKS);
			}
		}
		return hurt;
	}

	@Override
	public boolean causeFallDamage(double distance, float factor, DamageSource source) {
		return species().role() != Role.FLYER && super.causeFallDamage(distance, factor, source);
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		if (killedByPlayer) {
			Loot.of(this, getLastHurtByPlayer()).forEach(stack -> spawnAtLocation(level, stack));
		}
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id == ATTACK_EVENT) {
			attackAnimation = ATTACK_ANIMATION_TICKS;
		} else {
			super.handleEntityEvent(id);
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (attackAnimation > 0) {
			attackAnimation--;
		}
	}

	/** 0 when idle, otherwise progress from 0 to 1. */
	public float attackProgress(float partialTick) {
		return attackAnimation <= 0 ? 0 : (ATTACK_ANIMATION_TICKS - attackAnimation + partialTick) / ATTACK_ANIMATION_TICKS;
	}
}
