package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import io.github.crystalbound.worldgen.RareBiome;
import io.github.crystalbound.worldgen.RareBiome.Arena;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Everything of an arena from the moat outwards: ring, surroundings and roads. A chunk is built in four steps: columns of ground and stands,
 * then the big parts in the order in which they were added, then the roads through all of that, and at last small things that stand around.
 */
public abstract class Exterior {
	static final BlockState AIR = Blocks.AIR.defaultBlockState();
	/** Radius of the open fighting ground. */
	public static final double GROUND = ArenaFloor.GROUND;
	static final double MOAT = ArenaFloor.MOAT;
	static final int REACH = ArenaSite.REACH;
	/** Outside this distance the land slowly becomes the real landscape. */
	private static final double BLEND = 94;
	/** The middle always stays open to the sky. */
	private static final double SKY = 15;
	/** Half the width of a road. */
	static final int ROAD = 3;

	protected final ArenaSite site;
	protected final RareBiome biome;
	protected final Arena look;
	/** Different in every arena of a world. */
	protected final int seed;
	/** Where the ring of stands and walls ends. */
	protected final double edge;
	private final List<Part> parts = new ArrayList<>();

	@FunctionalInterface
	interface Around {
		BlockState at(double r, double a, int x, int y, int z);
	}

	private record Part(int x0, int y0, int z0, int x1, int y1, int z1, double r0, double r1, boolean careful, Paint paint) {
	}

	protected Exterior(ArenaSite site, double edge) {
		this.site = site;
		this.edge = edge;
		biome = site.biome();
		look = biome.arena;
		seed = hash(site.x(), 17, site.z());
	}

	/** Everything an arena may change. */
	public static BoundingBox box(ArenaSite site) {
		return new BoundingBox(site.x() - REACH, site.floor() + Canvas.LOWEST, site.z() - REACH, site.x() + REACH, site.floor() + Canvas.HIGHEST, site.z() + REACH);
	}

	// ---- what every arena has to say ----
	/** Height of the ring at a place, from the moat to {@link #edge}. */
	protected abstract int ring(int x, int z, double r, double a);

	/** What the ring is made of: {@code depth} is 0 at the surface. */
	protected abstract BlockState ringBlock(int x, int y, int z, int depth, double r, double a);

	/** Down to here the ring is always solid, whatever was there before. */
	protected int foot(double r, double a) {
		return 0;
	}

	/** Up to this height water stands where the ground is lower. */
	protected int pool(double r, double a) {
		return Canvas.LOWEST;
	}

	/** Height of the ground outside the ring, before it is joined to the landscape. */
	protected double land(double r, double a) {
		return 0;
	}

	/** The ground outside the ring: {@code depth} is 0 at the surface. */
	protected BlockState soil(int x, int y, int z, int depth) {
		return (depth == 0 ? biome.top : biome.under).defaultBlockState();
	}

	/** Whether a road leads through the gate in this direction: 0 is east, 1 south, 2 west, 3 north. */
	public boolean open(int gate) {
		return true;
	}

	/** How high a road is before it is joined to the landscape. */
	protected double road(double along) {
		return 0;
	}

	protected int roadWidth(double along) {
		return ROAD;
	}

	/** How much is taken away above the road, {@code across} blocks from its middle. */
	protected int headroom(double along, int across) {
		return along < edge ? 9 - Math.max(0, across - 1) : 5;
	}

	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		int n = hash(x, y, z) % 10;
		return look.floor().get(n < 6 ? 0 : n < 8 ? 1 : 2).defaultBlockState();
	}

	/** Stairs where the road climbs, or null for bare steps. */
	protected Block stairs() {
		return null;
	}

	/** A road without anything below it. */
	protected boolean bridge(double along) {
		return false;
	}

	/** Holes in the ground outside keep the water out. */
	protected boolean dry() {
		return !biome.sea;
	}

	/** Small things on the ground, after everything else. */
	protected void decorate(Canvas c, int x, int z, double r, double a) {
	}

	// ---- parts ----
	/** Whatever {@code paint} says inside a box. */
	protected final void part(double x0, double y0, double z0, double x1, double y1, double z1, Paint paint) {
		add(x0, y0, z0, x1, y1, z1, 0, REACH, false, paint);
	}

	/** Like {@link #part}, but only where there is nothing yet. */
	protected final void behind(double x0, double y0, double z0, double x1, double y1, double z1, Paint paint) {
		add(x0, y0, z0, x1, y1, z1, 0, REACH, true, paint);
	}

	/** All around the arena between two distances and two heights. */
	protected final void around(double r0, double r1, double y0, double y1, Around fill) {
		add(-r1, y0, -r1, r1, y1, r1, r0, r1, false, (x, y, z) -> fill.at(Math.sqrt(x * x + z * z), Math.atan2(z, x), x, y, z));
	}

	private void add(double x0, double y0, double z0, double x1, double y1, double z1, double r0, double r1, boolean careful, Paint paint) {
		parts.add(new Part((int) Math.floor(x0), (int) Math.max(Canvas.LOWEST, Math.floor(y0)), (int) Math.floor(z0),
				(int) Math.ceil(x1), (int) Math.min(Canvas.HIGHEST, Math.ceil(y1)), (int) Math.ceil(z1), r0, r1, careful, paint));
	}

	/** A box that is turned like {@code f}. */
	protected final void part(Frame f, double u0, double v0, double w0, double u1, double v1, double w1, Fill fill) {
		double[] low = {1e9, 1e9, 1e9};
		double[] high = {-1e9, -1e9, -1e9};
		for (int i = 0; i < 8; i++) {
			Vec p = f.point((i & 1) == 0 ? u0 : u1, (i & 2) == 0 ? v0 : v1, (i & 4) == 0 ? w0 : w1);
			double[] at = {p.x(), p.y(), p.z()};
			for (int k = 0; k < 3; k++) {
				low[k] = Math.min(low[k], at[k]);
				high[k] = Math.max(high[k], at[k]);
			}
		}
		double[] m = f.m();
		part(low[0], low[1], low[2], high[0], high[1], high[2], (x, y, z) -> {
			double dx = x - f.x();
			double dy = y - f.y();
			double dz = z - f.z();
			double u = dx * m[0] + dy * m[1] + dz * m[2];
			double v = dx * m[3] + dy * m[4] + dz * m[5];
			double w = dx * m[6] + dy * m[7] + dz * m[8];
			return u < u0 - 0.01 || u > u1 + 0.01 || v < v0 - 0.01 || v > v1 + 0.01 || w < w0 - 0.01 || w > w1 + 0.01 ? null : fill.at(u, v, w);
		});
	}

	/** The same block everywhere in a turned box. */
	protected final void box(Frame f, double u0, double v0, double w0, double u1, double v1, double w1, Block block) {
		BlockState state = block.defaultBlockState();
		part(f, u0, v0, w0, u1, v1, w1, (u, v, w) -> state);
	}

	protected final void ball(Vec at, double rx, double ry, double rz, Paint paint) {
		part(at.x() - rx, at.y() - ry, at.z() - rz, at.x() + rx, at.y() + ry, at.z() + rz, (x, y, z) -> {
			double i = (x - at.x()) / rx;
			double j = (y - at.y()) / ry;
			double k = (z - at.z()) / rz;
			return i * i + j * j + k * k <= 1 ? paint.at(x, y, z) : null;
		});
	}

	/** A round rod whose thickness changes from one end to the other. */
	protected final void rod(Vec a, double ra, Vec b, double rb, Paint paint) {
		double r = Math.max(ra, rb);
		double dx = b.x() - a.x();
		double dy = b.y() - a.y();
		double dz = b.z() - a.z();
		double length = Math.max(1e-6, dx * dx + dy * dy + dz * dz);
		part(Math.min(a.x(), b.x()) - r, Math.min(a.y(), b.y()) - r, Math.min(a.z(), b.z()) - r,
				Math.max(a.x(), b.x()) + r, Math.max(a.y(), b.y()) + r, Math.max(a.z(), b.z()) + r, (x, y, z) -> {
					double t = Math.clamp(((x - a.x()) * dx + (y - a.y()) * dy + (z - a.z()) * dz) / length, 0, 1);
					double i = x - a.x() - dx * t;
					double j = y - a.y() - dy * t;
					double k = z - a.z() - dz * t;
					double thick = mix(ra, rb, t);
					return i * i + j * j + k * k <= thick * thick ? paint.at(x, y, z) : null;
				});
	}

	/** A straight pipe with flat ends, or a rod if {@code wall} is large. */
	protected final void pipe(Vec a, double ra, Vec b, double rb, double wall, Paint paint, Paint inside) {
		double dx = b.x() - a.x();
		double dy = b.y() - a.y();
		double dz = b.z() - a.z();
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		double r = Math.max(ra, rb);
		Frame f = Frame.at(a, Math.atan2(dz, dx)).pitch(Math.asin(dy / length));
		part(f, 0, -r, -r, length, r, r, (u, v, w) -> {
			double far = Math.sqrt(v * v + w * w);
			double thick = mix(ra, rb, u / length);
			if (far > thick) {
				return null;
			}
			Vec p = f.point(u, v, w);
			Paint which = far > thick - wall ? paint : inside;
			return which == null ? null : which.at((int) Math.rint(p.x()), (int) Math.rint(p.y()), (int) Math.rint(p.z()));
		});
	}

	/** A bent rod out of {@code steps} pieces. */
	protected final void curve(Curve curve, DoubleUnaryOperator thick, int steps, Paint paint) {
		for (int i = 0; i < steps; i++) {
			double t = (double) i / steps;
			double u = (i + 1.0) / steps;
			rod(curve.at(t), thick.applyAsDouble(t), curve.at(u), thick.applyAsDouble(u), paint);
		}
	}

	/** A crystal: six smooth sides and a point at the end. */
	protected final void crystal(Vec from, Vec to, double thick, double tip, Paint paint) {
		double dx = to.x() - from.x();
		double dy = to.y() - from.y();
		double dz = to.z() - from.z();
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		Frame f = Frame.at(from, Math.atan2(dz, dx)).pitch(Math.asin(dy / length));
		part(f, 0, -thick, -thick, length, thick, thick, (u, v, w) -> {
			double size = thick * Math.min(1, (length - u) / tip) + 0.3;
			double side = Math.max(Math.abs(w), Math.abs(w) * 0.5 + Math.abs(v) * 0.866);
			Vec p = side > size ? null : f.point(u, v, w);
			return p == null ? null : paint.at((int) Math.rint(p.x()), (int) Math.rint(p.y()), (int) Math.rint(p.z()));
		});
	}

	/** Height of the ground at a place outside the ring. Only up to {@link #BLEND} it is exactly this high. */
	protected final int ground(double r, double a) {
		return (int) Math.floor(site.join(land(r, a), r, a) + 0.5);
	}

	protected int roadAt(int gate, double along) {
		return (int) Math.floor(site.join(road(along), along, gate * Math.PI / 2) + 0.5);
	}

	/** How far the ground stays as {@link #land} wants it, before it has to go down to the landscape. */
	protected final double landEnds(double a, double height) {
		return REACH - Math.abs(site.rim(a) - height);
	}

	// ---- building ----
	public final void build(WorldGenLevel level, BoundingBox box) {
		build(new Canvas(level, site, box));
	}

	/** What {@link #build} would place in a chunk that is already finished. The world stays as it is. */
	public final Map<BlockPos, BlockState> plan(WorldGenLevel level, BoundingBox box) {
		Plan plan = new Plan(level);
		Canvas canvas = new Canvas(plan.level, site, box);
		canvas.rememberGround();
		build(canvas);
		return plan.blocks;
	}

	private void build(Canvas c) {
		ArenaFloor floor = new ArenaFloor(c, site);
		for (int x = c.minX; x <= c.maxX; x++) {
			for (int z = c.minZ; z <= c.maxZ; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r <= MOAT) {
					int natural = c.ground(x, z);
					clear(c, x, z, 0, false);
					for (int y = -1; y > Math.min(natural, -5); y--) {
						c.set(x, y, z, biome.under);
					}
					floor.column(x, z);
				} else if (r <= edge) {
					ringColumn(c, x, z, r, Math.atan2(z, x));
				} else if (r <= REACH) {
					outside(c, x, z, r, Math.atan2(z, x));
				}
			}
		}
		for (Part part : parts) {
			draw(c, part);
		}
		for (int x = c.minX; x <= c.maxX; x++) {
			for (int z = c.minZ; z <= c.maxZ; z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r > MOAT && r <= REACH) {
					roads(c, x, z);
					decorate(c, x, z, r, Math.atan2(z, x));
				}
			}
		}
	}

	private static void clear(Canvas c, int x, int z, int above, boolean wet) {
		for (int y = Math.max(c.top(x, z), wet ? c.sea : above); y > above; y--) {
			c.empty(x, y, z, wet);
		}
	}

	private void ringColumn(Canvas c, int x, int z, double r, double a) {
		int height = ring(x, z, r, a);
		clear(c, x, z, height, biome.sea);
		int bottom = Math.min(Math.min(height, 0) - 4, Math.min(c.ground(x, z) + 1, foot(r, a)));
		for (int y = bottom; y <= height; y++) {
			c.set(x, y, z, ringBlock(x, y, z, height - y, r, a));
		}
		for (int y = height + 1; y <= pool(r, a); y++) {
			c.set(x, y, z, Blocks.WATER);
		}
	}

	private void outside(Canvas c, int x, int z, double r, double a) {
		int natural = c.ground(x, z);
		int height = ground(r, a);
		if (r > BLEND) {
			int free = (int) (r - BLEND);
			height = Math.clamp(natural, height - free, height + free);
		}
		// The soil of the arena ends in patches, not in a circle.
		boolean own = r < 97 + 14 * (noise(x / 6.0, 40, z / 6.0) - 0.15);
		if (height != natural || r <= BLEND) {
			// A pond that is higher than the ground around it would flow away.
			clear(c, x, z, height, !dry() || natural < c.sea && height < c.sea);
			for (int y = Math.min(natural, height - 3) + 1; y <= height; y++) {
				c.set(x, y, z, own ? soil(x, y, z, height - y) : (y == height ? biome.top : biome.under).defaultBlockState());
			}
		} else if (own) {
			c.set(x, height, z, soil(x, height, z, 0));
		}
		for (int y = height + 1; y <= pool(r, a); y++) {
			c.set(x, y, z, Blocks.WATER);
		}
	}

	private void draw(Canvas c, Part p) {
		for (int x = Math.max(c.minX, p.x0); x <= Math.min(c.maxX, p.x1); x++) {
			for (int z = Math.max(c.minZ, p.z0); z <= Math.min(c.maxZ, p.z1); z++) {
				double r = Math.sqrt(x * x + z * z);
				if (r > p.r1 || r < p.r0 || r > REACH || r <= SKY) {
					continue;
				}
				for (int y = r <= MOAT + 0.5 ? Math.max(p.y0, Canvas.AIRSPACE) : p.y0; y <= p.y1; y++) {
					BlockState state = p.paint.at(x, y, z);
					if (state == null) {
						continue;
					}
					if (p.careful) {
						BlockState there = c.get(x, y, z);
						if (!there.isAir() && there.getFluidState().isEmpty()) {
							continue;
						}
					}
					if (state == AIR) {
						c.empty(x, y, z, biome.sea);
					} else {
						c.set(x, y, z, state);
					}
				}
			}
		}
	}

	private void roads(Canvas c, int x, int z) {
		int along = Math.max(Math.abs(x), Math.abs(z));
		int across = Math.min(Math.abs(x), Math.abs(z));
		int gate = Math.abs(x) >= Math.abs(z) ? x > 0 ? 0 : 2 : z > 0 ? 1 : 3;
		int width = roadWidth(along);
		if (across > width || !open(gate)) {
			return;
		}
		int height = roadAt(gate, along);
		for (int y = height + 1; y <= height + headroom(along, across); y++) {
			c.empty(x, y, z, biome.sea);
		}
		c.set(x, height, z, roadBlock(x, height, z, along, across));
		for (int y = height - 1; !bridge(along) && y > height - 4; y--) {
			c.set(x, y, z, biome.under);
		}
		Block stairs = stairs();
		boolean down = roadAt(gate, along - 1) > height;
		if (stairs != null && (down || along < REACH && roadAt(gate, along + 1) > height)) {
			Direction out = switch (gate) {
				case 0 -> Direction.EAST;
				case 1 -> Direction.SOUTH;
				case 2 -> Direction.WEST;
				default -> Direction.NORTH;
			};
			c.set(x, height + 1, z, stairs.defaultBlockState().setValue(StairBlock.FACING, down ? out.getOpposite() : out));
		}
	}
}
