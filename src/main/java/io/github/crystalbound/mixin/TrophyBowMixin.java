package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.gear.Gear;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Silent Bow. */
@Mixin(BowItem.class)
abstract class TrophyBowMixin {
	@WrapWithCondition(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
	private boolean crystalbound$silent(Level level, Entity except, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, @Local(argsOnly = true) ItemStack bow) {
		return !Gear.is(bow, "silent_bow");
	}
}
