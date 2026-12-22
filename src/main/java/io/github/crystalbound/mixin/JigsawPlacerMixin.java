package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.village.VillageHouses;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.core.Registry;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
abstract class JigsawPlacerMixin {
	@Shadow
	@Final
	private Registry<StructureTemplatePool> pools;
	@Shadow
	@Final
	private List<? super PoolElementStructurePiece> pieces;

	@WrapOperation(method = "tryPlacingChildren", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool;getShuffledTemplates(Lnet/minecraft/util/RandomSource;)Ljava/util/List;"))
	private List<StructurePoolElement> crystalbound$specialHouses(StructureTemplatePool pool, RandomSource random, Operation<List<StructurePoolElement>> original) {
		return VillageHouses.first(pools, pool, pieces, random, original.call(pool, random));
	}

	@WrapOperation(method = "tryPlacingChildren", at = @At(value = "INVOKE", target = "Ljava/util/OptionalInt;orElse(I)I"))
	private int crystalbound$roomForTowers(OptionalInt height, int other, Operation<Integer> original, @Local(ordinal = 1) StructurePoolElement target) {
		return VillageHouses.room(target, original.call(height, other));
	}
}
