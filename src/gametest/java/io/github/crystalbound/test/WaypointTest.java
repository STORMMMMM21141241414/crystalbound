package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.client.WaypointHud;
import io.github.crystalbound.client.WaypointScreen;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.waypoint.Waypoint;
import io.github.crystalbound.waypoint.WaypointBlock;
import io.github.crystalbound.waypoint.WaypointColor;
import io.github.crystalbound.waypoint.Waypoints;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places, names, uses and breaks waypoints, near and far and in every dimension. */
public class WaypointTest implements FabricClientGameTest {
	private int ground;
	private GlobalPos home;
	private GlobalPos far;
	private GlobalPos nether;

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void on(TestSingleplayerContext game, Predicate<ServerPlayer> test, String what) {
		game.getServer().runOnServer(s -> check(test.test(player(s)), what));
	}

	private static List<Waypoint> all(ServerPlayer p) {
		return Waypoints.all(p.level().getServer());
	}

	private static boolean open(ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.screen instanceof WaypointScreen);
	}

	private static void look(ClientGameTestContext context, float yaw, float pitch) {
		context.runOnClient(mc -> {
			mc.player.setYRot(yaw);
			mc.player.setXRot(pitch);
		});
		context.waitTicks(4);
	}

	/** Puts a waypoint there without the hands of the player. */
	private static GlobalPos put(TestSingleplayerContext game, ResourceKey<Level> dimension, BlockPos pos) {
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.getLevel(dimension);
			level.getChunk(pos);
			BlockPos.betweenClosed(pos.offset(-4, 0, -4), pos.offset(4, 5, 4)).forEach(p -> level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState()));
			BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, -1, 4)).forEach(p -> level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState()));
			level.setBlockAndUpdate(pos, Waypoints.BLOCK.defaultBlockState());
			Waypoints.BLOCK.setPlacedBy(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY);
		});
		return GlobalPos.of(dimension, pos);
	}

	private static void travel(ClientGameTestContext context, GlobalPos from, GlobalPos to, int ticks) {
		context.runOnClient(mc -> ClientPlayNetworking.send(new Waypoints.TravelPayload(from, to)));
		context.waitTicks(ticks);
	}

	private static boolean near(ServerPlayer p, GlobalPos at) {
		return p.level().dimension() == at.dimension() && p.position().distanceTo(at.pos().getCenter()) < 4;
	}

	private void go(TestSingleplayerContext game, GlobalPos at) {
		game.getServer().runOnServer(s -> player(s).teleportTo(s.getLevel(at.dimension()), at.pos().getX() + 0.5, at.pos().getY(), at.pos().getZ() - 1.5, Set.of(), 0, 0, true));
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			GearTest.prepare(context, game);
			ground = game.getServer().computeOnServer(s -> player(s).blockPosition().getY());
			recipe(game);
			placing(context, game);
			travelling(context, game);
			markers(context, game);
			forbidden(context, game);
			arena(context, game);
			gone(context, game);
			save = game.getWorldSave();
		}
		try (TestSingleplayerContext game = save.open()) {
			context.waitTicks(40);
			on(game, p -> all(p).size() == 3 && Waypoints.at(p.level().getServer(), home).name().equals("Home sweet home") && Waypoints.at(p.level().getServer(), home).color() == WaypointColor.EMBER,
					"waypoints, names and colours survive a restart");
			context.runOnClient(mc -> check(WaypointHud.all().size() == 3, "the client gets them again"));
			// Closing a world right after it was opened can block it for ever.
			context.waitTicks(40);
		}
	}

	private static void recipe(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ItemStack e = new ItemStack(ModItems.byName("fire_essence"));
			ItemStack c = new ItemStack(Items.COBBLESTONE);
			ItemStack no = ItemStack.EMPTY;
			CraftingInput input = CraftingInput.of(3, 3, List.of(no, e, no, c, e, c, c, c, c));
			var found = s.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, s.overworld());
			check(found.isPresent() && found.get().value().assemble(input).is(ModItems.byName("waypoint")) && found.get().value().assemble(input).getCount() == 2, "two waypoints from two essences and five stones");
		});
	}

	private void placing(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.byName("waypoint"), 2)));
		look(context, 0, 40);
		context.getInput().pressMouse(1);
		context.waitTicks(8);
		check(open(context), "placing asks for a name");
		on(game, p -> all(p).size() == 1 && p.getMainHandItem().getCount() == 1 && all(p).getFirst().name().equals("Waypoint 1"), "there is one waypoint with a first name");
		home = game.getServer().computeOnServer(s -> all(player(s)).getFirst().at());
		context.takeScreenshot("waypoint_naming_empty");
		context.getInput().typeChars("Home sweet home");
		// The colour with the mouse: the sixth.
		double[] at = context.computeOnClient(mc -> new double[] {(mc.screen.width / 2 - 152 + 164 + 32 + 14) * (double) mc.getWindow().getGuiScale(), (mc.screen.height / 2 - 94 + 73 + 21 + 8) * (double) mc.getWindow().getGuiScale()});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(0);
		context.waitTicks(3);
		context.takeScreenshot("waypoint_naming");
		PlayTest.click(context, "screen.crystalbound.waypoints.save");
		context.waitTicks(5);
		on(game, p -> all(p).getFirst().name().equals("Home sweet home") && all(p).getFirst().color() == WaypointColor.EMBER
				&& p.level().getBlockState(home.pos()).getValue(WaypointBlock.COLOR) == WaypointColor.EMBER, "it takes the name and the colour, and so does the block");
		context.takeScreenshot("waypoint_alone");
		PlayTest.click(context, "screen.crystalbound.waypoints.rename");
		context.getInput().typeChars("   ");
		PlayTest.click(context, "screen.crystalbound.waypoints.save");
		context.waitTicks(4);
		on(game, p -> all(p).getFirst().name().equals("Home sweet home"), "an empty name keeps the old one");
		context.runOnClient(mc -> mc.screen.onClose());
		context.waitTicks(10);
		context.takeScreenshot("waypoint_block");
		// All colours in a row, only for the picture.
		game.getServer().runOnServer(s -> {
			for (WaypointColor color : WaypointColor.values()) {
				player(s).level().setBlockAndUpdate(home.pos().offset(color.ordinal() * 2 - 7, 0, 4), Waypoints.BLOCK.defaultBlockState().setValue(WaypointBlock.COLOR, color));
			}
		});
		game.getServer().runCommand("time set 13500");
		look(context, 0, 12);
		context.waitTicks(20);
		context.takeScreenshot("waypoint_colors");
		game.getServer().runCommand("time set noon");
		game.getServer().runOnServer(s -> BlockPos.betweenClosed(home.pos().offset(-7, 0, 4), home.pos().offset(7, 0, 4)).forEach(pos -> player(s).level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState())));
	}

	private void travelling(ClientGameTestContext context, TestSingleplayerContext game) {
		far = put(game, Level.OVERWORLD, new BlockPos(5000, ground, -3000));
		nether = put(game, Level.NETHER, new BlockPos(100, 70, 100));
		on(game, p -> all(p).size() == 3 && all(p).stream().map(Waypoint::name).distinct().count() == 3, "three waypoints with different names");
		look(context, 0, 40);
		context.getInput().pressMouse(1);
		context.waitTicks(6);
		check(open(context), "a click opens the list");
		on(game, p -> all(p).size() == 3 && p.getMainHandItem().getCount() == 1, "and does not place the one in the hand");
		context.getInput().setCursorPos(3, 3);
		context.waitTicks(2);
		context.takeScreenshot("waypoint_screen");
		// The far one is chosen already: the way with the mouse.
		PlayTest.click(context, "screen.crystalbound.waypoints.travel");
		check(!open(context), "the book closes");
		context.waitTicks(22);
		context.takeScreenshot("waypoint_effect");
		context.waitTicks(40);
		on(game, p -> near(p, far) && p.level().noCollision(p) && p.onGround(), "after two seconds the player stands beside the far one");
		context.waitTicks(40);
		context.takeScreenshot("waypoint_arrived");
		on(game, p -> p.getHealth() == p.getMaxHealth() && near(p, far), "and is well");
		travel(context, far, nether, 100);
		on(game, p -> near(p, nether), "to the Nether");
		context.waitTicks(30);
		context.takeScreenshot("waypoint_nether");
		context.runOnClient(mc -> check(WaypointHud.marks().stream().noneMatch(m -> m.waypoint().at().dimension() != Level.NETHER), "no markers from other dimensions"));
		travel(context, nether, home, 100);
		on(game, p -> near(p, home), "and home again");
		travel(context, far, nether, 60);
		on(game, p -> near(p, home), "only from a waypoint beside the player");
		// Interrupted by a hit, and by walking away.
		travel(context, home, far, 15);
		game.getServer().runOnServer(s -> player(s).hurtServer(player(s).level(), player(s).damageSources().generic(), 1));
		context.waitTicks(40);
		on(game, p -> near(p, home), "a hit interrupts the journey");
		context.waitTicks(20);
		travel(context, home, far, 15);
		game.getServer().runOnServer(s -> player(s).teleportTo(player(s).getX() - 4, player(s).getY(), player(s).getZ()));
		context.waitTicks(40);
		on(game, p -> p.level().dimension() == Level.OVERWORLD && p.getX() < 100, "and so does walking away");
		go(game, home);
		context.waitTicks(10);
		// The goal is walled in, then hangs in the air.
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos.betweenClosed(far.pos().offset(-4, 0, -4), far.pos().offset(4, 5, 4)).forEach(pos -> {
				if (!pos.equals(far.pos())) {
					level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
				}
			});
		});
		travel(context, home, far, 60);
		on(game, p -> near(p, home), "nobody arrives inside of stone");
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos.betweenClosed(far.pos().offset(-4, 0, -4), far.pos().offset(4, 5, 4)).forEach(pos -> {
				if (!pos.equals(far.pos())) {
					level.setBlockAndUpdate(pos, pos.getY() == far.pos().getY() ? Blocks.LAVA.defaultBlockState() : Blocks.AIR.defaultBlockState());
				}
			});
		});
		travel(context, home, far, 60);
		on(game, p -> near(p, home) && !p.isOnFire(), "nor in lava");
		game.getServer().runOnServer(s -> BlockPos.betweenClosed(far.pos().offset(-5, 0, -5), far.pos().offset(5, 0, 5)).forEach(pos -> {
			if (!pos.equals(far.pos())) {
				s.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			}
		}));
	}

	private void markers(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> player(s).teleportTo(s.overworld(), home.pos().getX() + 0.5, ground, home.pos().getZ() - 24.5, Set.of(), 0, 0, true));
		context.waitTicks(20);
		look(context, 0, 0);
		context.takeScreenshot("waypoint_marker");
		context.runOnClient(mc -> {
			WaypointHud.Mark mark = mark(home);
			check(!mark.edge() && Math.abs(mark.x() - mc.getWindow().getGuiScaledWidth() / 2) < 12, "the marker stands over the waypoint: " + mark);
			check(mark(far).edge(), "the far one is at the edge");
		});
		look(context, 180, 0);
		context.takeScreenshot("waypoint_marker_behind");
		context.runOnClient(mc -> check(mark(home).edge(), "behind the player it is at the edge: " + mark(home)));
		look(context, 60, 0);
		context.runOnClient(mc -> check(mark(home).edge() && mark(home).x() < 30, "on the left if it is there: " + mark(home)));
		look(context, 120, 0);
		context.runOnClient(mc -> check(mark(home).edge() && mark(home).x() < 30, "also half behind: " + mark(home)));
		look(context, -120, 0);
		context.runOnClient(mc -> check(mark(home).edge() && mark(home).x() > mc.getWindow().getGuiScaledWidth() - 30, "and on the right: " + mark(home)));
		// Towards the one 5800 blocks away
		look(context, (float) Math.toDegrees(Math.atan2(-(5000 - home.pos().getX()), -3000 - home.pos().getZ() + 24)), 0);
		context.takeScreenshot("waypoint_marker_far");
		context.runOnClient(mc -> check(!mark(far).edge(), "the way to a far one can be seen: " + mark(far)));
		// Off and on in the book.
		go(game, home);
		context.waitTicks(10);
		look(context, 0, 40);
		context.runOnClient(mc -> check(WaypointHud.marks().stream().noneMatch(m -> m.waypoint().at().equals(home)), "no marker right before the block"));
		context.getInput().pressMouse(1);
		context.waitTicks(6);
		PlayTest.click(context, "screen.crystalbound.waypoints.marker.on");
		context.waitTicks(5);
		context.getInput().setCursorPos(3, 3);
		context.waitTicks(2);
		context.takeScreenshot("waypoint_screen_marker_off");
		on(game, p -> !Waypoints.at(p.level().getServer(), far).marker() && Waypoints.at(p.level().getServer(), home).marker(), "a marker can be turned off for one of them");
		context.runOnClient(mc -> mc.screen.onClose());
		context.waitTicks(3);
		context.runOnClient(mc -> check(WaypointHud.marks().stream().noneMatch(m -> m.waypoint().at().equals(far)), "then it is not shown"));
		// Many in the list
		game.getServer().runOnServer(s -> {
			for (int i = 0; i < 12; i++) {
				BlockPos pos = home.pos().offset(20 + i * 3, 0, i % 5 * 2 - 30);
				s.overworld().setBlockAndUpdate(pos, Waypoints.BLOCK.defaultBlockState());
				Waypoints.BLOCK.setPlacedBy(s.overworld(), pos, s.overworld().getBlockState(pos), null, ItemStack.EMPTY);
			}
		});
		context.waitTicks(4);
		context.getInput().pressMouse(1);
		context.waitTicks(6);
		context.getInput().setCursorPos(3, 3);
		context.waitTicks(2);
		context.takeScreenshot("waypoint_screen_many");
		context.getInput().scroll(-1);
		context.getInput().scroll(-1);
		context.waitTicks(3);
		context.takeScreenshot("waypoint_screen_scrolled");
		context.runOnClient(mc -> mc.screen.onClose());
		look(context, -140, -5);
		context.takeScreenshot("waypoint_marker_many");
		game.getServer().runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(home.pos().getX() + 18, ground, home.pos().getZ() - 34, home.pos().getX() + 60, ground, home.pos().getZ() - 18));
		context.waitTicks(15);
		on(game, p -> all(p).size() == 3, "/fill removes them as well");
	}

	private static WaypointHud.Mark mark(GlobalPos at) {
		return WaypointHud.marks().stream().filter(m -> m.waypoint().at().equals(at)).findFirst().orElseThrow(() -> new AssertionError("no marker for " + at + " in " + WaypointHud.marks()));
	}

	private static boolean place(ServerPlayer p, ServerLevel level, BlockPos pos) {
		level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		ItemStack stack = new ItemStack(ModItems.byName("waypoint"));
		p.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new net.minecraft.world.item.context.UseOnContext(level, p, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false)));
		return level.getBlockState(pos).is(Waypoints.BLOCK);
	}

	private void forbidden(ClientGameTestContext context, TestSingleplayerContext game) {
		// A boss is near.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Boss boss = ModEntities.boss(BossKind.MYCELIA).create(p.level(), EntitySpawnReason.COMMAND);
			boss.setNoAi(true);
			boss.snapTo(p.getX() + 30, p.getY(), p.getZ(), 0, 0);
			p.level().addFreshEntity(boss);
		});
		travel(context, home, far, 60);
		on(game, p -> near(p, home), "no journey during a boss fight");
		look(context, 0, 40);
		context.getInput().pressMouse(1);
		context.waitTicks(6);
		context.takeScreenshot("waypoint_screen_fight");
		context.runOnClient(mc -> mc.setScreen(null));
		game.getServer().runOnServer(s -> player(s).level().getEntitiesOfClass(Boss.class, player(s).getBoundingBox().inflate(100)).forEach(b -> b.discard()));
		context.waitTicks(5);
		// Story places
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(place(p, s.overworld(), home.pos().offset(0, 0, -8)), "the same way of placing works outside");
			s.overworld().setBlockAndUpdate(home.pos().offset(0, 0, -8), Blocks.AIR.defaultBlockState());
		});
		context.waitTicks(15);
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.getLevel(Level.END);
			BlockPos.betweenClosed(20, 99, 20, 26, 99, 26).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
			player(s).teleportTo(level, 23.5, 100, 23.5, Set.of(), 0, 0, true);
		});
		context.waitTicks(30);
		on(game, p -> !place(p, p.level(), new BlockPos(24, 100, 25)) && p.getMainHandItem().getCount() == 1 && all(p).size() == 3, "nothing can be placed in the middle of the End");
		context.runOnClient(mc -> mc.setScreen(null));
		// Even if one stood there, by a command, nobody could leave with it.
		GlobalPos wrong = put(game, Level.END, new BlockPos(24, 100, 25));
		travel(context, wrong, home, 60);
		on(game, p -> p.level().dimension() == Level.END, "nobody leaves the island of the End with one");
		go(game, home);
		context.waitTicks(30);
		travel(context, home, wrong, 60);
		on(game, p -> near(p, home), "or gets there");
		game.getServer().runOnServer(s -> s.getLevel(Level.END).setBlockAndUpdate(wrong.pos(), Blocks.AIR.defaultBlockState()));
		on(game, p -> all(p).size() == 3, "it goes with its block at once, even far away");
	}

	/** An arena of the story below its temple. */
	private void arena(ClientGameTestContext context, TestSingleplayerContext game) {
		BlockPos center = Arenas.site(StoryBoss.MORROWICK).center();
		BlockPos south = center.offset(0, 0, 38);
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runOnServer(s -> {
			Arenas.build(s.overworld(), StoryBoss.MORROWICK);
			player(s).teleportTo(s.overworld(), south.getX() + 0.5, south.getY(), south.getZ() - 1.5, Set.of(), 180, 0, true);
		});
		context.waitTicks(20);
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Boss boss = Cosmos.awaken(s.overworld(), Arenas.site(StoryBoss.MORROWICK));
			check(Cosmos.fighting(s.overworld(), Arenas.site(StoryBoss.MORROWICK)) == boss, "a boss of the story is awake");
			check("in_fight".equals(Waypoints.problem(p)), "nobody travels out of its fight");
			ItemStack stack = new ItemStack(ModItems.byName("waypoint"));
			p.setItemInHand(InteractionHand.MAIN_HAND, stack);
			stack.useOn(new net.minecraft.world.item.context.UseOnContext(s.overworld(), p, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atBottomCenterOf(south), Direction.UP, south.below(), false)));
			check(!s.overworld().getBlockState(south).is(Waypoints.BLOCK) && stack.getCount() == 1 && all(p).size() == 3, "nothing can be placed in the arena");
			// By a command one could stand there.
			s.overworld().setBlockAndUpdate(south, Waypoints.BLOCK.defaultBlockState());
			Waypoints.BLOCK.setPlacedBy(s.overworld(), south, s.overworld().getBlockState(south), null, ItemStack.EMPTY);
		});
		GlobalPos wrong = GlobalPos.of(Level.OVERWORLD, south);
		travel(context, wrong, home, 60);
		on(game, p -> p.position().distanceTo(Vec3.atBottomCenterOf(center)) < 60, "even a waypoint in the arena leads nobody out of the fight");
		game.getServer().runOnServer(s -> {
			player(s).setGameMode(GameType.CREATIVE);
			Cosmos.fighting(s.overworld(), Arenas.site(StoryBoss.MORROWICK)).discard();
			check("silent".equals(Waypoints.problem(player(s))), "without a boss it is silent there");
		});
		go(game, home);
		context.waitTicks(30);
		travel(context, home, wrong, 60);
		on(game, p -> near(p, home), "nobody travels into an arena");
		game.getServer().runOnServer(s -> {
			s.overworld().setBlockAndUpdate(south, Blocks.AIR.defaultBlockState());
			player(s).setGameMode(GameType.SURVIVAL);
			player(s).setHealth(player(s).getMaxHealth());
			check(all(player(s)).size() == 3, "it is gone again");
		});
	}

	private void gone(ClientGameTestContext context, TestSingleplayerContext game) {
		GlobalPos last = put(game, Level.OVERWORLD, home.pos().offset(0, 0, -5));
		go(game, last);
		game.getServer().runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE)));
		context.waitTicks(10);
		on(game, p -> all(p).size() == 4, "a fourth one");
		game.getServer().runOnServer(s -> player(s).gameMode.destroyBlock(last.pos()));
		context.waitTicks(15);
		on(game, p -> all(p).size() == 3 && Waypoints.at(p.level().getServer(), last) == null, "breaking the block removes the waypoint");
		on(game, p -> p.getInventory().countItem(ModItems.byName("waypoint")) + p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(8), i -> i.getItem().is(ModItems.byName("waypoint"))).size() == 1, "and drops it once");
		context.runOnClient(mc -> check(WaypointHud.all().size() == 3, "the client knows"));
	}
}
