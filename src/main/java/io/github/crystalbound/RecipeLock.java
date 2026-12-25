package io.github.crystalbound;

import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.RecipePack;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.tier.GearRecipe;
import io.github.crystalbound.tier.Wins;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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

	/** Recipes with this path belong to a species and open with the first victory over it. */
	private static final String DISH = "dish/";

	private RecipeLock() {
	}

	static void register() {
		// Furnaces and crafters work without a player, so they remember what their users know.
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player instanceof ServerPlayer serverPlayer) {
				BlockEntity block = level.getBlockEntity(hit.getBlockPos());
				if (block instanceof AbstractFurnaceBlockEntity || block instanceof CrafterBlockEntity) {
					Set<String> known = new LinkedHashSet<>(block.getAttachedOrElse(ModAttachments.OPERATOR_PACKS, Set.of()));
					if (known.addAll(serverPlayer.isCreative() ? Set.of(ALL) : knowledge(serverPlayer, block instanceof CrafterBlockEntity))) {
						block.setAttached(ModAttachments.OPERATOR_PACKS, known);
						block.setChanged();
					}
				}
			}
			return InteractionResult.PASS;
		});
	}

	private static Set<String> knowledge(ServerPlayer player, boolean dishes) {
		PlayerProgress progress = Progression.get(player);
		Set<String> all = new LinkedHashSet<>(progress.packs());
		if (dishes) {
			progress.knownSpecies().forEach(species -> all.add(DISH + species));
		}
		return all;
	}

	/** Matches the pack JSON: {@code namespace:recipe@type}. */
	private static Optional<RecipePack> packOf(RecipeHolder<?> recipe) {
		return RecipePack.find(ModData.packs(), recipe.id().identifier().toString(),
				BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType()).getPath());
	}

	/** The species whose dish this recipe makes, or null. */
	private static String dishOf(RecipeHolder<?> recipe) {
		Identifier id = recipe.id().identifier();
		return id.getNamespace().equals(Crystalbound.MOD_ID) && id.getPath().startsWith(DISH) ? id.getPath().substring(DISH.length()) : null;
	}

	private static boolean knows(Player player, PlayerProgress progress, RecipeHolder<?> recipe) {
		if (recipe.value() instanceof GearRecipe gear && !gear.boss().isEmpty()) {
			return Wins.has(player, gear.boss());
		}
		String dish = dishOf(recipe);
		return dish != null ? progress.knownSpecies().contains(dish) : packOf(recipe).map(p -> progress.packs().contains(p.id())).orElse(true);
	}

	public static boolean allowed(Player player, RecipeHolder<?> recipe) {
		return !(player instanceof ServerPlayer serverPlayer) || serverPlayer.isCreative()
				|| knows(serverPlayer, Progression.get(serverPlayer), recipe);
	}

	public static boolean allowed(BlockEntity machine, RecipeHolder<?> recipe) {
		Set<String> known = machine == null ? Set.of() : machine.getAttachedOrElse(ModAttachments.OPERATOR_PACKS, Set.of());
		String dish = dishOf(recipe);
		return known.contains(ALL) || (dish != null ? known.contains(DISH + dish) : packOf(recipe).map(p -> known.contains(p.id())).orElse(true));
	}

	public static Collection<RecipeHolder<?>> filter(ServerPlayer player, Collection<RecipeHolder<?>> recipes) {
		return recipes.stream().filter(r -> allowed(player, r)).toList();
	}

	/** Shows a newly bought pack in the recipe book. */
	static void awardPack(ServerPlayer player, RecipePack pack) {
		player.awardRecipes(recipes(player, pack));
	}

	/** In the order of their names. */
	static List<RecipeHolder<?>> recipes(ServerPlayer player, RecipePack pack) {
		return player.level().getServer().getRecipeManager().getRecipes().stream().filter(r -> packOf(r).filter(pack::equals).isPresent())
				.sorted(Comparator.comparing((RecipeHolder<?> r) -> r.id().identifier().toString())).toList();
	}

	/** After the first victory over a species. */
	static void awardDish(ServerPlayer player, PalEntity pal) {
		List<RecipeHolder<?>> recipes = player.level().getServer().getRecipeManager().getRecipes().stream()
				.filter(r -> pal.speciesId().equals(dishOf(r))).toList();
		if (recipes.isEmpty()) {
			// Companions of the new biomes are not for eating.
			return;
		}
		player.awardRecipes(recipes);
		player.sendSystemMessage(Component.translatable("message.crystalbound.new_dish", pal.getType().getDescription(),
				Component.translatable("item.crystalbound.dish_" + pal.speciesId())));
	}
}
