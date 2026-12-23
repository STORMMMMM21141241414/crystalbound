package io.github.crystalbound.story.arena;

import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lethewyn's sea of stars: ripples on dark water, willows without a ground to stand on, and pictures nobody remembers. The water rises during the fight. */
public final class SoulArena extends SeaArena {
	/** So many steps the water takes from the middle to the edge. */
	public static final int SPREAD = 10;
	private static final double WATER = 45;
	private static final int PADS = 9;
	private static final double PAD = 3.6;

	private static final Paint STONE = Shapes.blend(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE);
	private static final Paint BARK = Shapes.blend(Blocks.DARK_OAK_WOOD, Blocks.SPRUCE_WOOD, Blocks.DARK_OAK_WOOD, Blocks.MANGROVE_ROOTS);
	private static final Paint LEAVES = (x, y, z) -> (Shapes.hash(x, y, z) % 3 == 0 ? Blocks.MANGROVE_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	/** Only sources, and nothing tells them to flow. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;

	public SoulArena() {
		super(Blocks.SEA_LANTERN, STONE);
	}

	// ---- the water ----
	/** One part of a layer comes or goes. {@code layer}: 0 at the ground, {@code part}: 0 in the middle to {@link #SPREAD} - 1 at the edge. */
	public static void flood(ServerLevel level, Vec3 center, int layer, int part, boolean there) {
		double from = part * WATER / SPREAD;
		double to = (part + 1) * WATER / SPREAD;
		BlockState water = Blocks.WATER.defaultBlockState();
		int reach = (int) Math.ceil(to);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				double radius = Math.hypot(x, z);
				if (radius >= from && radius < to) {
					pos.set(center.x + x, Cosmos.FLOOR + layer, center.z + z);
					BlockState old = level.getBlockState(pos);
					if (there ? old.isAir() : old.is(Blocks.WATER)) {
						level.setBlock(pos, there ? water : Blocks.AIR.defaultBlockState(), QUIET);
					}
				}
			}
		}
	}

	/** Where the large leaves float: three near the middle, six further out. */
	public static Vec3 pad(Vec3 center, int i) {
		boolean inner = i < 3;
		double angle = inner ? i * Math.PI * 2 / 3 + 0.5 : (i - 3) * Math.PI / 3;
		double radius = inner ? 14 : 28;
		return new Vec3(center.x + Math.cos(angle) * radius, Cosmos.FLOOR + 2, center.z + Math.sin(angle) * radius);
	}

	public static List<Vec3> pads(Vec3 center) {
		return java.util.stream.IntStream.range(0, PADS).mapToObj(i -> pad(center, i)).toList();
	}

	/** The large leaves in the upper layer of the water. Whoever swims there is lifted up. */
	public static void leaves(ServerLevel level, Vec3 center, boolean there) {
		for (Vec3 pad : pads(center)) {
			int reach = (int) Math.ceil(PAD);
			for (int x = -reach; x <= reach; x++) {
				for (int z = -reach; z <= reach; z++) {
					double radius = Math.hypot(x, z);
					if (radius < PAD) {
						BlockPos pos = BlockPos.containing(pad.x + x, pad.y - 1, pad.z + z);
						Block leaf = radius > PAD - 1 ? Blocks.GREEN_TERRACOTTA : radius < 0.5 ? Blocks.VERDANT_FROGLIGHT : Blocks.MOSS_BLOCK;
						if (there || !level.getBlockState(pos).isAir()) {
							level.setBlock(pos, there ? leaf.defaultBlockState() : Blocks.WATER.defaultBlockState(), QUIET);
						}
					}
				}
			}
			if (there) {
				for (LivingEntity on : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(pad, PAD * 2, 4, PAD * 2), e -> e instanceof Player && e.getY() < pad.y)) {
					on.teleportTo(level, on.getX(), pad.y, on.getZ(), Set.of(), on.getYRot(), on.getXRot(), false);
				}
			}
		}
	}

	/** Takes all water away at once, also what a player's ice or a broken leaf has left behind. */
	public static void dry(ServerLevel level, Vec3 center) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int reach = (int) SHORE + 6;
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				for (int y = 0; y < 3; y++) {
					pos.set(center.x + x, Cosmos.FLOOR + y, center.z + z);
					if (!level.getFluidState(pos).isEmpty() || y == 1 && Math.hypot(x, z) < WATER - 8 && !level.getBlockState(pos).isAir()) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
					}
				}
			}
		}
	}

	@Override
	public void prepare(ServerLevel level, Vec3 center) {
		dry(level, center);
	}

	// ---- everything ----
	@Override
	public void build(Land land) {
		super.build(land);
		ring(7, 63, -Math.PI / 2, (i, at) -> willow(land, i, at));
		for (int i = 0; i < 14; i++) {
			portrait(land, i);
		}
	}

	/** Rings run out from a drop in the middle, and three smaller ones cross them. */
	@Override
	protected BlockState sign(int x, int z, double radius, double angle) {
		if (radius < 3) {
			return radius < 1.2 ? Blocks.SEA_LANTERN.defaultBlockState() : STONE.at(x, 0, z);
		}
		for (int i = 0; i < 3; i++) {
			double away = Math.hypot(x - Math.cos(i * 2.1 + 0.4) * 26, z - Math.sin(i * 2.1 + 0.4) * 26);
			if (away < 9 && (Math.abs(away - 7.5) < 0.6 || Math.abs(away - 3.8) < 0.6)) {
				return STONE.at(x, 0, z);
			}
			if (away < 0.8) {
				return Blocks.SEA_LANTERN.defaultBlockState();
			}
		}
		double wave = radius + Math.sin(angle * 5) * 0.8;
		return Math.abs(wave - 7) < 0.6 || Math.abs(wave - 16.5) < 0.6 || Math.abs(wave - 34.5) < 0.7 ? STONE.at(x, 0, z) : null;
	}

	/** Its roots hold on to nothing, and its branches hang down into the dark. */
	private static void willow(Land land, int i, Vec at) {
		double high = 20 + Shapes.chance(i, 1, 91) * 9;
		Vec top = at.add((Shapes.chance(i, 2, 91) - 0.5) * 8, high, (Shapes.chance(i, 3, 91) - 0.5) * 8);
		land.tube(Shapes.bend(at.add(0, -8, 0), at.add(at.x() * 0.06, high * 0.5, at.z() * 0.06), top), t -> 2.6 - t * 1.1, 44, BARK);
		for (int n = 0; n < 7; n++) {
			double angle = n * Math.PI * 2 / 7 + i;
			Vec root = at.add(Math.cos(angle) * (4 + n % 3 * 1.5), -15 - n % 3 * 3, Math.sin(angle) * (4 + n % 3 * 1.5));
			land.tube(Shapes.bend(at.add(0, -7, 0), at.add(Math.cos(angle) * 5, -8, Math.sin(angle) * 5), root), t -> 1.1 - t * 0.7, 20, BARK);
		}
		land.blob(top, 8, 3.4, 8, 0.3, LEAVES);
		for (int n = 0; n < 26; n++) {
			double angle = n * 2.399963;
			double out = 3.5 + Shapes.chance(n, i, 92) * 5;
			int x = (int) Math.round(top.x() + Math.cos(angle) * out);
			int z = (int) Math.round(top.z() + Math.sin(angle) * out);
			int length = 7 + Shapes.hash(n, i, 93) % 12;
			for (int k = 0; k < length; k++) {
				int y = (int) Math.round(top.y()) - 1 - k;
				land.set(x, y, z, LEAVES.at(x, y, z));
				if (k < length / 2) {
					land.set(x + 1, y, z, LEAVES.at(x + 1, y, z));
				}
			}
			if (n % 6 == 0) {
				land.set(x, (int) Math.round(top.y()) - 1 - length, z, Blocks.SEA_LANTERN);
			}
		}
	}

	/** A frame with a pale face, or only the place where it was. They all look to the middle. */
	private static void portrait(Land land, int i) {
		Vec at = Vec.polar(53 + Shapes.chance(i, 1, 94) * 18, i * 2.399963 + 0.3, 6 + Shapes.chance(i, 2, 94) * 26);
		double angle = Math.atan2(at.z(), at.x());
		double wx = -Math.sin(angle);
		double wz = Math.cos(angle);
		int wide = 2 + i % 3;
		int high = wide + 1;
		double lean = (Shapes.chance(i, 3, 94) - 0.5) * 0.5;
		for (double w = -wide; w <= wide; w += 0.5) {
			for (int h = -high; h <= high; h++) {
				boolean frame = Math.abs(w) > wide - 0.6 || Math.abs(h) == high;
				boolean eye = h == 1 && Math.abs(Math.abs(w) - wide * 0.4) < 0.4;
				int x = (int) Math.round(at.x() + wx * w);
				int z = (int) Math.round(at.z() + wz * w);
				int y = (int) Math.round(at.y() + h + w * lean);
				land.set(x, y, z, (frame ? Blocks.BAMBOO_MOSAIC : i % 4 == 3 ? Blocks.SCULK : eye ? Blocks.DARK_PRISMARINE : i % 5 == 0 ? Blocks.SEA_LANTERN : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState());
			}
		}
	}
}
