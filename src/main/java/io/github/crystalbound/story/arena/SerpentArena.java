package io.github.crystalbound.story.arena;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Vipressa's land: a sunken court in the mangroves. Snakes of stone rise at its edge and hold lights in their mouths. */
public final class SerpentArena extends StoryArena {
	private static final int SNAKES = 6;
	private static final Paint STONE = Shapes.blend(Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS);
	private static final Paint SCALES = Shapes.blend(Blocks.GREEN_TERRACOTTA, Blocks.DARK_PRISMARINE, Blocks.GREEN_CONCRETE, Blocks.GREEN_TERRACOTTA);
	private static final Paint WOOD = Shapes.blend(Blocks.MANGROVE_WOOD, Blocks.MANGROVE_ROOTS, Blocks.MANGROVE_WOOD, Blocks.MUDDY_MANGROVE_ROOTS);
	private static final Paint LEAVES = (x, y, z) -> Blocks.MANGROVE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	private static final BlockState GOLD = Blocks.BAMBOO_MOSAIC.defaultBlockState();
	private static final BlockState PALE = Blocks.BIRCH_WOOD.defaultBlockState();

	@Override
	public void build(Land land) {
		island(land, SerpentArena::floor, Shapes.blend(Blocks.MUD, Blocks.PACKED_MUD, Blocks.MUDDY_MANGROVE_ROOTS), Shapes.blend(Blocks.MOSSY_COBBLESTONE, Blocks.STONE, Blocks.TUFF), 25);
		ring(SNAKES, 42, -Math.PI / 2, (i, at) -> snake(land, i, at));
		ring(SNAKES * 2, 45, -Math.PI / 2 + Math.PI / SNAKES * 0.7, (i, at) -> {
			// Never in front of a snake.
			if (i % 2 == 0) {
				tree(land, i, at);
			}
		});
		ring(5, 39, 0.35, (i, at) -> skin(land, i, at));
		undergrowth(land);
		moon(land, 25, Shapes.blend(Blocks.VERDANT_FROGLIGHT, Blocks.VERDANT_FROGLIGHT, Blocks.OCHRE_FROGLIGHT), Blocks.LIME_CONCRETE.defaultBlockState());
	}

	/** A spiral of scales in old stone, moss between the plates, and mud towards the edge. */
	private static BlockState floor(int x, int y, int z) {
		double radius = Math.hypot(x, z);
		int chance = Shapes.hash(x, 3, z);
		double mud = Shapes.noise(x / 6.0, 1, z / 6.0) + Math.max(0, radius - 26) * 0.03;
		if (radius > 37 || mud > 0.74 && radius > 9) {
			return (chance % 6 == 0 ? Blocks.MUDDY_MANGROVE_ROOTS : mud > 0.9 && chance % 3 != 0 ? Blocks.MOSS_BLOCK : Blocks.MUD).defaultBlockState();
		}
		if (radius < 3) {
			return radius < 1.6 ? Blocks.VERDANT_FROGLIGHT.defaultBlockState() : GOLD;
		}
		// The body of the snake winds three times around the middle and becomes thinner.
		double turn = (Math.atan2(z, x) + Math.PI) / (Math.PI * 2);
		double lane = (radius - 5) / 9 - turn;
		double off = Math.abs(lane - Math.round(lane)) * 9;
		if (radius > 5 && radius < 35 && off < 2.6 - radius * 0.03) {
			return off > 1.7 - radius * 0.03 ? Blocks.DARK_PRISMARINE.defaultBlockState() : Math.floorMod(x + z, 4) == 0 && Math.floorMod(x - z, 4) == 0 ? GOLD : SCALES.at(x, 0, z);
		}
		return STONE.at(x, 0, z);
	}

	/** Rises out of the mud and bends over the court. */
	private static void snake(Land land, int i, Vec at) {
		double length = Math.hypot(at.x(), at.z());
		double inX = -at.x() / length;
		double inZ = -at.z() / length;
		double high = i % 2 == 0 ? 17 : 12;
		Vec foot = at.add(-inX * 2, -2, -inZ * 2);
		Vec bend = at.add(-inX * 9, high * 0.75, -inZ * 9);
		Vec head = at.add(inX * 5, high, inZ * 5);
		Shapes.Curve body = Shapes.bend(foot, bend, head);
		land.tube(body, t -> 2.5 - t * 0.9, 60, (x, y, z) -> Math.floorMod(y, 5) == 0 ? GOLD : SCALES.at(x, y, z));
		land.blob(head, 2.8, 2, 2.8, 0, SCALES);
		land.blob(head.add(inX * 2.4, -0.3, inZ * 2.4), 1.9, 1.5, 1.9, 0, SCALES);
		land.blob(head.add(0, 1.8, 0), 2, 0.7, 2, 0, (x, y, z) -> GOLD);
		for (int side = -1; side <= 1; side += 2) {
			Vec eye = head.add(inX * 2 - inZ * 2 * side, 0.9, inZ * 2 + inX * 2 * side);
			land.set((int) Math.round(eye.x()), (int) Math.round(eye.y()), (int) Math.round(eye.z()), Blocks.VERDANT_FROGLIGHT.defaultBlockState());
		}
		// Holds a light in its mouth.
		Vec light = head.add(inX * 3.4, -2, inZ * 3.4);
		land.blob(light, 1.1, 1.1, 1.1, 0, (x, y, z) -> Blocks.VERDANT_FROGLIGHT.defaultBlockState());
	}

	/** On roots like legs. */
	private static void tree(Land land, int i, Vec foot) {
		double high = 11 + Shapes.chance(i, 1, 72) * 6;
		double angle = Math.atan2(foot.z(), foot.x());
		Vec knot = foot.add(0, 4.5, 0);
		for (int n = 0; n < 5; n++) {
			double turn = angle + n * Math.PI * 2 / 5;
			land.tube(Shapes.bend(knot, knot.add(Math.cos(turn) * 2.5, 0, Math.sin(turn) * 2.5), foot.add(Math.cos(turn) * 3, 0, Math.sin(turn) * 3)), t -> 0.6, 14, WOOD);
		}
		Shapes.Curve trunk = Shapes.bend(knot, foot.add(Math.cos(angle) * 2, high * 0.7, Math.sin(angle) * 2), foot.add(Math.cos(angle) * 4, high, Math.sin(angle) * 4));
		land.tube(trunk, t -> 1.3 - 0.4 * t, 30, WOOD);
		land.blob(trunk.at(1), 5.5, 2.4, 5.5, 0.45, LEAVES);
		land.blob(trunk.at(0.75).add(Math.cos(angle + 2) * 3, 1, Math.sin(angle + 2) * 3), 3.6, 1.8, 3.6, 0.45, LEAVES);
	}

	/** Skins that she has left here long ago: pale arches, half in the mud. */
	private static void skin(Land land, int i, Vec at) {
		double angle = Math.atan2(at.z(), at.x()) + Math.PI / 2 + Shapes.chance(i, 1, 73) * 0.6;
		double reach = 3.5 + Shapes.chance(i, 2, 73) * 2;
		Vec one = at.add(Math.cos(angle) * reach, 0, Math.sin(angle) * reach);
		Vec other = at.add(-Math.cos(angle) * reach, 0, -Math.sin(angle) * reach);
		land.tube(Shapes.bend(one, at.add(0, reach * 1.7, 0), other), t -> 1, 26, (x, y, z) -> y > 0 && Shapes.hash(x, y, z) % 6 != 0 ? PALE : null);
	}

	private static void undergrowth(Land land) {
		Block[] plants = {Blocks.FERN, Blocks.MOSS_CARPET, Blocks.BROWN_MUSHROOM, Blocks.SHORT_GRASS, Blocks.MANGROVE_PROPAGULE, Blocks.FERN};
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				BlockState ground = land.get(x, 0, z);
				if (Math.hypot(x, z) > 35 && Shapes.hash(x, 21, z) % 5 == 0 && land.get(x, 1, z).isAir() && (ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.MUD))) {
					land.set(x, 1, z, plants[Shapes.hash(x, 22, z) % plants.length]);
				}
			}
		}
	}
}
