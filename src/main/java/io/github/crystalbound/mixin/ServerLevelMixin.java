package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.boss.BossPart;
import io.github.crystalbound.boss.PlacedBlocks;
import io.github.crystalbound.story.ArenaTouch;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.trophy.Graves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Clicks on the limb of a boss, and nobody changes the arenas of the story. The own grave answers everywhere. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
	@ModifyReturnValue(method = "getEntityOrPart", at = @At("RETURN"))
	private Entity crystalbound$part(Entity found, int id) {
		return found != null ? found : BossPart.bosses((ServerLevel) (Object) this).stream().flatMap(boss -> boss.body().parts().stream())
				.filter(part -> part.getId() == id).findFirst().orElse(null);
	}

	@ModifyReturnValue(method = "mayInteract", at = @At("RETURN"))
	private boolean crystalbound$protect(boolean may, Entity entity, BlockPos pos) {
		ServerLevel level = (ServerLevel) (Object) this;
		if (may && entity instanceof ServerPlayer owner && Graves.isOwner(owner, pos)) {
			return true;
		}
		if (may && entity instanceof Player builder && PlacedBlocks.allows(level, builder, pos)) {
			return true;
		}
		return may && (!(entity instanceof Player visitor) || io.github.crystalbound.city.Protection.allows(level, visitor, pos)) && (!LastTemple.isProtected(level, pos) || entity instanceof Player builder && builder.isCreative() || level.getBlockState(pos).getBlock() instanceof ArenaTouch) && (!Cosmos.isProtected(level, pos) || entity instanceof Player player && player.isCreative() || level.getBlockState(pos).getBlock() instanceof ArenaTouch);
	}
}
