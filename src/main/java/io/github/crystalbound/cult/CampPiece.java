package io.github.crystalbound.cult;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.worldgen.WorldGen;
import io.github.crystalbound.worldgen.arena.Shapes;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** Levels the ground and puts the part of the {@link CampPlan} there that lies in one chunk. */
public final class CampPiece extends StructurePiece {
	/** The slope around the flat ground is this long. */
	static final int APRON = 8;
	private static final int DEPTH = 16;

	private final CampPlan plan;
	private final BlockPos middle;
	private final Rotation turn;

	CampPiece(CampKind kind, CampPlan.Wood wood, int variant, BlockPos middle, Rotation turn) {
		super(WorldGen.CAMP_PIECE, 0, box(kind, CampPlan.of(kind, wood, variant).height, middle));
		plan = CampPlan.of(kind, wood, variant);
		this.middle = middle;
		this.turn = turn;
	}

	public CampPiece(StructurePieceSerializationContext context, CompoundTag tag) {
		this(CampKind.valueOf(tag.getStringOr("Kind", "SMALL")), CampPlan.Wood.valueOf(tag.getStringOr("Wood", "SPRUCE")), tag.getIntOr("Variant", 0),
				new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Floor", 0), tag.getIntOr("Z", 0)), Rotation.values()[tag.getIntOr("Turn", 0) & 3]);
	}

	/** A camp at any place, for tests. */
	public static CampPiece at(CampKind kind, int variant, BlockPos ground) {
		return new CampPiece(kind, CampPlan.Wood.values()[variant % 3], variant, ground, Rotation.NONE);
	}

	private static BoundingBox box(CampKind kind, int height, BlockPos middle) {
		int reach = kind.reach + (kind == CampKind.SHRINE ? 2 : APRON);
		return new BoundingBox(middle.getX() - reach, middle.getY() - DEPTH, middle.getZ() - reach, middle.getX() + reach, middle.getY() + height, middle.getZ() + reach);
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

	public CampKind kind() {
		return plan.kind;
	}

	public BlockPos middle() {
		return middle;
	}

	CampPlan plan() {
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

	/** Blocks between a place and the flat ground. */
	private static double outside(CampKind kind, double x, double z) {
		return Math.hypot(x, z) - kind.reach - 0.5;
	}

	public double distance(BlockPos pos) {
		return outside(plan.kind, pos.getX() - middle.getX(), pos.getZ() - middle.getZ());
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		Rotation back = switch (turn) {
			case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
			case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
			default -> turn;
		};
		for (int x = Math.max(chunkBox.minX(), boundingBox.minX()); x <= Math.min(chunkBox.maxX(), boundingBox.maxX()); x++) {
			for (int z = Math.max(chunkBox.minZ(), boundingBox.minZ()); z <= Math.min(chunkBox.maxZ(), boundingBox.maxZ()); z++) {
				ground(level, x, z, pos);
				BlockPos at = new BlockPos(x - middle.getX(), 0, z - middle.getZ()).rotate(back);
				for (int y = 0; y <= plan.height; y++) {
					BlockState state = plan.get(at.getX(), y, at.getZ());
					if (state != null && (!state.isAir() || !level.getBlockState(pos.set(x, middle.getY() + y, z)).isAir())) {
						level.setBlock(pos.set(x, middle.getY() + y, z), state.rotate(turn), Block.UPDATE_CLIENTS);
					}
				}
			}
		}
		plan.chests.stream().map(this::world).filter(chunkBox::isInside).forEach(chest -> fill(level, chest));
		plan.banners.stream().map(this::world).filter(chunkBox::isInside).forEach(banner -> paint(level, banner));
	}

	/** Loot is rolled when somebody opens the chest. */
	void fill(net.minecraft.world.level.ServerLevelAccessor level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest && chest.isEmpty()) {
			chest.setLootTable(ResourceKey.<LootTable>create(Registries.LOOT_TABLE, Crystalbound.id("chests/camp_" + plan.kind.id())), level.getRandom().nextLong());
			chest.setChanged();
		}
	}

	/** The rhombus of the masks between golden edges. */
	private static void paint(WorldGenLevel level, BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof BannerBlockEntity banner)) {
			return;
		}
		var patterns = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
		ItemStack stack = new ItemStack(Items.BLUE_BANNER);
		stack.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers.Builder().addIfRegistered(patterns, BannerPatterns.STRIPE_BOTTOM, DyeColor.YELLOW)
				.addIfRegistered(patterns, BannerPatterns.STRIPE_TOP, DyeColor.YELLOW).addIfRegistered(patterns, BannerPatterns.CIRCLE_MIDDLE, DyeColor.WHITE)
				.addIfRegistered(patterns, BannerPatterns.RHOMBUS_MIDDLE, DyeColor.ORANGE).build());
		banner.applyComponentsFromItemStack(stack);
	}

	/** Flat below the camp, then a slope that one can walk until it meets the landscape. */
	private void ground(WorldGenLevel level, int x, int z, BlockPos.MutableBlockPos pos) {
		double out = outside(plan.kind, x - middle.getX(), z - middle.getZ());
		if (out > APRON || plan.kind == CampKind.SHRINE && out > 2) {
			return;
		}
		int floor = middle.getY();
		int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1 - floor;
		double free = Math.max(0, out) * 0.95 + (out > 4 ? Shapes.noise(x / 3.0, 5, z / 3.0) : 0);
		int height = (int) Math.rint(Math.clamp(ground, -free, free));
		BlockState top = level.getBlockState(pos.set(x, floor + ground, z));
		if (!top.isSolidRender()) {
			top = Blocks.GRASS_BLOCK.defaultBlockState();
		}
		BlockState below = top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.PODZOL) || top.is(Blocks.MYCELIUM) ? Blocks.DIRT.defaultBlockState() : top;
		int highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1 - floor;
		for (int y = height + 1; y <= (out <= 2 ? Math.max(highest, ground) : ground); y++) {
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
			boolean firm = there.isSolidRender() && !there.is(BlockTags.LOGS) && !there.is(BlockTags.LEAVES);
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
		return plan.kind.name().toLowerCase(Locale.ROOT) + " at " + middle.toShortString();
	}
}
