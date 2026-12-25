package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.gear.RealmEffectsH;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BowItem.class)
abstract class BowItemMixin {
	/** Quick Draw: a quarter less time for the same power. The Clockbow needs none after a dodge. */
	@ModifyExpressionValue(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BowItem;getPowerForTime(I)F"))
	private float crystalbound$quickDraw(float power, @Local(argsOnly = true) LivingEntity entity, @Local(name = "timeHeld") int timeHeld) {
		if (RealmEffectsH.drawn(entity)) {
			return 1;
		}
		return entity.getAttachedOrElse(ModAttachments.PROGRESS, PlayerProgress.EMPTY).skills().has(Skill.QUICK_DRAW)
				? BowItem.getPowerForTime(Math.round(timeHeld / 0.75F)) : power;
	}
}
