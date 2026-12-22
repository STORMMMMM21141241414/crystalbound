package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.worldgen.RareBiome;
import io.github.crystalbound.worldgen.arena.ArenaSite;
import io.github.crystalbound.worldgen.arena.Exterior;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Every arena in its real landscape: the air over the fighting ground is free, every gate can be walked through, and pictures from three sides. */
public class ArenaTest implements FabricClientGameTest {
	private static final int REACH = ArenaSite.REACH;
	/** Dragons need this much room above the ground, see DragonFight. */
	private static final int AIRSPACE = 38;

	@Override
	public void runTest(ClientGameTestContext context) {
		// SEED repeats a world that made trouble.
		String seed = System.getenv().getOrDefault("SEED", "" + new java.util.Random().nextLong());
		System.out.println("[arena] seed " + seed);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
			game.getServer().runCommand("gamemode creative @a");
			game.getServer().runCommand("time set 4000");
			game.getServer().runCommand("weather clear");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("gamerule minecraft:advance_time false");
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(14);
				mc.options.broadcastOptions();
				mc.options.hideGui = true;
			});
			// BIOMES=0/3 visits only the first third, so that several games can share the work.
			String[] part = System.getenv().getOrDefault("BIOMES", "0/1").split("/");
			for (RareBiome biome : RareBiome.values()) {
				if (biome.ordinal() % Integer.parseInt(part[1]) == Integer.parseInt(part[0])) {
					visit(context, game, biome);
				}
			}
		}
	}

	private static void visit(ClientGameTestContext context, TestSingleplayerContext game, RareBiome biome) {
		AtomicReference<BlockPos> middle = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			var arena = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(biome.id() + "_arena")));
			BlockPos pos = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(arena), BlockPos.ZERO, 100, false).getFirst();
			var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
			long begin = System.nanoTime();
			var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, chunk.getPos(), 9);
			while (!loading.isDone()) {
				if (!level.getChunkSource().pollTask()) {
					Thread.onSpinWait();
				}
			}
			StructureStart start = chunk.getStartForStructure(arena.value());
			BlockPos floor = start.getPieces().getFirst().getLocatorPosition().below(4);
			middle.set(floor);
			System.out.println("[arena] " + biome.id() + " at " + floor.toShortString() + ", chunks after " + (System.nanoTime() - begin) / 1_000_000 + " ms");
			foreign(level, start);
			airspace(level, floor, biome);
			Exterior exterior = biome.arena.exterior().apply(new ArenaSite(biome, floor.getX(), floor.getY(), floor.getZ(), new int[0]));
			int ways = 0;
			for (int gate = 0; gate < 4; gate++) {
				if (exterior.open(gate)) {
					int nearest = walk(level, floor, gate);
					// Roads climb 32 blocks at most. If a mountain is higher than that, one has to take another gate.
					boolean mountain = begins(level, floor, gate) > 34;
					check(nearest < 44 || mountain, "one can walk in, " + biome.id() + ", gate " + gate + ": " + nearest + (mountain ? ", behind a mountain" : ""));
					ways += nearest < 44 ? 1 : 0;
				}
			}
			check(ways > 0, ways + " ways lead into " + biome.id());
		});
		// The swamp is so foggy that one has to come closer.
		boolean fog = biome == RareBiome.MIST_MARSH;
		int far = fog ? 66 : 112;
		look(context, game, middle.get().offset(-far, fog ? 54 : 88, -far), middle.get().offset(fog ? 15 : 0, 8, fog ? 15 : 0), "aerial_" + biome.id());
		int gateX = fog ? 122 : 146;
		int top = game.getServer().computeOnServer(s -> s.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, middle.get().getX() + gateX, middle.get().getZ() + 24)) - middle.get().getY();
		look(context, game, middle.get().offset(gateX, Math.max(20, top + 6), 24), middle.get().offset(80, 17, 0), "gate_" + biome.id());
		look(context, game, middle.get().offset(-30, 5, -9), middle.get().offset(20, 17, 4), "ring_" + biome.id());
	}

	/** No other building reaches into the arena above the ground. */
	private static void foreign(ServerLevel level, StructureStart arena) {
		Set<String> found = new HashSet<>();
		int cx = arena.getChunkPos().x();
		int cz = arena.getChunkPos().z();
		for (int x = cx - 7; x <= cx + 7; x++) {
			for (int z = cz - 7; z <= cz + 7; z++) {
				level.getChunk(x, z).getAllReferences().forEach((structure, chunks) -> {
					if (!chunks.isEmpty() && structure.step() == net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES) {
						found.add(level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(structure).toString());
					}
				});
			}
		}
		check(found.size() == 1, "nothing else stands in the arena: " + found);
	}

	private static void airspace(ServerLevel level, BlockPos floor, RareBiome biome) {
		Set<String> blocked = new HashSet<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = -46; x <= 46; x++) {
			for (int z = -46; z <= 46; z++) {
				double radius = Math.hypot(x, z);
				// The pillars are up to 14 blocks high.
				for (int y = radius < 9 ? 7 : radius > 33 && radius < 41 ? 15 : 1; y < (radius < 15 ? 110 : AIRSPACE); y++) {
					var state = level.getBlockState(pos.setWithOffset(floor, x, y, z));
					// Snow and small mushrooms are in nobody's way.
					if (radius <= 46 && !state.isAir() && !state.is(Blocks.SNOW) && !state.getCollisionShape(level, pos).isEmpty()) {
						blocked.add(state.getBlock() + " " + x + " " + y + " " + z);
					}
				}
			}
		}
		check(blocked.isEmpty(), "free air over the fighting ground, " + biome.id() + ": " + blocked);
	}

	private static boolean free(ServerLevel level, BlockPos pos) {
		var state = level.getBlockState(pos);
		return !state.is(Blocks.LAVA) && (state.is(Blocks.SNOW) || state.getCollisionShape(level, pos).isEmpty());
	}

	/** Height of the landscape before a gate above the floor of the arena. */
	private static int begins(ServerLevel level, BlockPos floor, int gate) {
		BlockPos at = floor.relative(new Direction[] {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}[gate], REACH + 4);
		return level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - floor.getY();
	}

	/** How close to the altar one gets if one walks, jumps and swims from the landscape through this gate, without leaving its way. */
	private static int walk(ServerLevel level, BlockPos floor, int gate) {
		Direction out = new Direction[] {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}[gate];
		ArrayDeque<BlockPos> next = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		StringBuilder begins = new StringBuilder();
		for (int side = -10; side <= 10; side++) {
			BlockPos column = floor.relative(out, REACH + 4).relative(out.getClockWise(), side);
			for (int y = floor.getY() + 90; y > floor.getY() - 90; y--) {
				var state = level.getBlockState(column.atY(y));
				// Not on top of a tree.
				if (state.is(Blocks.WATER) || !state.getCollisionShape(level, column.atY(y)).isEmpty() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) {
					next.add(column.atY(state.is(Blocks.WATER) ? y : y + 1));
					begins.append(' ').append(state.getBlock().getDescriptionId().replace("block.minecraft.", "")).append(y - floor.getY());
					break;
				}
			}
		}
		System.out.println("[arena] gate " + gate + " begins at" + begins);
		int nearest = 999;
		while (!next.isEmpty()) {
			BlockPos at = next.poll();
			BlockPos from = at.subtract(floor);
			int along = from.getX() * out.getStepX() + from.getZ() * out.getStepZ();
			int across = Math.abs(from.getX() * out.getStepZ()) + Math.abs(from.getZ() * out.getStepX());
			boolean water = level.getBlockState(at).is(Blocks.WATER);
			if (along > REACH + 6 || across > 14 || Math.abs(from.getY()) > 95 || !free(level, at) || !free(level, at.above()) || !water && free(level, at.below()) || !seen.add(at)) {
				continue;
			}
			if (along > 50 || from.getY() == 1) {
				nearest = Math.min(nearest, along);
			}
			if (along < 44) {
				break;
			}
			for (Direction way : Direction.Plane.HORIZONTAL) {
				if (free(level, at.above(2))) {
					next.add(at.relative(way).above());
					// Half a step more than a block, as the lower half of the stairs is as easy as the ground.
					if (level.getBlockState(at.relative(way).above()).getBlock() instanceof net.minecraft.world.level.block.StairBlock) {
						next.add(at.relative(way).above(2));
					}
				}
				for (int down = 0; down <= 3 && free(level, at.relative(way).below(down)); down++) {
					next.add(at.relative(way).below(down));
				}
			}
			if (water) {
				next.add(at.above());
				next.add(at.below());
			}
		}
		if (nearest >= 44 && nearest < 999) {
			// What stands in the way there, from the middle of the road to its edge.
			for (int along = nearest + 1; along >= nearest - 2; along--) {
				for (int side = -8; side <= 8; side += 2) {
					StringBuilder column = new StringBuilder("[arena] " + along + "/" + side + ":");
					for (int y = -8; y <= 14; y++) {
						BlockPos pos = floor.relative(out, along).relative(out.getClockWise(), side).above(y);
						column.append(' ').append(level.getBlockState(pos).getBlock().getDescriptionId().replace("block.minecraft.", ""));
					}
					System.out.println(column);
				}
			}
		}
		return nearest;
	}

	/** Looks at the sky while the chunks load, because drawing them again and again is what takes the most time. */
	private static void look(ClientGameTestContext context, TestSingleplayerContext game, BlockPos from, BlockPos to, String name) {
		double dx = to.getX() - from.getX();
		double dy = to.getY() - from.getY();
		double dz = to.getZ() - from.getZ();
		float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		game.getServer().runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			player.teleportTo(s.overworld(), from.getX() + 0.5, from.getY(), from.getZ() + 0.5, Set.of(), yaw, -90, true);
		});
		int loaded = 0;
		for (int i = 0; i < 30 && loaded < 600; i++) {
			context.waitTicks(10);
			loaded = context.computeOnClient(mc -> mc.level.getChunkSource().getLoadedChunksCount());
		}
		context.runOnClient(mc -> mc.player.setXRot(pitch));
		context.waitTicks(40);
		context.takeScreenshot(name);
	}
}
