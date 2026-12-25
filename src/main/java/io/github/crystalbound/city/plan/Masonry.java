package io.github.crystalbound.city.plan;

import static io.github.crystalbound.city.plan.Style.hung;
import static io.github.crystalbound.city.plan.Style.stairs;

import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** City walls, towers, arches and roofs of stone. */
public final class Masonry {
	private final Canvas canvas;

	public Masonry(Canvas canvas) {
		this.canvas = canvas;
	}

	/** How a city wall looks. {@code band} goes around it below the top, {@code cap} is what the merlons are made of. */
	public record Look(Paint stone, Paint pillar, Paint band, Block stairs, Block slab) {
	}

	/** Which side of something a place is on. */
	public static Direction side(double dx, double dz) {
		return Direction.getApproximateNearest(dx, 0, dz);
	}

	/**
	 * A straight piece of city wall with a walkway, battlements to the outside and pillars. {@code out}: 1 if the outside is to the left when one goes from a to b.
	 *
	 * @param top the height of the walkway
	 */
	public void wall(double ax, double az, double bx, double bz, int top, double half, int out, Look look) {
		double length = Math.hypot(bx - ax, bz - az);
		double ex = (bx - ax) / length;
		double ez = (bz - az) / length;
		int reach = (int) half + 3;
		for (int x = (int) Math.min(ax, bx) - reach; x <= Math.max(ax, bx) + reach; x++) {
			for (int z = (int) Math.min(az, bz) - reach; z <= Math.max(az, bz) + reach; z++) {
				double s = (x + 0.5 - ax) * ex + (z + 0.5 - az) * ez;
				double d = ((x + 0.5 - ax) * ez - (z + 0.5 - az) * ex) * out;
				int g = canvas.ground(x, z);
				if (s < 0 || s > length || g >= top) {
					continue;
				}
				boolean pillar = Math.floorMod((int) s, 9) < 2;
				if (Math.abs(d) <= half) {
					canvas.use(x, z, Canvas.WALL);
					for (int y = Math.min(g, top); y <= top; y++) {
						boolean outer = d > half - 1;
						canvas.set(x, y, z, (outer && look.band != null && (top - y == 2 || top - y == 7 || top - y == 8) ? look.band : look.stone).at(x, y, z));
					}
					if (d > half - 1) {
						canvas.set(x, top + 1, z, look.stone.at(x, top + 1, z));
						if (Math.floorMod((int) s, 4) < 2) {
							canvas.set(x, top + 2, z, look.stone.at(x, top + 2, z));
							canvas.set(x, top + 3, z, look.slab.defaultBlockState());
						}
					} else if (d < -half + 1) {
						canvas.set(x, top + 1, z, look.slab == null ? Blocks.STONE_BRICK_WALL.defaultBlockState() : Blocks.STONE_BRICK_WALL.defaultBlockState());
					}
				} else if (d > 0 && d <= half + 1.2) {
					canvas.use(x, z, Canvas.WALL);
					if (pillar) {
						for (int y = Math.min(g, top); y <= top + 1; y++) {
							canvas.set(x, y, z, look.pillar.at(x, y, z));
						}
						canvas.set(x, top + 2, z, look.slab.defaultBlockState());
					} else {
						for (int y = Math.min(g, top); y <= g + 2; y++) {
							canvas.set(x, y, z, look.stone.at(x, y, z));
						}
						canvas.set(x, g + 3, z, stairs(look.stairs, side(-ez * out, ex * out)));
						canvas.set(x, top, z, hung(look.stairs, side(-ez * out, ex * out)));
						canvas.set(x, top + 1, z, look.stone.at(x, top + 1, z));
					}
				} else if (d > 0 && pillar && d <= half + 2.2) {
					canvas.use(x, z, Canvas.WALL);
					int up = g + (top - g) * 2 / 3;
					for (int y = Math.min(g, top); y < up; y++) {
						canvas.set(x, y, z, look.pillar.at(x, y, z));
					}
					canvas.set(x, up, z, stairs(look.stairs, side(-ez * out, ex * out)));
				}
			}
		}
	}

	/** Whether a place belongs to a round or square tower of this size, with {@code more} blocks around. */
	private static boolean in(int dx, int dz, double r, boolean round) {
		return round ? dx * dx + dz * dz <= (r + 0.3) * (r + 0.3) : Math.max(Math.abs(dx), Math.abs(dz)) <= r;
	}

	/**
	 * A tower with rooms, a ladder, a crown that stands out and battlements.
	 *
	 * @param r from the middle to the outer wall
	 * @param top the height of the platform
	 * @param doors heights at which there are doors to both sides of the wall, see {@code axis}
	 */
	public void tower(int cx, int cz, int r, int top, boolean round, Look look, Direction.Axis axis, int... doors) {
		int n = r + 3;
		for (int dx = -n; dx <= n; dx++) {
			for (int dz = -n; dz <= n; dz++) {
				int x = cx + dx;
				int z = cz + dz;
				int g = canvas.ground(x, z);
				Direction inward = side(-dx, -dz);
				if (in(dx, dz, r, round)) {
					canvas.use(x, z, Canvas.WALL);
					boolean hollow = in(dx, dz, r - 2, round);
					boolean corner = !round && Math.abs(dx) == r && Math.abs(dz) == r;
					for (int y = Math.min(g, top); y <= top; y++) {
						boolean floor = y == top || y <= g || Math.floorMod(top - y, 7) == 0;
						canvas.set(x, y, z, hollow && !floor ? Blocks.AIR.defaultBlockState() : (corner ? look.pillar : top - y == 9 || top - y == 8 ? look.band == null ? look.stone : look.band : look.stone).at(x, y, z));
					}
				} else if (in(dx, dz, r + 1, round)) {
					canvas.use(x, z, Canvas.WALL);
					// A broad foot, and the crown.
					for (int y = Math.min(g, top); y <= g + 3; y++) {
						canvas.set(x, y, z, look.stone.at(x, y, z));
					}
					canvas.set(x, g + 4, z, stairs(look.stairs, inward));
					canvas.set(x, top - 1, z, hung(look.stairs, inward));
					canvas.set(x, top, z, look.stone.at(x, top, z));
					canvas.set(x, top + 1, z, look.stone.at(x, top + 1, z));
					int s = round ? (int) Math.round(Math.atan2(dz, dx) * (r + 1)) : dx + dz;
					if (Math.floorMod(s, 4) < 2) {
						canvas.set(x, top + 2, z, look.stone.at(x, top + 2, z));
						canvas.set(x, top + 3, z, look.slab.defaultBlockState());
					}
				}
			}
		}
		// Narrow windows.
		for (Direction side : Direction.Plane.HORIZONTAL) {
			int x = cx + side.getStepX() * r;
			int z = cz + side.getStepZ() * r;
			for (int y = top - 4; y > canvas.ground(x, z) + 4; y -= 7) {
				for (int i = 0; i < 2; i++) {
					canvas.set(x, y + i, z, Blocks.IRON_BARS);
					canvas.set(x - side.getStepX(), y + i, z - side.getStepZ(), Blocks.AIR);
				}
			}
		}
		for (int door : doors) {
			for (int end = -1; end <= 1; end += 2) {
				for (int i = r - 2; i <= r + 3; i++) {
					for (int k = -1; k <= 0; k++) {
						int x = cx + (axis == Direction.Axis.X ? i * end : k);
						int z = cz + (axis == Direction.Axis.Z ? i * end : k);
						canvas.box(x, door + 1, z, x, door + 3, z, Blocks.AIR);
						if (canvas.isFree(x, door, z)) {
							canvas.set(x, door, z, look.stone.at(x, door, z));
						}
					}
				}
			}
			canvas.box(cx - r + 2, door, cz - r + 2, cx + r - 2, door, cz + r - 2, (x, y, z) -> in(x - cx, z - cz, r - 2, round) ? look.stone.at(x, y, z) : null);
		}
		int lx = cx - r + 2 + (round ? 1 : 0);
		int foot = canvas.ground(cx, cz) + 1;
		for (int y = foot; y <= top; y++) {
			canvas.set(lx, y, cz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
			canvas.set(lx - 1, y, cz, look.stone.at(lx - 1, y, cz));
		}
		for (int y = foot + 3; y < top; y += 7) {
			canvas.add(cx, y, cz, Blocks.LANTERN.defaultBlockState());
			canvas.set(cx, y - 1, cz, Blocks.CHISELED_STONE_BRICKS);
			for (int i = foot; i < y - 1; i++) {
				if (canvas.isFree(cx, i, cz)) {
					canvas.set(cx, i, cz, Blocks.STONE_BRICK_WALL);
				}
			}
		}
	}

	/** An open floor with posts and a pointed roof on top of a tower. */
	public void hat(int cx, int cz, int r, int top, boolean round, double slope, Style.Roof roof, Block post) {
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				boolean edge = in(dx, dz, r, round) && !in(dx, dz, r - 1, round);
				if (edge && (round ? Math.floorMod((int) Math.round(Math.atan2(dz, dx) * r), 4) == 0 : Math.abs(dx) == r && Math.abs(dz) == r || r > 3 && (dx == 0 || dz == 0))) {
					canvas.box(cx + dx, top + 1, cz + dz, cx + dx, top + 4, cz + dz, post);
				}
			}
		}
		cone(cx, cz, r + 1, top + 5, round, slope, roof);
		canvas.set(cx, top + 5, cz, roof.full());
		canvas.set(cx, top + 4, cz, Style.LAMP);
	}

	/** A pointed roof. {@code slope}: blocks up per block to the middle. */
	public void cone(int cx, int cz, int r, int y, boolean round, double slope, Style.Roof roof) {
		int high = (int) Math.ceil((r + 1) * slope);
		for (int i = 0; i <= high; i++) {
			double now = r - i / slope;
			double next = r - (i + 1) / slope;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (now >= 0 && in(dx, dz, now, round) && (!in(dx, dz, next - 1, round) || i == 0 && in(dx, dz, now, round) && !in(dx, dz, now - 1, round))) {
						boolean rim = !in(dx, dz, next, round);
						canvas.set(cx + dx, y + i, cz + dz, rim && (dx != 0 || dz != 0) ? stairs(i == 0 ? roof.edge() : roof.stairs(), side(-dx, -dz)) : roof.full().defaultBlockState());
					}
				}
			}
		}
		canvas.set(cx, y + high, cz, Blocks.LIGHTNING_ROD);
	}

	/** A banner that hangs on the wall behind it. */
	public void banner(int x, int y, int z, Direction looks, Block banner) {
		canvas.set(x, y, z, banner.defaultBlockState().setValue(WallBannerBlock.FACING, looks));
	}

	/** A tall pole with a flag of cloth that waves to the east. */
	public void flag(int x, int y, int z, int high, Block cloth, Block pole) {
		canvas.box(x, y, z, x, y + high, z, pole);
		canvas.set(x, y + high + 1, z, Blocks.GOLD_BLOCK);
		for (int i = 1; i <= 5; i++) {
			int down = i / 2;
			for (int k = 0; k < (i < 4 ? 3 : 2); k++) {
				canvas.set(x + i, y + high - k - down / 2, z + (i == 3 || i == 4 ? 1 : 0), cloth);
			}
		}
	}

	/** Cuts a passage with a round top along the z or x axis and gives it a frame. */
	public void passage(int cx, int y, int cz, int half, int high, int from, int to, Direction.Axis axis, Paint frame) {
		for (int k = -half - 1; k <= half + 1; k++) {
			for (int i = from; i <= to; i++) {
				int x = axis == Direction.Axis.Z ? cx + k : cx + i;
				int z = axis == Direction.Axis.Z ? cz + i : cz + k;
				double bow = Math.sqrt(Math.max(0, (half + 0.5) * (half + 0.5) - k * k));
				int open = high - half + (int) Math.round(bow);
				for (int v = 1; v <= high + 1; v++) {
					if (Math.abs(k) <= half && v <= open) {
						canvas.set(x, y + v, z, Blocks.AIR);
					} else if (Math.abs(k) == half + 1 || v == open + 1) {
						BlockState state = frame.at(x, y + v, z);
						if ((i == from || i == to) && !canvas.isFree(x, y + v, z)) {
							canvas.set(x, y + v, z, state);
						}
					}
				}
			}
		}
	}
}
