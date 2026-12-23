package io.github.crystalbound;

import io.github.crystalbound.forge.ForgeBlock;
import io.github.crystalbound.forge.ForgeMenu;
import io.github.crystalbound.realm.GlowBlock;
import io.github.crystalbound.realm.HangingWaterBlock;
import io.github.crystalbound.story.ArenaLanternBlock;
import io.github.crystalbound.story.CosmosLightBlock;
import io.github.crystalbound.story.StoryAltarBlock;
import io.github.crystalbound.story.last.CosmosPortalBlock;
import io.github.crystalbound.story.last.HaloBlock;
import io.github.crystalbound.story.last.KeystoneFrameBlock;
import io.github.crystalbound.story.last.RestStoneBlock;
import io.github.crystalbound.story.last.StarDoorBlock;
import io.github.crystalbound.story.last.StarGateBlock;
import io.github.crystalbound.story.last.StoryLampBlock;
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
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
	public static final Block REINFORCING_FORGE = block("reinforcing_forge", ForgeBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.DEEPSLATE).strength(3.5F, 6).sound(SoundType.ANVIL).lightLevel(state -> 9).noOcclusion());
	public static final Block QUEST_BOARD = block("quest_board", QuestBoardBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WOOD).strength(2, 3).sound(SoundType.WOOD).noOcclusion());
	/** Nothing but light, see the Lantern Set. */
	public static final Block GLOW = block("glow", GlowBlock::new, BlockBehaviour.Properties.of().replaceable().noCollision().noLootTable().air().lightLevel(state -> 10));
	/** The rivers of the Ribbon Rivers, which fly through the air. */
	public static final Block HANGING_WATER = block("hanging_water", HangingWaterBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.WATER).replaceable().noCollision().noLootTable().strength(100).pushReaction(PushReaction.DESTROY).liquid().sound(SoundType.EMPTY));
	/** The stone in a temple of the story. */
	public static final StoryAltarBlock STORY_ALTAR = (StoryAltarBlock) block("story_altar", StoryAltarBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ).strength(-1, 3600000).noLootTable().sound(SoundType.AMETHYST).lightLevel(state -> 15).noOcclusion().pushReaction(PushReaction.BLOCK));
	public static final Block ARENA_LANTERN = block("arena_lantern", ArenaLanternBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.GOLD).strength(-1, 3600000).noLootTable().sound(SoundType.LANTERN).lightLevel(state -> state.getValue(ArenaLanternBlock.LIT) ? 15 : 0));
	/** In the last temple. */
	public static final KeystoneFrameBlock KEYSTONE_FRAME = (KeystoneFrameBlock) block("keystone_frame", KeystoneFrameBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLUE).strength(-1, 3600000).noLootTable().sound(SoundType.GLASS).lightLevel(state -> state.getValue(KeystoneFrameBlock.LIT) ? 12 : 1).pushReaction(PushReaction.BLOCK));
	public static final Block COSMOS_PORTAL = block("cosmos_portal", CosmosPortalBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noLootTable().noCollision().lightLevel(state -> 15).pushReaction(PushReaction.BLOCK));
	public static final Block STAR_DOOR = block("star_door", StarDoorBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noLootTable().noOcclusion().lightLevel(state -> 6).pushReaction(PushReaction.BLOCK));
	public static final Block REST_STONE = block("rest_stone", RestStoneBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.QUARTZ).strength(-1, 3600000).noLootTable().sound(SoundType.AMETHYST).lightLevel(state -> 10).noOcclusion().pushReaction(PushReaction.BLOCK));
	public static final Block STAR_GATE = block("star_gate", StarGateBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noLootTable().noOcclusion().lightLevel(state -> 7).pushReaction(PushReaction.BLOCK));
	public static final Block STORY_LAMP = block("story_lamp", StoryLampBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.DIAMOND).strength(-1, 3600000).noLootTable().noOcclusion().sound(SoundType.LANTERN).lightLevel(state -> state.getValue(StoryLampBlock.LIT) ? 14 : 0).pushReaction(PushReaction.BLOCK));
	/** What the Saint made for himself. Hangs on a wall and does nothing. */
	public static final Block SAINT_HALO = block("saint_halo", HaloBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.GOLD).strength(1, 6).sound(SoundType.AMETHYST_CLUSTER).noOcclusion().noCollision().lightLevel(state -> 9).pushReaction(PushReaction.DESTROY));
	public static final Block COSMOS_LIGHT = block("cosmos_light", CosmosLightBlock::new, BlockBehaviour.Properties.of()
			.mapColor(MapColor.NONE).strength(-1, 3600000).noLootTable().noCollision().noOcclusion().lightLevel(state -> 15).pushReaction(PushReaction.BLOCK));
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
