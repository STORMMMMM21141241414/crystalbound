package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.guild.contract.Exams;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The title of a master hunter stands before their name. */
@Mixin(Player.class)
abstract class MasterNameMixin {
	@ModifyReturnValue(method = "getDisplayName", at = @At("RETURN"))
	private Component crystalbound$title(Component name) {
		Player player = (Player) (Object) this;
		return player.getAttachedOrElse(Exams.MASTER, false) ? Component.translatable("rank.crystalbound.master.title", name).withStyle(style -> style.withColor(0xFFD25A)) : name;
	}
}
