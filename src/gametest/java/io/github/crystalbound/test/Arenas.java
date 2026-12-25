package io.github.crystalbound.test;

import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.temple.ArenaPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Arenas without a temple, high above a flat world. */
final class Arenas {
	/** Height of the feet of whoever stands in one. */
	static final int FLOOR = 100;

	private Arenas() {
	}

	/** Where the arena of a boss is built. */
	static ArenaSite site(StoryBoss boss) {
		BlockPos center = new BlockPos(400 + boss.ordinal() * 200, FLOOR, 0);
		return new ArenaSite(boss, center, center.offset(0, below(boss) ? 0 : 56, below(boss) ? 70 : ArenaSite.STAIRS - 7), below(boss));
	}

	private static boolean below(StoryBoss boss) {
		return boss == StoryBoss.HOROLITH || boss == StoryBoss.VHOOR;
	}

	static ArenaSite build(ServerLevel level, StoryBoss boss) {
		ArenaSite site = site(boss);
		long begin = System.nanoTime();
		ArenaPiece piece = new ArenaPiece(site, Rotation.NONE);
		BoundingBox box = piece.getBoundingBox();
		for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
			for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
				ChunkPos chunk = new ChunkPos(x, z);
				level.getChunk(x, z);
				piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
						new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY(), chunk.getMaxBlockZ()), chunk, site.center());
			}
		}
		// The floor of the hall
		for (BlockPos pos : BlockPos.betweenClosed(site.exit().offset(-3, -1, -3), site.exit().offset(3, -1, 1))) {
			level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
		}
		System.out.println("[arena] " + boss.id() + " built in " + (System.nanoTime() - begin) / 1_000_000 + " ms");
		return site;
	}
}
