package io.github.crystalbound.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** The big things that make a rare or new biome recognizable from afar. */
public final class LandmarkFeature extends Feature<LandmarkFeature.Config> {
	/** A feature may only touch the neighbouring chunks. */
	static final int REACH = 15;
	private static final int ARENA_RADIUS = 118;

	public enum Shape implements StringRepresentable {
		SPIRE, ARCH, TREE, MUSHROOM, RIBS, FISSURE, COLUMNS, REEDS, DANDELION, PARASOL, LANTERN_TREE, CANDLES, RIBBON, TORII, AMBER, STANDARD, ISLE, CONCH, PIPES, HOLLOW, MOON, CRESCENT, FOLDS, CRANE, HAND, KETTLE, ANTLER,
		KILN, URN, WAVE, SHIP, KITE, PINWHEEL, VEIN, ROOT_PILLAR, BULB,
		SLEEPER, CLOUD, DOOR_TREE, GRAVE, IDOL, TOTEM, BUBBLE, FOAM,
		LAKE, MIRROR, CURTAIN, BLOCK, MESA, DYE, SKULLS,
		CARROT, GOURD, BLADES, TOOL, STEPS, PAVILION, BED, JELLY, BLOOM,
		SHELVES, TOME, SCROLL, ORCHARD, HEAP, ROSE, BRIARS, HEDGE,
		DIAL, SUNSET, SHADE, KEEP, FROZEN, PANES, WILLOW, FERRY, FRAME,
		FLIGHT, FORK, CAUSEWAY, SLABS, RIFT, HALVES, CRATER, COMET, ORRERY,
		COG, CLOCKWORK, PENDULUM, SERPENT, STILTS, COILED, CRYPT, MUTE_BELL, MONOLITHS, WORLDROOT, GIANT_LEAF, HOLLOW_ROOT, BREAKER, WRECK, WATERSPOUT;

		static final Codec<Shape> CODEC = StringRepresentable.fromEnum(Shape::values);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** {@code second} is the leaves, the cap, the filling or simply a second kind of block. */
	public record Config(Shape shape, BlockState main, BlockState second, BlockState light, int min, int max) implements FeatureConfiguration {
		static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
				Shape.CODEC.fieldOf("shape").forGetter(Config::shape),
				BlockState.CODEC.fieldOf("main").forGetter(Config::main),
				BlockState.CODEC.fieldOf("second").forGetter(Config::second),
				BlockState.CODEC.fieldOf("light").forGetter(Config::light),
				Codec.INT.fieldOf("min").forGetter(Config::min),
				Codec.INT.fieldOf("max").forGetter(Config::max)).apply(i, Config::new));
	}

	LandmarkFeature() {
		super(Config.CODEC);
	}

	/** Whether it would reach into a house of a village or a place that is kept free for one. The village would take it for the work of a player. */
	private static boolean village(WorldGenLevel level, BlockPos pos) {
		ChunkPos middle = ChunkPos.containing(pos);
		var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (int x = middle.x() - 1; x <= middle.x() + 1; x++) {
			for (int z = middle.z() - 1; z <= middle.z() + 1; z++) {
				for (var entry : level.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().entrySet()) {
					if (!structures.wrapAsHolder(entry.getKey()).is(StructureTags.VILLAGE)) {
						continue;
					}
					for (long packed : entry.getValue()) {
						ChunkPos at = ChunkPos.unpack(packed);
						StructureStart start = level.hasChunk(at.x(), at.z()) ? level.getChunk(at.x(), at.z(), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(entry.getKey()) : null;
						if (start != null && start.getPieces().stream().map(StructurePiece::getBoundingBox)
								.anyMatch(box -> box.intersects(pos.getX() - REACH, pos.getZ() - REACH, pos.getX() + REACH, pos.getZ() + REACH))) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	@Override
	public boolean place(FeaturePlaceContext<Config> context) {
		WorldGenLevel level = context.level();
		BlockPos origin = context.origin();
		if (!level.getBlockState(origin.below()).isSolidRender()
				|| RareBiomeMap.distanceToCenter(level.getSeed(), origin.getX(), origin.getZ()) < ARENA_RADIUS
				|| io.github.crystalbound.story.temple.StoryTempleStructure.near(level, origin)
				|| io.github.crystalbound.cult.CampStructure.near(level, origin)
				|| io.github.crystalbound.place.PlaceStructure.near(level, origin)
				|| village(level, origin)) {
			return false;
		}
		Config config = context.config();
		RandomSource random = context.random();
		int size = config.min + random.nextInt(config.max - config.min + 1);
		Brush brush = new Brush(level, origin, config, random);
		switch (config.shape) {
			case SPIRE -> brush.spire(size);
			case ARCH -> brush.arch(size);
			case TREE -> brush.tree(size);
			case MUSHROOM -> brush.mushroom(size);
			case RIBS -> brush.ribs(size);
			case FISSURE -> brush.fissure(size);
			case COLUMNS -> brush.columns(size);
			case REEDS -> brush.reeds(size);
			case DANDELION -> brush.dandelion(size);
			case PARASOL -> brush.parasol(size);
			case LANTERN_TREE -> brush.lanternTree(size);
			case CANDLES -> brush.candles(size);
			case RIBBON -> brush.ribbon(size);
			case TORII -> brush.torii(size);
			case AMBER -> brush.amber(size);
			case STANDARD -> brush.standard(size);
			case ISLE -> brush.isle(size);
			case CONCH -> brush.conch(size);
			case PIPES -> brush.pipes(size);
			case HOLLOW -> brush.hollow(size);
			case MOON -> brush.moon(size);
			case CRESCENT -> brush.crescent(size);
			case FOLDS -> brush.folds(size);
			case CRANE -> brush.crane(size);
			case HAND -> brush.hand(size);
			case KETTLE -> brush.kettle(size);
			case ANTLER -> brush.antler(size);
			case KILN, URN, WAVE, SHIP, KITE, PINWHEEL, VEIN, ROOT_PILLAR, BULB -> {
				return LandmarksA.place(brush, size);
			}
			case SLEEPER, CLOUD, DOOR_TREE, GRAVE, IDOL, TOTEM, BUBBLE, FOAM -> new LandmarksB(level, origin, config, random).place(size);
			case LAKE, MIRROR, CURTAIN, BLOCK, MESA, DYE, SKULLS -> new LandmarksC(level, origin, config, random).place(size);
			case CARROT, GOURD, BLADES, TOOL, STEPS, PAVILION, BED, JELLY, BLOOM -> new LandmarksD(level, origin, config, random).place(size);
			case SHELVES, TOME, SCROLL, ORCHARD, HEAP, ROSE, BRIARS, HEDGE -> new LandmarksE(level, origin, config, random).place(size);
			case DIAL, SUNSET, SHADE, KEEP, FROZEN, PANES, WILLOW, FERRY, FRAME -> new LandmarksF(level, origin, config, random).place(size);
			case FLIGHT, FORK, CAUSEWAY, SLABS, RIFT, HALVES, CRATER, COMET, ORRERY -> new LandmarksG(brush).place(size);
			case COG, CLOCKWORK, PENDULUM, SERPENT, STILTS, COILED, CRYPT, MUTE_BELL, MONOLITHS, WORLDROOT, GIANT_LEAF, HOLLOW_ROOT, BREAKER, WRECK, WATERSPOUT -> {
				return new LandmarksH(brush).place(size);
			}
		}
		return true;
	}

	record Brush(WorldGenLevel level, BlockPos origin, Config config, RandomSource random) {
		void put(double x, double y, double z, BlockState state, boolean replaceSolid) {
			int dx = (int) Math.floor(x + 0.5);
			int dy = (int) Math.floor(y + 0.5);
			int dz = (int) Math.floor(z + 0.5);
			if (Math.max(Math.abs(dx), Math.abs(dz)) > REACH) {
				return;
			}
			BlockPos pos = origin.offset(dx, dy, dz);
			if (!level.isOutsideBuildHeight(pos) && (replaceSolid || !level.getBlockState(pos).isSolidRender())) {
				level.setBlock(pos, state, Block.UPDATE_CLIENTS);
			}
		}

		void ball(double x, double y, double z, double radius, BlockState state) {
			for (double i = -Math.ceil(radius); i <= radius; i++) {
				for (double j = -Math.ceil(radius); j <= radius; j++) {
					for (double k = -Math.ceil(radius); k <= radius; k++) {
						if (i * i + j * j + k * k <= radius * radius + 0.3) {
							put(x + i, y + j, z + k, state, false);
						}
					}
				}
			}
		}

		private BlockState rock() {
			int n = random.nextInt(40);
			return n == 0 ? config.light : n < 9 ? config.second : config.main;
		}

		/** Height of the ground below a spot next to the origin. */
		int ground(double x, double z) {
			int dx = Math.clamp(Math.round(x), -REACH, REACH);
			int dz = Math.clamp(Math.round(z), -REACH, REACH);
			return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + dx, origin.getZ() + dz) - origin.getY();
		}

		private void spire(int height) {
			double base = 1.5 + height / 9.0;
			double leanX = (random.nextDouble() - 0.5) * 0.5;
			double leanZ = (random.nextDouble() - 0.5) * 0.5;
			for (int y = -4; y <= height; y++) {
				double t = Math.max(0, (double) y / height);
				double radius = base * Math.pow(1 - t, 0.8) + 0.3;
				for (double x = -Math.ceil(radius); x <= radius; x++) {
					for (double z = -Math.ceil(radius); z <= radius; z++) {
						if (x * x + z * z <= radius * radius) {
							put(x + leanX * y, y, z + leanZ * y, rock(), false);
						}
					}
				}
			}
		}

		private void arch(int height) {
			double angle = random.nextDouble() * Math.PI;
			double span = 8 + random.nextDouble() * 4;
			double thick = 1.8 + random.nextDouble();
			for (double t = 0; t <= Math.PI; t += 0.05) {
				double along = Math.cos(t) * span;
				double radius = thick * (1.35 - 0.35 * Math.sin(t));
				for (double i = -radius; i <= radius; i += 0.9) {
					for (double j = -radius; j <= radius; j += 0.9) {
						for (double k = -radius; k <= radius; k += 0.9) {
							if (i * i + j * j + k * k <= radius * radius) {
								put(Math.cos(angle) * along + i, Math.sin(t) * height - 3 + j, Math.sin(angle) * along + k, layer(Math.sin(t) * height + j), false);
							}
						}
					}
				}
			}
		}

		/** Horizontal bands, like in layered rock. */
		private BlockState layer(double y) {
			return Math.floorMod((int) Math.floor(y), 4) == 0 ? config.second : config.main;
		}

		private void tree(int height) {
			boolean leaves = config.second.getBlock() != config.main.getBlock();
			BlockState leaf = config.second.hasProperty(LeavesBlock.PERSISTENT) ? config.second.setValue(LeavesBlock.PERSISTENT, true) : config.second;
			double phase = random.nextDouble() * 6;
			for (int y = -3; y <= height; y++) {
				double radius = height / 11.0 * (1 - 0.6 * y / height) + (y < 3 ? (3 - y) * 0.4 : 0);
				double sway = Math.sin(y * 0.15 + phase) - Math.sin(phase);
				for (double x = -Math.ceil(radius); x <= radius; x++) {
					for (double z = -Math.ceil(radius); z <= radius; z++) {
						if (x * x + z * z <= radius * radius + 0.4) {
							put(x + sway, y, z, random.nextInt(60) == 0 ? config.light : config.main, false);
						}
					}
				}
			}
			double topX = Math.sin(height * 0.15 + phase) - Math.sin(phase);
			int branches = 5 + random.nextInt(3);
			for (int n = 0; n < branches; n++) {
				double angle = Math.PI * 2 * n / branches + random.nextDouble();
				double from = height * (0.5 + 0.45 * n / branches);
				double length = height * 0.28 + 2;
				double x = topX * 0.7;
				double y = from;
				double z = 0;
				for (double t = 0; t < length; t += 0.7) {
					x += Math.cos(angle) * 0.6;
					z += Math.sin(angle) * 0.6;
					y += 0.35;
					put(x, y, z, config.main, false);
					put(x, y + 1, z, config.main, false);
				}
				if (leaves) {
					crown(x, y + 1, z, 3 + height / 14.0, leaf);
				}
			}
			if (leaves) {
				crown(topX, height, 0, 4 + height / 12.0, leaf);
			}
		}

		private void crown(double x, double y, double z, double radius, BlockState leaf) {
			for (double i = -Math.ceil(radius); i <= radius; i++) {
				for (double j = -Math.ceil(radius); j <= radius; j++) {
					for (double k = -Math.ceil(radius); k <= radius; k++) {
						if (i * i + j * j * 2.4 + k * k <= radius * radius * (0.75 + random.nextDouble() * 0.25)) {
							put(x + i, y + j, z + k, random.nextInt(70) == 0 ? config.light : leaf, false);
						}
					}
				}
			}
		}

		private void mushroom(int height) {
			double wide = 3.5 + height * 0.3;
			double lean = (random.nextDouble() - 0.5) * 3;
			double stem = height > 12 ? 1.5 : 0.7;
			for (int y = -2; y <= height; y++) {
				ball(lean * y * y / height / height, y, 0, stem, config.main);
			}
			double high = wide * 0.55;
			for (double i = -Math.ceil(wide); i <= wide; i++) {
				for (double k = -Math.ceil(wide); k <= wide; k++) {
					for (int j = -1; j <= high; j++) {
						double shape = (i * i + k * k) / (wide * wide) + j * j / (high * high);
						boolean rim = j == -1 && i * i + k * k > (wide - 1.6) * (wide - 1.6);
						if (shape < 1 && (j >= 0 && shape > 0.5 || rim)) {
							put(lean + i, height + j, k, random.nextInt(14) == 0 ? config.light : config.second, false);
						}
					}
				}
			}
			ball(lean, height - 0.5, 0, 1.6, config.light);
		}

		private void ribs(int height) {
			double angle = random.nextDouble() * Math.PI;
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			for (double along = -13; along <= 13; along += 0.5) {
				double size = 1 - Math.abs(along) / 22;
				double top = height * size;
				ball(cos * along, top, sin * along, 1, config.main);
				if (Math.floorMod((int) Math.floor(along), 4) == 0) {
					for (double t = 0; t <= Math.PI * 0.62; t += 0.06) {
						double out = Math.sin(t) * height * 0.62 * size;
						double y = top - (1 - Math.cos(t)) * top * 0.85;
						for (int side = -1; side <= 1; side += 2) {
							put(cos * along - sin * out * side, y, sin * along + cos * out * side, config.main, false);
							put(cos * along - sin * out * side, y - 1, sin * along + cos * out * side, config.main, false);
						}
					}
				}
			}
		}

		private void fissure(int length) {
			double angle = random.nextDouble() * Math.PI * 2;
			double x = -Math.cos(angle) * length / 2;
			double z = -Math.sin(angle) * length / 2;
			for (int n = 0; n < length * 2; n++) {
				angle += (random.nextDouble() - 0.5) * 0.35;
				x += Math.cos(angle) * 0.5;
				z += Math.sin(angle) * 0.5;
				double wide = 1.6 * Math.sin(Math.PI * (n + 1) / (length * 2 + 1)) + 0.5;
				for (int i = -3; i <= 3; i++) {
					for (int k = -3; k <= 3; k++) {
						double distance = Math.hypot(i, k);
						int y = ground(x + i, z + k) - 1;
						if (Math.abs(y) > 5) {
							continue;
						}
						if (distance <= wide) {
							put(x + i, y, z + k, Blocks.AIR.defaultBlockState(), true);
							put(x + i, y - 1, z + k, Blocks.AIR.defaultBlockState(), true);
							put(x + i, y - 2, z + k, config.second, true);
							put(x + i, y - 3, z + k, config.light, true);
						} else if (distance <= wide + 1.2) {
							for (int depth = 1; depth <= 3; depth++) {
								BlockPos pos = origin.offset((int) Math.floor(x + i + 0.5), y - depth, (int) Math.floor(z + k + 0.5));
								if (level.getBlockState(pos).getFluidState().isEmpty() && !level.getBlockState(pos).isAir()) {
									put(x + i, y - depth, z + k, config.main, true);
								}
							}
						}
					}
				}
			}
		}

		private void columns(int height) {
			int count = 4 + random.nextInt(4);
			double radius = 6 + random.nextDouble() * 5;
			for (int n = 0; n < count; n++) {
				double angle = Math.PI * 2 * n / count;
				double x = Math.cos(angle) * radius;
				double z = Math.sin(angle) * radius;
				int bottom = ground(x, z);
				int top = 3 + random.nextInt(height);
				for (int y = bottom - 2; y <= bottom + top; y++) {
					boolean cap = y == bottom || y == bottom + top && top > height / 2;
					for (int i = -2; i <= 2; i++) {
						for (int k = -2; k <= 2; k++) {
							int far = Math.max(Math.abs(i), Math.abs(k));
							if (far <= 1 || cap && Math.abs(i) + Math.abs(k) < 4) {
								put(x + i, y, z + k, cap ? config.second : config.main, false);
							}
						}
					}
				}
				if (top > height / 2) {
					put(x, bottom + top + 1, z, config.light, false);
				}
			}
		}

		/** A stem with a white head of seeds, each on its own thin ray. */
		private void dandelion(int height) {
			double leanX = (random.nextDouble() - 0.5) * 5;
			double leanZ = (random.nextDouble() - 0.5) * 5;
			for (int y = -2; y <= height; y++) {
				double t = (double) y / height;
				put(leanX * t * t, y, leanZ * t * t, config.main, false);
				if (y < 2) {
					put(leanX * t * t + 1, y, leanZ * t * t, config.main, false);
					put(leanX * t * t, y, leanZ * t * t + 1, config.main, false);
				}
			}
			ball(leanX, height, leanZ, 1, config.light);
			double radius = 3 + height / 6.0;
			int rays = (int) (radius * radius * 3.4);
			for (int n = 0; n < rays; n++) {
				// Evenly spread over a ball.
				double up = 1 - 2 * (n + 0.5) / rays;
				double around = n * 2.399963;
				double flat = Math.sqrt(1 - up * up);
				for (double far : new double[] {radius - 1, radius}) {
					put(leanX + Math.cos(around) * flat * far, height + up * far, leanZ + Math.sin(around) * flat * far, config.second, false);
				}
			}
		}

		/** A single seed that drifts high above the ground. */
		private void parasol(int height) {
			for (int y = 0; y < 5; y++) {
				put(0, height + y, 0, config.main, false);
			}
			put(0, height - 1, 0, config.light, false);
			for (int i = -4; i <= 4; i++) {
				for (int k = -4; k <= 4; k++) {
					double far = Math.hypot(i, k);
					if (far <= 4.3 && (far < 2.5 || Math.floorMod(i, 2) == 0 || Math.floorMod(k, 2) == 0)) {
						put(i, height + 5 + (far > 3 ? 1 : 0), k, config.second, false);
					}
				}
			}
		}

		/** A tree whose fruits are lanterns on chains. */
		private void lanternTree(int height) {
			tree(height);
			for (int n = 0; n < 14 + height; n++) {
				double angle = random.nextDouble() * Math.PI * 2;
				double far = 2 + random.nextDouble() * height * 0.4;
				int x = (int) Math.round(Math.clamp(Math.cos(angle) * far, -REACH, REACH));
				int z = (int) Math.round(Math.clamp(Math.sin(angle) * far, -REACH, REACH));
				int y = 4;
				while (y < height + 6 && level.getBlockState(origin.offset(x, y, z)).isAir()) {
					y++;
				}
				int chain = 1 + random.nextInt(3);
				if (level.getBlockState(origin.offset(x, y, z)).getBlock() == config.second.getBlock() && y - chain > ground(x, z) + 3) {
					for (int i = 1; i <= chain; i++) {
						put(x, y - i, z, Blocks.IRON_CHAIN.defaultBlockState(), false);
					}
					put(x, y - chain - 1, z, config.light, false);
				}
			}
		}

		/** A group of candles as thick as trees, with wax that has run down and flames on top. */
		private void candles(int height) {
			int count = 1 + random.nextInt(4);
			for (int n = 0; n < count; n++) {
				double angle = Math.PI * 2 * n / count + random.nextDouble();
				double far = n == 0 ? 0 : 3.5 + random.nextDouble() * 3;
				double x = Math.cos(angle) * far;
				double z = Math.sin(angle) * far;
				int tall = n == 0 ? height : 2 + random.nextInt(height * 2 / 3);
				double radius = 0.8 + tall / 9.0;
				int bottom = ground(x, z);
				for (int i = (int) -Math.ceil(radius) - 1; i <= radius + 1; i++) {
					for (int k = (int) -Math.ceil(radius) - 1; k <= radius + 1; k++) {
						double from = Math.hypot(i, k);
						// Outside of the wax some of it has dripped down, more at the foot.
						int top = from <= radius ? tall - (from < radius - 1 && radius > 1.5 ? 1 : 0) : from <= radius + 1 ? tall - 1 - random.nextInt(tall) : -9;
						int start = from <= radius ? -3 : top - 1 - random.nextInt(4);
						for (int y = start; y <= top; y++) {
							put(x + i, bottom + y, z + k, from <= radius ? config.main : config.second, false);
						}
					}
				}
				put(x, bottom + tall, z, Blocks.BLACKSTONE_WALL.defaultBlockState(), false);
				put(x, bottom + tall + 1, z, config.light, false);
				if (tall > 8) {
					for (int side = -1; side <= 1; side += 2) {
						put(x + side, bottom + tall + 1, z, config.light, false);
						put(x, bottom + tall + 1, z + side, config.light, false);
					}
					put(x, bottom + tall + 2, z, config.light, false);
					put(x, bottom + tall + 3, z, config.light, false);
				}
			}
		}

		/** A river that leaves its bed, flies in a bow and falls into another pool. The tall ones wind around themselves on their way. */
		private void ribbon(int height) {
			double angle = random.nextDouble() * Math.PI;
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			boolean winding = height > 28;
			double half = winding ? 9 : 10 + random.nextDouble();
			double bend = (random.nextBoolean() ? 1 : -1) * (winding ? 5 : 2 + random.nextDouble() * 2);
			double turns = winding ? 6 : 2;
			double[] ends = {ground(-half * cos, -half * sin), ground(half * cos, half * sin)};
			for (int side = 0; side < 2; side++) {
				pool((side * 2 - 1) * half * cos, (side * 2 - 1) * half * sin);
			}
			for (double t = 0; t <= 1; t += 0.12 / height) {
				double along = (t * 2 - 1) * half + (winding ? Math.sin(t * Math.PI * turns) * 2.5 : 0);
				double aside = Math.sin(t * Math.PI * turns) * bend;
				double x = along * cos - aside * sin;
				double z = along * sin + aside * cos;
				double y = Math.sin(t * Math.PI) * height + ends[0] * (1 - t) + ends[1] * t - 1;
				for (int i = -1; i <= 1; i++) {
					for (int k = -1; k <= 1; k++) {
						if (Math.abs(i) + Math.abs(k) < 2) {
							put(x + i, y, z + k, config.main, false);
						}
					}
				}
			}
		}

		/** Water with a rim of stones and a light on its floor. */
		private void pool(double x, double z) {
			for (int i = -4; i <= 4; i++) {
				for (int k = -4; k <= 4; k++) {
					double far = Math.hypot(i, k);
					int y = ground(x + i, z + k) - 1;
					if (far > 3.9 || Math.abs(y - ground(x, z)) > 6) {
						continue;
					}
					if (far <= 2.6) {
						put(x + i, y, z + k, config.main, true);
						put(x + i, y - 1, z + k, config.main, true);
						put(x + i, y - 2, z + k, far < 1 ? config.light : config.second, true);
					} else {
						put(x + i, y, z + k, config.second, true);
						put(x + i, y - 1, z + k, config.second, true);
					}
				}
			}
		}

		/** A gate of two posts and two beams, the upper one with raised ends. */
		private void torii(int height) {
			boolean along = random.nextBoolean();
			int half = height / 2 + 1;
			int top = Math.max(ground(along ? half : 0, along ? 0 : half), ground(along ? -half : 0, along ? 0 : -half)) + height;
			for (int side = -1; side <= 1; side += 2) {
				for (int i = 0; i < 4; i++) {
					double x = (along ? side * half : 0) + (i & 1);
					double z = (along ? 0 : side * half) + (i >> 1);
					int bottom = ground(x, z);
					for (int y = bottom - 3; y < top; y++) {
						put(x, y, z, y < bottom + 2 ? config.second : config.main, false);
					}
				}
			}
			for (int a = -half - 3; a <= half + 4; a++) {
				int up = a < -half - 1 || a > half + 2 ? 1 : 0;
				for (int b = -1; b <= 2; b++) {
					boolean inner = b == 0 || b == 1;
					if (inner) {
						put(along ? a : b, top + up, along ? b : a, config.main, false);
						if (a >= -half - 1 && a <= half + 2) {
							put(along ? a : b, top - 3, along ? b : a, config.main, false);
						}
					}
					put(along ? a : b, top + 1 + up, along ? b : a, config.second, false);
				}
			}
			for (int a : new int[] {-half / 2, half / 2 + 1}) {
				put(along ? a : 0, top - 4, along ? 0 : a, config.light, false);
			}
		}

		/** A block of amber, half in the ground, with somebody inside who has slept for ages. */
		private void amber(int size) {
			double turn = random.nextDouble() * Math.PI;
			double lean = (random.nextDouble() - 0.5) * 0.8;
			int middle = size / 2;
			for (int x = -size - 2; x <= size + 2; x++) {
				for (int y = -size - 2; y <= size * 3 / 2 + 2; y++) {
					for (int z = -size - 2; z <= size + 2; z++) {
						double u = Math.cos(turn) * x + Math.sin(turn) * z + lean * y;
						double v = -Math.sin(turn) * x + Math.cos(turn) * z;
						double shape = Math.pow(Math.abs(u) / size, 4) + Math.pow(Math.abs(v) / (size * 0.75), 4) + Math.pow(Math.abs(y) / (size * 1.25), 4);
						if (shape < 1 && Math.abs(u) / size + Math.abs(v) / size + Math.abs(y) / (size * 1.6) < 1.55) {
							put(x, middle + y, z, config.main, false);
						}
					}
				}
			}
			// Curled up: a bent back, a head, six thin legs and a heart that still glows.
			for (double t = -1; t <= 1; t += 0.05) {
				double u = t * size * 0.6;
				double y = middle + size * 0.45 * (1 - t * t) + 1;
				inside(turn, u, y, 0, config.second);
				inside(turn, u, y - 1, 0, config.second);
			}
			for (int i = -1; i <= 1; i++) {
				inside(turn, size * 0.6, middle + 1 + i, i, config.second);
				inside(turn, size * 0.6, middle + 1 + i, -i, config.second);
				for (int side = -1; side <= 1; side += 2) {
					for (double t = 0; t <= 1; t += 0.15) {
						inside(turn, i * size * 0.35 + t, middle + size * 0.35 - t * size * 0.5, side * (1 + Math.sin(t * Math.PI) * size * 0.35), config.second);
					}
				}
			}
			for (int i = 0; i < 2; i++) {
				inside(turn, i, middle + size * 0.2, 0, config.light);
			}
		}

		private void inside(double turn, double u, double y, double v, BlockState state) {
			double x = Math.cos(turn) * u - Math.sin(turn) * v;
			double z = Math.sin(turn) * u + Math.cos(turn) * v;
			int dx = (int) Math.floor(x + 0.5);
			int dy = (int) Math.floor(y + 0.5);
			int dz = (int) Math.floor(z + 0.5);
			if (Math.max(Math.abs(dx), Math.abs(dz)) <= REACH && level.getBlockState(origin.offset(dx, dy, dz)).getBlock() == config.main.getBlock()) {
				put(dx, dy, dz, state, true);
			}
		}

		/** A sandbank that rises from the floor of the sea to just above the water, with some shells on it. */
		private void isle(int radius) {
			int surface = level.getSeaLevel() - origin.getY();
			if (surface < 2 || surface > 40) {
				return;
			}
			double stretch = 0.7 + random.nextDouble() * 0.3;
			double phase = random.nextDouble() * 6;
			for (int x = -REACH; x <= REACH; x++) {
				for (int z = -REACH; z <= REACH; z++) {
					double angle = Math.atan2(z, x);
					double far = Math.hypot(x, z / stretch) / (radius * (1 + 0.12 * Math.sin(angle * 3 + phase)));
					int bottom = ground(x, z);
					int top = (int) Math.round(surface + 1.4 - far * far * 4 - Math.max(0, far - 1) * 14);
					for (int y = bottom - 1; y <= top; y++) {
						put(x, y, z, y < top - 2 ? config.second : config.main, false);
					}
				}
			}
			for (int n = 0; n < 2; n++) {
				int x = random.nextInt(9) - 4;
				int z = random.nextInt(9) - 4;
				int y = ground(x, z);
				if (y > surface) {
					ball(x, y, z, 1.2, Blocks.CALCITE.defaultBlockState());
					put(x, y + 1, z, config.light, true);
				}
			}
		}

		/** A shell as high as a house: turns that get smaller, one on top of the other, and a wide mouth in which it shines. */
		private void conch(int height) {
			double angle = random.nextDouble() * Math.PI * 2;
			double lean = 0.25 + random.nextDouble() * 0.2;
			double wide = height * 0.3;
			for (int n = 0; n <= 160; n++) {
				double t = n / 160.0;
				double size = wide * Math.pow(1 - t, 0.9) * 0.62 + 0.7;
				double around = angle + t * Math.PI * 7;
				double far = wide * (1 - t) * 0.5;
				double y = height * t * 0.95 + size * 0.4;
				double x = Math.cos(around) * far + Math.cos(angle) * lean * y * 0.5;
				double z = Math.sin(around) * far + Math.sin(angle) * lean * y * 0.5;
				ball(x, y, z, size, n % 8 < 3 ? config.second : config.main);
			}
			// The mouth
			double mouth = wide * 0.55;
			for (double r = 0; r <= mouth; r += 0.7) {
				for (double a = 0; a < Math.PI * 2; a += 0.25) {
					double side = Math.cos(a) * r * 0.7;
					double up = Math.sin(a) * r + mouth;
					for (double deep = 0; deep < 4; deep++) {
						double out = wide * 1.12 - deep;
						put(Math.cos(angle) * out - Math.sin(angle) * side, up, Math.sin(angle) * out + Math.cos(angle) * side,
								deep == 3 ? config.light : origin.getY() + up <= level.getSeaLevel() - 1 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), true);
					}
				}
			}
		}

		/** The pipes of an organ in a bow, hollow and with a slot near the foot. */
		private void pipes(int height) {
			double angle = random.nextDouble() * Math.PI * 2;
			int count = 5 + random.nextInt(3);
			for (int n = 0; n < count; n++) {
				double turn = angle + (n - (count - 1) / 2.0) * 0.42;
				int x = (int) Math.round(Math.cos(turn) * 10);
				int z = (int) Math.round(Math.sin(turn) * 10);
				int bottom = ground(x, z);
				int top = Math.max(4, (int) (height * (1 - Math.abs(n - (count - 1) / 2.0) / count * 1.3)));
				int slotX = Math.abs(Math.cos(turn)) > Math.abs(Math.sin(turn)) ? -(int) Math.signum(Math.cos(turn)) : 0;
				int slotZ = slotX != 0 ? 0 : -(int) Math.signum(Math.sin(turn));
				for (int y = bottom - 3; y <= bottom + top; y++) {
					int high = y - bottom;
					for (int i = -1; i <= 1; i++) {
						for (int k = -1; k <= 1; k++) {
							boolean ring = high == 1 || high == top - 1 || high == 5;
							if (i == 0 && k == 0 && high > 2) {
								if (high == 3) {
									put(x, y, z, config.light, false);
								}
							} else if (!(i == slotX && k == slotZ && (high == 3 || high == 4))) {
								put(x + i, y, z + k, ring ? config.second : config.main, false);
							}
						}
					}
				}
			}
		}

		/** A rock with great round holes, through which the wind blows. */
		private void hollow(int size) {
			double[][] holes = new double[5][];
			for (int n = 0; n < holes.length; n++) {
				double turn = random.nextDouble() * Math.PI;
				holes[n] = new double[] {Math.cos(turn), Math.sin(turn), (random.nextDouble() - 0.5) * size, size * (0.15 + 0.22 * n), 1.4 + random.nextDouble() * 1.8};
			}
			for (int x = -size; x <= size; x++) {
				for (int z = -size; z <= size; z++) {
					for (int y = -4; y <= size * 1.5; y++) {
						double high = Math.max(0, y) / (size * 1.5);
						double radius = size * (0.86 - 0.5 * high * high) * (1 + 0.1 * Math.sin(y * 0.9 + x * 0.3));
						if (x * x + z * z > radius * radius) {
							continue;
						}
						boolean open = false;
						boolean rim = false;
						for (double[] hole : holes) {
							double aside = -hole[1] * x + hole[0] * z - hole[2] * 0.6;
							double far = Math.hypot(aside, y - hole[3]);
							open |= far < hole[4];
							rim |= far < hole[4] + 1;
						}
						if (!open) {
							put(x, y, z, rim ? random.nextInt(24) == 0 ? config.light : config.second : config.main, false);
						}
					}
				}
			}
		}

		/** A small moon that has fallen down, in the crater it has made. */
		private void moon(int radius) {
			int crater = radius + 4;
			for (int x = -crater - 2; x <= crater + 2; x++) {
				for (int z = -crater - 2; z <= crater + 2; z++) {
					double far = Math.hypot(x, z);
					int y = ground(x, z);
					if (Math.abs(y) > 8 || far > crater + 2) {
						continue;
					}
					if (far > crater - 1) {
						put(x, y, z, Blocks.SNOW_BLOCK.defaultBlockState(), false);
					} else {
						int depth = (int) Math.round(2.5 * (1 - far * far / (crater * crater)));
						for (int i = 1; i <= depth; i++) {
							put(x, y - i, z, Blocks.AIR.defaultBlockState(), true);
						}
						put(x, y - depth - 1, z, Blocks.PACKED_ICE.defaultBlockState(), true);
					}
				}
			}
			double[][] spots = new double[7][];
			for (int n = 0; n < spots.length; n++) {
				double up = random.nextDouble() * 1.6 - 0.6;
				double turn = random.nextDouble() * Math.PI * 2;
				double flat = Math.sqrt(Math.max(0, 1 - up * up));
				spots[n] = new double[] {Math.cos(turn) * flat * radius, up * radius, Math.sin(turn) * flat * radius, 1 + random.nextDouble() * radius * 0.35};
			}
			for (int x = -radius; x <= radius; x++) {
				for (int y = -radius; y <= radius; y++) {
					for (int z = -radius; z <= radius; z++) {
						double far = Math.sqrt(x * x + y * y + z * z);
						if (far > radius + 0.3) {
							continue;
						}
						boolean spot = false;
						for (double[] s : spots) {
							spot |= Math.sqrt((x - s[0]) * (x - s[0]) + (y - s[1]) * (y - s[1]) + (z - s[2]) * (z - s[2])) < s[3];
						}
						if (!(spot && far > radius - 0.7)) {
							put(x, y + radius - 3, z, spot ? config.second : random.nextInt(9) == 0 ? config.light : config.main, true);
						}
					}
				}
			}
		}

		/** A sickle that stands in the snow with its horns up. */
		private void crescent(int radius) {
			double angle = random.nextDouble() * Math.PI;
			double tilt = (random.nextDouble() - 0.5) * 0.9;
			for (double u = -radius; u <= radius; u += 0.5) {
				for (double y = -radius; y <= radius; y += 0.5) {
					double x = Math.cos(tilt) * u - Math.sin(tilt) * y;
					double h = Math.sin(tilt) * u + Math.cos(tilt) * y;
					double inner = Math.hypot(x, h - radius * 0.42);
					if (Math.hypot(x, h) > radius || inner < radius * 0.8) {
						continue;
					}
					double thick = Math.min(2.2, (inner - radius * 0.8) * 0.5 + 0.4);
					for (double k = -thick; k <= thick; k += 0.5) {
						put(Math.cos(angle) * u - Math.sin(angle) * k, y + radius - 3, Math.sin(angle) * u + Math.cos(angle) * k,
								random.nextInt(60) == 0 ? config.light : inner < radius * 0.88 ? config.second : config.main, false);
					}
				}
			}
		}

		/** An island of folded paper: ridges and valleys in straight lines, printed along the folds. It floats. */
		private void folds(int radius) {
			int surface = level.getSeaLevel() - origin.getY();
			double angle = random.nextDouble() * Math.PI;
			double fold = 5 + random.nextInt(2);
			for (int x = -REACH; x <= REACH; x++) {
				for (int z = -REACH; z <= REACH; z++) {
					double u = Math.cos(angle) * x + Math.sin(angle) * z;
					double v = -Math.sin(angle) * x + Math.cos(angle) * z;
					// A sheet with four straight edges and cut corners
					double edge = Math.min(radius - Math.abs(u), Math.min(radius * 0.75 - Math.abs(v), radius * 1.35 - Math.abs(u) - Math.abs(v)));
					if (edge < 0) {
						continue;
					}
					double wave = Math.abs(Math.floorMod((int) Math.round(u * 16), (int) (fold * 32)) / 16.0 - fold) / fold;
					int top = surface + (int) Math.round(wave * 5 + 0.4);
					for (int y = surface - 1; y <= top; y++) {
						put(x, y, z, y == top && (wave > 0.86 || edge < 1) ? config.second : config.main, true);
					}
					if (wave < 0.1 && edge > 2 && random.nextInt(14) == 0) {
						put(x, top, z, config.light, true);
					}
				}
			}
		}

		/** A crane of folded paper as big as a house, at sea or on land. */
		private void crane(int size) {
			int bottom = Math.max(level.getSeaLevel() - origin.getY(), ground(0, 0));
			double angle = random.nextDouble() * Math.PI * 2;
			for (double along = -size; along <= size; along += 0.4) {
				for (double side = -size; side <= size; side += 0.4) {
					double far = Math.abs(side) / size;
					// Wings that rise and get narrower
					if (Math.abs(along) < size * 0.42 * (1 - far) + 0.5 && far < 0.98) {
						double y = size * (0.42 + far * 0.62) - Math.abs(along) * 0.25;
						part(angle, along, bottom + y, side, far > 0.8 ? config.second : config.main);
					}
				}
				// The body, a boat with a sharp keel
				double wide = size * 0.24 * (1 - Math.abs(along) / (size * 0.6));
				for (double side = -wide; side <= wide; side += 0.5) {
					for (double y = Math.abs(side) * 1.4; y < size * 0.45; y += 0.6) {
						part(angle, along, bottom + y, side, config.main);
					}
				}
			}
			for (double t = 0; t <= 1; t += 0.03) {
				double thick = 1.1 * (1 - t) + 0.3;
				for (double side = -thick; side <= thick; side += 0.5) {
					for (double up = 0; up < 1 + thick * 1.4; up += 0.5) {
						part(angle, size * (0.35 + t * 0.5), bottom + size * (0.25 + t * 0.95) + up, side, config.main);
						part(angle, -size * (0.35 + t * 0.62), bottom + size * (0.25 + t * 0.75) + up, side, config.main);
					}
				}
				// The head looks down.
				if (t < 0.5) {
					part(angle, size * (0.86 + t * 0.5), bottom + size * (1.2 - t * 0.5), 0, config.second);
					part(angle, size * (0.86 + t * 0.5), bottom + size * (1.2 - t * 0.5) + 1, 0, t < 0.1 ? config.light : config.second);
				}
			}
		}

		private void part(double angle, double along, double y, double side, BlockState state) {
			put(Math.cos(angle) * along - Math.sin(angle) * side, y, Math.sin(angle) * along + Math.cos(angle) * side, state, false);
		}

		/** A hand of roots that comes out of the bog, the fingers half closed around a light. */
		private void hand(int size) {
			double angle = random.nextDouble() * Math.PI * 2;
			for (int y = -5; y < size * 0.4; y++) {
				double wide = size * (0.1 + Math.max(0, y) * 0.35 / size);
				for (double side = -wide; side <= wide; side += 0.7) {
					ball(Math.sin(angle) * side, y, -Math.cos(angle) * side, 1, random.nextInt(4) == 0 ? config.second : config.main);
				}
			}
			for (int n = 0; n < 5; n++) {
				boolean thumb = n == 4;
				double side = thumb ? size * 0.22 : (n - 1.5) * size * 0.17;
				double x = Math.sin(angle) * side;
				double z = -Math.cos(angle) * side;
				double y = size * (thumb ? 0.18 : 0.38);
				double out = thumb ? 0.9 : (n - 1.5) * 0.16;
				double long_ = size * (thumb ? 0.45 : n == 1 || n == 2 ? 0.72 : 0.6);
				for (double t = 0; t <= 1; t += 0.6 / long_) {
					double bend = t * t * 1.9;
					y += Math.cos(bend) * 0.6;
					x += (Math.cos(angle) * Math.sin(bend) + Math.sin(angle) * out * (1 - t)) * 0.6;
					z += (Math.sin(angle) * Math.sin(bend) - Math.cos(angle) * out * (1 - t)) * 0.6;
					boolean joint = Math.abs(t - 0.45) < 0.05;
					ball(x, y, z, (1 - t) * size * 0.03 + (joint ? 1.1 : 0.6), t > 0.9 ? Blocks.BONE_BLOCK.defaultBlockState() : joint ? config.second : config.main);
				}
			}
			ball(Math.cos(angle) * size * 0.16, size * 0.5, Math.sin(angle) * size * 0.16, 1, config.light);
			for (int n = 0; n < 6; n++) {
				double way = n * Math.PI / 3 + random.nextDouble();
				for (double t = 0; t < size * 0.5; t += 0.7) {
					ball(Math.cos(way) * (1 + t), 1.6 - t * 0.5 + Math.sin(t) * 0.6, Math.sin(way) * (1 + t), 0.6, config.second);
				}
			}
		}

		/** The kettle of a witch on three feet, full of brew. */
		private void kettle(int radius) {
			double middle = radius + 1.6;
			for (int x = -radius - 1; x <= radius + 1; x++) {
				for (int z = -radius - 1; z <= radius + 1; z++) {
					for (int y = 0; y <= radius * 1.7 + 2; y++) {
						double far = Math.sqrt(x * x + z * z + (y - middle) * (y - middle));
						double flat = Math.hypot(x, z);
						boolean rim = y >= middle + radius * 0.6 && y < middle + radius * 0.6 + 1;
						if (rim && flat < radius + 1 && flat > radius - 1.2) {
							put(x, y, z, config.main, true);
						} else if (y < middle + radius * 0.6 && far < radius + 0.4) {
							put(x, y, z, far > radius - 1 ? random.nextInt(40) == 0 ? config.light : config.main : y > middle + radius * 0.35 ? Blocks.AIR.defaultBlockState()
									: y > middle + radius * 0.35 - 2 ? config.second : config.light, true);
						}
					}
				}
			}
			for (int n = 0; n < 3; n++) {
				double angle = n * Math.PI * 2 / 3 + 0.4;
				double x = Math.cos(angle) * radius * 0.7;
				double z = Math.sin(angle) * radius * 0.7;
				for (int y = ground(x, z) - 1; y < middle - radius * 0.4; y++) {
					ball(x, y, z, 0.8, config.main);
				}
			}
			for (int n = 0; n < 4; n++) {
				put(random.nextInt(radius) - radius / 2.0, middle + radius * 0.6 + 1 + random.nextInt(4), random.nextInt(radius) - radius / 2.0, config.second, false);
			}
		}

		/** A tree that is an antler: a bent rod with tines on its outer side, sometimes a pair. */
		private void antler(int height) {
			double angle = random.nextDouble() * Math.PI * 2;
			int rods = height > 20 || random.nextInt(3) == 0 ? 2 : 1;
			for (int n = 0; n < rods; n++) {
				double way = angle + n * Math.PI;
				double x = rods == 1 ? 0 : Math.cos(way) * 1.5;
				double z = rods == 1 ? 0 : Math.sin(way) * 1.5;
				double y = -3;
				int tine = 0;
				double reach = Math.min(0.55, 9.0 / height);
				for (double t = 0; t <= 1; t += 0.6 / height) {
					double lean = Math.cos(t * Math.PI * 1.1) * reach;
					x += Math.cos(way) * lean * 0.6;
					z += Math.sin(way) * lean * 0.6;
					y += 0.6;
					ball(x, y, z, (1 - t) * height * 0.045 + 0.5, t < 0.16 ? config.second : config.main);
					if (t > 0.24 + tine * 0.17 && t < 0.96) {
						tine++;
						double turn = way + (tine % 2 == 0 ? 0.5 : -0.5) + (random.nextDouble() - 0.5) * 0.4;
						double long_ = height * (0.34 - tine * 0.03);
						double tx = x;
						double ty = y;
						double tz = z;
						for (double k = 0; k <= 1; k += 0.6 / long_) {
							double up = 0.25 + k * 1.1;
							tx += Math.cos(turn) * Math.cos(up) * 0.6;
							tz += Math.sin(turn) * Math.cos(up) * 0.6;
							ty += Math.sin(up) * 0.6;
							ball(tx, ty, tz, (1 - k) * height * 0.025 + 0.3, config.main);
						}
						if (random.nextInt(4) == 0) {
							// A nest with a light in it
							ball(tx, ty + 1, tz, 1, config.second);
							put(tx, ty + 2, tz, config.light, true);
						}
					}
				}
			}
		}

		/** The standard of a khan: a pole with a crossbeam from which threads as wide as sails hang. */
		private void standard(int height) {
			boolean along = random.nextBoolean();
			for (int y = -3; y <= height + 2; y++) {
				put(0, y, 0, config.main, false);
			}
			int half = 3 + height / 6;
			for (int a = -half; a <= half; a++) {
				put(along ? a : 0, height, along ? 0 : a, config.main, false);
				if (a != 0) {
					int long1 = height / 3 + random.nextInt(height / 3) + (half - Math.abs(a)) / 2;
					for (int y = 1; y <= long1; y++) {
						put(along ? a : 0, height - y, along ? 0 : a, Math.floorMod(a, 2) == 0 ? config.second : config.light, false);
					}
				}
			}
			ball(0, height + 3, 0, 1, config.second);
		}

		private void reeds(int height) {
			for (int n = 0; n < 12; n++) {
				int x = random.nextInt(11) - 5;
				int z = random.nextInt(11) - 5;
				int bottom = ground(x, z);
				if (Math.abs(bottom) < 6) {
					int top = 2 + random.nextInt(height);
					for (int y = 0; y < top; y++) {
						put(x, bottom + y, z, config.main, false);
					}
					put(x, bottom + top, z, config.light, false);
				}
			}
		}
	}
}
