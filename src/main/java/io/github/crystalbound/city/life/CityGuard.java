package io.github.crystalbound.city.life;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.core.DangerMath;
import io.github.crystalbound.entity.PalEntity;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The watch of a city: level 50, faster than anybody can run, with nets for those who fly. They walk in groups and stand on the walls. */
public class CityGuard extends CityPerson {
	public static final int LEVEL = 50;
	/** Guards within this distance come when somebody commits a crime. */
	public static final double ALARM = 64;
	private static final double MONSTERS = 28;
	private static final int NET_PAUSE = 110;
	/** A little faster than a sprinting player, who makes 5.6 blocks a second. */
	private static final double CHASE = 1.32;
	/** Whom this one walks behind, or null. */
	CityGuard leader;
	private int nextNet;

	public CityGuard(EntityType<? extends CityGuard> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 300).add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.ATTACK_DAMAGE, 7 * DangerMath.damage(LEVEL))
				.add(Attributes.ARMOR, 14).add(Attributes.FOLLOW_RANGE, 72).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new Shoot());
		goalSelector.addGoal(1, new MeleeAttackGoal(this, CHASE, true) {
			@Override
			public boolean canUse() {
				return job() != Job.ARCHER && super.canUse();
			}
		});
		goalSelector.addGoal(1, new Follow());
	}

	/** Weapon and armor by the work. */
	void arm() {
		setAttached(ModAttachments.DANGER, LEVEL);
		setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(job() == Job.ARCHER ? Items.BOW : Items.IRON_SPEAR));
		if (job() == Job.GUARD) {
			setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		}
	}

	// ---- whom they fight ----
	private boolean isCriminal(LivingEntity who) {
		return who instanceof ServerPlayer player && player.isAlive() && !player.isCreative() && !player.isSpectator() && Crime.hunts(player, this);
	}

	private boolean threatens(LivingEntity who) {
		return who instanceof Enemy && who.isAlive() && !who.isInvulnerable() && (!(who instanceof PalEntity pal) || pal.getTarget() != null);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (hamlet != 0) {
			defend(level);
			return;
		}
		CitySite site = Cities.site(city());
		if (site == null) {
			return;
		}
		if (tickCount % 10 == 0) {
			LivingEntity target = getTarget();
			boolean far = site.distance(getX(), getZ()) > CitySite.WALLS + 24;
			if (target != null && (far || !isCriminal(target) && !threatens(target) || distanceTo(target) > ALARM * 1.4)) {
				setTarget(null);
				target = null;
			}
			if (!far && !(target instanceof Player)) {
				LivingEntity found = seek(level);
				if (found != null) {
					setTarget(found);
				}
			}
		}
		if (tickCount % 100 == 0 && getTarget() == null && getHealth() < getMaxHealth()) {
			heal(15);
		}
		if (getTarget() instanceof ServerPlayer player && tickCount >= nextNet) {
			net(level, player);
		}
	}

	/** Sent to a village for the time of a raid. Only monsters are of interest there. */
	private void defend(ServerLevel level) {
		if (tickCount % 10 == 0 && (getTarget() == null || !threatens(getTarget()))) {
			setTarget(monster(level));
			if (getTarget() == null && post != null && getNavigation().isDone() && post.distToCenterSqr(position()) > 64) {
				getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.8);
			}
		}
	}

	private LivingEntity monster(ServerLevel level) {
		return level.getNearestEntity(level.getEntitiesOfClass(Mob.class, AABB.ofSize(position(), MONSTERS * 2, 24, MONSTERS * 2), this::threatens),
				net.minecraft.world.entity.ai.targeting.TargetingConditions.forCombat().range(MONSTERS), this, getX(), getEyeY(), getZ());
	}

	private LivingEntity seek(ServerLevel level) {
		ServerPlayer nearest = null;
		for (ServerPlayer player : level.players()) {
			if (isCriminal(player) && distanceTo(player) < ALARM && (nearest == null || distanceTo(player) < distanceTo(nearest))) {
				nearest = player;
			}
		}
		if (nearest != null) {
			return nearest;
		}
		return monster(level);
	}

	/** Against whoever runs too far ahead, glides or could blink away. */
	private void net(ServerLevel level, ServerPlayer player) {
		double far = distanceTo(player);
		if (far > 26 || far < 3.5 && player.onGround() || !getSensing().hasLineOfSight(player) || NetProjectile.isCaught(player)) {
			return;
		}
		nextNet = tickCount + NET_PAUSE + random.nextInt(60);
		NetProjectile.shoot(level, this, player);
		swing(net.minecraft.world.InteractionHand.MAIN_HAND);
	}

	/** Archers do not leave their towers. */
	private final class Shoot extends Goal {
		private int pause;

		private Shoot() {
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return job() == Job.ARCHER && getTarget() != null;
		}

		@Override
		public void tick() {
			LivingEntity target = getTarget();
			if (target == null) {
				return;
			}
			getLookControl().setLookAt(target, 30, 30);
			if (--pause <= 0 && getSensing().hasLineOfSight(target)) {
				pause = 30 + random.nextInt(15);
				if (level() instanceof ServerLevel level) {
					Arrow arrow = new Arrow(level, CityGuard.this, new ItemStack(Items.ARROW), getMainHandItem());
					Vec3 way = target.getEyePosition().add(target.getDeltaMovement().multiply(8, 0, 8)).subtract(arrow.position());
					arrow.shoot(way.x, way.y + Math.hypot(way.x, way.z) * 0.06, way.z, 2.8F, 3);
					arrow.setBaseDamage(2.6);
					arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
					level.addFreshEntity(arrow);
					playSound(SoundEvents.ARROW_SHOOT, 1, 0.9F);
				}
			}
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}
	}

	/** Stays with the group. */
	private final class Follow extends Goal {
		private Follow() {
			setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			return leader != null && leader.isAlive() && !leader.isRemoved() && getTarget() == null;
		}

		@Override
		public void tick() {
			double far = distanceTo(leader);
			if (tickCount % 10 == getId() % 10) {
				if (far > 3.5) {
					getNavigation().moveTo(leader, far > 9 ? 1.1 : 0.7);
				} else if (far < 2) {
					getNavigation().stop();
				}
			}
		}
	}

	/** Monsters can wound them, falls and water cannot. */
	@Override
	protected boolean isHarmful(DamageSource source) {
		return source.getEntity() instanceof Enemy;
	}

	@Override
	void frighten() {
	}
}
