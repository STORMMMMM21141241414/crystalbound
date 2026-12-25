package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.StoryFight;
import io.github.crystalbound.client.BossIntro;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

/** The name of every boss while it awakens. */
public class IntroTest implements FabricClientGameTest {
	private Boss boss;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getClientLevel().waitForChunksRender();
			game.getServer().runCommand("time set 14000");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("gamemode creative @a");
			for (BossKind kind : BossKind.values()) {
				String id = "boss.crystalbound." + kind.id();
				check(context.computeOnClient(mc -> I18n.exists(id + ".title") && I18n.exists(id + ".words") && BossIntro.current() == null), kind.id() + " has a name and a sentence");
				game.getServer().runOnServer(s -> {
					ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
					player.teleportTo(player.level(), 0.5, -60, 0.5, Set.of(), 0, -8, true);
					boss = ModEntities.boss(kind).create(player.level(), EntitySpawnReason.COMMAND);
					boss.snapTo(0.5, -60, 18.5, 180, 0);
					player.level().addFreshEntity(boss);
				});
				if (kind.story()) {
					context.waitTicks(StoryFight.STILL);
				}
				context.waitTicks(22);
				if (kind == BossKind.SOLARETH || kind == BossKind.MYCELIA) {
					context.takeScreenshot("intro_" + kind.id() + "_begins");
				}
				context.waitTicks(43);
				check(context.computeOnClient(mc -> BossIntro.current() != null && BossIntro.current().bossKind() == kind), kind.id() + " is introduced");
				context.takeScreenshot("intro_" + kind.id());
				context.waitTicks(42);
				check(context.computeOnClient(mc -> BossIntro.current() == null), "not for ever");
				if (kind == BossKind.SOLARETH) {
					context.takeScreenshot("intro_over");
				}
				game.getServer().runOnServer(s -> boss.discard());
				context.waitTicks(5);
			}
		}
	}
}
