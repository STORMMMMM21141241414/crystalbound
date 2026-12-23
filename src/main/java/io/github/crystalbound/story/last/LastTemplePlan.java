package io.github.crystalbound.story.last;

import io.github.crystalbound.story.StoryBoss;
import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Where everything is in the last temple. The way leads from north to south, 0 is the ground, and the middle is the middle of the portal hall.
 *
 * <p>From the north: camp, road of the twelve, great stair, forecourt, gate. Behind the gate two stairs lead up to the roof of the hall, then the way goes on through the torn tower
 * and over floating pieces into its upper half, and from there down through the light into the hall. {@link LastTempleBuilder} builds all of it.
 */
public final class LastTemplePlan {
	/** Height of the forecourt and of the floor of the portal hall above the ground. */
	public static final int FLOOR = 14;
	/** Height of the frames above the ground. */
	public static final int PORTAL = FLOOR + 3;
	public static final int HEIGHT = 105;
	/** The stone in the forecourt. */
	public static final BlockPos REST_STONE = new BlockPos(9, FLOOR + 1, -38);
	/** From here one jumps into the light. */
	static final int UPPER = 64;
	/** The light shines through a hole of this radius. */
	static final double SHAFT = 6.5;
	static final double HALL = 19.5;
	/** The statues on each side of the road. The last two stand beside the stair. */
	static final int[] ROWS = {-88, -81, -74, -67, -58, -49};
	/** Below the portal. There the portal comes back when it is lit. */
	static final Block UNDER_PORTAL = Blocks.CRYING_OBSIDIAN;

	/** Half of the width of what the plan covers, and its ends. */
	static final int WIDE = 50;
	static final int NORTH = -100;
	static final int SOUTH = 38;

	private static SoftReference<LastTempleBuilder> built = new SoftReference<>(null);

	private LastTemplePlan() {
	}

	/** The block at a place, or null where the landscape stays. */
	static BlockState get(int x, int y, int z) {
		return blocks().get(x, y, z);
	}

	static synchronized LastTempleBuilder blocks() {
		LastTempleBuilder all = built.get();
		if (all == null) {
			all = new LastTempleBuilder();
			built = new SoftReference<>(all);
		}
		return all;
	}

	/** Blocks between a place and the levelled ground, 0 on it. */
	static double outside(int x, int z) {
		return Math.min(outside(x, z, 37, -99, -36), outside(x, z, 49, -36, 37));
	}

	private static double outside(int x, int z, int wide, int north, int south) {
		return Math.hypot(Math.max(0, Math.abs(x) - wide), Math.max(0, Math.max(north - z, z - south)));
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
		return box(-1, PORTAL, -1, 1, PORTAL, 1);
	}

	/** The way out of the hall. */
	static List<BlockPos> door() {
		return box(-1, FLOOR + 1, -21, 1, FLOOR + 4, -21);
	}

	/** The great gate between the forecourt and the tower. */
	static List<BlockPos> gate() {
		return box(-3, FLOOR + 1, -28, 3, FLOOR + 14, -28);
	}

	/** The top of the great stair for each row of blocks. */
	static int stair(int z) {
		int done = z + 66;
		return Math.clamp(done <= 5 ? done : done <= 9 ? 5 : done <= 14 ? done - 4 : done <= 18 ? 10 : done - 8, 0, FLOOR);
	}

	/** The lamp in front of a statue. */
	static BlockPos lamp(int row, int side) {
		int z = ROWS[row];
		return new BlockPos(8 * side, stair(z) == 0 ? 4 : stair(z) + 2, z);
	}

	private static List<BlockPos> box(int x1, int y1, int z1, int x2, int y2, int z2) {
		List<BlockPos> all = new ArrayList<>();
		BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2).forEach(pos -> all.add(pos.immutable()));
		return all;
	}

	/** The building with its forecourt, but not the camp, the road and the stair. */
	static boolean isProtected(BlockPos plan) {
		return Math.abs(plan.getX()) <= 34 && plan.getZ() >= -43 && plan.getZ() <= 34 && plan.getY() > 0 && plan.getY() <= HEIGHT;
	}

	/** In the light between the upper half of the tower and the portal. */
	static boolean isInLight(double x, double y, double z) {
		return y > PORTAL + 1 && y < UPPER && Math.hypot(x, z) < SHAFT;
	}

	static boolean isInHall(double x, double y, double z) {
		return y > FLOOR && y < FLOOR + 18 && Math.hypot(x, z) < HALL + 4;
	}
}
