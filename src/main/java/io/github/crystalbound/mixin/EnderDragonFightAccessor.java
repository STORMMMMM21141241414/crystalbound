package io.github.crystalbound.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EnderDragonFight.class)
public interface EnderDragonFightAccessor {
	@Invoker("spawnExitPortal")
	void crystalbound$exitPortal(boolean active);

	@Invoker("spawnNewGateway")
	void crystalbound$gateway();

	@Accessor("exitPortalLocation")
	BlockPos crystalbound$portal();

	@Accessor("exitPortalLocation")
	void crystalbound$setPortal(BlockPos pos);

	@Accessor("needsStateScanning")
	boolean crystalbound$isNew();

	@Accessor("needsStateScanning")
	void crystalbound$setNew(boolean isNew);

	@Invoker("hasActiveExitPortal")
	boolean crystalbound$isOpen();
}
