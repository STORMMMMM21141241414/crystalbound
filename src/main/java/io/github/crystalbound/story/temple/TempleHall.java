package io.github.crystalbound.story.temple;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Chamber;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.arena.Land;
import io.github.crystalbound.worldgen.arena.Shapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The great hall around an arena: an arcade, a dome with an open eye and a floor that runs into the land. Built of the same blocks as its temple. */
final class TempleHall {
	/** Upper end of the arcade. */
	private static final int CORNICE = 28;
	/** The paved way along the wall starts here. */
	private static final double PAVED = 50.5;
	/** Everything the land leaves open from here on is filled. */
	private static final double LAND = 43;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final BlockState GOLD = TemplePalette.GOLD.defaultBlockState();

	/** Half the width of an opening at a height, 0 where it is closed. {@code wide}: at most. */
	private interface Arch {
		double half(double y, double wide);
	}

	/** Whether the wall shines there. {@code u}: from the middle of the opening to the side. */
	private interface Window {
		boolean shines(double u, double y);
	}

	/** What decorates the dome. {@code bay}: 0 to 1 from one rib to the next. */
	private interface Dome {
		/** 0 for plain wall, 1 for a band, 2 for gold, 3 for a light. */
		int at(double bay, double y, double angle, int x, int z);
	}

	private record Style(int bays, Arch arch, Window window, Dome dome) {
	}

	private static final Arch ROUND = (y, wide) -> y <= 16 ? wide : root(wide * wide - (y - 16) * (y - 16));
	private static final Arch POINTED = (y, wide) -> y <= 12 ? wide : Math.max(0, root(4 * wide * wide - (y - 12) * (y - 12)) - wide);
	private static final Arch STEPPED = (y, wide) -> Math.max(0, y > 23 ? 0 : wide - Math.max(0, Math.floor((y - 8) / 3)) * 1.1);
	private static final Arch LINTEL = (y, wide) -> y > 21 ? 0 : y > 17 && y < 19 ? wide * 0.6 : wide;
	private static final Arch KEYHOLE = (y, wide) -> y < 11 ? Math.max(wide * 0.55, root(wide * wide - (y - 16) * (y - 16))) : root(wide * wide - (y - 16) * (y - 16));
	private static final Arch WAVE = (y, wide) -> y > 24 ? 0 : (wide - 1.2 + Math.sin(y * 0.7) * 1.2) * (y > 17 ? (24.5 - y) / 7.5 : 1);
	private static final Arch NARROW = (y, wide) -> y > 25 ? 0 : wide * (1 - y / 40);

	private static final Dome RINGS = (bay, y, angle, x, z) -> y % 5 == 0 ? 1 : y % 10 == 7 && Math.abs(bay - 0.5) < 0.06 ? 3 : 0;
	private static final Dome COFFERS = (bay, y, angle, x, z) -> y % 6 == 2 ? 1 : bay > 0.2 && bay < 0.8 && y % 6 == 5 ? Math.abs(bay - 0.5) < 0.07 ? 3 : 2 : 0;
	private static final Dome SPIRAL = (bay, y, angle, x, z) -> {
		double turn = angle * 12 / Math.PI + y * 0.35;
		double off = turn - Math.floor(turn);
		return off < 0.28 ? y % 7 == 3 && off < 0.14 ? 3 : 1 : 0;
	};
	private static final Dome STARS = (bay, y, angle, x, z) -> Shapes.hash(x, (int) y, z) % 29 == 0 ? 3 : Shapes.noise(x / 7.0, y / 7, z / 7.0) > 0.62 ? 1 : 0;
	private static final Dome SCALES = (bay, y, angle, x, z) -> {
		double side = Math.abs((bay * 3 + (Math.floorMod((int) y / 4, 2) == 0 ? 0 : 0.5)) % 1 - 0.5);
		double low = y % 4 - side * side * 12;
		return low < 0.4 ? 1 : side < 0.13 && y % 12 == 3 ? 3 : 0;
	};
	private static final Dome RAYS = (bay, y, angle, x, z) -> Math.abs(bay - 0.5) < 0.1 ? y % 6 == 0 ? 3 : 2 : Math.abs(bay - 0.5) < 0.22 ? 1 : 0;

	private final WorldGenLevel level;
	private final BoundingBox chunk;
	private final BlockPos center;
	private final int depth;
	private final TemplePalette look;
	private final Style style;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	TempleHall(WorldGenLevel level, BoundingBox chunk, ArenaSite arena) {
		this.level = level;
		this.chunk = chunk;
		center = arena.center();
		depth = arena.depth();
		look = TemplePalette.of(arena.boss());
		style = style(arena.boss());
	}

	private static Style style(StoryBoss boss) {
		return switch (boss) {
			// Lanterns in dark arches
			case MORROWICK -> new Style(20, ROUND, (u, y) -> box(u, y, 1.6, 7, 12) || y > 12 && y < 14 && u < 0.6, RINGS);
			// Pages with lines of writing
			case CALLIGRAVE -> new Style(24, LINTEL, (u, y) -> y > 4 && y < 17 && u < 2.6 && y % 3 >= 1.5, COFFERS);
			// Branches of light
			case CERVANE -> new Style(18, POINTED, (u, y) -> y > 3 && y < 20 && (u < 0.6 || y > 9 && Math.abs(y - 8 - u * 2) < 1.1 && u < 4), RAYS);
			// Crosses
			case MOURNHILD -> new Style(24, POINTED, (u, y) -> u < 0.6 && y > 4 && y < 16 || u < 2.6 && y > 10.5 && y < 12.5, COFFERS);
			// Two eyes above a wide mouth
			case TZAKURU -> new Style(18, STEPPED, (u, y) -> box(Math.abs(u - 2.6), y, 1, 12, 14) || y > 5 && y < 8 && u < 4, SCALES);
			case SKAELOR -> new Style(24, LINTEL, (u, y) -> Math.abs(Math.hypot(u, y - 10) - 3.2) < 0.7, RAYS);
			// Dials with hands
			case HOROLITH -> new Style(24, ROUND, (u, y) -> Math.abs(Math.hypot(u, y - 12) - 4) < 0.6 || u < 0.6 && y > 11 && y < 15, RINGS);
			// Slit pupils
			case VIPRESSA -> new Style(20, WAVE, (u, y) -> { double r = u * u / 8 + (y - 11) * (y - 11) / 30; return r < 1 && u > 0.6; }, SCALES);
			// Windows of a church
			case ROSMARROW -> new Style(24, POINTED, (u, y) -> u > 0.6 && u < 2.7 && y > 4 && y < 17 - u && y % 5 >= 1, COFFERS);
			// Drops
			case LETHEWYN -> new Style(20, KEYHOLE, (u, y) -> y < 12 ? Math.hypot(u, y - 11) < 2.6 : u < 2.6 - (y - 11) * 0.42, SPIRAL);
			case VHOOR -> new Style(30, NARROW, (u, y) -> u < 0.6 && y > 8 && y < 11, STARS);
			// Burning stars
			case ORREVANE -> new Style(20, POINTED, (u, y) -> u * Math.abs(y - 12) < 1.1 && u + Math.abs(y - 12) < 5.5, SPIRAL);
			default -> new Style(20, ROUND, (u, y) -> box(u, y, 1, 6, 12), RINGS);
		};
	}

	private static double root(double square) {
		return square <= 0 ? 0 : Math.sqrt(square);
	}

	private static boolean box(double u, double y, double half, int from, int to) {
		return u < half && y >= from && y <= to;
	}

	private void set(int x, int y, int z, BlockState state) {
		pos.set(center.getX() + x, center.getY() - 1 + y, center.getZ() + z);
		if (level.getBlockState(pos) != state) {
			level.setBlock(pos, state, Land.QUIET);
		}
	}

	/** Before the land is there. */
	void build() {
		for (int x = chunk.minX() - center.getX(); x <= chunk.maxX() - center.getX(); x++) {
			for (int z = chunk.minZ() - center.getZ(); z <= chunk.maxZ() - center.getZ(); z++) {
				double radius = Math.hypot(x, z);
				if (radius >= Chamber.RADIUS + Chamber.WALL) {
					continue;
				}
				double angle = Math.atan2(z, x);
				double turn = angle / (Math.PI * 2) * style.bays;
				double bay = turn - Math.floor(turn);
				for (int y = -depth - 5; y <= Chamber.UP + 5; y++) {
					if (radius < Chamber.radius(y, depth, Chamber.WALL) || radius < Chamber.EYE + 2 && y > Chamber.UP - 3) {
						set(x, y, z, block(x, y, z, radius, angle, bay));
					}
				}
			}
		}
	}

	private BlockState block(int x, int y, int z, double radius, double angle, double bay) {
		if (y > Chamber.UP - 3 && radius < Chamber.EYE + 2) {
			return radius >= Chamber.EYE ? y == Chamber.UP - 2 || radius < Chamber.EYE + 1 ? GOLD : look.plain().defaultBlockState()
					: y <= Chamber.EYE_UP ? AIR : ModBlocks.NIGHT_STONE.defaultBlockState();
		}
		boolean hollow = Chamber.inside(x, y, z, depth, 0);
		if (y <= 0) {
			return hollow ? AIR : look.inner().at(x, y, z);
		}
		// Blocks to the middle of the nearest column, and to the middle of the opening between two of them
		double around = Math.PI * 2 * radius / style.bays;
		double column = Math.min(bay, 1 - bay) * around;
		double u = Math.abs(bay - 0.5) * around;
		if (y <= CORNICE) {
			if (y >= CORNICE - 1 && radius > 56.6) {
				return y == CORNICE ? GOLD : look.plain().defaultBlockState();
			}
			boolean foot = y <= 2 || y >= CORNICE - 3;
			if (radius > (foot ? 55.4 : 56.4) && column < (foot ? 2.4 : 1.6)) {
				return y == 3 || y == CORNICE - 4 ? GOLD : foot ? look.plain().defaultBlockState() : look.pillar().defaultBlockState();
			}
			double open = style.arch.half(y, around / 2 - 2.4);
			if (radius > 58 && u >= open) {
				return u < open + 1 && open > 0 ? look.plain().defaultBlockState() : look.stone().at(x, y, z);
			}
			return hollow ? AIR : style.window.shines(u, y) ? look.light().defaultBlockState() : look.inner().at(x, y, z);
		}
		if (column < 1.4 && !Chamber.inside(x, y, z, depth, -1.8)) {
			return look.plain().defaultBlockState();
		}
		if (hollow) {
			return AIR;
		}
		return switch (style.dome.at(bay, y, angle, x, z)) {
			case 1 -> look.inner().at(x, y, z);
			case 2 -> GOLD;
			case 3 -> look.light().defaultBlockState();
			default -> look.stone().at(x, y, z);
		};
	}

	/** After the land is there: its torn edge runs out into the pavement along the wall. */
	void floor() {
		for (int x = chunk.minX() - center.getX(); x <= chunk.maxX() - center.getX(); x++) {
			for (int z = chunk.minZ() - center.getZ(); z <= chunk.maxZ() - center.getZ(); z++) {
				double radius = Math.hypot(x, z);
				if (radius < LAND || radius >= Chamber.RADIUS) {
					continue;
				}
				for (int y = -5; y <= 0; y++) {
					boolean paved = y == 0 && radius >= PAVED;
					if (paved || level.getBlockState(pos.set(center.getX() + x, center.getY() - 1 + y, center.getZ() + z)).isAir()) {
						set(x, y, z, y < 0 ? look.stone().at(x, y, z) : !paved ? look.path().at(x, y, z) : radius < PAVED + 1 ? GOLD : look.floor().at(x, y, z));
					}
				}
			}
		}
	}
}
