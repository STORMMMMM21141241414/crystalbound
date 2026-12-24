package io.github.crystalbound.mixin;

import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.guild.contract.Trials;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A boss of a trial gives neither loot nor experience and does not count for the story again. */
@Mixin(Boss.class)
abstract class BossTrialMixin {
	@Inject(method = "die", at = @At(value = "INVOKE", target = "Lio/github/crystalbound/boss/BossFight;participants()Ljava/util/List;", ordinal = 0), cancellable = true)
	private void crystalbound$trial(DamageSource source, CallbackInfo info) {
		Boss boss = (Boss) (Object) this;
		if (Trials.isTrial(boss)) {
			boss.setHealth(1);
			Trials.won(boss);
			info.cancel();
		}
	}
}
