package io.github.crystalbound.city.life;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.CityItems;
import io.github.crystalbound.combat.Combat;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** A net in the air. A caught player can neither glide nor blink, a caught small monster cannot move at all. */
public class NetProjectile extends ThrowableItemProjectile {
	/** Three seconds. */
	public static final int HOLD = 60;
	/** Until when somebody is caught, in the time of the world. The client asks for it before it glides. */
	public static final AttachmentType<Long> CAUGHT = AttachmentRegistry.create(Crystalbound.id("netted"), b -> b.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly()));

	public NetProjectile(EntityType<? extends NetProjectile> type, Level level) {
		super(type, level);
	}

	public static boolean isCaught(Entity who) {
		return who.getAttachedOrElse(CAUGHT, 0L) > who.level().getGameTime();
	}

	/** At somebody who may be running. */
	static void shoot(ServerLevel level, LivingEntity thrower, LivingEntity at) {
		NetProjectile net = create(level, thrower);
		double far = thrower.distanceTo(at);
		Vec3 way = at.position().add(0, at.getBbHeight() * 0.6, 0).add(at.getDeltaMovement().multiply(far / 1.5, 0, far / 1.5)).subtract(net.position());
		net.shoot(way.x, way.y + far * 0.05, way.z, 1.5F, 2);
		level.addFreshEntity(net);
		level.playSound(null, thrower, SoundEvents.FISHING_BOBBER_THROW, thrower.getSoundSource(), 1, 0.6F);
	}

	/** Out of the hand of a player. */
	public static void throwBy(ServerLevel level, Player player) {
		NetProjectile net = create(level, player);
		net.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.5F, 0.5F);
		level.addFreshEntity(net);
		level.playSound(null, player, SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1, 0.6F);
	}

	private static NetProjectile create(ServerLevel level, LivingEntity thrower) {
		NetProjectile net = new NetProjectile(CityEntities.NET, level);
		net.setOwner(thrower);
		net.setPos(thrower.getX(), thrower.getEyeY() - 0.1, thrower.getZ());
		net.setItem(new ItemStack(CityItems.NET));
		return net;
	}

	@Override
	protected Item getDefaultItem() {
		return CityItems.NET;
	}

	/** Not a boss and not much larger than a person. */
	public static boolean isSmall(LivingEntity mob) {
		return !Combat.isBoss(mob) && mob.getBbWidth() <= 1.4F && mob.getBbHeight() <= 2.2F;
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && !(getOwner() instanceof CityPerson && entity instanceof CityPerson);
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (hit.getEntity() instanceof ServerPlayer player && getOwner() instanceof CityGuard) {
			player.setAttached(CAUGHT, level.getGameTime() + HOLD);
			player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, HOLD, 2, false, false));
			player.sendOverlayMessage(Component.translatable("message.crystalbound.city.netted"));
			burst(level, player);
		} else if (hit.getEntity() instanceof Mob mob && !(mob instanceof CityPerson) && getOwner() instanceof ServerPlayer player) {
			if (isSmall(mob)) {
				Combat.hold(mob, HOLD);
				burst(level, mob);
			} else {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.city.too_large"));
			}
		}
		discard();
	}

	private static void burst(ServerLevel level, Entity who) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBWEB.defaultBlockState()), who.getX(), who.getY(0.5), who.getZ(), 40, 0.4, 0.6, 0.4, 0);
		level.playSound(null, who, SoundEvents.COBWEB_PLACE, SoundSource.NEUTRAL, 1.2F, 0.7F);
	}

	@Override
	protected void onHitBlock(BlockHitResult hit) {
		super.onHitBlock(hit);
		if (level() instanceof ServerLevel) {
			discard();
		}
	}
}
