package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import com.mojang.datafixers.util.Pair;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryText;
import io.github.crystalbound.story.StoryTravel;
import io.github.crystalbound.story.temple.StoryTemplePiece;
import io.github.crystalbound.story.temple.StoryTempleStructure;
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
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** The first temple of the story in its forest. GALLERY=1 instead shows all twelve in a flat world, SEED repeats a world. */
public class TempleTest implements FabricClientGameTest {
	private static final int SEARCHED = 6;
	private final List<StoryText.Payload> titles = new CopyOnWriteArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		if (System.getenv("GALLERY") != null) {
			gallery(context);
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
			AtomicReference<StoryTemplePiece> temple = new AtomicReference<>();
			game.getServer().runOnServer(s -> temple.set(find(s.overworld())));
			StoryTemplePiece piece = temple.get();
			game.getServer().runOnServer(s -> {
				ServerLevel level = s.overworld();
				check(level.getBlockState(piece.altar()).equals(ModBlocks.STORY_ALTAR.of(StoryBoss.MORROWICK)), "the stone lies on the altar");
				check(level.getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class, new net.minecraft.world.phys.AABB(piece.altar()).inflate(3), d -> d.entityTags().contains(StoryTemplePiece.BEAM)).size() == 1,
						"light stands above it");
				walk(level, piece, -26);
				whole(level, piece);
			});
			visit(context, game, piece);
			pictures(context, game, piece, "temple");
			touch(context, game, piece);
			if (System.getenv("CAVE") != null) {
				cavern(context, game, piece.altar().atY(-35));
			}
		}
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
			whole(level, piece);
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
	private static StoryTemplePiece find(ServerLevel level) {
		var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id("temple_morrowick")));
		check(structure.value() instanceof StoryTempleStructure, "the temple is registered");
		StoryTemplePiece first = null;
		Set<ChunkPos> seen = new HashSet<>();
		for (int i = 0; i < SEARCHED; i++) {
			BlockPos from = new BlockPos((i % 3 - 1) * 5000, 64, (i / 3) * 6000);
			long begin = System.nanoTime();
			Pair<BlockPos, ?> found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), from, 40, false);
			long took = (System.nanoTime() - begin) / 1_000_000;
			check(found != null, "a temple is found from " + from.toShortString() + " after " + took + " ms");
			ChunkPos at = ChunkPos.containing(found.getFirst());
			if (!seen.add(at)) {
				continue;
			}
			StructureStart start = level.getChunk(at.x(), at.z(), net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure.value());
			StoryTemplePiece piece = (StoryTemplePiece) start.getPieces().getFirst();
			System.out.println("[temple] at " + piece.altar().toShortString() + ", " + (int) Math.sqrt(found.getFirst().atY(0).distSqr(from.atY(0))) + " blocks away");
			alone(level, piece);
			if (first == null) {
				first = piece;
				load(level, ChunkPos.containing(piece.altar()));
			}
		}
		return first;
	}

	private static void load(ServerLevel level, ChunkPos middle) {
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
		ChunkPos middle = ChunkPos.containing(piece.altar());
		Set<String> others = new HashSet<>();
		int planned = 0;
		for (int x = middle.x() - 10; x <= middle.x() + 10; x++) {
			for (int z = middle.z() - 10; z <= middle.z() + 10; z++) {
				for (var entry : level.getChunk(x, z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet()) {
					if (entry.getValue().isValid() && entry.getKey().step() == GenerationStep.Decoration.SURFACE_STRUCTURES && !(entry.getKey() instanceof StoryTempleStructure)) {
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
			if (!room || free(level, at.below()) || piece.altar().distManhattan(at) > 60 || !seen.add(at)) {
				continue;
			}
			nearest = Math.min(nearest, Math.sqrt(at.distSqr(piece.altar())));
			for (Direction way : Direction.Plane.HORIZONTAL) {
				for (int y = 1; y >= -3; y--) {
					next.add(at.relative(way).above(y));
				}
			}
		}
		check(nearest < 4.5, "a brute can walk from outside to the altar: " + nearest);
	}

	/** Nothing has grown in the hall or on the roof. Twigs may hang over the steps. */
	private static void whole(ServerLevel level, StoryTemplePiece piece) {
		Set<String> foreign = new HashSet<>();
		int floating = 0;
		for (int x = -18; x <= 18; x++) {
			for (int z = -14; z <= 14; z++) {
				for (int y = 1; y <= 34; y++) {
					var state = level.getBlockState(piece.world(new BlockPos(x, y, z)));
					if (state.getBlock() instanceof LeavesBlock && Math.abs(x) < 17 && Math.abs(z) < 13 || state.is(net.minecraft.tags.BlockTags.DIRT) || state.is(net.minecraft.tags.BlockTags.LOGS) && !state.is(net.minecraft.world.level.block.Blocks.STRIPPED_PALE_OAK_LOG)
							|| state.is(net.minecraft.world.level.block.Blocks.WATER)) {
						foreign.add(state.getBlock().getDescriptionId() + " " + x + " " + y + " " + z);
					}
				}
				if (free(level, piece.world(new BlockPos(x, 0, z))) || free(level, piece.world(new BlockPos(x, -1, z)))) {
					floating++;
				}
			}
		}
		check(foreign.isEmpty(), "no trees in the temple: " + foreign);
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
			check(titles.getFirst().big().getString().equals("Temple of the Last Lantern") || titles.getFirst().big().toString().contains("structure.crystalbound.temple_morrowick"),
					"it is the right one: " + titles.getFirst().big().getString());
		}
	}

	private void touch(ClientGameTestContext context, TestSingleplayerContext game, StoryTemplePiece piece) {
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runCommand("difficulty normal");
		BlockPos altar = piece.altar();
		BlockPos before = piece.world(new BlockPos(0, 4, 2));
		look(game, before, altar, 0.5);
		context.waitTicks(20);
		context.getInput().pressMouse(1);
		context.waitTicks(10);
		boolean travels = game.getServer().computeOnServer(s -> StoryTravel.isRunning());
		context.takeScreenshot("temple_touched");
		check(travels, "touching the altar begins the way to the arena");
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
		int[][] shots = {{0, 4, -25, 0, 12, 0}, {-22, 18, -26, 0, 10, 0}, {-34, 44, -38, 0, 6, 0}, {0, 3, -7, 0, 6, 9}, {-4, 5, -7, 10, 6, 3}, {30, 34, 36, 0, 10, 0}};
		String[] names = {"front", "side", "above", "inside", "hall", "back"};
		for (int i = 0; i < shots.length; i++) {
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
