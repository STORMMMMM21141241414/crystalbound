package io.github.crystalbound.guild.contract;

import io.github.crystalbound.city.life.CityPerson;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.animal.equine.TraderLlama;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Leads a caravan behind its escort. Whoever protects it has to keep the monsters away, it does not fight. */
public final class Caravaner extends PathfinderMob {
	private static final double LOST = 26;
	private ServerPlayer leader;
	private TraderLlama llama;

	public Caravaner(EntityType<? extends Caravaner> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		getNavigation().setCanOpenDoors(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.ARMOR, 8).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new OpenDoorGoal(this, true));
		goalSelector.addGoal(2, new Follow());
	}

	ServerPlayer leader() {
		return leader;
	}

	void follow(ServerPlayer player) {
		leader = player;
	}

	void bringLlama(ServerLevel level) {
		llama = EntityType.TRADER_LLAMA.create(level, EntitySpawnReason.EVENT);
		llama.snapTo(getX() + 1, getY(), getZ() + 1, getYRot(), 0);
		llama.setInvulnerable(true);
		llama.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.BLUE_CARPET));
		level.addFreshEntity(llama);
		llama.setLeashedTo(this, true);
	}

	/** The way is over. */
	void leave() {
		discard();
	}

	@Override
	public void remove(RemovalReason reason) {
		if (llama != null && !level().isClientSide()) {
			llama.discard();
			llama = null;
		}
		super.remove(reason);
	}

	private final class Follow extends Goal {
		private Follow() {
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return leader != null && leader.isAlive() && leader.level() == level();
		}

		@Override
		public void tick() {
			getLookControl().setLookAt(leader);
			double far = distanceTo(leader);
			if (far > LOST && leader.onGround() && beside(leader.blockPosition())) {
				return;
			}
			if (tickCount % 10 == 0) {
				if (far > 5) {
					getNavigation().moveTo(leader, far > 10 ? 1.25 : 0.9);
				} else {
					getNavigation().stop();
				}
			}
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}
	}

	/** Over cliffs and rivers it finds a way that nobody sees. */
	private boolean beside(BlockPos goal) {
		for (int i = 0; i < 12; i++) {
			BlockPos at = goal.offset(random.nextInt(9) - 4, random.nextInt(3) - 1, random.nextInt(9) - 4);
			if (level().getBlockState(at.below()).isSolid() && level().getFluidState(at).isEmpty() && level().noCollision(this, getBoundingBox().move(Vec3.atBottomCenterOf(at).subtract(position())))) {
				teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
				getNavigation().stop();
				if (llama != null) {
					llama.teleportTo(getX(), getY(), getZ());
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return !(source.getEntity() instanceof Player) && !(source.getEntity() instanceof CityPerson) && super.hurtServer(level, source, damage);
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer server && hand == InteractionHand.MAIN_HAND) {
			server.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.crystalbound.escort.health", Math.round(getHealth() / getMaxHealth() * 100)));
		}
		return InteractionResult.SUCCESS;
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
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.WANDERING_TRADER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.WANDERING_TRADER_DEATH;
	}
}
