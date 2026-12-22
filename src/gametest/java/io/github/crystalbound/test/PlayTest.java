package io.github.crystalbound.test;

import io.github.crystalbound.MobScaling;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.PalData;
import io.github.crystalbound.PalTeam;
import io.github.crystalbound.Progression;
import io.github.crystalbound.Teams;
import io.github.crystalbound.client.CrystalboundClient;
import io.github.crystalbound.client.SkillScreen;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.entity.PalEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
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

/** Plays the core loop in a real client: gather, unlock, catch, call, fight and reload the world. */
public class PlayTest implements FabricClientGameTest {
	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	static void check(boolean condition, String what) {
		if (!condition) {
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
		TestWorldSave save;
		PalData before;
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getClientLevel().waitForChunksRender();
			TestServerContext server = game.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set noon");
			recipes(context, server);
			looks(context, server);
			catching(context, server);
			fighting(context, server);
			menus(context, server);
			server.runOnServer(s -> {
				Teams.recall(player(s));
				player(s).setHealth(player(s).getMaxHealth());
				PalTeam team = Teams.get(player(s));
				check(team.members().size() == PalTeam.SIZE && !Teams.join(player(s), team.members().getFirst()), "the team has three slots");
				PalData extra = new PalData(java.util.UUID.randomUUID(), "mossbuck", 9, 0, 40, 50, java.util.Optional.empty());
				player(s).setAttached(ModAttachments.TEAM, team.add(extra));
			});
			before = server.computeOnServer(s -> Teams.get(player(s)).members().getFirst());
			save = game.getWorldSave();
		}
		PalData saved = before;
		try (TestSingleplayerContext game = save.open()) {
			// Closing a world right after it opened deadlocks the test framework.
			context.waitTicks(40);
			game.getServer().runOnServer(s -> {
				PalData after = Teams.get(player(s)).members().getFirst();
				check(after.id().equals(saved.id()) && after.level() == saved.level() && after.species().equals(saved.species())
						&& after.experience() == saved.experience() && after.name().equals(saved.name())
						&& after.health() >= saved.health(), "companion survives a world restart: " + after);
				boolean stored = false;
				for (ItemStack stack : player(s).getInventory()) {
					PalData inside = stack.get(ModItems.STORED_PAL);
					stored |= inside != null && inside.level() == 9;
				}
				check(stored && Teams.get(player(s)).members().size() == PalTeam.SIZE, "a companion beyond the third slot moves into a crystal");
				check(Progression.get(player(s)).packs().contains("wood"), "recipe packs survive a world restart");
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
			check(Progression.get(p).packs().isEmpty(), "packs above the player level cannot be bought");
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

	private static void catching(ClientGameTestContext context, TestServerContext server) {
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			PalEntity pal = spawn(p, ModEntities.EMBERNEWT, 0, 4);
			pal.setNoAi(true);
			pal.setPalLevel(30);
			check(!Teams.tryCatch(p, pal, new ItemStack(ModItems.CATCH_CRYSTAL), 0), "a level 30 companion is too strong for level 2");
			pal.setPalLevel(3);
			pal.setHealth(pal.getMaxHealth() * 0.25F);
			check(Math.abs(Teams.catchChance(p, pal, 0) - 0.48) < 0.001, "catch chance is 48 % at a quarter health");
			// 30 throws at 48 % practically always succeed.
			p.getInventory().setItem(0, new ItemStack(ModItems.CATCH_CRYSTAL, 30));
			p.getInventory().setSelectedSlot(0);
		});
		context.waitTicks(5);
		context.getInput().lookAt(0, 20);
		for (int i = 0; i < 30 && server.computeOnServer(s -> Teams.get(player(s)).members().isEmpty()); i++) {
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(15);
		}
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			check(Teams.get(p).members().size() == 1, "a thrown crystal catches the companion");
			check(p.level().getEntitiesOfClass(PalEntity.class, p.getBoundingBox().inflate(20)).isEmpty(), "the caught companion leaves the world");
			Progression.addExperience(p, 3000);
			PlayerProgress progress = Progression.get(p);
			Progression.spend(p, PlayerStat.HEALTH.id());
			check(p.getMaxHealth() == 21 && Progression.get(p).statPoints() == progress.statPoints() - 1, "a health point adds half a heart");
		});
	}

	private static void fighting(ClientGameTestContext context, TestServerContext server) {
		context.waitTicks(40);
		context.getInput().pressKey(CrystalboundClient.TOGGLE);
		context.waitTicks(10);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			if (Teams.active(p) == null) {
				// Caught at low health: rest until it is ready.
				p.setAttached(ModAttachments.TEAM, Teams.get(p).update(Teams.get(p).members().getFirst().id(), m -> m.withHealth(m.maxHealth())));
				Teams.toggle(p);
			}
			PalEntity pal = Teams.active(p);
			check(pal != null && pal.isOwnedBy(p), "the call key brings the companion out");
			pal.setHealth(pal.getMaxHealth());
			pal.setCustomName(Component.literal("Sparky"));

			PalEntity moss = spawn(p, ModEntities.MOSSBUCK, 0, 12);
			PalEntity weasel = spawn(p, ModEntities.SPARKWEASEL, 4, 12);
			for (PalEntity target : new PalEntity[] {moss, weasel}) {
				target.setNoAi(true);
				target.setPalLevel(40);
			}
			float mossHealth = moss.getHealth();
			float weaselHealth = weasel.getHealth();
			pal.strike(p.level(), moss, 1);
			pal.strike(p.level(), weasel, 1);
			float strong = mossHealth - moss.getHealth();
			float normal = weaselHealth - weasel.getHealth();
			check(Math.abs(strong / normal - 1.5) < 0.05, "fire deals 1.5x damage to plant: " + strong + " against " + normal);
			moss.discard();
			weasel.discard();

			Zombie zombie = spawn(p, EntityType.ZOMBIE, 0, 6);
			MobScaling.scale(zombie, 20);
			check(Math.abs(zombie.getMaxHealth() - 36) < 0.01, "a danger 20 zombie has 36 health");
			zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			pal.setTarget(zombie);
		});
		context.getInput().lookAt(0, 15);
		context.waitTicks(12);
		context.takeScreenshot("fight");
		int waited = 0;
		while (waited < 800 && server.computeOnServer(s -> !player(s).level().getEntitiesOfClass(Zombie.class, player(s).getBoundingBox().inflate(40)).isEmpty())) {
			server.runOnServer(s -> {
				player(s).setHealth(player(s).getMaxHealth());
				if (Teams.active(player(s)) != null) {
					Teams.active(player(s)).setHealth(Teams.active(player(s)).getMaxHealth());
				}
			});
			context.waitTicks(20);
			waited += 20;
		}
		int ticks = waited;
		server.runOnServer(s -> {
			check(ticks < 800, "the companion defeats the zombie in " + ticks + " ticks");
			PalEntity pal = Teams.active(player(s));
			check(pal.toData().experience() > 0 || pal.palLevel() > 3, "the companion earns experience: " + pal.toData());
		});
	}

	/** Moves the mouse onto a button and clicks it. */
	private static void click(ClientGameTestContext context, String key) {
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
			Teams.join(player(s), new PalData(java.util.UUID.randomUUID(), "mossbuck", 7, 90, 30, 46.8F, java.util.Optional.empty()));
			Teams.join(player(s), new PalData(java.util.UUID.randomUUID(), "sparkweasel", 5, 20, 2, 21.6F, java.util.Optional.empty()));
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
		click(context, "pack.crystalbound.furnace");
		click(context, "screen.crystalbound.unlock");
		context.waitTicks(10);
		server.runOnServer(s -> check(Progression.get(player(s)).packs().contains("furnace"), "the book unlocks a pack"));
		context.takeScreenshot("menu_unlocked");
		click(context, "screen.crystalbound.tab.stats");
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(5);
		context.takeScreenshot("menu_stats");
		click(context, "screen.crystalbound.next");
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(5);
		context.takeScreenshot("menu_team");
		click(context, "screen.crystalbound.recall");
		context.waitTicks(10);
		server.runOnServer(s -> check(Teams.active(player(s)) == null, "the menu recalls the companion"));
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
