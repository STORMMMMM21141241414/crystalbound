package io.github.crystalbound.client.map.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.crystalbound.client.ClientSettings;
import io.github.crystalbound.client.map.DioramaMap;
import io.github.crystalbound.client.map.WalkedChunks;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every chunk that comes to Diorama's map while playing goes through {@code schedule}. Only walked ones get past it. */
@Pseudo
@Mixin(targets = "dev.diorama.MapSession", remap = false)
public abstract class DioramaSessionMixin {
	/** The light of a chunk comes a moment after its blocks. */
	private static final long CRYSTALBOUND$DELAY = 250;

	@Shadow
	@Final
	private ClientLevel level;

	@Shadow
	private void schedule(int chunkX, int chunkZ, long delay, int[] box) {
	}

	@Shadow
	public static void close(boolean saveUnsaved) {
	}

	@Inject(method = "mapFolder", at = @At("RETURN"))
	private static void crystalbound$open(CallbackInfoReturnable<Path> result) {
		DioramaMap.open(result.getReturnValue());
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private static void crystalbound$reopen(CallbackInfo info) {
		if (DioramaMap.takeReopen()) {
			close(true);
		}
	}

	@Inject(method = "tickSession", at = @At("HEAD"))
	private void crystalbound$walk(Minecraft minecraft, CallbackInfo info) {
		WalkedChunks walked = DioramaMap.walked();
		if (walked != null && minecraft.player != null && minecraft.player.level() == level) {
			for (WalkedChunks.Spot spot : walked.stand(minecraft.player.getBlockX() >> 4, minecraft.player.getBlockZ() >> 4, ClientSettings.mapRadius())) {
				schedule(spot.x(), spot.z(), CRYSTALBOUND$DELAY, null);
			}
		}
	}

	@Inject(method = "schedule", at = @At("HEAD"), cancellable = true)
	private void crystalbound$onlyWalked(int chunkX, int chunkZ, long delay, int[] box, CallbackInfo info) {
		WalkedChunks walked = DioramaMap.walked();
		if (walked != null && !walked.has(chunkX, chunkZ)) {
			info.cancel();
		}
	}

	/** On the way to another dimension Diorama leaves unfinished land to the save. That would lose it here. */
	@ModifyExpressionValue(method = "switchTraceNanos", at = @At(value = "FIELD", target = "Ldev/diorama/Settings;mapSavedChunks:Z"))
	private boolean crystalbound$finish(boolean fromSave) {
		return fromSave && !DioramaMap.walkedOnly();
	}
}
