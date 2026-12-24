package io.github.crystalbound.place;

import io.github.crystalbound.worldgen.arena.Shapes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.material.Fluids;

/** Levels the ground and puts the part of the {@link PlacePlan} there that lies in one chunk. */
public final class PlacePiece extends StructurePiece {
	/** The slope around the leveled ground is this long. */
	private static final int APRON = 8;
	private static final int DEPTH = 16;
	private static final int SEA = 62;

	private final PlacePlan plan;
	private final BlockPos middle;
	private final Rotation turn;

	PlacePiece(PlaceKind kind, PlacePlan.Wood wood, int variant, BlockPos middle, Rotation turn) {
		super(PlaceStructure.PIECE, 0, box(kind, middle));
		plan = PlacePlan.of(kind, wood, variant);
		this.middle = middle;
		this.turn = turn;
	}

	PlacePiece(StructurePieceSerializationContext context, CompoundTag tag) {
		this(PlaceKind.valueOf(tag.getStringOr("Kind", "HUNTERS_REST")), PlacePlan.Wood.valueOf(tag.getStringOr("Wood", "OAK")), tag.getIntOr("Variant", 0),
				new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Floor", 0), tag.getIntOr("Z", 0)), Rotation.values()[tag.getIntOr("Turn", 0) & 3]);
	}

	/** A place anywhere, for tests. */
	public static PlacePiece at(PlaceKind kind, int variant, BlockPos ground) {
		return new PlacePiece(kind, PlacePlan.Wood.values()[variant % 3], variant, ground, Rotation.NONE);
	}

	private static BoundingBox box(PlaceKind kind, BlockPos middle) {
		int reach = Math.max(kind.reach, kind.pad + APRON);
		// The wreck has a buoy on the water above it.
		int top = kind.ground == PlaceKind.Ground.WATER ? Math.max(middle.getY() + kind.height, SEA + 4) : middle.getY() + kind.height;
		return new BoundingBox(middle.getX() - reach, middle.getY() - Math.max(DEPTH, kind.depth), middle.getZ() - reach, middle.getX() + reach, top, middle.getZ() + reach);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putString("Kind", plan.kind.name());
		tag.putString("Wood", plan.wood.name());
		tag.putInt("Variant", plan.variant);
		tag.putInt("X", middle.getX());
		tag.putInt("Floor", middle.getY());
		tag.putInt("Z", middle.getZ());
		tag.putInt("Turn", turn.ordinal());
	}

	public PlaceKind kind() {
		return plan.kind;
	}

	public BlockPos middle() {
		return middle;
	}

	/** The name under which the world remembers what happened here. */
	public String key() {
		return plan.kind.id() + "@" + middle.asLong();
	}

	PlacePlan plan() {
		return plan;
	}

	@Override
	public BlockPos getLocatorPosition() {
		return middle;
	}

	/** From the plan, where the entrance looks north, to the world. */
	public BlockPos world(BlockPos pos) {
		return pos.rotate(turn).offset(middle);
	}

	/** From the world to the plan. */
	public BlockPos local(BlockPos pos) {
		return pos.subtract(middle).rotate(back());
	}

	public List<BlockPos> marks(String name) {
		return plan.marks(name).stream().map(this::world).toList();
	}

	/** The first mark of this name. */
	public BlockPos mark(String name) {
		return world(plan.marks(name).getFirst());
	}

	private Rotation back() {
		return switch (turn) {
			case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
			case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
			default -> turn;
		};
	}

	/** Blocks between a column and the edge of the place. */
	public double distance(BlockPos pos) {
		return Math.hypot(pos.getX() - middle.getX(), pos.getZ() - middle.getZ()) - plan.kind.reach;
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		Rotation back = back();
		PlaceKind kind = plan.kind;
		for (int x = Math.max(chunkBox.minX(), boundingBox.minX()); x <= Math.min(chunkBox.maxX(), boundingBox.maxX()); x++) {
			for (int z = Math.max(chunkBox.minZ(), boundingBox.minZ()); z <= Math.min(chunkBox.maxZ(), boundingBox.maxZ()); z++) {
				BlockPos at = new BlockPos(x - middle.getX(), 0, z - middle.getZ()).rotate(back);
				double out = kind.ground == PlaceKind.Ground.RIVER ? OddPlans.bank(at.getX(), at.getZ()) : kind.pad == 0 ? Double.MAX_VALUE : Math.hypot(at.getX(), at.getZ()) - kind.pad - 0.5;
				if (out <= APRON) {
					ground(level, x, z, out, pos);
				}
				for (int y = -kind.depth; y <= kind.height; y++) {
					BlockState state = plan.get(at.getX(), y, at.getZ());
					if (state != null) {
						put(level, pos.set(x, middle.getY() + y, z), state.rotate(turn));
					}
				}
				BlockState root = plan.roots.get(at);
				if (root != null) {
					for (int y = middle.getY() - 1; y > middle.getY() - 40; y--) {
						BlockState there = level.getBlockState(pos.set(x, y, z));
						if (earth(there)) {
							break;
						}
						put(level, pos, root.rotate(turn));
					}
				}
			}
		}
		if (kind.ground == PlaceKind.Ground.WATER) {
			buoy(level, chunkBox);
		}
	}

	/** Under water everything that can be wet is wet. */
	private static void put(WorldGenLevel level, BlockPos pos, BlockState state) {
		BlockState there = level.getBlockState(pos);
		if (state.isAir() && there.isAir()) {
			return;
		}
		boolean wet = there.getFluidState().is(Fluids.WATER) && pos.getY() <= SEA;
		if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
			state = state.setValue(BlockStateProperties.WATERLOGGED, wet);
		}
		level.setBlock(pos, state, Block.UPDATE_CLIENTS);
	}

	/** A barrel with a flag shows from far away that something lies below. */
	private void buoy(WorldGenLevel level, BoundingBox chunkBox) {
		BlockPos rope = mark("buoy");
		if (!chunkBox.isInside(rope)) {
			return;
		}
		for (int y = rope.getY(); y < SEA; y++) {
			put(level, rope.atY(y), Blocks.IRON_CHAIN.defaultBlockState());
		}
		level.setBlock(rope.atY(SEA), PlacePlan.barrel(net.minecraft.core.Direction.UP), Block.UPDATE_CLIENTS);
		level.setBlock(rope.atY(SEA + 1), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.setBlock(rope.atY(SEA + 2), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.setBlock(rope.atY(SEA + 3), Blocks.RED_BANNER.defaultBlockState(), Block.UPDATE_CLIENTS);
	}

	private static boolean earth(BlockState state) {
		return state.isSolidRender() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES);
	}

	/** Flat below the place, then a slope that one can walk until it meets the landscape. */
	private void ground(WorldGenLevel level, int x, int z, double out, BlockPos.MutableBlockPos pos) {
		int floor = middle.getY();
		int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1 - floor;
		// Places come after the plants, so that no tree grows in them. The ground is what is below the trees.
		while (ground > -40 && !earth(level.getBlockState(pos.set(x, floor + ground, z)))) {
			ground--;
		}
		double free = Math.max(0, out) * 0.95 + (out > 4 ? Shapes.noise(x / 3.0, 5, z / 3.0) : 0);
		int height = (int) Math.rint(Math.clamp(ground, -free, free));
		BlockState top = level.getBlockState(pos.set(x, floor + ground, z));
		if (!top.isSolidRender()) {
			top = Blocks.GRASS_BLOCK.defaultBlockState();
		}
		BlockState below = top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.PODZOL) || top.is(Blocks.MYCELIUM) ? Blocks.DIRT.defaultBlockState() : top;
		int highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1 - floor;
		for (int y = height + 1; y <= (out <= 2 || height != ground ? Math.max(highest, ground) : ground); y++) {
			if (!level.getBlockState(pos.set(x, floor + y, z)).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		if (height == ground) {
			return;
		}
		level.setBlock(pos.set(x, floor + height, z), top, Block.UPDATE_CLIENTS);
		for (int y = height - 1; y >= height - DEPTH; y--) {
			BlockState there = level.getBlockState(pos.set(x, floor + y, z));
			boolean firm = earth(there);
			if (firm && y < height - 2) {
				break;
			}
			if (!firm || there.is(Blocks.GRASS_BLOCK)) {
				level.setBlock(pos, below, Block.UPDATE_CLIENTS);
			}
		}
	}

	@Override
	public String toString() {
		return plan.kind.id() + " at " + middle.toShortString();
	}
}
