package io.github.crystalbound.mixin;

import io.github.crystalbound.story.end.Ending;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The dragon is gone. Somebody else waits in the End. */
@Mixin(EnderDragonFight.class)
abstract class EnderDragonFightMixin {
	@Shadow
	private ServerLevel level;

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void crystalbound$noDragon(CallbackInfo info) {
		Ending.tick(level, (EnderDragonFightAccessor) this);
		info.cancel();
	}

	@Inject(method = "tryRespawn", at = @At("HEAD"), cancellable = true)
	private void crystalbound$noNewDragon(CallbackInfo info) {
		info.cancel();
	}
}
