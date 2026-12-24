package io.github.crystalbound.mixin;

import io.github.crystalbound.guild.contract.Standing;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class VillagerPriceMixin {
	/** The whole village is thankful after a raid was beaten. */
	@Inject(method = "updateSpecialPrices", at = @At("TAIL"))
	private void crystalbound$sale(Player player, CallbackInfo info) {
		int sale = player.getAttachedOrElse(Standing.SALE, 0);
		if (sale > 0) {
			for (MerchantOffer offer : ((Villager) (Object) this).getOffers()) {
				offer.addToSpecialPriceDiff(-Math.max(1, offer.getBaseCostA().getCount() * sale / 100));
			}
		}
	}
}
