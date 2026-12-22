package io.github.crystalbound.entity;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Teams;
import io.github.crystalbound.item.CaptureCrystalItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A thrown crystal or net trap. A throw that hits no wild companion drops the item again. */
public class ThrownCatchItem extends ThrowableItemProjectile {
	private static final int NET_TICKS = 100;
	/** Net traps only hold companions up to this width. */
	private static final float NET_MAX_WIDTH = 1.0F;

	public ThrownCatchItem(EntityType<? extends ThrownCatchItem> type, Level level) {
		super(type, level);
	}

	public ThrownCatchItem(Level level, LivingEntity owner, ItemStack stack) {
		super(ModEntities.THROWN_CATCH_ITEM, owner, level, stack);
	}

	public static InteractionResult throwFrom(Level level, Player player, ItemStack stack) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 0.8F);
		if (level instanceof ServerLevel serverLevel) {
			Projectile.spawnProjectileFromRotation(ThrownCatchItem::new, serverLevel, stack, player, 0.0F, 1.5F, 0.5F);
		}
		player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
		player.getCooldowns().addCooldown(stack, 10);
		stack.consume(1, player);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected Item getDefaultItem() {
		return ModItems.CATCH_CRYSTAL;
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		super.onHitEntity(hit);
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		boolean used = false;
		if (hit.getEntity() instanceof PalEntity pal && !pal.isTame() && getOwner() instanceof ServerPlayer player) {
			if (getItem().getItem() instanceof CaptureCrystalItem crystal) {
				used = Teams.tryCatch(player, pal, getItem(), crystal.bonus);
			} else if (pal.getBbWidth() <= NET_MAX_WIDTH) {
				pal.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, NET_TICKS, 9), player);
				used = true;
			} else {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.too_big_for_net"));
			}
		}
		if (!used) {
			spawnAtLocation(level, getItem());
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult hit) {
		super.onHitBlock(hit);
		if (level() instanceof ServerLevel level) {
			spawnAtLocation(level, getItem());
		}
	}

	@Override
	protected void onHit(HitResult hit) {
		super.onHit(hit);
		if (!level().isClientSide()) {
			discard();
		}
	}
}
