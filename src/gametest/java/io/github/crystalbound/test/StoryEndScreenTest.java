package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.client.DangerHud;
import io.github.crystalbound.client.EndSky;
import io.github.crystalbound.client.HeartScreen;
import io.github.crystalbound.client.StoryHud;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryText;
import io.github.crystalbound.story.StoryText.Kind;
import io.github.crystalbound.story.last.BlackoutPayload;
import io.github.crystalbound.story.last.EyesPayload;
import io.github.crystalbound.story.last.HeartAnswerPayload;
import io.github.crystalbound.story.last.HeartPayload;
import io.github.crystalbound.story.last.KeystoneFrameBlock;
import io.github.crystalbound.story.last.StarDoorBlock;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

/** The blocks of the last temple, “His” eyes in the End, the words of the narrator, the question of the Heart and the dark. */
public class StoryEndScreenTest implements FabricClientGameTest {
	private static final List<String> TEXTS = List.of("item.crystalbound.unknown_compass", "item.crystalbound.heart_of_the_herald", "message.crystalbound.rest_stone",
			"message.crystalbound.portal.silent", "message.crystalbound.heart.silent", "message.crystalbound.heart.no", "structure.crystalbound.last_temple", "story.crystalbound.saved", "story.crystalbound.saved.small");

	private static volatile Boolean answer;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getClientLevel().waitForChunksRender();
			game.getServer().runCommand("time set 6000");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("gamemode creative @a");
			check(context.computeOnClient(mc -> TEXTS.stream().allMatch(I18n::exists)), "all texts are there");
			blocks(context, game);
			danger(context, game);
			items(context, game);
			heart(context, game);
			eyes(context, game);
			reveal(context, game);
			dark(context, game);
		}
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void send(TestSingleplayerContext game, CustomPacketPayload payload) {
		game.getServer().runOnServer(s -> Network.send(player(s), payload));
	}

	private static void blocks(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			ServerLevel level = player.level();
			for (StoryBoss boss : StoryBoss.values()) {
				BlockPos pos = new BlockPos(boss.ordinal() % 6 - 3, -60, 3 + boss.ordinal() / 6 * 2);
				level.setBlockAndUpdate(pos, ModBlocks.KEYSTONE_FRAME.of(boss));
				level.setBlockAndUpdate(pos.south(), ModBlocks.KEYSTONE_FRAME.of(boss).setValue(KeystoneFrameBlock.LIT, true));
			}
			for (int x = 0; x < 3; x++) {
				for (int y = 0; y < 4; y++) {
					level.setBlockAndUpdate(new BlockPos(x - 6, y - 60, 11), ModBlocks.STAR_DOOR.defaultBlockState().setValue(StarDoorBlock.FACING, Direction.NORTH));
					level.setBlockAndUpdate(new BlockPos(x + 1, y - 60, 11), ModBlocks.STAR_DOOR.defaultBlockState().setValue(StarDoorBlock.FACING, Direction.NORTH).setValue(StarDoorBlock.OPEN, true));
				}
			}
			level.setBlockAndUpdate(new BlockPos(-2, -60, 10), ModBlocks.REST_STONE.defaultBlockState());
			for (BlockPos pos : BlockPos.betweenClosed(5, -60, 8, 7, -60, 10)) {
				level.setBlockAndUpdate(pos, ModBlocks.COSMOS_PORTAL.defaultBlockState());
			}
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			player.teleportTo(level, 0.5, -57.5, -1, Set.of(), 0, 32, true);
		});
		context.runOnClient(mc -> mc.options.hideGui = true);
		context.waitTicks(40);
		context.takeScreenshot("end_blocks");
		game.getServer().runCommand("time set 18000");
		context.waitTicks(20);
		context.takeScreenshot("end_blocks_night");
		context.runOnClient(mc -> mc.options.hideGui = false);
		game.getServer().runCommand("fill -8 -60 2 8 -55 12 air");
	}

	private static void danger(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			Network.send(player(s), new Network.DangerPayload("biome.minecraft.plains", 12));
			StoryText.show(player(s), Kind.PLACE, 0xC8B8FF, "structure.crystalbound.last_temple");
		});
		context.waitTicks(40);
		check(context.computeOnClient(mc -> StoryHud.shown() != null && !DangerHud.visible()), "only the title is at the top");
		context.takeScreenshot("end_title_without_danger");
		context.waitFor(mc -> StoryHud.shown() == null, 200);
		context.waitTicks(25);
		check(context.computeOnClient(mc -> DangerHud.visible()), "the Danger Level comes after it");
		context.takeScreenshot("end_danger_after_title");
		context.waitTicks(100);
		check(context.computeOnClient(mc -> !DangerHud.visible()), "and goes again");
	}

	private static void items(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			player.getInventory().setItem(0, Story.compass(s));
			player.getInventory().setItem(1, new ItemStack(ModItems.byName("heart_of_the_herald")));
		});
		context.waitTicks(40);
		context.takeScreenshot("end_compass");
		context.runOnClient(mc -> mc.player.setYRot(120));
		context.waitTicks(40);
		context.takeScreenshot("end_compass_turned");
	}

	private static void heart(ClientGameTestContext context, TestSingleplayerContext game) {
		// The mod itself only listens to whoever holds the Heart in the End.
		game.getServer().runOnServer(s -> {
			ServerPlayNetworking.unregisterGlobalReceiver(HeartAnswerPayload.TYPE.id());
			ServerPlayNetworking.registerGlobalReceiver(HeartAnswerPayload.TYPE, (payload, networking) -> answer = payload.yes());
		});
		send(game, new HeartPayload(0, 1));
		context.waitTicks(10);
		check(asked(context), "the Heart asks first");
		context.takeScreenshot("end_heart_wait");
		context.waitTicks(30);
		context.takeScreenshot("end_heart");
		context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTicks(5);
		check(!asked(context) && Boolean.FALSE.equals(answer), "leaving it is a no");
		send(game, new HeartPayload(1, 3));
		context.waitTicks(40);
		double[] at = context.computeOnClient(mc -> mc.screen.children().stream().map(child -> (AbstractWidget) child)
				.filter(button -> button.getMessage().getString().equals(I18n.get("screen.crystalbound.heart.yes")))
				.map(button -> new double[] {(button.getX() + button.getWidth() / 2.0) * mc.getWindow().getGuiScale(), (button.getY() + button.getHeight() / 2.0) * mc.getWindow().getGuiScale()}).findFirst().orElseThrow());
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(3);
		context.takeScreenshot("end_heart_pointed");
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
		check(Boolean.TRUE.equals(answer), "a yes arrives");
		send(game, new HeartPayload(2, 3));
		context.waitTicks(5);
		context.takeScreenshot("end_heart_several");
		// Minecraft never makes a screen smaller than 320 x 240.
		context.getInput().resizeWindow(640, 480);
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.screen.width == 320 && mc.screen.children().stream().allMatch(child -> ((AbstractWidget) child).getBottom() <= mc.screen.height)), "the Heart fits into the smallest window");
		context.takeScreenshot("end_heart_small_window");
		context.getInput().resizeWindow(854, 480);
		context.waitTicks(5);
		send(game, new HeartPayload(0, 0));
		context.waitTicks(5);
		check(!asked(context), "the question is over");
	}

	private static boolean asked(ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.screen instanceof HeartScreen);
	}

	private static void eyes(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerLevel end = s.getLevel(Level.END);
			// Far from the island, where Herald of the Cosmos would open and close them.
			for (BlockPos pos : BlockPos.betweenClosed(188, 200, -12, 212, 200, 12)) {
				end.setBlockAndUpdate(pos, Blocks.END_STONE.defaultBlockState());
			}
			player(s).teleportTo(end, 200.5, 201, 0.5, Set.of(), 180, -20, true);
		});
		context.waitTicks(80);
		game.getClientLevel().waitForChunksRender();
		context.runOnClient(mc -> mc.options.hideGui = true);
		look(context, 192, -24);
		context.takeScreenshot("end_sky_without");
		check(open(context) == 0, "no eyes at first");
		send(game, new EyesPayload(7, false, false, false));
		context.waitTicks(40);
		look(context, 192, -24);
		context.takeScreenshot("end_eyes_few");
		send(game, new EyesPayload(420, false, false, false));
		context.waitTicks(12);
		context.takeScreenshot("end_eyes_opening");
		context.waitTicks(28);
		for (int turn : new int[] {192, 282, 12, 102}) {
			look(context, turn, -24);
			context.takeScreenshot("end_eyes_many_" + turn);
		}
		check(context.computeOnClient(mc -> EndSky.astray()) == 0, "all of them look at whoever stands still");
		look(context, 192, -24);
		context.getInput().holdKey(options -> options.keyLeft);
		context.waitTicks(15);
		float moving = context.computeOnClient(mc -> EndSky.astray());
		context.takeScreenshot("end_eyes_follow");
		context.getInput().releaseKey(options -> options.keyLeft);
		check(moving > 0.5F, "they come after whoever walks: " + moving);
		context.waitTicks(70);
		check(context.computeOnClient(mc -> EndSky.astray()) == 0, "and look at the player again");
		context.takeScreenshot("end_eyes_found");
		send(game, new EyesPayload(660, true, false, false));
		context.waitTicks(40);
		look(context, 192, -24);
		context.takeScreenshot("end_eyes_stare");
		look(context, 192, -88);
		context.takeScreenshot("end_eyes_above");
		look(context, 192, -24);
		send(game, new EyesPayload(0, false, false, false));
		context.waitTicks(4);
		context.takeScreenshot("end_eyes_closing");
		context.waitTicks(20);
		check(open(context) == 0, "all are closed");
		context.takeScreenshot("end_eyes_closed");
		context.waitTicks(40);
		check(context.computeOnClient(mc -> !StoryHud.alone()), "nothing is hidden before the words");
		send(game, new EyesPayload(660, true, false, false));
		context.waitTicks(40);
		context.runOnClient(mc -> mc.options.hideGui = false);
		check(context.computeOnClient(mc -> StoryHud.alone()), "the eyes hide everything else");
	}

	private static float open(ClientGameTestContext context) {
		return context.computeOnClient(mc -> EndSky.open());
	}

	private static void look(ClientGameTestContext context, float yaw, float pitch) {
		context.runOnClient(mc -> {
			mc.player.setYRot(yaw);
			mc.player.setXRot(pitch);
		});
		context.waitTicks(10);
	}

	private static void reveal(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			for (int i = 1; i <= 8; i++) {
				StoryText.show(player(s), Kind.NARRATOR, 0xC8B8FF, "story.crystalbound.reveal." + i);
			}
		});
		for (int i = 1; i <= 8; i++) {
			String key = "story.crystalbound.reveal." + i;
			int number = i;
			context.waitFor(mc -> StoryHud.shown() != null && StoryHud.shown().big().getString().equals(I18n.get(key)), 200);
			if (number == 1) {
				context.waitTicks(4);
				context.takeScreenshot("end_reveal_fades_in");
			}
			context.waitTicks(30);
			check(context.computeOnClient(mc -> StoryHud.alone()), "nothing else on the screen in line " + number);
			context.takeScreenshot("end_reveal_" + number);
		}
		context.waitFor(mc -> StoryHud.shown() == null, 200);
		send(game, new EyesPayload(0, false, false, false));
		context.waitTicks(80);
		check(context.computeOnClient(mc -> StoryHud.alone()), "the hand does not come back at once");
		game.getServer().runOnServer(s -> StoryText.show(List.of(player(s)), Kind.ENDING, 0xB08CFF, Component.translatable("story.crystalbound.saved"),
				Component.translatable("story.crystalbound.saved.small")));
		context.waitFor(mc -> StoryHud.shown() != null);
		context.waitTicks(70);
		context.takeScreenshot("end_saved_alone");
		context.waitTicks(25);
		context.takeScreenshot("end_saved_fades_in");
		context.waitTicks(30);
		context.takeScreenshot("end_saved");
		context.waitFor(mc -> StoryHud.shown() == null, 300);
		context.waitTicks(60);
		check(context.computeOnClient(mc -> !StoryHud.alone()), "then everything is back");
		context.takeScreenshot("end_after");
	}

	private static void dark(ClientGameTestContext context, TestSingleplayerContext game) {
		send(game, new BlackoutPayload(80));
		context.waitTicks(6);
		context.takeScreenshot("end_dark_begins");
		context.waitTicks(20);
		game.getServer().runOnServer(s -> player(s).teleportTo(s.overworld(), 0.5, -60, 0.5, Set.of(), 0, 0, true));
		context.waitTicks(20);
		context.takeScreenshot("end_dark");
		context.waitTicks(55);
		context.takeScreenshot("end_dawn");
		context.waitTicks(40);
		context.takeScreenshot("end_day");
	}
}
