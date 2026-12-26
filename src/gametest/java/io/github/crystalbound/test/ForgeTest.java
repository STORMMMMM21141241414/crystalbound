package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.forge.ForgeMenu;
import io.github.crystalbound.forge.Reinforced;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Uses the Reinforcing Forge with the mouse, and looks for enchanted things where Minecraft would have them. */
public class ForgeTest implements FabricClientGameTest {
	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void put(TestSingleplayerContext game, ItemStack item, ItemStack essence, ItemStack part) {
		game.getServer().runOnServer(s -> {
			ForgeMenu menu = (ForgeMenu) player(s).containerMenu;
			menu.getSlot(ForgeMenu.ITEM).set(item);
			menu.getSlot(ForgeMenu.ESSENCE).set(essence);
			menu.getSlot(ForgeMenu.PART).set(part);
		});
	}

	private static double value(ItemStack stack, boolean armor) {
		return stack.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(armor ? Attributes.ARMOR : Attributes.ATTACK_DAMAGE, armor ? 0 : 1, armor ? EquipmentSlot.CHEST : EquipmentSlot.MAINHAND);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getClientLevel().waitForChunksRender();
			game.getServer().runCommand("time set noon");
			game.getServer().runCommand("gamemode survival @a");
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				p.level().setBlockAndUpdate(p.blockPosition().offset(0, 0, 3), ModBlocks.REINFORCING_FORGE.defaultBlockState());
				p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), java.util.Set.of(), 0, 25, true);
			});
			context.waitTicks(30);
			context.takeScreenshot("forge_block");
			context.getInput().pressMouse(1);
			context.waitTicks(10);
			game.getServer().runOnServer(s -> check(player(s).containerMenu instanceof ForgeMenu, "a click opens the forge"));
			steps(context, game);
			tools(context, game);
			context.runOnClient(mc -> mc.player.closeContainer());
			context.waitTicks(5);
			game.getServer().runOnServer(ForgeTest::others);
			game.getServer().runOnServer(ForgeTest::nothingEnchanted);
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				p.level().setBlockAndUpdate(p.blockPosition().offset(0, 0, 3), Blocks.ENCHANTING_TABLE.defaultBlockState());
			});
			context.waitTicks(10);
			context.getInput().pressMouse(1);
			context.waitTicks(5);
			game.getServer().runOnServer(s -> check(player(s).containerMenu == player(s).inventoryMenu, "the enchanting table does not open"));
			context.takeScreenshot("no_enchanting");
		}
	}

	private static void steps(ClientGameTestContext context, TestSingleplayerContext game) {
		put(game, new ItemStack(Items.IRON_SWORD), new ItemStack(ModItems.essence(Element.FIRE), 64), ItemStack.EMPTY);
		context.waitTicks(5);
		PlayTest.click(context, "Reinforce");
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			check(Reinforced.steps(slot(s, 0)) == 0, "level 1 is too low");
			Progression.set(player(s), Progression.get(player(s)).addExperience(1_000_000));
		});
		context.waitTicks(5);
		for (int i = 0; i < 7; i++) {
			PlayTest.click(context, "Reinforce");
			context.waitTicks(3);
		}
		game.getServer().runOnServer(s -> {
			ItemStack sword = slot(s, 0);
			check(Reinforced.steps(sword) == 5 && slot(s, 1).getCount() == 44, "+5 for 20 essences, then a rare part is missing: " + sword.getHoverName().getString() + ", " + slot(s, 1).getCount());
			double plain = value(new ItemStack(Items.IRON_SWORD), false);
			check(Math.abs(value(sword, false) - plain * 1.2) < 0.01, "20 % more damage: " + plain + " -> " + value(sword, false));
			check(sword.getHoverName().getString().equals("Iron Sword +5"), "the name shows it");
			((ForgeMenu) player(s).containerMenu).getSlot(ForgeMenu.PART).set(new ItemStack(ModItems.byName("sun_feather"), 9));
		});
		context.waitTicks(5);
		PlayTest.click(context, "Reinforce");
		context.waitTicks(5);
		context.takeScreenshot("forge_menu");
		for (int i = 0; i < 6; i++) {
			PlayTest.click(context, "Reinforce");
			context.waitTicks(3);
		}
		game.getServer().runOnServer(s -> check(Reinforced.steps(slot(s, 0)) == 9 && slot(s, 1).getCount() == 10 && slot(s, 2).getCount() == 5,
				"+9, then the essence is used up: " + Reinforced.steps(slot(s, 0)) + " " + slot(s, 1).getCount() + " " + slot(s, 2).getCount()));
		put(game, new ItemStack(ModItems.staff(Element.WATER)), new ItemStack(ModItems.essence(Element.FIRE), 10), ItemStack.EMPTY);
		context.waitTicks(5);
		PlayTest.click(context, "Reinforce");
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			check(Reinforced.steps(slot(s, 0)) == 0, "a water staff does not take fire essence");
			ItemStack worn = new ItemStack(Items.IRON_CHESTPLATE);
			worn.setDamageValue(worn.getMaxDamage() / 2);
			((ForgeMenu) player(s).containerMenu).getSlot(ForgeMenu.ITEM).set(worn);
		});
		context.waitTicks(5);
		PlayTest.click(context, "Repair");
		PlayTest.click(context, "Reinforce");
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			ItemStack plate = slot(s, 0);
			check(!plate.isDamaged() && slot(s, 1).getCount() == 5, "three essences repair half of an item, two make it +1");
			check(Math.abs(value(plate, true) - 6 * 1.03) < 0.01, "3 % more armour: " + value(plate, true));
		});
	}

	private static void tools(ClientGameTestContext context, TestSingleplayerContext game) {
		put(game, new ItemStack(Items.IRON_PICKAXE), ItemStack.EMPTY, new ItemStack(ModItems.byName("gentle_fitting"), 1));
		context.waitTicks(5);
		PlayTest.click(context, "Mount fitting");
		context.waitTicks(5);
		context.takeScreenshot("forge_fitting");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			ItemStack pick = slot(s, 0);
			check(slot(s, 2).isEmpty() && Block.getDrops(Blocks.STONE.defaultBlockState(), p.level(), p.blockPosition(), null, p, pick).getFirst().is(Items.STONE), "a gentle fitting mines stone whole");
			((ForgeMenu) p.containerMenu).getSlot(ForgeMenu.PART).set(new ItemStack(ModItems.byName("prospector_fitting")));
		});
		context.waitTicks(5);
		PlayTest.click(context, "Mount fitting");
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			ItemStack pick = slot(s, 0);
			var enchantments = pick.getEnchantments();
			var all = s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			check(enchantments.getLevel(all.getOrThrow(Enchantments.FORTUNE)) == 3 && enchantments.size() == 1 && !pick.hasFoil(), "another fitting replaces it");
			ItemStack left = player(s).containerMenu.quickMoveStack(player(s), 0);
			check(!left.isEmpty() && slot(s, 0).isEmpty() && player(s).getInventory().countItem(Items.IRON_PICKAXE) == 1, "shift takes it out");
		});
	}

	private static ItemStack slot(MinecraftServer server, int index) {
		return player(server).containerMenu.getSlot(index).getItem();
	}

	private static void others(MinecraftServer server) {
		ServerPlayer p = player(server);
		p.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.CREATIVE);
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		Reinforced.set(sword, 4);
		SmithingMenu smithing = new SmithingMenu(9, p.getInventory(), ContainerLevelAccess.create(p.level(), p.blockPosition()));
		smithing.getSlot(0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
		smithing.getSlot(1).set(sword.copy());
		smithing.getSlot(2).set(new ItemStack(Items.NETHERITE_INGOT));
		ItemStack better = smithing.getSlot(3).getItem();
		check(better.is(Items.NETHERITE_SWORD) && Math.abs(value(better, false) - value(new ItemStack(Items.NETHERITE_SWORD), false) * 1.16) < 0.01
				&& better.getHoverName().getString().equals("Netherite Sword +4"), "netherite keeps the steps and gets its own damage: " + better.getHoverName().getString() + " " + value(better, false));
		CraftingInput two = CraftingInput.of(2, 1, java.util.List.of(sword.copy(), sword.copy()));
		check(server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, two, p.level()).isEmpty(), "crafting two reinforced swords together is not possible");
		p.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.SURVIVAL);
		p.experienceLevel = 0;
		AnvilMenu anvil = new AnvilMenu(9, p.getInventory(), ContainerLevelAccess.create(p.level(), p.blockPosition()));
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		stored.set(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), 5);
		book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
		anvil.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
		anvil.getSlot(1).set(book);
		ItemStack result = anvil.getSlot(2).getItem();
		check(result.getEnchantments().getLevel(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY)) == 5,
				"an Efficiency V book creates an enchanted pickaxe result");
		check(anvil.getCost() == 0 && anvil.getSlot(2).mayPickup(p) && p.experienceLevel == 0,
				"the free enchanted result can be taken with no vanilla XP levels");
	}

	private static void nothingEnchanted(MinecraftServer server) {
		ServerPlayer p = player(server);
		ServerLevel level = p.level();
		int items = 0;
		int essences = 0;
		for (String table : new String[] {"chests/end_city_treasure", "chests/stronghold_library", "chests/ancient_city", "chests/simple_dungeon", "chests/bastion_treasure", "gameplay/fishing/treasure"}) {
			var key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace(table));
			LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(p.blockPosition()));
			var set = LootContextParamSets.CHEST;
			if (table.startsWith("gameplay")) {
				params.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD));
				set = LootContextParamSets.FISHING;
			}
			LootParams built = params.create(set);
			for (int i = 0; i < 60; i++) {
				for (ItemStack stack : server.reloadableRegistries().getLootTable(key).getRandomItems(built)) {
					items++;
					if (stack.is(ModItems.ESSENCE_TAG)) {
						essences++;
					}
					if (EnchantmentHelper.hasAnyEnchantments(stack)) {
						throw new AssertionError("enchanted: " + stack + " in " + table);
					}
				}
			}
		}
		check(items > 500 && essences == 0, items + " items from chests and fishing, nothing enchanted and no essence: " + essences);
		BlockPos far = p.blockPosition().offset(20, 0, 20);
		for (int i = 0; i < 300; i++) {
			var zombie = EntityType.ZOMBIE.create(level, EntitySpawnReason.NATURAL);
			zombie.setPos(Vec3.atBottomCenterOf(far));
			zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(far), EntitySpawnReason.NATURAL, null);
			for (EquipmentSlot slot : EquipmentSlot.values()) {
				if (EnchantmentHelper.hasAnyEnchantments(zombie.getItemBySlot(slot))) {
					throw new AssertionError("a zombie with " + zombie.getItemBySlot(slot));
				}
			}
		}
		check(true, "nor on 300 zombies");
		trades(server, level, far);
	}

	private static void trades(MinecraftServer server, ServerLevel level, BlockPos pos) {
		int offers = 0;
		int essence = 0;
		for (String job : new String[] {"librarian", "armorer", "weaponsmith", "fletcher", "fisherman"}) {
			for (int i = 0; i < 30; i++) {
				var villager = EntityType.VILLAGER.create(level, EntitySpawnReason.COMMAND);
				villager.setPos(Vec3.atBottomCenterOf(pos));
				var profession = server.registryAccess().lookupOrThrow(Registries.VILLAGER_PROFESSION).getOrThrow(ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.withDefaultNamespace(job)));
				villager.setVillagerData(villager.getVillagerData().withProfession(profession).withLevel(1 + i % 5));
				for (var offer : villager.getOffers()) {
					offers++;
					essence += offer.getResult().is(ModItems.ESSENCE_TAG) ? 1 : 0;
					if (EnchantmentHelper.hasAnyEnchantments(offer.getResult())) {
						throw new AssertionError(job + " sells " + offer.getResult());
					}
				}
			}
		}
		check(offers > 150 && essence == 0, "nor among " + offers + " offers of villagers, " + essence + " of them sell essence");
	}
}
