package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.crystalbound.boss.PlacedBlocks;
import io.github.crystalbound.city.Cities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

/** Nobody drowns or burns a boss or a city with a bucket. */
@Mixin(BucketItem.class)
abstract class BucketItemMixin {
	@WrapMethod(method = "emptyContents")
	private boolean crystalbound$dry(LivingEntity user, Level level, BlockPos pos, BlockHitResult hit, Operation<Boolean> empty) {
		if (level instanceof ServerLevel server && (PlacedBlocks.builtAgainst(server, pos) != null || user instanceof Player player && !player.isCreative() && Cities.at(level, pos) != null)) {
			server.getChunkSource().blockChanged(pos);
			return false;
		}
		return empty.call(user, level, pos, hit);
	}
}
