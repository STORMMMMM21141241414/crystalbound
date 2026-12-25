package io.github.crystalbound.story.temple;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.arena.Land;
import io.github.crystalbound.story.last.StarGateBlock;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** From the hall to the arena: winding stairs around an open middle or, below the ground, a passage. A gate of stars stands at its end. */
final class TempleWay {
	private static final double INNER = 1.7;
	private static final double WALL = ArenaSite.TOWER - 0.5;
	private static final double OUTER = ArenaSite.TOWER + 0.6;
	/** So much higher after one turn, more or less. */
	private static final double PITCH = 8;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();

	private final WorldGenLevel level;
	private final BoundingBox chunk;
	private final TemplePalette look;
	private final ArenaSite arena;
	private final int from;
	private final int to;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	private TempleWay(WorldGenLevel level, BoundingBox chunk, TemplePalette look, ArenaSite arena, int from, int to) {
		this.level = level;
		this.chunk = chunk;
		this.look = look;
		this.arena = arena;
		this.from = from;
		this.to = to;
	}

	/** Builds what lies in one chunk between two heights. {@code turn}: of the temple, whose door the stairs begin at. */
	static void build(WorldGenLevel level, BoundingBox chunk, TemplePalette look, ArenaSite arena, Rotation turn, int from, int to) {
		TempleWay way = new TempleWay(level, chunk, look, arena, from, to);
		if (arena.cave()) {
			way.passage();
		} else {
			way.stairs(turn);
		}
	}

	/** As seen from the middle of the arena, 0 is the block of its floor. */
	private void set(int x, int y, int z, BlockState state) {
		pos.set(arena.center().getX() + x, arena.center().getY() - 1 + y, arena.center().getZ() + z);
		if (chunk.isInside(pos) && pos.getY() > from && pos.getY() <= to) {
			level.setBlock(pos, state, Land.QUIET);
		}
	}

	private void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
		for (int x = x1; x <= x2; x++) {
			for (int y = y1; y <= y2; y++) {
				for (int z = z1; z <= z2; z++) {
					set(x, y, z, paint.at(x, y, z));
				}
			}
		}
	}

	private static Paint only(Block block) {
		return (x, y, z) -> block.defaultBlockState();
	}

	/** A bridge of five blocks over the edge of the land. */
	private void bridge(int end) {
		for (int z = 43; z <= end; z++) {
			for (int x = -2; x <= 2; x++) {
				set(x, 0, z, Math.abs(x) == 2 ? TemplePalette.GOLD.defaultBlockState() : look.floor().at(x, 0, z));
				set(x, -1, z, look.stone().at(x, -1, z));
				fill(x, 1, z, x, 6, z, only(Blocks.AIR));
			}
		}
	}

	private void gate() {
		BlockState gate = ModBlocks.STAR_GATE.defaultBlockState().setValue(StarGateBlock.OPEN, true);
		BlockPos corner = arena.gate().subtract(arena.center());
		fill(corner.getX(), 1, corner.getZ(), corner.getX() + arena.gateWide() - 1, arena.gateHigh(), corner.getZ(), (x, y, z) -> gate);
	}

	// ---- the stairs ----
	private void stairs(Rotation turn) {
		int middle = ArenaSite.STAIRS;
		int high = arena.exit().getY() - arena.center().getY();
		// Clockwise from the north
		double last = turn.ordinal() / 4.0;
		double turns = Math.max(1, Math.rint(high / PITCH - last)) + last;
		double pitch = high / turns;
		if (chunk.maxX() < arena.center().getX() - 6 || chunk.minX() > arena.center().getX() + 6) {
			return;
		}
		bridge(middle - ArenaSite.TOWER - 1);
		for (int x = -ArenaSite.TOWER; x <= ArenaSite.TOWER; x++) {
			for (int dz = -ArenaSite.TOWER; dz <= ArenaSite.TOWER; dz++) {
				int z = middle + dz;
				double radius = Math.hypot(x, dz);
				if (radius >= OUTER) {
					continue;
				}
				fill(x, -3, z, x, -1, z, look.stone());
				set(x, 0, z, radius < INNER ? look.light().defaultBlockState() : look.floor().at(x, 0, z));
				double angle = Math.atan2(x, -dz) / (Math.PI * 2);
				angle -= Math.floor(angle);
				if (radius >= WALL) {
					for (int y = 1; y <= high; y++) {
						boolean lamp = y % 6 == 3 && y < high - 2 && (Math.abs(x) == 3 && Math.abs(dz) == 3 || y % 12 == 3 && (x == 0 || dz == 0) && y > 6);
						set(x, y, z, lamp ? look.light().defaultBlockState() : y % 12 == 9 ? TemplePalette.GOLD.defaultBlockState() : look.stone().at(x, y, z));
					}
					// A low wall around the opening in the hall, except where the stairs begin.
					double off = Math.abs(angle - last);
					boolean open = Math.min(off, 1 - off) * Math.PI * 2 * radius < 2.2;
					set(x, high + 1, z, open ? AIR : look.plain().defaultBlockState());
					if (open) {
						set(x, high, z, TemplePalette.GOLD);
					}
					continue;
				}
				for (int y = 1; y <= high + 1; y++) {
					set(x, y, z, AIR);
				}
				if (radius < INNER) {
					continue;
				}
				for (int n = 0; (n + angle) * pitch <= high + 0.2; n++) {
					double height = Math.rint((n + angle) * pitch * 2) / 2;
					int full = (int) Math.floor(height);
					if (full > 0) {
						set(x, full, z, look.stone().at(x, full, z));
						if (full > 1) {
							set(x, full - 1, z, look.stone().at(x, full - 1, z));
						}
					}
					if (height > full) {
						set(x, full + 1, z, look.slab().defaultBlockState());
					}
				}
			}
		}
		// The way out to the arena, with a frame of gold
		int door = middle - ArenaSite.TOWER;
		fill(-2, 1, door, 2, 5, door, only(TemplePalette.GOLD));
		fill(-1, 1, door, 1, 4, door + 1, only(Blocks.AIR));
		gate();
	}

	// ---- the passage ----
	private void passage() {
		int gate = arena.gate().getZ() - arena.center().getZ();
		int end = ArenaSite.PASSAGE;
		if (chunk.maxX() < arena.center().getX() - 7 || chunk.minX() > arena.center().getX() + 7) {
			return;
		}
		bridge(end);
		// A front that covers the opening in the stars
		for (int x = -6; x <= 6; x++) {
			for (int y = -2; y <= 10 - Math.max(0, Math.abs(x) - 3); y++) {
				boolean open = Math.abs(x) <= 2 && y >= 1 && y <= 5;
				for (int z = gate - 1; z <= gate + 1; z++) {
					if (!open && (z >= gate || Math.abs(x) != 6)) {
						boolean frame = z < gate && (Math.abs(x) == 3 && y >= 0 && y <= 6 || y == 6 && Math.abs(x) <= 3);
						set(x, y, z, frame ? TemplePalette.GOLD.defaultBlockState() : z < gate && Math.abs(x) == 5 && y == 4 ? look.light().defaultBlockState() : look.stone().at(x, y, z));
					}
				}
			}
		}
		for (int z = gate; z <= end; z++) {
			for (int x = -4; x <= 4; x++) {
				for (int y = -1; y <= 7; y++) {
					boolean open = Math.abs(x) <= 2 && y >= 1 && y <= 5;
					if (open) {
						set(x, y, z, AIR);
					} else if (y != 0 && z < end || y == 0 && Math.abs(x) > 2) {
						set(x, y, z, z % 4 == 0 && Math.abs(x) == 3 && y == 3 ? look.light().defaultBlockState() : z % 4 == 0 ? look.plain().defaultBlockState() : look.inner().at(x, y, z));
					}
				}
			}
		}
		gate();
	}
}
