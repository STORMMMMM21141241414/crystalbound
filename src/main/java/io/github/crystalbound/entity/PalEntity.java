package io.github.crystalbound.entity;

import io.github.crystalbound.MobScaling;
import io.github.crystalbound.ModData;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.PalData;
import io.github.crystalbound.Teams;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Leveling;
import io.github.crystalbound.core.PalSpecies;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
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
public class PalEntity extends TamableAnimal {
	private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(PalEntity.class, EntityDataSerializers.INT);
	private static final byte ATTACK_EVENT = 4;
	public static final int ATTACK_ANIMATION_TICKS = 10;
	private static final int BAIT_TICKS = 600;
	/** Bait ends a fight until somebody hits it again. */
	private boolean calmed;
	private int abilityPause;
	public static final double BAIT_BONUS = 0.10;
	/** Wild companions run once their health falls below this share. */
	private static final float FLEE_SHARE = 0.3F;

	private UUID palId = UUID.randomUUID();
	private int experience;
	private int baitedTicks;
	private final int[] cooldowns = new int[2];
	private int attackAnimation;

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
		return Animal.createAnimalAttributes().add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 24);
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
		return needsNoLight(habitat) || EntitySpawnReason.ignoresLightRequirements(reason) || isBrightEnoughToSpawn(level, pos);
	}

	private static boolean needsNoLight(Habitat habitat) {
		return habitat == Habitat.CAVE || habitat == Habitat.NETHER || habitat == Habitat.END;
	}

	public Habitat habitat() {
		return habitat;
	}

	/** Animals avoid the dark, which would also keep them from spawning there. */
	@Override
	public float getWalkTargetValue(BlockPos pos, LevelReader level) {
		return habitat == Habitat.LAND ? super.getWalkTargetValue(pos, level) : 0;
	}

	@Override
	public boolean checkSpawnObstruction(LevelReader level) {
		return habitat == Habitat.WATER ? level.isUnobstructed(this) : super.checkSpawnObstruction(level);
	}

	/** Cave species keep spawning like bats, so forgotten ones have to make room. */
	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return habitat == Habitat.CAVE && !isTame() && !isBaited() && !hasCustomName();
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

	/** The usual search only accepts dry ground. */
	@Override
	public void tryToTeleportToOwner() {
		if (habitat == Habitat.WATER && getOwner() instanceof LivingEntity owner && owner.isInWater()) {
			snapTo(owner.getX(), owner.getY(), owner.getZ(), getYRot(), getXRot());
			getNavigation().stop();
		} else {
			super.tryToTeleportToOwner();
		}
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		goalSelector.addGoal(2, new PanicGoal(this, 1.4) {
			@Override
			protected boolean shouldPanic() {
				return flees();
			}
		});
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
		goalSelector.addGoal(4, new TemptGoal(this, 1.1, stack -> !isTame() && likes(stack), false));
		goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 6, 2.5F));
		goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
		goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
		targetSelector.addGoal(2, new OwnerHurtTargetGoal(this) {
			@Override
			public boolean canUse() {
				// What the owner hit long ago is over, also for a companion that was called just now.
				return getOwner() != null && getOwner().tickCount - getOwner().getLastHurtMobTimestamp() < 100 && super.canUse();
			}
		});
		targetSelector.addGoal(3, new HurtByTargetGoal(this));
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

	public UUID palId() {
		return palId;
	}

	public void setPalLevel(int level) {
		float share = getHealth() / getMaxHealth();
		entityData.set(LEVEL, level);
		PalSpecies species = species();
		double scale = Leveling.companionScale(level);
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(species.health() * scale);
		getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(species.attack() * scale);
		getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(species.speed());
		setHealth(getMaxHealth() * share);
	}

	public void addPalExperience(int amount) {
		Leveling.Result result = Leveling.add(palLevel(), experience, amount);
		experience = result.experience();
		if (result.gained() > 0) {
			setPalLevel(result.level());
			if (getOwner() instanceof ServerPlayer player) {
				player.sendSystemMessage(Component.translatable("message.crystalbound.pal_level_up", toData().displayName(), result.level()));
			}
		}
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData group) {
		SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMob.AgeableMobGroupData(false) : group);
		int danger = MobScaling.dangerAt(level.getLevel(), blockPosition());
		setPalLevel(Math.clamp(danger + random.nextIntBetweenInclusive(-2, 2), 1, Leveling.MAX_LEVEL));
		return result;
	}

	public PalData toData() {
		return new PalData(palId, speciesId(), palLevel(), experience, Math.max(0, getHealth()), getMaxHealth(),
				Optional.ofNullable(getCustomName()).map(Component::getString));
	}

	public void loadData(PalData data) {
		palId = data.id();
		experience = data.experience();
		setPalLevel(data.level());
		setHealth(data.health());
		data.name().ifPresent(name -> setCustomName(Component.literal(name)));
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("PalLevel", palLevel());
		output.putInt("PalExperience", experience);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		experience = input.getIntOr("PalExperience", 0);
		float health = getHealth();
		setPalLevel(input.getIntOr("PalLevel", 1));
		setHealth(input.getFloatOr("Health", health));
	}

	/** Owned companions live in the team data, so saving them with the chunk would duplicate them. */
	@Override
	public boolean shouldBeSaved() {
		return !isTame() && super.shouldBeSaved();
	}

	/** Hits with elemental strength. {@code factor} scales the attack value. */
	public boolean strike(ServerLevel level, LivingEntity target, double factor) {
		double damage = getAttributeValue(Attributes.ATTACK_DAMAGE) * factor;
		if (target instanceof PalEntity other) {
			damage *= element().multiplierAgainst(other.element());
		}
		if (isTame() && getOwner() instanceof Player owner) {
			// For the victim it counts as the owner's hit, so that it drops everything.
			target.setLastHurtByPlayer(owner, 100);
		}
		return target.hurtServer(level, damageSources().mobAttack(this), (float) damage);
	}

	private Element element() {
		return species().element();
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
				e -> e != this && e.isAlive() && (e == getTarget() || isTame() && hostile(e) && hasLineOfSight(e)));
	}

	/** Endermen and the like only while they are angry. */
	private static boolean hostile(LivingEntity e) {
		return e instanceof Enemy && !(e instanceof NeutralMob && e instanceof Mob mob && mob.getTarget() == null);
	}

	private boolean flees() {
		return !isTame() && getHealth() < getMaxHealth() * FLEE_SHARE && getLastHurtByMob() != null;
	}

	/** The game asks this all the time, so a fight also ends here. */
	@Override
	public boolean canAttack(LivingEntity target) {
		return !(isTame() ? isOrderedToSit() || !mayHarm(target) : calmed || flees()) && super.canAttack(target);
	}

	/** Other players and their companions only where players may fight each other. */
	private boolean mayHarm(LivingEntity target) {
		LivingEntity other = target instanceof PalEntity pal && pal.isTame() ? pal.getOwner() : target;
		if (other == null) {
			return false;
		}
		return !(other instanceof Player player) || other != getOwner() && getOwner() instanceof Player owner && owner.canHarmPlayer(player);
	}

	@Override
	public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
		return !(target instanceof ArmorStand) && !(target instanceof AbstractHorse horse && horse.isTamed())
				&& (target instanceof PalEntity || !(target instanceof TamableAnimal pet && pet.isTame())) && canAttack(target);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (isTame() && source.getEntity() instanceof Player player && !mayHarm(player)) {
			return false;
		}
		calmed = false;
		return super.hurtServer(level, source, damage);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (baitedTicks > 0) {
			baitedTicks--;
		} else {
			calmed = false;
		}
		if (abilityPause > 0) {
			abilityPause--;
		}
		List<String> abilities = species().abilities();
		LivingEntity target = getTarget();
		for (int i = 0; i < Math.min(cooldowns.length, abilities.size()); i++) {
			if (cooldowns[i] > 0) {
				cooldowns[i]--;
			} else if (abilityPause == 0 && target != null && target.isAlive() && canAttack(target) && hasLineOfSight(target)) {
				PalAbility ability = PalAbility.parse(abilities.get(i));
				// The nearest point counts, otherwise nobody would reach a flying dragon.
				double reach = Math.sqrt(target.getBoundingBox().distanceToSqr(position()));
				if (distanceTo(target) >= ability.minRange && reach <= ability.maxRange) {
					// A second hit right after the first would do nothing.
					abilityPause = 12;
					cooldowns[i] = ability.cooldown;
					level.broadcastEntityEvent(this, ATTACK_EVENT);
					ability.use(this, level, target);
				}
			}
		}
	}

	@Override
	public void die(DamageSource source) {
		if (isTame() && getOwner() instanceof ServerPlayer player) {
			Teams.fainted(player, this);
		}
		super.die(source);
	}

	public boolean likes(ItemStack stack) {
		return stack.is(ModItems.BAIT)
				|| BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(species().favoriteFood());
	}

	public boolean isBaited() {
		return baitedTicks > 0;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return false;
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return null;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		boolean owned = isTame() && isOwnedBy(player);
		if (level().isClientSide()) {
			return owned && stack.isEmpty() ? InteractionResult.SUCCESS : super.mobInteract(player, hand);
		}
		if (likes(stack) && (owned && getHealth() < getMaxHealth() || !isTame() && !isBaited())) {
			if (owned) {
				heal(getMaxHealth() * 0.25F);
			} else {
				baitedTicks = BAIT_TICKS;
				calmed = true;
				setTarget(null);
				setLastHurtByMob(null);
			}
			stack.consume(1, player);
			level().broadcastEntityEvent(this, (byte) 7);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (owned && stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
			setOrderedToSit(!isOrderedToSit());
			getNavigation().stop();
			setTarget(null);
			return InteractionResult.SUCCESS_SERVER;
		}
		return super.mobInteract(player, hand);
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
