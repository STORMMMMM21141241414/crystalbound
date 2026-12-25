package io.github.crystalbound.worldgen.arena;

import io.github.crystalbound.worldgen.RareBiome.Arena;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The same in every arena, because the bosses rely on it: altar, flat fighting ground, eight pillars and the moat. */
final class ArenaFloor {
	/** Radius of the open fighting ground. */
	static final double GROUND = 46.5;
	static final double MOAT = 50.5;
	/** Half the width of the four bridges. */
	static final int GATE = 4;

	private final Canvas canvas;
	private final ArenaSite site;
	private final Arena arena;
	private int dx;
	private int dz;
	private double radius;
	private double angle;

	ArenaFloor(Canvas canvas, ArenaSite site) {
		this.canvas = canvas;
		this.site = site;
		this.arena = site.biome().arena;
	}

	void column(int dx, int dz) {
		this.dx = dx;
		this.dz = dz;
		radius = Math.sqrt(dx * dx + dz * dz);
		angle = Math.atan2(dz, dx);
		if (radius <= GROUND) {
			ground();
		} else {
			moat();
		}
	}

	private void set(int height, BlockState state) {
		canvas.set(dx, height, dz, state);
	}

	private void set(int height, Block block) {
		set(height, block.defaultBlockState());
	}

	private BlockState pick(List<Block> blocks, int height) {
		int n = Shapes.hash(site.x() + dx, height, site.z() + dz) % 10;
		return blocks.get(n < 6 ? 0 : n < 8 ? 1 : 2).defaultBlockState();
	}

	/** One of {@code count} things on a circle: its number, and how far away along the circle it is. */
	private record Spot(int index, double across) {
		static Spot nearest(double angle, double radius, int count, double offset) {
			double turn = angle / (Math.PI * 2) * count - offset;
			double index = Math.rint(turn);
			return new Spot(Math.floorMod((int) index, count), (turn - index) / count * Math.PI * 2 * radius);
		}
	}

	private void ground() {
		Spot ray = Spot.nearest(angle, radius, 8, 0);
		boolean ringLine = Math.abs(radius - 16) < 0.6 || Math.abs(radius - 31) < 0.6 || Math.abs(radius - 45) < 1;
		boolean rayLine = radius > 16 && Math.abs(ray.across) < 0.8;
		set(0, ringLine || rayLine ? arena.accent().defaultBlockState() : pick(arena.floor(), 0));
		for (int ring : new int[] {16, 31}) {
			if (Math.abs(radius - ring) < 0.8 && Math.abs(Spot.nearest(angle, radius, 16, 0.5).across) < 0.8) {
				set(0, arena.light());
			}
		}
		// Three steps up to the altar.
		int height = radius < 3.5 ? 3 : radius < 6 ? 2 : radius < 8.5 ? 1 : 0;
		for (int h = 1; h <= height; h++) {
			set(h, h == height ? arena.accent().defaultBlockState() : pick(arena.wall(), h));
		}
		if (dx == 0 && dz == 0) {
			set(4, arena.trim());
		} else if (Math.abs(dx) == 5 && Math.abs(dz) == 5) {
			for (int h = 1; h <= 5; h++) {
				set(h, pick(arena.wall(), h));
			}
			set(6, arena.light());
		}
		// Pillars to take cover behind.
		double px = 37;
		Spot pillar = Spot.nearest(angle, radius, 8, 0.5);
		if (Math.hypot(radius - px, pillar.across) < 2.6) {
			int top = 8 + Shapes.hash(pillar.index, 1, site.x()) % 6;
			for (int h = 1; h <= top; h++) {
				set(h, h == 1 || h == top ? arena.trim() : arena.crown());
			}
			if (Math.hypot(radius - px, pillar.across) < 1) {
				set(top + 1, arena.light());
			}
		}
	}

	private void moat() {
		int gate = Math.min(Math.abs(dx), Math.abs(dz));
		if (gate <= GATE) {
			set(0, gate == GATE ? arena.trim().defaultBlockState() : pick(arena.floor(), 0));
			return;
		}
		set(0, Blocks.AIR);
		if (arena.moat() == null || arena.moat() == Blocks.POWDER_SNOW) {
			set(-1, arena.moat() == null ? arena.accent() : arena.moat());
			set(-2, arena.wall().getFirst());
		} else {
			set(-1, arena.moat());
			set(-2, arena.moat());
			set(-3, arena.wall().getFirst());
		}
	}
}
