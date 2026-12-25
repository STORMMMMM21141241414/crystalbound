package io.github.crystalbound.place;

import static io.github.crystalbound.place.PlacePlan.facing;
import static io.github.crystalbound.place.PlacePlan.hanging;
import static io.github.crystalbound.place.PlacePlan.lying;
import static io.github.crystalbound.place.PlacePlan.stairs;
import static io.github.crystalbound.place.PlacePlan.top;
import static io.github.crystalbound.place.PlacePlan.wallBanner;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/** Tower, camp, battlefield, farm and observatory: the places that stand on open ground. */
final class LandPlans {
	private LandPlans() {
	}

	// ---- Fallen Watchtower ----
	private static final int LOOKOUT = 19;

	/** A round tower with winding stairs. One side of the wall has come down and lies in the grass. */
	static void watchtower(PlacePlan p) {
		p.clear(9.5, Shapes.stains(3, Blocks.COARSE_DIRT, Blocks.GRAVEL, Blocks.DIRT_PATH, Blocks.COARSE_DIRT));
		Paint wall = Shapes.stains(2.2, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLESTONE);
		for (int x = -6; x <= 6; x++) {
			for (int z = -6; z <= 6; z++) {
				double r = Math.hypot(x, z);
				double angle = Math.atan2(z, x);
				if (r < 6.4) {
					p.fill(x, -4, z, x, 0, z, wall);
				}
				if (r >= 4.6 && r < 5.6) {
					// The wall is lowest in the east.
					double fallen = Math.max(0, Math.cos(angle - 0.4));
					int height = (int) (LOOKOUT + 4 - fallen * 7 + Shapes.noise(x * 0.7, p.variant * 5, z * 0.7) * 3 - 1.5);
					p.fill(x, 1, z, x, height, z, wall);
				} else if (r >= 5.6 && r < 6.4) {
					p.fill(x, 1, z, x, 2, z, Blocks.STONE_BRICKS);
					p.set(x, 3, z, stairs(Blocks.STONE_BRICK_STAIRS, inwards(x, z)));
					if (Math.cos(angle * 4) < -0.6 && Math.cos(angle - 0.4) < 0.4) {
						p.set(x, LOOKOUT, z, stairs(Blocks.STONE_BRICK_STAIRS, inwards(x, z), Half.TOP));
						p.set(x, LOOKOUT + 1, z, Blocks.STONE_BRICKS);
						p.set(x, LOOKOUT + 2, z, Blocks.STONE_BRICK_SLAB);
					}
				} else if (r < 1.3) {
					p.fill(x, 1, z, x, LOOKOUT, z, Blocks.POLISHED_ANDESITE);
				}
			}
		}
		// Stairs around the pillar, one step up for every seventh of a half turn
		for (int x = -5; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) {
				double r = Math.hypot(x, z);
				if (r < 1.3 || r >= 4.6) {
					continue;
				}
				double angle = Math.atan2(z, x) + Math.PI;
				for (int turn = 0; turn < 3; turn++) {
					int y = (int) Math.floor((angle / (Math.PI * 2) + turn) * 14) - 3;
					if (y >= 1 && y < LOOKOUT) {
						p.set(x, y, z, STAIR.at(x, y, z));
						if (y > 1) {
							p.set(x, y - 1, z, top(Blocks.STONE_BRICK_SLAB));
						}
					}
				}
				// Above the last part of the stairs the floor of the lookout stays open.
				int below = highest(p, x, z);
				if (below < LOOKOUT - 4) {
					p.set(x, LOOKOUT, z, p.wood.planks);
					p.set(x, LOOKOUT - 1, z, lying(p.wood.beam, Math.abs(x) > Math.abs(z) ? Direction.Axis.X : Direction.Axis.Z));
				}
			}
		}
		// The door
		for (int s = -1; s <= 1; s++) {
			p.fill(s, 1, -6, s, 3, -4, Blocks.AIR);
			p.set(s, 0, -6, Blocks.POLISHED_ANDESITE);
			p.set(s, 0, -7, Blocks.DIRT_PATH);
			p.set(s, 0, -8, Blocks.DIRT_PATH);
		}
		p.set(-1, 3, -5, stairs(Blocks.STONE_BRICK_STAIRS, Direction.WEST, Half.TOP));
		p.set(1, 3, -5, stairs(Blocks.STONE_BRICK_STAIRS, Direction.EAST, Half.TOP));
		for (int s = -1; s <= 1; s += 2) {
			p.set(s * 2, 4, -6, wallBanner(Blocks.LIGHT_BLUE_WALL_BANNER, Direction.NORTH));
			p.set(s * 2, 5, -6, Blocks.AIR);
			p.set(s * 2, 3, -7, Blocks.AIR);
		}
		// Slits for archers
		for (int y : new int[] {7, 13}) {
			for (int s = -1; s <= 1; s += 2) {
				p.fill(0, y, s * 5, 0, y + 1, s * 5, Blocks.AIR);
				p.fill(-5, y + 2, 0, -5, y + 3, 0, Blocks.AIR);
			}
		}
		for (int[] light : new int[][] {{0, 5, 4}, {-4, 10, 0}, {0, 15, -4}}) {
			if (p.seen(light[0], light[1], light[2]) == null || p.seen(light[0], light[1], light[2]).isAir()) {
				Direction out = light[0] < 0 ? Direction.EAST : light[2] > 0 ? Direction.NORTH : Direction.SOUTH;
				p.set(light[0], light[1], light[2], facing(Blocks.WALL_TORCH, out));
			}
		}
		lookout(p);
		// What came down lies in the east.
		for (int i = 0; i < 46; i++) {
			int x = 5 + Shapes.hash(i, 1, p.variant) % 5;
			int z = Shapes.hash(i, 2, p.variant) % 11 - 4;
			if (Math.hypot(x, z) < 9.3 && Math.hypot(x, z) > 6.3) {
				int y = 1;
				while (y < 3 && p.seen(x, y, z) != null && !p.seen(x, y, z).isAir()) {
					y++;
				}
				p.set(x, y, z, i % 5 == 0 ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : i % 7 == 0 ? stairs(Blocks.MOSSY_STONE_BRICK_STAIRS, Direction.EAST) : wall.at(x, y, z));
			}
		}
		// A whole piece of the wall that has not broken
		for (int i = 0; i < 4; i++) {
			p.fill(6 + i / 2, 1, 4 + i / 3, 7, 1 + i % 3, 5, wall);
		}
		for (int x = -7; x <= 7; x++) {
			for (int z = -7; z <= 7; z++) {
				for (int y = 4; y < LOOKOUT; y++) {
					vine(p, x, y, z);
				}
			}
		}
	}

	private static final Paint STAIR = Shapes.blend(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.ANDESITE);

	private static Direction inwards(int x, int z) {
		return Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
	}

	private static int highest(PlacePlan p, int x, int z) {
		for (int y = LOOKOUT - 1; y > 0; y--) {
			BlockState state = p.seen(x, y, z);
			if (state != null && !state.isAir()) {
				return y;
			}
		}
		return 0;
	}

	private static void vine(PlacePlan p, int x, int y, int z) {
		if (p.seen(x, y, z) != null && !p.seen(x, y, z).isAir() || Math.hypot(x, z) < 5.5 || Shapes.noise(x / 2.0, y / 6.0 + 40, z / 2.0) < 0.62) {
			return;
		}
		BlockState vine = Blocks.VINE.defaultBlockState();
		boolean any = false;
		for (Direction way : Direction.Plane.HORIZONTAL) {
			BlockState next = p.seen(x + way.getStepX(), y, z + way.getStepZ());
			if (next != null && next.isSolidRender()) {
				vine = vine.setValue(VineBlock.PROPERTY_BY_DIRECTION.get(way), true);
				any = true;
			}
		}
		if (any) {
			p.set(x, y, z, vine);
		}
	}

	/** The top: a signal fire, half a roof and the chest of the last guard. */
	private static void lookout(PlacePlan p) {
		p.set(0, LOOKOUT, 0, Blocks.CHISELED_STONE_BRICKS);
		p.set(0, LOOKOUT + 1, 0, Blocks.CAMPFIRE);
		p.mark("top", 0, LOOKOUT + 1, 0);
		int[][] corners = {{-3, -3}, {-3, 3}};
		for (int[] corner : corners) {
			p.fill(corner[0], LOOKOUT, corner[1], corner[0], LOOKOUT + 5, corner[1], p.wood.log);
		}
		for (int z = -4; z <= 4; z++) {
			p.set(-3, LOOKOUT + 6, z, lying(p.wood.beam, Direction.Axis.Z));
			for (int i = 0; i < 3; i++) {
				// The roof has holes, more of them towards the fallen side.
				if (Shapes.chance(z, i, p.variant + 7) > 0.18 + i * 0.22) {
					p.set(-4 + i, LOOKOUT + 6 + (i == 0 ? 0 : 1), z, stairs(p.wood.stairs, Direction.EAST));
				}
			}
		}
		// The chest stands where the floor is whole.
		int[] best = null;
		for (int[] spot : new int[][] {{-3, 0}, {-3, 1}, {-3, -1}, {-2, 2}, {-2, -2}, {0, 3}, {0, -3}, {2, 2}, {2, -2}}) {
			BlockState floor = p.seen(spot[0], LOOKOUT, spot[1]);
			if (best == null && floor != null && floor.is(p.wood.planks)) {
				best = spot;
			}
		}
		p.lastChest(best[0], LOOKOUT + 1, best[1], Direction.EAST);
		p.set(-3, LOOKOUT + 4, 3, Blocks.LIGHT_BLUE_BANNER.defaultBlockState());
		p.set(-3, LOOKOUT + 5, 3, Blocks.AIR);
	}

	// ---- Hunter's Rest ----
	/** Two tents, a lean-to with a bed and the notice of the guild around a fire. */
	static void rest(PlacePlan p) {
		p.clear(11, PlacePlan.TRODDEN);
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				p.set(x, 0, z, PlacePlan.STONE.at(x, 0, z));
			}
		}
		p.set(0, 1, 0, BuiltInRegistries.BLOCK.getValue(Crystalbound.id("hunters_campfire")));
		for (int i = -1; i <= 1; i++) {
			p.set(-3, 1, i, lying(p.wood.beam, Direction.Axis.Z));
			p.set(i, 1, -3, lying(p.wood.beam, Direction.Axis.X));
		}
		p.at(7, 0, 0, Rotation.CLOCKWISE_90.getRotated(Rotation.CLOCKWISE_180));
		p.tent(3, Blocks.GREEN_WOOL, Blocks.LIME_TERRACOTTA, Blocks.SPRUCE_PLANKS);
		bed(p, -1, 1, 1, Blocks.GREEN_BED);
		p.set(1, 1, 2, PlacePlan.barrel(Direction.NORTH));
		p.at(-3, 0, 7, Rotation.NONE);
		p.tent(3, Blocks.BROWN_WOOL, Blocks.TERRACOTTA, Blocks.SPRUCE_PLANKS);
		bed(p, 1, 1, 1, Blocks.BROWN_BED);
		p.lastChest(-1, 1, 2, Direction.NORTH);
		p.home();
		// The lean-to of the hunters with their prey
		p.at(-8, 0, -2, Rotation.NONE);
		for (int z = -3; z <= 3; z += 3) {
			p.fill(-1, 1, z, -1, 2, z, p.wood.log);
			p.fill(2, 1, z, 2, 3, z, p.wood.log);
		}
		for (int z = -4; z <= 4; z++) {
			p.set(-2, 3, z, p.wood.slab);
			p.set(-1, 3, z, p.wood.planks);
			p.set(0, 3, z, top(p.wood.slab));
			p.set(1, 4, z, p.wood.slab);
			p.set(2, 4, z, p.wood.planks);
			p.set(3, 4, z, p.wood.slab);
		}
		p.fill(-1, 1, -2, -1, 2, -1, p.wood.planks);
		p.fill(-1, 1, 1, -1, 2, 2, p.wood.planks);
		p.set(0, 1, -2, Blocks.SMOKER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
		p.set(0, 1, -1, Blocks.CRAFTING_TABLE);
		p.set(0, 1, 1, Blocks.CAULDRON);
		p.set(0, 1, 2, PlacePlan.barrel(Direction.UP));
		p.set(0, 2, 2, Blocks.LANTERN);
		p.set(2, 3, -2, hanging(Blocks.LANTERN));
		p.home();
		// Hides that dry between two poles
		p.fill(4, 1, -9, 4, 3, -9, p.wood.fence);
		p.fill(8, 1, -8, 8, 3, -8, p.wood.fence);
		for (int x = 4; x <= 8; x++) {
			p.set(x, 4, x < 6 ? -9 : -8, p.wood.slab);
		}
		p.set(5, 3, -9, wallBanner(Blocks.BROWN_WALL_BANNER, Direction.NORTH));
		p.set(5, 4, -9, p.wood.planks);
		p.set(7, 3, -8, wallBanner(Blocks.WHITE_WALL_BANNER, Direction.NORTH));
		p.set(7, 4, -8, p.wood.planks);
		p.set(5, 3, -8, Blocks.AIR);
		// The notice of the guild between two posts at the way in
		for (int s = -1; s <= 1; s += 2) {
			p.fill(-3 + s, 1, -7, -3 + s, 3, -7, p.wood.log);
		}
		p.fill(-5, 4, -7, -1, 4, -7, p.wood.slab);
		p.set(-3, 1, -7, p.wood.planks);
		p.set(-3, 2, -7, facing(PlaceBlocks.NOTICE, Direction.NORTH));
		p.mark("notice", -3, 2, -7);
		p.set(-3, 3, -7, Blocks.AIR);
		p.set(-3, 4, -7, p.wood.planks);
		p.set(-3, 3, -7, hanging(Blocks.LANTERN));
		// Targets to practise on, wood and a wagon wheel's worth of odds and ends
		p.fill(9, 1, -4, 9, 2, -4, Blocks.HAY_BLOCK);
		p.set(9, 3, -4, Blocks.TARGET);
		p.crates(4, 1, 8);
		for (int x = -10; x <= -7; x++) {
			p.set(x, 1, 5, lying(p.wood.log, Direction.Axis.X));
			if (x > -10) {
				p.set(x, 2, 5, lying(p.wood.log, Direction.Axis.X));
			}
		}
		p.set(-6, 1, 5, Blocks.STRIPPED_OAK_LOG);
	}

	private static void bed(PlacePlan p, int x, int y, int z, Block bed) {
		p.set(x, y, z, facing(bed, Direction.SOUTH).setValue(BedBlock.PART, BedPart.FOOT));
		p.set(x, y, z + 1, facing(bed, Direction.SOUTH).setValue(BedBlock.PART, BedPart.HEAD));
	}

	// ---- Old Battlefield ----
	/** Torn ground between two broken palisades, with a siege engine that never came through. */
	static void battlefield(PlacePlan p) {
		Paint torn = Shapes.stains(3.5, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.SOUL_SOIL);
		p.clear(17, torn);
		// Craters
		for (int[] crater : new int[][] {{8, 6, 3}, {-9, -4, 3}, {3, -11, 2}, {-4, 11, 2}}) {
			for (int x = -4; x <= 4; x++) {
				for (int z = -4; z <= 4; z++) {
					double r = Math.hypot(x, z);
					if (r < crater[2]) {
						p.set(crater[0] + x, 0, crater[1] + z, Blocks.AIR);
						p.set(crater[0] + x, -1, crater[1] + z, r < crater[2] - 1.5 ? Blocks.MAGMA_BLOCK : Blocks.GRAVEL);
					} else if (r < crater[2] + 1.2 && Shapes.chance(x, 3, z) > 0.4) {
						p.set(crater[0] + x, 1, crater[1] + z, Blocks.COARSE_DIRT);
					}
				}
			}
		}
		// Palisades in the north and the south, more gaps than stakes
		for (int s = -1; s <= 1; s += 2) {
			for (int x = -13; x <= 13; x++) {
				int z = s * (13 - x * x / 40);
				double luck = Shapes.chance(x, s, p.variant);
				if (Math.abs(x) < 3 || luck < 0.3 || Math.hypot(x, z) > 16.5) {
					continue;
				}
				int tall = 1 + (int) (luck * 4);
				p.fill(x, 1, z, x, tall, z, p.wood.log);
				if (luck > 0.8) {
					p.set(x, tall + 1, z, p.wood.fence);
				}
				if (x % 3 == 0) {
					p.set(x, 1, z + s, stairs(p.wood.stairs, s > 0 ? Direction.NORTH : Direction.SOUTH));
				}
			}
		}
		ballista(p);
		// Banners of both sides
		pole(p, -8, 8, 5, Blocks.RED_BANNER);
		pole(p, 7, 10, 4, Blocks.RED_BANNER);
		pole(p, 9, -8, 5, Blocks.GRAY_BANNER);
		pole(p, -6, -10, 3, Blocks.GRAY_BANNER);
		// What is left of the soldiers
		int[][] weapons = {{4, 3}, {-5, 2}, {-3, -7}, {10, -2}, {-11, 4}};
		for (int[] weapon : weapons) {
			p.set(weapon[0], 0, weapon[1], Blocks.COARSE_DIRT);
			p.set(weapon[0], 1, weapon[1], facing(PlaceBlocks.WEAPON, Direction.from2DDataValue(Shapes.hash(weapon[0], 0, weapon[1]) & 3)));
			p.mark("weapon", weapon[0], 1, weapon[1]);
		}
		for (int[] bone : new int[][] {{6, 2}, {-7, 0}, {1, 9}, {12, 5}, {-2, -10}, {-12, -2}}) {
			p.set(bone[0], 1, bone[1], Shapes.hash(bone[0], 4, bone[1]) % 2 == 0 ? Blocks.SKELETON_SKULL.defaultBlockState() : lying(Blocks.BONE_BLOCK, Direction.Axis.X));
		}
		for (int[] tree : new int[][] {{-12, 9, 6}, {13, 1, 5}}) {
			p.fill(tree[0], 1, tree[1], tree[0], tree[2], tree[1], Blocks.STRIPPED_DARK_OAK_WOOD);
			p.set(tree[0] + 1, tree[2] - 1, tree[1], lying(Blocks.STRIPPED_DARK_OAK_WOOD, Direction.Axis.X));
			p.set(tree[0] + 2, tree[2], tree[1], Blocks.DARK_OAK_FENCE);
			p.set(tree[0], tree[2] - 2, tree[1] - 1, lying(Blocks.STRIPPED_DARK_OAK_WOOD, Direction.Axis.Z));
		}
		for (int[] wave : new int[][] {{0, 14}, {-13, 0}, {12, -9}, {13, 8}, {-10, -11}, {0, -14}}) {
			p.mark("wave", wave[0], 1, wave[1]);
		}
		// Small fires that never went out
		for (int[] fire : new int[][] {{8, 6}, {-9, -4}}) {
			p.set(fire[0], -1, fire[1], Blocks.SOUL_SAND);
			p.set(fire[0], 0, fire[1], Blocks.SOUL_FIRE);
		}
	}

	private static void pole(PlacePlan p, int x, int z, int height, Block banner) {
		p.fill(x, 1, z, x, height, z, p.wood.fence);
		p.set(x, height + 1, z, banner.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, Shapes.hash(x, 1, z) & 15));
	}

	/** Broken in the middle of the field. The chest of its crew is under it. */
	private static void ballista(PlacePlan p) {
		p.at(0, 0, -1, Rotation.NONE);
		for (int s = -1; s <= 1; s += 2) {
			for (int z = -3; z <= 3; z += 6) {
				p.set(s * 3, 1, z, lying(p.wood.log, Direction.Axis.X));
				p.set(s * 3, 2, z, p.wood.trapdoor.defaultBlockState());
			}
			p.fill(s * 2, 2, -4, s * 2, 2, 4, lying(p.wood.beam, Direction.Axis.Z));
		}
		p.fill(-1, 2, -3, 1, 2, 3, p.wood.planks);
		p.set(0, 2, 1, Blocks.AIR);
		p.set(1, 2, 2, Blocks.AIR);
		p.fill(0, 3, -5, 0, 3, 3, lying(p.wood.log, Direction.Axis.Z));
		p.set(0, 3, -6, Blocks.IRON_BLOCK);
		// One arm still stands, the other has fallen.
		for (int i = 1; i <= 4; i++) {
			p.set(-i, 3 + i / 2, -3 + i / 3, lying(p.wood.beam, Direction.Axis.X));
		}
		p.set(-4, 4, -2, Blocks.IRON_CHAIN);
		p.fill(3, 1, -7, 6, 1, -7, lying(p.wood.beam, Direction.Axis.X));
		p.set(0, 3, 4, p.wood.fence);
		p.set(0, 4, 4, Blocks.RED_BANNER);
		p.lastChest(0, 3, 0, Direction.SOUTH);
		p.home();
		p.mark("middle", 0, 1, 5);
	}

	// ---- Windmill Farm ----
	/** A mill between fields that somebody has trampled down. */
	static void farm(PlacePlan p) {
		p.clear(18.5, null);
		// Ways between the fields
		for (int i = -18; i <= 18; i++) {
			for (int w = -1; w <= 1; w++) {
				if (Shapes.chance(i, w, 5) > 0.12) {
					if (i < 9) {
						p.set(w, 0, i, Blocks.DIRT_PATH);
					}
					if (Math.abs(i) < 14) {
						p.set(i, 0, w - 4, Blocks.DIRT_PATH);
					}
				}
			}
		}
		field(p, -14, -16, -3, -7, Blocks.WHEAT);
		field(p, 3, -15, 13, -7, Blocks.CARROTS);
		field(p, -16, 0, -7, 9, Blocks.WHEAT);
		mill(p);
		// The barn
		p.at(12, 0, 4, Rotation.NONE);
		p.fill(-4, 0, -4, 4, 0, 4, p.wood.planks);
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				boolean post = Math.abs(x) == 4 && z % 4 == 0;
				if (post) {
					p.fill(x, 1, z, x, 4, z, p.wood.log);
				} else if (Math.abs(z) == 4 && Math.abs(x) > 1 || x == 4) {
					p.fill(x, 1, z, x, 4, z, Blocks.RED_TERRACOTTA);
				}
			}
		}
		for (int z = -5; z <= 5; z++) {
			for (int i = 0; i <= 4; i++) {
				p.set(-5 + i, 4 + i, z, stairs(p.wood.stairs, Direction.EAST));
				p.set(5 - i, 4 + i, z, stairs(p.wood.stairs, Direction.WEST));
				if (Math.abs(z) == 4) {
					for (int x = -4 + i; x <= 4 - i; x++) {
						p.set(x, 5 + i - 1, z, Blocks.RED_TERRACOTTA);
					}
				}
			}
			p.set(0, 9, z, p.wood.slab);
			p.set(0, 8, z, p.wood.planks);
		}
		p.set(0, 6, -4, Blocks.LIGHT_GRAY_STAINED_GLASS);
		p.set(0, 6, 4, Blocks.LIGHT_GRAY_STAINED_GLASS);
		p.fill(1, 1, 1, 3, 1, 3, Blocks.HAY_BLOCK);
		p.fill(2, 2, 2, 3, 2, 3, Blocks.HAY_BLOCK);
		p.set(3, 3, 3, Blocks.HAY_BLOCK);
		p.crates(2, 1, -3);
		p.set(0, 7, 0, hanging(Blocks.LANTERN));
		p.home();
		// Scarecrow
		p.set(-9, 1, -11, p.wood.fence);
		p.set(-9, 2, -11, Blocks.HAY_BLOCK);
		p.set(-10, 2, -11, p.wood.fence);
		p.set(-8, 2, -11, p.wood.fence);
		p.set(-9, 3, -11, facing(Blocks.CARVED_PUMPKIN, Direction.SOUTH));
		for (int[] spot : new int[][] {{-9, -9}, {8, -11}, {-11, 4}, {4, -4}, {-4, -5}, {7, 12}, {-6, 12}, {0, -14}}) {
			p.mark("monster", spot[0], 1, spot[1]);
		}
	}

	private static void field(PlacePlan p, int x1, int z1, int x2, int z2, Block crop) {
		int water = (z1 + z2) / 2;
		for (int x = x1; x <= x2; x++) {
			for (int z = z1; z <= z2; z++) {
				boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
				if (edge) {
					if (Shapes.chance(x, 8, z) > 0.3) {
						p.set(x, 1, z, p.wood.fence);
					}
				} else if (z == water) {
					p.set(x, 0, z, Blocks.WATER);
					p.set(x, -1, z, Blocks.DIRT);
				} else if (Shapes.noise(x / 3.0, 20 + p.variant, z / 3.0) > 0.62) {
					p.set(x, 0, z, Blocks.COARSE_DIRT);
				} else {
					p.set(x, 0, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
					p.set(x, 1, z, crop.defaultBlockState().setValue(CropBlock.AGE, 4 + Shapes.hash(x, 1, z) % 4));
				}
			}
		}
	}

	/** Stone below, white walls above and a cap of wood. The sails look north. */
	private static void mill(PlacePlan p) {
		p.at(0, 0, 9, Rotation.NONE);
		Paint stone = Shapes.blend(Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.MOSSY_COBBLESTONE);
		for (int y = 0; y <= 15; y++) {
			double radius = 5.4 - y * 0.13;
			for (int x = -6; x <= 6; x++) {
				for (int z = -6; z <= 6; z++) {
					double r = Math.hypot(x, z);
					if (r > radius) {
						continue;
					}
					boolean wall = r > radius - 1.1;
					if (y == 0 || y == 6 || y == 11) {
						p.set(x, y, z, wall ? p.wood.log.defaultBlockState() : p.wood.planks.defaultBlockState());
					} else if (wall) {
						p.set(x, y, z, y < 5 ? stone.at(x, y, z) : Math.abs(Math.abs(x) - Math.abs(z)) < 1 ? p.wood.log.defaultBlockState() : Blocks.WHITE_TERRACOTTA.defaultBlockState());
					} else {
						p.set(x, y, z, Blocks.AIR);
					}
				}
			}
		}
		for (int i = 0; i <= 5; i++) {
			double radius = 4.6 - i * 0.85;
			for (int x = -5; x <= 5; x++) {
				for (int z = -5; z <= 5; z++) {
					double r = Math.hypot(x, z);
					if (r <= radius) {
						p.set(x, 16 + i, z, r > radius - 1.2 ? stairs(p.wood.stairs, inwards(x, z)) : p.wood.planks.defaultBlockState());
					}
				}
			}
		}
		// Door, windows and a ladder to the millstones
		p.fill(0, 1, -5, 0, 2, -4, Blocks.AIR);
		p.set(0, 3, -5, stairs(p.wood.stairs, Direction.SOUTH, Half.TOP));
		p.set(0, 0, -6, Blocks.DIRT_PATH);
		p.set(-2, 3, -5, Blocks.AIR);
		p.set(-1, 3, -6, facing(Blocks.WALL_TORCH, Direction.NORTH));
		for (int y : new int[] {3, 8, 13}) {
			p.set(5, y, 0, y < 6 ? Blocks.GLASS_PANE : Blocks.AIR);
			p.set(4, y, 0, y > 6 ? Blocks.GLASS : Blocks.AIR);
			p.set(-4, y, 0, y > 6 ? Blocks.GLASS : Blocks.AIR);
			p.set(-5, y, 0, y < 6 ? Blocks.GLASS : Blocks.AIR);
		}
		p.fill(0, 1, 3, 0, 11, 3, PlacePlan.ladder(Direction.NORTH));
		p.fill(0, 1, 4, 0, 11, 4, p.wood.log);
		p.set(0, 7, 0, Blocks.POLISHED_ANDESITE);
		p.set(0, 8, 0, Blocks.GRINDSTONE.defaultBlockState());
		p.fill(0, 9, 0, 0, 14, 0, p.wood.fence);
		p.set(-2, 7, 1, Blocks.HAY_BLOCK);
		p.set(2, 7, -1, PlacePlan.barrel(Direction.UP));
		p.set(2, 1, 2, PlacePlan.barrel(Direction.UP));
		p.set(2, 2, 2, Blocks.LANTERN);
		p.set(-2, 1, 2, Blocks.COMPOSTER);
		p.set(2, 1, -2, Blocks.CRAFTING_TABLE);
		p.set(1, 7, -2, Blocks.LANTERN);
		p.lastChest(-3, 1, 0, Direction.EAST);
		p.mark("farmer", 0, 1, 0);
		// The axle and four sails in a cross
		int hub = 13;
		p.fill(0, hub, -6, 0, hub, -3, lying(p.wood.beam, Direction.Axis.Z));
		p.set(0, hub, -7, p.wood.log);
		for (int i = 1; i <= 9; i++) {
			for (int[] way : new int[][] {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}}) {
				int x = way[0] * i * 3 / 4;
				int y = hub + way[1] * i * 3 / 4;
				p.set(x, y, -7, p.wood.beam);
				if (i > 2) {
					// Cloth on the side the wind comes from, with a hole here and there
					int sx = way[0] * way[1] > 0 ? -way[0] : 0;
					int sy = way[0] * way[1] > 0 ? 0 : -way[1];
					for (int w = 1; w <= 2; w++) {
						if (Shapes.chance(x, y, w) > 0.12) {
							p.set(x + sx * w, y + sy * w, -7, w == 2 ? Blocks.WHITE_WOOL : Blocks.LIGHT_GRAY_WOOL);
						}
					}
				}
			}
		}
		p.home();
	}

	// ---- Star Observatory ----
	/** A ring of pillars below half a dome of copper. The telescope stands on a map of the sky. */
	static void observatory(PlacePlan p) {
		p.clear(11.5, null);
		Paint floor = Shapes.blend(Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILES);
		for (int x = -11; x <= 11; x++) {
			for (int z = -11; z <= 11; z++) {
				double r = Math.hypot(x, z);
				if (r > 11.3) {
					continue;
				}
				p.fill(x, -3, z, x, 0, z, Blocks.CALCITE);
				if (r > 10.3) {
					p.set(x, 0, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, inwards(x, z)));
				} else {
					p.set(x, 0, z, Blocks.DEEPSLATE_TILES);
					p.set(x, 1, z, r > 9.3 ? stairs(Blocks.DEEPSLATE_TILE_STAIRS, inwards(x, z)) : floor.at(x, 1, z));
				}
				if (r < 7) {
					// The sky: gold lines between stars
					boolean line = Math.abs(r - 5.5) < 0.5 || r > 2 && (x == 0 || z == 0) && r < 5.5;
					p.set(x, 1, z, line ? Blocks.WAXED_CUT_COPPER : Shapes.hash(x, 7, z) % 9 == 0 ? Blocks.SEA_LANTERN : (x + z & 1) == 0 ? Blocks.BLUE_TERRACOTTA : Blocks.LAPIS_BLOCK);
				}
			}
		}
		// Pillars and the wall behind them, open in the north
		for (int i = 0; i < 12; i++) {
			double angle = Math.PI * 2 * i / 12 + Math.PI / 12;
			int x = (int) Math.rint(Math.cos(angle) * 8.2);
			int z = (int) Math.rint(Math.sin(angle) * 8.2);
			p.set(x, 2, z, Blocks.CHISELED_DEEPSLATE);
			p.fill(x, 3, z, x, 6, z, Blocks.QUARTZ_PILLAR);
			p.set(x, 7, z, Blocks.CHISELED_QUARTZ_BLOCK);
		}
		for (int x = -9; x <= 9; x++) {
			for (int z = -9; z <= 9; z++) {
				double r = Math.hypot(x, z);
				if (r > 7.6 && r < 8.8) {
					p.set(x, 8, z, Blocks.DEEPSLATE_TILES);
					if (z > 2 && p.seen(x, 3, z).isAir()) {
						p.fill(x, 2, z, x, 7, z, (px, py, pz) -> py == 4 || py == 5 ? Blocks.BOOKSHELF.defaultBlockState() : floor.at(px, py, pz));
					}
				}
			}
		}
		// The dome with a slit towards the north, where a part of it is gone
		Paint copper = Shapes.stains(3, Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.WAXED_WEATHERED_CUT_COPPER, Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.WAXED_OXIDIZED_COPPER);
		for (int x = -9; x <= 9; x++) {
			for (int z = -9; z <= 9; z++) {
				for (int y = 0; y <= 9; y++) {
					double r = Math.sqrt(x * x + z * z + y * y * 1.1);
					boolean slit = Math.abs(x) <= 1 && z < 3;
					boolean gone = Shapes.noise(x / 3.0, y / 3.0 + p.variant * 7, z / 3.0) > 0.66 && x > 0 && z < 4;
					if (r > 7.6 && r <= 8.7 && !slit && !gone) {
						p.set(x, 9 + y, z, Math.abs(x) == 2 && z < 3 ? Blocks.WAXED_COPPER_BLOCK.defaultBlockState() : copper.at(x, y, z));
					}
				}
			}
		}
		// The telescope on three steps
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				double r = Math.hypot(x, z);
				if (r < 2.5) {
					p.set(x, 2, z, r < 1.5 ? Blocks.POLISHED_DEEPSLATE : r < 2.2 ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.AIR);
				}
			}
		}
		p.set(0, 3, 0, PlaceBlocks.TELESCOPE);
		p.mark("telescope", 0, 3, 0);
		p.lastChest(0, 2, 6, Direction.NORTH);
		p.set(-1, 2, 6, Blocks.BOOKSHELF);
		p.set(1, 2, 6, Blocks.BOOKSHELF);
		p.set(-1, 3, 6, candles(3));
		p.set(1, 3, 6, candles(2));
		p.set(-5, 2, 4, Blocks.CARTOGRAPHY_TABLE);
		p.set(5, 2, 4, facing(Blocks.LECTERN, Direction.WEST));
		p.set(-6, 2, 2, Blocks.AMETHYST_BLOCK);
		p.set(-6, 3, 2, Blocks.AMETHYST_CLUSTER);
		p.set(6, 2, 2, Blocks.LANTERN);
		for (int s = -1; s <= 1; s += 2) {
			p.set(s * 6, 7, 5, hanging(Blocks.SOUL_LANTERN));
			p.set(s * 6, 8, 5, Blocks.DEEPSLATE_TILES);
		}
	}

	private static BlockState candles(int count) {
		return Blocks.BLUE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, count).setValue(CandleBlock.LIT, true);
	}
}
