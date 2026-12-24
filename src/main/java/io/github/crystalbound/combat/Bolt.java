package io.github.crystalbound.combat;

import io.github.crystalbound.ModComponents.Weapon;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffects;
import io.github.crystalbound.gear.RealmEffectsA;
import io.github.crystalbound.gear.RealmEffectsB;
import io.github.crystalbound.gear.RealmEffectsC;
import io.github.crystalbound.gear.RealmEffectsD;
import io.github.crystalbound.gear.RealmEffectsH;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A flying essence, from the staff of a player or from a companion that fights from afar. */
public class Bolt extends ThrowableItemProjectile {
	private static final int LIFE = 50;
	private static final double BLAST = 3;
	private static final int CIRCLE = 16;

	private Weapon weapon;
	private float damage;
	private boolean charged;
	private boolean grows;
	private boolean writes;
	private boolean splits;
	/** Whom the bolt this one comes from has hit. */
	private Entity passed;
	/** One of several at once, all of which hurt. */
	private boolean joins;
	private boolean shifts;
	/** Ticks this one still circles around its owner. */
	private int circling;
	private Vec3 from = Vec3.ZERO;
	private Element element = Element.NEUTRAL;
	/** Done to whoever a spell hits. */
	private Consumer<LivingEntity> effect;

	public Bolt(EntityType<? extends Bolt> type, Level level) {
		super(type, level);
	}

	private static Bolt create(LivingEntity owner, Element element, double damage) {
		Bolt bolt = new Bolt(ModEntities.BOLT, owner.level());
		bolt.setOwner(owner);
		bolt.element = element;
		bolt.damage = (float) damage;
		bolt.setItem(new ItemStack(element == Element.NEUTRAL ? ModItems.MEMORY_SHARD : ModItems.essence(element)));
		return bolt;
	}

	static void shoot(ServerPlayer player, Weapon weapon, double damage, boolean charged) {
		if (RealmEffectsB.triple(player)) {
			int first = player.getRandom().nextInt(5);
			for (int i = 0; i < 3; i++) {
				shoot(player, weapon, damage * 0.4, charged, Element.values()[(first + i) % 5], (i - 1) * 6);
			}
		} else {
			shoot(player, weapon, damage, charged, GearEffects.bolt(player, weapon.element()), 0);
		}
	}

	private static void shoot(ServerPlayer player, Weapon weapon, double damage, boolean charged, Element element, float turn) {
		Bolt bolt = create(player, element, damage);
		bolt.weapon = element == weapon.element() ? weapon : new Weapon(weapon.kind(), weapon.level(), element);
		bolt.writes = Gear.is(player.getMainHandItem(), "calligraph_staff");
		bolt.splits = RealmEffectsA.splits(player);
		bolt.shifts = RealmEffectsC.shifts(player);
		bolt.charged = charged;
		bolt.joins = RealmEffectsB.triple(player);
		bolt.grows = Gear.is(player.getMainHandItem(), "lunar_rod");
		bolt.setPos(player.getEyePosition().add(player.getLookAngle().scale(0.4)).add(0, -0.15, 0));
		float speed = charged ? 1.3F : 1.8F;
		bolt.shootFromRotation(player, player.getXRot(), player.getYRot() + turn, 0, speed, 0);
		Vec3 way = RealmEffectsH.foresees(player, bolt.position(), speed);
		if (way != null) {
			bolt.shoot(way.x, way.y, way.z, speed, 0);
		}
		bolt.from = bolt.position();
		if (RealmEffectsD.circles(player)) {
			bolt.circling = CIRCLE;
			bolt.damage *= 1.15F;
		}
		player.level().addFreshEntity(bolt);
		player.level().playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, charged ? 0.6F : 1.3F);
	}

	/** A single shot of a staff that hurts only whom it hits. */
	public boolean isPlainShot() {
		return effect == null && !charged;
	}

	/** Of an ability. */
	public static void spell(ServerPlayer player, Element element, double damage, float speed, Consumer<LivingEntity> effect) {
		Bolt bolt = create(player, element, damage);
		bolt.effect = effect;
		bolt.setPos(player.getEyePosition().add(player.getLookAngle().scale(0.4)).add(0, -0.15, 0));
		bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, speed, 0);
		player.level().addFreshEntity(bolt);
	}

	/** Slow enough to step aside. */
	public static void shoot(Mob shooter, Element element, Vec3 at, double damage) {
		Bolt bolt = create(shooter, element, damage);
		Vec3 from = new Vec3(shooter.getX(), shooter.getY(0.65), shooter.getZ());
		bolt.setPos(from);
		Vec3 way = at.subtract(from);
		bolt.shoot(way.x, way.y, way.z, 0.85F, 0);
		shooter.level().addFreshEntity(bolt);
		shooter.level().playSound(null, shooter, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1, 0.8F);
	}

	/** The next of the five elements. */
	private void shift() {
		element = Element.values()[(element.ordinal() + 1) % Element.NEUTRAL.ordinal()];
		weapon = new Weapon(weapon.kind(), weapon.level(), element);
		setItem(new ItemStack(ModItems.essence(element)));
	}

	/** Another one like this from the player to whoever has shot it. */
	public void sendBack(ServerPlayer player, LivingEntity shooter) {
		Bolt bolt = create(player, element, damage);
		bolt.effect = enemy -> { };
		bolt.setPos(position());
		Vec3 way = shooter.getBoundingBox().getCenter().subtract(position());
		bolt.shoot(way.x, way.y, way.z, 1.4F, 0);
		level().addFreshEntity(bolt);
	}

	/** Element of a spell, null for a staff and companions. */
	public Element spellElement() {
		return effect == null ? null : element;
	}

	public Element element() {
		return element;
	}

	Weapon weapon() {
		return weapon;
	}

	boolean charged() {
		return charged;
	}

	@Override
	protected Item getDefaultItem() {
		return ModItems.MEMORY_SHARD;
	}

	@Override
	protected double getDefaultGravity() {
		return 0;
	}

	public static ParticleOptions trail(Element element) {
		return switch (element) {
			case FIRE -> ParticleTypes.FLAME;
			case PLANT -> ParticleTypes.HAPPY_VILLAGER;
			case EARTH -> ParticleTypes.WAX_ON;
			case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
			case WATER -> ParticleTypes.SPLASH;
			case NEUTRAL -> ParticleTypes.END_ROD;
		};
	}

	/** Around the owner, then to where they look by now. */
	private void circle(ServerLevel level, ServerPlayer player) {
		circling--;
		double angle = Math.toRadians(player.getYRot()) + (CIRCLE - circling) * Math.PI * 2 / CIRCLE;
		Vec3 at = player.getEyePosition().add(Math.cos(angle) * 1.7, -0.3, Math.sin(angle) * 1.7);
		if (circling == 0) {
			setPos(player.getEyePosition().add(player.getLookAngle().scale(0.4)).add(0, -0.15, 0));
			shootFromRotation(player, player.getXRot(), player.getYRot(), 0, charged ? 1.4F : 2, 0);
			from = position();
			level.playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.7F);
		} else {
			setDeltaMovement(at.subtract(position()));
			setPos(at);
		}
		needsSync = true;
		level.sendParticles(trail(element), getX(), getY() + 0.1, getZ(), 2, 0.05, 0.05, 0.05, 0.01);
	}

	@Override
	public void tick() {
		if (circling > 0 && level() instanceof ServerLevel level) {
			if (getOwner() instanceof ServerPlayer player && player.isAlive() && player.level() == level) {
				circle(level, player);
			} else {
				discard();
			}
			return;
		}
		super.tick();
		if (level() instanceof ServerLevel level) {
			level.sendParticles(trail(element), getX(), getY() + 0.1, getZ(), (int) ((charged ? 6 : 2) * (grown() * 4 - 3)), charged ? 0.25 : 0.06, charged ? 0.25 : 0.06, charged ? 0.25 : 0.06, 0.01);
			if (shifts && tickCount % 3 == 0) {
				shift();
			}
			if (tickCount > LIFE + CIRCLE) {
				write(null);
				discard();
			}
		}
	}

	@Override
	protected boolean canHitEntity(Entity target) {
		// Companions do not shoot each other in the back.
		return super.canHitEntity(target) && target != passed && (!(getOwner() instanceof Mob mob) || target instanceof Player || target == mob.getTarget());
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		if (!charged && level() instanceof ServerLevel level) {
			strike(level, hit.getEntity());
		}
	}

	/** The bolts of the Lunar Rod are stronger the farther they have flown. */
	private float grown() {
		return grows ? 1 + Math.min(0.5F, tickCount * 0.04F) : 1;
	}

	private void strike(ServerLevel level, Entity target) {
		if (joins && target instanceof LivingEntity) {
			target.invulnerableTime = 0;
		}
		if (target.hurtServer(level, getOwner() instanceof Mob mob ? damageSources().mobProjectile(this, mob) : damageSources().thrown(this, getOwner()), damage * grown())
				&& effect != null && target instanceof LivingEntity living) {
			effect.accept(living);
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (level() instanceof ServerLevel level) {
			if (charged) {
				level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(position(), BLAST * 2, BLAST * 2, BLAST * 2),
						e -> e != getOwner() && e.isAlive() && canHitEntity(e) && e.getBoundingBox().distanceToSqr(position()) < BLAST * BLAST).forEach(e -> strike(level, e));
				level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
				level.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
			}
			level.sendParticles(trail(element), getX(), getY(), getZ(), charged ? 60 : 12, charged ? 1.2 : 0.15, charged ? 1.2 : 0.15, charged ? 1.2 : 0.15, 0.08);
			write(hit instanceof EntityHitResult entity ? entity.getEntity() : null);
			if (splits && getOwner() instanceof ServerPlayer player) {
				split(level, player, hit instanceof EntityHitResult entity ? entity.getEntity() : null);
			}
			discard();
		}
	}

	/** Three small ones, to the nearest others or anywhere. */
	private void split(ServerLevel level, ServerPlayer player, Entity hit) {
		Vec3 at = hit == null ? position().subtract(getDeltaMovement().normalize().scale(0.3)) : hit.getBoundingBox().getCenter();
		var others = Heavy.victims(player, at, 7, e -> e != hit && e.distanceToSqr(at) < 49).stream().sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(at))).limit(3).toList();
		double turn = random.nextDouble() * Math.PI * 2;
		for (int n = 0; n < 3; n++) {
			Bolt small = create(player, element, damage * 0.35);
			small.passed = hit;
			small.weapon = weapon;
			small.setPos(at);
			Vec3 way = n < others.size() ? others.get(n).getBoundingBox().getCenter().subtract(at) : new Vec3(Math.cos(turn + n * 2.1), 0.2, Math.sin(turn + n * 2.1));
			small.shoot(way.x, way.y, way.z, 1.1F, 0);
			level.addFreshEntity(small);
		}
		level.playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 1.6F);
	}

	private void write(Entity hit) {
		if (writes && getOwner() instanceof ServerPlayer player) {
			RealmEffects.write(player, from, position(), element, hit);
		}
	}
}
