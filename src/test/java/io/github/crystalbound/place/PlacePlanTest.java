package io.github.crystalbound.place;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Every place can be walked to its end, whatever its wood and variant. PLACE_OUT writes the blocks into files. */
class PlacePlanTest {
	@BeforeAll
	static void start() throws ReflectiveOperationException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		// The blocks of the mod come after those of the game, as they do in the real one.
		var frozen = MappedRegistry.class.getDeclaredField("frozen");
		var holders = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
		frozen.setAccessible(true);
		holders.setAccessible(true);
		for (var registry : BuiltInRegistries.REGISTRY) {
			frozen.set(registry, false);
			if (holders.get(registry) == null && (registry == BuiltInRegistries.BLOCK || registry == BuiltInRegistries.ITEM)) {
				holders.set(registry, new IdentityHashMap<>());
			}
		}
	}

	/** The plan on flat earth. */
	private record Ground(PlacePlan plan) implements BlockGetter {
		@Override
		public BlockEntity getBlockEntity(BlockPos pos) {
			return null;
		}

		@Override
		public BlockState getBlockState(BlockPos pos) {
			BlockState state = plan.get(pos.getX(), pos.getY(), pos.getZ());
			return state != null ? state : pos.getY() > 0 ? Blocks.AIR.defaultBlockState() : Blocks.DIRT.defaultBlockState();
		}

		@Override
		public FluidState getFluidState(BlockPos pos) {
			return getBlockState(pos).getFluidState();
		}

		@Override
		public int getHeight() {
			return 384;
		}

		@Override
		public int getMinY() {
			return -128;
		}

		double top(BlockPos pos) {
			var shape = getBlockState(pos).getCollisionShape(this, pos);
			return shape.isEmpty() || getBlockState(pos).getBlock() instanceof TrapDoorBlock ? 0 : shape.max(Direction.Axis.Y);
		}

		boolean climb(BlockPos pos) {
			return getBlockState(pos).getBlock() instanceof LadderBlock;
		}

		boolean free(BlockPos pos) {
			return (climb(pos) || top(pos) <= 0.5) && (climb(pos.above()) || top(pos.above()) == 0);
		}

		boolean stand(BlockPos pos) {
			return free(pos) && (climb(pos) || climb(pos.below()) || top(pos) > 0 || top(pos.below()) > 0.5 && top(pos.below()) <= 1);
		}

		/** How high the feet are. */
		double feet(BlockPos pos) {
			return pos.getY() + (climb(pos) ? 0 : top(pos));
		}
	}

	private static List<BlockPos> next(Ground ground, BlockPos at, boolean jumps) {
		List<BlockPos> next = new ArrayList<>();
		for (Direction way : Direction.Plane.HORIZONTAL) {
			for (int up = 1; up >= -3; up--) {
				BlockPos step = at.relative(way).above(up);
				if (ground.stand(step) && ground.feet(step) - ground.feet(at) <= 1.2 && (up > 0 ? ground.top(at.above(2)) == 0 : ground.free(step.atY(at.getY())))) {
					next.add(step);
					break;
				}
			}
		}
		if (ground.climb(at) || ground.climb(at.below())) {
			next.add(at.above());
			next.add(at.below());
		}
		for (int dx = -4; jumps && dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				double far = Math.hypot(dx, dz);
				for (int up = 1; up >= -2 && far > 1.1 && far <= (up > 0 ? 3.2 : 4.01); up--) {
					BlockPos land = at.offset(dx, up, dz);
					boolean open = ground.stand(land) && ground.top(at.above(2)) == 0;
					for (double d = 0.5; d < far && open; d += 0.5) {
						BlockPos over = BlockPos.containing(at.getX() + 0.5 + dx * d / far, at.getY() + (up > 0 ? 1 : 0), at.getZ() + 0.5 + dz * d / far);
						open = ground.top(over) <= 0.5 && ground.top(over.above()) == 0;
					}
					if (open) {
						next.add(land);
					}
				}
			}
		}
		return next;
	}

	/** Without building. {@code jumps}: with a run, over gaps of up to three blocks. */
	private static void way(PlacePlan plan, BlockPos from, BlockPos to, double near, boolean jumps) {
		Ground ground = new Ground(plan);
		Map<BlockPos, BlockPos> seen = new HashMap<>(Map.of(from, from));
		ArrayDeque<BlockPos> open = new ArrayDeque<>(seen.keySet());
		BlockPos best = from;
		while (!open.isEmpty()) {
			BlockPos at = open.poll();
			if (at.distSqr(to) < best.distSqr(to)) {
				best = at;
			}
			if (at.distSqr(to) <= near * near) {
				return;
			}
			for (BlockPos pos : next(ground, at, jumps)) {
				if (Math.abs(pos.getX()) < 40 && Math.abs(pos.getZ()) < 40 && ground.free(pos) && ground.stand(pos) && seen.putIfAbsent(pos, at) == null) {
					open.add(pos);
				}
			}
		}
		BlockPos last = best;
		fail(plan.kind + " " + plan.wood + " " + plan.variant + ": no way from " + from.toShortString() + " to " + to.toShortString() + ", it ends at " + last.toShortString());
	}

	private static void write(PlacePlan plan, Path file) throws IOException {
		Files.createDirectories(file.getParent());
		StringBuilder text = new StringBuilder();
		PlaceKind kind = plan.kind;
		for (int x = -kind.reach; x <= kind.reach; x++) {
			for (int z = -kind.reach; z <= kind.reach; z++) {
				for (int y = -kind.depth; y <= kind.height; y++) {
					BlockState state = plan.get(x, y, z);
					if (state != null && !state.isAir()) {
						text.append(x).append(' ').append(y).append(' ').append(z).append(' ').append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).append(' ')
								.append(Integer.toHexString(state.getBlock().defaultMapColor().col)).append('\n');
					}
				}
			}
		}
		Files.writeString(file, text);
	}

	@ParameterizedTest
	@EnumSource(PlaceKind.class)
	void leadsToTheEnd(PlaceKind kind) throws IOException {
		for (PlacePlan.Wood wood : PlacePlan.Wood.values()) {
			for (int variant = 0; variant < PlacePlan.VARIANTS; variant++) {
				PlacePlan plan = PlacePlan.of(kind, wood, variant);
				if (wood == PlacePlan.Wood.OAK && System.getenv("PLACE_OUT") != null) {
					write(plan, Path.of(System.getenv("PLACE_OUT"), kind.id() + variant + ".txt"));
				}
				if (kind == PlaceKind.SUNKEN_CARAVAN) {
					assertFalse(plan.marks("cargo").isEmpty());
					assertNotNull(plan.get(plan.marks("cargo").getFirst().getX(), plan.marks("cargo").getFirst().getY(), plan.marks("cargo").getFirst().getZ()));
					continue;
				}
				BlockPos chest = plan.marks("chest").getFirst();
				assertSame(PlaceBlocks.CHEST, plan.get(chest.getX(), chest.getY(), chest.getZ()).getBlock(), "nothing stands where the chest was");
				BlockPos from = switch (kind) {
					case GIANTS_TABLE -> new BlockPos(0, 1, -19);
					case FORGOTTEN_MINE -> new BlockPos(0, 1, 4);
					case SMUGGLERS_DEN -> new BlockPos(0, 1, -4);
					default -> new BlockPos(0, 1, -kind.reach + 1);
				};
				way(plan, from, chest, 2.3, kind == PlaceKind.GIANTS_TABLE);
				if (kind == PlaceKind.FALLEN_WATCHTOWER) {
					way(plan, from, plan.marks("top").getFirst(), 2, false);
				} else if (kind == PlaceKind.TOLL_BRIDGE) {
					way(plan, from, plan.marks("captain").getFirst(), 1.5, false);
					way(plan, new BlockPos(0, 1, 22), new BlockPos(0, 5, 1), 1.5, false);
				} else if (kind == PlaceKind.STAR_OBSERVATORY) {
					way(plan, from, plan.marks("telescope").getFirst(), 2, false);
				} else if (kind == PlaceKind.SMUGGLERS_DEN) {
					way(plan, from, plan.marks("smuggler").getFirst(), 2.5, false);
				}
			}
		}
	}
}
