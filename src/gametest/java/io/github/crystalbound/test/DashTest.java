package io.github.crystalbound.test;

import io.github.crystalbound.Progression;
import io.github.crystalbound.client.CrystalboundClient;
import io.github.crystalbound.client.DashLook;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** How a dodge looks from outside and from inside, and what is said when there is none. */
public class DashTest implements FabricClientGameTest {
	private static void check(boolean ok, String what) {
		System.out.println("[crystalbound-test] " + (ok ? "ok: " : "FAILED: ") + what);
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getServer().runCommand("gamemode survival @a");
			game.getClientLevel().waitForChunksRender();
			game.getServer().runCommand("time set noon");
			game.getServer().runCommand("gamerule spawn_mobs false");
			know(game, Set.of());
			context.waitTicks(10);
			Vec3 before = context.computeOnClient(mc -> mc.player.position());
			context.getInput().pressKey(CrystalboundClient.DODGE);
			context.waitTicks(4);
			context.takeScreenshot("dash_not_learned");
			check(context.computeOnClient(mc -> mc.player.position()).distanceTo(before) < 0.1, "no dodge without Dash");

			know(game, Set.of(Skill.DASH));
			game.getServer().runOnServer(s -> {
				player(s).setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
				player(s).setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
			});
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			dash(context, game, "forward", options -> options.keyUp);
			dash(context, game, "left", options -> options.keyLeft);
			dash(context, game, "right", options -> options.keyRight);
			dash(context, game, "back", null);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			dash(context, game, "own_left", options -> options.keyLeft);
			dash(context, game, "own_forward", options -> options.keyUp);
		}
	}

	private static void dash(ClientGameTestContext context, TestSingleplayerContext game, String name, Function<Options, KeyMapping> key) {
		// Seen from the side, that shows the most.
		game.getServer().runOnServer(s -> {
			player(s).teleportTo(player(s).level(), 0.5, -60, 0.5, Set.of(), 0, 12, true);
			Combat.fighter(player(s)).dodgedAt = -1000;
		});
		context.waitTicks(45);
		if (key != null) {
			context.getInput().holdKey(key);
		}
		context.getInput().pressKey(CrystalboundClient.DODGE);
		context.waitTicks(1);
		if (key != null) {
			context.getInput().releaseKey(key);
		}
		if (name.equals("own_left")) {
			check(context.computeOnClient(mc -> DashLook.fov(1) > 1.02F && DashLook.roll() != 0), "the view tilts and gets wider");
		}
		for (int i = 2; i <= 8; i += 2) {
			context.waitTicks(1);
			context.takeScreenshot("dash_" + name + "_" + i);
		}
		context.waitTicks(16);
		check(context.computeOnClient(mc -> DashLook.fov(1) == 1 && DashLook.roll() == 0), "and all is straight again: " + name);
		double far = context.computeOnClient(mc -> mc.player.position()).distanceTo(new Vec3(0.5, -60, 0.5));
		check(far > 2 && far < 7, "a dodge " + name + " goes " + far + " blocks");
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void know(TestSingleplayerContext game, Set<Skill> skills) {
		game.getServer().runOnServer(s -> Progression.set(player(s), new PlayerProgress(10, 0, 0, 0, List.of(), Set.of(), Set.of(), new SkillBook(skills, List.of(), true))));
	}
}
