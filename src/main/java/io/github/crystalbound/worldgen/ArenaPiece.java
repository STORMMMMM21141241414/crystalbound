package io.github.crystalbound.worldgen;

import io.github.crystalbound.worldgen.RareBiome.Arena;
import io.github.crystalbound.worldgen.RareBiome.Style;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Builds an arena from formulas, so every chunk can place its own part. From the middle outwards: altar, fighting ground, moat with four
 * bridges, stands, outer wall and finally a slope that joins the landscape.
 */
public final class ArenaPiece extends StructurePiece {
	/** Radius of the open fighting ground. */
	public static final double GROUND = 46.5;
	private static final double MOAT = 50.5;
	private static final double STANDS = 70;
	private static final double WALL = 74;
	/** Crowns may lean out this far. */
	private static final double CROWN = 84;
	/** Structures reach 8 chunks at most, so this has to stay below 120. */
	private static final int SLOPE = 108;
	private static final int CROWN_HEIGHT = 50;
	private static final int WALL_HEIGHT = 22;
	private static final int GATE = 4;
	private static final int TREES = 60;

	private final RareBiome biome;
	private final Arena arena;
	private final int centerX;
	private final int floor;
	private final int centerZ;

	public ArenaPiece(RareBiome biome, int x, int floor, int z) {
		super(WorldGen.ARENA_PIECE, 0, new BoundingBox(x - SLOPE, floor - 12, z - SLOPE, x + SLOPE, floor + CROWN_HEIGHT, z + SLOPE));
		this.biome = biome;
		this.arena = biome.arena;
		this.centerX = x;
		this.floor = floor;
		this.centerZ = z;
	}

	public ArenaPiece(StructurePieceSerializationContext context, CompoundTag tag) {
		this(RareBiome.valueOf(tag.getStringOr("Arena", "ASH_BASIN")), tag.getIntOr("X", 0), tag.getIntOr("Floor", 0), tag.getIntOr("Z", 0));
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putString("Arena", biome.name());
		tag.putInt("X", centerX);
		tag.putInt("Floor", floor);
		tag.putInt("Z", centerZ);
	}

	/** The altar in the middle, where a boss can be summoned. */
	@Override
	public BlockPos getLocatorPosition() {
		return new BlockPos(centerX, floor + 4, centerZ);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
			BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
		for (int x = Math.max(chunkBox.minX(), centerX - SLOPE); x <= Math.min(chunkBox.maxX(), centerX + SLOPE); x++) {
			for (int z = Math.max(chunkBox.minZ(), centerZ - SLOPE); z <= Math.min(chunkBox.maxZ(), centerZ + SLOPE); z++) {
				new Column(level, x, z).build();
			}
		}
	}

	private static int hash(int x, int y, int z) {
		int h = x * 73428767 ^ y * 91227153 ^ z * 43828971;
		h = (h ^ h >>> 15) * 1274126177;
		return (h ^ h >>> 16) & 0x7FFFFFFF;
	}

	private static BlockState pick(List<Block> blocks, int x, int y, int z) {
		int n = hash(x, y, z) % 10;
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

	private final class Column {
		private final WorldGenLevel level;
		private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		private final int x;
		private final int z;
		private final int dx;
		private final int dz;
		private final double radius;
		private final double angle;
		/** Distance from the middle of the path through the closest gate. */
		private final int gate;

		Column(WorldGenLevel level, int x, int z) {
			this.level = level;
			this.x = x;
			this.z = z;
			dx = x - centerX;
			dz = z - centerZ;
			radius = Math.sqrt(dx * dx + dz * dz);
			angle = Math.atan2(dz, dx);
			gate = Math.min(Math.abs(dx), Math.abs(dz));
		}

		private void set(int height, BlockState state) {
			level.setBlock(pos.set(x, floor + height, z), state, Block.UPDATE_CLIENTS);
		}

		private void set(int height, Block block) {
			set(height, block.defaultBlockState());
		}

		private void wall(int from, int to) {
			for (int h = from; h <= to; h++) {
				set(h, pick(arena.wall(), x, h, z));
			}
		}

		/** Also removes plants and trees that the neighbouring chunks have already put above the ground. */
		private void clear(int from, int surface) {
			for (int h = from; h <= Math.max(surface, from) + TREES; h++) {
				if (h <= surface || !level.getBlockState(pos.set(x, floor + h, z)).isAir()) {
					set(h, Blocks.AIR);
				}
			}
		}

		void build() {
			if (radius > SLOPE) {
				return;
			}
			int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1 - floor;
			int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1 - floor;
			if (radius > WALL) {
				slope(surface, ground);
			} else {
				clear(1, surface);
				for (int h = -1; h > Math.min(ground, -5); h--) {
					set(h, biome.under);
				}
				if (radius <= GROUND) {
					ground();
				} else if (radius <= MOAT) {
					moat();
				} else {
					ring();
				}
			}
			if (radius > 34 && radius <= CROWN) {
				crown();
			}
		}

		/** Cuts hills and fills valleys, so that one can walk up or down everywhere. */
		private void slope(int surface, int ground) {
			int step = (int) Math.ceil(radius - WALL);
			if (ground > step) {
				clear(step + 1, surface);
				set(step, biome.top);
				set(step - 1, biome.under);
				set(step - 2, biome.under);
			} else if (ground < -step) {
				if (surface == ground) {
					clear(ground + 1, ground);
				}
				for (int h = ground; h < -step; h++) {
					set(h, biome.under);
				}
				set(-step, biome.top);
			}
		}

		private void ground() {
			Spot ray = Spot.nearest(angle, radius, 8, 0);
			boolean ringLine = Math.abs(radius - 16) < 0.6 || Math.abs(radius - 31) < 0.6 || Math.abs(radius - 45) < 1;
			boolean rayLine = radius > 16 && Math.abs(ray.across) < 0.8;
			set(0, ringLine || rayLine ? arena.accent().defaultBlockState() : pick(arena.floor(), x, 0, z));
			for (int ring : new int[] {16, 31}) {
				if (Math.abs(radius - ring) < 0.8 && Math.abs(Spot.nearest(angle, radius, 16, 0.5).across) < 0.8) {
					set(0, arena.light());
				}
			}
			// Three steps up to the altar.
			int height = radius < 3.5 ? 3 : radius < 6 ? 2 : radius < 8.5 ? 1 : 0;
			for (int h = 1; h <= height; h++) {
				set(h, h == height ? arena.accent().defaultBlockState() : pick(arena.wall(), x, h, z));
			}
			if (dx == 0 && dz == 0) {
				set(4, arena.trim());
			} else if (Math.abs(dx) == 5 && Math.abs(dz) == 5) {
				wall(1, 5);
				set(6, arena.light());
			}
			// Pillars to take cover behind.
			double px = 37;
			Spot pillar = Spot.nearest(angle, radius, 8, 0.5);
			if (Math.hypot(radius - px, pillar.across) < 2.6) {
				int top = 8 + hash(pillar.index, 1, centerX) % 6;
				for (int h = 1; h <= top; h++) {
					set(h, h == 1 || h == top ? arena.trim() : arena.crown());
				}
				if (Math.hypot(radius - px, pillar.across) < 1) {
					set(top + 1, arena.light());
				}
			}
		}

		private void moat() {
			if (gate <= GATE) {
				set(0, gate == GATE ? arena.trim().defaultBlockState() : pick(arena.floor(), x, 0, z));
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

		/** Stands and outer wall. */
		private void ring() {
			boolean outer = radius > STANDS;
			int height = outer ? wallHeight() : 5 + (int) ((radius - MOAT) / 2.5);
			wall(0, height);
			if (outer) {
				windows(height);
			} else {
				Spot lamp = Spot.nearest(angle, radius, 24, 0.5);
				boolean edge = radius < MOAT + 1.2;
				if (edge || ((int) ((radius - MOAT) / 2.5) & 1) == 1) {
					set(height, edge ? arena.trim() : arena.accent());
				}
				if (Math.abs(radius - 60) < 0.8 && Math.abs(lamp.across) < 0.8) {
					set(height, arena.light());
				}
			}
			if (gate <= GATE) {
				set(0, pick(arena.floor(), x, 0, z));
				for (int h = 1; h <= 10 && gate + Math.max(0, h - 7) <= GATE; h++) {
					set(h, Blocks.AIR);
				}
			} else if (gate <= GATE + 2) {
				for (int h = 0; h <= (outer ? 13 : height); h++) {
					set(h, h == 6 && gate == GATE + 1 && hash((int) radius, 0, 0) % 3 == 0 ? arena.light() : arena.trim());
				}
			}
		}

		private int wallHeight() {
			return switch (arena.style()) {
				case COLOSSEUM -> WALL_HEIGHT + 11;
				case RUINS -> (int) (15 + 5 * Math.sin(angle * 3 + centerX) + 4 * Math.sin(angle * 7 + centerZ) + 2 * Math.sin(angle * 23));
				default -> WALL_HEIGHT;
			};
		}

		private void windows(int height) {
			Spot arch = Spot.nearest(angle, 72, 48, 0.5);
			double across = Math.abs(arch.across);
			for (int bottom = 14; bottom + 7 < height; bottom += 11) {
				for (int h = bottom; h <= bottom + 6; h++) {
					if (across < 2.6 - Math.max(0, h - bottom - 4)) {
						set(h, Blocks.AIR);
					}
				}
				if (across > 3.6 || across < 2.6) {
					set(bottom - 1, arena.trim());
				}
			}
			if (arena.style() != Style.RUINS) {
				set(height, arena.trim());
				if (across < 2.6 && radius > 72) {
					set(height + 1, arena.wall().getFirst());
				}
			}
		}

		private void crown() {
			switch (arena.style()) {
				case HORNS -> spikes(12, 38, 38, 3.8, 24, 2, false);
				case SHARDS -> spikes(28, 20, 46, 3.2, -6, 1, true);
				case RIBS -> spikes(16, 46, 46, 2.4, 34, 2.6, false);
				case TRUNKS -> {
					spikes(12, 30, 36, 3.4, 0, 1, false);
					canopy(12, 9, 6, Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), false);
				}
				case MUSHROOMS -> {
					spikes(12, 30, 36, 2.8, 0, 1, false);
					canopy(12, 10, 6, Blocks.WARPED_WART_BLOCK.defaultBlockState(), true);
				}
				case COLOSSEUM -> towers();
				case RUINS -> {
				}
			}
		}

		private int crownHeight(int index, int min, int max) {
			return min + hash(index, centerX, centerZ) % (max - min + 1);
		}

		/** Things that grow out of the wall, at the top bent towards the middle by {@code inwards} blocks. */
		private void spikes(int count, int min, int max, double thick, double inwards, double bend, boolean pointed) {
			Spot spot = Spot.nearest(angle, radius, count, 0.5);
			int height = crownHeight(spot.index, min, max);
			boolean even = !pointed && inwards == 0;
			for (int h = 1; h <= height; h++) {
				double t = (double) h / height;
				double size = even ? thick * (1.25 - 0.45 * t) : pointed ? thick * (1 - t) + 0.4 : thick * (1 - 0.75 * t);
				double off = radius - (72 - inwards * Math.pow(t, bend));
				if (off * off + spot.across * spot.across < size * size && (h > 10 || gate > GATE)) {
					set(h, hash(x, h, z) % 23 == 0 && !even ? arena.light() : arena.crown());
				}
			}
		}

		private void canopy(int count, double wide, double high, BlockState state, boolean dome) {
			Spot spot = Spot.nearest(angle, radius, count, 0.5);
			int middle = crownHeight(spot.index, 30, 36);
			double flat = Math.hypot(radius - 72, spot.across) / wide;
			for (int h = -(int) high; h <= high; h++) {
				double shape = flat * flat + h * h / (high * high);
				boolean inside = dome ? h >= 0 && shape < 1 && (shape > 0.62 || h == 0 && flat > 0.4) : shape < 1 - 0.25 * (hash(x, h, z) % 100) / 100;
				if (inside) {
					set(middle + h, hash(x, h, z) % 19 == 0 ? arena.light().defaultBlockState() : state);
				}
			}
		}

		private void towers() {
			Spot spot = Spot.nearest(angle, radius, 8, 0.5);
			double off = Math.max(Math.abs(radius - 73), Math.abs(spot.across));
			if (off < 5.5) {
				wall(1, 42);
				set(30, arena.trim());
				set(42, arena.trim());
				if (off > 4.4 && Math.floorMod(x + z, 4) < 2) {
					set(43, arena.trim());
				}
				if (off < 2) {
					wall(43, 45);
					set(46, arena.light());
				}
			}
		}
	}
}
