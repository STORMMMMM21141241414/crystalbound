package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Pictures of the second hand, which must not hide the enemy. */
public class OffhandTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			GearTest.prepare(context, game);
			for (String id : new String[] {"minecraft:shield", "crystalbound:gong_buckler", "crystalbound:mask_buckler", "crystalbound:basalt_buckler", "crystalbound:rosewindow_shield",
					"crystalbound:slag_bulwark", "crystalbound:volume_shield", "crystalbound:ivory_wall"}) {
				String name = id.substring(id.indexOf(':') + 1);
				hold(game, id, 4);
				context.waitTicks(25);
				context.takeScreenshot("low_" + name);
				raised(context, id, "low_" + name + "_raised");
				GearTest.clear(game);
				int fov = context.computeOnClient(mc -> mc.options.fov().get());
				context.runOnClient(mc -> {
					mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
					mc.options.fov().set(46);
					mc.options.hideGui = true;
				});
				context.waitTicks(30);
				context.takeScreenshot("front_" + name);
				raised(context, id, "front_" + name + "_raised");
				context.runOnClient(mc -> {
					mc.options.setCameraType(CameraType.FIRST_PERSON);
					mc.options.fov().set(fov);
					mc.options.hideGui = false;
				});
				context.waitTicks(30);
			}
			for (String id : new String[] {"minecraft:torch", "minecraft:totem_of_undying", "minecraft:stone", "crystalbound:sun_sigil", "minecraft:iron_sword", "minecraft:bow"}) {
				hold(game, id, 4);
				context.waitTicks(25);
				context.takeScreenshot("low_" + id.substring(id.indexOf(':') + 1));
				GearTest.clear(game);
			}
		}
	}

	/** A buckler goes down again very soon. */
	private static void raised(ClientGameTestContext context, String id, String picture) {
		context.getInput().holdMouse(1);
		context.waitTicks(id.endsWith("buckler") ? 4 : 12);
		check(context.computeOnClient(mc -> mc.player.isBlocking()), id + " is raised");
		context.takeScreenshot(picture);
		context.getInput().releaseMouse(1);
	}

	private static void hold(TestSingleplayerContext game, String id, int distance) {
		game.getServer().runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))));
			GearTest.zombie(player, 0, distance);
		});
	}
}
