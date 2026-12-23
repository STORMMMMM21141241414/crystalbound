package io.github.crystalbound.city.plan;

import static io.github.crystalbound.worldgen.arena.Shapes.blend;
import static io.github.crystalbound.worldgen.arena.Shapes.stains;

import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** What the houses of the three cities are made of. */
final class Styles {
	static final Paint COBBLE = blend(Blocks.COBBLESTONE, Blocks.STONE, Blocks.ANDESITE, Blocks.MOSSY_COBBLESTONE);
	static final Paint BRICKWORK = blend(Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.ANDESITE);
	private static final Paint PLASTER = stains(3, Blocks.MUSHROOM_STEM, Blocks.CALCITE, Blocks.MUSHROOM_STEM);

	private static final Style.Roof ORANGE = new Style.Roof(Blocks.ACACIA_STAIRS, Blocks.ACACIA_PLANKS, Blocks.ACACIA_SLAB, Blocks.SPRUCE_STAIRS);
	private static final Style.Roof RUST = new Style.Roof(Blocks.WAXED_CUT_COPPER_STAIRS, Blocks.WAXED_CUT_COPPER, Blocks.WAXED_CUT_COPPER_SLAB, Blocks.DARK_OAK_STAIRS);
	private static final Style.Roof BRICK = new Style.Roof(Blocks.BRICK_STAIRS, Blocks.BRICKS, Blocks.BRICK_SLAB, Blocks.DARK_OAK_STAIRS);
	private static final Style.Roof WOODEN = new Style.Roof(Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB, Blocks.DARK_OAK_STAIRS);
	private static final Style.Roof SLATE = new Style.Roof(Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DARK_OAK_STAIRS);
	private static final Style.Roof BLACK = new Style.Roof(Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB, Blocks.SPRUCE_STAIRS);
	private static final Style.Roof RED = new Style.Roof(Blocks.MANGROVE_STAIRS, Blocks.MANGROVE_PLANKS, Blocks.MANGROVE_SLAB, Blocks.DARK_OAK_STAIRS);
	private static final Style.Roof GOLDEN = new Style.Roof(Blocks.OAK_STAIRS, Blocks.OAK_PLANKS, Blocks.OAK_SLAB, Blocks.SPRUCE_STAIRS);

	/** Cairnhold outside the ring wall: dark timber under orange and brown roofs. */
	static final Style FARMERS = new Style(COBBLE, stains(4, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.PACKED_MUD, Blocks.COBBLESTONE),
			List.of(blend(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD), stains(3, Blocks.PACKED_MUD, Blocks.MUD_BRICKS), PLASTER), Blocks.DARK_OAK_LOG, Wood.SPRUCE,
			List.of(ORANGE, RUST, WOODEN, ORANGE, BRICK), Blocks.BRICKS, Blocks.BRICK_WALL, Blocks.ORANGE_CARPET, Blocks.ORANGE_BED, 1);
	/** Cairnhold inside the ring wall: stone houses with dark roofs. */
	static final Style SMITHS = new Style(BRICKWORK, stains(4, Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.TUFF_BRICKS, Blocks.STONE_BRICKS),
			List.of(stains(3, Blocks.CALCITE, Blocks.DIORITE, Blocks.CALCITE), stains(3, Blocks.STONE_BRICKS, Blocks.TUFF_BRICKS), blend(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD)),
			Blocks.DARK_OAK_LOG, Wood.DARK_OAK, List.of(SLATE, BLACK, SLATE, SLATE), Blocks.STONE_BRICKS, Blocks.STONE_BRICK_WALL, Blocks.BLUE_CARPET, Blocks.BLUE_BED, 1);
	/** Thornwall: hunters' houses of wood with yellow and brown roofs. */
	static final Style HUNTERS = new Style(COBBLE, stains(4, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE),
			List.of(blend(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD), blend(Blocks.OAK_PLANKS, Blocks.STRIPPED_OAK_WOOD), PLASTER), Blocks.SPRUCE_LOG, Wood.SPRUCE,
			List.of(GOLDEN, GOLDEN, WOODEN, GOLDEN), Blocks.COBBLESTONE, Blocks.COBBLESTONE_WALL, Blocks.RED_CARPET, Blocks.RED_BED, 1);
	/** Bellmere: white plaster between dark beams, red roofs. */
	static final Style TRADERS = new Style(BRICKWORK, stains(4, Blocks.STONE_BRICKS, Blocks.BRICKS, Blocks.STONE_BRICKS), List.of(PLASTER, PLASTER, blend(Blocks.CALCITE, Blocks.MUSHROOM_STEM)),
			Blocks.DARK_OAK_LOG, Wood.DARK_OAK, List.of(RED, BRICK, RED), Blocks.BRICKS, Blocks.BRICK_WALL, Blocks.RED_CARPET, Blocks.WHITE_BED, 1);

	private Styles() {
	}
}
