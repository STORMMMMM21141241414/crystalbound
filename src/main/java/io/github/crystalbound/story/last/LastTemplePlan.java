package io.github.crystalbound.story.last;

import io.github.crystalbound.story.StoryBoss;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Where everything is in the last temple. The way leads from north to south, 0 is the ground, and the middle is the middle of the portal hall. */
public final class LastTemplePlan {
	/** Height of the forecourt and of the floor of the portal hall above the ground. */
	public static final int FLOOR = 14;
	/** Height of the frames above the ground. */
	public static final int PORTAL = FLOOR + 3;
	public static final int HEIGHT = 105;
	/** Below the portal. There the portal comes back when it is lit. */
	static final Block UNDER_PORTAL = Blocks.CRYING_OBSIDIAN;

	private LastTemplePlan() {
	}

	/** Three frames on each side of the portal, clockwise from the north west. */
	public static BlockPos frame(StoryBoss boss) {
		int side = boss.ordinal() / 3;
		int along = boss.ordinal() % 3 - 1;
		return switch (side) {
			case 0 -> new BlockPos(along, PORTAL, -2);
			case 1 -> new BlockPos(2, PORTAL, along);
			case 2 -> new BlockPos(-along, PORTAL, 2);
			default -> new BlockPos(-2, PORTAL, -along);
		};
	}

	public static List<BlockPos> portal() {
		List<BlockPos> all = new ArrayList<>();
		BlockPos.betweenClosed(-1, PORTAL, -1, 1, PORTAL, 1).forEach(pos -> all.add(pos.immutable()));
		return all;
	}

	/** The way out of the hall. */
	static List<BlockPos> door() {
		List<BlockPos> all = new ArrayList<>();
		BlockPos.betweenClosed(-1, FLOOR + 1, -21, 1, FLOOR + 4, -21).forEach(pos -> all.add(pos.immutable()));
		return all;
	}

	/** The building itself, but not the camp, the road and the stair. */
	static boolean isProtected(BlockPos plan) {
		return Math.abs(plan.getX()) <= 28 && Math.abs(plan.getZ()) <= 28 && plan.getY() > 0 && plan.getY() <= HEIGHT;
	}
}
