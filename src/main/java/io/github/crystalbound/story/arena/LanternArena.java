package io.github.crystalbound.story.arena;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.story.ArenaLanternBlock;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Morrowick's land: a dark wood in a ring, candles in the grass and eight great lanterns on posts that light the fighting ground. */
public final class LanternArena extends StoryArena {
	public static final int LANTERNS = 8;
	/** So far from the middle stand the lanterns. */
	public static final double RADIUS = 25;
	/** Height of the middle of a lantern above the block of the floor. Players reach its lower half. */
	private static final int HANGS = 3;
	private static final Paint WOOD = Shapes.blend(Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_WOOD, Blocks.STRIPPED_DARK_OAK_WOOD);
	private static final Paint STONE = Shapes.blend(Blocks.STONE, Blocks.ANDESITE, Blocks.TUFF, Blocks.COBBLESTONE);

	private static double angle(int i) {
		return (i + 0.5) * Math.PI * 2 / LANTERNS;
	}

	/** The middle of a lantern in the world. */
	public static Vec3 lantern(Vec3 center, int i) {
		return new Vec3(Math.floor(center.x + Math.cos(angle(i)) * RADIUS) + 0.5, center.y - 1 + HANGS + 0.5, Math.floor(center.z + Math.sin(angle(i)) * RADIUS) + 0.5);
	}

	@Override
	public void prepare(ServerLevel level, Vec3 center) {
		for (int i = 0; i < LANTERNS; i++) {
			ArenaLanternBlock.set(level, BlockPos.containing(lantern(center, i)), true);
		}
	}

	@Override
	public void build(Land land) {
		Paint path = Shapes.blend(Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT);
		Paint grass = Shapes.blend(Blocks.GRASS_BLOCK, Blocks.GRASS_BLOCK, Blocks.PODZOL, Blocks.GRASS_BLOCK);
		island(land, (x, y, z) -> {
			double radius = Math.hypot(x, z);
			// A trodden ring from lantern to lantern, and a paved round in the middle.
			if (radius < 6.5) {
				return (radius > 5.4 ? Blocks.POLISHED_ANDESITE : Shapes.hash(x, 0, z) % 4 == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE_BRICKS).defaultBlockState();
			}
			return Math.abs(radius - RADIUS + Shapes.noise(x / 5.0, 1, z / 5.0) * 2 - 1) < 1.7 ? path.at(x, y, z) : grass.at(x, y, z);
		}, Shapes.blend(Blocks.DIRT, Blocks.ROOTED_DIRT, Blocks.COARSE_DIRT), STONE, 28);
		for (int i = 0; i < LANTERNS; i++) {
			post(land, i);
		}
		ring(26, 46, 0.1, (i, at) -> {
			double out = 43.8 + Shapes.chance(i, 5, 1) * 3.2;
			double turn = Math.atan2(at.z(), at.x()) + (Shapes.chance(i, 6, 1) - 0.5) * 0.12;
			tree(land, i, Vec.polar(out, turn, 0), turn);
		});
		ring(13, 40.5, 0.24, (i, at) -> stone(land, i, at));
		for (int i = 0; i < 90; i++) {
			// Candles, most of them near the middle and at the edge.
			double radius = i % 3 == 0 ? 7.5 + Shapes.chance(i, 7, 3) * 3 : 35 + Shapes.chance(i, 8, 3) * 7;
			double angle = i * 2.399963;
			int x = (int) Math.round(Math.cos(angle) * radius);
			int z = (int) Math.round(Math.sin(angle) * radius);
			if (land.has(x, z) && land.get(x, 1, z).isAir() && !land.get(x, 0, z).isAir()) {
				land.set(x, 1, z, (i % 2 == 0 ? Blocks.CANDLE : Blocks.ORANGE_CANDLE).defaultBlockState().setValue(CandleBlock.CANDLES, 1 + i % 4).setValue(CandleBlock.LIT, true));
			}
		}
		undergrowth(land);
	}

	/** A bent pole, from which a lantern of 3 x 3 x 3 blocks hangs towards the middle. */
	private static void post(Land land, int i) {
		double angle = angle(i);
		int x = (int) Math.floor(Math.cos(angle) * RADIUS + 0.5);
		int z = (int) Math.floor(Math.sin(angle) * RADIUS + 0.5);
		Vec foot = new Vec(x + Math.cos(angle) * 3.4, 0, z + Math.sin(angle) * 3.4);
		Vec top = new Vec(x, HANGS + 5, z);
		land.blob(foot, 1.7, 1.2, 1.7, 0.2, Shapes.blend(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE));
		land.tube(Shapes.bend(foot, foot.add(Math.cos(angle), 12, Math.sin(angle)), top), t -> 0.9 - 0.4 * t, 40, WOOD);
		BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
		BlockState light = ModBlocks.ARENA_LANTERN.defaultBlockState();
		BlockState bars = Blocks.DARK_OAK_FENCE.defaultBlockState();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				boolean corner = dx != 0 && dz != 0;
				for (int dy = -1; dy <= 1; dy++) {
					land.set(x + dx, HANGS + dy, z + dz, corner ? Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() : light);
				}
				land.set(x + dx, HANGS + 2, z + dz, corner ? Blocks.DARK_OAK_SLAB.defaultBlockState() : gold);
			}
		}
		land.set(x, HANGS + 3, z, gold);
		land.set(x, HANGS + 4, z, Blocks.IRON_CHAIN.defaultBlockState());
		land.set(x, HANGS + 5, z, bars);
	}

	/** Leans inwards, with a crown and lanterns in it. */
	private static void tree(Land land, int i, Vec foot, double angle) {
		double high = 12 + Shapes.chance(i, 11, 0) * 9;
		Vec top = foot.add(-Math.cos(angle) * 2.5, high, -Math.sin(angle) * 2.5);
		land.tube(Shapes.bend(foot, foot.add(Math.cos(angle) * 2, high * 0.6, Math.sin(angle) * 2), top), t -> 1.7 - t, 34, WOOD);
		Paint leaves = Shapes.blend(Blocks.DARK_OAK_LEAVES, Blocks.DARK_OAK_LEAVES, Blocks.SPRUCE_LEAVES);
		Paint crown = (x, y, z) -> leaves.at(x, y, z).setValue(LeavesBlock.PERSISTENT, true);
		for (int b = 0; b < 4; b++) {
			double turn = angle + b * Math.PI / 2 + Shapes.chance(i, b, 12);
			Vec tip = top.add(Math.cos(turn) * 4.2, -1 + b % 2 * 2, Math.sin(turn) * 4.2);
			land.tube(Shapes.bend(top.add(0, -3, 0), top.add(Math.cos(turn) * 2, 0, Math.sin(turn) * 2), tip), t -> 0.6, 10, WOOD);
			land.blob(tip.add(0, 1, 0), 3.6, 2.2, 3.6, 0.8, crown);
			int x = (int) Math.round(tip.x());
			int z = (int) Math.round(tip.z());
			int y = (int) Math.round(tip.y()) - 3;
			if (land.has(x, z) && land.get(x, y, z).isAir()) {
				if (land.get(x, y + 1, z).isAir()) {
					land.set(x, y + 1, z, Blocks.IRON_CHAIN);
				}
				land.set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
			}
		}
		land.blob(top.add(0, 1.5, 0), 4, 2.6, 4, 0.8, crown);
	}

	private static void stone(Land land, int i, Vec at) {
		int high = 3 + Shapes.hash(i, 4, 4) % 4;
		Paint old = Shapes.blend(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS);
		int x = (int) Math.round(at.x());
		int z = (int) Math.round(at.z());
		land.box(x, 1, z, x + 1, high, z + 1, (bx, y, bz) -> y == high && Shapes.hash(bx, y, bz) % 3 == 0 ? null : old.at(bx, y, bz));
	}

	private static void undergrowth(Land land) {
		Block[] plants = {Blocks.FERN, Blocks.SHORT_GRASS, Blocks.BROWN_MUSHROOM, Blocks.DEAD_BUSH, Blocks.FIREFLY_BUSH};
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				double radius = Math.hypot(x, z);
				BlockState ground = land.get(x, 0, z);
				if (radius > 28 && Shapes.hash(x, 21, z) % (radius > 38 ? 5 : 16) == 0 && land.get(x, 1, z).isAir()
						&& (ground.is(Blocks.PODZOL) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.MOSS_BLOCK))) {
					land.set(x, 1, z, plants[Shapes.hash(x, 22, z) % plants.length]);
				}
			}
		}
	}
}
