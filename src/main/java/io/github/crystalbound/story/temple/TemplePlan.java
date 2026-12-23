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
	static final int HALL_Z = 9;
	static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final Map<StoryBoss, TemplePlan> PLANS = new EnumMap<>(StoryBoss.class);

	private final BlockState[] blocks = new BlockState[SIZE * SIZE * (HEIGHT + 1)];
	private final TemplePalette look;
	/** Height of the light in the hall. */
	int beam = 9;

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
		};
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
}
