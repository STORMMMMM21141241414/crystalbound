package io.github.crystalbound.story.temple;

import io.github.crystalbound.story.StoryBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Where a temple stands. {@code floor} is the height of the ground around it. Without a turn the entrance looks north. */
record TempleSite(StoryBoss boss, int x, int floor, int z, Rotation turn, boolean cave) {
	/** The ground is levelled this far around the lowest step. */
	static final int APRON = 13;
	/** How deep the foundation may reach. */
	static final int DEPTH = 24;
	/** The same for an island in the deepest sea. */
	static final int SEABED = 64;
	/** Height of the cavern of a temple below the ground. */
	static final int CAVERN = 40;

	BlockPos world(int px, int py, int pz) {
		return new BlockPos(px, py, pz).rotate(turn).offset(x, floor, z);
	}

	/** From the world to the plan. */
	BlockPos plan(int wx, int wz) {
		return new BlockPos(wx - x, 0, wz - z).rotate(switch (turn) {
			case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
			case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
			default -> turn;
		});
	}

	/** Blocks from the lowest step, 0 inside of it. */
	static double outside(int px, int pz) {
		return Math.hypot(Math.max(0, Math.abs(px) - TemplePlan.WIDE), Math.max(0, Math.abs(pz) - TemplePlan.DEEP));
	}

	BoundingBox box() {
		int wide = TemplePlan.WIDE + APRON;
		int deep = TemplePlan.DEEP + APRON;
		BlockPos a = world(-wide, -DEPTH, -deep);
		BlockPos b = world(wide, cave ? CAVERN : TemplePlan.HEIGHT, deep);
		return BoundingBox.fromCorners(a, b);
	}
}
