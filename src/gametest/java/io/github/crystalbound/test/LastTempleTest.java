package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryText;
import io.github.crystalbound.story.last.KeystoneFrameBlock;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.last.LastTemplePiece;
import io.github.crystalbound.story.last.LastTemplePlan;
import io.github.crystalbound.story.last.LastTempleStructure;
import io.github.crystalbound.story.last.StoryLampBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The last temple from the camp to the End and back. SEED chooses the world, PART=pictures only looks at it. */
public class LastTempleTest implements FabricClientGameTest {
	private final List<StoryText.Payload> titles = new CopyOnWriteArrayList<>();
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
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
		String seed = System.getenv().getOrDefault("SEED", "last");
		boolean pictures = "pictures".equals(System.getenv("PART"));
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
			game = world;
			save = world.getWorldSave();
			prepare();
			if (!pictures) {
				server(this::building);
				if ("building".equals(System.getenv("PART"))) {
					return;
				}
				title();
				restStone();
				lamps();
				light();
				door();
				pictures("dark");
				keystones();
			}
			pictures(pictures ? "look" : "lit");
			if (!pictures) {
				enter();
				back();
				strongholds();
			}
		}
		if (pictures || "building".equals(System.getenv("PART"))) {
			return;
		}
		try (TestSingleplayerContext world = save.open()) {
			game = world;
			prepare();
			context.waitTicks(60);
			server(s -> {
				check(Story.world(s).lit(), "the portal is saved as lit");
				check(LastTemplePlan.portal().stream().allMatch(plan -> state(s, plan).is(ModBlocks.COSMOS_PORTAL)), "and shines after a restart");
				check(state(s, new BlockPos(0, 16, -21)).getCollisionShape(s.overworld(), LastTemple.at(new BlockPos(0, 16, -21))).isEmpty(), "the curtain is open now");
			});
			enter();
		}
	}

	private void prepare() {
		for (String command : new String[] {"gamemode creative @a", "difficulty normal", "time set " + System.getenv().getOrDefault("TIME", "13500"), "weather clear", "gamerule minecraft:spawn_mobs false",
				"gamerule minecraft:advance_time false", "gamerule minecraft:advance_weather false"}) {
			game.getServer().runCommand(command);
		}
		context.runOnClient(mc -> {
			mc.options.renderDistance().set(14);
			mc.options.broadcastOptions();
			mc.options.hideGui = true;
		});
		// The Saint has a test of his own.
		server(s -> Story.setWorld(s, Story.world(s).withSaint(true)));
		server(s -> load(s.overworld(), ChunkPos.containing(LastTemple.place()), 9));
	}

	// ---- the building ----
	private void building(MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos place = LastTemple.place();
		System.out.println("[last temple] at " + place + " in " + level.getBiome(place).getRegisteredName());
		var starts = level.getChunk(place).getAllStarts().entrySet().stream().filter(entry -> entry.getKey() instanceof LastTempleStructure && entry.getValue().isValid()).toList();
		check(starts.size() == 1 && starts.getFirst().getValue().getPieces().getFirst().getLocatorPosition().equals(place), "it stands where the world says: " + place);
		int others = 0;
		BoundingBox box = starts.getFirst().getValue().getBoundingBox();
		for (int x = -9; x <= 9; x++) {
			for (int z = -9; z <= 9; z++) {
				for (var entry : level.getChunk((place.getX() >> 4) + x, (place.getZ() >> 4) + z).getAllStarts().entrySet()) {
					if (entry.getValue().isValid() && !(entry.getKey() instanceof LastTempleStructure) && entry.getValue().getBoundingBox().intersects(box) && entry.getValue().getBoundingBox().maxY() > place.getY() - 4) {
						System.out.println("[last temple] " + entry.getKey());
						others++;
					}
				}
			}
		}
		check(others == 0, "no other building reaches into it: " + others);
		// Free ground
		Map<String, Integer> foreign = new HashMap<>();
		int trees = 0;
		for (int x = -45; x <= 45; x++) {
			for (int z = -107; z <= -62; z++) {
				for (int y = -3; y <= 24; y++) {
					var state = state(server, new BlockPos(x, y, z));
					boolean strip = Math.abs(x) > 37 || z < -99;
					if (state.is(BlockTags.LOGS) && !state.is(Blocks.STRIPPED_DARK_OAK_LOG) || state.getBlock() instanceof LeavesBlock && !strip) {
						System.out.println("[last temple] " + state.getBlock() + " at " + x + ", " + y + ", " + z);
						trees++;
					}
				}
			}
		}
		check(trees == 0, "no tree stands in the camp or 8 blocks in front of it, and none hangs over it: " + trees);
		int holes = 0;
		for (int x = -36; x <= 36; x++) {
			for (int z = -98; z <= 36; z++) {
				if (z > -44 || Math.abs(x) <= 9) {
					for (int y = 1; y <= 106; y++) {
						var state = state(server, new BlockPos(x, y, z));
						if (state.is(BlockTags.LOGS) && !state.is(Blocks.STRIPPED_DARK_OAK_LOG) || state.is(BlockTags.DIRT) || !state.getFluidState().isEmpty() || state.getBlock() instanceof LeavesBlock && (y < 8 || Math.abs(x) < 30)) {
							foreign.merge(state.getBlock().getDescriptionId() + (state.is(BlockTags.LOGS) ? " " + x + " " + y + " " + z : ""), 1, Integer::sum);
						}
					}
				}
				holes += state(server, new BlockPos(x, 0, z)).isSolidRender() || state(server, new BlockPos(x, 0, z)).is(Blocks.DIRT_PATH) ? 0 : 1;
			}
		}
		check(foreign.isEmpty(), "nothing grows or flows in it: " + foreign);
		check(holes == 0, "it stands on firm ground: " + holes);
		for (StoryBoss boss : StoryBoss.values()) {
			check(state(server, LastTemplePlan.frame(boss)).equals(ModBlocks.KEYSTONE_FRAME.of(boss)), "the frame of " + boss.id() + " is at " + LastTemplePlan.frame(boss).toShortString());
		}
		int beams = level.getEntitiesOfClass(Display.BlockDisplay.class, new AABB(place).inflate(4, 120, 4), d -> d.entityTags().contains(LastTemplePiece.BEAM)).size();
		check(beams == 2, "two beams of light: " + beams);
		way(server);
		ServerPlayer player = player(server);
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		for (int[] at : new int[][] {{20, 14, -40}, {28, 20, 5}, {0, 74, -10}, {0, 16, 0}, {33, 5, 0}, {0, 16, -21}}) {
			BlockPos pos = LastTemple.at(new BlockPos(at[0], at[1], at[2]));
			boolean broken = player.gameMode.destroyBlock(pos);
			check(!broken && !level.mayInteract(player, pos), "nobody can break or build at " + java.util.Arrays.toString(at) + ": " + level.getBlockState(pos).getBlock().getDescriptionId());
		}
		BlockPos camp = LastTemple.at(new BlockPos(25, 0, -90));
		check(level.mayInteract(player, camp), "but in the camp");
		player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
	}

	/** From the camp to the upper half without any help, with jumps of at most three blocks. Then from the hall through the curtain to the forecourt. */
	private static void way(MinecraftServer server) {
		ServerLevel level = server.overworld();
		Map<BlockPos, Integer> jumps = search(server, new BlockPos(0, 1, -97));
		int gate = jumps.getOrDefault(new BlockPos(0, 15, -25), 99);
		int roof = nearest(jumps, new BlockPos(0, 34, 23));
		int second = nearest(jumps, new BlockPos(0, 44, -15));
		int third = nearest(jumps, new BlockPos(0, 53, 10));
		int upper = nearest(jumps, new BlockPos(0, 64, -7));
		System.out.println("[last temple] widest jumps: gate " + gate + ", roof " + roof + ", second " + second + ", third " + third + ", upper half " + upper);
		check(gate == 1, "one can walk from the camp through the gate");
		check(roof == 1, "and up to the roof");
		check(second == 1, "through the second tier");
		check(third == 1, "through the third tier");
		check(upper <= 3, "and jump over the pieces into the upper half, over " + (upper - 1) + " blocks at most");
		check(jumps.keySet().stream().noneMatch(pos -> pos.getY() > 14 && pos.getY() < 32 && Math.hypot(pos.getX(), pos.getZ()) < 18), "no way leads into the hall without the light");
		for (int y = LastTemplePlan.PORTAL; y < 70; y++) {
			for (BlockPos side : List.of(BlockPos.ZERO, new BlockPos(1, 0, 0), new BlockPos(-1, 0, -1), new BlockPos(2, 0, 2), new BlockPos(0, 0, 3))) {
				check(free(level, LastTemple.at(side.above(y))) || y < 21, "the way down is free at " + side.above(y).toShortString() + " " + state(server, side.above(y)));
			}
		}
		check(nearest(search(server, new BlockPos(0, 15, -15)), new BlockPos(0, 15, -38)) == 99, "for the search the curtain is a wall");
		check(jumps.containsKey(new BlockPos(0, 15, -23)) || jumps.containsKey(new BlockPos(0, 15, -22)), "on the other side of it lies the room behind the gate");
	}

	private static int nearest(Map<BlockPos, Integer> jumps, BlockPos to) {
		return jumps.entrySet().stream().filter(entry -> entry.getKey().distManhattan(to) <= 3).mapToInt(Map.Entry::getValue).min().orElse(99);
	}

	/** Places one can stand on, each with the widest jump on the best way there: 1 is a step, 2 a jump over one block. */
	private static Map<BlockPos, Integer> search(MinecraftServer server, BlockPos from) {
		ServerLevel level = server.overworld();
		Map<BlockPos, Integer> best = new HashMap<>();
		List<ArrayDeque<BlockPos>> next = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			next.add(new ArrayDeque<>());
		}
		next.get(1).add(from);
		for (int wide = 1; wide <= 4; wide++) {
			while (!next.get(wide).isEmpty()) {
				BlockPos at = next.get(wide).poll();
				if (best.containsKey(at)) {
					continue;
				}
				best.put(at, wide);
				double top = top(level, at);
				for (int dx = -4; dx <= 4; dx++) {
					for (int dz = -4; dz <= 4; dz++) {
						int far = Math.max(Math.abs(dx), Math.abs(dz));
						if (far == 0 || Math.hypot(dx, dz) > 4.3 || far == 1 && dx != 0 && dz != 0) {
							continue;
						}
						for (int dy = 1; dy >= -3; dy--) {
							BlockPos to = at.offset(dx, dy, dz);
							if (best.containsKey(to) || Math.abs(to.getX()) > 48 || to.getZ() < -99 || to.getZ() > 36 || !stands(level, to)) {
								continue;
							}
							double up = top(level, to) - top;
							if (up > 1.2 || far == 1 && wide == 1 && up > 1.2 || !open(level, at, to, Math.max(top, top(level, to)))) {
								continue;
							}
							next.get(Math.max(wide, far)).add(to);
						}
					}
				}
			}
		}
		return best;
	}

	/** Free air on the straight line between two places. */
	private static boolean open(ServerLevel level, BlockPos from, BlockPos to, double high) {
		int far = Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getZ() - from.getZ())) * 2;
		int low = (int) Math.ceil(high - 0.01);
		for (int i = 0; i <= far; i++) {
			double x = from.getX() + (to.getX() - from.getX()) * (double) i / far;
			double z = from.getZ() + (to.getZ() - from.getZ()) * (double) i / far;
			for (int y = low; y <= low + (far > 2 ? 2 : 1); y++) {
				if (!free(level, LastTemple.at(BlockPos.containing(x + 0.5, y, z + 0.5)))) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean stands(ServerLevel level, BlockPos plan) {
		BlockPos pos = LastTemple.at(plan);
		double foot = foot(level, pos);
		return foot <= 0.5 && (foot > 0 || !free(level, pos.below()) && foot(level, pos.below()) == 1) && free(level, pos.above()) && (foot == 0 || free(level, pos.above(2)));
	}

	private static double top(ServerLevel level, BlockPos plan) {
		return plan.getY() + foot(level, LastTemple.at(plan));
	}

	private static double foot(ServerLevel level, BlockPos pos) {
		var shape = level.getBlockState(pos).getCollisionShape(level, pos);
		return shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y);
	}

	private static boolean free(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	// ---- on the way ----
	private void title() {
		stand(new Vec3(0, 60, -190), 0, 0);
		context.waitTicks(40);
		titles.clear();
		stand(new Vec3(0, 2, -95), 0, 0);
		context.waitTicks(80);
		check(titles.size() == 1 && titles.getFirst().kind() == StoryText.Kind.PLACE && titles.getFirst().big().toString().contains("structure.crystalbound.last_temple"), "the title is shown once: " + titles);
		context.runOnClient(mc -> mc.options.hideGui = false);
		context.takeScreenshot("title");
		context.runOnClient(mc -> mc.options.hideGui = true);
	}

	private void restStone() {
		game.getServer().runCommand("gamemode survival @a");
		BlockPos stone = LastTemplePlan.REST_STONE;
		look(new Vec3(stone.getX(), stone.getY(), stone.getZ() - 2), new Vec3(stone.getX(), stone.getY() + 0.5, stone.getZ()));
		context.waitTicks(20);
		context.getInput().pressMouse(1);
		context.waitTicks(10);
		server(s -> {
			var respawn = player(s).getRespawnConfig();
			check(respawn != null && respawn.respawnData().pos().distManhattan(LastTemple.at(stone)) <= 1, "the rest stone sets the respawn point: " + respawn);
			player(s).hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), Float.MAX_VALUE);
		});
		context.waitTicks(30);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(40);
		context.runOnClient(mc -> mc.setScreen(null));
		server(s -> check(player(s).isAlive() && player(s).blockPosition().distManhattan(LastTemple.at(stone)) <= 4, "who dies wakes up there: " + plan(player(s))));
		game.getServer().runCommand("gamemode creative @a");
	}

	private void lamps() {
		stand(new Vec3(0, 1, -93), 0, 0);
		context.waitTicks(20);
		server(s -> check(lit(s) == 12, "all lamps burn: " + lit(s)));
		int[] left = {10, 8, 6, 4, 2, 0};
		double[] rows = {-86.5, -79.5, -72.5, -65.5, -56.5, -47.5};
		for (int i = 0; i < 6; i++) {
			int row = i;
			stand(new Vec3(0, LastTemplePlan.FLOOR + 6, rows[i]), 0, 0);
			context.waitTicks(10);
			server(s -> check(lit(s) == left[row], "past " + (row + 1) + " statues " + lit(s) + " lamps are left"));
		}
		stand(new Vec3(0, 40, -121), 0, 0);
		context.waitTicks(20);
		server(s -> check(lit(s) == 12, "they burn again when everybody has left: " + lit(s)));
	}

	private static long lit(MinecraftServer server) {
		return BlockPos.betweenClosedStream(-8, 1, -88, 8, 14, -49).filter(plan -> state(server, plan).is(ModBlocks.STORY_LAMP) && state(server, plan).getValue(StoryLampBlock.LIT)).count();
	}

	private void light() {
		game.getServer().runCommand("gamemode survival @a");
		server(s -> {
			player(s).removeAllEffects();
			player(s).setHealth(player(s).getMaxHealth());
		});
		stand(new Vec3(0, 64, -5.4), 0, 0);
		context.waitTicks(30);
		server(s -> check(plan(player(s)).y >= 63.9, "one can stand before the light: " + plan(player(s))));
		context.getInput().holdKeyFor(options -> options.keyUp, 12);
		context.waitTicks(260);
		server(s -> {
			Vec3 at = plan(player(s));
			check(at.y < 19 && at.y >= 15 && Math.hypot(at.x, at.z) < 19 && player(s).onGround(), "the light carries down into the hall: " + at);
			check(player(s).getHealth() >= player(s).getMaxHealth() - 0.1, "without a wound: " + player(s).getHealth());
		});
		context.takeScreenshot("hall_arrival");
	}

	private void door() {
		stand(new Vec3(0, 15, -16), 180, 0);
		context.waitTicks(30);
		context.getInput().holdKeyFor(options -> options.keyUp, 50);
		context.waitTicks(5);
		server(s -> check(plan(player(s)).z < -23, "one can leave the hall through the curtain: " + plan(player(s))));
		stand(new Vec3(0, 15, -25), 0, 0);
		context.waitTicks(20);
		context.getInput().holdKeyFor(options -> options.keyUp, 40);
		server(s -> check(plan(player(s)).z < -21, "but not come in: " + plan(player(s))));
		stand(new Vec3(0, 15, -38), 0, 0);
		context.waitTicks(20);
		context.getInput().holdKeyFor(options -> options.keyUp, 65);
		server(s -> check(plan(player(s)).z > -27, "the gate stands open: " + plan(player(s))));
	}

	// ---- the portal ----
	private void keystones() {
		// Nothing is used up in creative mode.
		game.getServer().runCommand("gamemode survival @a");
		stand(new Vec3(0, 17, -3.5), 0, 0);
		context.waitTicks(10);
		server(s -> {
			ServerPlayer player = player(s);
			for (StoryBoss boss : StoryBoss.values()) {
				check(LastTemplePlan.portal().stream().noneMatch(plan -> state(s, plan).is(ModBlocks.COSMOS_PORTAL)), "dark before " + boss.id());
				use(player, new ItemStack(ModItems.byName(StoryBoss.values()[(boss.ordinal() + 1) % 12].keystone())), boss);
				check(!state(s, LastTemplePlan.frame(boss)).getValue(KeystoneFrameBlock.LIT), "another Keystone does not fit");
				ItemStack stack = new ItemStack(ModItems.byName(boss.keystone()));
				use(player, stack, boss);
				check(stack.isEmpty() && state(s, LastTemplePlan.frame(boss)).getValue(KeystoneFrameBlock.LIT), "the right one is used up and shines");
			}
			check(Story.world(s).lit() && LastTemplePlan.portal().stream().allMatch(plan -> state(s, plan).is(ModBlocks.COSMOS_PORTAL)), "with twelve the portal lights");
		});
		stand(new Vec3(-10, 15, -10), -45, -5);
		context.waitTicks(25);
	}

	private static void use(ServerPlayer player, ItemStack stack, StoryBoss boss) {
		BlockPos pos = LastTemple.at(LastTemplePlan.frame(boss));
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.gameMode.useItemOn(player, player.level(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	private void enter() {
		game.getServer().runCommand("gamemode survival @a");
		stand(new Vec3(0, 18, 0), 0, 0);
		until("the portal leads to the End", 400, s -> player(s).level().dimension() == Level.END);
		context.waitTicks(60);
	}

	/** Phase 3: only the way back is left of the old portals. */
	private void back() {
		game.getServer().runCommand("gamemode creative @a");
		server(s -> {
			ServerPlayer player = player(s);
			ServerLevel end = (ServerLevel) player.level();
			BlockPos pos = player.blockPosition().above(20);
			end.setBlockAndUpdate(pos, Blocks.END_PORTAL.defaultBlockState());
			player.teleportTo(end, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, Set.of(), 0, 0, true);
		});
		for (int i = 0; i < 200 && game.getServer().computeOnServer(s -> player(s).level().dimension() == Level.END); i++) {
			context.waitTicks(2);
			// After the fight there are texts, which are clicked away here.
			context.runOnClient(mc -> {
				if (mc.player != null && mc.screen instanceof net.minecraft.client.gui.screens.WinScreen) {
					mc.screen.onClose();
				}
			});
		}
		server(s -> check(player(s).level().dimension() == Level.OVERWORLD, "the way out of the End still works"));
		context.waitTicks(40);
		server(s -> {
			ServerLevel level = s.overworld();
			BlockPos pos = player(s).blockPosition().above(30);
			BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1)).forEach(part -> level.setBlockAndUpdate(part, Blocks.END_PORTAL.defaultBlockState()));
			BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, -1, 1)).forEach(part -> level.setBlockAndUpdate(part, Blocks.OBSIDIAN.defaultBlockState()));
			player(s).teleportTo(level, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, Set.of(), 0, 0, true);
		});
		context.waitTicks(120);
		server(s -> check(player(s).level().dimension() == Level.OVERWORLD && s.overworld().getBlockState(player(s).blockPosition()).is(Blocks.END_PORTAL), "an old End portal in the Overworld does nothing"));
	}

	private void strongholds() {
		server(s -> {
			ServerLevel level = s.overworld();
			BlockPos found = level.findNearestMapStructure(StructureTags.EYE_OF_ENDER_LOCATED, BlockPos.ZERO, 100, false);
			check(found != null, "there are strongholds");
			var start = level.getChunk(found).getAllStarts().values().stream().filter(any -> any.isValid() && any.getPieces().stream().anyMatch(piece -> piece instanceof StrongholdPieces.StartPiece)).findFirst().orElseThrow();
			BoundingBox room = start.getPieces().stream().filter(piece -> piece instanceof StrongholdPieces.PortalRoom).findFirst().orElseThrow().getBoundingBox();
			load(level, ChunkPos.containing(room.getCenter()), 2);
			int frames = 0;
			int rubble = 0;
			for (BlockPos pos : BlockPos.betweenClosed(room.minX(), room.minY(), room.minZ(), room.maxX(), room.maxY(), room.maxZ())) {
				var state = level.getBlockState(pos);
				check(!state.is(Blocks.END_PORTAL) && !(state.is(Blocks.END_PORTAL_FRAME) && state.getValue(EndPortalFrameBlock.HAS_EYE)), "no portal and no eye is left");
				frames += state.is(Blocks.END_PORTAL_FRAME) ? 1 : 0;
				rubble += state.is(Blocks.COBBLESTONE) || state.is(Blocks.CRYING_OBSIDIAN) ? 1 : 0;
			}
			check(frames < 12 && rubble > 10, "the portal room at " + room.getCenter().toShortString() + " is a ruin: " + frames + " frames, " + rubble + " pieces of rubble");
		});
	}

	// ---- helpers ----
	private void pictures(String name) {
		game.getServer().runCommand("gamemode spectator @a");
		double[][] shots = {{0, 3, -106, 0, 6, -80}, {-7, 2, -101, 8, 3, -96}, {0, 9, -118, 0, 42, 0}, {-3, 2.5, -96, 0, 14, -40}, {-62, 60, -78, 0, 36, 0}, {4, 3, -76, -14, 7, -66}, {-6, 17, -41, 0, 28, 0}, {0, 16.6, -17, 0, 22, 6}, {-15, 16.6, 6, 4, 19, -4}, {0, 40, 25.5, 0, 38, 14},
				{30, 58, 26, 0, 58, 0}, {0, 57, -20, 4, 62, -8}, {0, 66, -8.5, 0, 63, 2}, {44, 30, 62, 0, 45, 0}, {70, 100, -60, 0, 50, -10}, {15, 46, -16, 9, 53, 12}};
		String[] names = {"edge", "mats", "front", "camp", "side", "road", "forecourt", "hall", "alcoves", "breach", "gap", "entry", "upper", "back", "high", "climb"};
		String only = System.getenv("SHOTS");
		for (int i = 0; i < shots.length; i++) {
			if (only != null && !List.of(only.split("/")).contains(names[i]) || name.equals("dark") && i != 7 && i != 6) {
				continue;
			}
			look(new Vec3(shots[i][0], shots[i][1], shots[i][2]), new Vec3(shots[i][3], shots[i][4], shots[i][5]));
			for (int t = 0, chunks = 0; t < 30 && chunks < 500; t++) {
				context.waitTicks(10);
				chunks = context.computeOnClient(mc -> mc.level.getChunkSource().getLoadedChunksCount());
			}
			context.waitTicks(60);
			context.takeScreenshot(name + "_" + names[i]);
		}
		game.getServer().runCommand("gamemode creative @a");
	}

	private static void load(ServerLevel level, ChunkPos middle, int radius) {
		var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, middle, radius);
		while (!loading.isDone()) {
			if (!level.getChunkSource().pollTask()) {
				Thread.onSpinWait();
			}
		}
	}

	private static net.minecraft.world.level.block.state.BlockState state(MinecraftServer server, BlockPos plan) {
		return server.overworld().getBlockState(LastTemple.at(plan));
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static Vec3 plan(ServerPlayer player) {
		return player.position().subtract(Vec3.atBottomCenterOf(LastTemple.place()));
	}

	/** A place of the plan, where 0 is the middle of the middle block. */
	private void stand(Vec3 plan, float yaw, float pitch) {
		server(s -> {
			ServerPlayer player = player(s);
			Vec3 at = Vec3.atBottomCenterOf(LastTemple.place()).add(plan);
			player.setDeltaMovement(Vec3.ZERO);
			player.getAbilities().flying = player.getAbilities().mayfly && plan.y > 15;
			player.onUpdateAbilities();
			player.teleportTo(s.overworld(), at.x, at.y, at.z, Set.of(), yaw, pitch, true);
		});
	}

	private void look(Vec3 from, Vec3 to) {
		Vec3 way = to.subtract(from.add(0, 1.62, 0));
		stand(from, (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
	}

	private void server(Consumer<MinecraftServer> task) {
		game.getServer().runOnServer(task::accept);
	}

	private void until(String what, int ticks, Function<MinecraftServer, Boolean> done) {
		for (int i = 0; i < ticks; i += 5) {
			if (game.getServer().computeOnServer(done::apply)) {
				check(true, what);
				return;
			}
			context.waitTicks(5);
		}
		check(false, what);
	}
}
