package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Vhoor's sea of stars: a city of pillars in which nobody has ever said a word. Pale hands reach out of the dark between them. */
public final class SilenceArena extends SeaArena {
	private static final Paint PALE = Shapes.blend(Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.TUFF_BRICKS, Blocks.POLISHED_ANDESITE);
	private static final Paint DARK = Shapes.blend(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.CRACKED_DEEPSLATE_BRICKS);
	private static final Paint BONE = Shapes.blend(Blocks.LIGHT_GRAY_CONCRETE, Blocks.POLISHED_ANDESITE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.SMOOTH_STONE);
	private static final int ARMS = 12;
	private static final int TOWERS = 96;
	private static final int HANDS = 6;

	public SilenceArena() {
		super(Blocks.PEARLESCENT_FROGLIGHT, PALE);
	}

	@Override
	public void build(Land land) {
		super.build(land);
		for (int i = 0; i < TOWERS; i++) {
			tower(land, i);
		}
		ring(HANDS, 54, -Math.PI / 2 + Math.PI / HANDS, (i, at) -> hand(land, i, at));
	}

	/** Twelve arms run out from the middle, each with a hand at its end. */
	@Override
	protected BlockState sign(int x, int z, double radius, double angle) {
		if (radius < 5) {
			return radius < 1.4 ? Blocks.SCULK.defaultBlockState() : radius > 3.8 ? PALE.at(x, 0, z) : DARK.at(x, 0, z);
		}
		double sector = Math.PI * 2 / ARMS;
		long arm = Math.round(angle / sector);
		double off = (angle - arm * sector) * radius;
		double far = Math.floorMod(arm, 2) == 0 ? 36 : 28;
		if (radius < far) {
			// The elbow is a little wider.
			return Math.abs(off) < (Math.abs(radius - far * 0.55) < 1.4 ? 1.5 : 0.6) ? PALE.at(x, 0, z) : null;
		}
		if (radius < far + 3) {
			return Math.abs(off) < 2 ? PALE.at(x, 0, z) : null;
		}
		return radius < far + 7 && Math.abs(off) < 3 && Math.floorMod(Math.round(off), 2) == 0 ? PALE.at(x, 0, z) : null;
	}

	/** Narrow towers of different heights, with a lonely light here and there. */
	private static void tower(Land land, int i) {
		double angle = i * 2.399963;
		double far = 60 + Shapes.chance(i, 1, 101) * 24;
		int x = (int) Math.round(Math.cos(angle) * far);
		int z = (int) Math.round(Math.sin(angle) * far);
		int half = 1 + Shapes.hash(i, 2, 101) % 2;
		int high = 4 + (int) (Math.pow(Shapes.chance(i, 3, 101), 1.6) * 34);
		int deep = -12 - Shapes.hash(i, 4, 101) % 30;
		for (int y = deep; y <= high; y++) {
			// Thinner towards both ends.
			int now = y > high - 3 || y < deep + 5 ? Math.max(0, half - 1) : half;
			for (int dx = -now; dx <= now; dx++) {
				for (int dz = -now; dz <= now; dz++) {
					boolean light = (Math.abs(dx) == now || Math.abs(dz) == now) && Shapes.hash(x + dx, y, z + dz) % 97 == 0;
					Block pearl = Blocks.PEARLESCENT_FROGLIGHT;
					land.set(x + dx, y, z + dz, light ? pearl.defaultBlockState() : DARK.at(x + dx, y, z + dz));
				}
			}
		}
	}

	/** An arm that comes up from below and holds its hand over the edge. */
	private static void hand(Land land, int i, Vec at) {
		double angle = Math.atan2(at.z(), at.x());
		double high = 15 + i % 3 * 5;
		Vec elbow = at.add(Math.cos(angle) * 8, high * 0.5, Math.sin(angle) * 8);
		Vec wrist = at.add(Math.cos(angle) * 1, high, Math.sin(angle) * 1);
		Vec foot = at.add(Math.cos(angle) * 4, -30, Math.sin(angle) * 4);
		land.tube(Shapes.bend(foot, foot.add(0, 15, 0), elbow), t -> 1.8, 50, BONE);
		land.blob(elbow, 2.6, 2.6, 2.6, 0.1, BONE);
		land.tube(Shapes.bend(elbow, elbow.add(0, 4, 0), wrist), t -> 1.5, 22, BONE);
		land.blob(wrist, 2.8, 1.6, 2.8, 0.1, BONE);
		for (int k = 0; k < 4; k++) {
			double turn = angle + Math.PI + (k - 1.5) * 0.42;
			Vec knuckle = wrist.add(Math.cos(turn) * 5, 2, Math.sin(turn) * 5);
			Vec tip = wrist.add(Math.cos(turn) * 8, -3.5, Math.sin(turn) * 8);
			land.tube(Shapes.bend(wrist, knuckle, tip), t -> 0.9 - t * 0.35, 18, BONE);
		}
	}
}
