package io.github.crystalbound;

import io.github.crystalbound.core.RecipePack;
import io.github.crystalbound.tier.GearRecipe;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;

/** What the recipes of a pack look like, for the book in which they are unlocked. The client only knows recipes that were unlocked already. */
public final class RecipePages {
	/** Of a slot that takes many things, such as any kind of planks. They are shown in turn. */
	private static final int KINDS = 6;

	/** One recipe. {@code wide}: slots in a row; a slot without anything is empty. */
	public record Page(ItemStack station, int wide, List<List<ItemStack>> slots, ItemStack result) {
		static final StreamCodec<RegistryFriendlyByteBuf, Page> CODEC = StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, Page::station, ByteBufCodecs.VAR_INT, Page::wide,
				ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()), Page::slots, ItemStack.OPTIONAL_STREAM_CODEC, Page::result, Page::new);
	}

	public record PagesPayload(String pack, List<Page> pages) implements CustomPacketPayload {
		public static final Type<PagesPayload> TYPE = new Type<>(Crystalbound.id("recipe_pages"));
		static final StreamCodec<RegistryFriendlyByteBuf, PagesPayload> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, PagesPayload::pack,
				Page.CODEC.apply(ByteBufCodecs.list()), PagesPayload::pages, PagesPayload::new);

		@Override
		public Type<PagesPayload> type() {
			return TYPE;
		}
	}

	private RecipePages() {
	}

	static void send(ServerPlayer player, String packId) {
		ModData.packs().stream().filter(pack -> pack.id().equals(packId)).findFirst()
				.ifPresent(pack -> Network.send(player, new PagesPayload(packId, pages(player, pack))));
	}

	public static List<Page> pages(ServerPlayer player, RecipePack pack) {
		ContextMap context = SlotDisplayContext.fromLevel(player.level());
		List<Page> pages = new ArrayList<>();
		for (RecipeHolder<?> recipe : RecipeLock.recipes(player, pack)) {
			Page page = page(recipe.value(), context);
			if (page != null && !page.result().isEmpty()) {
				pages.add(page);
			}
		}
		return pages;
	}

	private static Page page(Recipe<?> recipe, ContextMap context) {
		if (recipe instanceof GearRecipe gear) {
			List<List<ItemStack>> slots = gear.costs().stream().map(cost -> cost.any().stream().limit(KINDS).map(item -> new ItemStack(item, cost.count())).toList()).toList();
			return new Page(new ItemStack(ModBlocks.REINFORCING_FORGE), slots.size() > 9 ? 4 : 3, slots, gear.result());
		}
		List<RecipeDisplay> displays = recipe.display();
		if (displays.isEmpty()) {
			return null;
		}
		RecipeDisplay display = displays.getFirst();
		int wide = display instanceof ShapedCraftingRecipeDisplay shaped ? shaped.width() : 3;
		List<SlotDisplay> slots = switch (display) {
			case ShapedCraftingRecipeDisplay shaped -> shaped.ingredients();
			case ShapelessCraftingRecipeDisplay shapeless -> shapeless.ingredients();
			case FurnaceRecipeDisplay furnace -> List.of(furnace.ingredient());
			case StonecutterRecipeDisplay cutter -> List.of(cutter.input());
			case SmithingRecipeDisplay smithing -> List.of(smithing.template(), smithing.base(), smithing.addition());
			default -> Collections.emptyList();
		};
		return new Page(display.craftingStation().resolveForFirstStack(context), wide,
				slots.stream().map(slot -> slot.resolveForStacks(context).stream().filter(stack -> !stack.isEmpty()).limit(KINDS).toList()).toList(), display.result().resolveForFirstStack(context));
	}
}
