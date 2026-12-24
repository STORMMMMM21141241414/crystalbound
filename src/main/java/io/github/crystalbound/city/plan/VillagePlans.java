package io.github.crystalbound.city.plan;

import static io.github.crystalbound.city.plan.Style.stairs;

import io.github.crystalbound.city.City;
import io.github.crystalbound.village.town.Building;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The buildings that a city gives to its villages, each for a lot of 11 by 11 blocks. They look like the houses of the city. */
public final class VillagePlans {
	/** Blocks along the front and to the back. The first row is the way to the street. */
	public static final int LOT = 11;

	private final Canvas canvas = new Canvas();
	private final Random random;
	private final City city;
	private final Style style;
	private final Canvas.Turned at;
	private final Masonry masonry = new Masonry(canvas);

	private VillagePlans(City city, Direction front, long seed) {
		this.city = city;
		random = new Random(seed);
		style = switch (city) {
			case CAIRNHOLD -> Styles.SMITHS;
			case THORNWALL -> Styles.HUNTERS;
			case BELLMERE -> Styles.TRADERS;
		};
		at = canvas.at(0, 0, 0, front);
	}

	/** Drawn around 0, 0, 0, which is the left corner of the front. The floor lies in the ground. */
	public static Canvas draw(Building building, City city, Direction front, long seed) {
		VillagePlans plan = new VillagePlans(city, front, seed * 31 + building.ordinal());
		switch (building) {
			case CARAVAN_STOP -> plan.caravan();
			case TAVERN -> plan.tavern();
			case SHOP -> plan.shop();
			case WORKSHOP -> plan.workshop();
			case GUARD_HOUSE -> plan.guards();
			case GARDEN -> plan.garden();
			case HOME -> plan.home();
		}
		plan.way();
		plan.canvas.join();
		return plan.canvas;
	}

	public static Block banner(City city) {
		return switch (city) {
			case CAIRNHOLD -> Blocks.BLUE_WALL_BANNER;
			case THORNWALL -> Blocks.RED_WALL_BANNER;
			case BELLMERE -> Blocks.GREEN_WALL_BANNER;
		};
	}

	private Block cloth() {
		return switch (city) {
			case CAIRNHOLD -> Blocks.BLUE_WOOL;
			case THORNWALL -> Blocks.RED_WOOL;
			case BELLMERE -> Blocks.GREEN_WOOL;
		};
	}

	/** From the street to the door. */
	private void way() {
		for (int u = 4; u <= 6; u++) {
			at.set(u, 0, 0, Blocks.DIRT_PATH);
			if (at.get(u, 0, 1) == null) {
				at.set(u, 0, 1, Blocks.DIRT_PATH);
			}
		}
	}

	private void colors(int u, int v, int w) {
		BlockPos pos = at.pos(u, v, w);
		if (canvas.isFree(pos.getX(), pos.getY(), pos.getZ())) {
			masonry.banner(pos.getX(), pos.getY(), pos.getZ(), at.side(Direction.NORTH), banner(city));
		}
	}

	private House house(int u, int w, int wide, int deep, House.Form form) {
		return House.of(at.move(u, 0, w), style, random, form, wide, deep);
	}

	private void tavern() {
		House house = house(1, 2, 9, 9, House.Form.TALL).shop("tavern", Blocks.BARREL, Blocks.SMOKER, Blocks.BARREL).sign("", "Tavern", "Dishes, beds", "and rumors");
		house.table(0);
		BlockPos bed = house.bed(1, style.bed());
		if (bed != null) {
			canvas.places.put("tavern_bed", bed);
		} else if (!canvas.homes.isEmpty()) {
			canvas.places.put("tavern_bed", canvas.homes.getFirst().bed());
		}
		at.set(1, 1, 1, Blocks.BARREL);
		at.set(9, 1, 1, Blocks.BARREL);
	}

	private void shop() {
		House house = house(1, 2, 9, 9, city == City.CAIRNHOLD ? House.Form.LONG : House.Form.TALL);
		switch (city) {
			case CAIRNHOLD -> house.shop("traveler", Blocks.BLAST_FURNACE, Blocks.SMITHING_TABLE, Blocks.ANVIL, Blocks.GRINDSTONE).awning(Blocks.GRAY_WOOL, Blocks.BLUE_WOOL).sign("", "Traveling", "Smith", "");
			case THORNWALL -> house.shop("trapper", Blocks.FLETCHING_TABLE, Blocks.TARGET, Blocks.BARREL, Blocks.HAY_BLOCK).awning(Blocks.BROWN_WOOL, Blocks.RED_WOOL).sign("", "Trapper", "", "");
			case BELLMERE -> house.shop("trader", Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.BOOKSHELF, Blocks.DECORATED_POT).awning(Blocks.WHITE_WOOL, Blocks.GREEN_WOOL).sign("", "Trader", "", "");
		}
	}

	/** Beside the workshop stands the tower with the bell that warns of a raid. */
	private void workshop() {
		house(0, 2, 7, 8, House.Form.COTTAGE).shop("craftsman", Blocks.LOOM, Blocks.CRAFTING_TABLE, Blocks.SMITHING_TABLE, Blocks.BARREL).sign("", "Workshop", "Hides and claws", "become gear");
		Block log = style.frame();
		for (int u = 8; u <= 10; u++) {
			for (int w = 3; w <= 5; w++) {
				boolean corner = u != 9 && w != 4;
				at.set(u, 0, w, style.base());
				at.box(u, 1, w, u, 13, w, corner ? Style.plain(log) : Style.plain(Blocks.AIR));
				if (!corner && (u != 9 || w != 4)) {
					at.box(u, 1, w, u, 3, w, style.ground());
					at.set(u, 8, w, style.wood().planks);
					at.set(u, 9, w, style.wood().fence);
				}
			}
		}
		at.set(9, 1, 3, Blocks.AIR);
		at.set(9, 2, 3, Blocks.AIR);
		at.set(9, 8, 4, style.wood().planks);
		at.set(9, 13, 4, style.wood().planks);
		at.set(9, 12, 4, Blocks.BELL.defaultBlockState().setValue(net.minecraft.world.level.block.BellBlock.ATTACHMENT, net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
		canvas.places.put("bell", at.pos(9, 12, 4));
		BlockPos middle = at.pos(9, 14, 4);
		masonry.cone(middle.getX(), middle.getZ(), 2, middle.getY(), false, 2, style.roofs().getFirst());
		colors(9, 7, 2);
	}

	private void guards() {
		house(1, 2, 9, 9, House.Form.MERCHANT).live(4);
		colors(2, 7, -1);
		colors(8, 7, -1);
		at.set(1, 1, 1, Blocks.TARGET);
		at.set(9, 1, 1, Blocks.HAY_BLOCK);
		at.spot("watch", 3, 1, 0, Direction.NORTH);
		at.spot("watch", 7, 1, 0, Direction.NORTH);
	}

	/** A small house. The bed and both chests belong to whoever buys it. */
	private void home() {
		House house = house(1, 2, 9, 8, House.Form.COTTAGE);
		BlockPos bed = house.bed(0, style.bed());
		if (bed != null) {
			canvas.places.put("home_bed", bed);
		}
		for (int i = 0; i < 2; i++) {
			BlockPos chest = house.put(0, false, (pos, looks) -> house.at.set(pos.getX(), pos.getY(), pos.getZ(), Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, looks)));
			if (chest != null) {
				canvas.places.put("home_chest_" + i, chest);
			}
		}
		house.live(0);
		at.set(2, 1, 0, sign());
		canvas.signs.put(at.pos(2, 1, 0), new String[] {"For sale", "60 emeralds", "Click here", "to buy"});
		canvas.places.put("sale", at.pos(2, 1, 0));
	}

	/** Looks to the street. */
	private BlockState sign() {
		return (city == City.THORNWALL ? Blocks.SPRUCE_SIGN : Blocks.DARK_OAK_SIGN).defaultBlockState().setValue(net.minecraft.world.level.block.StandingSignBlock.ROTATION, 8);
	}

	// ---- without walls ----
	private void caravan() {
		Paint yard = io.github.crystalbound.worldgen.arena.Shapes.blend(Blocks.COARSE_DIRT, Blocks.DIRT_PATH, Blocks.GRAVEL);
		at.box(0, 0, 1, 10, 0, 10, yard);
		Block log = style.frame();
		Style.Roof roof = style.roofs().getFirst();
		for (int u = 0; u <= 10; u += 5) {
			at.box(u, 1, 6, u, 4, 6, log);
			at.box(u, 1, 10, u, 4, 10, log);
		}
		for (int u = -1; u <= 11; u++) {
			for (int i = 0; i < 3; i++) {
				at.set(u, 4 + i, 5 + i, stairs(u < 0 || u > 10 ? roof.edge() : roof.stairs(), Direction.SOUTH));
				at.set(u, 4 + i, 11 - i, stairs(u < 0 || u > 10 ? roof.edge() : roof.stairs(), Direction.NORTH));
			}
			at.set(u, 7, 8, roof.slab());
			at.set(u, 6, 8, roof.full());
			if (u >= 0 && u <= 10) {
				at.box(u, 1, 10, u, 4, 10, u % 5 == 0 ? Style.plain(log) : style.walls().getFirst());
			}
		}
		for (int u = 0; u <= 10; u += 10) {
			at.box(u, 1, 7, u, 2, 9, style.walls().getFirst());
			at.box(u, 5, 7, u, 5, 9, style.walls().getFirst());
			at.set(u, 6, 8, style.walls().getFirst());
		}
		at.box(1, 1, 9, 3, 1, 9, Blocks.HAY_BLOCK);
		at.set(2, 2, 9, Blocks.HAY_BLOCK);
		at.set(8, 1, 9, Blocks.BARREL);
		at.set(9, 1, 9, Blocks.BARREL);
		at.set(9, 2, 9, Blocks.BARREL);
		at.set(5, 5, 8, log);
		at.set(5, 4, 8, Style.LAMP);
		Cairnhold.wagon(at.move(1, 0, 2), Blocks.WHITE_WOOL, cloth());
		at.box(9, 1, 2, 9, 3, 2, style.wood().fence);
		at.set(8, 3, 2, style.wood().fence);
		at.set(8, 2, 2, Style.LAMP);
		at.spot("caravan", 6, 1, 7, Direction.NORTH);
		canvas.places.put("stop", at.pos(6, 1, 5));
	}

	/** Beds of vegetables, a tree, the second board and somebody who gives food to everyone once a day. */
	private void garden() {
		Block fence = style.wood().fence;
		for (int u = 0; u <= 10; u++) {
			for (int w = 1; w <= 10; w++) {
				boolean edge = u == 0 || u == 10 || w == 1 || w == 10;
				at.set(u, 0, w, edge || u == 5 || w == 5 ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK);
				if (edge && !(w == 1 && u >= 4 && u <= 6)) {
					at.set(u, 0, w, Blocks.GRASS_BLOCK);
					at.set(u, 1, w, fence);
				}
			}
		}
		Block[] crops = {Blocks.CARROTS, Blocks.WHEAT, Blocks.POTATOES};
		int[][] beds = {{1, 6}, {6, 6}, {6, 2}};
		for (int i = 0; i < 3; i++) {
			for (int u = beds[i][0]; u < beds[i][0] + 4; u++) {
				for (int w = beds[i][1]; w < beds[i][1] + (i == 2 ? 3 : 4); w++) {
					boolean water = u == beds[i][0] + 1 && w == beds[i][1] + 1;
					at.set(u, 0, w, water ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
					if (!water) {
						at.set(u, 1, w, ((CropBlock) crops[i]).getStateForAge(((CropBlock) crops[i]).getMaxAge()));
					}
				}
			}
		}
		BlockPos tree = at.pos(2, 0, 3);
		for (int v = 1; v <= 4; v++) {
			canvas.set(tree.getX(), v, tree.getZ(), Blocks.OAK_LOG);
		}
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int v = 4; v <= 6; v++) {
					if (Math.abs(dx) + Math.abs(dz) + (v - 4) <= 3) {
						canvas.add(tree.getX() + dx, v, tree.getZ() + dz, (random.nextInt(4) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
					}
				}
			}
		}
		// The board stands at the end of the way under its own roof.
		at.box(4, 0, 9, 6, 0, 9, Blocks.DIRT_PATH);
		at.box(3, 1, 9, 3, 3, 9, fence);
		at.box(7, 1, 9, 7, 3, 9, fence);
		at.box(5, 0, 6, 5, 0, 8, Blocks.DIRT_PATH);
		for (int u = 4; u <= 6; u++) {
			at.set(u, 1, 9, Style.topSlab(style.wood().slab));
			canvas.things.put(at.pos(u, 2, 9), new Canvas.Thing("board", at.side(Direction.NORTH), 0));
		}
		for (int u = 2; u <= 8; u++) {
			at.set(u, 4, 9, style.wood().slab);
		}
		canvas.places.put("board", at.pos(5, 2, 9));
		at.set(4, 1, 5, Blocks.BARREL);
		at.set(4, 2, 5, Blocks.LANTERN);
		at.spot("gardener", 5, 1, 5, Direction.NORTH);
	}
}
