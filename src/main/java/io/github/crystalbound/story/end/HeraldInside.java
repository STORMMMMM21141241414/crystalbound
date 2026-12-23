package io.github.crystalbound.story.end;

import io.github.crystalbound.worldgen.arena.Shapes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What the Herald makes of the island: his shadow on the ground, and later the inside of himself with ribs, teeth and strands of flesh.
 * Everything is only put where there was air and can be taken away again, also after a restart. All places are relative to the middle of the fight.
 */
public final class HeraldInside {
	/** The strands that hold him. */
	public static final int STRANDS = 6;
	/** Where they come out of the ground, and how high he hangs. */
	public static final double ROOTS = 13;
	public static final double HIGH = 11;
	/** Free space at the beginning and at the end. */
	public static final int WIDE = 33;
	public static final int NARROW = 19;
	/** The gums end here. */
	private static final int END = 37;
	private static final int GUMS = 9;
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private static final BlockState[] BONE = {Blocks.BONE_BLOCK.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.BONE_BLOCK.defaultBlockState(), Blocks.CUT_SANDSTONE.defaultBlockState()};
	private static final BlockState[] FLESH = {Blocks.NETHER_WART_BLOCK.defaultBlockState(), Blocks.RED_TERRACOTTA.defaultBlockState(), Blocks.CRIMSON_HYPHAE.defaultBlockState(), Blocks.NETHER_WART_BLOCK.defaultBlockState()};
	private static final BlockState[] STRAND = {Blocks.NETHER_WART_BLOCK.defaultBlockState(), Blocks.RED_CONCRETE.defaultBlockState(), Blocks.PINK_TERRACOTTA.defaultBlockState(), Blocks.RED_TERRACOTTA.defaultBlockState()};
	private static final BlockState TOOTH = Blocks.SMOOTH_QUARTZ.defaultBlockState();

	private static Map<BlockPos, BlockState> ribs;
	private static List<Map<BlockPos, BlockState>> strands;
	/** What of the ground lies in the shadow. */
	private static final boolean[] DARK = new boolean[(HeraldStage.RADIUS * 2 + 1) * (HeraldStage.RADIUS * 2 + 1)];

	private HeraldInside() {
	}

	// ---- his shadow on the ground ----
	/** Whether this fight takes place on the stage. Old islands of the dragon have none, and their ground stays as it is. */
	public static boolean staged(ServerLevel end, Vec3 middle) {
		return end.dimension() == net.minecraft.world.level.Level.END && Math.hypot(middle.x, middle.z) < 2 && (int) middle.y == HeraldStage.floor() + 1;
	}

	/** The outline of a giant with a crown and too many arms, seen from above. {@code turn} in radians is where its head points. */
	public static boolean inShadow(double x, double z, double turn) {
		if (Math.hypot(x, z) > HeraldStage.RADIUS - 1.5) {
			return false;
		}
		double u = x * Math.cos(turn) + z * Math.sin(turn);
		double v = Math.abs(z * Math.cos(turn) - x * Math.sin(turn));
		if (u < 13 && v < (u < -12 ? 2.6 : 4.2) || Math.hypot(u - 16, v) < 4.2) {
			return true;
		}
		for (int i = 0; i < 3; i++) {
			// Half of its crown.
			if (near(u, v, 18, i * 1.6, 0.35 * i, 11 - i * 2, 0.9)) {
				return true;
			}
		}
		for (int i = 0; i < 4; i++) {
			double angle = 0.75 + i * 0.55;
			double length = 22 - i * 1.5;
			if (near(u, v, 8 - i * 6, 3, angle, length, 1.4) || Math.hypot(u - (8 - i * 6) - Math.cos(angle) * length, v - 3 - Math.sin(angle) * length) < 2.7) {
				return true;
			}
		}
		return false;
	}

	private static boolean near(double u, double v, double fromU, double fromV, double angle, double length, double wide) {
		double du = u - fromU;
		double dv = v - fromV;
		double along = Math.clamp(du * Math.cos(angle) + dv * Math.sin(angle), 0, length);
		return Math.hypot(du - Math.cos(angle) * along, dv - Math.sin(angle) * along) < wide;
	}

	/** Moves the shadow. Only what changes is touched. */
	public static void cast(ServerLevel end, double turn) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int radius = HeraldStage.RADIUS;
		int n = 0;
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++, n++) {
				boolean dark = inShadow(x, z, turn);
				if (dark != DARK[n]) {
					DARK[n] = dark;
					end.setBlock(pos.set(x, HeraldStage.floor(), z), dark ? Blocks.BLACK_CONCRETE.defaultBlockState() : HeraldStage.tile(x, z), FLAGS);
				}
			}
		}
	}

	/** The bright floor again, or one with patches of flesh. */
	private static void floor(ServerLevel end, boolean flesh) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int radius = HeraldStage.RADIUS;
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				if (Math.hypot(x, z) <= radius) {
					boolean patch = flesh && Shapes.noise(x / 5.0, 21, z / 5.0) + Math.max(0, Math.hypot(x, z) - 20) * 0.02 > 0.6;
					set(end, pos.set(x, HeraldStage.floor(), z), patch ? pick(FLESH, x, 0, z) : HeraldStage.tile(x, z));
				}
			}
		}
		java.util.Arrays.fill(DARK, false);
	}

	// ---- inside him ----
	/** Ribs instead of a sky, teeth at the horizon, and the strands. */
	public static void build(ServerLevel end, Vec3 middle) {
		if (staged(end, middle)) {
			floor(end, true);
		}
		BlockPos home = BlockPos.containing(middle);
		place(end, home, ribs());
		walls(end, middle, WIDE);
		strands().forEach(strand -> place(end, home, strand));
	}

	private static void place(ServerLevel end, BlockPos home, Map<BlockPos, BlockState> blocks) {
		blocks.forEach((pos, state) -> {
			BlockPos at = home.offset(pos);
			// Never where somebody stands.
			if (end.getBlockState(at).isAir() && end.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, new AABB(at).inflate(0.1)).isEmpty()) {
				end.setBlock(at, state, FLAGS);
			}
		});
	}

	private static void take(ServerLevel end, BlockPos home, Map<BlockPos, BlockState> blocks) {
		blocks.forEach((pos, state) -> {
			BlockPos at = home.offset(pos);
			if (end.getBlockState(at) == state) {
				end.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS);
			}
		});
	}

	/** Teeth and gums around a free space of this radius. */
	public static void walls(ServerLevel end, Vec3 middle, int radius) {
		BlockPos home = BlockPos.containing(middle);
		for (int x = -END; x <= END; x++) {
			for (int z = -END; z <= END; z++) {
				double far = Math.hypot(x, z);
				if (far < radius || far >= END) {
					continue;
				}
				for (int y = 0; y <= GUMS; y++) {
					BlockPos at = home.offset(x, y, z);
					BlockState state = end.getBlockState(at);
					BlockState wanted = wall(x, y, z, far, radius);
					if (state != wanted && (state.isAir() || ours(state))) {
						end.setBlock(at, wanted, FLAGS);
					}
				}
			}
		}
	}

	private static BlockState wall(int x, int y, int z, double far, int radius) {
		double inner = far - radius;
		if (inner < 2) {
			// A row of teeth, each about four blocks wide, that lean out of the gums.
			double around = Math.atan2(z, x) * (radius + 1) / 4.2;
			double side = Math.abs(around - Math.rint(around)) * 2;
			int high = (int) Math.round((1 - side) * 7 + Shapes.hash((int) Math.rint(around), 5, 9) % 3 - 1);
			return y < 1 ? pick(FLESH, x, y, z) : y <= high ? TOOTH : Blocks.AIR.defaultBlockState();
		}
		double high = 2 + inner * 0.7 + Shapes.noise(x / 4.0, 5, z / 4.0) * 4;
		return y < Math.min(high, GUMS) ? pick(FLESH, x, y, z) : Blocks.AIR.defaultBlockState();
	}

	private static boolean ours(BlockState state) {
		if (state == TOOTH) {
			return true;
		}
		for (BlockState flesh : FLESH) {
			if (state == flesh) {
				return true;
			}
		}
		return false;
	}

	private static Map<BlockPos, BlockState> ribs() {
		if (ribs == null) {
			Map<BlockPos, BlockState> all = new HashMap<>();
			for (int i = -4; i <= 4; i++) {
				double z = i * 9;
				double wide = Math.sqrt(47 * 47 - z * z * 0.6);
				for (int side = -1; side <= 1; side += 2) {
					for (double t = 0; t <= 1; t += 0.012) {
						// From the ground up to the spine, thinner towards the ground.
						double angle = -0.08 + t * (Math.PI / 2 + 0.04);
						ball(all, new Vec3(side * wide * Math.cos(angle), wide * 0.92 * Math.sin(angle), z + Math.sin(t * 3) * 3), 0.9 + t * 1.1, BONE);
					}
				}
				// The spine, with a thorn on each of its pieces.
				ball(all, new Vec3(0, wide * 0.92 + 1, z), 3.4, BONE);
				for (double t = 0; t < 4; t += 0.5) {
					ball(all, new Vec3(0, wide * 0.92 - t, z + 3 + t * 0.6), 1.6 - t * 0.35, BONE);
				}
			}
			ribs = all;
		}
		return ribs;
	}

	/** First the six that can be cut, then those from above that go with the last of them. */
	private static List<Map<BlockPos, BlockState>> strands() {
		if (strands == null) {
			List<Map<BlockPos, BlockState>> all = new ArrayList<>();
			for (int i = 0; i < STRANDS + 8; i++) {
				Map<BlockPos, BlockState> strand = new HashMap<>();
				boolean low = i < STRANDS;
				Vec3 from = low ? root(i).add(0, 2, 0) : new Vec3(Math.cos(i * 0.785 + 0.3) * 24, 30 + i % 3 * 4, Math.sin(i * 0.785 + 0.3) * 24);
				Vec3 to = new Vec3(0, HIGH + (low ? 0.6 : 1.8), 0);
				Vec3 middle = from.add(to).scale(0.5).add(0, low ? -1.5 : -5, 0);
				for (double t = 0; t < 0.93; t += 0.02) {
					Vec3 at = from.scale((1 - t) * (1 - t)).add(middle.scale(2 * t * (1 - t))).add(to.scale(t * t));
					ball(strand, at, low ? 0.72 : 0.95 - t * 0.3, STRAND);
				}
				all.add(strand);
			}
			strands = all;
		}
		return strands;
	}

	/** Where a strand comes out of the ground, from the middle of the fight. */
	public static Vec3 root(int strand) {
		double angle = Math.PI * 2 * strand / STRANDS + 0.5;
		return new Vec3(Math.cos(angle) * ROOTS, 0, Math.sin(angle) * ROOTS);
	}

	public static void cut(ServerLevel end, Vec3 middle, int strand) {
		take(end, BlockPos.containing(middle), strands().get(strand));
	}

	/** The last one is cut, so none of the others holds him either. */
	public static void cutAll(ServerLevel end, Vec3 middle) {
		strands().forEach(strand -> take(end, BlockPos.containing(middle), strand));
	}

	private static void ball(Map<BlockPos, BlockState> into, Vec3 at, double radius, BlockState[] paint) {
		int r = (int) Math.ceil(radius);
		BlockPos center = BlockPos.containing(at);
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
			if (Vec3.atCenterOf(pos).distanceTo(at) <= radius + 0.2) {
				into.putIfAbsent(pos.immutable(), pick(paint, pos.getX(), pos.getY(), pos.getZ()));
			}
		}
	}

	private static BlockState pick(BlockState[] paint, int x, int y, int z) {
		return paint[Shapes.hash(x, y, z) % paint.length];
	}

	// ---- the empty island ----
	/** Takes everything away, whatever is there. */
	public static void clear(ServerLevel end, Vec3 middle) {
		if (staged(end, middle)) {
			floor(end, false);
		}
		BlockPos home = BlockPos.containing(middle);
		take(end, home, ribs());
		cutAll(end, middle);
		for (BlockPos at : BlockPos.betweenClosed(home.offset(-END, 0, -END), home.offset(END, GUMS, END))) {
			if (Math.hypot(at.getX() - home.getX(), at.getZ() - home.getZ()) >= NARROW && ours(end.getBlockState(at))) {
				end.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS);
			}
		}
	}

	private static void set(ServerLevel end, BlockPos pos, BlockState state) {
		if (end.getBlockState(pos) != state) {
			end.setBlock(pos, state, FLAGS);
		}
	}
}
