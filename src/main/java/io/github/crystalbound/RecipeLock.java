package io.github.crystalbound;

import io.github.crystalbound.core.RecipePack;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;

/** Decides on the server whether a recipe may be used. Recipes in no pack are always free. */
public final class RecipeLock {
	/** Marks a machine opened in creative mode: it may make everything. */
	private static final String ALL = "*";

	private RecipeLock() {
	}

	static void register() {
		// Furnaces and crafters work without a player, so they remember what their users know.
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer serverPlayer) {
				BlockEntity block = level.getBlockEntity(hit.getBlockPos());
				if (block instanceof AbstractFurnaceBlockEntity || block instanceof CrafterBlockEntity) {
					Set<String> known = new LinkedHashSet<>(block.getAttachedOrElse(ModAttachments.OPERATOR_PACKS, Set.of()));
					if (known.addAll(serverPlayer.isCreative() ? Set.of(ALL) : Progression.get(serverPlayer).packs())) {
						block.setAttached(ModAttachments.OPERATOR_PACKS, known);
						block.setChanged();
					}
				}
			}
			return InteractionResult.PASS;
		});
	}

	/** Matches the pack JSON: {@code namespace:recipe@type}. */
	private static Optional<RecipePack> packOf(RecipeHolder<?> recipe) {
		return RecipePack.find(ModData.packs(), recipe.id().identifier().toString(),
				BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType()).getPath());
	}

	public static boolean allowed(Player player, RecipeHolder<?> recipe) {
		return !(player instanceof ServerPlayer serverPlayer) || serverPlayer.isCreative()
				|| packOf(recipe).map(p -> Progression.get(serverPlayer).packs().contains(p.id())).orElse(true);
	}

	public static boolean allowed(BlockEntity machine, RecipeHolder<?> recipe) {
		Set<String> known = machine == null ? Set.of() : machine.getAttachedOrElse(ModAttachments.OPERATOR_PACKS, Set.of());
		return known.contains(ALL) || packOf(recipe).map(p -> known.contains(p.id())).orElse(true);
	}

	public static Collection<RecipeHolder<?>> filter(ServerPlayer player, Collection<RecipeHolder<?>> recipes) {
		return recipes.stream().filter(r -> allowed(player, r)).toList();
	}

	/** Shows a newly bought pack in the recipe book. */
	static void awardPack(ServerPlayer player, RecipePack pack) {
		List<RecipeHolder<?>> recipes = player.level().getServer().getRecipeManager().getRecipes().stream()
				.filter(r -> packOf(r).filter(pack::equals).isPresent()).toList();
		player.awardRecipes(recipes);
	}
}
