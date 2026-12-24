package io.github.crystalbound.cult;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Role;
import io.github.crystalbound.entity.Habitat;
import io.github.crystalbound.entity.PalEntity;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** One of the cult of the cosmos. All three kinds fight like companions of their {@link Role}. */
public final class Cultist extends PalEntity {
	/** Those who lead are stronger and wear a golden mask. */
	public enum Rank {
		MEMBER(1, 1, 1), LEADER(1.9, 1.15, 1.08), MASTER(3, 1.25, 1.1);

		final double health;
		final double attack;
		final double size;

		Rank(double health, double attack, double size) {
			this.health = health;
			this.attack = attack;
			this.size = size;
		}
	}

	private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(Cultist.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> KNEELING = SynchedEntityData.defineId(Cultist.class, EntityDataSerializers.BOOLEAN);
	private static final Identifier SIZE = Crystalbound.id("rank");
	private static final double SIGHT = 20;
	/** Nobody of the cult is as tough as a boss of the same level. */
	private static final double MOST = 0.6;

	/** The camp this one belongs to, or null. */
	private CampKey camp;
	/** Guards of a temple are never saved: they come back on their own. */
	private boolean guard;

	public Cultist(EntityType<? extends Cultist> type, Level level) {
		super(type, level, Habitat.LAND);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PalEntity.createAttributes().add(Attributes.FOLLOW_RANGE, 32);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(RANK, 0);
		data.define(KNEELING, false);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1));
		targetSelector.removeAllGoals(goal -> true);
		// They stand by each other.
		targetSelector.addGoal(1, new HurtByTargetGoal(this, Cultist.class) {
			@Override
			protected void alertOther(Mob other, net.minecraft.world.entity.LivingEntity attacker) {
				if (other.distanceToSqr(mob) < 16 * 16 && !(other instanceof Cultist cultist && cultist.kneeling())) {
					super.alertOther(other, attacker);
				}
			}
		}.setAlertOthers(Cultist.class));
		targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
				(target, level) -> distanceTo(target) < SIGHT * target.getVisibilityPercent(this)));
	}

	public Rank rank() {
		return Rank.values()[entityData.get(RANK)];
	}

	public void setRank(Rank rank) {
		entityData.set(RANK, rank.ordinal());
		setPalLevel(palLevel());
		setHealth(getMaxHealth());
	}

	@Override
	public boolean aggressive() {
		return true;
	}

	@Override
	public void setPalLevel(int level) {
		super.setPalLevel(level);
		Rank rank = rank();
		if (rank == Rank.MEMBER) {
			return;
		}
		float share = getHealth() / getMaxHealth();
		var health = getAttribute(Attributes.MAX_HEALTH);
		health.setBaseValue(Math.min(health.getBaseValue() * rank.health, most(level, MOST)));
		var attack = getAttribute(Attributes.ATTACK_DAMAGE);
		attack.setBaseValue(attack.getBaseValue() * rank.attack);
		getAttribute(Attributes.SCALE).addOrReplacePermanentModifier(new AttributeModifier(SIZE, rank.size - 1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		setHealth(getMaxHealth() * share);
	}

	/** A slam of a Brute goes through a shield. */
	@Override
	public boolean breaksShields() {
		return species().role() == Role.BREAKER;
	}

	@Override
	protected Component getTypeName() {
		return rank() == Rank.MEMBER ? super.getTypeName() : Component.translatable(getType().getDescriptionId() + "." + (rank() == Rank.LEADER ? "leader" : "master"));
	}

	// ---- those who kneel ----

	/** Does not care about anything around until somebody attacks. */
	public void kneel(float yaw) {
		entityData.set(KNEELING, true);
		snapTo(getX(), getY(), getZ(), yaw, 25);
		setYHeadRot(yaw);
		setYBodyRot(yaw);
	}

	public boolean kneeling() {
		return entityData.get(KNEELING);
	}

	@Override
	protected boolean isImmobile() {
		return kneeling() || super.isImmobile();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			entityData.set(KNEELING, false);
		}
		return hurt;
	}

	// ---- camps ----

	/** Stays around a place and is counted there. */
	public void join(CampKey key, BlockPos home, int radius) {
		camp = key;
		setHomeTo(home, radius);
	}

	/** Stays around a place until nobody is near any more. */
	public void guard(BlockPos home, int radius) {
		guard = true;
		setHomeTo(home, radius);
	}

	@Override
	public boolean shouldBeSaved() {
		return !guard && super.shouldBeSaved();
	}

	@Override
	public void remove(RemovalReason reason) {
		if (camp != null && level() instanceof ServerLevel level && reason.shouldDestroy() && !isRemoved()) {
			Camps.lost(level, camp, getUUID(), reason == RemovalReason.KILLED);
		}
		super.remove(reason);
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		output.putString("Rank", rank().name().toLowerCase(Locale.ROOT));
		output.storeNullable("Camp", CampKey.CODEC, camp);
		super.addAdditionalSaveData(output);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		// Before the health, which depends on it.
		entityData.set(RANK, Rank.valueOf(input.getStringOr("Rank", "member").toUpperCase(Locale.ROOT)).ordinal());
		camp = input.read("Camp", CampKey.CODEC).orElse(null);
		super.readAdditionalSaveData(input);
	}

	// ---- loot ----

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		if (!killedByPlayer) {
			return;
		}
		Rank rank = rank();
		boolean brute = species().role() == Role.BREAKER;
		int more = rank.ordinal() * 2 + (brute ? 1 : 0);
		drop(level, new ItemStack(ModItems.CULT_MEDALLION, more + (random.nextFloat() < 0.45F ? 1 : 0)));
		drop(level, new ItemStack(Items.EMERALD, more + (random.nextFloat() < 0.4F ? 1 : 0)));
		if (random.nextFloat() < 0.25F || rank != Rank.MEMBER) {
			drop(level, new ItemStack(ModItems.essence(Element.values()[random.nextInt(Element.NEUTRAL.ordinal())]), 1 + rank.ordinal()));
		}
		if (rank != Rank.MEMBER) {
			drop(level, new ItemStack(ModItems.MEMORY_SHARD, rank.ordinal() * 2));
		}
	}

	private void drop(ServerLevel level, ItemStack stack) {
		if (!stack.isEmpty()) {
			spawnAtLocation(level, stack);
		}
	}
}
