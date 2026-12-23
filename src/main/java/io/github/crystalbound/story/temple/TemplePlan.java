package io.github.crystalbound.story.temple;

import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** All blocks of a temple whose entrance looks north. Height 0 is the ground, x = 0 the middle of the door. */
final class TemplePlan {
	/** Half the size of the lowest step. */
	static final int WIDE = 18;
	static final int DEEP = 14;
	/** The braziers stand further out. */
	static final int REACH = 21;
	static final int HEIGHT = 52;
	/** Here a beam of light stands, and the stairs go down around it. */
	static final BlockPos MIDDLE = new BlockPos(0, 3, 2);
	/** The hall below the ceiling. */
	static final int CEILING = 12;
	private static final int SIZE = REACH * 2 + 1;
	private static final int HALL_X = 13;
	static final int HALL_Z = 9;
	private static final int COLUMNS_X = 15;
	private static final int COLUMNS_Z = 11;
	private static final int STATUE_Z = -4;
	static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final Map<StoryBoss, TemplePlan> PLANS = new EnumMap<>(StoryBoss.class);

	private final BlockState[] blocks = new BlockState[SIZE * SIZE * (HEIGHT + 1)];
	private final TemplePalette look;
	/** Height of the light in the hall. */
	int beam = 9;
	/** The tiles of the door and of the wall of the hall look like the night. */
	private final Paint stars = Shapes.speck(Shapes.blend(Blocks.LAPIS_BLOCK, Blocks.SCULK, Blocks.BLUE_TERRACOTTA, Blocks.BLUE_CONCRETE), Blocks.SEA_LANTERN, 19);

	static synchronized TemplePlan of(StoryBoss boss) {
		return PLANS.computeIfAbsent(boss, TemplePlan::new);
	}

	private TemplePlan(StoryBoss boss) {
		look = TemplePalette.of(boss);
		design(boss).build(this, look);
	}

	/** One building. It has to keep to the rules of {@link TempleDesign}. */
	private static TempleDesign design(StoryBoss boss) {
		return switch (boss) {
			case MORROWICK -> new LanternTemple();
			case CALLIGRAVE -> new PaperTemple();
			case CERVANE -> new StagTemple();
			case MOURNHILD -> new GraveTemple();
			case TZAKURU -> new JadeTemple();
			case SKAELOR -> new CloudTemple();
			case HOROLITH -> new ClockTemple();
			case VIPRESSA -> new SerpentTemple();
			case ROSMARROW -> new RoseTemple();
			case LETHEWYN -> new SoulTemple();
			case VHOOR -> new SilenceTemple();
			case ORREVANE -> new StarTemple();
			default -> (plan, look) -> plan.classic(boss);
		};
	}

	private void classic(StoryBoss boss) {
		base();
		hall();
		columns();
		door();
		roof();
		banners();
		lamps();
		braziers();
		statue(boss);
		if (boss.cosmos) {
			tear();
		}
		beam = boss.cosmos ? 60 : CEILING - MIDDLE.getY();
	}

	/** Null where the landscape stays. */
	BlockState get(int x, int y, int z) {
		return Math.abs(x) > REACH || Math.abs(z) > REACH || y < 0 || y > HEIGHT ? null : blocks[index(x, y, z)];
	}

	private static int index(int x, int y, int z) {
		return ((z + REACH) * SIZE + x + REACH) * (HEIGHT + 1) + y;
	}

	void set(int x, int y, int z, BlockState state) {
		blocks[index(x, y, z)] = state;
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	void fill(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
		for (int x = x1; x <= x2; x++) {
			for (int y = y1; y <= y2; y++) {
				for (int z = z1; z <= z2; z++) {
					set(x, y, z, paint.at(x, y, z));
				}
			}
		}
	}

	static Paint only(Block block) {
		BlockState state = block.defaultBlockState();
		return (x, y, z) -> state;
	}

	static BlockState upper(Block slab) {
		return slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
	}

	/** Stairs around a rectangle that rise towards its middle, or hang below an edge. */
	void ring(int x1, int z1, int x2, int z2, int y, Block stairs, boolean hanging) {
		BlockState state = stairs.defaultBlockState().setValue(StairBlock.HALF, hanging ? Half.TOP : Half.BOTTOM);
		for (int x = x1 + 1; x < x2; x++) {
			set(x, y, z1, state.setValue(StairBlock.FACING, Direction.SOUTH));
			set(x, y, z2, state.setValue(StairBlock.FACING, Direction.NORTH));
		}
		for (int z = z1 + 1; z < z2; z++) {
			set(x1, y, z, state.setValue(StairBlock.FACING, Direction.EAST));
			set(x2, y, z, state.setValue(StairBlock.FACING, Direction.WEST));
		}
		BlockState corner = state.setValue(StairBlock.SHAPE, StairsShape.OUTER_RIGHT);
		set(x1, y, z1, corner.setValue(StairBlock.FACING, Direction.EAST));
		set(x2, y, z1, corner.setValue(StairBlock.FACING, Direction.SOUTH));
		set(x2, y, z2, corner.setValue(StairBlock.FACING, Direction.WEST));
		set(x1, y, z2, corner.setValue(StairBlock.FACING, Direction.NORTH));
	}

	/** Two steps on all sides. */
	void base() {
		fill(-WIDE, 1, -DEEP, WIDE, HEIGHT, DEEP, only(Blocks.AIR));
		fill(-WIDE, 0, -DEEP, WIDE, 0, DEEP, look.stone());
		fill(-WIDE + 1, 1, -DEEP + 1, WIDE - 1, 1, DEEP - 1, look.stone());
		ring(-WIDE, -DEEP, WIDE, DEEP, 1, look.edge(), false);
		fill(-WIDE + 2, 2, -DEEP + 2, WIDE - 2, 2, DEEP - 2, look.stone());
		ring(-WIDE + 1, -DEEP + 1, WIDE - 1, DEEP - 1, 2, look.edge(), false);
	}

	private void hall() {
		fill(-HALL_X, 3, -HALL_Z, HALL_X, CEILING - 1, HALL_Z, look.inner());
		fill(-HALL_X, 3, -HALL_Z, HALL_X, 3, HALL_Z, look.stone());
		fill(-HALL_X + 1, 3, -HALL_Z + 1, HALL_X - 1, CEILING - 1, HALL_Z - 1, only(Blocks.AIR));
		fill(-HALL_X + 1, 2, -HALL_Z + 1, HALL_X - 1, 2, HALL_Z - 1, look.floor());
		// A bright way from the door to the stairs
		for (int z = -DEEP + 2; z <= MIDDLE.getZ() - 5; z++) {
			set(-2, 2, z, TemplePalette.GOLD);
			set(2, 2, z, TemplePalette.GOLD);
			for (int x = -1; x <= 1; x++) {
				set(x, 2, z, look.plain());
			}
		}
		// Two rows of thick columns
		for (int side = -1; side <= 1; side += 2) {
			for (int z = -6; z <= 6; z += 5) {
				int x = side < 0 ? -8 : 7;
				int to = Math.min(z + 1, HALL_Z - 1);
				fill(x, 4, z, x + 1, CEILING - 2, to, only(look.pillar()));
				ring(x - 1, z - 1, x + 2, z + 2, 3, TemplePalette.GOLD_STAIRS, false);
				fill(x, 3, z, x + 1, 3, to, only(look.plain()));
				fill(x, CEILING - 1, z, x + 1, CEILING - 1, to, only(TemplePalette.GOLD));
				ring(x - 1, z - 1, x + 2, z + 2, CEILING - 1, TemplePalette.GOLD_STAIRS, true);
			}
		}
		// The back wall is a window to the stars.
		fill(-3, 4, HALL_Z, 3, CEILING - 2, HALL_Z, stars);
		for (int y = 3; y <= CEILING - 1; y++) {
			set(-4, y, HALL_Z, TemplePalette.GOLD);
			set(4, y, HALL_Z, TemplePalette.GOLD);
		}
		fill(-3, 3, HALL_Z, 3, 3, HALL_Z, only(TemplePalette.GOLD));
		fill(-3, CEILING - 1, HALL_Z, 3, CEILING - 1, HALL_Z, only(TemplePalette.GOLD));
	}

	/** Around the hall, except before the door. */
	private void columns() {
		for (int x = -COLUMNS_X; x <= COLUMNS_X; x += 3) {
			if (x != 0) {
				column(x, -COLUMNS_Z);
			}
			column(x, COLUMNS_Z);
		}
		for (int z : new int[] {-7, -3, 0, 3, 7}) {
			column(-COLUMNS_X, z);
			column(COLUMNS_X, z);
		}
	}

	private void column(int x, int z) {
		set(x, 3, z, look.plain());
		fill(x, 4, z, x, CEILING - 2, z, only(look.pillar()));
		set(x, CEILING - 1, z, look.plain());
	}

	/** Three blocks wide and four high, below tiles like a night full of stars. */
	private void door() {
		fill(-2, 3, -HALL_Z, 2, CEILING - 1, -HALL_Z, stars);
		fill(-1, 3, -HALL_Z, 1, 6, -HALL_Z, only(Blocks.AIR));
		for (int side = -1; side <= 1; side += 2) {
			fill(side * 2, 3, -HALL_Z - 1, side * 2, CEILING - 1, -HALL_Z - 1, stars);
			fill(side * 3, 3, -HALL_Z - 1, side * 3, CEILING - 1, -HALL_Z, only(TemplePalette.GOLD));
		}
		fill(-1, 7, -HALL_Z - 1, 1, CEILING - 1, -HALL_Z - 1, stars);
		for (int x = -1; x <= 1; x++) {
			set(x, 7, -HALL_Z - 1, upper(TemplePalette.GOLD_SLAB));
			set(x, 7, -HALL_Z, TemplePalette.GOLD);
		}
	}

	private void roof() {
		int x = COLUMNS_X + 1;
		int z = COLUMNS_Z + 1;
		fill(-x, CEILING, -z, x, CEILING, z, look.stone());
		fill(-x, CEILING, -z, x, CEILING, -z, only(TemplePalette.GOLD));
		fill(-x, CEILING, z, x, CEILING, z, only(TemplePalette.GOLD));
		fill(-x, CEILING, -z, -x, CEILING, z, only(TemplePalette.GOLD));
		fill(x, CEILING, -z, x, CEILING, z, only(TemplePalette.GOLD));
		fill(-x, CEILING + 1, -z, x, CEILING + 1, z, look.stone());
		ring(-x - 1, -z - 1, x + 1, z + 1, CEILING + 1, look.edge(), true);
		for (int i = -x - 1; i <= x + 1; i++) {
			for (int k = -z - 1; k <= z + 1; k++) {
				boolean rim = Math.abs(i) == x + 1 || Math.abs(k) == z + 1;
				set(i, CEILING + 2, k, rim ? TemplePalette.GOLD_SLAB : look.slab());
			}
		}
		// The gem above the door
		for (int i = -1; i <= 1; i++) {
			set(i, CEILING, -z - 1, i == 0 ? look.light().defaultBlockState() : TemplePalette.GOLD_STAIRS.defaultBlockState()
					.setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.FACING, i < 0 ? Direction.EAST : Direction.WEST));
		}
		set(0, CEILING - 1, -z - 1, look.light());
		set(0, CEILING + 1, -z - 1, look.light());
		// Beams in the hall
		for (int k = -6; k <= 6; k += 5) {
			for (int i = -HALL_X + 1; i < HALL_X; i++) {
				if (i < -9 || i > 9) {
					set(i, CEILING - 1, k, upper(TemplePalette.GOLD_SLAB));
				}
			}
		}
	}

	/** Long cloths between the columns of the hall. */
	private void banners() {
		for (int side = -1; side <= 1; side += 2) {
			for (int z = -3; z <= 2; z += 5) {
				int x = side * (HALL_X - 1);
				fill(x, 5, z - 1, x, CEILING - 2, z, only(look.cloth()));
				fill(x, 4, z - 1, x, 4, z, only(TemplePalette.GOLD));
				fill(x, CEILING - 1, z - 1, x, CEILING - 1, z, only(TemplePalette.GOLD));
			}
			for (int z = -6; z <= 5; z += 11) {
				fill(side * (HALL_X - 1), 3, z, side * (HALL_X - 1), 4, z, only(look.plain()));
				set(side * (HALL_X - 1), 5, z, look.light());
			}
			// Beside the stars
			int x = side < 0 ? -11 : 10;
			fill(x, 5, HALL_Z - 1, x + 1, CEILING - 2, HALL_Z - 1, only(look.cloth()));
			fill(x, 4, HALL_Z - 1, x + 1, 4, HALL_Z - 1, only(TemplePalette.GOLD));
			fill(x, CEILING - 1, HALL_Z - 1, x + 1, CEILING - 1, HALL_Z - 1, only(TemplePalette.GOLD));
		}
	}

	/** Four lamps around the light in the middle. */
	private void lamps() {
		int z = MIDDLE.getZ();
		for (int side = -1; side <= 1; side += 2) {
			for (int k = z - 5; k <= z + 5; k += 10) {
				fill(side * 5, 3, k, side * 5, 5, k, only(look.plain()));
				set(side * 5, 6, k, look.light());
			}
		}
		// Where the beam ends
		fill(-1, CEILING, z - 1, 1, CEILING, z + 1, only(TemplePalette.GOLD));
		set(0, CEILING, z, look.light());
	}

	private void brazier(int x, int y, int z, int foot) {
		ring(x - 1, z - 1, x + 1, z + 1, y, look.edge(), false);
		fill(x, y, z, x, y + foot, z, only(look.plain()));
		ring(x - 1, z - 1, x + 1, z + 1, y + foot, TemplePalette.GOLD_STAIRS, true);
		fill(x - 1, y + foot + 1, z - 1, x + 1, y + foot + 1, z + 1, only(TemplePalette.GOLD_SLAB));
		set(x, y + foot + 1, z, look.light());
		set(x, y + foot + 2, z, look.light());
	}

	private void braziers() {
		for (int side = -1; side <= 1; side += 2) {
			int x = side * 11;
			for (int i = x - 2; i <= x + 2; i++) {
				for (int k = -20; k <= -16; k++) {
					set(i, 0, k, look.stone().at(i, 0, k));
				}
			}
			brazier(x, 1, -18, 2);
			fill(x - 1, 4, -19, x + 1, 4, -17, only(look.light()));
			set(x, 5, -18, look.light());
			for (int z = -COLUMNS_Z; z <= COLUMNS_Z; z += COLUMNS_Z * 2) {
				int corner = side * COLUMNS_X;
				set(corner, CEILING + 2, z, look.plain());
				set(corner, CEILING + 3, z, TemplePalette.GOLD);
				set(corner, CEILING + 4, z, look.light());
			}
		}
	}

	private void statue(StoryBoss boss) {
		int y = CEILING + 2;
		fill(-4, y, STATUE_Z - 4, 4, y, STATUE_Z + 4, look.stone());
		ring(-5, STATUE_Z - 5, 5, STATUE_Z + 5, y, look.edge(), false);
		TempleStatue.build(boss, look.glow()).forEach((pos, shines) -> {
			int px = pos.getX();
			int py = pos.getY() + y + 1;
			int pz = pos.getZ() + STATUE_Z;
			if (Math.abs(px) <= WIDE && Math.abs(pz) <= DEEP && py <= HEIGHT) {
				set(px, py, pz, shines ? look.light().defaultBlockState() : look.statue().at(px, py, pz));
			}
		});
	}

	/** Something came down from the stars and took the roof with it. Some of it still floats there. */
	private void tear() {
		for (int x = -HALL_X; x <= HALL_X; x++) {
			for (int z = -HALL_Z; z <= COLUMNS_Z + 2; z++) {
				double far = Math.hypot(x / 1.35, z - MIDDLE.getZ()) + Shapes.noise(x / 2.3, 5, z / 2.3) * 4 - 2;
				for (int y = CEILING - 2; y <= CEILING + 2; y++) {
					BlockState state = get(x, y, z);
					if (far < 7 + (y - CEILING) * 0.5 && !state.isAir() && (y >= CEILING || Math.abs(x) < 6 && z < HALL_Z) && z > STATUE_Z + 5) {
						set(x, y, z, AIR);
					}
				}
			}
		}
		for (int i = 0; i < 26; i++) {
			double angle = i * 2.4;
			double far = 2.5 + i % 9;
			int x = (int) Math.rint(Math.cos(angle) * far * 1.3);
			int z = (int) Math.rint(MIDDLE.getZ() + 1 + Math.sin(angle) * far * 0.8);
			int y = CEILING + 3 + Shapes.hash(i, 3, 9) % 12;
			int size = 1 + Shapes.hash(i, 5, 2) % 2;
			for (int part = 0; part < size * 3; part++) {
				int px = x + (part & 1);
				int py = y + (part >> 1 & 1);
				int pz = z + (part >> 2);
				if (Math.abs(px) + Math.abs(pz - MIDDLE.getZ()) > 2 && Math.abs(pz) <= DEEP && get(px, py, pz).isAir()) {
					set(px, py, pz, part == 2 ? TemplePalette.GOLD.defaultBlockState() : look.stone().at(px, py, pz));
				}
			}
		}
	}
}
