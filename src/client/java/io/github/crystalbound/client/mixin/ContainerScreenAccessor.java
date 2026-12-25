package io.github.crystalbound.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
	@Accessor("leftPos")
	int crystalbound$left();

	@Accessor("topPos")
	int crystalbound$top();

	@Accessor("imageWidth")
	int crystalbound$width();

	@Accessor("imageHeight")
	int crystalbound$height();

	@Invoker("getHoveredSlot")
	Slot crystalbound$slot(double x, double y);
}
