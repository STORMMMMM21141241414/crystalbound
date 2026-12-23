package io.github.crystalbound.story.temple;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.crystalbound.story.StoryBoss;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Whether all buildings keep to the rules of {@link TempleDesign}. */
class TemplePlanTest {
	@BeforeAll
	static void start() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static boolean free(TemplePlan plan, int x, int y, int z) {
		BlockState state = plan.get(x, y, z);
		return state == null ? y > 0 : state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
	}

	@Test
	void keepsTheRules() {
		List<String> problems = new ArrayList<>();
		for (StoryBoss boss : StoryBoss.values()) {
			TemplePlan plan = TemplePlan.of(boss);
			int missing = 0;
			int open = 0;
			for (int x = -TemplePlan.WIDE; x <= TemplePlan.WIDE; x++) {
				for (int z = -TemplePlan.DEEP; z <= TemplePlan.DEEP; z++) {
					open += free(plan, x, 0, z) ? 1 : 0;
					for (int y = 0; y <= TemplePlan.HEIGHT; y++) {
						missing += plan.get(x, y, z) == null ? 1 : 0;
					}
				}
			}
			int full = 0;
			int hollow = 0;
			int middle = TemplePlan.MIDDLE.getZ();
			for (int x = -6; x <= 6; x++) {
				for (int z = middle - 6; z <= middle + 6; z++) {
					hollow += free(plan, x, 2, z) || free(plan, x, 1, z) ? 1 : 0;
					for (int y = 3; y <= 10; y++) {
						full += free(plan, x, y, z) ? 0 : 1;
					}
				}
			}
			if (missing + open + full + hollow > 0 || !walk(plan)) {
				problems.add(boss + ": missing " + missing + ", open ground " + open + ", blocks around the middle " + full + ", holes in the floor " + hollow + ", way " + walk(plan));
			}
		}
		assertEquals(List.of(), problems);
	}

	/** Three blocks wide and four high from the north to the exit of the arena. */
	private static boolean walk(TemplePlan plan) {
		ArrayDeque<BlockPos> next = new ArrayDeque<>();
		next.add(new BlockPos(0, 1, -TemplePlan.REACH));
		Set<BlockPos> seen = new HashSet<>();
		while (!next.isEmpty()) {
			BlockPos at = next.poll();
			boolean room = Math.abs(at.getX()) <= 18 && Math.abs(at.getZ()) <= TemplePlan.REACH && !free(plan, at.getX(), at.getY() - 1, at.getZ());
			for (int x = -1; x <= 1 && room; x++) {
				for (int y = 0; y < 4; y++) {
					room &= free(plan, at.getX() + x, at.getY() + y, at.getZ());
				}
			}
			if (!room || !seen.add(at)) {
				continue;
			}
			if (at.getX() == 0 && at.getZ() == -5 && at.getY() == 3) {
				return true;
			}
			for (Direction way : Direction.Plane.HORIZONTAL) {
				for (int y = -1; y <= 1; y++) {
					next.add(at.relative(way).above(y));
				}
			}
		}
		return false;
	}

	/** TEMPLE_DUMP=folder writes all blocks with their colors there, for pictures without the game. */
	@Test
	void dump() throws Exception {
		String folder = System.getenv("TEMPLE_DUMP");
		if (folder == null) {
			return;
		}
		for (StoryBoss boss : StoryBoss.values()) {
			TemplePlan plan = TemplePlan.of(boss);
			try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(Path.of(folder, boss.id() + ".txt")))) {
				for (BlockPos pos : BlockPos.betweenClosed(-21, 0, -21, 21, TemplePlan.HEIGHT, 21)) {
					BlockState state = plan.get(pos.getX(), pos.getY(), pos.getZ());
					if (state != null && !state.isAir()) {
						out.println(pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + Integer.toHexString(state.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col) + " " + (state.getLightEmission() > 9 ? 1 : 0)
								+ " " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
					}
				}
			}
		}
	}
}
