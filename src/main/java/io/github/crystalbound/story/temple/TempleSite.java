package io.github.crystalbound.story.temple;

import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.StoryBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Where a temple stands. {@code floor} is the height of the ground around it. Without a turn the entrance looks north. {@code low}: the height on which one stands in its arena. */
record TempleSite(StoryBoss boss, int x, int floor, int z, Rotation turn, boolean cave, int low) {
	/** The ground is levelled this far around the lowest step. */
	static final int APRON = 13;
	/** How deep the foundation may reach. */
	static final int DEPTH = 24;
	/** The same for an island in the deepest sea. */
	static final int SEABED = 64;
	/** Height of the cavern of a temple below the ground. */
	static final int CAVERN = 40;

	static TempleSite load(CompoundTag tag) {
		return new TempleSite(StoryBoss.valueOf(tag.getStringOr("Boss", "MORROWICK")), tag.getIntOr("X", 0), tag.getIntOr("Floor", 0), tag.getIntOr("Z", 0),
				Rotation.values()[tag.getIntOr("Turn", 0) & 3], tag.getBooleanOr("Cave", false), tag.getIntOr("Low", 0));
	}

	void save(CompoundTag tag) {
		tag.putString("Boss", boss.name());
		tag.putInt("X", x);
		tag.putInt("Floor", floor);
		tag.putInt("Z", z);
		tag.putInt("Turn", turn.ordinal());
		tag.putBoolean("Cave", cave);
		tag.putInt("Low", low);
	}

	/** Its arena is never turned: players come from the south. */
	ArenaSite arena() {
		BlockPos middle = world(TemplePlan.MIDDLE.getX(), 0, TemplePlan.MIDDLE.getZ());
		BlockPos center = cave ? new BlockPos(x, low, z - ArenaSite.PASSAGE - TemplePlan.HALL_Z) : new BlockPos(middle.getX(), low, middle.getZ() - ArenaSite.STAIRS);
		return new ArenaSite(boss, center, world(0, 3, -5), cave);
	}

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

	/** Nothing else gets in there. Below the ground it is the whole cavern, so that no spring floods it. */
	BoundingBox space() {
		int wide = cave ? TemplePlan.WIDE + APRON : TemplePlan.REACH;
		int deep = cave ? TemplePlan.DEEP + APRON : TemplePlan.REACH;
		return BoundingBox.fromCorners(world(-wide, 1, -deep), world(wide, cave ? CAVERN + 2 : TemplePlan.HEIGHT, deep));
	}

	BoundingBox box() {
		int wide = TemplePlan.WIDE + APRON;
		int deep = TemplePlan.DEEP + APRON;
		// The stairs go down to the top of the arena.
		BlockPos a = world(-wide, cave ? -DEPTH : Math.min(-DEPTH, ArenaPiece.top(arena()) + 1 - floor), -deep);
		BlockPos b = world(wide, cave ? CAVERN : TemplePlan.HEIGHT, deep);
		return BoundingBox.fromCorners(a, b);
	}
}
