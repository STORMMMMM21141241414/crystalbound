package io.github.crystalbound.story.last;

import com.mojang.math.Transformation;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.worldgen.WorldGen;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Brightness;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Levels the ground for the last temple and puts the part of the {@link LastTemplePlan} there that lies in one chunk. */
public final class LastTemplePiece extends StructurePiece {
	/** On both beams of light. */
	public static final String BEAM = "crystalbound_last_beam";
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	/** The slope around the levelled ground. No chunk further away than 8 from the start may be touched. */
	private static final int SLOPE = 19;
	private static final int DEPTH = 32;
	/** Nothing grows this far around the levelled ground. */
	private static final double BARE = 11.5;
	private static final Paint DARK = Shapes.blend(Blocks.COBBLED_DEEPSLATE, Blocks.GRAVEL, Blocks.PACKED_MUD);
	private static final Paint TRODDEN = Shapes.stains(4, Blocks.PACKED_MUD, Blocks.GRAVEL, Blocks.PACKED_MUD, Blocks.MOSSY_COBBLESTONE, Blocks.GRAVEL, Blocks.COBBLESTONE);

	private final BlockPos ground;

	LastTemplePiece(BlockPos ground) {
		super(WorldGen.LAST_TEMPLE_PIECE, 0, new BoundingBox(ground.getX() - 49 - SLOPE, ground.getY() - DEPTH - SLOPE, ground.getZ() - 99 - SLOPE, ground.getX() + 49 + SLOPE,
				ground.getY() + LastTemplePlan.HEIGHT, ground.getZ() + 37 + SLOPE));
		this.ground = ground;
	}

	public LastTemplePiece(StructurePieceSerializationContext context, CompoundTag tag) {
		this(new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Y", 0), tag.getIntOr("Z", 0)));
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putInt("X", ground.getX());
		tag.putInt("Y", ground.getY());
		tag.putInt("Z", ground.getZ());
	}

	@Override
	public BlockPos getLocatorPosition() {
		return ground;
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
		LastTempleBuilder plan = LastTemplePlan.blocks();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = Math.max(chunkBox.minX(), boundingBox.minX()); x <= Math.min(chunkBox.maxX(), boundingBox.maxX()); x++) {
			for (int z = Math.max(chunkBox.minZ(), boundingBox.minZ()); z <= Math.min(chunkBox.maxZ(), boundingBox.maxZ()); z++) {
				int px = x - ground.getX();
				int pz = z - ground.getZ();
				level(level, px, pz, pos);
				for (int y = 0; y <= LastTemplePlan.HEIGHT; y++) {
					BlockState state = plan.get(px, y, pz);
					if (state != null) {
						pos.set(x, ground.getY() + y, z);
						if (!state.isAir() || !level.getBlockState(pos).isAir()) {
							level.setBlock(pos, state, Block.UPDATE_CLIENTS);
						}
					}
				}
			}
		}
		if (chunkBox.isInside(ground)) {
			// From the portal to the upper half, and from its tip into the sky
			beam(level, LastTemplePlan.PORTAL, LastTemplePlan.UPPER + 6, 1.5F);
			beam(level, 100, 230, 1.2F);
		}
	}

	/** Digs or fills one column of the ground. */
	private void level(WorldGenLevel level, int px, int pz, BlockPos.MutableBlockPos pos) {
		double out = LastTemplePlan.outside(px, pz);
		if (out > SLOPE) {
			return;
		}
		int x = ground.getX() + px;
		int z = ground.getZ() + pz;
		int floor = ground.getY();
		int there = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1 - floor;
		// Steps of one block as long as the landscape is not too steep for that
		double free = out <= 12 ? out * 0.95 : 11.4 + (out - 12) * 2.5;
		int height = (int) Math.rint(Math.clamp(there, -free, free));
		BlockState top = level.getBlockState(pos.set(x, floor + there, z));
		if (!top.isSolidRender()) {
			top = Blocks.GRASS_BLOCK.defaultBlockState();
		}
		BlockState below = top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.PODZOL) || top.is(Blocks.MYCELIUM) ? Blocks.DIRT.defaultBlockState() : top;
		int highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1 - floor;
		for (int y = height + 1; y <= Math.max(highest, there); y++) {
			if (!level.getBlockState(pos.set(x, floor + y, z)).isAir()) {
				level.setBlock(pos, AIR, Block.UPDATE_CLIENTS);
			}
		}
		// No tree can stand on this ground, so none hangs over the camp. It ends ragged and with some stones in the grass.
		double edge = BARE + Shapes.noise(px / 5.0, 3, pz / 5.0) * 5;
		boolean bare = out <= edge || out < edge + 3 && Shapes.chance(px, 5, pz) < 0.3;
		if (height == there && out > 0 && !bare) {
			return;
		}
		if (out > 0 && bare) {
			top = (out < 1 + Shapes.noise(px / 3.0, 3, pz / 3.0) * 5 ? DARK : TRODDEN).at(px, 0, pz);
		}
		level.setBlock(pos.set(x, floor + height, z), top, Block.UPDATE_CLIENTS);
		for (int y = height - 1; y >= height - DEPTH; y--) {
			BlockState old = level.getBlockState(pos.set(x, floor + y, z));
			boolean firm = old.isSolidRender() && !old.is(BlockTags.LOGS) && !old.is(BlockTags.LEAVES);
			if (firm && y < height - 2) {
				break;
			}
			if (!firm || old.is(Blocks.GRASS_BLOCK)) {
				level.setBlock(pos, out <= 0 ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : below, Block.UPDATE_CLIENTS);
			}
		}
	}

	private void beam(WorldGenLevel level, int from, int to, float wide) {
		Display.BlockDisplay beam = EntityType.BLOCK_DISPLAY.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		// The light of the arenas is two blocks high.
		beam.setBlockState(ModBlocks.COSMOS_LIGHT.defaultBlockState());
		beam.setTransformation(new Transformation(new Vector3f(-wide / 2, 0, -wide / 2), new Quaternionf(), new Vector3f(wide, (to - from) / 2F, wide), new Quaternionf()));
		beam.setBrightnessOverride(Brightness.FULL_BRIGHT);
		beam.setViewRange(8);
		beam.setPos(ground.getX() + 0.5, ground.getY() + from, ground.getZ() + 0.5);
		beam.addTag(BEAM);
		level.addFreshEntity(beam);
	}
}
