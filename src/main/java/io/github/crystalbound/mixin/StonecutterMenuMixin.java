package io.github.crystalbound.mixin;

import io.github.crystalbound.RecipeLock;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StonecutterMenu.class)
abstract class StonecutterMenuMixin {
	@Shadow
	@Final
	Slot resultSlot;
	@Shadow
	@Final
	private ResultContainer resultContainer;
	@Unique
	private Player crystalbound$player;

	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
	private void crystalbound$remember(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo info) {
		crystalbound$player = inventory.player;
	}

	@Inject(method = "setupResultSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/StonecutterMenu;broadcastChanges()V"))
	private void crystalbound$lock(int index, CallbackInfo info) {
		if (resultContainer.getRecipeUsed() != null && !RecipeLock.allowed(crystalbound$player, resultContainer.getRecipeUsed())) {
			resultContainer.setRecipeUsed(null);
			resultSlot.set(ItemStack.EMPTY);
		}
	}
}
