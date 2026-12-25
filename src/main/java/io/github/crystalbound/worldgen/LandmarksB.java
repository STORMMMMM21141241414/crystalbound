package io.github.crystalbound.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Landmarks of Dream Meadow, Gravewood, Idol Jungle and Bubble Marsh. */
record LandmarksB(WorldGenLevel level, BlockPos origin, LandmarkFeature.Config config, RandomSource random) {
	private static final int REACH = 15;

	void place(int size) {
		switch (config.shape()) {
			case SLEEPER -> sleeper(size);
			case CLOUD -> cloud(size);
			case DOOR_TREE -> doorTree(size);
			case GRAVE -> grave(size);
			case IDOL -> idol(size);
			case TOTEM -> totem(size);
			case BUBBLE -> bubble(size);
			case FOAM -> foam(size);
			default -> throw new IllegalStateException(config.shape() + " is not one of these");
		}
	}

	private static BlockState of(Block block) {
		return block.defaultBlockState();
	}

	private static BlockState leaves(Block block) {
		return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	}

	private void put(double x, double y, double z, BlockState state, boolean replaceSolid) {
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

	private void ball(double x, double y, double z, double radius, BlockState state) {
		egg(x, y, z, radius, radius, radius, state);
	}

	private void egg(double x, double y, double z, double rx, double ry, double rz, BlockState state) {
		for (double i = -Math.ceil(rx); i <= rx; i++) {
			for (double j = -Math.ceil(ry); j <= ry; j++) {
				for (double k = -Math.ceil(rz); k <= rz; k++) {
					if (i * i / (rx * rx) + j * j / (ry * ry) + k * k / (rz * rz) <= 1.05) {
						put(x + i, y + j, z + k, state, true);
					}
				}
			}
		}
	}

	private int ground(double x, double z) {
		int dx = Math.clamp(Math.round(x), -REACH, REACH);
		int dz = Math.clamp(Math.round(z), -REACH, REACH);
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + dx, origin.getZ() + dz) - origin.getY();
	}

	/** Turned by quarters, so that faces and doors stay straight. */
	private record Turn(double cos, double sin) {
		static Turn quarter(RandomSource random) {
			double angle = random.nextInt(4) * Math.PI / 2;
			return new Turn(Math.round(Math.cos(angle)), Math.round(Math.sin(angle)));
		}

		double x(double side, double front) {
			return cos * side - sin * front;
		}

		double z(double side, double front) {
			return sin * side + cos * front;
		}
	}

	private void put(Turn turn, double side, double y, double front, BlockState state) {
		put(turn.x(side, front), y, turn.z(side, front), state, true);
	}

	/** A giant asleep in the meadow under a quilt. The head lies on a pillow. */
	private void sleeper(int half) {
		Turn turn = Turn.quarter(random);
		double floor = Math.min(ground(turn.x(0, -half * 0.6), turn.z(0, -half * 0.6)), Math.min(0, ground(turn.x(0, half * 0.6), turn.z(0, half * 0.6)))) - 1;
		double wide = half * 0.42;
		for (int along = -half; along <= half * 0.42; along++) {
			double t = (along + half) / (half * 1.42);
			// Feet, a dent at the knees, and a belly
			double high = t < 0.12 ? half * 0.42 : half * (0.24 + 0.36 * Math.sin(Math.max(0, t - 0.15) / 0.85 * Math.PI));
			for (double side = -Math.floor(wide); side <= wide; side++) {
				double top = high * Math.sqrt(Math.max(0, 1 - side * side / (wide * wide + 1)));
				for (double y = -5; y <= top; y++) {
					boolean seam = Math.floorMod(along, 5) == 0 || Math.floorMod((int) side, 5) == 0;
					boolean patch = (Math.floorDiv(along, 5) + Math.floorDiv((int) side, 5)) % 2 == 0;
					put(turn, side, floor + y, along, seam ? of(Blocks.WHITE_WOOL) : patch ? config.main() : config.second());
				}
			}
		}
		BlockState skin = of(Blocks.CALCITE);
		double at = Math.round(half * 0.74);
		double r = half * 0.34;
		for (double side = -Math.floor(r + 2); side <= r + 2; side++) {
			for (double front = -Math.floor(r); front <= r + 0.5; front++) {
				for (double y = -4; y < 1.6; y++) {
					put(turn, side, floor + y, at + front, of(Blocks.WHITE_WOOL));
				}
			}
		}
		double middle = Math.round(floor + 1 + r * 0.7);
		egg(turn.x(0, at), middle, turn.z(0, at), r, r, r, skin);
		// Its hair is moss with flowers
		int far = (int) Math.ceil(r + 1);
		for (int side = -far; side <= far; side++) {
			for (int front = 0; front <= far; front++) {
				for (int y = -far; y <= far; y++) {
					double away = Math.sqrt(side * side + front * front + y * y);
					if (away <= r + 1.1 && away > r - 0.4 && front > r * 0.45) {
						put(turn, side, middle + y, at + front, random.nextInt(7) == 0 ? leaves(Blocks.FLOWERING_AZALEA_LEAVES) : of(Blocks.MOSS_BLOCK));
					}
				}
			}
		}
		// The face looks up: closed eyes, cheeks, a nose and a smile
		for (int s = -1; s <= 1; s += 2) {
			for (int n = 1; n < 4; n++) {
				face(turn, s * n, at + (n == 2 ? 0 : 1), middle, r, of(Blocks.GRAY_CONCRETE));
			}
			face(turn, s * 3, at - 1, middle, r, of(Blocks.PINK_CONCRETE));
		}
		for (int n = -1; n <= 1; n++) {
			face(turn, n, at - 2 - (n == 0 ? 1 : 0), middle, r, of(Blocks.GRAY_CONCRETE));
		}
		put(turn, 0, middle + r, at - 1, skin);
		put(turn, 0, middle + r + 1, at - 1, skin);
		// A hand on the quilt, and dreams above the head
		egg(turn.x(wide * 0.5, -1), floor + half * 0.52, turn.z(wide * 0.5, -1), 1.6, 1, 1.6, skin);
		for (int n = 0; n < 3; n++) {
			put(turn, 1 + n * 2, middle + r + 4 + n * 3, at + n, config.light());
		}
	}

	/** Colours the topmost block of the head at a spot. */
	private void face(Turn turn, double side, double front, double middle, double r, BlockState state) {
		int x = (int) Math.floor(turn.x(side, front) + 0.5);
		int z = (int) Math.floor(turn.z(side, front) + 0.5);
		if (Math.max(Math.abs(x), Math.abs(z)) > REACH) {
			return;
		}
		for (int y = (int) Math.ceil(r) + 1; y > 0; y--) {
			if (!level.getBlockState(origin.offset(x, (int) Math.floor(middle + y + 0.5), z)).isAir()) {
				put(x, middle + y, z, state, true);
				return;
			}
		}
	}

	/** A cloud with lights on chains. */
	private void cloud(int size) {
		double y = 15 + random.nextInt(10);
		double angle = random.nextDouble() * Math.PI;
		for (int n = -2; n <= 2; n++) {
			double r = size * (1 - Math.abs(n) * 0.24) * 0.62;
			double x = Math.cos(angle) * n * size * 0.55;
			double z = Math.sin(angle) * n * size * 0.55;
			for (double i = -Math.ceil(r); i <= r; i++) {
				for (double j = -1; j <= r; j++) {
					for (double k = -Math.ceil(r); k <= r; k++) {
						if (i * i + j * j * 1.4 + k * k <= r * r) {
							put(x + i, y + j, z + k, j < 0 ? config.second() : config.main(), false);
						}
					}
				}
			}
		}
		for (int n = 0; n < 4; n++) {
			double x = Math.cos(angle) * (n - 1.5) * size * 0.6;
			double z = Math.sin(angle) * (n - 1.5) * size * 0.6;
			int long_ = 3 + random.nextInt(5);
			for (int i = 2; i < 2 + long_; i++) {
				put(x, y - i, z, of(Blocks.IRON_CHAIN), false);
			}
			put(x, y - 2 - long_, z, config.light(), false);
		}
	}

	/** A dead tree with a door in its trunk that is far too large. */
	private void doorTree(int height) {
		Turn turn = Turn.quarter(random);
		double r = 2.6 + height / 14.0;
		double leanX = (random.nextDouble() - 0.5) * 0.24;
		double leanZ = (random.nextDouble() - 0.5) * 0.24;
		int door = 6 + height / 8;
		for (int y = -5; y <= height; y++) {
			double t = Math.max(0, (double) y / height);
			double radius = r * (1 - t * 0.62) + Math.max(0, 1.6 - Math.max(0, y) * 0.5);
			double lean = Math.max(0, y - door);
			for (double x = -Math.ceil(radius); x <= radius; x++) {
				for (double z = -Math.ceil(radius); z <= radius; z++) {
					if (x * x + z * z <= radius * radius + 0.4) {
						put(x + leanX * lean, y, z + leanZ * lean, config.main(), true);
					}
				}
			}
		}
		// The door with its frame stands a little out of the bark.
		double front = -Math.floor(r + 0.7);
		for (int side = -3; side <= 3; side++) {
			for (int y = -2; y <= door + 1; y++) {
				if (y > door && Math.abs(side) > 1) {
					continue;
				}
				boolean frame = Math.abs(side) == 3 || y > door - 1;
				for (double deep = 0; deep < r; deep++) {
					put(turn, side, y, front + deep, frame ? of(random.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLED_DEEPSLATE)
							: side == 0 || y == door / 2 ? of(Blocks.STRIPPED_DARK_OAK_WOOD) : config.second());
				}
			}
		}
		put(turn, 2, door / 2 + 1, front - 1, of(Blocks.GOLD_BLOCK));
		put(turn, -1, door - 2, front, of(Blocks.SHROOMLIGHT));
		put(turn, 1, door - 2, front, of(Blocks.SHROOMLIGHT));
		for (int side = -2; side <= 2; side++) {
			put(turn, side, 0, front - 1, of(Blocks.COBBLED_DEEPSLATE));
		}
		// Bare branches with lanterns
		int branches = 5 + random.nextInt(3);
		for (int n = 0; n < branches; n++) {
			double angle = n * Math.PI * 2 / branches + random.nextDouble() * 0.7;
			double y = height * (0.55 + 0.45 * n / branches);
			double lean = Math.max(0, y - door);
			double x = leanX * lean;
			double z = leanZ * lean;
			double long_ = 6 + random.nextInt(6);
			double up = 0.2 + random.nextDouble() * 0.6;
			for (double t = 0; t <= 1; t += 0.6 / long_) {
				x += Math.cos(angle) * 0.6;
				z += Math.sin(angle) * 0.6;
				y += up * (1 - t * 1.5) * 0.6;
				// Crooked
				angle += (random.nextDouble() - 0.5) * 0.35;
				branch(x, y, z, t < 0.35);
				if (t > 0.5 && random.nextInt(4) == 0) {
					double turned = angle + (random.nextBoolean() ? 1 : -1);
					for (int k = 1; k < 5; k++) {
						branch(x + Math.cos(turned) * 0.8 * k, y + 0.5 * k, z + Math.sin(turned) * 0.8 * k, false);
					}
				}
			}
			if (n % 2 == 0) {
				put(x, y - 1, z, config.light(), false);
			}
		}
		// Small graves grow out of the roots.
		for (int n = 0; n < 3; n++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double far = r + 4 + random.nextInt(4);
			double x = Math.cos(angle) * far;
			double z = Math.sin(angle) * far;
			int y = ground(x, z);
			put(x, y, z, of(Blocks.POLISHED_ANDESITE), false);
			put(x, y + 1, z, of(Blocks.ANDESITE_WALL), false);
		}
	}

	private void branch(double x, double y, double z, boolean thick) {
		if (thick) {
			ball(x, y, z, 1, config.main());
		} else {
			put(x, y, z, config.main(), false);
		}
	}

	/** A gravestone like a house, half sunk and crooked, with its bed in front. */
	private void grave(int height) {
		Turn turn = Turn.quarter(random);
		int wide = height / 3;
		int bed = -height / 2 - 3;
		double lean = (random.nextDouble() - 0.5) * 0.3;
		double back = random.nextDouble() * 0.2;
		for (int side = -wide; side <= wide; side++) {
			for (int front = bed; front < 0; front++) {
				int y = ground(turn.x(side, front), turn.z(side, front));
				boolean rim = Math.abs(side) == wide || front == bed;
				put(turn, side, y - 1, front, rim ? config.second() : of(Blocks.COARSE_DIRT));
				if (rim) {
					put(turn, side, y, front, Math.abs(side) == wide && Math.floorMod(front, 4) == 0 ? config.light() : of(Blocks.STONE_BRICK_SLAB));
				} else if (random.nextInt(6) == 0) {
					put(turn, side, y, front, of(random.nextBoolean() ? Blocks.WITHER_ROSE : Blocks.DEAD_BUSH));
				}
			}
			for (int y = -5; y <= height; y++) {
				double arc = y - (height - wide);
				if (arc > 0 && arc * arc + side * side > (wide + 0.3) * (wide + 0.3)) {
					continue;
				}
				for (int deep = 0; deep < 3; deep++) {
					boolean edge = Math.abs(side) == wide || arc > 0 && arc * arc + side * side > (wide - 0.9) * (wide - 0.9);
					boolean cross = deep != 1 && (side == 0 && y > height * 0.4 && y < height * 0.9 || Math.abs(side) <= Math.max(1, wide - 2) && y == Math.round(height * 0.72));
					boolean writing = deep != 1 && Math.abs(side) <= wide - 2 && y > 1 && y < height * 0.38 && y % 2 == 0;
					put(turn, side + y * lean, y, deep + y * back, cross ? of(Blocks.GOLD_BLOCK) : writing ? of(Blocks.POLISHED_DEEPSLATE) : edge || random.nextInt(5) == 0 ? config.second() : config.main());
				}
			}
		}
	}

	/** The head of a god that looks out of the ground. */
	private void idol(int height) {
		Turn turn = Turn.quarter(random);
		int half = height * 2 / 5;
		int front = -half;
		for (int side = -half; side <= half; side++) {
			for (int deep = -half; deep <= half; deep++) {
				for (int y = -6; y <= height; y++) {
					// Straight walls with rounded edges, narrower at the top
					double cut = Math.max(0, y - height * 0.72) * 0.7;
					if (Math.abs(side) + Math.abs(deep) <= half * 1.72 - cut && Math.max(Math.abs(side), Math.abs(deep)) <= half - cut * 0.4) {
						put(turn, side, y, deep, rock());
					}
				}
			}
		}
		BlockState smooth = of(Blocks.POLISHED_ANDESITE);
		BlockState dark = of(Blocks.BLACKSTONE);
		int eye = (int) Math.round(height * 0.52);
		for (int side = -half + 1; side <= half - 1; side++) {
			put(turn, side, eye + 2, front - 1, smooth);
			put(turn, side, eye + 3, front - 1, smooth);
			if (Math.abs(side) < half - 1) {
				put(turn, side, eye + 2, front - 2, smooth);
				// Mouth with teeth
				put(turn, side, eye - 5, front, dark);
				put(turn, side, eye - 4, front, Math.floorMod(side, 2) == 0 ? of(Blocks.QUARTZ_BLOCK) : dark);
				put(turn, side, eye - 3, front - 1, smooth);
				put(turn, side, eye - 6, front - 1, smooth);
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			for (int side = 1; side <= Math.max(2, half - 2); side++) {
				for (int y = eye; y <= eye + 1; y++) {
					put(turn, s * side, y, front, side == 1 + (half - 2) / 2 ? config.light() : dark);
				}
			}
			// Ears with rings of jade
			for (int y = eye - 4; y <= eye + 3; y++) {
				for (int deep = -1; deep <= 2; deep++) {
					put(turn, s * (half + 1), y, deep, y == eye - 4 ? of(Blocks.EMERALD_BLOCK) : rock());
				}
			}
		}
		for (int y = eye - 1; y <= eye + 2; y++) {
			for (int deep = 1; deep <= (y < eye + 1 ? 3 : 2); deep++) {
				put(turn, 0, y, front - deep, smooth);
			}
		}
		put(turn, -1, eye - 1, front - 1, smooth);
		put(turn, 1, eye - 1, front - 1, smooth);
		// The crown, with a jewel, and what grows out of it
		int top = (int) Math.round(height * 0.8);
		for (int side = -half; side <= half; side++) {
			for (int deep = -half; deep <= half; deep++) {
				if (Math.max(Math.abs(side), Math.abs(deep)) == half && Math.abs(side) + Math.abs(deep) < half * 1.8) {
					put(turn, side, top, deep, of(Blocks.CHISELED_STONE_BRICKS));
					put(turn, side, top + 1, deep, of(Math.floorMod(side + deep, 2) == 0 ? Blocks.GOLD_BLOCK : Blocks.CHISELED_STONE_BRICKS));
				}
			}
		}
		put(turn, 0, top, front - 1, of(Blocks.EMERALD_BLOCK));
		put(turn, 0, top + 1, front - 1, of(Blocks.EMERALD_BLOCK));
		for (int n = 0; n < 7; n++) {
			double side = random.nextInt(half * 2 - 1) - half + 1;
			double deep = random.nextInt(half * 2 - 1) - half + 1;
			egg(turn.x(side, deep), height, turn.z(side, deep), 1.6, 0.8, 1.6, config.second());
		}
		egg(turn.x(1, 1), height + 4, turn.z(1, 1), 3, 1.6, 3, leaves(Blocks.JUNGLE_LEAVES));
		for (int y = 0; y < 5; y++) {
			put(turn, 1, height + y, 1, of(Blocks.JUNGLE_WOOD));
		}
	}

	private BlockState rock() {
		int n = random.nextInt(12);
		return n == 0 ? config.second() : n < 5 ? of(Blocks.STONE_BRICKS) : config.main();
	}

	/** Three to five heads on top of each other, each with another colour. */
	private void totem(int heads) {
		Turn turn = Turn.quarter(random);
		Block[][] colors = {{Blocks.ORANGE_TERRACOTTA, Blocks.SHROOMLIGHT}, {Blocks.CYAN_TERRACOTTA, Blocks.SEA_LANTERN}, {Blocks.YELLOW_TERRACOTTA, Blocks.OCHRE_FROGLIGHT}, {Blocks.LIME_TERRACOTTA, Blocks.VERDANT_FROGLIGHT}};
		int first = random.nextInt(4);
		for (int n = 0; n < heads; n++) {
			int y0 = n * 6 - 1;
			BlockState paint = of(colors[(first + n) % 4][0]);
			BlockState shine = of(colors[(first + n) % 4][1]);
			BlockState other = of(colors[(first + n + 1) % 4][0]);
			for (int side = -2; side <= 2; side++) {
				for (int deep = -2; deep <= 2; deep++) {
					for (int y = n == 0 ? -4 : 0; y < 6; y++) {
						if (y < 5 || Math.abs(side) < 2 && Math.abs(deep) < 2) {
							put(turn, side, y0 + y, deep, y == 4 ? paint : config.main());
						}
					}
				}
			}
			for (int s = -1; s <= 1; s += 2) {
				put(turn, s, y0 + 3, -2, shine);
				for (int y = 1; y < 4; y++) {
					put(turn, s * 3, y0 + y, 0, n % 2 == 0 ? config.second() : paint);
				}
				if (n == heads / 2) {
					// Wings
					for (int far = 3; far < 8; far++) {
						for (int y = 0; y < 3; y++) {
							put(turn, s * far, y0 + 3 - y + (far - 3) / 2, 0, y == 0 ? paint : other);
						}
					}
				}
			}
			put(turn, 0, y0 + 2, -3, config.second());
			put(turn, 0, y0 + 1, -3, paint);
			for (int side = -1; side <= 1; side++) {
				put(turn, side, y0, -2, side == 0 ? shine : of(Blocks.BLACKSTONE));
			}
		}
		// Feathers on the top
		for (int side = -1; side <= 1; side++) {
			for (int y = 0; y < 4 - Math.abs(side); y++) {
				put(turn, side * (y > 1 ? 2 : 1), heads * 6 - 1 + y, 0, of(colors[(first + side + 4) % 4][0]));
			}
		}
	}

	/** A bubble with a small land in it, above a trail of others. */
	private void bubble(int r) {
		int y = r + 4 + random.nextInt(14);
		int floor = -(int) Math.round(r * 0.2);
		for (int x = -r; x <= r; x++) {
			for (int z = -r; z <= r; z++) {
				for (int k = -r; k <= r; k++) {
					double far = Math.sqrt(x * x + z * z + k * k);
					int under = floor - k;
					if (far <= r + 0.2 && far > r - 0.8) {
						put(x, y + k, z, x < -r * 0.3 && k > r * 0.45 && z < 0 ? config.second() : config.main(), false);
					} else if (far <= r - 0.8 && under >= 0 && Math.hypot(x, z) < r - 1.4 - under * 0.9) {
						put(x, y + k, z, of(under == 0 ? Blocks.GRASS_BLOCK : under == 1 ? Blocks.DIRT : Blocks.STONE), true);
					}
				}
			}
		}
		int top = y + floor + 1;
		int kind = random.nextInt(4);
		if (kind == 0) {
			// A house
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					for (int k = 0; k < 3; k++) {
						put(x, top + k, z, of(k == 2 ? Blocks.BRICKS : x == 0 && z == -1 && k == 0 ? Blocks.AIR : Blocks.OAK_PLANKS), true);
					}
				}
			}
			put(0, top + 3, 0, of(Blocks.BRICK_SLAB), true);
		} else if (kind == 1) {
			// A mountain with snow
			int high = (int) (r * 0.8);
			for (int k = 0; k < high; k++) {
				int wide = (int) Math.round((high - k) * 0.5);
				for (int x = -wide; x <= wide; x++) {
					for (int z = -wide; z <= wide; z++) {
						if (Math.abs(x) + Math.abs(z) < wide * 1.5 + 0.5) {
							put(x, top + k, z, of(k > r * 0.4 ? Blocks.SNOW_BLOCK : Blocks.STONE), true);
						}
					}
				}
			}
		} else if (kind == 2) {
			tree(0, top, 0, r / 2, Blocks.CHERRY_WOOD, Blocks.CHERRY_LEAVES);
		} else {
			// A pyramid
			int high = r / 2;
			for (int k = 0; k < high; k++) {
				for (int x = k + 1 - high; x < high - k; x++) {
					for (int z = k + 1 - high; z < high - k; z++) {
						put(x, top + k, z, of(k == high - 1 ? Blocks.GOLD_BLOCK : Blocks.SANDSTONE), true);
					}
				}
			}
		}
		if (r > 6 && kind != 1) {
			tree(4, top, -1, 2, Blocks.OAK_WOOD, Blocks.OAK_LEAVES);
			tree(-4, top, 2, 2, Blocks.OAK_WOOD, Blocks.OAK_LEAVES);
		}
		put(0, top - 2, 0, config.light(), true);
		double x = 0;
		double z = 0;
		for (double k = y - r - 3; k > 0; k -= 3.4) {
			x += random.nextInt(3) - 1;
			z += random.nextInt(3) - 1;
			shell(x, k, z, k > 6 ? 1.6 : 1.1);
		}
	}

	private void tree(double x, double y, double z, int height, Block wood, Block leaves) {
		egg(x, y + height, z, 1.4, 1.2, 1.4, leaves(leaves));
		for (int k = 0; k < height; k++) {
			put(x, y + k, z, of(wood), true);
		}
	}

	private void shell(double x, double y, double z, double r) {
		int n = (int) Math.ceil(r);
		for (int i = -n; i <= n; i++) {
			for (int j = -n; j <= n; j++) {
				for (int k = -n; k <= n; k++) {
					double far = Math.sqrt(i * i + j * j + k * k);
					if (far <= r + 0.2 && far > r - 0.9) {
						put(x + i, y + j, z + k, i < 0 && j > r * 0.4 ? config.second() : config.main(), false);
					}
				}
			}
		}
	}

	/** Half bubbles that push out of the bog. */
	private void foam(int size) {
		int count = 4 + random.nextInt(4);
		for (int n = 0; n < count; n++) {
			double angle = n * Math.PI * 2 / count + random.nextDouble() * 0.5;
			double far = n == 0 ? 0 : size + random.nextInt(4);
			double r = n == 0 ? size + 0.5 : 1.6 + random.nextDouble() * (size - 1.4);
			double x = Math.cos(angle) * far;
			double z = Math.sin(angle) * far;
			double y = Math.max(ground(x, z), level.getSeaLevel() - origin.getY() - 1) + r * 0.3;
			shell(x, y, z, r);
			if (n == 0) {
				put(x, y, z, config.light(), false);
			}
		}
	}
}
