package io.github.crystalbound.place;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** All blocks of a place whose entrance looks north. Height 0 is the ground. */
class PlacePlan {
	/** Trees of the place decide about the wood. */
	enum Wood {
		OAK(Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_PLANKS, Blocks.OAK_SLAB, Blocks.OAK_STAIRS, Blocks.OAK_FENCE, Blocks.OAK_TRAPDOOR),
		SPRUCE(Blocks.SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_TRAPDOOR),
		ACACIA(Blocks.ACACIA_LOG, Blocks.STRIPPED_ACACIA_LOG, Blocks.ACACIA_PLANKS, Blocks.ACACIA_SLAB, Blocks.ACACIA_STAIRS, Blocks.ACACIA_FENCE, Blocks.ACACIA_TRAPDOOR);

		final Block log;
		final Block beam;
		final Block planks;
		final Block slab;
		final Block stairs;
		final Block fence;
		final Block trapdoor;

		Wood(Block log, Block beam, Block planks, Block slab, Block stairs, Block fence, Block trapdoor) {
			this.log = log;
			this.beam = beam;
			this.planks = planks;
			this.slab = slab;
			this.stairs = stairs;
			this.fence = fence;
			this.trapdoor = trapdoor;
		}
	}

	private record Key(PlaceKind kind, Wood wood, int variant) {
	}

	static final int VARIANTS = 3;
	private static final Map<Key, PlacePlan> PLANS = new ConcurrentHashMap<>();
	static final Paint STONE = Shapes.blend(Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.COBBLESTONE);
	static final Paint TRODDEN = Shapes.stains(3, Blocks.DIRT_PATH, Blocks.PACKED_MUD, Blocks.DIRT_PATH, Blocks.COARSE_DIRT);

	final PlaceKind kind;
	final Wood wood;
	final int variant;
	/** Where somebody or something has its place, by name. */
	final Map<String, List<BlockPos>> marks = new HashMap<>();
	/** Columns that go on down to firm ground, with what they are made of. */
	final Map<BlockPos, BlockState> roots = new HashMap<>();
	private final int size;
	private final int tall;
	private final BlockState[] blocks;
	/** Everything is drawn around this place and in this direction. */
	private BlockPos origin = BlockPos.ZERO;
	private Rotation turn = Rotation.NONE;

	static PlacePlan of(PlaceKind kind, Wood wood, int variant) {
		return PLANS.computeIfAbsent(new Key(kind, wood, Math.floorMod(variant, VARIANTS)), key -> {
			PlacePlan plan = new PlacePlan(kind, wood, key.variant);
			switch (kind) {
				case FALLEN_WATCHTOWER -> LandPlans.watchtower(plan);
				case HUNTERS_REST -> LandPlans.rest(plan);
				case OLD_BATTLEFIELD -> LandPlans.battlefield(plan);
				case WINDMILL_FARM -> LandPlans.farm(plan);
				case STAR_OBSERVATORY -> LandPlans.observatory(plan);
				case SUNKEN_CARAVAN -> OddPlans.caravan(plan);
				case TOLL_BRIDGE -> OddPlans.bridge(plan);
				case FORGOTTEN_MINE -> OddPlans.mine(plan);
				case GIANTS_TABLE -> GiantPlan.build(plan);
				case SMUGGLERS_DEN -> OddPlans.den(plan);
			}
			plan.join();
			return plan;
		});
	}

	private PlacePlan(PlaceKind kind, Wood wood, int variant) {
		this.kind = kind;
		this.wood = wood;
		this.variant = variant;
		size = kind.reach * 2 + 1;
		tall = kind.depth + kind.height + 1;
		blocks = new BlockState[size * size * tall];
	}

	private boolean inside(int x, int y, int z) {
		return Math.abs(x) <= kind.reach && Math.abs(z) <= kind.reach && y >= -kind.depth && y <= kind.height;
	}

	/** Null where the landscape stays. */
	BlockState get(int x, int y, int z) {
		return inside(x, y, z) ? blocks[index(x, y, z)] : null;
	}

	private int index(int x, int y, int z) {
		return ((z + kind.reach) * size + x + kind.reach) * tall + y + kind.depth;
	}

	// ---- drawing ----

	void at(int x, int y, int z, Rotation turn) {
		origin = new BlockPos(x, y, z);
		this.turn = turn;
	}

	void home() {
		at(0, 0, 0, Rotation.NONE);
	}

	BlockPos plan(int x, int y, int z) {
		return new BlockPos(x, y, z).rotate(turn).offset(origin);
	}

	void mark(String name, int x, int y, int z) {
		marks.computeIfAbsent(name, n -> new ArrayList<>()).add(plan(x, y, z));
	}

	List<BlockPos> marks(String name) {
		return marks.getOrDefault(name, List.of());
	}

	void set(int x, int y, int z, BlockState state) {
		BlockPos pos = plan(x, y, z);
		if (state != null && inside(pos.getX(), pos.getY(), pos.getZ())) {
			blocks[index(pos.getX(), pos.getY(), pos.getZ())] = state.rotate(turn);
		}
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block == null ? null : block.defaultBlockState());
	}

	/** Without looking at the direction it is drawn in. */
	BlockState seen(int x, int y, int z) {
		BlockPos pos = plan(x, y, z);
		return get(pos.getX(), pos.getY(), pos.getZ());
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
				for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
					set(x, y, z, paint.at(x, y, z));
				}
			}
		}
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
		fill(x1, y1, z1, x2, y2, z2, (x, y, z) -> state);
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		fill(x1, y1, z1, x2, y2, z2, block.defaultBlockState());
	}

	void root(int x, int z, Block block) {
		roots.put(plan(x, 0, z), block.defaultBlockState());
	}

	/** Ground in a circle with a worn edge, and free air above it. Without paint the ground keeps its own look. */
	void clear(double radius, Paint floor) {
		int r = (int) Math.ceil(radius);
		for (int x = -r; x <= r; x++) {
			for (int z = -r; z <= r; z++) {
				double out = Math.hypot(x, z) - radius;
				if (out > 0) {
					continue;
				}
				fill(x, 1, z, x, kind.height, z, Blocks.AIR);
				if (floor != null && out < -Shapes.noise(x / 3.0, variant * 9, z / 3.0) * 5) {
					set(x, 0, z, floor.at(x, 0, z));
				}
			}
		}
	}

	// ---- states ----

	static BlockState lying(Block log, Direction.Axis axis) {
		return log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
	}

	static BlockState stairs(Block block, Direction facing, Half half) {
		return block.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, half);
	}

	static BlockState stairs(Block block, Direction facing) {
		return stairs(block, facing, Half.BOTTOM);
	}

	static BlockState top(Block slab) {
		return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
	}

	static BlockState hanging(Block lantern) {
		return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
	}

	static BlockState facing(Block block, Direction facing) {
		return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
	}

	static BlockState barrel(Direction facing) {
		return Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, facing);
	}

	static BlockState ladder(Direction facing) {
		return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
	}

	static BlockState wallBanner(Block banner, Direction facing) {
		return banner.defaultBlockState().setValue(WallBannerBlock.FACING, facing);
	}

	/** Upright against the block behind it. */
	static BlockState shutter(Block trapdoor, Direction facing) {
		return trapdoor.defaultBlockState().setValue(TrapDoorBlock.FACING, facing).setValue(TrapDoorBlock.OPEN, true);
	}

	void lastChest(int x, int y, int z, Direction facing) {
		set(x, y, z, facing(PlaceBlocks.CHEST, facing));
		mark("chest", x, y, z);
	}

	void crates(int x, int y, int z) {
		set(x, y, z, barrel(Direction.UP));
		set(x + 1, y, z, barrel(Direction.NORTH));
		set(x, y + 1, z, barrel(Direction.WEST));
	}

	/** Two slopes of cloth. The opening looks north, inside it is 3 wide. */
	void tent(int depth, Block cloth, Block seam, Block floor) {
		for (int z = -depth; z <= depth; z++) {
			boolean edge = Math.abs(z) == depth;
			for (int s = -1; s <= 1; s += 2) {
				set(s * 3, 1, z, edge ? seam : cloth);
				set(s * 2, 2, z, edge ? seam : cloth);
				set(s * 2, 1, z, Blocks.AIR);
				set(s, 3, z, edge ? seam : cloth);
			}
			set(0, 4, z, edge ? seam.defaultBlockState() : lying(wood.beam, Direction.Axis.Z));
			fill(-1, 1, z, 1, 2, z, Blocks.AIR);
			set(0, 3, z, Blocks.AIR);
			fill(-2, 0, z, 2, 0, z, floor);
		}
		fill(-2, 1, depth, 2, 1, depth, cloth);
		fill(-1, 2, depth, 1, 2, depth, cloth);
		set(0, 3, depth, cloth);
		set(0, 3, 0, hanging(Blocks.LANTERN));
	}

	/** Fences and bars reach for each other and for walls. */
	private void join() {
		for (int x = -kind.reach; x <= kind.reach; x++) {
			for (int z = -kind.reach; z <= kind.reach; z++) {
				for (int y = -kind.depth; y <= kind.height; y++) {
					BlockState state = get(x, y, z);
					if (state == null || !(state.getBlock() instanceof FenceBlock) && !(state.getBlock() instanceof IronBarsBlock)) {
						continue;
					}
					for (Direction way : Direction.Plane.HORIZONTAL) {
						BlockState next = get(x + way.getStepX(), y, z + way.getStepZ());
						boolean firm = next != null && next.isSolidRender();
						boolean joined = next != null && (state.getBlock() instanceof FenceBlock fence ? fence.connectsTo(next, firm, way.getOpposite()) : ((IronBarsBlock) state.getBlock()).attachsTo(next, firm));
						state = state.setValue(switch (way) {
							case NORTH -> BlockStateProperties.NORTH;
							case SOUTH -> BlockStateProperties.SOUTH;
							case WEST -> BlockStateProperties.WEST;
							default -> BlockStateProperties.EAST;
						}, joined);
					}
					blocks[index(x, y, z)] = state;
				}
			}
		}
	}
}
