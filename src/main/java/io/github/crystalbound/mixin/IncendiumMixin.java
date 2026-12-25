package io.github.crystalbound.mixin;

import io.github.crystalbound.nether.Incendium;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerFunctionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Incendium calls its monsters and weapons with functions that run in every tick. Only its biomes are wanted. */
@Mixin(ServerFunctionManager.class)
abstract class IncendiumMixin {
	@Inject(method = "execute", at = @At("HEAD"), cancellable = true)
	private void crystalbound$onlyBiomes(CommandFunction<CommandSourceStack> function, CommandSourceStack sender, CallbackInfo info) {
		if (Incendium.silenced(function.id())) {
			info.cancel();
		}
	}

	/** The command and other functions ask here. */
	@Inject(method = "get", at = @At("HEAD"), cancellable = true)
	private void crystalbound$unknown(Identifier id, CallbackInfoReturnable<Optional<CommandFunction<CommandSourceStack>>> info) {
		if (Incendium.silenced(id)) {
			info.setReturnValue(Optional.empty());
		}
	}
}
