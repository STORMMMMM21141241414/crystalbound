package io.github.crystalbound.nether;

import static io.github.crystalbound.nether.NetherPlan.AIR;
import static io.github.crystalbound.nether.NetherPlan.axis;
import static io.github.crystalbound.nether.NetherPlan.facing;
import static io.github.crystalbound.nether.NetherPlan.hanging;
import static io.github.crystalbound.nether.NetherPlan.inward;
import static io.github.crystalbound.nether.NetherPlan.post;
import static io.github.crystalbound.nether.NetherPlan.stairs;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Draws the eight structures of the Nether. */
final class NetherBuilder {
	private static final double TURN = Math.PI * 2;

	private NetherBuilder() {
	}

	static void build(NetherPlan p) {
		switch (p.kind) {
			case REFINERY -> refinery(p);
			case CONSERVATORY -> conservatory(p);
			case LODGE -> lodge(p);
			case CHAINWORKS -> chainworks(p);
			case PALACE -> palace(p);
			case CARAVAN -> caravan(p);
			case BRIDGE -> bridge(p);
			case SHRINE -> shrine(p);
		}
	}

	private static int x(double radius, double angle) {
		return (int) Math.round(Math.cos(angle) * radius);
	}

	private static int z(double radius, double angle) {
		return (int) Math.round(Math.sin(angle) * radius);
	}

	private static BlockState lever(Direction facing) {
		return Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, facing);
	}

	// ---- Drowned Refinery ----
	private static void refinery(NetherPlan p) {
		Paint wall = Shapes.stains(4, Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.WAXED_WEATHERED_CUT_COPPER, Blocks.DARK_PRISMARINE, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.WAXED_OXIDIZED_COPPER);
		Paint floor = (x, y, z) -> {
			double d = Math.hypot(x, z);
			if (d > 8.4 && d < 9.4 || d > 20 && d < 21) {
				return Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState();
			}
			// What has leaked for a hundred years.
			return Shapes.noise(x / 4.0, 1, z / 4.0) > 0.7 ? Shapes.blend(Blocks.LIME_CONCRETE_POWDER, Blocks.GREEN_CONCRETE, Blocks.MOSS_BLOCK).at(x, y, z)
					: Shapes.blend(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.GREEN_TERRACOTTA).at(x, y, z);
		};
		p.hall(23, d -> 20 - d * d * 0.012, floor, wall, wall);
		for (int side = 0; side < 4; side++) {
			p.door(side, 23, 2, 5, floor, Shapes.blend(Blocks.CHISELED_POLISHED_BLACKSTONE));
		}
		// The broken vat in the middle, only its foot is left.
		p.ring(0, 0, 6.6, 7.7, 1, 3, (x, y, z) -> y <= 1 + 2.6 * Shapes.noise(x / 2.2, 7, z / 2.2) ? Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState() : null);
		p.ring(0, 0, 0, 6.6, 0, 0, Shapes.stains(3, Blocks.SLIME_BLOCK, Blocks.LIME_CONCRETE, Blocks.SLIME_BLOCK, Blocks.LIME_TERRACOTTA));
		for (int side = 0; side < 4; side++) {
			double angle = side * TURN / 4;
			p.ring(x(7.1, angle), z(7.1, angle), 0, 1.6, 1, 3, (x, y, z) -> AIR);
		}
		// Eight vats along the wall, half of them still glow.
		for (int n = 0; n < 8; n++) {
			double angle = (n + 0.5) * TURN / 8;
			int cx = x(18.6, angle);
			int cz = z(18.6, angle);
			boolean full = n % 2 == 0;
			int high = full ? 9 : 6;
			p.ring(cx, cz, 0, 2.6, 1, high, (x, y, z) -> {
				boolean skin = Math.hypot(x - cx, z - cz) > 1.6;
				if (y == 1 || y == high) {
					return Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
				}
				return skin ? (full ? Blocks.LIME_STAINED_GLASS : Blocks.GREEN_STAINED_GLASS).defaultBlockState() : full ? (y % 3 == 0 ? Blocks.VERDANT_FROGLIGHT : Blocks.SLIME_BLOCK).defaultBlockState() : AIR;
			});
			if (full) {
				p.fill(cx, high + 1, cz, cx, 14, cz, Blocks.WAXED_OXIDIZED_COPPER);
			}
		}
		// Pipes around the hall in two heights, and four that cross it below the roof.
		for (int y : new int[] {12, 14}) {
			p.ring(0, 0, 20.4, 21.6, y, y, (x, py, z) -> (Math.floorMod(x * 3 + z, 11) == 0 ? Blocks.WAXED_OXIDIZED_CHISELED_COPPER : Blocks.WAXED_WEATHERED_COPPER).defaultBlockState());
		}
		p.fill(-20, 14, -5, 20, 14, -5, Blocks.WAXED_WEATHERED_COPPER);
		p.fill(-20, 14, 5, 20, 14, 5, Blocks.WAXED_WEATHERED_COPPER);
		p.fill(-5, 13, -20, -5, 13, 20, Blocks.WAXED_OXIDIZED_COPPER);
		p.fill(5, 13, -20, 5, 13, 20, Blocks.WAXED_OXIDIZED_COPPER);
		for (int s = -1; s <= 1; s += 2) {
			for (int t = -1; t <= 1; t += 2) {
				p.fill(5 * s, 9, 5 * t, 5 * s, 12, 5 * t, (x, y, z) -> Blocks.IRON_CHAIN.defaultBlockState());
				p.set(5 * s, 8, 5 * t, Blocks.VERDANT_FROGLIGHT);
				p.fill(12 * s, 10, 5 * t, 12 * s, 13, 5 * t, (x, y, z) -> Blocks.IRON_CHAIN.defaultBlockState());
				p.set(12 * s, 9, 5 * t, hanging(Blocks.SOUL_LANTERN));
			}
		}
		// Three valves, each on a pipe that comes out of the floor.
		for (int n = 0; n < 3; n++) {
			double angle = TURN * (n / 3.0 + 0.04);
			int cx = x(15, angle);
			int cz = z(15, angle);
			p.fill(cx, 1, cz, cx, 3, cz, Blocks.WAXED_OXIDIZED_COPPER);
			p.set(cx, 1, cz, Blocks.WAXED_OXIDIZED_CUT_COPPER);
			Direction in = inward(cx, cz);
			p.set(cx + in.getStepX(), 2, cz + in.getStepZ(), facing(NetherPlaces.VALVE, in));
		}
		// Four levers with a drain in the floor before them.
		for (int n = 0; n < 4; n++) {
			double angle = TURN * (n / 4.0 + 0.055);
			int cx = x(19.5, angle);
			int cz = z(19.5, angle);
			Direction in = inward(cx, cz);
			p.fill(cx, 1, cz, cx, 4, cz, Blocks.POLISHED_BLACKSTONE_BRICKS);
			p.set(cx, 3, cz, Blocks.WAXED_COPPER_BULB);
			p.set(cx + in.getStepX(), 2, cz + in.getStepZ(), lever(in));
			for (int a = -1; a <= 1; a++) {
				for (int b = 2; b <= 4; b++) {
					int gx = cx + in.getStepX() * b + in.getStepZ() * a;
					int gz = cz + in.getStepZ() * b + in.getStepX() * a;
					p.set(gx, 0, gz, Blocks.WAXED_OXIDIZED_COPPER_GRATE);
					p.set(gx, -1, gz, Blocks.WATER);
				}
			}
		}
		p.chest(-21, 1, 4, Direction.EAST);
		p.chest(21, 1, -4, Direction.WEST);
		p.heart();
	}

	// ---- White Conservatory ----
	private static void conservatory(NetherPlan p) {
		Paint wall = Shapes.blend(Blocks.QUARTZ_BRICKS, Blocks.SMOOTH_QUARTZ, Blocks.CALCITE);
		Paint floor = (x, y, z) -> {
			double d = Math.hypot(x, z);
			double angle = Math.atan2(z, x) + Math.PI;
			if (d < 4) {
				return (d > 2.6 ? Blocks.GILDED_BLACKSTONE : Blocks.SMOOTH_QUARTZ).defaultBlockState();
			}
			// Lines like those of a sheet of music, around the middle.
			if (d < 19 && (int) (d * 2) % 7 == 0) {
				return Blocks.GOLD_BLOCK.defaultBlockState();
			}
			return ((int) (angle / TURN * 16) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE).defaultBlockState();
		};
		Paint roof = (x, y, z) -> {
			double angle = Math.atan2(z, x);
			boolean rib = Math.abs(Shapes.turn(angle, Math.round(angle / (TURN / 12)) * TURN / 12)) * Math.hypot(x, z) < 0.8 || Math.hypot(x, z) < 3;
			return (rib ? Blocks.QUARTZ_PILLAR : Shapes.hash(x, y, z) % 5 == 0 ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.WHITE_STAINED_GLASS).defaultBlockState();
		};
		p.hall(24, d -> 10 + 13 * Math.sqrt(Math.max(0, 1 - d * d / 610)), floor, wall, roof);
		p.door(0, 24, 3, 7, floor, Shapes.blend(Blocks.CHISELED_QUARTZ_BLOCK));
		p.door(2, 24, 2, 5, floor, Shapes.blend(Blocks.CHISELED_QUARTZ_BLOCK));
		// Seats that rise towards the wall, with the ways of the doors between them.
		for (int row = 0; row < 3; row++) {
			int height = row + 1;
			p.ring(0, 0, 20.5 + row * 1.2, 24, height, height, (x, y, z) -> {
				if (Math.abs(x) < 4) {
					return null;
				}
				return Math.hypot(x, z) < 21.9 + (height - 1) * 1.2 ? stairs(Blocks.SMOOTH_QUARTZ_STAIRS, inward(x, z).getOpposite(), false) : Blocks.SMOOTH_QUARTZ.defaultBlockState();
			});
		}
		// The pipes of an organ all along the wall, longer in the middle of each side.
		for (int n = 0; n < 72; n++) {
			double angle = n * TURN / 72;
			int px = x(23.3, angle);
			int pz = z(23.3, angle);
			if (Math.abs(px) < 5) {
				continue;
			}
			int high = 8 + (int) Math.round(4 * Math.abs(Math.sin(angle * 2 + Math.PI / 2)));
			p.fill(px, 4, pz, px, high, pz, (x, y, z) -> (y == 5 ? Blocks.GOLD_BLOCK : y == high ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.QUARTZ_PILLAR).defaultBlockState());
		}
		// The four pillars with the tones.
		for (int n = 0; n < 4; n++) {
			double angle = (n + 0.5) * TURN / 4;
			int cx = x(14.5, angle);
			int cz = z(14.5, angle);
			p.fill(cx - 1, 1, cz - 1, cx + 1, 1, cz + 1, Blocks.CHISELED_QUARTZ_BLOCK);
			for (int y = 2; y <= 6; y++) {
				p.set(cx, y, cz, y == 2 || y == 3 ? NetherPlaces.CHIME.defaultBlockState().setValue(NetherBlocks.TONE, n).setValue(NetherBlocks.STAGE, true) : axis(Blocks.QUARTZ_PILLAR, Axis.Y));
			}
			p.set(cx, 7, cz, Blocks.CHISELED_QUARTZ_BLOCK);
			p.set(cx, 8, cz, Blocks.PEARLESCENT_FROGLIGHT);
		}
		// Lamps on long chains.
		for (int n = 0; n < 6; n++) {
			double angle = n * TURN / 6;
			int cx = x(9, angle);
			int cz = z(9, angle);
			p.fill(cx, 13, cz, cx, 21, cz, (x, y, z) -> Blocks.IRON_CHAIN.defaultBlockState());
			p.set(cx, 12, cz, Blocks.PEARLESCENT_FROGLIGHT);
			p.set(cx, 11, cz, Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
		}
		// Two small rooms behind the seats, each with a riddle of its own: play it back, and the bars open.
		for (int s = -1; s <= 1; s += 2) {
			p.fill(s * 21, 1, -3, s * 30, 6, 3, wall);
			p.fill(s * 20, 1, -2, s * 29, 5, 2, (x, y, z) -> AIR);
			p.fill(s * 21, 0, -3, s * 30, 0, 3, Shapes.blend(Blocks.POLISHED_DIORITE));
			p.fill(s * 21, 7, -3, s * 30, 7, 3, wall);
			for (int n = 0; n < 4; n++) {
				p.set(s * (23 + n % 2 * 2), 1, n < 2 ? -2 : 2, Blocks.CHISELED_QUARTZ_BLOCK);
				p.set(s * (23 + n % 2 * 2), 2, n < 2 ? -2 : 2, NetherPlaces.CHIME.defaultBlockState().setValue(NetherBlocks.TONE, n));
			}
			p.fill(s * 27, 1, -2, s * 27, 5, 2, Blocks.IRON_BARS);
			p.set(s * 28, 5, 0, hanging(Blocks.LANTERN));
			p.set(s * 24, 5, 0, hanging(Blocks.LANTERN));
			p.chest(s * 29, 1, 0, s > 0 ? Direction.WEST : Direction.EAST);
		}
		p.heart();
	}

	// ---- Huntsman's Lodge ----
	private static void lodge(NetherPlan p) {
		Paint earth = (x, y, z) -> (Shapes.noise(x / 5.0, 2, z / 5.0) > 0.62 ? Shapes.blend(Blocks.SOUL_SOIL, Blocks.PODZOL, Blocks.COARSE_DIRT) : Shapes.blend(Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.PALE_MOSS_BLOCK, Blocks.SOUL_SOIL)).at(x, y, z);
		Paint rock = Shapes.stains(5, Blocks.BLACKSTONE, Blocks.NETHERRACK, Blocks.BASALT, Blocks.BLACKSTONE);
		p.hall(24, d -> 19 - d * d * 0.014 + 2.5 * Shapes.noise(d / 3, 4, 2), earth, rock, rock);
		p.door(2, 24, 2, 5, earth, Shapes.blend(Blocks.PALE_OAK_LOG));
		p.door(1, 24, 1, 4, earth, rock);
		// A trail of footprints leads in from outside, up to the house.
		for (int step = 0; step < 14; step++) {
			int sz = 31 - step * 3;
			int sx = (int) Math.round(3 * Math.sin(step * 0.8)) * (sz < 22 ? 1 : 0) + (step % 2 == 0 ? 0 : 1);
			if (sz > -14) {
				p.set(sx, 1, sz, facing(NetherPlaces.FOOTPRINT, Direction.NORTH));
			}
		}
		// Dead trees, thin enough to look through.
		for (int n = 0; n < 26; n++) {
			double angle = n * 2.399963;
			double far = 7 + 15.5 * Math.sqrt((n + 0.5) / 26);
			int cx = x(far, angle);
			int cz = z(far, angle);
			if (Math.abs(cx) < 3 && cz > 0 || cz < -10 && Math.abs(cx) < 11) {
				continue;
			}
			tree(p, cx, cz, 7 + Shapes.hash(cx, 3, cz) % 6);
		}
		// His house, built against the north wall.
		Paint planks = Shapes.blend(Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS);
		p.fill(-9, 1, -26, 9, 8, -13, (x, y, z) -> null);
		p.fill(-9, 0, -25, 9, 0, -13, planks);
		p.fill(-9, 1, -25, 9, 5, -13, (x, y, z) -> {
			boolean edge = Math.abs(x) == 9 || z == -13 || z == -25;
			boolean corner = Math.abs(x) == 9 && (z == -13 || z == -25) || z == -13 && Math.abs(x) == 5;
			return corner ? axis(Blocks.DARK_OAK_LOG, Axis.Y) : edge ? planks.at(x, y, z) : AIR;
		});
		for (int row = 0; row <= 7; row++) {
			int half = 10 - row;
			for (int z = -25; z <= -12; z++) {
				p.fill(-half, 6 + row, z, half, 6 + row, z, z == -13 || z == -25 ? planks : (x, y, pz) -> AIR);
				p.set(-half, 6 + row, z, stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST, false));
				p.set(half, 6 + row, z, stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
			}
		}
		for (int z = -24; z <= -14; z += 5) {
			p.fill(-8, 6, z, 8, 6, z, (x, y, pz) -> axis(Blocks.STRIPPED_DARK_OAK_LOG, Axis.X));
			p.set(0, 5, z, hanging(Blocks.SOUL_LANTERN));
		}
		p.fill(-1, 1, -13, 1, 3, -13, (x, y, z) -> AIR);
		for (int s = -1; s <= 1; s += 2) {
			p.fill(s * 6, 2, -13, s * 8, 3, -13, Blocks.IRON_BARS);
			p.set(s * 3, 3, -12, facing(Blocks.SOUL_WALL_TORCH, Direction.SOUTH));
			// Cages: one is open, in the other something was too long.
			p.fill(s * 5, 1, -18, s * 8, 3, -15, (x, y, z) -> Math.abs(x) == 5 || Math.abs(x) == 8 || z == -18 || z == -15 ? Blocks.IRON_BARS.defaultBlockState() : AIR);
			p.fill(s * 5, 4, -18, s * 8, 4, -15, Blocks.DARK_OAK_SLAB);
			p.set(s * 7, 1, -16, s < 0 ? Blocks.BONE_BLOCK : Blocks.HAY_BLOCK);
		}
		p.set(5, 1, -16, AIR);
		p.set(5, 2, -16, AIR);
		// The wall with everything he has shot. The crown of antlers in the middle is the one he misses.
		for (int s = -1; s <= 1; s += 2) {
			p.set(s * 3, 3, -24, facing(Blocks.SKELETON_WALL_SKULL, Direction.SOUTH));
			p.set(s * 5, 4, -24, facing(Blocks.PIGLIN_WALL_HEAD, Direction.SOUTH));
			p.set(s * 7, 3, -24, facing(Blocks.WITHER_SKELETON_WALL_SKULL, Direction.SOUTH));
		}
		p.set(0, 3, -24, facing(NetherPlaces.TROPHY, Direction.SOUTH));
		p.set(0, 2, -24, facing(Blocks.DARK_OAK_WALL_SIGN, Direction.SOUTH));
		p.fill(-2, 1, -20, 2, 1, -20, Blocks.DARK_OAK_SLAB);
		p.set(-1, 2, -20, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
		p.set(1, 2, -20, Blocks.POTTED_WITHER_ROSE);
		p.set(8, 1, -21, facing(Blocks.STONECUTTER, Direction.WEST));
		p.set(8, 1, -23, Blocks.FLETCHING_TABLE);
		p.chest(-8, 1, -22, Direction.EAST);
		p.chest(-8, 1, -24, Direction.EAST);
		p.heart();
	}

	private static void tree(NetherPlan p, int cx, int cz, int high) {
		p.fill(cx, 1, cz, cx, high, cz, (x, y, z) -> axis(Blocks.PALE_OAK_LOG, Axis.Y));
		for (int b = 0; b < 4; b++) {
			int seed = Shapes.hash(cx, b, cz);
			int y = high - b * 2 + seed % 2;
			Direction side = Direction.from2DDataValue(b + seed % 3);
			int length = 1 + (b + seed) % 3;
			for (int n = 1; n <= length; n++) {
				p.set(cx + side.getStepX() * n, y, cz + side.getStepZ() * n, axis(Blocks.PALE_OAK_LOG, side.getAxis()));
			}
			p.set(cx + side.getStepX() * length, y - 1, cz + side.getStepZ() * length, Blocks.PALE_HANGING_MOSS.defaultBlockState());
		}
	}

	// ---- Chainworks ----
	private static void chainworks(NetherPlan p) {
		Paint wall = Shapes.stains(4, Blocks.BASALT, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT, Blocks.POLISHED_BLACKSTONE_BRICKS);
		Paint plate = (x, y, z) -> {
			double d = Math.hypot(x, z);
			if (y < 0 || d < 8.6) {
				return Shapes.blend(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE).at(x, y, z);
			}
			return x % 6 == 0 || z % 6 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()
					: Shapes.blend(Blocks.POLISHED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.MAGMA_BLOCK).at(x, y, z);
		};
		p.hall(25, d -> 21 - d * d * 0.01, plate, wall, wall);
		// The platform stands in lava.
		p.ring(0, 0, 0, 27, -6, -3, wall);
		p.ring(0, 0, 21.4, 25, -1, 0, (x, y, z) -> (y == 0 ? AIR : Blocks.LAVA.defaultBlockState()));
		p.ring(0, 0, 20.6, 21.4, 0, 0, (x, y, z) -> Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState());
		for (int side = 1; side < 4; side++) {
			p.door(side, 25, 2, 5, wall, Shapes.blend(Blocks.CHISELED_POLISHED_BLACKSTONE));
			Direction way = side == 1 ? Direction.EAST : side == 2 ? Direction.SOUTH : Direction.WEST;
			for (int out = 21; out <= 25; out++) {
				for (int s = -2; s <= 2; s++) {
					p.set(way.getStepX() * out + way.getStepZ() * s, 0, way.getStepZ() * out + way.getStepX() * s, Blocks.POLISHED_BLACKSTONE_BRICKS);
				}
			}
		}
		// Bars of glowing metal below the wall, and lava that falls into the moat.
		for (int n = 0; n < 10; n++) {
			double angle = (n + 0.5) * TURN / 10;
			int cx = x(24.2, angle);
			int cz = z(24.2, angle);
			if (n % 2 == 0) {
				p.fill(cx, 0, cz, cx, 12, cz, Blocks.LAVA);
				p.set(cx, 13, cz, Blocks.CHISELED_POLISHED_BLACKSTONE);
			} else {
				p.fill(cx, 1, cz, cx, 14, cz, (x, y, z) -> axis(Blocks.POLISHED_BASALT, Axis.Y));
				p.set(cx, 8, cz, Blocks.SHROOMLIGHT);
			}
		}
		// Moving chains: from the roof to the floor along the edge, and in long bows between them.
		for (int n = 0; n < 12; n++) {
			double angle = (n + 0.25) * TURN / 12;
			int cx = x(19.4, angle);
			int cz = z(19.4, angle);
			if (Math.abs(cx) < 4 || Math.abs(cz) < 4) {
				continue;
			}
			p.fill(cx, 1, cz, cx, 17, cz, (x, y, z) -> axis(NetherPlaces.MOVING_CHAIN, Axis.Y));
			p.set(cx, 18, cz, Blocks.CHISELED_POLISHED_BLACKSTONE);
		}
		for (int z : new int[] {-9, 9}) {
			p.fill(-19, 15, z, 19, 15, z, (x, y, pz) -> axis(NetherPlaces.MOVING_CHAIN, Axis.X));
			p.fill(z, 13, -19, z, 13, 19, (x, y, pz) -> axis(NetherPlaces.MOVING_CHAIN, Axis.Z));
			for (int x = -12; x <= 12; x += 12) {
				p.fill(x, 11, z, x, 14, z, (px, y, pz) -> axis(NetherPlaces.MOVING_CHAIN, Axis.Y));
				p.set(x, 10, z, x == 0 ? Blocks.SHROOMLIGHT.defaultBlockState() : hanging(Blocks.LANTERN));
			}
		}
		// His furnace in the north wall, as large as a house, held by chains.
		p.fill(-6, 1, -26, 6, 14, -20, (x, y, z) -> {
			double mouth = Math.hypot(x, (y - 6) * 0.9);
			if (mouth < 3.2 && z > -24) {
				return y == 3 || z == -23 ? Blocks.MAGMA_BLOCK.defaultBlockState() : AIR;
			}
			return mouth < 4.3 ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : Math.abs(x) + y * 0.3 > 9 ? null : Shapes.blend(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS).at(x, y, z);
		});
		p.fill(-2, 4, -23, 2, 7, -23, (x, y, z) -> Blocks.LAVA.defaultBlockState());
		p.fill(-2, 4, -22, 2, 7, -22, Blocks.ORANGE_STAINED_GLASS);
		p.fill(-1, 1, -20, 1, 2, -20, (x, y, z) -> facing(NetherPlaces.FURNACE_MOUTH, Direction.SOUTH));
		for (int s = -1; s <= 1; s += 2) {
			p.fill(s * 5, 11, -19, s * 5, 19, -19, (x, y, z) -> axis(NetherPlaces.MOVING_CHAIN, Axis.Y));
			// Troughs with water, and racks with weapons he has not finished.
			p.set(s * 9, 1, -17, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
			p.set(s * 11, 1, -16, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.LIT, true).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
			p.set(s * 12, 1, -15, Blocks.SMITHING_TABLE);
		}
		// Two anvils on the floor of the fight.
		for (int s = -1; s <= 1; s += 2) {
			p.fill(s * 11, 1, 0, s * 11, 1, 0, Blocks.POLISHED_BLACKSTONE);
			p.set(s * 11, 2, 0, facing(NetherPlaces.GREAT_ANVIL, Direction.NORTH));
		}
		glow(p, 5);
		p.chest(-13, 1, 14, Direction.NORTH);
		p.chest(13, 1, 14, Direction.NORTH);
		p.heart();
	}

	/** Light without a lamp all over a hall, so that a fight there can be seen. */
	private static void glow(NetherPlan p, int y) {
		for (int x = -21; x <= 21; x += 7) {
			for (int z = -21; z <= 21; z += 7) {
				if (Math.hypot(x, z) < 23 && p.get(x, y, z) == NetherPlan.AIR) {
					p.set(x, y, z, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 14));
				}
			}
		}
	}

	// ---- Hanging Palace ----
	private static void palace(NetherPlan p) {
		Paint wall = Shapes.stains(4, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.RED_NETHER_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRIMSON_PLANKS, Blocks.RED_NETHER_BRICKS);
		// What is below looks like the ceiling of a ballroom, and the floor of the ballroom is above.
		Paint below = (x, y, z) -> {
			double d = Math.hypot(x, z);
			return (Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0 ? Blocks.STRIPPED_CRIMSON_STEM : d < 5 ? Blocks.CHISELED_NETHER_BRICKS : Blocks.RED_NETHER_BRICKS).defaultBlockState();
		};
		Paint above = (x, y, z) -> {
			double d = Math.hypot(x, z);
			return (d > 19 ? Blocks.GILDED_BLACKSTONE : d < 3 ? Blocks.RED_WOOL : Math.abs(x) < 2 ? Blocks.RED_WOOL : Math.floorMod(x / 2 + z / 2, 2) == 0 ? Blocks.POLISHED_BLACKSTONE : Blocks.RED_CONCRETE).defaultBlockState();
		};
		p.hall(22, d -> 17, below, wall, above);
		for (int side = 0; side < 4; side += 2) {
			p.door(side, 22, 2, 5, Shapes.blend(Blocks.RED_NETHER_BRICKS), Shapes.blend(Blocks.CHISELED_NETHER_BRICKS));
		}
		// Chandeliers stand up from the floor.
		for (int n = 0; n < 6; n++) {
			double angle = (n + 0.5) * TURN / 6;
			int cx = x(13, angle);
			int cz = z(13, angle);
			p.fill(cx, 1, cz, cx, 3, cz, (x, y, z) -> Blocks.IRON_CHAIN.defaultBlockState());
			p.set(cx, 4, cz, Blocks.CHISELED_NETHER_BRICKS);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				p.set(cx + side.getStepX(), 4, cz + side.getStepZ(), Blocks.NETHER_BRICK_FENCE);
				p.set(cx + side.getStepX(), 5, cz + side.getStepZ(), Blocks.SHROOMLIGHT);
			}
		}
		// Windows and pillars whose heads are at the bottom, and shelves and stairs that stand on the ceiling.
		for (int n = 0; n < 16; n++) {
			double angle = (n + 0.5) * TURN / 16;
			int cx = x(20.6, angle);
			int cz = z(20.6, angle);
			if (Math.abs(cx) < 4) {
				continue;
			}
			p.fill(cx, 1, cz, cx, 17, cz, (x, y, z) -> (y == 17 || y == 1 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState() : axis(Blocks.POLISHED_BASALT, Axis.Y)));
			p.set(cx, 15, cz, Blocks.SHROOMLIGHT);
			double next = (n + 1) * TURN / 16;
			int wx = x(22.4, next);
			int wz = z(22.4, next);
			if (Math.abs(wx) > 4) {
				p.fill(wx, 5, wz, wx, 11, wz, Blocks.RED_STAINED_GLASS);
			}
		}
		glow(p, 5);
		glow(p, 12);
		// Tables and chairs above.
		for (int n = 0; n < 5; n++) {
			double angle = (n + 0.2) * TURN / 5;
			int cx = x(10, angle);
			int cz = z(10, angle);
			p.set(cx, 17, cz, Blocks.CRIMSON_FENCE);
			p.set(cx, 16, cz, Blocks.CRIMSON_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP));
			p.set(cx + 1, 17, cz, stairs(Blocks.CRIMSON_STAIRS, Direction.EAST, true));
			p.set(cx - 1, 17, cz, stairs(Blocks.CRIMSON_STAIRS, Direction.WEST, true));
		}
		// The throne stands on the ceiling at the south wall. A stair of roots leads up to it.
		p.fill(-3, 17, 17, 3, 17, 20, (x, y, z) -> Blocks.GILDED_BLACKSTONE.defaultBlockState());
		p.set(0, 16, 18, facing(NetherPlaces.THRONE, Direction.NORTH));
		p.fill(-1, 15, 19, 1, 16, 19, Blocks.CRIMSON_HYPHAE);
		p.set(0, 14, 19, Blocks.SHROOMLIGHT);
		int step = 0;
		for (double angle = Math.PI * 1.02; step < 26; angle -= Math.PI / 52, step++) {
			int y = 1 + step / 2;
			for (double far = 17.4; far < 20; far += 0.5) {
				int sx = x(far, angle);
				int sz = z(far, angle);
				p.set(sx, y, sz, Blocks.CRIMSON_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, step % 2 == 0
						? SlabType.BOTTOM : SlabType.TOP));
				if (y > 1) {
					p.set(sx, y - 1, sz, Shapes.hash(sx, y, sz) % 3 == 0 ? Blocks.NETHER_WART_BLOCK.defaultBlockState() : axis(Blocks.CRIMSON_HYPHAE, Axis.Y));
				}
			}
		}
		p.fill(-3, 13, 16, 3, 13, 21, (x, y, z) -> axis(Blocks.STRIPPED_CRIMSON_STEM, Axis.X));
		// Roots of red crystal come through the wall.
		for (int n = 0; n < 9; n++) {
			double angle = n * 2.399963;
			int cx = x(17.5, angle);
			int cz = z(17.5, angle);
			if (Math.abs(cx) < 4 || cz > 8) {
				continue;
			}
			int length = 2 + n % 4;
			p.fill(cx, 18 - length, cz, cx, 17, cz, (x, y, z) -> (y == 18 - length ? Blocks.REDSTONE_BLOCK : Blocks.CRIMSON_HYPHAE).defaultBlockState());
		}
		p.chest(-18, 1, 0, Direction.EAST);
		p.chest(18, 1, 0, Direction.WEST);
		p.heart();
	}

	// ---- Ash Caravan ----
	private static void caravan(NetherPlan p) {
		Paint ash = Shapes.stains(3, Blocks.GRAY_CONCRETE_POWDER, Blocks.LIGHT_GRAY_CONCRETE_POWDER, Blocks.GRAVEL, Blocks.BASALT);
		Paint firm = Shapes.stains(3, Blocks.BASALT, Blocks.SMOOTH_BASALT, Blocks.BLACKSTONE, Blocks.TUFF);
		// A hollow in the ash, open to one side.
		p.fill(-16, -3, -16, 16, 10, 16, (x, y, z) -> {
			double d = Math.hypot(x / 15.0, z / 13.0);
			if (d > 1.05) {
				return null;
			}
			double hill = 3.2 * Math.max(0, d - 0.45) * 2 + 1.4 * Shapes.noise(x / 4.0, 3, z / 4.0) - 0.7;
			return y < Math.round(hill) - 1 ? firm.at(x, y, z) : y <= Math.round(hill) ? ash.at(x, y, z) : y < 9 - 5 * d * d ? AIR : null;
		});
		p.door(2, 11, 2, 4, firm, firm);
		p.door(0, 11, 2, 4, firm, firm);
		wagon(p, -6, -3, Direction.EAST, 0, ash);
		wagon(p, 6, 2, Direction.EAST, -1, ash);
		wagon(p, -3, 6, Direction.EAST, 0, ash);
		// Bones of the animals that pulled them.
		for (int n = 0; n < 5; n++) {
			p.set(-11 + n, 1, -3, axis(Blocks.BONE_BLOCK, n % 2 == 0 ? Axis.X : Axis.Y));
			p.set(11, 1, 1 + n % 3, Blocks.BONE_BLOCK);
		}
		p.set(1, 1, -1, Blocks.SOUL_CAMPFIRE);
		p.fill(0, 1, -1, 2, 1, -1, (x, y, z) -> x == 1 ? Blocks.SOUL_CAMPFIRE.defaultBlockState() : AIR);
		p.fill(0, 0, -3, 3, 0, 1, firm);
		p.fill(0, 1, -3, 3, 3, 1, (x, y, z) -> x == 1 && y == 1 && z == -1 ? Blocks.SOUL_CAMPFIRE.defaultBlockState() : AIR);
		p.set(3, 1, 0, Blocks.BARREL);
		p.set(3, 2, 0, Blocks.SOUL_LANTERN);
		p.chest(6, 2, 2, Direction.SOUTH);
		p.chest(-6, 2, -3, Direction.SOUTH);
		p.settler(2, 1, -2, () -> NetherPlaces.GHOST);
	}

	private static void wagon(NetherPlan p, int cx, int cz, Direction way, int sunk, Paint ash) {
		int y = 1 + sunk;
		p.fill(cx - 3, y, cz - 2, cx + 3, y + 4, cz + 2, (x, py, z) -> AIR);
		p.fill(cx - 3, y, cz - 1, cx + 3, y, cz + 1, (x, py, z) -> axis(Blocks.STRIPPED_SPRUCE_LOG, way.getAxis()));
		for (int s = -1; s <= 1; s += 2) {
			// Wheels, and a cover on hoops of which only the ribs are left on one side.
			p.set(cx + 2, y, cz + 2 * s, facing(Blocks.SPRUCE_TRAPDOOR, s > 0 ? Direction.SOUTH : Direction.NORTH).setValue(TrapDoorBlock.OPEN, true));
			p.set(cx - 2, y, cz + 2 * s, facing(Blocks.SPRUCE_TRAPDOOR, s > 0 ? Direction.SOUTH : Direction.NORTH).setValue(TrapDoorBlock.OPEN, true));
			for (int x = -3; x <= 3; x++) {
				p.set(cx + x, y + 1, cz + 2 * s, x % 3 == 0 ? Blocks.SPRUCE_FENCE.defaultBlockState() : Shapes.hash(cx + x, s, cz) % 3 == 0 ? AIR : facing(Blocks.SPRUCE_TRAPDOOR, s > 0 ? Direction.SOUTH : Direction.NORTH).setValue(TrapDoorBlock.OPEN, true));
				if (x % 3 == 0) {
					p.set(cx + x, y + 2, cz + 2 * s, Blocks.SPRUCE_FENCE);
				}
				if (Shapes.hash(cx + x, 9, cz + s) % 4 != 0) {
					p.set(cx + x, y + 3, cz + s, Blocks.LIGHT_GRAY_WOOL);
				}
				p.set(cx + x, y + 4, cz, Shapes.hash(cx + x, 5, cz) % 5 == 0 ? AIR : Blocks.LIGHT_GRAY_CARPET.defaultBlockState());
				p.set(cx + x, y + 3, cz, Shapes.hash(cx + x, 5, cz) % 5 == 0 ? AIR : Blocks.GRAY_WOOL.defaultBlockState());
			}
		}
		// Ash has blown in.
		p.fill(cx - 4, y, cz - 2, cx - 3, y + 1, cz + 2, (x, py, z) -> Shapes.hash(x, py, z) % (py - y + 2) == 0 ? ash.at(x, py, z) : null);
	}

	// ---- Bone Bridge ----
	private static void bridge(NetherPlan p) {
		Paint bone = Shapes.blend(Blocks.BONE_BLOCK, Blocks.BONE_BLOCK, Blocks.SMOOTH_SANDSTONE, Blocks.CALCITE);
		for (int x = -34; x <= 34; x++) {
			// The back of the animal bends a little.
			int y = (int) Math.round(-3.5 * (x / 34.0) * (x / 34.0));
			for (int z = -5; z <= 5; z++) {
				for (int up = 1; up <= 6; up++) {
					p.set(x, y + up, z, AIR);
				}
			}
			for (int z = -3; z <= 3; z++) {
				p.set(x, y, z, Math.abs(z) == 3 ? axis(Blocks.BONE_BLOCK, Axis.X) : Math.floorMod(x, 4) == 0 ? axis(Blocks.BONE_BLOCK, Axis.Z) : bone.at(x, y, z));
				if (Math.abs(z) < 2) {
					p.set(x, y - 1, z, axis(Blocks.BONE_BLOCK, Axis.X));
				}
			}
			if (Math.floorMod(x, 2) == 0) {
				p.set(x, y + 1, 3, Blocks.NETHER_BRICK_FENCE);
				p.set(x, y + 1, -3, Blocks.NETHER_BRICK_FENCE);
			}
			// Ribs close above whoever walks here.
			if (Math.floorMod(x, 7) == 3) {
				for (int step = 0; step <= 12; step++) {
					double angle = Math.PI * step / 12;
					int rz = (int) Math.round(Math.cos(angle) * 5);
					int ry = y + 1 + (int) Math.round(Math.sin(angle) * 7);
					if (step != 6) {
						p.set(x, ry, rz, axis(Blocks.BONE_BLOCK, Math.abs(rz) > 3 ? Axis.Y : Axis.Z));
					}
				}
				p.set(x, y + 6, 0, hanging(Blocks.SOUL_LANTERN));
				p.set(x, y + 7, 0, Blocks.IRON_CHAIN);
				p.set(x, y + 8, 0, axis(Blocks.BONE_BLOCK, Axis.Z));
			}
		}
		// Three pillars with a room in each, and a gate above them.
		for (int cx : new int[] {-22, 0, 22}) {
			int y = (int) Math.round(-3.5 * (cx / 34.0) * (cx / 34.0));
			p.fill(cx - 3, -24, -3, cx + 3, y - 1, 3, (x, py, z) -> {
				boolean corner = Math.abs(x - cx) == 3 && Math.abs(z) == 3;
				boolean room = Math.abs(x - cx) < 3 && Math.abs(z) < 3 && py < y - 1 && py > y - 6;
				return corner ? null : room ? AIR : py % 5 == 0 ? Blocks.CHISELED_RED_SANDSTONE.defaultBlockState() : bone.at(x, py, z);
			});
			for (int x = cx - 3; x <= cx + 3; x++) {
				for (int z = -3; z <= 3; z++) {
					if (Math.abs(x - cx) + Math.abs(z) < 6) {
						p.feet.add(new BlockPos(x, -24, z));
					}
				}
			}
			// A ladder leads down into the room.
			for (int down = y; down > y - 6; down--) {
				p.set(cx + 2, down, 2, facing(Blocks.LADDER, Direction.WEST));
			}
			p.chest(cx - 2, y - 5, 0, Direction.EAST);
			p.set(cx, y - 2, 0, hanging(Blocks.SOUL_LANTERN));
			if (cx != 0) {
				p.settler(cx, y + 1, -1, () -> NetherPlaces.TOLL_GUARD);
				p.settler(cx, y + 1, 1, () -> NetherPlaces.TOLL_GUARD);
			}
		}
		// The skull at one end.
		p.fill(-34, -4, -4, -30, 6, 4, (x, y, z) -> {
			double d = Math.hypot(Math.hypot((x + 32) / 2.6, (y - 1) / 4.4), z / 4.6);
			return d > 1 ? null : Math.abs(z) < 2 && y > -4 && y < 1 ? AIR : Math.abs(Math.abs(z) - 2) < 1 && y > 1 && y < 4 && x < -31 ? Blocks.SOUL_SOIL.defaultBlockState() : bone.at(x, y, z);
		});
		p.fill(-34, -3, -1, -29, -1, 1, (x, y, z) -> AIR);
	}

	// ---- Weeping Shrine ----
	private static void shrine(NetherPlan p) {
		Paint floor = Shapes.stains(3, Blocks.WARPED_NYLIUM, Blocks.MOSS_BLOCK, Blocks.WARPED_WART_BLOCK, Blocks.MOSS_BLOCK);
		Paint rock = Shapes.stains(3, Blocks.BLACKSTONE, Blocks.CRYING_OBSIDIAN, Blocks.BLACKSTONE, Blocks.DEEPSLATE);
		p.hall(13, d -> 11 - d * d * 0.03, floor, rock, rock);
		p.door(2, 13, 2, 4, Shapes.blend(Blocks.POLISHED_DEEPSLATE), Shapes.blend(Blocks.CHISELED_DEEPSLATE));
		// Still water around an island.
		p.ring(0, 0, 5.2, 9, 0, 0, (x, y, z) -> Math.abs(x) < 2 && z > 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.WATER.defaultBlockState());
		p.ring(0, 0, 5.2, 9, -1, -1, Shapes.blend(Blocks.SEA_LANTERN, Blocks.PRISMARINE, Blocks.DARK_PRISMARINE));
		p.ring(0, 0, 0, 5.2, 0, 0, Shapes.blend(Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILES));
		p.ring(0, 0, 0, 2.6, 1, 1, Shapes.blend(Blocks.CHISELED_DEEPSLATE));
		p.set(0, 2, 0, NetherPlaces.SHRINE_STONE);
		// A willow whose twigs hang into the water.
		p.fill(0, 1, -10, 1, 8, -9, (x, y, z) -> axis(Blocks.WARPED_STEM, Axis.Y));
		p.fill(-9, 7, -11, 9, 10, 4, (x, y, z) -> {
			double d = Math.hypot(Math.hypot(x / 8.0, (z + 5) / 6.5), (y - 8) / 2.0);
			return d < 1 && Shapes.chance(x, y, z) < 0.82 ? Shapes.hash(x, y, z) % 9 == 0 ? Blocks.SHROOMLIGHT.defaultBlockState() : Blocks.WARPED_WART_BLOCK.defaultBlockState() : null;
		});
		for (int x = -8; x <= 8; x++) {
			for (int z = -11; z <= 3; z++) {
				if (Shapes.hash(x, 40, z) % 3 != 0 || p.get(x, 6, z) != AIR || Math.abs(x) < 3 && z > -3) {
					continue;
				}
				int top = 7;
				while (top < 9 && p.get(x, top, z) == AIR) {
					top++;
				}
				if (p.get(x, top, z) == AIR || p.get(x, top, z) == null) {
					continue;
				}
				int length = 2 + Shapes.hash(x, 41, z) % 4;
				for (int y = top - 1; y > top - 1 - length && y > 1; y--) {
					p.set(x, y, z, y == top - length ? Blocks.WEEPING_VINES : Blocks.WEEPING_VINES_PLANT);
				}
			}
		}
		for (int n = 0; n < 7; n++) {
			double angle = (n + 0.4) * TURN / 7;
			int cx = x(11, angle);
			int cz = z(11, angle);
			if (Math.abs(cx) > 3) {
				p.set(cx, 1, cz, post(Blocks.POLISHED_DEEPSLATE_WALL));
				p.set(cx, 2, cz, n % 2 == 0 ? Blocks.SOUL_LANTERN : Blocks.WARPED_FUNGUS);
			}
		}
		p.chest(-4, 1, 0, Direction.EAST);
		p.chest(4, 1, 0, Direction.WEST);
	}
}
