package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CityBuilder;
import io.github.crystalbound.city.CitySite;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** A city in a real world: where it stands, how it looks and how long it takes. CITY chooses one, VIEW is a list of cameras "x,y,z,x,y,z;..." in the coordinates of its plan. */
public class CityTest implements FabricClientGameTest {
	private static final AtomicInteger LONGEST = new AtomicInteger();
	private static long began;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		ServerTickEvents.START_SERVER_TICK.register(s -> began = System.nanoTime());
		ServerTickEvents.START_SERVER_TICK.register(CityTest::hurry);
		ServerTickEvents.END_SERVER_TICK.register(s -> LONGEST.accumulateAndGet((int) ((System.nanoTime() - began) / 1000), Math::max));
		String seed = System.getenv().getOrDefault("SEED", "4711");
		City city = City.valueOf(System.getenv().getOrDefault("CITY", "CAIRNHOLD"));
		int chunks = Integer.parseInt(System.getenv().getOrDefault("CHUNKS", "14"));
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
			game.getServer().runCommand("gamerule minecraft:advance_time false");
			game.getServer().runCommand("gamerule minecraft:advance_weather false");
			game.getServer().runCommand("time set " + System.getenv().getOrDefault("TIME", "2500"));
			game.getServer().runCommand("gamemode spectator @a");
			places(game);
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(chunks);
				// The server has to know it, too.
				mc.options.broadcastOptions();
			});
			String[] views = System.getenv().getOrDefault("VIEW", "30,110,240,0,20,-20").split(";");
			LONGEST.set(0);
			for (int i = 0; i < views.length; i++) {
				double[] v = java.util.Arrays.stream(views[i].split(",")).mapToDouble(Double::parseDouble).toArray();
				game.getServer().runOnServer(s -> look(player(s), Cities.site(city), new Vec3(v[0], v[1], v[2]), new Vec3(v[3], v[4], v[5])));
				context.waitTicks(20);
				long start = System.nanoTime();
				try {
					game.getClientLevel().waitForChunksRender(3000);
				} catch (AssertionError slow) {
					System.out.println("[city] this machine still draws chunks");
				}
				System.out.println("[city] view " + i + " ready after " + (System.nanoTime() - start) / 1_000_000 + " ms, built " + CityBuilder.CHUNKS + " chunks with " + CityBuilder.NANOS.get() / 1_000_000
						+ " ms, longest tick " + LONGEST.getAndSet(0) / 1000 + " ms");
				context.waitTicks(20);
				System.out.println("[city] fps " + context.computeOnClient(mc -> mc.getFps() + ", " + mc.level.getChunkSource().getLoadedChunksCount() + " chunks here, sections " + mc.levelRenderer.getSectionStatistics()));
				context.takeScreenshot("city_" + city.id + "_" + i);
			}
		}
	}

	/** A client that draws slowly asks for its chunks one by one. For a picture of a whole city they have to come faster. */
	static void hurry(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			try {
				var speed = net.minecraft.server.network.PlayerChunkSender.class.getDeclaredField("desiredChunksPerTick");
				speed.setAccessible(true);
				speed.setFloat(player.connection.chunkSender, 8);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	private static void places(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			var sites = Cities.sites(s.overworld());
			check(sites.size() == 3, "the world has three cities: " + sites);
			BlockPos spawn = s.overworld().getRespawnData().pos();
			for (CitySite site : sites) {
				double far = site.distance(spawn.getX(), spawn.getZ());
				check(far > 1300 && far < 1700, site.city().id + " stands on the ring, " + (int) far + " blocks from the spawn");
			}
		});
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void look(ServerPlayer player, CitySite site, Vec3 from, Vec3 to) {
		Vec3 way = to.subtract(from);
		float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
		Vec3 at = from.add(Vec3.atLowerCornerOf(site.center()));
		player.teleportTo(player.level().getServer().overworld(), at.x, at.y, at.z, Set.of(), yaw, pitch, true);
	}
}
