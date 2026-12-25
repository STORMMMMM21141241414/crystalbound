package io.github.crystalbound.test;

import static io.github.crystalbound.test.GearTest.stack;
import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.RecipeLock;
import io.github.crystalbound.forge.Reinforced;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.tier.Cost;
import io.github.crystalbound.tier.GearRecipe;
import io.github.crystalbound.tier.MasterSmith;
import io.github.crystalbound.core.WeaponKind;
import io.github.crystalbound.tier.Tier;
import io.github.crystalbound.tier.TierEffects;
import io.github.crystalbound.tier.Tiers;
import io.github.crystalbound.tier.Wins;
import io.github.crystalbound.trophy.StoryTrophy;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tiers of gear in a real world. TIER=raise, looks or recipes runs only a part. */
public class TierGameTest implements FabricClientGameTest {
	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static double damage(ItemStack stack) {
		return stack.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_DAMAGE, 1, EquipmentSlot.MAINHAND);
	}

	static ItemStack tiered(String name, Tier tier) {
		ItemStack stack = name.contains("iron") || name.contains("bow") && !name.contains("_") ? new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(name))) : stack(name);
		Tiers.set(stack, tier);
		return stack;
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String part = System.getenv().getOrDefault("TIER", "all");
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			GearTest.prepare(context, game);
			if (part.equals("all") || part.equals("raise")) {
				raise(context, game);
			}
			if (part.equals("all") || part.equals("recipes")) {
				recipes(context, game);
			}
			if (part.equals("all") || part.equals("looks")) {
				looks(context, game);
			}
		}
	}

	/** The large button, which has the same name as the page. */
	private static void work(ClientGameTestContext context, String name) {
		double[] spot = context.computeOnClient(client -> {
			double[] found = null;
			for (var child : client.screen.children()) {
				if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget && widget.getMessage().getString().equals(name)) {
					double scale = client.getWindow().getGuiScale();
					found = new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
				}
			}
			return found;
		});
		context.getInput().setCursorPos(spot[0], spot[1]);
		context.waitTick();
		context.getInput().pressMouse(0);
	}

	private static void raise(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			ItemStack sword = new ItemStack(Items.IRON_SWORD);
			Reinforced.set(sword, 3);
			p.getInventory().clearContent();
			p.getInventory().setItem(0, sword);
			p.getInventory().setItem(20, stack("pristine_" + io.github.crystalbound.realm.Realms.ALL.getFirst().parts().getFirst()).copyWithCount(12));
			MasterSmith.open(p);
		});
		context.waitTicks(5);
		context.takeScreenshot("tier_smith_low");
		game.getServer().runOnServer(s -> {
			check(!MasterSmith.raise(player(s), 0), "level 1 is too low for Rare");
			Progression.set(player(s), Progression.get(player(s)).addExperience(1_000_000));
			MasterSmith.open(player(s));
		});
		context.waitTicks(5);
		context.takeScreenshot("tier_smith_rare");
		double before = game.getServer().computeOnServer(s -> damage(player(s).getInventory().getItem(0)));
		work(context, "Raise");
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			ItemStack sword = p.getInventory().getItem(0);
			check(Tier.of(sword) == Tier.RARE && Reinforced.steps(sword) == 3, "a click makes the Common sword Rare and it keeps its steps");
			check(Math.abs(damage(sword) / before - 1.1) < 0.02, "10 % stronger: " + before + " -> " + damage(sword));
			check(p.getInventory().getItem(20).getCount() == 10, "for two pristine parts");
			check(!MasterSmith.raise(p, 0), "Epic needs a core, too");
			p.getInventory().add(stack("bog_core").copyWithCount(3));
			check(MasterSmith.raise(p, 0) && Tier.of(p.getInventory().getItem(0)) == Tier.EPIC, "Epic with a core and four parts");
			check(p.getInventory().countItem(ModItems.byName("bog_core")) == 2 && p.getInventory().getItem(20).getCount() == 6, "which are gone");
			p.getInventory().add(stack("crown_fragment"));
			check(!MasterSmith.raise(p, 0), "Legendary needs cores of two different bosses");
			p.getInventory().add(stack("ash_core"));
		});
		context.waitTicks(10);
		context.takeScreenshot("tier_smith_legendary");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(MasterSmith.raise(p, 0) && Tier.of(p.getInventory().getItem(0)) == Tier.LEGENDARY, "and then it is Legendary");
			check(p.getInventory().countItem(ModItems.byName("bog_core")) == 1 && p.getInventory().countItem(ModItems.byName("ash_core")) == 0 && p.getInventory().countItem(ModItems.CROWN_FRAGMENT) == 0
					&& p.getInventory().getItem(20).isEmpty(), "one core of each, the crown and six parts");
			check(!MasterSmith.raise(p, 0), "nothing is above Legendary");
			ItemStack epic = new ItemStack(Items.IRON_SWORD);
			Tiers.set(epic, Tier.EPIC);
			Reinforced.set(epic, 10);
			ItemStack legendary = new ItemStack(Items.IRON_SWORD);
			Tiers.set(legendary, Tier.LEGENDARY);
			check(damage(legendary) < damage(epic), "a fresh Legendary sword is weaker than an Epic one +10: " + damage(legendary) + " < " + damage(epic));
			Accessories.set(p, 0, stack("bookmark"));
			p.getInventory().setItem(20, stack("pristine_" + io.github.crystalbound.realm.Realms.ALL.getFirst().parts().getFirst()).copyWithCount(12));
			p.getInventory().add(stack("ash_core"));
			check(Tier.of(Accessories.get(p, 0)) != Tier.COMMON, "gear of a boss is not Common: " + Tier.of(Accessories.get(p, 0)));
			MasterSmith.raise(p, MasterSmith.ACCESSORIES);
			check(Tier.of(Accessories.get(p, 0)) == Tier.EPIC, "worn accessories can be raised, too");
			p.setPos(p.getX() + 20, p.getY(), p.getZ());
			check(!MasterSmith.raise(p, MasterSmith.ACCESSORIES), "but not from far away");
		});
		context.runOnClient(mc -> mc.setScreen(null));
	}

	private static void recipes(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Progression.set(p, Progression.get(p).addExperience(1_000_000));
			p.getInventory().clearContent();
			var all = s.getRecipeManager().getRecipes().stream().filter(h -> h.value() instanceof GearRecipe).toList();
			int boss = 0;
			for (StoryTrophy trophy : StoryTrophy.values()) {
				var three = all.stream().filter(h -> ((GearRecipe) h.value()).boss().equals(trophy.id())).toList();
				check(three.size() == 3 && three.stream().noneMatch(h -> RecipeLock.allowed(p, h)), "three recipes of " + trophy.id() + " are closed before the first win");
				Wins.won(p, trophy.id());
				check(three.stream().allMatch(h -> RecipeLock.allowed(p, h)), "and open after it");
				boss += 3;
			}
			check(boss == 36, "36 recipes of the story bosses");
			io.github.crystalbound.core.BossTrophy[] others = io.github.crystalbound.core.BossTrophy.values();
			for (var trophy : others) {
				Wins.won(p, trophy.id());
			}
			for (var kind : io.github.crystalbound.boss.BossKind.values()) {
				if (kind.nether()) {
					Wins.won(p, kind.id());
				}
			}
			for (var pack : io.github.crystalbound.ModData.packs()) {
				Progression.set(p, Progression.get(p).withPack(pack.id()));
			}
			int made = 0;
			for (var holder : all) {
				GearRecipe recipe = (GearRecipe) holder.value();
				p.getInventory().clearContent();
				MasterSmith.open(p, recipe.tier() != Tier.LEGENDARY);
				for (Cost cost : recipe.costs()) {
					ItemStack pay = new ItemStack(cost.any().getLast(), cost.count());
					p.getInventory().add(pay);
				}
				if (made == 0) {
					check(!MasterSmith.craft(p, holder.id().identifier()), "a Legendary recipe only at the smith, the others only at a forge");
				}
				MasterSmith.open(p, recipe.tier() == Tier.LEGENDARY);
				if (!MasterSmith.craft(p, holder.id().identifier())) {
					throw new AssertionError(holder.id() + " cannot be made: " + recipe.costs());
				}
				ItemStack result = recipe.result();
				if (p.getInventory().countItem(result.getItem()) != result.getCount() || p.getInventory().getContainerSize() > 0 && p.getInventory().countItem(recipe.costs().getFirst().any().getFirst()) > 0) {
					throw new AssertionError(holder.id() + " costs or gives something wrong");
				}
				made++;
			}
			check(made > 100, made + " recipes of the forge and the smith can be made");
			p.getInventory().clearContent();
			for (Cost cost : ((GearRecipe) all.stream().filter(h -> h.id().identifier().getPath().equals("quill_blade")).findFirst().orElseThrow().value()).costs()) {
				p.getInventory().add(new ItemStack(cost.any().getFirst(), cost.count()));
			}
			MasterSmith.open(p, false);
		});
		context.waitTicks(5);
		context.takeScreenshot("tier_forge");
		game.getServer().runOnServer(s -> MasterSmith.open(player(s), true));
		context.waitTicks(5);
		PlayTest.click(context, "Craft");
		context.waitTicks(5);
		context.takeScreenshot("tier_smith_craft");
		context.runOnClient(mc -> mc.setScreen(null));
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.level().setBlockAndUpdate(p.blockPosition().offset(0, 0, 2), ModBlocks.REINFORCING_FORGE.defaultBlockState());
			p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), Set.of(), 0, 35, true);
		});
		context.waitTicks(10);
		context.getInput().pressMouse(1);
		context.waitTicks(10);
		context.takeScreenshot("tier_forge_button");
		PlayTest.click(context, "Gear");
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.screen != null && mc.screen.getClass().getSimpleName().equals("TierScreen")), "the button at the forge opens the list");
		context.runOnClient(mc -> mc.setScreen(null));
		// A win brings the material of the boss and sometimes the fragment.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.level().removeBlock(p.blockPosition().offset(0, 0, 2), false);
		});
	}

	private static final String[][] SHOWN = {{"iron_sword", "quill_blade", "falling_star"}, {"iron_spear", "lampkeepers_pike", "minute_hand"}, {"bow", "silent_bow", "fire_staff"}, {"coffin_lid", "willow_veil", "bookmark"}};

	private static void looks(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("time set midnight");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			Tier[] tiers = Tier.values();
			for (int row = 0; row < 4; row++) {
				for (int column = 0; column < 4; column++) {
					p.getInventory().setItem(9 * ((row + 1) % 4) + column, tiered(SHOWN[column % 4][row % 3], tiers[row]));
				}
				p.getInventory().setItem(9 * ((row + 1) % 4) + 5, tiered("iron_chestplate", tiers[row]));
				p.getInventory().setItem(9 * ((row + 1) % 4) + 6, tiered("bogmaw_chestplate", tiers[row]));
				p.getInventory().setItem(9 * ((row + 1) % 4) + 7, tiered("iron_sword", tiers[row]));
			}
			for (int i = 0; i < 4; i++) {
				ArmorStand stand = new ArmorStand(p.level(), p.getX() + 3 - i * 2, p.getY(), p.getZ() + 6.5);
				stand.setShowArms(true);
				stand.setYRot(180);
				stand.setYBodyRot(180);
				stand.setNoGravity(true);
				stand.setItemSlot(EquipmentSlot.HEAD, tiered("iron_helmet", tiers[i]));
				stand.setItemSlot(EquipmentSlot.CHEST, tiered("iron_chestplate", tiers[i]));
				stand.setItemSlot(EquipmentSlot.LEGS, tiered("iron_leggings", tiers[i]));
				stand.setItemSlot(EquipmentSlot.FEET, tiered("iron_boots", tiers[i]));
				stand.setItemSlot(EquipmentSlot.MAINHAND, tiered("iron_sword", tiers[i]));
				p.level().addFreshEntity(stand);
			}
		});
		context.waitTicks(20);
		context.takeScreenshot("tier_stands_night");
		game.getServer().runCommand("time set noon");
		context.waitTicks(20);
		context.takeScreenshot("tier_stands_day");
		context.runOnClient(mc -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
		for (int i = 0; i < 3; i++) {
			context.waitTicks(7);
			context.takeScreenshot("tier_inventory_" + i);
		}
		context.runOnClient(mc -> mc.setScreen(null));
		game.getServer().runOnServer(s -> player(s).level().getEntitiesOfClass(ArmorStand.class, player(s).getBoundingBox().inflate(20)).forEach(net.minecraft.world.entity.Entity::discard));
		for (Tier tier : Tier.values()) {
			game.getServer().runOnServer(s -> player(s).setItemSlot(EquipmentSlot.MAINHAND, tiered("iron_sword", tier)));
			context.waitTicks(15);
			context.takeScreenshot("tier_hand_" + tier.id());
		}
		// Strikes and the new moves.
		for (String weapon : List.of("iron_sword", "iron_spear", "fire_staff", "bow")) {
			game.getServer().runOnServer(s -> {
				GearTest.zombies(s).forEach(z -> z.discard());
				ServerPlayer p = player(s);
				p.setItemSlot(EquipmentSlot.MAINHAND, tiered(weapon, Tier.LEGENDARY));
				GearTest.zombie(p, 0, 6);
				GearTest.zombie(p, 1.5, 9);
			});
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(5);
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				if (weapon.contains("spear") || weapon.contains("sword")) {
					TierEffects.released(p, weapon.contains("spear") ? WeaponKind.SPEAR : WeaponKind.SWORD);
				} else {
					TierEffects.afterHit(p, GearTest.zombies(s).getFirst(), p.getMainHandItem(), true, false);
				}
			});
			for (int i = 0; i < 3; i++) {
				context.waitTicks(3);
				context.takeScreenshot("tier_move_" + weapon + "_" + i);
			}
			context.waitTicks(40);
			game.getServer().runOnServer(s -> check(GearTest.zombies(s).stream().anyMatch(z -> z.getHealth() < z.getMaxHealth()), "the Legendary move of a " + weapon + " hits: " + GearTest.zombies(s).stream().map(z -> z.getHealth()).toList()));
		}
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		game.getServer().runOnServer(s -> {
			GearTest.zombies(s).forEach(z -> z.discard());
			ServerPlayer p = player(s);
			for (int i = 0; i < 4; i++) {
				ItemEntity item = new ItemEntity(p.level(), p.getX() + 3 - i * 2, p.getY() + 0.3, p.getZ() + 5, tiered("falling_star", Tier.values()[i]));
				item.setPickUpDelay(400);
				item.setDeltaMovement(0, 0, 0);
				p.level().addFreshEntity(item);
			}
		});
		context.waitTicks(30);
		context.takeScreenshot("tier_drop");
		game.getServer().runOnServer(s -> check(true, "looks are done"));
	}
}
