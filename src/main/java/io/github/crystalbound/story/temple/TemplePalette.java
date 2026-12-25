package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.List;
import net.minecraft.world.level.block.Block;

/**
 * What tells the temples apart: every one is the same building in other blocks.
 *
 * <p>Raw stone like tuff and andesite is missing on purpose, because ores and pockets of dirt would grow in it.
 *
 * @param stone walls and the ground beneath
 * @param edge  steps and edges
 * @param slab  fits to {@code edge}
 * @param plain smooth blocks for bases and beams
 * @param pillar the columns
 * @param inner the wall behind the columns and in the hall
 * @param floor the hall
 * @param path  the place around the temple
 * @param light braziers and lamps
 * @param statue the boss on the roof
 * @param glow  parts of the model of the boss that shine, by the beginning of their names
 * @param cloth the banners
 */
public record TemplePalette(Paint stone, Block edge, Block slab, Block plain, Block pillar, Paint inner, Paint floor, Paint path, Block light, Paint statue, List<String> glow, Block cloth) {
	/** The gold of all temples. Real gold would be worth more than the boss. */
	public static final Block GOLD = BAMBOO_MOSAIC;
	public static final Block GOLD_STAIRS = BAMBOO_MOSAIC_STAIRS;
	public static final Block GOLD_SLAB = BAMBOO_MOSAIC_SLAB;

	public static TemplePalette of(StoryBoss boss) {
		return switch (boss) {
			case MORROWICK -> new TemplePalette(Shapes.blend(TUFF_BRICKS, STONE_BRICKS, COBBLESTONE, CRACKED_STONE_BRICKS), TUFF_BRICK_STAIRS, TUFF_BRICK_SLAB, POLISHED_TUFF, STRIPPED_PALE_OAK_LOG,
					Shapes.blend(DEEPSLATE_TILES, POLISHED_DEEPSLATE, CRACKED_DEEPSLATE_TILES), Shapes.blend(POLISHED_TUFF, TUFF_BRICKS, STONE_BRICKS), Shapes.blend(TUFF_BRICKS, COBBLESTONE, MOSSY_COBBLESTONE),
					SHROOMLIGHT, Shapes.blend(TUFF_BRICKS, POLISHED_TUFF, CHISELED_TUFF_BRICKS), List.of("flame", "lamp"), BLUE_WOOL);
			case CALLIGRAVE -> new TemplePalette(Shapes.blend(POLISHED_DIORITE, CALCITE, SMOOTH_QUARTZ), POLISHED_DIORITE_STAIRS, POLISHED_DIORITE_SLAB, SMOOTH_QUARTZ, BIRCH_LOG,
					Shapes.blend(GRAY_CONCRETE, LIGHT_GRAY_CONCRETE), Shapes.blend(CALCITE, POLISHED_DIORITE), Shapes.blend(CALCITE, SMOOTH_QUARTZ, BONE_BLOCK), PEARLESCENT_FROGLIGHT,
					Shapes.blend(LIGHT_GRAY_CONCRETE, COBBLESTONE), List.of("halo", "ink"), BLUE_WOOL);
			case CERVANE -> new TemplePalette(Shapes.blend(STONE_BRICKS, COBBLESTONE, MOSSY_STONE_BRICKS), STONE_BRICK_STAIRS, STONE_BRICK_SLAB, POLISHED_ANDESITE, STRIPPED_SPRUCE_LOG,
					Shapes.blend(DEEPSLATE_TILES, DARK_PRISMARINE), Shapes.blend(STONE_BRICKS, POLISHED_ANDESITE), Shapes.blend(COBBLESTONE, MOSSY_COBBLESTONE), SEA_LANTERN,
					Shapes.blend(DEEPSLATE_BRICKS, COBBLED_DEEPSLATE), List.of("antler_glow", "crown"), BLUE_WOOL);
			case MOURNHILD -> new TemplePalette(Shapes.blend(COBBLESTONE, STONE_BRICKS, CRACKED_STONE_BRICKS), STONE_BRICK_STAIRS, STONE_BRICK_SLAB, POLISHED_ANDESITE, POLISHED_BASALT,
					Shapes.blend(COBBLED_DEEPSLATE, DEEPSLATE_BRICKS), Shapes.blend(POLISHED_ANDESITE, COBBLESTONE), Shapes.blend(COBBLESTONE, GRAVEL, MOSSY_COBBLESTONE), SEA_LANTERN,
					Shapes.blend(COBBLED_DEEPSLATE, DEEPSLATE_BRICKS), List.of("lantern", "candle"), BLUE_WOOL);
			case TZAKURU -> new TemplePalette(Shapes.blend(MOSSY_STONE_BRICKS, STONE_BRICKS, MOSSY_COBBLESTONE), MOSSY_STONE_BRICK_STAIRS, MOSSY_STONE_BRICK_SLAB, POLISHED_TUFF, STRIPPED_JUNGLE_LOG,
					Shapes.blend(DARK_PRISMARINE, DEEPSLATE_TILES), Shapes.blend(TUFF_BRICKS, MOSSY_STONE_BRICKS), Shapes.blend(MOSSY_COBBLESTONE, MOSSY_STONE_BRICKS, MOSS_BLOCK), VERDANT_FROGLIGHT,
					Shapes.blend(MOSSY_STONE_BRICKS, MOSSY_COBBLESTONE), List.of("eye", "jade"), BLUE_WOOL);
			case HOROLITH -> new TemplePalette(Shapes.blend(MUD_BRICKS, PACKED_MUD, TERRACOTTA), MUD_BRICK_STAIRS, MUD_BRICK_SLAB, CUT_SANDSTONE, STRIPPED_OAK_LOG,
					Shapes.blend(DEEPSLATE_TILES, POLISHED_DEEPSLATE), Shapes.blend(MUD_BRICKS, PACKED_MUD), Shapes.blend(COBBLED_DEEPSLATE, COBBLESTONE, MUD_BRICKS), OCHRE_FROGLIGHT,
					Shapes.blend(MUD_BRICKS, PACKED_MUD), List.of("face", "dial"), BLUE_WOOL);
			case SKAELOR -> new TemplePalette(Shapes.blend(QUARTZ_BRICKS, SMOOTH_QUARTZ, CALCITE), SMOOTH_QUARTZ_STAIRS, SMOOTH_QUARTZ_SLAB, SMOOTH_QUARTZ, QUARTZ_PILLAR,
					Shapes.blend(LIGHT_BLUE_TERRACOTTA, CYAN_TERRACOTTA), Shapes.blend(SMOOTH_QUARTZ, CALCITE), Shapes.blend(CALCITE, WHITE_CONCRETE, POLISHED_DIORITE), SEA_LANTERN,
					Shapes.blend(CALCITE, SMOOTH_QUARTZ), List.of("halo", "eye"), BLUE_WOOL);
			case VIPRESSA -> new TemplePalette(Shapes.blend(MOSSY_COBBLESTONE, TUFF_BRICKS, MOSS_BLOCK), MOSSY_COBBLESTONE_STAIRS, MOSSY_COBBLESTONE_SLAB, POLISHED_TUFF, POLISHED_TUFF,
					Shapes.blend(MUD_BRICKS, DEEPSLATE_TILES), Shapes.blend(TUFF_BRICKS, MOSSY_COBBLESTONE), Shapes.blend(MOSSY_COBBLESTONE, PACKED_MUD, MOSS_BLOCK), VERDANT_FROGLIGHT,
					Shapes.blend(TUFF_BRICKS, MOSSY_COBBLESTONE), List.of("eye", "venom"), BLUE_WOOL);
			case ROSMARROW -> new TemplePalette(Shapes.blend(DEEPSLATE_BRICKS, STONE_BRICKS, CRACKED_DEEPSLATE_BRICKS), DEEPSLATE_BRICK_STAIRS, DEEPSLATE_BRICK_SLAB, POLISHED_GRANITE, POLISHED_BASALT,
					Shapes.blend(RED_NETHER_BRICKS, NETHER_BRICKS), Shapes.blend(POLISHED_DEEPSLATE, DEEPSLATE_BRICKS), Shapes.blend(COBBLED_DEEPSLATE, STONE_BRICKS), PEARLESCENT_FROGLIGHT,
					Shapes.blend(POLISHED_DEEPSLATE, RED_NETHER_BRICKS), List.of("rose", "eye"), BLUE_WOOL);
			case LETHEWYN -> new TemplePalette(Shapes.blend(PRISMARINE_BRICKS, PRISMARINE, MOSSY_STONE_BRICKS), PRISMARINE_BRICK_STAIRS, PRISMARINE_BRICK_SLAB, DARK_PRISMARINE, STRIPPED_WARPED_STEM,
					Shapes.blend(DARK_PRISMARINE, DEEPSLATE_TILES), Shapes.blend(PRISMARINE_BRICKS, DARK_PRISMARINE), Shapes.blend(PRISMARINE, MOSSY_COBBLESTONE), SEA_LANTERN,
					Shapes.blend(DARK_PRISMARINE, PRISMARINE_BRICKS), List.of("eye", "soul"), BLUE_WOOL);
			case VHOOR -> new TemplePalette(Shapes.blend(DEEPSLATE_BRICKS, POLISHED_DEEPSLATE, CRACKED_DEEPSLATE_BRICKS), DEEPSLATE_BRICK_STAIRS, DEEPSLATE_BRICK_SLAB, POLISHED_BASALT, POLISHED_BASALT,
					Shapes.blend(POLISHED_BLACKSTONE_BRICKS, BLACKSTONE), Shapes.blend(DEEPSLATE_TILES, POLISHED_DEEPSLATE), Shapes.blend(DEEPSLATE_TILES, COBBLED_DEEPSLATE), PEARLESCENT_FROGLIGHT,
					Shapes.blend(POLISHED_BLACKSTONE, BLACKSTONE), List.of("eye", "mouth"), BLUE_WOOL);
			case ORREVANE -> new TemplePalette(Shapes.blend(MUD_BRICKS, BROWN_TERRACOTTA, POLISHED_BLACKSTONE_BRICKS), MUD_BRICK_STAIRS, MUD_BRICK_SLAB, POLISHED_BLACKSTONE, STRIPPED_DARK_OAK_LOG,
					Shapes.blend(POLISHED_BLACKSTONE_BRICKS, BLACKSTONE), Shapes.blend(MUD_BRICKS, BROWN_TERRACOTTA), Shapes.blend(COARSE_DIRT, PACKED_MUD, BLACKSTONE), SHROOMLIGHT,
					Shapes.blend(BLACKSTONE, POLISHED_BLACKSTONE_BRICKS), List.of("core", "star"), BLUE_WOOL);
		};
	}
}
