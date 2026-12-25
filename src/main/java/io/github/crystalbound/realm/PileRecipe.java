package io.github.crystalbound.realm;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.NormalCraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;

/** A shapeless recipe that takes several of an ingredient. All of them lie as a stack in one slot, so more fits than nine items. */
public final class PileRecipe extends NormalCraftingRecipe {
	public record Pile(Ingredient item, int count) {
		public static final Codec<Pile> CODEC = RecordCodecBuilder.create(i -> i.group(
				Ingredient.CODEC.fieldOf("item").forGetter(Pile::item), Codec.intRange(1, 64).fieldOf("count").forGetter(Pile::count)).apply(i, Pile::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Pile> STREAM_CODEC = StreamCodec.composite(
				Ingredient.CONTENTS_STREAM_CODEC, Pile::item, ByteBufCodecs.VAR_INT, Pile::count, Pile::new);

		boolean in(ItemStack stack) {
			return stack.getCount() >= count && item.test(stack);
		}
	}

	private static final MapCodec<PileRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo), CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r -> r.bookInfo),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result), Pile.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(r -> r.piles)).apply(i, PileRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, PileRecipe> STREAM_CODEC = StreamCodec.composite(
			Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo, CraftingRecipe.CraftingBookInfo.STREAM_CODEC, r -> r.bookInfo,
			ItemStackTemplate.STREAM_CODEC, r -> r.result, Pile.STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.piles, PileRecipe::new);
	public static final RecipeSerializer<PileRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	private final ItemStackTemplate result;
	private final List<Pile> piles;

	private PileRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo, ItemStackTemplate result, List<Pile> piles) {
		super(commonInfo, bookInfo);
		this.result = result;
		this.piles = piles;
	}

	public static void register() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Crystalbound.id("pile"), SERIALIZER);
	}

	public List<Pile> piles() {
		return piles;
	}

	@Override
	public RecipeSerializer<PileRecipe> getSerializer() {
		return SERIALIZER;
	}

	/** Every single item, so that the recipe book knows whether the player has enough. */
	@Override
	protected PlacementInfo createPlacementInfo() {
		List<Ingredient> all = new ArrayList<>();
		piles.forEach(pile -> {
			for (int i = 0; i < pile.count; i++) {
				all.add(pile.item);
			}
		});
		return PlacementInfo.create(all);
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return input.ingredientCount() == piles.size() && slots(input, 0, new int[piles.size()]) != null;
	}

	/** Which slot holds which pile, or null if one is missing. */
	private int[] slots(CraftingInput input, int pile, int[] found) {
		if (pile == piles.size()) {
			return found;
		}
		slot:
		for (int slot = 0; slot < input.size(); slot++) {
			for (int i = 0; i < pile; i++) {
				if (found[i] == slot) {
					continue slot;
				}
			}
			if (piles.get(pile).in(input.getItem(slot))) {
				found[pile] = slot;
				if (slots(input, pile + 1, found) != null) {
					return found;
				}
			}
		}
		return null;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		return result.create();
	}

	/** Asked exactly once for each result that is taken. Minecraft then removes one item of each slot, so the rest of the pile goes here. */
	@Override
	public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
		int[] slots = slots(input, 0, new int[piles.size()]);
		if (slots != null) {
			for (int i = 0; i < slots.length; i++) {
				input.getItem(slots[i]).shrink(piles.get(i).count - 1);
			}
		}
		return NonNullList.withSize(input.size(), ItemStack.EMPTY);
	}

	@Override
	public List<RecipeDisplay> display() {
		return List.of(new ShapelessCraftingRecipeDisplay(piles.stream().map(PileRecipe::display).toList(),
				new SlotDisplay.ItemStackSlotDisplay(result), new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
	}

	private static SlotDisplay display(Pile pile) {
		return new SlotDisplay.Composite(pile.item.items().<SlotDisplay>map(item -> new SlotDisplay.ItemStackSlotDisplay(new ItemStackTemplate(item, pile.count, DataComponentPatch.EMPTY))).toList());
	}
}
