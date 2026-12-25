package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.crystalbound.boss.PlacedBlocks;
import io.github.crystalbound.city.CityBuilding;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An arena remembers what players build during a fight, also the second half of a door and the arms of a fence. */
@Mixin(BlockItem.class)
abstract class BlockItemMixin {
	/** What players build in a city. */
	@WrapOperation(method = "place", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BlockItem;placeBlock(Lnet/minecraft/world/item/context/BlockPlaceContext;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean crystalbound$city(BlockItem item, BlockPlaceContext context, BlockState state, Operation<Boolean> place) {
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return place.call(item, context, state);
		}
		if (CityBuilding.refuses(level, player, context.getClickedPos(), state)) {
			CityBuilding.refused(player, context.getClickedPos());
			return false;
		}
		boolean placed = place.call(item, context, state);
		if (placed) {
			CityBuilding.placed(level, context.getClickedPos(), state);
		}
		return placed;
	}

	@WrapMethod(method = "place")
	private InteractionResult crystalbound$remember(BlockPlaceContext context, Operation<InteractionResult> place) {
		if (!(context.getLevel() instanceof ServerLevel level) || context.getPlayer() == null || PlacedBlocks.builtAgainst(level, context.getClickedPos()) == null) {
			return place.call(context);
		}
		Map<BlockPos, BlockState> before = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(context.getClickedPos().offset(-1, -1, -1), context.getClickedPos().offset(1, 1, 1))) {
			before.put(pos.immutable(), level.getBlockState(pos));
		}
		InteractionResult result = place.call(context);
		if (result.consumesAction()) {
			before.forEach((pos, state) -> {
				if (level.getBlockState(pos) != state) {
					PlacedBlocks.remember(level, pos, state);
				}
			});
		}
		return result;
	}
}
