package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Orrevane's sea of stars: a star with sixteen points shines in the mirror, and what is left of its brothers burns around it. */
public final class StarArena extends SeaArena {
	private static final Paint GOLD = Shapes.blend(Blocks.BAMBOO_MOSAIC);
	private static final Paint FIRE = Shapes.blend(Blocks.SHROOMLIGHT, Blocks.OCHRE_FROGLIGHT, Blocks.SHROOMLIGHT, Blocks.OCHRE_FROGLIGHT);
	private static final Paint CRUST = Shapes.blend(Blocks.BLACKSTONE, Blocks.BASALT, Blocks.POLISHED_BLACKSTONE, Blocks.BLACKSTONE);
	private static final int WRECKS = 7;
	private static final int COMETS = 9;

	public StarArena() {
		super(Blocks.SHROOMLIGHT, GOLD);
	}

	@Override
	public void build(Land land) {
		super.build(land);
		ring(WRECKS, 71, -Math.PI / 2, (i, at) -> wreck(land, at.add(0, -6 + Shapes.hash(i, 1, 111) % 34, 0), i == 0 ? 12 : 6 + Shapes.hash(i, 2, 111) % 4, i));
		for (int i = 0; i < COMETS; i++) {
			comet(land, i);
		}
	}

	/** Eight long and eight short points around a burning middle. */
	@Override
	protected BlockState sign(int x, int z, double radius, double angle) {
		if (radius < 3.4) {
			return FIRE.at(x, 0, z);
		}
		double sector = Math.PI / 8;
		long point = Math.round(angle / sector);
		double off = Math.abs(angle - point * sector) * radius;
		double far = Math.floorMod(point, 2) != 0 ? 17 : Math.floorMod(point, 4) == 0 ? 36 : 27;
		double wide = 3.4 * (1 - radius / far);
		if (radius < far && off < wide) {
			return off > wide - 0.9 ? GOLD.at(x, 0, z) : CRUST.at(x, 0, z);
		}
		return null;
	}

	/** A star whose crust has burst. Its fire is still inside. */
	private static void wreck(Land land, Vec at, int size, int seed) {
		Vec open = Vec.polar(1, Math.atan2(-at.z(), -at.x()), 0);
		for (int x = -size; x <= size; x++) {
			for (int y = -size; y <= size; y++) {
				for (int z = -size; z <= size; z++) {
					double radius = Math.sqrt(x * x + y * y + z * z);
					double rough = Shapes.noise((x + seed * 40) / 3.0, y / 3.0, z / 3.0);
					int px = (int) at.x() + x;
					int py = (int) at.y() + y;
					int pz = (int) at.z() + z;
					if (radius < size * 0.6) {
						land.set(px, py, pz, FIRE.at(px, py, pz));
					} else if (radius < size && radius > size * 0.76 && rough < 0.6 && (x * open.x() + z * open.z()) / size < 0.55) {
						land.set(px, py, pz, CRUST.at(px, py, pz));
					}
				}
			}
		}
	}

	/** Hangs still in the middle of its fall, with a tail behind it. */
	private static void comet(Land land, int i) {
		Vec head = Vec.polar(60 + Shapes.chance(i, 1, 112) * 20, i * 2.399963 + 0.4, 18 + Shapes.chance(i, 2, 112) * 30);
		double turn = Shapes.chance(i, 3, 112) * Math.PI * 2;
		double length = 10 + Shapes.chance(i, 4, 112) * 10;
		Vec tail = head.add(Math.cos(turn) * length, length * 0.8, Math.sin(turn) * length);
		land.tube(Shapes.bend(head, head.add(Math.cos(turn) * length * 0.5, length * 0.3, Math.sin(turn) * length * 0.5), tail), t -> 1.9 * (1 - t) + 0.3, 40, Shapes.blend(Blocks.ORANGE_CONCRETE, Blocks.SHROOMLIGHT, Blocks.YELLOW_CONCRETE, Blocks.SHROOMLIGHT));
		land.blob(head, 2.8, 2.6, 2.8, 0.2, CRUST);
	}
}
