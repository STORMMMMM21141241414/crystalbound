package io.github.crystalbound.worldgen.arena;

import java.util.function.DoubleUnaryOperator;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Numbers and forms for the arenas. Everything depends on the place alone, so neighbouring chunks always fit together. */
public final class Shapes {
	private Shapes() {
	}

	/** A point or a direction. */
	public record Vec(double x, double y, double z) {
		public static Vec polar(double radius, double angle, double y) {
			return new Vec(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
		}

		public Vec add(double dx, double dy, double dz) {
			return new Vec(x + dx, y + dy, z + dz);
		}
	}

	/** The block at a place, or null to leave what is there. */
	@FunctionalInterface
	public interface Paint {
		BlockState at(int x, int y, int z);
	}

	/** Like {@link Paint}, but in the directions of a {@link Frame}. */
	@FunctionalInterface
	public interface Fill {
		BlockState at(double u, double v, double w);
	}

	@FunctionalInterface
	public interface Curve {
		Vec at(double t);
	}

	/** A turned coordinate system: u forwards, v up and w to the right. */
	public record Frame(double x, double y, double z, double[] m) {
		public static Frame at(Vec origin, double yaw) {
			double cos = Math.cos(yaw);
			double sin = Math.sin(yaw);
			return new Frame(origin.x, origin.y, origin.z, new double[] {cos, 0, sin, 0, 1, 0, -sin, 0, cos});
		}

		/** Looks away from the middle of the arena. */
		public static Frame out(double radius, double angle, double y) {
			return at(Vec.polar(radius, angle, y), angle);
		}

		/** Lifts the front. */
		public Frame pitch(double angle) {
			return turn(0, 3, angle);
		}

		/** Leans to the right. */
		public Frame roll(double angle) {
			return turn(3, 6, angle);
		}

		private Frame turn(int first, int second, double angle) {
			double[] turned = m.clone();
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			for (int i = 0; i < 3; i++) {
				turned[first + i] = m[first + i] * cos + m[second + i] * sin;
				turned[second + i] = m[second + i] * cos - m[first + i] * sin;
			}
			return new Frame(x, y, z, turned);
		}

		public Vec point(double u, double v, double w) {
			return new Vec(x + u * m[0] + v * m[3] + w * m[6], y + u * m[1] + v * m[4] + w * m[7], z + u * m[2] + v * m[5] + w * m[8]);
		}

		public Frame move(double u, double v, double w) {
			Vec p = point(u, v, w);
			return new Frame(p.x, p.y, p.z, m);
		}
	}

	public static int hash(int x, int y, int z) {
		int h = x * 73428767 ^ y * 91227153 ^ z * 43828971;
		h = (h ^ h >>> 15) * 1274126177;
		return (h ^ h >>> 16) & 0x7FFFFFFF;
	}

	/** Between 0 and 1. */
	public static double chance(int x, int y, int z) {
		return (hash(x, y, z) & 0xFFFF) / 65536.0;
	}

	public static double mix(double a, double b, double t) {
		return a + (b - a) * t;
	}

	public static double smooth(double t) {
		double c = Math.clamp(t, 0, 1);
		return c * c * (3 - 2 * c);
	}

	/** Soft hills between 0 and 1, about one block wide: scale the coordinates to make them wider. */
	public static double noise(double x, double y, double z) {
		int ix = (int) Math.floor(x);
		int iy = (int) Math.floor(y);
		int iz = (int) Math.floor(z);
		double fx = smooth(x - ix);
		double fy = smooth(y - iy);
		double fz = smooth(z - iz);
		double low = mix(mix(chance(ix, iy, iz), chance(ix + 1, iy, iz), fx), mix(chance(ix, iy, iz + 1), chance(ix + 1, iy, iz + 1), fx), fz);
		double high = mix(mix(chance(ix, iy + 1, iz), chance(ix + 1, iy + 1, iz), fx), mix(chance(ix, iy + 1, iz + 1), chance(ix + 1, iy + 1, iz + 1), fx), fz);
		return mix(low, high, fy);
	}

	/** The shortest way between two angles, always between -PI and PI. */
	public static double turn(double from, double to) {
		return Math.IEEEremainder(to - from, Math.PI * 2);
	}

	/** Mostly the first block, sometimes one of the others. */
	public static Paint blend(Block... blocks) {
		BlockState[] states = states(blocks);
		return (x, y, z) -> {
			int n = hash(x, y, z) % 10;
			return states[n < 6 || states.length == 1 ? 0 : n < 8 || states.length == 2 ? 1 : 2 + n % (states.length - 2)];
		};
	}

	/** Large stains instead of single blocks. */
	public static Paint stains(double size, Block... blocks) {
		BlockState[] states = states(blocks);
		return (x, y, z) -> {
			double n = noise(x / size, y / size, z / size) * 0.85 + chance(x, y, z) * 0.15;
			return states[(int) Math.clamp((n - 0.2) / 0.6 * states.length, 0, states.length - 1)];
		};
	}

	/** Now and then a block of {@code rare}, on average one of {@code every}. */
	public static Paint speck(Paint paint, Block rare, int every) {
		BlockState state = rare.defaultBlockState();
		return (x, y, z) -> hash(x, y, z) % every == 0 ? state : paint.at(x, y, z);
	}

	/** Layers of rock that wave a little, from the bottom to the top and again. */
	public static Paint layers(int thick, Block... blocks) {
		BlockState[] states = states(blocks);
		return (x, y, z) -> states[Math.floorMod((int) Math.floor((y + noise(x / 17.0, 3, z / 17.0) * 5 + chance(x, y, z) * 0.7) / thick), states.length)];
	}

	public static BlockState[] states(Block... blocks) {
		BlockState[] states = new BlockState[blocks.length];
		for (int i = 0; i < blocks.length; i++) {
			states[i] = blocks[i].defaultBlockState();
		}
		return states;
	}

	/** From {@code a} to {@code b}, pulled towards {@code c}. */
	public static Curve bend(Vec a, Vec c, Vec b) {
		return t -> {
			double p = (1 - t) * (1 - t);
			double q = 2 * t * (1 - t);
			double r = t * t;
			return new Vec(p * a.x + q * c.x + r * b.x, p * a.y + q * c.y + r * b.y, p * a.z + q * c.z + r * b.z);
		};
	}

	public static DoubleUnaryOperator taper(double from, double to) {
		return t -> mix(from, to, t);
	}

}
