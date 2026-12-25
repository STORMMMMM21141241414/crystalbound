package io.github.crystalbound.story.temple;

import static org.junit.jupiter.api.Assertions.*;

import io.github.crystalbound.story.StoryBoss;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** What {@link TempleDesign} promises, for every building. */
class TemplePlanTest {
	/** Where the cult puts its guards. */
	private static final int[][] GUARDS = {{4, -7}, {-4, -7}, {0, -6}, {-2, -12}, {0, -5}};

	private final List<String> problems = new ArrayList<>();

	@BeforeAll
	static void start() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static boolean free(BlockState state) {
		return state == null || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() && state.getFluidState().isEmpty();
	}

	private static boolean solid(BlockState state) {
		return state != null && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	private void check(boolean right, String text) {
		if (!right && problems.size() < 40) {
			problems.add(text);
		}
	}

	@ParameterizedTest
	@EnumSource(StoryBoss.class)
	void keepsToTheRules(StoryBoss boss) throws IOException {
		TemplePlan plan = TemplePlan.of(boss);
		String out = System.getenv("TEMPLE_OUT");
		if (out != null) {
			write(plan, Path.of(out, boss.id() + ".txt"));
		}
		boolean cave = boss == StoryBoss.HOROLITH || boss == StoryBoss.VHOOR;
		int top = 0;
		for (int x = -TemplePlan.REACH; x <= TemplePlan.REACH; x++) {
			for (int z = -TemplePlan.REACH; z <= TemplePlan.REACH; z++) {
				boolean ground = Math.abs(x) <= TemplePlan.WIDE && Math.abs(z) <= TemplePlan.DEEP;
				if (ground) {
					check(solid(plan.get(x, 0, z)), "ground at " + x + " " + z + " is " + plan.get(x, 0, z));
				}
				double far = Math.hypot(x - TemplePlan.MIDDLE.getX(), z - TemplePlan.MIDDLE.getZ());
				for (int y = 0; y <= TemplePlan.HEIGHT; y++) {
					BlockState state = plan.get(x, y, z);
					String at = " at " + x + " " + y + " " + z + ": " + state;
					check(state != null || !ground, "nothing" + at);
					if (state != null && !state.isAir()) {
						top = Math.max(top, y);
						check(!(state.getBlock() instanceof LeavesBlock) || state.getValue(LeavesBlock.PERSISTENT), "leaves that vanish" + at);
					}
					if (far <= 6 && y > 2 && y <= 10) {
						check(free(state), "in the way of the stairs" + at);
					}
				}
				if (far <= 6) {
					check(solid(plan.get(x, 2, z)), "no floor in the hall at " + x + " " + z);
				}
			}
		}
		// They look for the nearest free place.
		for (int[] guard : GUARDS) {
			boolean room = false;
			for (BlockPos pos : BlockPos.betweenClosed(guard[0] - 2, 3, guard[1] - 2, guard[0] + 2, 3, guard[1] + 2)) {
				room |= solid(plan.get(pos.getX(), 2, pos.getZ())) && free(plan.get(pos.getX(), 3, pos.getZ())) && free(plan.get(pos.getX(), 4, pos.getZ())) && free(plan.get(pos.getX(), 5, pos.getZ()));
			}
			check(room, "no room for a guard at " + guard[0] + " " + guard[1]);
		}
		// The way in
		for (int x = -1; x <= 1; x++) {
			int before = 0;
			for (int z = -TemplePlan.REACH; z <= -4; z++) {
				int floor = 4;
				while (floor > 0 && free(plan.get(x, floor, z))) {
					floor--;
				}
				check(Math.abs(floor - before) <= 1, "a step of " + (floor - before) + " at " + x + " " + z);
				for (int y = floor + 1; y <= floor + 4; y++) {
					check(free(plan.get(x, y, z)), "the way is not free at " + x + " " + y + " " + z);
				}
				before = floor;
			}
			check(before == 2, "the way ends on the floor of the hall");
		}
		for (int y = 3; y < 3 + Math.min(plan.beam, TemplePlan.HEIGHT - 3); y++) {
			check(free(plan.get(0, y, 2)), "the light is stopped at height " + y);
		}
		if (cave) {
			check(top <= 36, "too high for its cavern: " + top);
			for (int x = -4; x <= 4; x++) {
				for (int y = 3; y <= 8; y++) {
					check(solid(plan.get(x, y, TemplePlan.HALL_Z)), "a hole in the back wall at " + x + " " + y);
				}
			}
		}
		assertTrue(problems.isEmpty(), () -> String.join("\n", problems));
	}

	/** For looking at a building without the game. */
	private static void write(TemplePlan plan, Path file) throws IOException {
		StringBuilder text = new StringBuilder();
		for (int x = -TemplePlan.REACH; x <= TemplePlan.REACH; x++) {
			for (int z = -TemplePlan.REACH; z <= TemplePlan.REACH; z++) {
				for (int y = 0; y <= TemplePlan.HEIGHT; y++) {
					BlockState state = plan.get(x, y, z);
					if (state == null || state.isAir()) {
						continue;
					}
					text.append(x).append(' ').append(y).append(' ').append(z).append(' ').append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).append(' ')
							.append(state.hasProperty(BlockStateProperties.AXIS) ? state.getValue(BlockStateProperties.AXIS).getName() : "").append(' ');
					List<String> boxes = new ArrayList<>();
					var shape = state.getFluidState().isEmpty() ? state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) : net.minecraft.world.phys.shapes.Shapes.box(0, 0, 0, 1, 0.9, 1);
					shape.forAllBoxes((a, b, c, d, e, f) -> boxes.add(a + "," + b + "," + c + "," + d + "," + e + "," + f));
					text.append(String.join(";", boxes)).append('\n');
				}
			}
		}
		Files.createDirectories(file.getParent());
		Files.writeString(file, text);
	}
}
