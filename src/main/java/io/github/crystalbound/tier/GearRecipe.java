package io.github.crystalbound.tier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.realm.PileRecipe.Pile;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Made at a Reinforcing Forge, and what is Legendary by a master smith. No crafting table knows it. See {@link MasterSmith}. */
public final class GearRecipe implements Recipe<SingleRecipeInput> {
	private static final MapCodec<GearRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Tier.CODEC.fieldOf("tier").forGetter(GearRecipe::tier),
			Codec.STRING.optionalFieldOf("boss", "").forGetter(GearRecipe::boss), Pile.CODEC.listOf(1, 12).fieldOf("ingredients").forGetter(r -> r.piles),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result)).apply(i, GearRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, GearRecipe> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8.map(Tier::parse, Tier::id), GearRecipe::tier,
			ByteBufCodecs.STRING_UTF8, GearRecipe::boss, Pile.STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.piles, ItemStackTemplate.STREAM_CODEC, r -> r.result, GearRecipe::new);
	static final RecipeSerializer<GearRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);
	public static final RecipeType<GearRecipe> TYPE = new RecipeType<>() {
		@Override
		public String toString() {
			return "crystalbound:gear";
		}
	};

	private final Tier tier;
	private final String boss;
	private final List<Pile> piles;
	private final ItemStackTemplate result;

	private GearRecipe(Tier tier, String boss, List<Pile> piles, ItemStackTemplate result) {
		this.tier = tier;
		this.boss = boss;
		this.piles = piles;
		this.result = result;
	}

	public Tier tier() {
		return tier;
	}

	/** Whoever has beaten this boss knows the recipe. Empty if it belongs to a biome. */
	public String boss() {
		return boss;
	}

	public ItemStack result() {
		return result.create();
	}

	public List<Cost> costs() {
		return piles.stream().map(pile -> {
			List<Item> items = pile.item().items().map(Holder::value).toList();
			return new Cost(items, pile.count(), items.size() == 1 ? "" : Tiers.label(items), false);
		}).toList();
	}

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(SingleRecipeInput input) {
		return result();
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public boolean showNotification() {
		return true;
	}

	@Override
	public String group() {
		return "";
	}

	@Override
	public RecipeSerializer<GearRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<GearRecipe> getType() {
		return TYPE;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.CRAFTING_EQUIPMENT;
	}
}
