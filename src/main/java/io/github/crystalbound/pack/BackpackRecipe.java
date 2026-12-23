package io.github.crystalbound.pack;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.TransmuteRecipe;

/** A bigger backpack is sewn around a smaller one and takes over its content, name and everything else. */
public final class BackpackRecipe extends ShapedRecipe {
	private static final MapCodec<ShapedRecipe> CODEC = RecordCodecBuilder.<BackpackRecipe>mapCodec(i -> i.group(
			Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo), CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r -> r.bookInfo),
			ShapedRecipePattern.MAP_CODEC.forGetter(r -> r.pattern), ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result))
			.apply(i, BackpackRecipe::new)).xmap(r -> r, r -> (BackpackRecipe) r);
	private static final StreamCodec<RegistryFriendlyByteBuf, ShapedRecipe> STREAM_CODEC = StreamCodec.composite(
			Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo, CraftingRecipe.CraftingBookInfo.STREAM_CODEC, r -> r.bookInfo,
			ShapedRecipePattern.STREAM_CODEC, r -> r.pattern, ItemStackTemplate.STREAM_CODEC, r -> r.result, BackpackRecipe::new)
			.map(r -> r, r -> (BackpackRecipe) r);
	static final RecipeSerializer<ShapedRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	private final ShapedRecipePattern pattern;
	private final ItemStackTemplate result;

	private BackpackRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo, ShapedRecipePattern pattern, ItemStackTemplate result) {
		super(commonInfo, bookInfo, pattern, result);
		this.pattern = pattern;
		this.result = result;
	}

	@Override
	public RecipeSerializer<ShapedRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		for (ItemStack stack : input.items()) {
			if (stack.getItem() instanceof BackpackItem) {
				return TransmuteRecipe.createWithOriginalComponents(result, stack);
			}
		}
		return super.assemble(input);
	}
}
