package io.github.crystalbound.mixin;

import io.github.crystalbound.worldgen.arena.Shapes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Something has destroyed the portals of all strongholds. Most of their frames are gone, and the room around them is a ruin. */
@Mixin(StrongholdPieces.PortalRoom.class)
abstract class PortalRoomMixin {
	@Inject(method = "postProcess", at = @At("TAIL"))
	private void crystalbound$ruin(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference,
			CallbackInfo info) {
		BoundingBox box = ((StructurePiece) (Object) this).getBoundingBox();
		BlockPos middle = box.getCenter();
		for (BlockPos pos : BlockPos.betweenClosed(Math.max(box.minX(), chunkBox.minX()), box.minY(), Math.max(box.minZ(), chunkBox.minZ()), Math.min(box.maxX(), chunkBox.maxX()), box.maxY(),
				Math.min(box.maxZ(), chunkBox.maxZ()))) {
			BlockState state = level.getBlockState(pos);
			int roll = Shapes.hash(pos.getX(), pos.getY(), pos.getZ()) % 100;
			if (state.is(Blocks.END_PORTAL)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			} else if (state.is(Blocks.END_PORTAL_FRAME)) {
				level.setBlock(pos, roll < 30 ? state.setValue(EndPortalFrameBlock.HAS_EYE, false) : roll < 65 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : roll < 80
						? Blocks.COBBLESTONE_SLAB.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			} else if (state.is(Blocks.STONE_BRICKS) || state.is(Blocks.MOSSY_STONE_BRICKS) || state.is(Blocks.CRACKED_STONE_BRICKS)) {
				// The closer to the portal, the worse.
				double close = 1 - Math.sqrt(pos.distSqr(middle)) / 11;
				boolean outside = pos.getX() == box.minX() || pos.getX() == box.maxX() || pos.getZ() == box.minZ() || pos.getZ() == box.maxZ() || pos.getY() == box.minY();
				if (roll < close * 45) {
					level.setBlock(pos, (outside || roll % 3 != 0 ? roll % 2 == 0 ? Blocks.COBBLESTONE : Blocks.CRACKED_STONE_BRICKS : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
	}
}
