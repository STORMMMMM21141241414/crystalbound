package io.github.crystalbound.test;

import io.github.crystalbound.client.FindScreen;
import io.github.crystalbound.client.StorageGlow;
import io.github.crystalbound.pack.Backpack;
import io.github.crystalbound.pack.Backpacks;
import io.github.crystalbound.storage.Storage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import static io.github.crystalbound.test.PlayTest.check;

/** Quick Stash, sorting, locks, the search in chests and the Item Finder. */
public class StorageTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;
	private BlockPos o;

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private void on(Consumer<ServerPlayer> what) {
		game.getServer().runOnServer(s -> what.accept(player(s)));
	}

	private Container box(ServerPlayer p, int x, int z) {
		return (Container) p.level().getBlockEntity(o.offset(x, 0, z));
	}

	private static int count(Iterable<ItemStack> box, Item item) {
		int sum = 0;
		for (ItemStack stack : box) {
			sum += stack.is(item) ? stack.getCount() : 0;
		}
		return sum;
	}

	private static int packed(ServerPlayer p, Item item) {
		return count(Backpacks.worn(p).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList(), item);
	}

	private void key(int key) {
		context.getInput().pressKey(key);
		context.waitTicks(6);
	}

	/** A point of the open window. */
	private void mouse(int x, int y, int button) {
		double[] at = context.computeOnClient(mc -> {
			var window = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.screen;
			var place = (io.github.crystalbound.client.mixin.ContainerScreenAccessor) window;
			double scale = mc.getWindow().getGuiScale();
			return new double[] {(place.crystalbound$left() + x) * scale, (place.crystalbound$top() + y) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
		if (button >= 0) {
			context.getInput().pressMouse(button);
			context.waitTicks(4);
		}
	}

	private void open(int x, int z) {
		context.runOnClient(mc -> {
			BlockPos pos = o.offset(x, 0, z);
			mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		});
		context.waitTicks(8);
	}

	private void close() {
		context.runOnClient(mc -> mc.player.closeContainer());
		context.waitTicks(4);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			GearTest.prepare(context, game);
			game.getServer().runCommand("gamerule minecraft:advance_time false");
			game.getServer().runCommand("time set 6000");
			build();
			stash();
			sort();
			search();
			find();
			full();
			save = game.getWorldSave();
		}
		try (TestSingleplayerContext world = save.open()) {
			game = world;
			context.waitTicks(40);
			on(p -> check(Storage.isLocked(p, 11) && Storage.isLocked(p, Storage.PACK + 1) && !Storage.isLocked(p, 12), "the locks survive a restart"));
			context.runOnClient(mc -> check(Storage.isLocked(mc.player, 11), "and the client knows them"));
		}
	}

	private void build() {
		on(p -> {
			p.setGameMode(GameType.SURVIVAL);
			o = p.blockPosition();
			ServerLevel level = p.level();
			for (BlockPos pos : BlockPos.betweenClosed(o.offset(-6, 0, -6), o.offset(6, 4, 6))) {
				level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				if (pos.getY() == o.getY()) {
					level.setBlockAndUpdate(pos.below(), Blocks.STONE_BRICKS.defaultBlockState());
				}
			}
			level.setBlockAndUpdate(o.offset(3, 0, 0), Blocks.CHEST.defaultBlockState());
			level.setBlockAndUpdate(o.offset(0, 0, 3), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
			level.setBlockAndUpdate(o.offset(1, 0, 3), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT));
			level.setBlockAndUpdate(o.offset(-3, 0, 0), Blocks.SHULKER_BOX.defaultBlockState());
			level.setBlockAndUpdate(o.offset(0, 0, -3), Blocks.BARREL.defaultBlockState());
			level.setBlockAndUpdate(o.offset(25, 0, 0), Blocks.CHEST.defaultBlockState());
			box(p, 3, 0).setItem(20, new ItemStack(Items.DIAMOND, 10));
			box(p, 1, 3).setItem(5, new ItemStack(Items.STONE, 30));
			box(p, -3, 0).setItem(0, new ItemStack(Items.DIRT, 1));
			box(p, 25, 0).setItem(0, new ItemStack(Items.DIAMOND, 7));
			((RandomizableContainerBlockEntity) box(p, 0, -3)).setLootTable(BuiltInLootTables.SIMPLE_DUNGEON);
			var inventory = p.getInventory();
			inventory.clearContent();
			inventory.setItem(0, new ItemStack(Items.DIAMOND, 5));
			inventory.setItem(9, new ItemStack(Items.DIAMOND, 60));
			inventory.setItem(10, new ItemStack(Items.BREAD, 3));
			inventory.setItem(11, new ItemStack(Items.STONE, 64));
			inventory.setItem(12, new ItemStack(Items.STONE, 64));
			ItemStack shiny = new ItemStack(Items.DIAMOND, 2);
			shiny.set(DataComponents.CUSTOM_NAME, Component.literal("Shiny"));
			inventory.setItem(13, shiny);
			ItemStack pack = Backpacks.item(Backpack.EXPLORERS_PACK);
			pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIRT, 40), new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.FEATHER, 4))));
			Backpacks.wear(p, pack);
			p.teleportTo(level, o.getX() + 0.5, o.getY(), o.getZ() + 0.5, Set.of(), 0, 10, true);
		});
		context.waitTicks(20);
	}

	private void stash() {
		// Locks with the mouse, one in the inventory and one in the backpack
		context.runOnClient(mc -> mc.setScreen(new InventoryScreen(mc.player)));
		context.waitTicks(4);
		context.getInput().holdKey(GLFW.GLFW_KEY_LEFT_ALT);
		mouse(8 + 2 * 18 + 8, 84 + 8, 0);
		mouse(8 + 3 * 18 + 8, 84 + 8, 0);
		mouse(8 + 3 * 18 + 8, 84 + 8, 0);
		context.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_ALT);
		// The golden dot of the button with the crystal has to be free as well.
		on(p -> p.setAttached(io.github.crystalbound.ModAttachments.PROGRESS, io.github.crystalbound.Progression.get(p).addStatPoints(1)));
		mouse(168, 63, -1);
		context.waitTicks(15);
		context.takeScreenshot("storage_inventory");
		close();
		key(GLFW.GLFW_KEY_I);
		context.getInput().holdKey(GLFW.GLFW_KEY_LEFT_ALT);
		mouse(8 + 18 + 8, 18 + 8, 0);
		context.getInput().releaseKey(GLFW.GLFW_KEY_LEFT_ALT);
		context.takeScreenshot("storage_backpack");
		on(p -> check(Storage.isLocked(p, 11) && !Storage.isLocked(p, 12) && Storage.isLocked(p, Storage.PACK + 1) && p.getInventory().getItem(11).getCount() == 64, "Alt and a click lock a slot, a second one opens it"));
		// The backpack is still open
		key(GLFW.GLFW_KEY_N);
		on(p -> {
			var inventory = p.getInventory();
			check(count(box(p, 3, 0), Items.DIAMOND) == 72 && inventory.getItem(9).isEmpty() && inventory.getItem(13).isEmpty(), "diamonds are in their chest: " + count(box(p, 3, 0), Items.DIAMOND));
			check(count(box(p, 0, 3), Items.STONE) + count(box(p, 1, 3), Items.STONE) == 94 && inventory.getItem(12).isEmpty(), "stone is in the double chest");
			check(inventory.getItem(0).getCount() == 5 && inventory.getItem(10).getCount() == 3 && inventory.getItem(11).getCount() == 64, "hotbar, bread and the locked slot stay");
			check(count(box(p, -3, 0), Items.DIRT) == 41 && packed(p, Items.DIRT) == 0 && packed(p, Items.DIAMOND) == 3 && packed(p, Items.FEATHER) == 4, "the backpack is emptied, too, but for its locked slot");
			check(count(box(p, 25, 0), Items.DIAMOND) == 7, "not into a chest far away");
			check(((RandomizableContainerBlockEntity) box(p, 0, -3)).getLootTable() != null, "a barrel with loot stays closed");
			check(p.containerMenu.getSlot(0).getItem().isEmpty() && p.containerMenu.getSlot(1).getItem().getCount() == 3, "the open backpack shows it");
		});
		context.runOnClient(mc -> check(StorageGlow.glows().size() == 4, "the chests shine: " + StorageGlow.glows().size()));
		close();
		context.takeScreenshot("storage_stashed");
		key(GLFW.GLFW_KEY_N);
		on(p -> check(count(box(p, 3, 0), Items.DIAMOND) == 72, "nothing left to put away"));
	}

	private void sort() {
		on(p -> {
			Container box = box(p, 3, 0);
			box.clearContent();
			box.setItem(3, new ItemStack(Items.STONE, 40));
			box.setItem(7, new ItemStack(Items.BREAD, 5));
			box.setItem(11, new ItemStack(Items.STONE, 40));
			box.setItem(26, new ItemStack(Items.IRON_SWORD));
			box.setItem(20, new ItemStack(Items.BREAD, 5));
			var inventory = p.getInventory();
			inventory.setItem(30, new ItemStack(Items.IRON_PICKAXE));
			inventory.setItem(35, new ItemStack(Items.BREAD, 9));
		});
		open(3, 0);
		context.runOnClient(mc -> check(mc.screen instanceof ContainerScreen, "the chest is open"));
		mouse(176 - 12, 10, 0);
		on(p -> {
			Container box = box(p, 3, 0);
			check(box.getItem(0).is(Items.IRON_SWORD) && box.getItem(1).is(Items.STONE) && box.getItem(1).getCount() == 64 && box.getItem(2).getCount() == 16 && box.getItem(3).is(Items.BREAD) && box.getItem(3).getCount() == 10 && box.getItem(4).isEmpty(), "sorted: tools, blocks, the rest");
		});
		mouse(176 - 12, 168 - 95 + 5, 0);
		on(p -> {
			var inventory = p.getInventory();
			check(inventory.getItem(9).is(Items.IRON_PICKAXE) && inventory.getItem(10).is(Items.BREAD) && inventory.getItem(10).getCount() == 12 && inventory.getItem(11).is(Items.STONE) && inventory.getItem(0).is(Items.DIAMOND) && inventory.getItem(12).isEmpty(),
					"the inventory, too, around the locked slot: " + inventory.getNonEquipmentItems());
		});
		// Nothing gets lost or doubled, whatever lies there.
		on(p -> {
			var random = net.minecraft.util.RandomSource.create(7);
			List<Item> all = net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR).toList();
			for (int round = 0; round < 150; round++) {
				Container box = box(p, 3, 0);
				for (int i = 0; i < 27; i++) {
					ItemStack stack = random.nextInt(4) == 0 ? ItemStack.EMPTY : new ItemStack(all.get(random.nextInt(round % 2 == 0 ? 12 : all.size())));
					stack.setCount(stack.isEmpty() ? 0 : 1 + random.nextInt(stack.getMaxStackSize()));
					if (random.nextInt(5) == 0 && !stack.isEmpty()) {
						stack.set(DataComponents.CUSTOM_NAME, Component.literal("Named"));
					}
					box.setItem(i, stack);
				}
				Map<String, Integer> before = content(box);
				Storage.sort(p, "chest");
				if (!before.equals(content(box))) {
					throw new AssertionError("sorting changed the content: " + before + " / " + content(box));
				}
				List<String> once = java.util.stream.IntStream.range(0, 27).mapToObj(i -> box.getItem(i).toString()).toList();
				Storage.sort(p, "chest");
				if (!once.equals(java.util.stream.IntStream.range(0, 27).mapToObj(i -> box.getItem(i).toString()).toList())) {
					throw new AssertionError("a second time changes something");
				}
			}
			check(true, "150 random chests keep everything when they are sorted");
			box(p, 3, 0).clearContent();
		});
		close();
	}

	private static Map<String, Integer> content(Container box) {
		Map<String, Integer> all = new HashMap<>();
		box.forEach(stack -> {
			if (!stack.isEmpty()) {
				all.merge(stack.getItem() + "/" + stack.getHoverName().getString(), stack.getCount(), Integer::sum);
			}
		});
		return all;
	}

	private void search() {
		on(p -> {
			Container box = box(p, 0, 3);
			Item[] items = {Items.GRANITE, Items.ENDER_EYE, Items.APPLE, Items.EGG, Items.GOLDEN_APPLE, Items.IRON_INGOT};
			for (int i = 0; i < items.length; i++) {
				box.setItem(i * 2, new ItemStack(items[i], 3));
			}
		});
		open(0, 3);
		mouse(110, 10, 0);
		context.getInput().typeChars("apple");
		// These would close the window or stash everything.
		context.getInput().pressKey(GLFW.GLFW_KEY_E);
		context.getInput().pressKey(GLFW.GLFW_KEY_N);
		context.waitTicks(4);
		context.runOnClient(mc -> check(mc.screen instanceof ContainerScreen, "typing does not close the chest"));
		on(p -> check(p.getInventory().getItem(10).is(Items.BREAD), "and does not stash"));
		context.takeScreenshot("storage_search");
		mouse(8 + 4 * 18 + 8, 18 + 8, 0);
		mouse(8 + 4 * 18 + 8, 18 + 8, 0);
		key(GLFW.GLFW_KEY_E);
		context.runOnClient(mc -> check(mc.screen == null, "after a click elsewhere the key works again"));
	}

	private void find() {
		on(p -> {
			ItemStack inner = new ItemStack(Items.SHULKER_BOX);
			inner.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 11))));
			box(p, 1, 3).setItem(26, inner);
			box(p, 3, 0).setItem(0, new ItemStack(Items.DIAMOND, 32));
			// A wall in front of a chest
			for (int y = 0; y < 3; y++) {
				for (int z = -2; z < 3; z++) {
					p.level().setBlockAndUpdate(o.offset(2, y, z), Blocks.STONE_BRICKS.defaultBlockState());
				}
			}
			p.teleportTo(p.level(), o.getX() - 2.5, o.getY(), o.getZ() - 1.5, Set.of(), -65, 12, true);
		});
		context.waitTicks(10);
		key(GLFW.GLFW_KEY_Y);
		context.waitTicks(10);
		context.runOnClient(mc -> check(mc.screen instanceof FindScreen find && find.names().containsAll(List.of("Diamond", "Granite", "Bread", "Stone")) && !find.names().contains("Shiny"), "the finder lists everything around"));
		context.takeScreenshot("storage_find_all");
		context.getInput().typeChars("diam");
		context.waitTicks(4);
		context.runOnClient(mc -> check(((FindScreen) mc.screen).names().equals(List.of("Diamond")), "and only what is looked for: " + ((FindScreen) mc.screen).names()));
		context.takeScreenshot("storage_find");
		key(GLFW.GLFW_KEY_ENTER);
		context.runOnClient(mc -> check(mc.screen == null && StorageGlow.glows().stream().map(StorageGlow.Glow::count).sorted().toList().equals(List.of(7, 11, 32)), "three chests shine with their numbers: " + StorageGlow.glows()));
		context.waitTicks(5);
		context.takeScreenshot("storage_glow");
		open(0, 3);
		context.takeScreenshot("storage_found");
		context.runOnClient(mc -> check(StorageGlow.wanted().equals("Diamond"), "an opened chest shows where it lies"));
		close();
	}

	private void full() {
		on(p -> {
			for (int x : new int[] {0, 1, 3, -3}) {
				Container box = box(p, x, x == 0 || x == 1 ? 3 : 0);
				for (int i = 0; i < box.getContainerSize(); i++) {
					box.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
				}
			}
			box(p, 3, 0).setItem(4, new ItemStack(Items.COBBLESTONE, 60));
			p.getInventory().setItem(20, new ItemStack(Items.COBBLESTONE, 10));
		});
		key(GLFW.GLFW_KEY_N);
		on(p -> check(p.getInventory().getItem(20).getCount() == 6 && box(p, 3, 0).getItem(4).getCount() == 64, "full chests take what fits, the rest stays"));
		// The home of a stranger or a chest with a lock of its own is not asked.
		on(p -> {
			p.setGameMode(GameType.SPECTATOR);
			box(p, 3, 0).setItem(4, ItemStack.EMPTY);
			Storage.stash(p);
			check(p.getInventory().getItem(20).getCount() == 6, "ghosts put nothing away");
			p.setGameMode(GameType.SURVIVAL);
		});
	}
}
