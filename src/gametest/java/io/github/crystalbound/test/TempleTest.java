package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import com.mojang.datafixers.util.Pair;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Chamber;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryText;
import io.github.crystalbound.story.temple.StoryTemplePiece;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import io.github.crystalbound.worldgen.WorldBiomes;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/**
 * The first temple of the story in its forest. GALLERY=1 instead shows all twelve in a flat world, SEED repeats a world.
 * TEMPLE=all or for example vipressa/vhoor visits the temples of these bosses one after the other in the same world.
 * COUNT=777/4711 counts in these worlds how many patches of its biome have a place for the temple of each boss.
 */
public class TempleTest implements FabricClientGameTest {
	private static final int SEARCHED = 6;
	private final List<StoryText.Payload> titles = new CopyOnWriteArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		if (System.getenv("GALLERY") != null) {
			gallery(context);
			return;
		}
		if (System.getenv("COUNT") != null) {
			for (String seed : System.getenv("COUNT").split("/")) {
				try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
					game.getServer().runOnServer(s -> count(s.overworld(), seed));
				}
			}
			check(unlucky.isEmpty(), "at least 80 % of the patches of each biome have a place for a temple: " + unlucky);
			return;
		}
		// Writes down what is shown, and shows it nevertheless.
		context.runOnClient(mc -> {
			var shown = ClientPlayNetworking.unregisterGlobalReceiver(StoryText.Payload.TYPE.id());
			ClientPlayNetworking.registerGlobalReceiver(StoryText.Payload.TYPE, (payload, client) -> {
				titles.add(payload);
				if (shown != null) {
					@SuppressWarnings("unchecked")
					var handler = (ClientPlayNetworking.PlayPayloadHandler<StoryText.Payload>) shown;
					handler.receive(payload, client);
				}
			});
		});
		String seed = System.getenv().getOrDefault("SEED", "" + new java.util.Random().nextLong());
		System.out.println("[temple] seed " + seed);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
			prepare(context, game);
			if (System.getenv("TEMPLE") != null) {
				List<String> wanted = List.of(System.getenv("TEMPLE").split("/"));
				List<String> problems = new java.util.ArrayList<>();
				for (StoryBoss boss : StoryBoss.values()) {
					if (boss.kind() == null || !wanted.contains("all") && !wanted.contains(boss.id())) {
						continue;
					}
					// One bad temple does not hide the others.
					context.runOnClient(mc -> {
						if (mc.player.isDeadOrDying()) {
							mc.player.respawn();
						}
					});
					context.waitTicks(20);
					try {
						inWorld(context, game, boss);
						// Twelve temples and what lies around them do not fit into the memory.
						game.getServer().runOnServer(s -> loaded.forEach(chunk -> s.overworld().getChunkSource().removeTicketWithRadius(TicketType.FORCED, chunk, 6)));
						loaded.clear();
					} catch (AssertionError problem) {
						System.out.println("[temple] PROBLEM " + boss.id() + ": " + problem.getMessage());
						problems.add(boss.id() + ": " + problem.getMessage());
						context.takeScreenshot("problem_" + boss.id());
					}
				}
				check(problems.isEmpty(), "all temples of the world are in order: " + problems);
				return;
			}
			AtomicReference<StoryTemplePiece> temple = new AtomicReference<>();
			game.getServer().runOnServer(s -> temple.set(find(s.overworld(), StoryBoss.MORROWICK, SEARCHED)));
			StoryTemplePiece piece = temple.get();
			game.getServer().runOnServer(s -> {
				ServerLevel level = s.overworld();
				check(level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class, new net.minecraft.world.phys.AABB(piece.middle()).inflate(3), d -> d.entityTags().contains(StoryTemplePiece.BEAM)).size() == 1,
						"light stands in it");
				walk(level, piece, -26);
				whole(level, piece);
			});
			visit(context, game, piece);
			pictures(context, game, piece, "temple");
			descend(context, game, piece);
			if (System.getenv("CAVE") != null) {
				cavern(context, game, piece.middle().atY(-35));
			}
		}
	}

	private final List<String> unlucky = new java.util.ArrayList<>();

	/** All patches around the origin, no matter how the dice fall. The nearest temple is one with a lucky roll. */
	private void count(ServerLevel level, String seed) {
		int field = WorldBiomes.PATCH;
		int reach = 100;
		var generator = level.getChunkSource().getGenerator();
		var random = level.getChunkSource().randomState();
		var sets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
		List<int[]> cells = new java.util.ArrayList<>();
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				cells.add(new int[] {x, z});
			}
		}
		cells.sort(java.util.Comparator.comparingInt(c -> c[0] * c[0] + c[1] * c[1]));
		java.util.Map<StoryBoss, List<ChunkPos>> patches = new java.util.EnumMap<>(StoryBoss.class);
		for (int[] cell : cells) {
			int[] middle = WorldBiomes.middle(level.getSeed(), cell[0], cell[1]);
			Set<String> here = new HashSet<>();
			for (int y : new int[] {-46, -38, -30, -22, -14, -6, 2, 10, 200}) {
				generator.getBiomeSource().getNoiseBiome(middle[0] >> 2, y >> 2, middle[1] >> 2, random.sampler()).unwrapKey().ifPresent(key -> here.add(key.identifier().getPath()));
			}
			for (StoryBoss boss : StoryBoss.values()) {
				if (here.contains(boss.biome)) {
					patches.computeIfAbsent(boss, b -> new java.util.ArrayList<>()).add(new ChunkPos(middle[0] >> 4, middle[1] - StoryTempleStructure.SOUTH >> 4));
				}
			}
		}
		for (var entry : patches.entrySet()) {
			StoryBoss boss = entry.getKey();
			var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id("temple_" + boss.id())));
			if (structure.isEmpty()) {
				continue;
			}
			var placement = sets.listElements().filter(set -> set.value().structures().stream().anyMatch(e -> e.structure().value() == structure.get().value())).findFirst().orElseThrow().value().placement();
			int tried = 0;
			int found = 0;
			int nearest = -1;
			long begin = System.nanoTime();
			StringBuilder bad = new StringBuilder();
			for (ChunkPos at : entry.getValue()) {
				boolean lucky = nearest < 0 && placement.isStructureChunk(level.getChunkSource().getGeneratorState(), at.x(), at.z());
				if (tried >= 60 && !lucky) {
					continue;
				}
				boolean stands = structure.get().value().findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(), random,
						level.getServer().getStructureManager(), level.getSeed(), at, level, structure.get().value().biomes()::contains)).isPresent();
				if (stands && lucky) {
					nearest = (int) Math.hypot(at.getMiddleBlockX(), at.getMiddleBlockZ());
				}
				if (tried < 60) {
					tried++;
					found += stands ? 1 : 0;
					if (!stands && bad.length() < 420) {
						bad.append(" [").append(why(level, structure.get().value(), at)).append(']');
					}
				}
			}
			System.out.println("[count] seed " + seed + " " + boss.id() + ": " + found + " of " + tried + " = " + found * 100 / tried + " %, patches within " + reach * field + " blocks: "
					+ entry.getValue().size() + ", nearest temple " + nearest + ", " + (System.nanoTime() - begin) / 1_000_000 + " ms, bad:" + bad);
			if (found < tried * 0.8 || nearest < 0) {
				unlucky.add(seed + " " + boss.id() + " " + found + "/" + tried);
			}
		}
	}

	/** The heights around a place, and how many of five points lie in the biome. */
	private static String why(ServerLevel level, Structure structure, ChunkPos at) {
		var generator = level.getChunkSource().getGenerator();
		var random = level.getChunkSource().randomState();
		int least = 999;
		int most = -999;
		int inside = 0;
		for (int i = 0; i < 9; i++) {
			int x = at.getMiddleBlockX() + (i % 3 - 1) * 15;
			int z = at.getMiddleBlockZ() + StoryTempleStructure.SOUTH + (i / 3 - 1) * 15;
			int height = generator.getFirstOccupiedHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, level, random);
			least = Math.min(least, height);
			most = Math.max(most, height);
			inside += structure.biomes().contains(generator.getBiomeSource().getNoiseBiome(x + (i % 3 - 1) * 11 >> 2, 50, z + (i / 3 - 1) * 11 >> 2, random.sampler())) ? 1 : 0;
		}
		return least + ".." + most + " " + inside + "/9";
	}

	private void inWorld(ClientGameTestContext context, TestSingleplayerContext game, StoryBoss boss) {
		game.getServer().runCommand("gamemode creative @a");
		AtomicReference<StoryTemplePiece> temple = new AtomicReference<>();
		game.getServer().runOnServer(s -> temple.set(find(s.overworld(), boss, 2)));
		StoryTemplePiece piece = temple.get();
		BlockPos middle = piece.middle();
		game.getServer().runCommand(piece.cave() ? "effect give @a night_vision infinite" : "effect clear @a");
		pictures(context, game, piece, boss.id(), 2);
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			var biome = level.getBiome(middle).unwrapKey().orElseThrow().identifier();
			check(biome.equals(Crystalbound.id(boss.biome)), boss.id() + " has its temple in its own biome: " + biome);
			int surface = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, middle.getX(), middle.getZ());
			check(!piece.cave() || surface > middle.getY() + 48, "below the ground if it belongs there: " + middle.toShortString() + ", surface " + surface);
			check(level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class, new net.minecraft.world.phys.AABB(middle).inflate(3), d -> d.entityTags().contains(StoryTemplePiece.BEAM)).size() == 1,
					"light stands in it");
			walk(level, piece, piece.cave() ? -21 : -26);
			whole(level, piece);
		});
		visit(context, game, piece);
		descend(context, game, piece);
	}

	/** A temple in the rock, as the ones of the biomes below the ground will be. */
	private static void cavern(ClientGameTestContext context, TestSingleplayerContext game, BlockPos at) {
		AtomicReference<StoryTemplePiece> temple = new AtomicReference<>();
		context.waitTicks(200);
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			StoryTemplePiece piece = StoryTemplePiece.at(StoryBoss.HOROLITH, at, true);
			piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(), ChunkPos.containing(at), at);
			temple.set(piece);
			walk(level, piece, -21);
		});
		game.getServer().runCommand("execute in overworld run gamemode spectator @a");
		game.getServer().runCommand("effect give @a night_vision infinite");
		pictures(context, game, temple.get(), "cave");
	}

	private static void prepare(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("time set " + System.getenv().getOrDefault("TIME", "4000"));
		game.getServer().runCommand("weather clear");
		game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
		game.getServer().runCommand("gamerule minecraft:advance_time false");
		context.runOnClient(mc -> {
			mc.options.renderDistance().set(10);
			mc.options.broadcastOptions();
			mc.options.hideGui = true;
		});
	}

	/** Some temples from different places: none may touch another building. Returns the first. */
	static StoryTemplePiece find(ServerLevel level, StoryBoss boss, int searched) {
		var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id("temple_" + boss.id())));
		check(structure.value() instanceof StoryTempleStructure, "the temple is registered");
		StoryTemplePiece first = null;
		Set<ChunkPos> seen = new HashSet<>();
		for (int i = 0; i < searched; i++) {
			BlockPos from = new BlockPos((i % 3 - 1) * 5000, 64, (i / 3) * 6000);
			long begin = System.nanoTime();
			Pair<BlockPos, ?> found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), from, 60, false);
			long took = (System.nanoTime() - begin) / 1_000_000;
			check(found != null, "a temple of " + boss.id() + " is found from " + from.toShortString() + " after " + took + " ms");
			ChunkPos at = ChunkPos.containing(found.getFirst());
			if (!seen.add(at)) {
				continue;
			}
			StructureStart start = level.getChunk(at.x(), at.z(), net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure.value());
			StoryTemplePiece piece = (StoryTemplePiece) start.getPieces().getFirst();
			System.out.println("[temple] at " + piece.middle().toShortString() + ", " + (int) Math.sqrt(found.getFirst().atY(0).distSqr(from.atY(0))) + " blocks away");
			alone(level, piece);
			if (first == null) {
				first = piece;
				load(level, ChunkPos.containing(piece.middle()));
			}
		}
		return first;
	}

	private static final List<ChunkPos> loaded = new java.util.ArrayList<>();

	static void load(ServerLevel level, ChunkPos middle) {
		loaded.add(middle);
		var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, middle, 6);
		while (!loading.isDone()) {
			if (!level.getChunkSource().pollTask()) {
				Thread.onSpinWait();
			}
		}
	}

	/** No village and no arena may reach into the temple. */
	private static void alone(ServerLevel level, StoryTemplePiece piece) {
		var box = piece.getBoundingBox();
		ChunkPos middle = ChunkPos.containing(piece.middle());
		Set<String> others = new HashSet<>();
		int planned = 0;
		for (int x = middle.x() - 10; x <= middle.x() + 10; x++) {
			for (int z = middle.z() - 10; z <= middle.z() + 10; z++) {
				for (var entry : level.getChunk(x, z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet()) {
					if (entry.getValue().isValid() && (entry.getKey().step() == GenerationStep.Decoration.SURFACE_STRUCTURES || piece.cave() && !(entry.getKey() instanceof net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure)) && !(entry.getKey() instanceof StoryTempleStructure)) {
						planned++;
						if (entry.getValue().getBoundingBox().intersects(box)) {
							others.add(level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(entry.getKey()).toString());
						}
					}
				}
			}
		}
		check(others.isEmpty(), "nothing else stands in the temple: " + others + ", in the area: " + planned);
	}

	private static boolean free(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	/** Two blocks wide and three high all the way from the landscape to the altar, because of the brutes. */
	private static void walk(ServerLevel level, StoryTemplePiece piece, int from) {
		ArrayDeque<BlockPos> next = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		for (int x = -12; x <= 12; x++) {
			for (int y = 14; y > -14; y--) {
				BlockPos pos = piece.world(new BlockPos(x, y, from));
				if (!free(level, pos.below()) && free(level, pos)) {
					next.add(pos);
				}
			}
		}
		BlockPos side = piece.world(new BlockPos(1, 0, 0)).subtract(piece.world(BlockPos.ZERO));
		double nearest = 999;
		while (!next.isEmpty()) {
			BlockPos at = next.poll();
			boolean room = true;
			for (int y = 0; y < 3; y++) {
				room &= free(level, at.above(y)) && free(level, at.offset(side).above(y));
			}
			if (!room || free(level, at.below()) || piece.middle().distManhattan(at) > 60 || !seen.add(at)) {
				continue;
			}
			nearest = Math.min(nearest, Math.sqrt(at.distSqr(piece.middle())));
			for (Direction way : Direction.Plane.HORIZONTAL) {
				for (int y = 1; y >= -3; y--) {
					next.add(at.relative(way).above(y));
				}
			}
		}
		check(nearest < 4.5, "a brute can walk from outside to the altar: " + nearest);
	}

	/** Nothing has grown in the hall or on the roof, and nothing is missing. Twigs may hang over the steps, and vines, grass and snow may come later. */
	private static void whole(ServerLevel level, StoryTemplePiece piece) {
		java.util.Map<String, Integer> foreign = new java.util.TreeMap<>();
		int floating = 0;
		for (int x = -18; x <= 18; x++) {
			for (int z = -14; z <= 14; z++) {
				for (int y = 1; y <= (piece.arena().cave() ? 36 : 50); y++) {
					BlockPos plan = new BlockPos(x, y, z);
					if (y <= 3 && Math.hypot(x, z - 2) < 6 || piece.arena().cave() && z >= 9 && Math.abs(x) <= 6 && y <= 9) {
						// The way to the arena
						continue;
					}
					var state = level.getBlockState(piece.world(plan));
					var planned = piece.planned(plan);
					boolean harmless = planned == null || state.is(planned.getBlock()) || planned.isAir() && ((state.canBeReplaced() || state.getCollisionShape(level, piece.world(plan)).isEmpty()) && state.getFluidState().isEmpty()
							|| state.getBlock() instanceof LeavesBlock && (Math.abs(x) >= 17 || Math.abs(z) >= 13));
					// A cave above the cavern may let a little water fall beside the building, but not into the hall.
					harmless |= piece.arena().cave() && planned.isAir() && state.is(Blocks.WATER) && !state.getFluidState().isSource() && (Math.abs(x) > 8 || Math.abs(z) > 8 || y > 12);
					if (!harmless) {
						foreign.merge(state.getBlock().getDescriptionId() + " for " + planned.getBlock().getDescriptionId(), 1, Integer::sum);
						if (foreign.size() == 1 && foreign.values().iterator().next() == 1) {
							System.out.println("[temple] the first at " + plan.toShortString());
						}
					}
				}
				if (Math.hypot(x, z - 2) >= 6 && (free(level, piece.world(new BlockPos(x, 0, z))) || free(level, piece.world(new BlockPos(x, -1, z))))) {
					floating++;
				}
			}
		}
		// A landmark beside it may touch it with a corner.
		check(foreign.values().stream().mapToInt(i -> i).sum() <= 2, "the temple is as it was built: " + foreign);
		check(floating == 0, "it stands on the ground: " + floating);
	}

	private void visit(ClientGameTestContext context, TestSingleplayerContext game, StoryTemplePiece piece) {
		BlockPos outside = piece.world(new BlockPos(0, 40, -60));
		BlockPos inside = piece.world(new BlockPos(0, 3, -4));
		for (int visit = 1; visit <= 2; visit++) {
			place(game, outside, 0, 0);
			context.waitTicks(30);
			titles.clear();
			place(game, inside, 0, 0);
			context.waitTicks(80);
			int shown = titles.size();
			check(shown == 1 && titles.getFirst().kind() == StoryText.Kind.PLACE, "visit " + visit + " shows the title once: " + titles);
			check(titles.getFirst().big().toString().contains("structure.crystalbound.temple_" + piece.boss().id()),
					"it is the right one: " + titles.getFirst().big().getString());
		}
	}

	/** Down the stairs or through the passage on foot, then the boss awakens. */
	private void descend(ClientGameTestContext context, TestSingleplayerContext game, StoryTemplePiece piece) {
		// The guards of the cult are quicker than the test.
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(piece.middle()).inflate(80)).forEach(net.minecraft.world.entity.Entity::discard);
			ArenaSite arena = piece.arena();
			load(level, ChunkPos.containing(arena.center()));
			int foreign = 0;
			for (BlockPos pos : BlockPos.betweenClosed(arena.center().offset(-65, -arena.depth() - 5, -65), arena.center().offset(65, 50, 65))) {
				BlockPos at = pos.subtract(arena.center());
				double x = at.getX();
				double y = at.getY() + 1;
				double z = at.getZ();
				boolean wall = !Chamber.inside(x, y, z, arena.depth(), 1) && Chamber.inside(x, y, z, arena.depth(), Chamber.WALL) && (z < 40 || Math.abs(x) > 8)
						&& (y < 40 || Math.hypot(x, z) > Chamber.EYE + 2);
				var state = level.getBlockState(pos);
				if (wall && !state.isSolidRender()) {
					if (foreign++ < 3) {
						System.out.println("[temple] " + "wall is " + state + " at " + at.toShortString());
					}
				}
			}
			check(foreign == 0, "the wall around the arena is whole: " + foreign);
			// Half steps at most, so that nobody has to jump.
			Set<BlockPos> seen = new HashSet<>();
			ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(arena.exit()));
			boolean there = false;
			while (!next.isEmpty() && !there) {
				BlockPos at = next.poll();
				if (!seen.add(at)) {
					continue;
				}
				there = at.getY() <= arena.center().getY() + 1 && arena.distance(Vec3.atBottomCenterOf(at)) < 44;
				double height = top(level, at);
				for (Direction way : Direction.Plane.HORIZONTAL) {
					for (int y = 1; y >= -1; y--) {
						BlockPos to = at.relative(way).above(y);
						double step = top(level, to) - height;
						if (step <= 0.6 && step >= -1 && free(level, to.above()) && free(level, to.above(2))) {
							next.add(to);
						}
					}
				}
			}
			check(there, "one can walk from the hall of " + piece.boss().id() + " to the arena: " + seen.size());
			var player = s.getPlayerList().getPlayers().getFirst();
			player.teleportTo(level, arena.center().getX() + 0.5, arena.center().getY() + 0.2, arena.center().getZ() + 47.5, Set.of(), 180, 0, true);
		});
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runCommand("difficulty normal");
		context.waitTicks(60);
		context.takeScreenshot(piece.boss().id() + "_arena");
		context.getInput().holdKeyFor(options -> options.keyUp, 40);
		context.waitTicks(10);
		check(game.getServer().computeOnServer(s -> Cosmos.fighting(s.overworld(), piece.arena()) != null), "the boss awakens");
		context.takeScreenshot(piece.boss().id() + "_awakens");
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("kill @e[type=crystalbound:" + piece.boss().id() + "]");
	}

	/** Height on which one stands in a block, or far away if one cannot. */
	private static double top(ServerLevel level, BlockPos pos) {
		var shape = level.getBlockState(pos).getCollisionShape(level, pos);
		if (!shape.isEmpty()) {
			return shape.max(Direction.Axis.Y) < 0.6 ? pos.getY() + shape.max(Direction.Axis.Y) : 9999;
		}
		return free(level, pos.below()) || level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).max(Direction.Axis.Y) < 1 ? 9999 : pos.getY();
	}

	private static void place(TestSingleplayerContext game, BlockPos to, float yaw, float pitch) {
		game.getServer().runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = player.getAbilities().mayfly;
			player.onUpdateAbilities();
			player.teleportTo(s.overworld(), to.getX() + 0.5, to.getY() + 0.5, to.getZ() + 0.5, Set.of(), yaw, pitch, true);
		});
	}

	private static void look(TestSingleplayerContext game, BlockPos from, BlockPos to, double up) {
		double dx = to.getX() - from.getX();
		double dy = to.getY() + up - from.getY() - 2.12;
		double dz = to.getZ() - from.getZ();
		place(game, from, (float) Math.toDegrees(Math.atan2(dz, dx)) - 90, (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
	}

	private static void loaded(ClientGameTestContext context) {
		for (int i = 0, chunks = 0; i < 30 && chunks < 300; i++) {
			context.waitTicks(10);
			chunks = context.computeOnClient(mc -> mc.level.getChunkSource().getLoadedChunksCount());
		}
		context.waitTicks(40);
	}

	private static void pictures(ClientGameTestContext context, TestSingleplayerContext game, StoryTemplePiece piece, String name) {
		pictures(context, game, piece, name, 6);
	}

	private static void pictures(ClientGameTestContext context, TestSingleplayerContext game, StoryTemplePiece piece, String name, int count) {
		int[][] shots = {{0, 4, -25, 0, 12, 0}, {-22, 18, -26, 0, 10, 0}, {-34, 44, -38, 0, 6, 0}, {0, 3, -7, 0, 6, 9}, {-4, 5, -7, 10, 6, 3}, {30, 34, 36, 0, 10, 0}};
		if (piece.cave()) {
			// There is no landscape around it.
			shots[0] = new int[] {-14, 9, -20, 3, 9, 0};
			shots[1] = new int[] {20, 24, -17, 0, 10, 0};
		}
		String[] names = {"front", "side", "above", "inside", "hall", "back"};
		for (int i = 0; i < count; i++) {
			int[] shot = shots[i];
			look(game, piece.world(new BlockPos(shot[0], shot[1], shot[2])), piece.world(new BlockPos(shot[3], shot[4], shot[5])), 0);
			loaded(context);
			context.takeScreenshot(name + "_" + names[i]);
		}
	}

	private static void gallery(ClientGameTestContext context) {
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			prepare(context, game);
			for (StoryBoss boss : StoryBoss.values()) {
				String wanted = System.getenv("GALLERY");
				if (!wanted.equals("1") && !List.of(wanted.split("/")).contains(boss.id())) {
					continue;
				}
				AtomicReference<StoryTemplePiece> temple = new AtomicReference<>();
				game.getServer().runOnServer(s -> {
					ServerLevel level = s.overworld();
					BlockPos at = new BlockPos(200 + boss.ordinal() * 160, level.getMinY() + 3, 200);
					load(level, ChunkPos.containing(at));
					StoryTemplePiece piece = StoryTemplePiece.at(boss, at, false);
					piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(), ChunkPos.containing(at), at);
					temple.set(piece);
				});
				look(game, temple.get().world(new BlockPos(-24, 26, -36)), temple.get().world(new BlockPos(0, 8, 0)), 0);
				loaded(context);
				context.takeScreenshot("gallery_" + boss.id());
				if (!wanted.equals("1")) {
					pictures(context, game, temple.get(), "gallery_" + boss.id());
				}
			}
		}
	}
}
