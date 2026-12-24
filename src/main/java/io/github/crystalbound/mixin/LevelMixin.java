package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossPart;
import io.github.crystalbound.herald.FloatingPiece;
import io.github.crystalbound.herald.Pieces;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The limbs of the great bosses can be aimed at like entities of their own, and whoever looks for enemies around finds a boss by its limbs. */
@Mixin(Level.class)
abstract class LevelMixin implements BossPart.Holder, Pieces.Holder {
	/** Null until the first one appears. */
	@Unique
	private CopyOnWriteArrayList<FloatingPiece> crystalbound$pieces;

	@Override
	public List<FloatingPiece> crystalbound$pieces() {
		return crystalbound$pieces == null ? List.of() : crystalbound$pieces;
	}

	@Override
	public void crystalbound$add(FloatingPiece piece) {
		if (crystalbound$pieces == null) {
			crystalbound$pieces = new CopyOnWriteArrayList<>();
		}
		crystalbound$pieces.addIfAbsent(piece);
	}

	@Unique
	private final Set<Boss> crystalbound$bosses = BossPart.none();

	@Override
	public Set<Boss> crystalbound$bosses() {
		return crystalbound$bosses;
	}

	@ModifyReturnValue(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;", at = @At("RETURN"))
	private List<Entity> crystalbound$parts(List<Entity> found, Entity except, AABB box, Predicate<? super Entity> selector) {
		for (Boss boss : BossPart.bosses((Level) (Object) this)) {
			if (boss != except) {
				boss.body().parts().stream().filter(part -> part.getBoundingBox().intersects(box) && selector.test(part)).forEach(found::add);
			}
		}
		if (crystalbound$pieces != null && !crystalbound$pieces.isEmpty()) {
			Pieces.find((Level) (Object) this, box, selector, found);
		}
		return found;
	}

	@Inject(method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V", at = @At("TAIL"))
	private <T extends Entity> void crystalbound$byLimbs(EntityTypeTest<Entity, T> type, AABB box, Predicate<? super T> selector, List<? super T> output, int most, CallbackInfo info) {
		for (Boss boss : BossPart.bosses((Level) (Object) this)) {
			T found = type.tryCast(boss);
			if (found != null && output.size() < most && !output.contains(found) && BossPart.touches(boss, box) && selector.test(found)) {
				output.add(found);
			}
		}
	}
}
