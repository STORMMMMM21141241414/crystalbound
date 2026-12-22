package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.village.VillageHouses;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(JigsawPlacement.class)
abstract class JigsawPlacementMixin {
	@WrapOperation(method = "addPieces*", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool;getRandomTemplate(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/level/levelgen/structure/pools/StructurePoolElement;"))
	private static StructurePoolElement crystalbound$villageSquare(StructureTemplatePool pool, RandomSource random, Operation<StructurePoolElement> original,
			@Local(argsOnly = true) Structure.GenerationContext context) {
		return VillageHouses.square(context.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL), pool, random, original.call(pool, random));
	}
}
