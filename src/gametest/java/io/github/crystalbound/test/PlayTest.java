package io.github.crystalbound.test;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.MobScaling;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.client.CrystalboundClient;
import io.github.crystalbound.client.SkillScreen;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.entity.PalEntity;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/** Plays the core loop in a real client: gather, unlock, hunt, cook and reload the world. */
public class PlayTest implements FabricClientGameTest {
	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** Nobody presses a key in a test, and after ten minutes of that the game would only draw ten pictures, so ten ticks, in a second. */
	static void awake(ClientGameTestContext context) {
		context.runOnClient(mc -> mc.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED));
	}

	static void check(boolean condition, String what) {
		if (!condition) {
			// The game may hang while it closes the world. Then nobody would see why.
			System.out.println("[crystalbound-test] FAILED: " + what);
			throw new AssertionError(what);
		}
		System.out.println("[crystalbound-test] ok: " + what);
	}

	private static <T extends LivingEntity> T spawn(ServerPlayer player, EntityType<T> type, int dx, int dz) {
		return type.spawn(player.level(), player.blockPosition().offset(dx, 0, dz), EntitySpawnReason.COMMAND);
	}

	/** Result of putting one item into the inventory crafting grid. */
	private static ItemStack craft(ServerPlayer player, Item input) {
		player.inventoryMenu.getSlot(1).set(new ItemStack(input));
		ItemStack result = player.inventoryMenu.getSlot(0).getItem().copy();
		player.inventoryMenu.getSlot(1).set(ItemStack.EMPTY);
		return result;
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		awake(context);
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getClientLevel().waitForChunksRender();
			TestServerContext server = game.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set noon");
			recipes(context, server);
			looks(context, server);
			hunting(context, server);
			menus(context, server);
			server.runOnServer(s -> {
				ServerPlayer p = player(s);
				p.setHealth(p.getMaxHealth());
				p.setAttached(ModAttachments.FORMER_TEAM, List.of(new ModAttachments.FormerCompanion("mossbuck", 20), new ModAttachments.FormerCompanion("zapeel", 3)));
				p.getInventory().clearContent();
			});
			save = game.getWorldSave();
		}
		try (TestSingleplayerContext game = save.open()) {
			// Closing a world right after it opened deadlocks the test framework.
			context.waitTicks(40);
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				check(Progression.get(p).packs().contains("wood") && Progression.get(p).knownSpecies().contains("mossbuck"), "progress survives a world restart");
				check(p.getInventory().countItem(ModItems.essence(Element.PLANT)) == 8 && p.getInventory().countItem(ModItems.essence(Element.LIGHTNING)) == 8
						&& p.getInventory().countItem(ModItems.MEMORY_SHARD) == 1, "a team from an old save becomes materials");
				check(!p.hasAttached(ModAttachments.FORMER_TEAM), "only once");
				PlayerProgress old = ModAttachments.PROGRESS.persistenceCodec().parse(com.mojang.serialization.JsonOps.INSTANCE, com.google.gson.JsonParser.parseString("""
						{"level": 12, "experience": 5, "recipe_points": 1, "stat_points": 2, "stats": [3, 0, 0, 0, 7],
						 "packs": ["wood", "catch_crystal", "iron_crystal"], "caught_species": ["embernewt"]}""")).getOrThrow();
				check(old.recipePoints() == 6 && old.statPoints() == 9 && old.points(PlayerStat.LOOT_LUCK) == 0 && old.points(PlayerStat.HEALTH) == 3
						&& old.packs().equals(java.util.Set.of("wood")), "points spent on catching come back: " + old);
				var ops = s.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
				PlayerProgress again = ModAttachments.PROGRESS.persistenceCodec().parse(ops, ModAttachments.PROGRESS.persistenceCodec().encodeStart(ops, old.spend(PlayerStat.LOOT_LUCK)).getOrThrow()).getOrThrow();
				check(again.points(PlayerStat.LOOT_LUCK) == 1, "but only for old saves");
			});
		}
	}

	private static void recipes(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			check(craft(p, Items.OAK_LOG).isEmpty(), "planks are locked at the start");
			BlockPos pos = p.blockPosition().offset(0, 0, 2);
			for (int i = 0; i < 20; i++) {
				p.level().setBlockAndUpdate(pos, Blocks.OAK_LOG.defaultBlockState());
				p.gameMode.destroyBlock(pos);
			}
			check(Progression.get(p).level() == 2, "20 logs reach level 2");
			Progression.buy(p, "furnace");
			check(!Progression.get(p).packs().contains("furnace"), "packs above the player level cannot be bought");
		});
		context.waitTicks(5);
		context.runOnClient(c -> CrystalboundClient.send(io.github.crystalbound.Network.Action.BUY, "wood"));
		context.waitTicks(10);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			check(craft(p, Items.OAK_LOG).is(Items.OAK_PLANKS), "the wood pack unlocks planks");
			p.level().setBlockAndUpdate(p.blockPosition().offset(3, 0, 0), Blocks.FURNACE.defaultBlockState());
			FurnaceBlockEntity furnace = (FurnaceBlockEntity) p.level().getBlockEntity(p.blockPosition().offset(3, 0, 0));
			furnace.setItem(0, new ItemStack(Items.RAW_IRON, 4));
			furnace.setItem(1, new ItemStack(Items.COAL, 4));
		});
		context.waitTicks(20);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			FurnaceBlockEntity furnace = (FurnaceBlockEntity) p.level().getBlockEntity(p.blockPosition().offset(3, 0, 0));
			check(furnace.getItem(1).getCount() == 4, "a furnace nobody has unlocked burns no fuel");
			furnace.setAttached(ModAttachments.OPERATOR_PACKS, java.util.Set.of("furnace"));
		});
		context.waitTicks(20);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			BlockPos pos = p.blockPosition().offset(3, 0, 0);
			check(((FurnaceBlockEntity) p.level().getBlockEntity(pos)).getItem(1).getCount() == 3, "an unlocked furnace smelts");
			p.level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "kill @e[type=item]");
		});
	}

	private static void looks(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			int x = -3;
			for (EntityType<PalEntity> type : ModEntities.PALS) {
				PalEntity pal = spawn(p, type, x, 4);
				pal.setNoAi(true);
				pal.setYRot(150);
				pal.setYBodyRot(150);
				pal.setYHeadRot(150);
				x += 3;
			}
		});
		context.getInput().lookAt(0, 15);
		context.waitTicks(20);
		context.takeScreenshot("companions");
		server.runCommand("kill @e[type=!player]");
		context.waitTicks(25);
	}

	private static ItemStack cook(ServerPlayer player, Item... input) {
		for (int i = 0; i < input.length; i++) {
			player.inventoryMenu.getSlot(1 + i).set(new ItemStack(input[i]));
		}
		ItemStack result = player.inventoryMenu.getSlot(0).getItem().copy();
		for (int i = 0; i < input.length; i++) {
			player.inventoryMenu.getSlot(1 + i).set(ItemStack.EMPTY);
		}
		return result;
	}

	/** Companions attack from level 5 on, leave materials and teach their dish. */
	private static void hunting(ClientGameTestContext context, TestServerContext server) {
		Item[] cider = {Items.APPLE, ModItems.essence(Element.PLANT), ModItems.essence(Element.PLANT), BuiltInRegistries.ITEM.getValue(Crystalbound.id("bone"))};
		Item[] jam = {Items.SWEET_BERRIES, ModItems.essence(Element.LIGHTNING), ModItems.essence(Element.LIGHTNING), BuiltInRegistries.ITEM.getValue(Crystalbound.id("hide"))};
		server.runCommand("difficulty normal");
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			check(cook(p, jam).isEmpty(), "a dish is unknown before the first victory over its species");
			spawn(p, ModEntities.SPARKWEASEL, 0, 5).setPalLevel(4);
		});
		context.waitTicks(60);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			PalEntity pal = p.level().getEntitiesOfClass(PalEntity.class, p.getBoundingBox().inflate(40)).getFirst();
			check(pal.getTarget() == null && p.getHealth() == p.getMaxHealth(), "a level 4 companion leaves the player alone");
			pal.setPalLevel(5);
			pal.snapTo(p.getX(), p.getY(), p.getZ() + 5);
		});
		context.getInput().lookAt(0, 15);
		context.waitTicks(25);
		context.takeScreenshot("fight");
		context.waitTicks(60);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			PalEntity pal = p.level().getEntitiesOfClass(PalEntity.class, p.getBoundingBox().inflate(40)).getFirst();
			check(p.getHealth() < p.getMaxHealth(), "a level 5 companion attacks: " + p.getHealth());
			PlayerProgress before = Progression.get(p);
			pal.hurtServer(p.level(), p.damageSources().playerAttack(p), 1000);
			PlayerProgress after = Progression.get(p);
			check(after.knownSpecies().contains("sparkweasel") && after.equals(before.addExperience(11 + 30).withKnown("sparkweasel")), "the first victory over a level 5 monster gives 30 more experience");
			ItemStack jams = cook(p, jam);
			check(jams.is(BuiltInRegistries.ITEM.getValue(Crystalbound.id("dish_sparkweasel"))), "and teaches the dish of the species: " + jams);
			Item essence = ModItems.essence(Element.LIGHTNING);
			int found = p.getInventory().countItem(essence) + p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(40)).stream()
					.filter(e -> e.getItem().is(essence)).mapToInt(e -> e.getItem().getCount()).sum();
			check(found >= 1 && found <= 2, "it leaves its essence: " + found);
			PalEntity burning = spawn(p, ModEntities.MOSSBUCK, 0, 5);
			burning.hurtServer(p.level(), p.damageSources().lava(), 1000);
			check(Progression.get(p).knownSpecies().size() == after.knownSpecies().size(), "deaths without a player do not count");
			spawn(p, ModEntities.MOSSBUCK, 0, 5).hurtServer(p.level(), p.damageSources().playerAttack(p), 1000);

			p.setHealth(4);
			ItemStack drink = cook(p, cider);
			check(drink.isEmpty(), "a drink needs a bottle");
			ItemStack dish = new ItemStack(BuiltInRegistries.ITEM.getValue(Crystalbound.id("dish_mossbuck")));
			ItemStack rest = dish.finishUsingItem(p.level(), p);
			check(p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION) && rest.is(Items.GLASS_BOTTLE), "drinking gives its effect and returns the bottle: " + rest);

			Zombie zombie = spawn(p, EntityType.ZOMBIE, 0, 6);
			MobScaling.scale(zombie, 20);
			check(Math.abs(zombie.getMaxHealth() - 36) < 0.01, "a danger 20 zombie has 36 health");
			zombie.discard();

			p.setHealth(p.getMaxHealth());
			Progression.addExperience(p, 3000);
			PlayerProgress progress = Progression.get(p);
			Progression.spend(p, PlayerStat.HEALTH.id());
			check(p.getMaxHealth() == 21 && Progression.get(p).statPoints() == progress.statPoints() - 1, "a health point adds half a heart");
			// Those of the new biomes have none.
			List<String> eaters = ModEntities.PALS.stream().map(type -> BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()).filter(id -> io.github.crystalbound.ModData.species(id).realm() == null).toList();
			eaters.forEach(id -> check(BuiltInRegistries.ITEM.containsKey(Crystalbound.id("dish_" + id)), "dish of " + id));
			long recipes = s.getRecipeManager().getRecipes().stream().filter(x -> x.id().identifier().getPath().startsWith("dish/")).count();
			check(recipes == eaters.size(), "every dish has a recipe that loads: " + recipes);
		});
		context.waitTicks(20);
		server.runCommand("difficulty peaceful");
		server.runCommand("kill @e[type=!player]");
	}

	/** Moves the mouse onto a button and clicks it. */
	static void click(ClientGameTestContext context, String key) {
		double[] spot = context.computeOnClient(client -> {
			for (var child : client.screen.children()) {
				if (child instanceof AbstractWidget widget && widget.getMessage().getString().equals(Component.translatable(key).getString())) {
					double scale = client.getWindow().getGuiScale();
					return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
				}
			}
			throw new AssertionError("No button " + key + " in " + client.screen);
		});
		context.getInput().setCursorPos(spot[0], spot[1]);
		context.waitTick();
		context.getInput().pressMouse(0);
		context.waitTicks(3);
	}

	private static void menus(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			int slot = 9;
			for (String item : List.of("fire_essence", "plant_essence", "earth_essence", "lightning_essence", "water_essence", "hide", "claw", "shell", "feather", "silk", "bone", "sap",
					"core_dust", "memory_shard", "dish_mossbuck", "dish_embernewt", "dish_burrowl", "dish_petalhare")) {
				player(s).getInventory().setItem(slot++, new ItemStack(BuiltInRegistries.ITEM.getValue(Crystalbound.id(item)), 5));
			}
		});
		context.waitTicks(25);
		context.takeScreenshot("hud");
		server.runCommand("experience set @a 7 levels");
		server.runOnServer(s -> player(s).openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, p) ->
				new net.minecraft.world.inventory.EnchantmentMenu(id, inventory), Component.literal("Enchant"))));
		context.waitForScreen(net.minecraft.client.gui.screens.inventory.EnchantmentScreen.class);
		context.waitTicks(3);
		context.takeScreenshot("enchanting");
		context.setScreen(() -> null);
		context.waitTicks(3);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		context.waitTicks(5);
		context.takeScreenshot("inventory");
		click(context, "screen.crystalbound.title");
		context.waitForScreen(SkillScreen.class);
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(5);
		context.takeScreenshot("menu_recipes");
		// It is further down in the list.
		context.getInput().scroll(-1);
		context.getInput().scroll(-1);
		context.getInput().scroll(-1);
		context.waitTicks(2);
		click(context, "pack.crystalbound.furnace");
		click(context, "screen.crystalbound.unlock");
		context.waitTicks(10);
		server.runOnServer(s -> check(Progression.get(player(s)).packs().contains("furnace"), "the book unlocks a pack"));
		context.takeScreenshot("menu_unlocked");
		click(context, "screen.crystalbound.tab.stats");
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(5);
		context.takeScreenshot("menu_stats");
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitTicks(5);
		context.getInput().pressKey(CrystalboundClient.MENU);
		context.waitForScreen(SkillScreen.class);
		context.getInput().pressKey(CrystalboundClient.MENU);
		context.waitTicks(5);
		server.runCommand("gamemode creative @a");
		context.waitTicks(5);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(CreativeModeInventoryScreen.class);
		context.waitTicks(5);
		context.takeScreenshot("inventory_creative");
		click(context, "screen.crystalbound.title");
		context.waitForScreen(SkillScreen.class);
		server.runCommand("gamemode survival @a");
		context.setScreen(() -> null);
	}
}
