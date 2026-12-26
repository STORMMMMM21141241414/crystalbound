package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.client.SkillScreen;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.pack.Backpack;
import io.github.crystalbound.pack.BackpackMenu;
import io.github.crystalbound.pack.Backpacks;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;

/** The five backpacks. Diamonds are counted everywhere, so that none is lost or doubled. */
public class PackTest implements FabricClientGameTest {
	private static final int DIAMONDS = 40;

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void on(TestSingleplayerContext game, Predicate<ServerPlayer> test, String what) {
		game.getServer().runOnServer(s -> check(test.test(player(s)), what));
	}

	private static ItemStack pack(Backpack kind) {
		return new ItemStack(ModItems.byName(kind.id()));
	}

	private static int content(ItemStack pack, Item item) {
		return pack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().filter(i -> i.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static int count(ItemStack stack) {
		return (stack.is(Items.DIAMOND) ? stack.getCount() : 0) + content(stack, Items.DIAMOND);
	}

	/** In the inventory, on the cursor, in the worn backpack, on the ground, and in backpacks at any of these places. */
	private static int diamonds(ServerPlayer p) {
		int sum = count(Backpacks.worn(p)) + count(p.containerMenu.getCarried());
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			sum += count(p.getInventory().getItem(i));
		}
		for (ItemEntity item : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40))) {
			sum += count(item.getItem());
		}
		return sum;
	}

	private static void all(TestSingleplayerContext game, String after) {
		on(game, p -> diamonds(p) == DIAMONDS, "still " + DIAMONDS + " diamonds after " + after + ": " + game.getServer().computeOnServer(s -> diamonds(player(s))));
	}

	private static void act(ClientGameTestContext context, int slot, int button, ContainerInput input) {
		context.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, button, input, mc.player));
		context.waitTicks(3);
	}

	private static void open(ClientGameTestContext context) {
		context.runOnClient(mc -> mc.setScreen(null));
		context.getInput().pressKey(GLFW.GLFW_KEY_I);
		context.waitTicks(6);
		check(context.computeOnClient(mc -> mc.player.containerMenu instanceof BackpackMenu && mc.screen != null), "B opens the worn backpack");
	}

	private static void close(ClientGameTestContext context) {
		context.runOnClient(mc -> mc.player.closeContainer());
		context.waitTicks(4);
	}

	private static void inventory(ClientGameTestContext context) {
		context.runOnClient(mc -> mc.setScreen(new InventoryScreen(mc.player)));
		context.waitTicks(4);
	}

	private static void mouse(ClientGameTestContext context, int x, int y) {
		double[] at = context.computeOnClient(mc -> new double[] {(mc.screen.width / 2 - 88 + x) * (double) mc.getWindow().getGuiScale(), (mc.screen.height / 2 - 83 + y) * (double) mc.getWindow().getGuiScale()});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			GearTest.prepare(context, game);
			recipes(context, game);
			wearing(context, game);
			content(context, game);
			swapping(context, game);
			looks(context, game);
			save = game.getWorldSave();
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				p.getInventory().clearContent();
				ItemStack full = pack(Backpack.EXPLORERS_PACK);
				full.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.DIAMOND, DIAMONDS))));
				Backpacks.wear(p, full);
				p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(60)).forEach(ItemEntity::discard);
			});
			// Leaves the world with the backpack open.
			open(context);
			act(context, 1, 1, ContainerInput.PICKUP);
			act(context, 5, 0, ContainerInput.PICKUP);
			all(game, "parting a stack");
		}
		try (TestSingleplayerContext game = save.open()) {
			context.waitTicks(40);
			on(game, p -> Backpacks.worn(p).is(ModItems.byName("explorers_pack")) && diamonds(p) == DIAMONDS && content(Backpacks.worn(p), Items.DIAMOND) == DIAMONDS, "the backpack and its content survive a restart, even when it was open");
			context.runOnClient(mc -> check(!Backpacks.worn(mc.player).isEmpty(), "the client knows it again"));
			dying(context, game);
		}
	}

	private static void recipes(ClientGameTestContext context, TestSingleplayerContext game) {
		on(game, p -> Progression.get(p).packs().equals(Set.of("satchel")), "the satchel is known from the start");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			for (int i = 1; i <= 4; i++) {
				p.inventoryMenu.getSlot(i).set(new ItemStack(i < 3 ? Items.STRING : Items.LEATHER));
			}
		});
		inventory(context);
		act(context, 0, 0, ContainerInput.QUICK_MOVE);
		on(game, p -> p.getInventory().countItem(ModItems.byName("satchel")) == 1 && p.inventoryMenu.getSlot(1).getItem().isEmpty(), "a satchel is made of string and leather without a table");
		close(context);

		// Table: every bigger one takes over the content of the smaller one, if its recipe is known.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.level().setBlockAndUpdate(p.blockPosition().east(2), Blocks.CRAFTING_TABLE.defaultBlockState());
			ItemStack satchel = p.getInventory().getItem(find(p, "satchel"));
			satchel.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.DIAMOND, DIAMONDS))));
			satchel.set(DataComponents.CUSTOM_NAME, Component.literal("Lunch"));
		});
		Item hide = ModItems.byName("hide");
		Item bone = ModItems.byName("bone");
		Item essence = ModItems.byName("fire_essence");
		craft(context, game, Backpack.WANDERERS_PACK, Items.STRING, Items.LEATHER, Items.STRING, Items.LEATHER, null, Items.LEATHER, Items.STRING, Items.RED_WOOL, Items.STRING);
		craft(context, game, Backpack.EXPLORERS_PACK, Items.LEATHER, Items.CHEST, Items.LEATHER, Items.IRON_INGOT, null, Items.IRON_INGOT, Items.LEATHER, Items.LEATHER, Items.LEATHER);
		craft(context, game, Backpack.EXPEDITION_PACK, hide, Items.WHITE_WOOL, hide, Items.IRON_INGOT, null, Items.IRON_INGOT, hide, Items.WHITE_WOOL, hide);
		craft(context, game, Backpack.BEHEMOTH_PACK, bone, essence, bone, hide, null, hide, hide, Items.CHEST, hide);
		on(game, p -> p.getInventory().getItem(find(p, "behemoth_pack")).getHoverName().getString().equals("Lunch"), "it keeps its name as well");

		// The book shows them.
		context.runOnClient(mc -> mc.setScreen(new SkillScreen(false)));
		context.waitTicks(5);
		context.takeScreenshot("pack_book");
		context.runOnClient(mc -> mc.setScreen(null));
	}

	private static int find(ServerPlayer p, String item) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (p.getInventory().getItem(i).is(ModItems.byName(item))) {
				return i;
			}
		}
		throw new AssertionError("no " + item + " in the inventory");
	}

	/** The backpack before it goes to the place without an item. */
	private static void craft(ClientGameTestContext context, TestSingleplayerContext game, Backpack kind, Item... items) {
		String before = Backpack.values()[kind.ordinal() - 1].id();
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			BlockPos table = p.blockPosition().east(2);
			p.openMenu(new SimpleMenuProvider((id, inventory, x) -> new CraftingMenu(id, inventory, ContainerLevelAccess.create(p.level(), table)), Component.literal("Table")));
			int slot = find(p, before);
			ItemStack smaller = p.getInventory().removeItemNoUpdate(slot);
			for (int i = 0; i < 9; i++) {
				p.containerMenu.getSlot(i + 1).set(items[i] == null ? smaller : new ItemStack(items[i]));
			}
			check(p.containerMenu.getSlot(0).getItem().isEmpty(), "the recipe of the " + kind.id() + " has to be learned");
			Progression.learn(p, kind.id());
			p.containerMenu.slotsChanged(p.containerMenu.getSlot(1).container);
			check(p.containerMenu.getSlot(0).getItem().is(ModItems.byName(kind.id())), "then it can be made");
		});
		context.waitTicks(4);
		act(context, 0, 0, ContainerInput.QUICK_MOVE);
		if (kind == Backpack.WANDERERS_PACK) {
			context.takeScreenshot("pack_crafted");
		}
		close(context);
		on(game, p -> content(p.getInventory().getItem(find(p, kind.id())), Items.DIAMOND) == DIAMONDS && p.getInventory().countItem(ModItems.byName(before)) == 0, "the " + kind.id() + " keeps the content of the smaller one");
		all(game, "crafting");
	}

	private static void wearing(ClientGameTestContext context, TestSingleplayerContext game) {
		on(game, p -> Backpacks.worn(p).isEmpty(), "nothing worn yet");
		context.getInput().pressKey(GLFW.GLFW_KEY_I);
		context.waitTicks(5);
		context.takeScreenshot("pack_none");
		check(context.computeOnClient(mc -> mc.screen == null), "a backpack that is not worn does not open");
		inventory(context);
		mouse(context, Backpacks.SLOT_X + 8, Backpacks.SLOT_Y + 8);
		context.takeScreenshot("pack_slot_empty");
		int slot = game.getServer().computeOnServer(s -> find(player(s), "behemoth_pack"));
		act(context, slot < 9 ? slot + 36 : slot, 0, ContainerInput.QUICK_MOVE);
		on(game, p -> content(Backpacks.worn(p), Items.DIAMOND) == DIAMONDS && Accessories.get(p, 0).isEmpty(), "shift puts it on, in its own slot");
		all(game, "putting it on");
		// A second one stays in the inventory.
		game.getServer().runOnServer(s -> player(s).getInventory().setItem(9, pack(Backpack.SATCHEL)));
		context.waitTicks(3);
		act(context, 9, 0, ContainerInput.QUICK_MOVE);
		on(game, p -> Backpacks.worn(p).is(ModItems.byName("behemoth_pack")) && p.getInventory().countItem(ModItems.byName("satchel")) == 1, "only one is worn");
		// Nothing else goes there.
		game.getServer().runOnServer(s -> player(s).getInventory().setItem(10, new ItemStack(Items.SHULKER_BOX)));
		context.waitTicks(3);
		act(context, 10, 0, ContainerInput.PICKUP);
		act(context, Backpacks.SLOT, 0, ContainerInput.PICKUP);
		act(context, 10, 0, ContainerInput.PICKUP);
		on(game, p -> Backpacks.worn(p).is(ModItems.byName("behemoth_pack")) && p.getInventory().getItem(10).is(Items.SHULKER_BOX), "only backpacks go into the slot");
		GearTest.dress(game);
		context.waitTicks(3);
		mouse(context, Backpacks.SLOT_X + 8, Backpacks.SLOT_Y + 8);
		context.takeScreenshot("pack_slot_worn");
		// A right click opens it from here.
		context.getInput().pressMouse(1);
		context.waitTicks(6);
		check(context.computeOnClient(mc -> mc.player.containerMenu instanceof BackpackMenu menu && menu.kind() == Backpack.BEHEMOTH_PACK), "a right click in the inventory opens it");
		context.getInput().setCursorPos(5, 5);
		context.waitTicks(2);
		context.takeScreenshot("pack_screen_behemoth");
		context.getInput().pressKey(GLFW.GLFW_KEY_I);
		context.waitTicks(4);
		check(context.computeOnClient(mc -> mc.screen == null), "B closes it");
	}

	/** Slots of the biggest: 0 to 53 its own, then the inventory, then the hotbar from 81. */
	private static void content(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.getInventory().setItem(9, pack(Backpack.SATCHEL));
			p.getInventory().setItem(10, new ItemStack(Items.BLUE_SHULKER_BOX));
			p.getInventory().setItem(11, new ItemStack(Items.SHULKER_BOX));
			p.getInventory().setItem(0, pack(Backpack.WANDERERS_PACK));
			p.getInventory().setItem(1, new ItemStack(Items.TORCH, 32));
		});
		open(context);
		act(context, 54, 0, ContainerInput.QUICK_MOVE);
		act(context, 55, 0, ContainerInput.QUICK_MOVE);
		act(context, 20, 0, ContainerInput.SWAP);
		act(context, 54, 0, ContainerInput.PICKUP);
		act(context, 21, 0, ContainerInput.PICKUP);
		act(context, 54, 0, ContainerInput.PICKUP);
		act(context, 56, 0, ContainerInput.PICKUP);
		act(context, 23, 0, ContainerInput.PICKUP);
		on(game, p -> p.getInventory().getItem(9).is(ModItems.byName("satchel"))
				&& p.getInventory().getItem(10).isEmpty() && p.getInventory().getItem(11).isEmpty()
				&& p.getInventory().getItem(0).is(ModItems.byName("wanderers_pack"))
				&& content(Backpacks.worn(p), Items.BLUE_SHULKER_BOX) == 1 && content(Backpacks.worn(p), Items.SHULKER_BOX) == 1,
				"shulker boxes go into a backpack by shift and hand, but backpacks do not nest");
		act(context, 22, 1, ContainerInput.SWAP);
		on(game, p -> content(Backpacks.worn(p), Items.TORCH) == 32 && p.getInventory().getItem(1).isEmpty(), "a number key puts something in at once");
		act(context, 2, 0, ContainerInput.QUICK_MOVE);
		on(game, p -> p.getInventory().countItem(Items.DIAMOND) == DIAMONDS && content(Backpacks.worn(p), Items.DIAMOND) == 0, "shift takes out");
		int slot = context.computeOnClient(mc -> {
			for (int i = 54; i < mc.player.containerMenu.slots.size(); i++) {
				if (mc.player.containerMenu.getSlot(i).getItem().is(Items.DIAMOND)) {
					return i;
				}
			}
			return -1;
		});
		act(context, slot, 0, ContainerInput.QUICK_MOVE);
		on(game, p -> content(Backpacks.worn(p), Items.DIAMOND) == DIAMONDS && p.getInventory().countItem(Items.DIAMOND) == 0, "and puts in");
		all(game, "shift clicks");
		// Dragging over three slots
		act(context, 0, 0, ContainerInput.PICKUP);
		act(context, -999, AbstractContainerMenu.getQuickcraftMask(0, 0), ContainerInput.QUICK_CRAFT);
		for (int i = 10; i < 13; i++) {
			act(context, i, AbstractContainerMenu.getQuickcraftMask(1, 0), ContainerInput.QUICK_CRAFT);
		}
		act(context, -999, AbstractContainerMenu.getQuickcraftMask(2, 0), ContainerInput.QUICK_CRAFT);
		on(game, p -> content(Backpacks.worn(p), Items.DIAMOND) == 39 && p.containerMenu.getCarried().getCount() == 1, "dragging parts them");
		act(context, 13, 0, ContainerInput.PICKUP);
		act(context, 10, 0, ContainerInput.PICKUP);
		act(context, 10, 0, ContainerInput.PICKUP_ALL);
		on(game, p -> p.containerMenu.getCarried().getCount() == DIAMONDS && content(Backpacks.worn(p), Items.DIAMOND) == 0, "a double click collects them");
		// Closing with the stack on the cursor
		close(context);
		on(game, p -> p.getInventory().countItem(Items.DIAMOND) == DIAMONDS, "what is on the cursor comes back when it closes");
		all(game, "closing");
	}

	/** Other things happen while the backpack is open. */
	private static void swapping(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			ItemStack full = pack(Backpack.SATCHEL);
			full.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, DIAMONDS))));
			Backpacks.wear(p, full);
		});
		open(context);
		act(context, 0, 1, ContainerInput.PICKUP);
		// Taken off by the server while half of it is on the cursor.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			ItemStack off = p.inventoryMenu.getSlot(Backpacks.SLOT).remove(1);
			p.getInventory().setItem(20, off);
			var menu = p.containerMenu;
			check(!menu.stillValid(p), "taking it off ends the open screen");
			menu.getSlot(3).set(new ItemStack(Items.DIAMOND, 7));
			check(content(off, Items.DIAMOND) == DIAMONDS / 2, "which does not write into it any more");
		});
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.screen == null), "the screen closes");
		all(game, "taking it off while it is open");
		// On again by right click, in exchange.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			ItemStack pack = p.getInventory().removeItemNoUpdate(20);
			// What was on the cursor came back into the hand.
			p.getInventory().setItem(21, p.getMainHandItem());
			p.getInventory().setItem(p.getInventory().getSelectedSlot(), pack);
			Backpacks.wear(p, pack(Backpack.WANDERERS_PACK));
		});
		context.waitTicks(4);
		context.getInput().pressMouse(1);
		context.waitTicks(6);
		on(game, p -> Backpacks.worn(p).is(ModItems.byName("satchel")) && p.getMainHandItem().is(ModItems.byName("wanderers_pack")), "a right click with one in the hand changes them");
		all(game, "changing them");
		// Number keys on the slot.
		inventory(context);
		int selected = game.getServer().computeOnServer(s -> player(s).getInventory().getSelectedSlot());
		act(context, Backpacks.SLOT, selected, ContainerInput.SWAP);
		on(game, p -> Backpacks.worn(p).is(ModItems.byName("wanderers_pack")) && content(p.getMainHandItem(), Items.DIAMOND) == DIAMONDS / 2, "a number key changes them, too");
		act(context, Backpacks.SLOT, selected, ContainerInput.SWAP);
		act(context, Backpacks.SLOT, 0, ContainerInput.QUICK_MOVE);
		on(game, p -> Backpacks.worn(p).isEmpty() && p.getInventory().countItem(ModItems.byName("satchel")) == 1, "shift takes it off");
		all(game, "keys and shift");
		close(context);
		// Another dimension, with the screen open.
		double height = game.getServer().computeOnServer(s -> player(s).getY());
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Backpacks.wear(p, p.getInventory().removeItemNoUpdate(find(p, "satchel")));
		});
		context.waitTicks(3);
		open(context);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			var end = s.getLevel(Level.END);
			BlockPos.betweenClosed(498, 79, 498, 502, 79, 502).forEach(pos -> end.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
			p.teleportTo(end, 500.5, 80, 500.5, Set.of(), 0, 0, true);
		});
		context.waitTicks(40);
		all(game, "a change of the dimension");
		context.runOnClient(mc -> check(!Backpacks.worn(mc.player).isEmpty(), "and it is still worn there"));
		game.getServer().runOnServer(s -> player(s).teleportTo(s.overworld(), 0.5, height, 0.5, Set.of(), 0, 0, true));
		context.waitTicks(40);
		context.runOnClient(mc -> mc.setScreen(null));
	}

	private static void looks(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			player(s).getInventory().clearContent();
			GearTest.wear(player(s), null);
		});
		for (Backpack kind : Backpack.values()) {
			game.getServer().runOnServer(s -> {
				ItemStack pack = pack(kind);
				pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.BREAD, 12), new ItemStack(Items.TORCH, 48))));
				Backpacks.wear(player(s), pack);
			});
			context.waitTicks(5);
			open(context);
			context.takeScreenshot("pack_screen_" + kind.id());
			close(context);
			look(context, 205, 4);
			context.takeScreenshot("pack_back_" + kind.id());
		}
		look(context, 90, 5);
		context.takeScreenshot("pack_side");
		look(context, 30, 5);
		context.takeScreenshot("pack_front");
		for (Backpack kind : List.of(Backpack.WANDERERS_PACK, Backpack.BEHEMOTH_PACK)) {
			game.getServer().runOnServer(s -> {
				Backpacks.wear(player(s), pack(kind));
				player(s).setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
			});
			look(context, 215, 4);
			context.takeScreenshot("pack_armour_" + kind.id());
			look(context, 90, 5);
			context.takeScreenshot("pack_armour_side_" + kind.id());
			look(context, 20, 5);
			context.takeScreenshot("pack_armour_front_" + kind.id());
			game.getServer().runOnServer(s -> player(s).setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA)));
			look(context, 215, 4);
			context.takeScreenshot("pack_elytra_" + kind.id());
			look(context, 90, 5);
			context.takeScreenshot("pack_elytra_side_" + kind.id());
			game.getServer().runOnServer(s -> {
				player(s).setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
				player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.byName("hunters_cloak")));
				player(s).getMainHandItem().use(player(s).level(), player(s), InteractionHand.MAIN_HAND);
			});
			context.waitTicks(30);
			look(context, 215, 4);
			context.takeScreenshot("pack_cloak_" + kind.id());
			look(context, 90, 5);
			context.takeScreenshot("pack_cloak_side_" + kind.id());
			game.getServer().runOnServer(s -> player(s).getInventory().clearContent());
			context.waitTicks(30);
		}
		context.runOnClient(mc -> {
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			mc.options.hideGui = false;
			mc.player.setXRot(0);
		});
	}

	/** Turns the body under a camera that looks from the front (0) or from behind (180). */
	private static void look(ClientGameTestContext context, int angle, int pitch) {
		context.runOnClient(mc -> {
			boolean behind = angle > 120;
			mc.options.setCameraType(behind ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT);
			mc.options.fov().set(48);
			mc.options.hideGui = true;
			mc.player.setYRot(0);
			mc.player.setXRot(behind ? pitch : -pitch);
			mc.player.yHeadRot = 0;
		});
		context.waitTicks(8);
		context.runOnClient(mc -> {
			float body = angle > 120 ? angle - 180 : angle;
			mc.player.yBodyRot = body;
			mc.player.yBodyRotO = body;
		});
		context.waitTick();
	}

	private static void dying(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("gamerule minecraft:keep_inventory true");
		game.getServer().runOnServer(s -> player(s).kill(player(s).level()));
		context.waitTicks(20);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(20);
		on(game, p -> p.isAlive() && content(Backpacks.worn(p), Items.DIAMOND) == DIAMONDS, "it stays with keepInventory");
		all(game, "a death with keepInventory");
		game.getServer().runCommand("gamerule minecraft:keep_inventory false");
		open(context);
		act(context, 1, 0, ContainerInput.PICKUP);
		game.getServer().runOnServer(s -> player(s).kill(player(s).level()));
		context.waitTicks(20);
		on(game, p -> Backpacks.worn(p).isEmpty() && p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20), i -> i.getItem().is(ModItems.byName("explorers_pack")) || i.getItem().is(Items.DIAMOND)).isEmpty(),
				"without it nothing falls to the ground, not even from the mouse");
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(20);
		on(game, p -> p.isAlive() && Backpacks.worn(p).isEmpty(), "and the player has none any more");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			var grave = p.getLastDeathLocation().orElseThrow().pos();
			p.teleportTo(grave.getX() + 0.5, grave.getY() + 1.2, grave.getZ() + 0.5);
			p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(grave.getCenter(), net.minecraft.core.Direction.UP, grave, false));
			check(!Backpacks.worn(p).isEmpty(), "the grave gives it back");
		});
		all(game, "a death with the backpack open");
		// Burned things are gone, but a backpack that a cactus or an explosion destroys leaves its content.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			Backpacks.wear(p, ItemStack.EMPTY);
			p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(60)).forEach(ItemEntity::discard);
			ItemStack full = pack(Backpack.SATCHEL);
			full.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, DIAMONDS))));
			ItemEntity item = new ItemEntity(p.level(), p.getX() + 6, p.getY() + 1, p.getZ(), full);
			p.level().addFreshEntity(item);
			item.hurtServer(p.level(), p.damageSources().cactus(), 100);
			check(!item.isAlive(), "a backpack can be destroyed");
		});
		all(game, "destroying it");
	}
}
