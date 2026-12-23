package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import io.github.crystalbound.boss.PlacedBlocks;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** An arena remembers what players build during a fight, also the second half of a door and the arms of a fence. */
@Mixin(BlockItem.class)
abstract class BlockItemMixin {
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
