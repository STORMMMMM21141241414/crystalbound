package io.github.crystalbound;

import io.github.crystalbound.forge.ForgeBlock;
import io.github.crystalbound.forge.ForgeMenu;
import io.github.crystalbound.realm.GlowBlock;
import io.github.crystalbound.village.QuestBoardBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
	public static final Block REINFORCING_FORGE = block("reinforcing_forge", ForgeBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.DEEPSLATE).strength(3.5F, 6).sound(SoundType.ANVIL).lightLevel(state -> 9).noOcclusion());
	public static final Block QUEST_BOARD = block("quest_board", QuestBoardBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(2, 3).sound(SoundType.WOOD).noOcclusion());
	/** Nothing but light, see the Lantern Set. */
	public static final Block GLOW = block("glow", GlowBlock::new, BlockBehaviour.Properties.of().replaceable().noCollision().noLootTable().air().lightLevel(state -> 10));
	public static final MenuType<ForgeMenu> FORGE_MENU = Registry.register(BuiltInRegistries.MENU, Crystalbound.id("reinforcing_forge"),
			new MenuType<>(ForgeMenu::new, FeatureFlags.VANILLA_SET));

	private ModBlocks() {
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	static void register() {
	}
}
