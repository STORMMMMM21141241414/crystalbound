package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.client.BossIntro;
import io.github.crystalbound.client.StoryHud;
import io.github.crystalbound.story.ArenaLanternBlock;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryProgress;
import io.github.crystalbound.story.StoryText;
import io.github.crystalbound.story.StoryText.Kind;
import io.github.crystalbound.story.StoryTravel;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What the story shows on the screen: its texts one after the other, the stars of the teleport, the sky of the arenas, the Keystones and its blocks. */
public class StoryScreenTest implements FabricClientGameTest {
	private Boss boss;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getClientLevel().waitForChunksRender();
			game.getServer().runCommand("time set 14000");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("gamemode creative @a");
			names(context);
			texts(context, game);
			stars(context, game);
			keystones(context, game);
			blocks(context, game);
			intro(context, game);
			sky(context, game);
		}
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void names(ClientGameTestContext context) {
		for (StoryBoss story : StoryBoss.values()) {
			check(context.computeOnClient(mc -> I18n.exists("item.crystalbound." + story.keystone()) && I18n.exists("structure.crystalbound.temple_" + story.id())
					&& I18n.exists("boss.crystalbound." + story.id() + ".hint") == story.hint), story.id() + " has its texts");
		}
	}

	private static void show(TestSingleplayerContext game, Kind kind, int color, String big, String small) {
		game.getServer().runOnServer(s -> StoryText.show(List.of(player(s)), kind, color, Component.literal(big), Component.literal(small)));
	}

	private static Kind shown(ClientGameTestContext context) {
		return context.computeOnClient(mc -> StoryHud.shown() == null ? null : StoryHud.shown().kind());
	}

	private static void texts(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> StoryText.show(player(s), Kind.PLACE, 0xFFB648, "structure.crystalbound.temple_morrowick"));
		show(game, Kind.NAME, 0x4C8CFF, "The Saint", "of “???”");
		context.waitTicks(40);
		check(shown(context) == Kind.PLACE, "the place comes first");
		context.takeScreenshot("story_place");
		context.waitTicks(90);
		check(shown(context) == Kind.NAME, "then the name");
		context.takeScreenshot("story_name");
		game.getServer().runOnServer(s -> Network.send(player(s), new StoryText.Clear()));
		context.waitTicks(20);
		check(shown(context) == null, "cleared");
		show(game, Kind.LINE, 0x6FC8FF, "“Again?”", "");
		picture(context, "story_line");
		show(game, Kind.NARRATOR, 0xC8B8FF, "There you are. Again.", "");
		picture(context, "story_narrator_short");
		String longest = "“He” whose gaze you drew admires your perseverance. Such an unrelenting will. “He” admires it.";
		show(game, Kind.NARRATOR, 0xC8B8FF, longest, "");
		context.waitTicks(40);
		context.takeScreenshot("story_narrator_long");
		context.runOnClient(mc -> mc.getWindow().setGuiScale(4));
		context.waitTicks(2);
		context.takeScreenshot("story_narrator_small_window");
		context.runOnClient(mc -> mc.resizeGui());
		context.waitTicks(70);
		check(shown(context) == Kind.NARRATOR, "a long line can be read for six seconds");
		context.waitTicks(50);
		check(shown(context) == null, "and goes");
		show(game, Kind.ENDING, 0xB08CFF, "Saved the world!....", "No... only delayed.");
		context.waitTicks(60);
		context.takeScreenshot("story_ending_alone");
		context.waitTicks(75);
		context.takeScreenshot("story_ending");
		game.getServer().runOnServer(s -> Network.send(player(s), new StoryText.Clear()));
		context.waitTicks(20);
	}

	private static void picture(ClientGameTestContext context, String name) {
		context.waitTicks(40);
		context.takeScreenshot(name);
		context.waitTicks(60);
		check(shown(context) == null, name + " is over");
	}

	private static void stars(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			Network.send(player(s), new StoryTravel.Payload(StoryTravel.TICKS));
			StoryText.show(player(s), Kind.CALL, 0xCFE8FF, "story.crystalbound.calling");
		});
		for (int i = 1; i <= 3; i++) {
			context.waitTicks(28);
			context.takeScreenshot("story_travel_" + i);
		}
		game.getServer().runOnServer(s -> Network.send(player(s), new StoryTravel.Payload(0)));
		context.waitTicks(15);
		context.takeScreenshot("story_travel_over");
		context.waitTicks(30);
	}

	private static void keystones(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			player.getInventory().clearContent();
			for (StoryBoss story : StoryBoss.values()) {
				player.getInventory().setItem(9 + story.ordinal(), Story.keystone(s, story));
			}
			player.getInventory().setItem(22, new ItemStack(ModItems.byName("morrowick_spawn_egg")));
		});
		game.getServer().runCommand("gamemode survival @a");
		context.waitTicks(5);
		context.runOnClient(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
		context.waitTicks(5);
		context.takeScreenshot("story_keystones");
		context.runOnClient(mc -> mc.setScreen(null));
		game.getServer().runCommand("gamemode creative @a");
	}

	private static void blocks(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			ServerLevel level = player.level();
			for (StoryBoss story : StoryBoss.values()) {
				level.setBlockAndUpdate(new BlockPos(story.ordinal() * 2 - 11, -59, 8), ModBlocks.STORY_ALTAR.of(story));
			}
			for (BlockPos pos : BlockPos.betweenClosed(-7, -60, 13, -5, -58, 15)) {
				level.setBlockAndUpdate(pos, ModBlocks.ARENA_LANTERN.defaultBlockState());
				level.setBlockAndUpdate(pos.offset(12, 0, 0), ModBlocks.ARENA_LANTERN.defaultBlockState().setValue(ArenaLanternBlock.LIT, false));
			}
			level.setBlockAndUpdate(new BlockPos(0, -60, 12), ModBlocks.COSMOS_LIGHT.defaultBlockState());
			player.teleportTo(level, 0.5, -60, -1, Set.of(), 0, 0, true);
		});
		context.waitTicks(40);
		context.takeScreenshot("story_blocks");
		game.getServer().runCommand("fill -12 -60 6 12 -57 16 air");
	}

	private void intro(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			player.teleportTo(player.level(), 0.5, -60, 0.5, Set.of(), 0, -12, true);
			boss = ModEntities.boss(BossKind.MORROWICK).create(player.level(), EntitySpawnReason.COMMAND);
			boss.snapTo(0.5, -60, 26.5, 180, 0);
			player.level().addFreshEntity(boss);
			StoryText.show(player, Kind.PLACE, 0xFFB648, "structure.crystalbound.temple_morrowick");
		});
		context.waitTicks(40);
		check(context.computeOnClient(mc -> BossIntro.current() == null), "it stands in the dark at first");
		context.takeScreenshot("story_dark");
		context.waitTicks(38);
		context.takeScreenshot("story_lights_up");
		context.waitTicks(40);
		check(context.computeOnClient(mc -> BossIntro.current() != null) && shown(context) == null, "only its name is shown");
		context.takeScreenshot("story_intro");
		context.waitTicks(50);
		check(context.computeOnClient(mc -> BossIntro.current() == null), "not for ever");
		game.getServer().runOnServer(s -> boss.discard());
	}

	private static void sky(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			Vec3 center = Cosmos.center(StoryBoss.MORROWICK);
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			player.teleportTo(s.getLevel(Cosmos.LEVEL), center.x, center.y + 0.2, center.z + 36, Set.of(), 180, -8, true);
		});
		context.waitTicks(100);
		game.getClientLevel().waitForChunksRender();
		context.runOnClient(mc -> mc.options.hideGui = true);
		look(context, game, 0, new int[] {180, 270, 0, 90});
		look(context, game, 11, new int[] {180, 270});
		// Without the wood in front of it.
		game.getServer().runOnServer(s -> player(s).teleportTo(player(s).level(), 0.5, 160, 0.5, Set.of(), 180, -15, true));
		look(context, game, 4, new int[] {181, 271, 1, 91});
		context.runOnClient(mc -> mc.options.hideGui = false);
	}

	private static void look(ClientGameTestContext context, TestSingleplayerContext game, int beaten, int[] turns) {
		game.getServer().runOnServer(s -> {
			StoryProgress old = StoryProgress.EMPTY;
			// The own arena is not in the sky, so all others are beaten.
			Story.setProgress(player(s), new StoryProgress(old.cycle(), beaten == 0 ? 0 : (1 << beaten) - 1 << 1, old.compass(), old.reveal(), old.loops()));
		});
		for (int turn : turns) {
			context.runOnClient(mc -> {
				mc.player.setYRot(turn);
				mc.player.setXRot(-14);
			});
			context.waitTicks(10);
			context.takeScreenshot("story_sky_" + beaten + "_" + turn);
		}
	}
}
