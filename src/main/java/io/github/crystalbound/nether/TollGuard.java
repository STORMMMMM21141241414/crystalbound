package io.github.crystalbound.nether;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Keeps the Bone Bridge. Whoever pays three gold ingots may cross it, everybody else has to fight. */
public final class TollGuard extends WitherSkeleton {
	private static final int TOLL = 3;
	/** At this distance it asks, and at this one it attacks. */
	private static final double ASKS = 11;
	private static final double ATTACKS = 5;

	private final Set<UUID> paid = new HashSet<>();

	public TollGuard(EntityType<? extends TollGuard> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		targetSelector.removeAllGoals(goal -> true);
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (player, level) -> !paid.contains(player.getUUID()) && distanceTo(player) < ATTACKS));
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData group) {
		SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, group);
		setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
		setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
		setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SPEAR));
		setHomeTo(blockPosition(), 9);
		return data;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount % 40 == 0) {
			for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(ASKS), p -> !p.isSpectator() && !paid.contains(p.getUUID()) && getTarget() == null)) {
				Halls.say(player, "toll", TOLL);
			}
		}
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.is(Items.GOLD_INGOT) || stack.getCount() < TOLL && !player.isCreative() || paid.contains(player.getUUID())) {
			return super.mobInteract(player, hand);
		}
		if (level() instanceof ServerLevel level) {
			stack.consume(TOLL, player);
			// All guards of the bridge have seen it.
			for (TollGuard guard : level.getEntitiesOfClass(TollGuard.class, getBoundingBox().inflate(70))) {
				guard.paid.add(player.getUUID());
				if (guard.getTarget() == player) {
					guard.setTarget(null);
				}
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, guard.getX(), guard.getY() + 2, guard.getZ(), 8, 0.4, 0.4, 0.4, 0);
			}
			level.playSound(null, this, SoundEvents.PIGLIN_ADMIRING_ITEM, getSoundSource(), 1, 0.7F);
			Halls.say(player, "toll_paid");
		}
		return InteractionResult.SUCCESS;
	}

	/** Whoever strikes first has paid for nothing. */
	@Override
	public void setLastHurtByMob(LivingEntity attacker) {
		super.setLastHurtByMob(attacker);
		if (attacker != null) {
			paid.remove(attacker.getUUID());
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("Paid", UUIDUtil.CODEC.listOf(), java.util.List.copyOf(paid));
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		input.read("Paid", UUIDUtil.CODEC.listOf()).ifPresent(paid::addAll);
	}
}
