package io.github.crystalbound.mixin;

import io.github.crystalbound.gear.RealmEffectsC;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gilded Coin: villages pay more. */
@Mixin(AbstractVillager.class)
abstract class AbstractVillagerMixin {
	@Inject(method = "notifyTrade", at = @At("TAIL"))
	private void crystalbound$paid(MerchantOffer offer, CallbackInfo info) {
		if (((AbstractVillager) (Object) this).getTradingPlayer() instanceof ServerPlayer player) {
			RealmEffectsC.paid(player, offer);
		}
	}
}
