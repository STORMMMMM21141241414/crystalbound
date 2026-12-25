package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.crystalbound.client.ClientSettings;
import io.github.crystalbound.client.ClientSettings.Setting;
import io.github.crystalbound.client.CrystalboundClient;
import io.github.crystalbound.client.SettingsScreen;
import io.github.crystalbound.client.SkillKeys;
import io.github.crystalbound.client.map.DioramaMap;
import io.github.crystalbound.client.map.DioramaMinimap;
import io.github.crystalbound.waypoint.Waypoints;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

/**
 * The world map of the mod Diorama. Without it the game only has to start. To test with it, give the game its jar:
 * {@code JDK_JAVA_OPTIONS=-Dfabric.addMods=<jar>}. {@code DIO=other} expects a Diorama the mixins do not fit.
 */
public class DioramaTest implements FabricClientGameTest {
	private static final int WAIT = 1200;
	private static double home;
	/** After a radius of 1 around chunks 2 1 and 4 1. */
	private static final String[] WIDE = {"0 0", "1 0", "2 0", "3 0", "4 0", "5 0", "1 1", "2 1", "3 1", "4 1", "5 1", "1 2", "2 2", "3 2", "4 2", "5 2"};
	private static final String[] LATER = java.util.stream.Stream.concat(java.util.Arrays.stream(WIDE), java.util.stream.Stream.of("6 1")).toArray(String[]::new);

	private static Object call(Object on, String type, String name, Object... values) {
		try {
			for (Method method : Class.forName(type).getDeclaredMethods()) {
				if (method.getName().equals(name) && method.getParameterCount() == values.length) {
					method.setAccessible(true);
					return method.invoke(on, values);
				}
			}
			throw new AssertionError("no " + name);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(name, e);
		}
	}

	private static Object session() {
		return call(null, "dev.diorama.MapSession", "get");
	}

	private static boolean on(int x, int z) {
		Object session = session();
		return session != null && call(call(session, "dev.diorama.MapSession", "map"), "dev.diorama.render.MapLevel", "worldChunk", x, z) != null;
	}

	private static int x() {
		return Minecraft.getInstance().player.getBlockX() >> 4;
	}

	private static int z() {
		return Minecraft.getInstance().player.getBlockZ() >> 4;
	}

	/** The chunks near the player that are on the map, as offsets from chunk 0 0. */
	private static Set<String> near() {
		Set<String> found = new TreeSet<>();
		for (int cx = x() - 6; cx <= x() + 6; cx++) {
			for (int cz = z() - 6; cz <= z() + 6; cz++) {
				if (on(cx, cz)) {
					found.add(cx + " " + cz);
				}
			}
		}
		return found;
	}

	private static void go(ClientGameTestContext context, TestSingleplayerContext game, int cx, int cz) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			p.teleportTo(p.level(), cx * 16 + 8.5, p.getY(), cz * 16 + 8.5, Set.of(), 0, 0, true);
		});
		context.waitFor(mc -> x() == cx && z() == cz, WAIT);
	}

	private static void expect(ClientGameTestContext context, String what, String... chunks) {
		context.waitFor(mc -> near().containsAll(Set.of(chunks)), WAIT);
		// Long enough for Diorama's own look at all loaded chunks, every 40 ticks, and its delays.
		context.waitTicks(130);
		Set<String> found = context.computeOnClient(mc -> near());
		check(found.equals(new TreeSet<>(Set.of(chunks))), what + ": " + found);
	}

	/** The share of a picture of the map that shows grass: the uncovered land. */
	private static double grass(java.nio.file.Path picture) {
		try {
			var image = javax.imageio.ImageIO.read(picture.toFile());
			int count = 0;
			for (int x = 0; x < image.getWidth(); x++) {
				for (int y = 0; y < image.getHeight(); y++) {
					int rgb = image.getRGB(x, y);
					if ((rgb >> 8 & 255) > (rgb & 255) + 40) {
						count++;
					}
				}
			}
			return (double) count / image.getWidth() / image.getHeight();
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private static double map(ClientGameTestContext context, String name) {
		context.getInput().pressKey(GLFW.GLFW_KEY_M);
		context.waitFor(mc -> mc.screen != null && mc.screen.getClass().getName().equals("dev.diorama.MapScreen"), 200);
		context.waitTicks(80);
		double grass = grass(context.takeScreenshot(name));
		System.out.println("[map] " + name + ": " + grass);
		context.setScreen(() -> null);
		context.waitTicks(5);
		return grass;
	}

	private static int icons(ClientGameTestContext context) {
		context.getInput().pressKey(GLFW.GLFW_KEY_M);
		context.waitTicks(20);
		int count = context.computeOnClient(mc -> {
			Object view = call(mc.screen, "dev.diorama.MapScreen", "view");
			return ((Collection<?>) call(null, "dev.diorama.render.Radar", "collect", view, 1F, true)).size();
		});
		context.setScreen(() -> null);
		return count;
	}

	private static void settings(ClientGameTestContext context, String name) {
		context.setScreen(() -> new SettingsScreen(null));
		context.waitTicks(3);
		context.takeScreenshot(name + "_fights");
		context.runOnClient(mc -> mc.screen.children().stream().filter(w -> w instanceof AbstractButton b && b.getMessage().equals(Component.translatable("screen.crystalbound.settings.page.map")))
				.map(AbstractButton.class::cast).findFirst().orElseThrow().onPress(null));
		context.waitTicks(3);
		context.takeScreenshot(name + "_map");
		context.setScreen(() -> null);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		check(ClientSettings.mapWalkedOnly() && ClientSettings.mapNoIcons() && ClientSettings.mapNoMinimap() && ClientSettings.mapRadius() == 0, "all map settings are on from the start, radius 0");
		context.runOnClient(DioramaTest::keys);
		boolean other = "other".equals(System.getenv("DIO"));
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			GearTest.prepare(context, game);
			if (!DioramaMap.installed()) {
				check(!DioramaMap.canWalk() && !DioramaMap.canHideIcons(), "the game runs without Diorama");
				context.setScreen(() -> new SettingsScreen(null));
				context.waitTicks(3);
				context.takeScreenshot("settings_without_diorama");
				return;
			}
			if (other) {
				check(!DioramaMap.canWalk() && DioramaMap.canHideIcons(), "with another Diorama only the part that does not fit is off");
				context.waitFor(mc -> near().size() > 20, WAIT);
				check(icons(context) == 0, "the other part still works");
				settings(context, "settings_other");
				return;
			}
			check(DioramaMap.canWalk() && DioramaMap.canHideIcons(), "both parts fit this Diorama");
			game.getServer().runCommand("gamemode creative @a");
			game.getServer().runOnServer(s -> home = s.getPlayerList().getPlayers().getFirst().getY());
			settings(context, "settings");
			expect(context, "only the chunk the player is in", "0 0");
			double one = map(context, "map_first");
			check(one > 0.002 && one < 0.03, "one chunk can be seen on the map: " + one);
			go(context, game, 1, 0);
			go(context, game, 2, 0);
			go(context, game, 2, 1);
			expect(context, "and those walked through", "0 0", "1 0", "2 0", "2 1");
			check(context.computeOnClient(mc -> call(session(), "dev.diorama.MapSession", "savedChunks") == null), "nothing is filled in from the save");
			double four = map(context, "map_walked");
			check(four > 0.02 && four < 0.05, "four chunks can be seen on the map: " + four);

			icons(context, game);
			minimap(context);
			waypoints(context, game);
			toggle(context);

			context.runOnClient(mc -> ClientSettings.setMapRadius(1));
			go(context, game, 4, 1);
			expect(context, "a radius takes the neighbours", WIDE);
			context.runOnClient(mc -> ClientSettings.setMapRadius(0));

			nether(context, game);
			save = game.getWorldSave();
		}
		try (TestSingleplayerContext game = save.open()) {
			game.getClientLevel().waitForChunksRender();
			expect(context, "still the same after a restart", LATER);
			markers(context, "the waypoints are back after a restart", "Waypoint 1", "Waypoint 2");
			check(map(context, "map_restart") > 0.03, "the picture is back after a restart");
			// So far away that none of it is loaded: now it can only come from the disk.
			go(context, game, 60, 0);
			expect(context, "far away only the new chunk is loaded", "60 0");
			context.runOnClient(mc -> mc.options.renderDistance().set(5));
			map(context, "map_far");
		}
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			GearTest.prepare(context, game);
			expect(context, "another world starts empty", "0 0");
			markers(context, "without the waypoints of the other world");
		}
	}

	/** The new default keys are free (those with F3 held do not count), and whoever saved others keeps them. */
	private static void keys(Minecraft mc) {
		List<KeyMapping> ours = List.of(CrystalboundClient.MENU, SkillKeys.KEYS.getFirst(), Arrays.stream(mc.options.keyMappings).filter(key -> key.getName().equals("key.crystalbound.backpack")).findFirst().orElseThrow());
		// Iris: K, R and O. Diorama's own keys are in the list if it is there.
		Set<Integer> iris = Set.of(GLFW.GLFW_KEY_K, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_O);
		for (KeyMapping key : ours) {
			check(!iris.contains(key.getDefaultKey().getValue()), key.getName() + " is no key of Iris");
			List<String> same = Arrays.stream(mc.options.keyMappings).filter(each -> each != key && !each.getName().startsWith("key.debug.") && each.getDefaultKey().equals(key.getDefaultKey())).map(KeyMapping::getName).toList();
			check(same.isEmpty(), key.getName() + " has a key of its own, " + key.getDefaultKey().getName() + ": " + same);
		}
		int[] old = {GLFW.GLFW_KEY_K, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_B};
		for (int i = 0; i < old.length; i++) {
			ours.get(i).setKey(InputConstants.Type.KEYSYM.getOrCreate(old[i]));
		}
		mc.options.save();
		ours.forEach(key -> key.setKey(key.getDefaultKey()));
		mc.options.load();
		for (int i = 0; i < old.length; i++) {
			check(ours.get(i).saveString().equals(InputConstants.Type.KEYSYM.getOrCreate(old[i]).getName()), ours.get(i).getName() + " saved by an older version stays " + ours.get(i).saveString());
			ours.get(i).setKey(ours.get(i).getDefaultKey());
		}
		KeyMapping.resetMapping();
		mc.options.save();
	}

	/** Puts a red waypoint of Diorama next to the player. */
	private static void waypoint() {
		try {
			Object waypoint = Class.forName("dev.diorama.waypoint.Waypoint").getConstructor(String.class, int.class, int.class, int.class, String.class, int.class).newInstance("Home", 24, -60, 40, "minecraft:overworld", 0xFF0000);
			call(call(null, "dev.diorama.waypoint.WaypointStore", "get"), "dev.diorama.waypoint.WaypointStore", "add", waypoint);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void place(ServerLevel level, BlockPos pos) {
		level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(pos, Waypoints.BLOCK.defaultBlockState());
		Waypoints.BLOCK.setPlacedBy(level, pos, level.getBlockState(pos), null, net.minecraft.world.item.ItemStack.EMPTY);
	}

	/** The names in our layer of the map. */
	private static List<String> markers() {
		for (Object layer : (Collection<?>) call(null, "dev.diorama.addon.AddonLayers", "open")) {
			if (call(layer, "dev.diorama.addon.AddonLayers$Layer", "modId").equals("crystalbound") && (boolean) call(layer, "dev.diorama.addon.AddonLayers$Layer", "shown")) {
				Object content = call(layer, "dev.diorama.addon.AddonLayers$Layer", "content");
				return ((Collection<?>) call(content, "dev.diorama.api.LayerContent", "markers")).stream().map(marker -> (String) call(marker, "dev.diorama.api.Marker", "label")).sorted().toList();
			}
		}
		return null;
	}

	private static void markers(ClientGameTestContext context, String what, String... names) {
		context.waitTicks(30);
		List<String> found = context.computeOnClient(mc -> markers());
		check(List.of(names).equals(found), what + ", on the map: " + found);
	}

	/** Ours, to travel between. */
	private static void waypoints(ClientGameTestContext context, TestSingleplayerContext game) {
		markers(context, "no waypoint yet");
		BlockPos second = game.getServer().computeOnServer(s -> {
			ServerLevel level = s.overworld();
			place(level, level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, new BlockPos(20, 0, 6)));
			BlockPos pos = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, new BlockPos(44, 0, 24));
			place(level, pos);
			return pos;
		});
		markers(context, "both waypoints", "Waypoint 1", "Waypoint 2");
		map(context, "map_waypoints");
		game.getServer().runOnServer(s -> s.overworld().setBlockAndUpdate(second, Blocks.AIR.defaultBlockState()));
		markers(context, "a broken one goes", "Waypoint 1");
	}

	private static void icons(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			BlockPos under = p.level().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, p.blockPosition());
			for (int i = 0; i < 4; i++) {
				var cow = EntityType.COW.spawn(p.level(), under.offset(i * 2 - 3, 0, -3), EntitySpawnReason.COMMAND);
				cow.setNoAi(true);
				var item = new net.minecraft.world.entity.item.ItemEntity(p.level(), under.getX() + i * 2 - 3, under.getY(), under.getZ() + 3, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));
				item.setNeverPickUp();
				p.level().addFreshEntity(item);
			}
		});
		context.waitTicks(40);
		context.runOnClient(mc -> waypoint());
		context.runOnClient(mc -> ClientSettings.set(Setting.MAP_ICONS, false));
		int with = icons(context);
		map(context, "map_icons_shown");
		context.runOnClient(mc -> ClientSettings.set(Setting.MAP_ICONS, true));
		int without = icons(context);
		check(with >= 2 && without == 0, "icons on the map: " + with + " without the setting, " + without + " with it");
		map(context, "map_icons_hidden");
	}

	private static void minimap(ClientGameTestContext context) {
		check(context.computeOnClient(mc -> DioramaMinimap.works()), "Diorama lets us hide the minimap");
		context.waitTicks(20);
		context.takeScreenshot("minimap_hidden");
		context.runOnClient(mc -> ClientSettings.set(Setting.MAP_MINIMAP, false));
		context.waitTicks(40);
		context.takeScreenshot("minimap_shown");
		context.runOnClient(mc -> ClientSettings.set(Setting.MAP_MINIMAP, true));
		context.waitTicks(5);
		context.takeScreenshot("minimap_hidden_again");
	}

	private static void toggle(ClientGameTestContext context) {
		context.runOnClient(mc -> ClientSettings.set(Setting.MAP_WALKED, false));
		context.waitFor(mc -> near().size() > 60, WAIT);
		check(true, "turned off, Diorama uncovers all that is loaded");
		map(context, "map_off");
		context.runOnClient(mc -> ClientSettings.set(Setting.MAP_WALKED, true));
		expect(context, "turned on again, only the walked chunks are left", "0 0", "1 0", "2 0", "2 1");
		map(context, "map_on_again");
	}

	private static void nether(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			p.teleportTo(s.getLevel(Level.NETHER), 8.5, 100, 8.5, Set.of(), 0, 0, true);
		});
		context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER, WAIT);
		expect(context, "the Nether has its own walked chunks", "0 0");
		game.getServer().runOnServer(s -> place(s.getLevel(Level.NETHER), new BlockPos(11, 100, 5)));
		markers(context, "one more in the Nether", "Waypoint 1", "Waypoint 2");
		map(context, "map_nether");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			p.teleportTo(s.overworld(), 6 * 16 + 8, home, 24, Set.of(), 0, 0, true);
		});
		context.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.OVERWORLD, WAIT);
		expect(context, "back in the Overworld its map is as before", LATER);
	}
}
