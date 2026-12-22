package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.Gear;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.Vec3;

/** Wears and uses what bosses leave. */
public class GearTest implements FabricClientGameTest {
	private static final String[] SETS = {"bogmaw", "sunfire", "stormlord"};
	private static final String[] PARTS = {"helmet", "chestplate", "leggings", "boots"};

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static ItemStack stack(String name) {
		ItemStack stack = new ItemStack(ModItems.byName(name));
		check(!stack.isEmpty(), name + " exists");
		return stack;
	}

	private static void wear(ServerPlayer p, String set) {
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < 4; i++) {
			p.setItemSlot(slots[i], set == null ? ItemStack.EMPTY : stack(set + "_" + PARTS[i]));
		}
	}

	/** It stands still, but can be pushed. */
	private static Zombie zombie(ServerPlayer p, double x, double z) {
		Zombie zombie = EntityType.ZOMBIE.create(p.level(), EntitySpawnReason.COMMAND);
		zombie.setPos(p.getX() + x, p.getY(), p.getZ() + z);
		p.level().addFreshEntity(zombie);
		zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
		zombie.setHealth(zombie.getMaxHealth());
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		return zombie;
	}

	private static List<Zombie> zombies(MinecraftServer server) {
		return player(server).level().getEntitiesOfClass(Zombie.class, player(server).getBoundingBox().inflate(30));
	}

	private static void clear(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			zombies(s).forEach(z -> z.discard());
			player(s).setHealth(player(s).getMaxHealth());
			player(s).setDeltaMovement(Vec3.ZERO);
		});
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getClientLevel().waitForChunksRender();
			game.getServer().runCommand("time set noon");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("gamemode survival @a");
			game.getServer().runOnServer(s -> player(s).teleportTo(player(s).level(), 0.5, player(s).getY(), 0.5, Set.of(), 0, 0, true));
			context.waitTicks(20);
			recipes(game);
			slots(context, game);
			sets(context, game);
			relics(context, game);
			weapons(context, game);
			clear(game);
			save = game.getWorldSave();
		}
		try (TestSingleplayerContext game = save.open()) {
			context.waitTicks(40);
			game.getServer().runOnServer(s -> check(Accessories.wears(player(s), "halo_shard"), "accessories survive a world restart"));
			game.getServer().runOnServer(s -> player(s).kill(player(s).level()));
			context.waitTicks(20);
			context.runOnClient(mc -> mc.player.respawn());
			context.waitTicks(20);
			game.getServer().runOnServer(s -> check(player(s).isAlive() && Accessories.wears(player(s), "halo_shard"), "and death"));
		}
	}

	private static void recipes(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ItemStack m = stack("bog_maw_tongue");
			ItemStack crown = stack("crown_fragment");
			ItemStack none = ItemStack.EMPTY;
			for (var recipe : List.of(List.of("tonguelash", 3, m, m, m, m, crown, m, m, m, m), List.of("bogmaw_chestplate", 3, m, none, m, m, crown, m, m, none, m),
					List.of("bogmaw_helmet", 3, m, m, m, m, m, m), List.of("bogmaw_leggings", 2, m, m, m, m, m, m), List.of("bogmaw_boots", 3, m, none, m, m, none, m, m, none, m))) {
				int width = (int) recipe.get(1);
				List<ItemStack> items = recipe.stream().skip(2).map(i -> (ItemStack) i).toList();
				CraftingInput input = CraftingInput.of(width, items.size() / width, items);
				var found = s.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, s.overworld());
				check(found.isPresent() && Gear.is(found.get().value().assemble(input), (String) recipe.getFirst()), "recipe for " + recipe.getFirst());
			}
		});
	}

	private static void slots(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.getInventory().setItem(9, stack("lantern_rod"));
			p.getInventory().setItem(10, stack("halo_shard"));
			p.getInventory().setItem(11, stack("lantern_rod"));
			p.getInventory().setItem(12, stack("bolt_prong"));
			wear(p, "stormlord");
		});
		context.waitTicks(10);
		context.runOnClient(mc -> mc.setScreen(new InventoryScreen(mc.player)));
		context.waitTicks(5);
		context.runOnClient(mc -> {
			// By hand, then with shift.
			mc.gameMode.handleContainerInput(0, 9, 0, ContainerInput.PICKUP, mc.player);
			mc.gameMode.handleContainerInput(0, Accessories.FIRST_SLOT + 1, 0, ContainerInput.PICKUP, mc.player);
			mc.gameMode.handleContainerInput(0, 11, 0, ContainerInput.QUICK_MOVE, mc.player);
			mc.gameMode.handleContainerInput(0, 10, 0, ContainerInput.QUICK_MOVE, mc.player);
		});
		context.waitTicks(5);
		context.takeScreenshot("accessory_slots");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(Gear.is(Accessories.get(p, 1), "lantern_rod") && Gear.is(Accessories.get(p, 0), "halo_shard"), "accessories can be put on by hand and with shift");
			check(Accessories.get(p, 2).isEmpty() && p.getInventory().countItem(ModItems.byName("lantern_rod")) == 1, "the same one only once");
		});
		context.runOnClient(mc -> check(Accessories.wears(mc.player, "halo_shard") && Accessories.wears(mc.player, "lantern_rod"), "the client knows them, too"));
		context.runOnClient(mc -> mc.gameMode.handleContainerInput(0, Accessories.FIRST_SLOT + 1, 0, ContainerInput.QUICK_MOVE, mc.player));
		context.waitTicks(5);
		game.getServer().runOnServer(s -> check(Accessories.get(player(s), 1).isEmpty() && player(s).getInventory().countItem(ModItems.byName("lantern_rod")) == 2, "shift takes one off"));
		context.runOnClient(mc -> mc.player.closeContainer());
		game.getServer().runOnServer(s -> {
			player(s).getInventory().clearContent();
			player(s).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack("lantern_rod"));
		});
		context.waitTicks(5);
		context.getInput().pressMouse(1);
		context.waitTicks(5);
		game.getServer().runOnServer(s -> check(Accessories.wears(player(s), "lantern_rod") && player(s).getMainHandItem().isEmpty(), "a right click puts one on"));
		game.getServer().runCommand("gamemode creative @a");
		context.waitTicks(5);
		context.runOnClient(mc -> mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false)));
		context.waitTicks(5);
		context.runOnClient(mc -> mc.player.closeContainer());
		game.getServer().runCommand("gamemode survival @a");
		context.waitTicks(5);
	}

	private static void sets(ClientGameTestContext context, TestSingleplayerContext game) {
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		double[] speed = new double[1];
		game.getServer().runOnServer(s -> {
			wear(player(s), null);
			player(s).setAttached(ModAttachments.ACCESSORIES, List.of());
		});
		context.waitTicks(12);
		game.getServer().runOnServer(s -> speed[0] = player(s).getAttributeValue(Attributes.MOVEMENT_SPEED));
		for (int i = 0; i < 3; i++) {
			int n = i;
			game.getServer().runOnServer(s -> wear(player(s), SETS[n]));
			context.waitTicks(15);
			context.takeScreenshot("set_" + SETS[n]);
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				check(Gear.fullSet(p).equals(SETS[n]), "all four parts of " + SETS[n] + ", armour " + p.getArmorValue());
				check(p.getArmorValue() == (n == 0 ? 13 : 24), "as strong as five levels above");
				check((p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) > 0.3) == (n == 0), "Bogmaw holds the ground");
				check((p.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed[0] * 1.09) == (n == 2), "Stormlord is fast: " + p.getAttributeValue(Attributes.MOVEMENT_SPEED));
				float before = p.getHealth();
				p.invulnerableTime = 0;
				p.hurtServer(p.level(), p.damageSources().lava(), 4);
				check((p.getHealth() == before) == (n == 1), "Sunfire does not burn");
				p.setHealth(p.getMaxHealth());
			});
		}
		game.getServer().runOnServer(s -> {
			player(s).setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
			check(Gear.fullSet(player(s)).isEmpty(), "three parts are not enough");
		});
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		context.waitTicks(12);
		game.getServer().runOnServer(s -> check(Math.abs(player(s).getAttributeValue(Attributes.MOVEMENT_SPEED) - speed[0]) < 1e-6, "and the bonus ends"));
	}

	private static void relics(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			wear(p, null);
			p.getInventory().clearContent();
			Accessories.set(p, 0, stack("lantern_rod"));
			ServerLevel level = p.level();
			ItemEntity item = new ItemEntity(level, p.getX() + 6, p.getY() + 0.5, p.getZ(), new ItemStack(Items.EMERALD), 0, 0, 0);
			item.setDefaultPickUpDelay();
			level.addFreshEntity(item);
		});
		context.waitTicks(50);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(p.getInventory().countItem(Items.EMERALD) == 1, "the Lantern Rod draws loot");
			Accessories.set(p, 0, stack("halo_shard"));
			p.setHealth(5);
			p.invulnerableTime = 0;
			p.hurtServer(p.level(), p.damageSources().inFire(), 3);
			check(p.getHealth() == 7, "fire heals with the Halo Shard");
			Accessories.set(p, 1, stack("bolt_prong"));
			p.setAttached(ModAttachments.FOCUS, 0);
			p.setHealth(p.getMaxHealth());
			p.invulnerableTime = 0;
			p.hurtServer(p.level(), p.damageSources().lightningBolt(), 1);
			check(p.getAttachedOrElse(ModAttachments.FOCUS, 0) >= 50, "lightning fills the focus");
		});
	}

	private static void weapons(ClientGameTestContext context, TestSingleplayerContext game) {
		// Tonguelash
		context.runOnClient(mc -> System.out.println("[gear] " + mc.screen + " " + mc.options.getCameraType()));
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setHealth(p.getMaxHealth());
			p.getInventory().clearContent();
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack("tonguelash"));
			zombie(p, 0, 4);
		});
		context.waitTicks(25);
		double[] distance = new double[1];
		for (int i = 0; i < 3; i++) {
			// Each hit pushes it away.
			game.getServer().runOnServer(s -> {
				LivingEntity z = zombies(s).getFirst();
				z.setPos(player(s).getX(), player(s).getY(), player(s).getZ() + 4);
				z.setDeltaMovement(Vec3.ZERO);
				distance[0] = z.distanceTo(player(s));
			});
			context.waitTicks(8);
			if (i == 0) {
				context.takeScreenshot("tonguelash");
			}
			context.getInput().pressMouse(0);
			context.waitTicks(10);
			game.getServer().runOnServer(s -> System.out.println("[gear] " + zombies(s).getFirst().getHealth() + " " + zombies(s).getFirst().position() + " " + player(s).position() + " " + player(s).getYRot() + " " + player(s).getXRot() + " combo " + Combat.fighter(player(s)).combo));
		}
		game.getServer().runOnServer(s -> {
			double now = zombies(s).getFirst().distanceTo(player(s));
			check(now < distance[0] - 0.5, "Tonguelash pulls: " + distance[0] + " -> " + now);
		});
		// Nightbolt
		clear(game);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack("nightbolt"));
			zombie(p, 0, 2);
			zombie(p, 1.5, 5.5);
		});
		context.waitTicks(25);
		float[] other = new float[1];
		for (int i = 0; i < 3; i++) {
			if (i == 2) {
				game.getServer().runOnServer(s -> {
					var near = zombies(s).stream().min(java.util.Comparator.comparingDouble(z -> z.distanceTo(player(s)))).orElseThrow();
					near.setPos(player(s).getX(), player(s).getY(), player(s).getZ() + 2);
					other[0] = zombies(s).stream().filter(z -> z != near).findFirst().orElseThrow().getHealth();
					check(other[0] == zombies(s).getFirst().getMaxHealth(), "the first two hits strike only one");
				});
				context.waitTicks(8);
			}
			context.getInput().pressMouse(0);
			context.waitTicks(i == 1 ? 5 : 13);
			game.getServer().runOnServer(s -> System.out.println("[gear] " + zombies(s).stream().map(z -> z.getHealth() + "/" + z.getMaxHealth() + " " + z.position().subtract(player(s).position())).toList() + " combo " + Combat.fighter(player(s)).combo));
		}
		context.takeScreenshot("nightbolt");
		game.getServer().runOnServer(s -> check(zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth() - 1), "Nightbolt strikes both with the third"));
		// Daybreak
		clear(game);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack("daybreak"));
			p.getInventory().add(new ItemStack(Items.ARROW, 20));
			zombie(p, 0, 7);
			zombie(p, 2, 7.5);
		});
		context.waitTicks(10);
		context.getInput().holdMouse(1);
		context.waitTicks(25);
		context.takeScreenshot("daybreak_drawn");
		context.getInput().releaseMouse(1);
		context.waitTicks(15);
		game.getServer().runOnServer(s -> check(zombies(s).stream().filter(z -> z.getHealth() < z.getMaxHealth()).count() == 1 && zombies(s).stream().noneMatch(z -> z.isOnFire()), "a normal arrow hits one"));
		game.getServer().runOnServer(s -> zombies(s).forEach(z -> z.setHealth(z.getMaxHealth())));
		context.getInput().holdMouse(0);
		context.waitTicks(20);
		context.getInput().releaseMouse(0);
		context.waitTicks(8);
		context.takeScreenshot("daybreak");
		context.waitTicks(7);
		game.getServer().runOnServer(s -> check(zombies(s).stream().allMatch(z -> z.isOnFire() && z.getHealth() < z.getMaxHealth()), "a heavy one burns both: " + zombies(s).stream().map(z -> z.getHealth() + " " + z.isOnFire()).toList()));
	}
}
