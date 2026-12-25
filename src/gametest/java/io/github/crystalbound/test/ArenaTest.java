package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.client.ArenaView;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.StoryBoss;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Pictures of the arenas, the stairs and the gates. ARENA=morrowick/vhoor chooses some. */
public class ArenaTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		List<String> wanted = List.of(System.getenv().getOrDefault("ARENA", "morrowick/vhoor").split("/"));
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getServer().runCommand("gamemode creative @a");
			game.getServer().runCommand("time set 4000");
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(12);
				mc.options.broadcastOptions();
				mc.options.hideGui = true;
			});
			for (StoryBoss boss : StoryBoss.values()) {
				if (!wanted.contains(boss.id()) && !wanted.contains("all")) {
					continue;
				}
				ArenaSite site = Arenas.site(boss);
				game.getServer().runOnServer(s -> Arenas.build(s.overworld(), boss));
				Vec3 middle = site.middle();
				look(context, game, middle.add(0, 1, 38), middle.add(0, 7, 0));
				context.waitTicks(160);
				check(context.computeOnClient(mc -> ArenaView.site() != null), "the client knows where it is");
				context.takeScreenshot("arena_" + boss.id());
				look(context, game, middle.add(-38, 22, 30), middle.add(6, 0, -6));
				context.takeScreenshot("arena_" + boss.id() + "_above");
				look(context, game, middle.add(0, 2, 24), middle.add(0, 3, 60));
				context.takeScreenshot("arena_" + boss.id() + "_gate");
				look(context, game, middle.add(0, 1, 26), middle.add(0, 44, -4));
				context.takeScreenshot("arena_" + boss.id() + "_eye");
				if (wanted.size() <= 2) {
					Vec3 stairs = site.cave() ? middle.add(0, 0, 65) : middle.add(0, 3, ArenaSite.STAIRS + 3);
					look(context, game, stairs, site.cave() ? middle.add(0, 2, 0) : middle.add(0, 20, ArenaSite.STAIRS));
					context.takeScreenshot("arena_" + boss.id() + "_way");
					look(context, game, Vec3.atBottomCenterOf(site.exit()).add(0, 1, site.cave() ? 0 : -1), site.cave() ? middle.add(0, 1, 0) : middle.add(0, 52, ArenaSite.STAIRS));
					context.takeScreenshot("arena_" + boss.id() + "_entrance");
				}
				check(game.getServer().computeOnServer(s -> Cosmos.isProtected(s.overworld(), site.center().below())), "the arena is protected");
			}
		}
	}

	private static void look(ClientGameTestContext context, TestSingleplayerContext game, Vec3 from, Vec3 to) {
		game.getServer().runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			Vec3 way = to.subtract(from.add(0, 1.62, 0));
			player.teleportTo(s.overworld(), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
		});
		context.waitTicks(40);
	}
}
