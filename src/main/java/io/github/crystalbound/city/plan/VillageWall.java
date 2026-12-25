package io.github.crystalbound.city.plan;

import static io.github.crystalbound.city.plan.Style.hung;
import static io.github.crystalbound.city.plan.Style.stairs;

import io.github.crystalbound.city.City;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The wall around a Protected town. It goes up and down with the land, in the way its city builds walls. */
public final class VillageWall {
	private static final int HIGH = 5;
	/** Blocks along the wall over which its top stays level. */
	private static final int LEVEL = 5;
	private static final int GATE = 2;
	private static final int TOWERS = 38;

	private final Canvas canvas = new Canvas();
	private final Masonry masonry = new Masonry(canvas);
	private final City city;
	private final Style style;
	private final Paint stone;
	private final Block stair;
	private final Block slab;
	private final IntBinaryOperator land;

	private VillageWall(City city, IntBinaryOperator land) {
		this.city = city;
		this.land = land;
		style = switch (city) {
			case CAIRNHOLD -> Styles.SMITHS;
			case THORNWALL -> Styles.HUNTERS;
			case BELLMERE -> Styles.TRADERS;
		};
		stone = switch (city) {
			case CAIRNHOLD -> Shapes.blend(Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS);
			case THORNWALL -> Shapes.blend(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE, Blocks.ANDESITE);
			case BELLMERE -> Shapes.blend(Blocks.STONE_BRICKS, Blocks.BRICKS, Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE);
		};
		stair = city == City.THORNWALL ? Blocks.COBBLESTONE_STAIRS : Blocks.STONE_BRICK_STAIRS;
		slab = city == City.THORNWALL ? Blocks.COBBLESTONE_SLAB : Blocks.STONE_BRICK_SLAB;
	}

	/**
	 * @param corners x and z of a hull that has no dents, around 0, 0
	 * @param land the height of the ground
	 * @param to where the first gate looks. The other one is on the opposite side
	 */
	public static Canvas draw(City city, List<int[]> corners, IntBinaryOperator land, double toX, double toZ) {
		VillageWall wall = new VillageWall(city, land);
		int[] first = gate(corners, toX, toZ);
		int[] second = gate(corners, -toX, -toZ);
		for (int i = 0; i < corners.size(); i++) {
			List<Integer> gates = new ArrayList<>();
			for (int[] gate : new int[][] {first, second}) {
				if (gate[0] == i) {
					gates.add(gate[1]);
				}
			}
			wall.side(corners.get(i), corners.get((i + 1) % corners.size()), gates);
		}
		for (int[] corner : corners) {
			wall.tower(corner[0], corner[1], true);
		}
		wall.canvas.join();
		return wall.canvas;
	}

	/** The side that looks there most, and how far along it the gate is. */
	private static int[] gate(List<int[]> corners, double toX, double toZ) {
		int[] best = {0, 0};
		double most = -Double.MAX_VALUE;
		for (int i = 0; i < corners.size(); i++) {
			int[] a = corners.get(i);
			int[] b = corners.get((i + 1) % corners.size());
			double length = Math.hypot(b[0] - a[0], b[1] - a[1]);
			if (length < 24) {
				continue;
			}
			double far = ((a[0] + b[0]) * toX + (a[1] + b[1]) * toZ) / Math.hypot((a[0] + b[0]) + 1e-6, a[1] + b[1]);
			if (far > most) {
				most = far;
				best = new int[] {i, (int) (length / 2)};
			}
		}
		return best;
	}

	/** Seen from the middle the outside is where the sum of both corners points to. */
	private void side(int[] a, int[] b, List<Integer> gates) {
		double length = Math.hypot(b[0] - a[0], b[1] - a[1]);
		double ex = (b[0] - a[0]) / length;
		double ez = (b[1] - a[1]) / length;
		double out = ez * (a[0] + b[0]) - ex * (a[1] + b[1]) > 0 ? 1 : -1;
		int[] ground = new int[(int) length + 1];
		for (int s = 0; s < ground.length; s++) {
			ground[s] = land.applyAsInt((int) Math.floor(a[0] + 0.5 + ex * s), (int) Math.floor(a[1] + 0.5 + ez * s));
		}
		int[] top = new int[ground.length];
		for (int s = 0; s < top.length; s++) {
			// Level pieces with steps between them.
			int from = s / LEVEL * LEVEL;
			int high = Integer.MIN_VALUE;
			for (int i = Math.max(0, from - 1); i <= Math.min(ground.length - 1, from + LEVEL); i++) {
				high = Math.max(high, ground[i]);
			}
			top[s] = high + HIGH;
		}
		for (int gate : gates) {
			for (int s = Math.max(0, gate - 5); s <= Math.min(top.length - 1, gate + 5); s++) {
				top[s] = Math.max(top[s], ground[gate] + HIGH + 2);
			}
		}
		Direction outside = Masonry.side(ez * out, -ex * out);
		for (int x = Math.min(a[0], b[0]) - 4; x <= Math.max(a[0], b[0]) + 4; x++) {
			for (int z = Math.min(a[1], b[1]) - 4; z <= Math.max(a[1], b[1]) + 4; z++) {
				double along = (x - a[0]) * ex + (z - a[1]) * ez;
				double d = ((x - a[0]) * ez - (z - a[1]) * ex) * out;
				if (along < 0 || along >= length || Math.abs(d) > 2.5) {
					continue;
				}
				int s = Math.min((int) along, top.length - 1);
				int gate = gates.stream().filter(each -> Math.abs(each - along) < 6).findFirst().orElse(-100);
				double off = Math.abs(gate - along);
				int level = gate < 0 ? 0 : ground[gate];
				column(x, z, d, s, top[s], outside, off <= GATE + 0.5 ? level : Integer.MIN_VALUE);
				if (off < GATE + 1.5 && off > GATE + 0.5 && d > 1.4) {
					canvas.set(x, level + 4, z, Style.LAMP);
					canvas.set(x, level + 5, z, stone.at(x, level + 5, z));
				}
			}
		}
		for (int gate : gates) {
			// Outside of it, for those who come to visit.
			canvas.places.put("gate_" + canvas.places.size(), new BlockPos((int) Math.round(a[0] + ex * gate + ez * out * 6), ground[gate] + 1, (int) Math.round(a[1] + ez * gate - ex * out * 6)));
			for (int end = -1; end <= 1; end += 2) {
				double t = gate + end * 6;
				tower((int) Math.round(a[0] + ex * t), (int) Math.round(a[1] + ez * t), false);
			}
		}
		int more = (int) (length / TOWERS);
		for (int i = 1; i <= more; i++) {
			double t = length * i / (more + 1);
			if (gates.stream().noneMatch(gate -> Math.abs(gate - t) < 14)) {
				tower((int) Math.round(a[0] + ex * t), (int) Math.round(a[1] + ez * t), false);
			}
		}
	}

	/** @param d blocks to the outside @param gate the level of the way through, or the smallest number there is */
	private void column(int x, int z, double d, int s, int top, Direction outside, int gate) {
		int g = land.applyAsInt(x, z);
		boolean open = gate != Integer.MIN_VALUE;
		boolean wood = city == City.THORNWALL;
		if (open && Math.abs(d) <= 2.5) {
			canvas.set(x, gate, z, Blocks.DIRT_PATH);
			for (int y = gate - 1; y > g; y--) {
				canvas.set(x, y, z, Blocks.DIRT);
			}
			canvas.box(x, gate + 1, z, x, gate + 4, z, Blocks.AIR);
		}
		int foot = open ? gate + 5 : Math.min(g - 1, top);
		if (d > 0.5 && d <= 1.5) {
			// The outer skin.
			for (int y = foot; y <= top; y++) {
				canvas.set(x, y, z, wood && y > g + 1 ? Blocks.SPRUCE_LOG.defaultBlockState() : city == City.BELLMERE && y == top - 1 ? Blocks.BRICKS.defaultBlockState() : stone.at(x, y, z));
			}
			if (wood) {
				if (s % 2 == 0) {
					canvas.set(x, top + 1, z, Blocks.SPRUCE_LOG);
					canvas.set(x, top + 2, z, Blocks.SPRUCE_FENCE);
				} else {
					canvas.set(x, top + 1, z, Blocks.SPRUCE_FENCE);
				}
			} else {
				canvas.set(x, top + 1, z, stone.at(x, top + 1, z));
				if (s % 4 < 2) {
					canvas.set(x, top + 2, z, slab);
				}
			}
		} else if (d > -1.5 && d <= 0.5) {
			// The walkway behind it.
			for (int y = foot; y <= top - 1; y++) {
				canvas.set(x, y, z, wood ? y == top - 1 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : y > g + 1 && !open ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y) : stone.at(x, y, z)
						: stone.at(x, y, z));
			}
		} else if (d > 1.5 && !open) {
			// A broad foot, and pillars.
			boolean pillar = s % 10 < 2;
			for (int y = foot; y <= (pillar ? top - 2 : g + 1); y++) {
				canvas.set(x, y, z, wood && y > g + 1 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : stone.at(x, y, z));
			}
			canvas.set(x, pillar ? top - 1 : g + 2, z, stairs(stair, outside.getOpposite()));
			if (!pillar && !wood) {
				canvas.set(x, top, z, hung(stair, outside.getOpposite()));
			}
			if (s % 20 == 5 && top - g > 4) {
				canvas.set(x, top - 1, z, VillagePlans.banner(city).defaultBlockState().setValue(net.minecraft.world.level.block.WallBannerBlock.FACING, outside));
			}
		}
	}

	/** Square, with a roof and a ladder inside. */
	private void tower(int cx, int cz, boolean large) {
		boolean wood = city == City.THORNWALL;
		int r = 2;
		int high = Integer.MIN_VALUE;
		for (int dx = -r - 1; dx <= r + 1; dx++) {
			for (int dz = -r - 1; dz <= r + 1; dz++) {
				high = Math.max(high, land.applyAsInt(cx + dx, cz + dz));
			}
		}
		int top = high + HIGH + (large ? 4 : 3);
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				int x = cx + dx;
				int z = cz + dz;
				int g = land.applyAsInt(x, z);
				boolean edge = Math.abs(dx) == r || Math.abs(dz) == r;
				boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
				for (int y = g - 1; y <= top; y++) {
					BlockState state;
					if (y == top) {
						state = wood ? Blocks.SPRUCE_PLANKS.defaultBlockState() : stone.at(x, y, z);
					} else if (!edge && y > high) {
						state = Blocks.AIR.defaultBlockState();
					} else if (wood && y > high + 1) {
						state = corner ? Blocks.SPRUCE_LOG.defaultBlockState() : y > high + 4 ? Blocks.AIR.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState();
					} else {
						state = corner && !wood ? Blocks.POLISHED_ANDESITE.defaultBlockState() : stone.at(x, y, z);
					}
					canvas.set(x, y, z, state);
				}
				if (edge) {
					canvas.set(x, top + 1, z, corner ? style.frame().defaultBlockState() : wood ? Blocks.SPRUCE_FENCE.defaultBlockState() : Math.abs(dx + dz) % 2 == 1 ? Blocks.AIR.defaultBlockState() : stone.at(x, top + 1, z));
					for (int y = top + 2; y <= top + 4; y++) {
						canvas.set(x, y, z, corner ? style.frame().defaultBlockState() : Blocks.AIR.defaultBlockState());
					}
				} else {
					canvas.box(x, top + 1, z, x, top + 4, z, Blocks.AIR);
				}
			}
		}
		// The crown stands out by one block.
		for (int i = -r - 1; i <= r + 1; i++) {
			for (int e = -1; e <= 1; e += 2) {
				canvas.set(cx + i, top, cz + e * (r + 1), hung(wood ? Blocks.SPRUCE_STAIRS : stair, e > 0 ? Direction.NORTH : Direction.SOUTH));
				canvas.set(cx + e * (r + 1), top, cz + i, hung(wood ? Blocks.SPRUCE_STAIRS : stair, e > 0 ? Direction.WEST : Direction.EAST));
			}
		}
		// A door on each side at the height of the ground, and one to the walkway where there is one.
		for (Direction way : Direction.Plane.HORIZONTAL) {
			int x = cx + way.getStepX() * r;
			int z = cz + way.getStepZ() * r;
			if (x * way.getStepX() + z * way.getStepZ() < 0 && land.applyAsInt(x + way.getStepX(), z + way.getStepZ()) >= high - 1) {
				canvas.box(x, high + 1, z, x, high + 2, z, Blocks.AIR);
				break;
			}
		}
		for (int y = high + 1; y <= top; y++) {
			canvas.set(cx, y, cz, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH));
			canvas.set(cx, y, cz - 1, wood ? Blocks.SPRUCE_LOG.defaultBlockState() : stone.at(cx, y, cz - 1));
		}
		Style.Roof roof = style.roofs().getFirst();
		masonry.cone(cx, cz, r + 1, top + 5, false, large ? 1.7 : 1.3, roof);
		canvas.set(cx, top + 4, cz + 1, Style.LAMP);
		canvas.set(cx, top + 5, cz + 1, roof.full());
		if (large) {
			int tip = top + 5 + (int) Math.ceil((r + 2) * 1.7);
			masonry.flag(cx, tip, cz, 4, city == City.CAIRNHOLD ? Blocks.BLUE_WOOL : city == City.THORNWALL ? Blocks.RED_WOOL : Blocks.GREEN_WOOL, style.wood().fence);
		}
	}

	/** A hull without dents around points, thinned out so that its sides are not too short. */
	public static List<int[]> hull(List<int[]> points) {
		List<int[]> sorted = new ArrayList<>(points);
		sorted.sort((a, b) -> a[0] != b[0] ? Integer.compare(a[0], b[0]) : Integer.compare(a[1], b[1]));
		List<int[]> hull = new ArrayList<>();
		for (int pass = 0; pass < 2; pass++) {
			int start = hull.size();
			for (int[] point : sorted) {
				while (hull.size() >= start + 2 && cross(hull.get(hull.size() - 2), hull.getLast(), point) <= 0) {
					hull.removeLast();
				}
				hull.add(point);
			}
			hull.removeLast();
			sorted = sorted.reversed();
		}
		// Two corners close together become one, a little further out.
		for (int i = 0; i < hull.size() && hull.size() > 4;) {
			int[] a = hull.get(i);
			int[] b = hull.get((i + 1) % hull.size());
			if (Math.hypot(a[0] - b[0], a[1] - b[1]) < 16) {
				double x = (a[0] + b[0]) / 2.0;
				double z = (a[1] + b[1]) / 2.0;
				double far = Math.hypot(x, z);
				double scale = far < 1 ? 1 : (far + 3) / far;
				hull.set(i, new int[] {(int) Math.round(x * scale), (int) Math.round(z * scale)});
				hull.remove((i + 1) % hull.size());
			} else {
				i++;
			}
		}
		return hull;
	}

	private static long cross(int[] o, int[] a, int[] b) {
		return (long) (a[0] - o[0]) * (b[1] - o[1]) - (long) (a[1] - o[1]) * (b[0] - o[0]);
	}
}
