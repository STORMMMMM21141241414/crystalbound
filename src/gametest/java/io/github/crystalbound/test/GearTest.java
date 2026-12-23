package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.Sporeling;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.gear.GearEffects;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

	static ItemStack stack(String name) {
		ItemStack stack = new ItemStack(ModItems.byName(name));
		check(!stack.isEmpty(), name + " exists");
		return stack;
	}

	static void wear(ServerPlayer p, String set) {
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < 4; i++) {
			p.setItemSlot(slots[i], set == null ? ItemStack.EMPTY : stack(set + "_" + PARTS[i]));
		}
	}

	/** A full set and two accessories, for pictures of the inventory. */
	static void dress(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			wear(player(s), "bogmaw");
			Accessories.set(player(s), 0, stack("halo_shard"));
			Accessories.set(player(s), 1, stack("lantern_rod"));
		});
	}

	/** It stands still, but can be pushed. */
	static Zombie zombie(ServerPlayer p, double x, double z) {
		Zombie zombie = EntityType.ZOMBIE.create(p.level(), EntitySpawnReason.COMMAND);
		zombie.setPos(p.getX() + x, p.getY(), p.getZ() + z);
		p.level().addFreshEntity(zombie);
		zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
		zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
		zombie.setHealth(zombie.getMaxHealth());
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
		return zombie;
	}

	static List<Zombie> zombies(MinecraftServer server) {
		return player(server).level().getEntitiesOfClass(Zombie.class, player(server).getBoundingBox().inflate(30));
	}

	static void clear(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			zombies(s).forEach(z -> z.discard());
			player(s).setHealth(player(s).getMaxHealth());
			player(s).setDeltaMovement(Vec3.ZERO);
		});
	}

	/** GEAR=first or later runs only a part. */
	@Override
	public void runTest(ClientGameTestContext context) {
		String part = System.getenv().getOrDefault("GEAR", "all");
		if (!part.equals("later")) {
			first(context);
		}
		if (!part.equals("first")) {
			try (TestSingleplayerContext game = context.worldBuilder().create()) {
				prepare(context, game);
				laterRecipes(game);
				laterSets(context, game);
				laterRelics(context, game);
				laterWeapons(context, game);
				shields(context, game);
			}
		}
	}

	static void prepare(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getClientLevel().waitForChunksRender();
		game.getServer().runCommand("time set noon");
		game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runOnServer(s -> player(s).teleportTo(player(s).level(), 0.5, player(s).getY(), 0.5, Set.of(), 0, 0, true));
		context.waitTicks(20);
	}

	private void first(ClientGameTestContext context) {
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			prepare(context, game);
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
			player(s).setItemInHand(InteractionHand.MAIN_HAND, stack("lantern_rod"));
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
			p.setItemInHand(InteractionHand.MAIN_HAND, stack("tonguelash"));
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
			check(now > 1.2 && now < distance[0] - 0.5, "Tonguelash pulls: " + distance[0] + " -> " + now);
		});
		// Nightbolt
		clear(game);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemInHand(InteractionHand.MAIN_HAND, stack("nightbolt"));
			zombie(p, 0, 2);
			zombie(p, 1.5, 5.5);
		});
		context.waitTicks(25);
		for (int i = 0; i < 3; i++) {
			boolean last = i == 2;
			// Each hit pushes it away.
			game.getServer().runOnServer(s -> {
				var near = zombies(s).stream().min(java.util.Comparator.comparingDouble(z -> z.distanceTo(player(s)))).orElseThrow();
				near.setPos(player(s).getX(), player(s).getY(), player(s).getZ() + 2);
				near.setDeltaMovement(Vec3.ZERO);
				check(!last || zombies(s).stream().anyMatch(z -> z != near && z.getHealth() == z.getMaxHealth()), "the first two hits strike only one");
			});
			context.waitTicks(8);
			context.getInput().pressMouse(0);
			context.waitTicks(8);
			game.getServer().runOnServer(s -> System.out.println("[gear] " + zombies(s).stream().map(z -> z.getHealth() + "/" + z.getMaxHealth() + " " + z.position().subtract(player(s).position())).toList() + " combo " + Combat.fighter(player(s)).combo));
		}
		context.takeScreenshot("nightbolt");
		game.getServer().runOnServer(s -> check(zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth() - 1), "Nightbolt strikes both with the third"));
		// Daybreak
		clear(game);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemInHand(InteractionHand.MAIN_HAND, stack("daybreak"));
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

	// ---- The eight bosses in between ----
	private static final String[][] LATER = {{"shriek", "echobow", "silent_chime", "sounding_membrane"}, {"ash_king", "crownbrand", "living_slag", "slag_crown_spike"},
			{"matron", "sporecaller", "spore_child", "matron_veil"}, {"weaver", "shardweaver", "sixth_eye", "shardsilk"}, {"colossus", "bonepillar", "still_heart", "titan_vertebra"},
			{"drowned_keep", "keeptide", "tiny_temple", "temple_shell"}, {"tusk", "hrimtusk", "frozen_breath", "glacier_ivory"}, {"hollow", "gazebreaker", "fifth_hand", "hollow_iris"}};

	private static void craft(MinecraftServer s, String name, int width, ItemStack... items) {
		CraftingInput input = CraftingInput.of(width, items.length / width, List.of(items));
		var found = s.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, s.overworld());
		check(found.isPresent() && Gear.is(found.get().value().assemble(input), name), "recipe for " + name);
	}

	private static void laterRecipes(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ItemStack crown = stack("crown_fragment");
			ItemStack none = ItemStack.EMPTY;
			for (String[] boss : LATER) {
				ItemStack m = stack(boss[3]);
				stack(boss[2]);
				craft(s, boss[1], 3, m, m, m, m, crown, m, m, m, m);
				craft(s, boss[0] + "_chestplate", 3, m, none, m, m, crown, m, m, none, m);
			}
			for (String[] shield : new String[][] {{"slag_bulwark", "slag_crown_spike"}, {"temple_gate", "temple_shell"}, {"ivory_wall", "glacier_ivory"}}) {
				ItemStack m = stack(shield[1]);
				craft(s, shield[0], 3, m, m, m, m, crown, m, none, m, none);
			}
		});
	}

	/** What a blow of ten takes from an enemy. */
	static float blow(ServerPlayer p, LivingEntity enemy) {
		enemy.setHealth(enemy.getMaxHealth());
		enemy.invulnerableTime = 0;
		enemy.hurtServer(p.level(), p.damageSources().playerAttack(p), 10);
		return enemy.getMaxHealth() - enemy.getHealth();
	}

	static float bite(ServerPlayer p, LivingEntity enemy, float damage) {
		float before = p.getHealth();
		p.invulnerableTime = 0;
		p.hurtServer(p.level(), p.damageSources().mobAttack(enemy), damage);
		return before - p.getHealth();
	}

	static void hands(ServerPlayer p, String main) {
		p.getInventory().clearContent();
		p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		p.setItemInHand(InteractionHand.MAIN_HAND, main == null ? ItemStack.EMPTY : stack(main));
		p.getInventory().add(new ItemStack(Items.ARROW, 20));
	}

	private static boolean near(double a, double b) {
		return Math.abs(a / b - 1) < 0.03;
	}

	private static void laterSets(ClientGameTestContext context, TestSingleplayerContext game) {
		for (String[] boss : LATER) {
			game.getServer().runOnServer(s -> {
				hands(player(s), null);
				wear(player(s), boss[0]);
				check(Gear.fullSet(player(s)).equals(boss[0]), "all four parts of " + boss[0]);
			});
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(15);
			context.takeScreenshot("set_" + boss[0]);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				Zombie z = zombie(p, 0, 2);
				Combat.fighter(p).dodgedAt = -1000;
				switch (boss[0]) {
					case "shriek" -> {
						GearEffects.dodged(p, Combat.fighter(p));
						check(z.getHealth() < z.getMaxHealth() && z.getDeltaMovement().z > 0.2, "a dodge shrieks");
					}
					case "ash_king" -> {
						bite(p, z, 2);
						check(z.isOnFire(), "whoever bites burns");
					}
					case "matron" -> {
						p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
						p.setHealth(10);
						Combat.fighter(p).combo = 0;
						z.setHealth(1);
						z.invulnerableTime = 0;
						z.hurtServer(p.level(), p.damageSources().playerAttack(p), 10);
						check(p.getHealth() >= 14, "a victory heals: " + p.getHealth());
					}
					case "weaver" -> {
						float normal = blow(p, z);
						z.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100));
						float slowed = blow(p, z);
						check(near(slowed / normal, 1.15), "more damage to slowed enemies: " + normal + " " + slowed);
					}
					case "colossus" -> check(p.getMaxHealth() >= 26 && p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1, "three hearts more");
					case "drowned_keep" -> check(GearEffects.posture(p) < 0.7, "blocking is easier");
					case "tusk" -> { }
					case "hollow" -> {
						float normal = blow(p, z);
						Combat.fighter(p).dodgedAt = p.tickCount;
						float after = blow(p, z);
						check(near(after / normal, 1.35), "more damage after a dodge: " + normal + " " + after);
					}
					default -> throw new AssertionError(boss[0]);
				}
			});
			if (boss[0].equals("matron")) {
				context.waitTicks(12);
				game.getServer().runOnServer(s -> check(!player(s).hasEffect(MobEffects.POISON), "poison does nothing"));
			}
			if (boss[0].equals("tusk")) {
				game.getServer().runOnServer(s -> {
					// That empties the armour slots as well.
					hands(player(s), "crownbrand");
					wear(player(s), "tusk");
				});
				combo(context, game, 3);
				game.getServer().runOnServer(s -> check(zombies(s).getFirst().hasEffect(MobEffects.SLOWNESS), "the third hit freezes: " + state(s) + " combo " + Combat.fighter(player(s)).combo + " set " + Gear.fullSet(player(s))));
			}
			clear(game);
		}
		game.getServer().runOnServer(s -> wear(player(s), null));
		context.waitTicks(12);
		game.getServer().runOnServer(s -> check(player(s).getMaxHealth() == 20 && player(s).getHealth() <= 20, "the hearts go with the set"));
	}

	static void relic(ServerPlayer p, String id) {
		p.setAttached(ModAttachments.ACCESSORIES, List.of());
		Accessories.set(p, 0, stack(id));
	}

	private static void laterRelics(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			hands(p, null);
			Zombie z = zombie(p, 0, 3);
			relic(p, "silent_chime");
			check(!Combat.hidden(p), "everybody hears the player");
			GearEffects.dodged(p, Combat.fighter(p));
			check(Combat.hidden(p), "nobody after a dodge");
			relic(p, "living_slag");
			check(GearEffects.recovery(p) == 2, "posture comes back faster");
			relic(p, "sixth_eye");
			float least = 1000;
			float most = 0;
			for (int i = 0; i < 12; i++) {
				z.setPos(p.getX() + Math.cos(i * Math.PI / 6) * 2, p.getY(), p.getZ() + Math.sin(i * Math.PI / 6) * 2);
				float lost = blow(p, z);
				least = Math.min(least, lost);
				most = Math.max(most, lost);
			}
			check(near(most / least, 1.25), "one side is weak: " + least + " " + most);
			relic(p, "still_heart");
			p.setHealth(20);
			bite(p, z, 1000);
			check(p.isAlive() && p.getHealth() == 1, "the Still Heart beats once more");
			check(p.getCooldowns().isOnCooldown(stack("still_heart")), "and then rests");
			p.setHealth(20);
			relic(p, "tiny_temple");
			check(bite(p, z, 5) == 0, "the temple takes a hit");
			check(bite(p, z, 5) > 3, "but only one");
			relic(p, "frozen_breath");
			z.removeAllEffects();
			bite(p, z, 1);
			check(z.hasEffect(MobEffects.SLOWNESS), "whoever bites freezes");
			relic(p, "fifth_hand");
			check(Accessories.open(p) == 3, "a third slot");
		});
		// Until the enemy sees the player again.
		context.waitTicks(80);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Zombie z = zombies(s).getFirst();
			relic(p, "spore_child");
			z.setPos(p.getX(), p.getY(), p.getZ() + 6);
			z.setTarget(p);
			bite(p, z, 1);
			check(p.level().getEntitiesOfClass(Sporeling.class, p.getBoundingBox().inflate(5)).size() == 1, "a child appears");
		});
		context.waitTicks(15);
		context.takeScreenshot("spore_child");
		game.getServer().runOnServer(s -> check(zombies(s).getFirst().getTarget() instanceof Sporeling, "and draws the enemy: " + zombies(s).getFirst().getTarget()));
		context.waitTicks(210);
		game.getServer().runOnServer(s -> {
			check(player(s).level().getEntitiesOfClass(Sporeling.class, player(s).getBoundingBox().inflate(20), e -> e.isAlive()).isEmpty(), "and leaves");
			player(s).setAttached(ModAttachments.ACCESSORIES, List.of());
		});
		clear(game);
	}

	/** Full hits against the nearest enemy, which is always put back in front of the player. */
	static void combo(ClientGameTestContext context, TestSingleplayerContext game, int hits) {
		game.getServer().runOnServer(s -> Combat.fighter(player(s)).combo = 0);
		context.waitTicks(25);
		for (int i = 0; i < hits; i++) {
			hit(context, game);
		}
	}

	/** One more hit of the same combo. */
	static void hit(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			Zombie z = zombies(s).stream().min(java.util.Comparator.comparingInt(Zombie::getId)).orElseThrow();
			z.setPos(player(s).getX(), player(s).getY(), player(s).getZ() + 2);
			z.setDeltaMovement(Vec3.ZERO);
		});
		context.waitTicks(10);
		context.getInput().pressMouse(0);
		context.waitTicks(8);
	}

	static void heavy(ClientGameTestContext context) {
		context.waitTicks(10);
		context.getInput().holdMouse(0);
		context.waitTicks(22);
		context.getInput().releaseMouse(0);
	}

	static String state(MinecraftServer s) {
		return zombies(s).stream().map(z -> z.getHealth() + "/" + z.getMaxHealth() + " " + z.position().subtract(player(s).position()) + z.getActiveEffects()).toList().toString();
	}

	private static void laterWeapons(ClientGameTestContext context, TestSingleplayerContext game) {
		for (String weapon : new String[] {"echobow", "shardweaver", "sporecaller", "gazebreaker", "hrimtusk"}) {
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				hands(p, weapon);
				if (weapon.equals("hrimtusk")) {
					zombie(p, 0, 4);
					zombie(p, 2.6, 5.5);
				} else if (weapon.equals("gazebreaker")) {
					zombie(p, 0, 6);
					zombie(p, 0.4, 13);
				} else {
					zombie(p, 0, 7);
					zombie(p, 2.4, 7.5);
				}
			});
			heavy(context);
			context.waitTicks(6);
			context.takeScreenshot("heavy_" + weapon);
			context.waitTicks(8);
			game.getServer().runOnServer(s -> {
				check(zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth() - 1), weapon + " reaches both: " + state(s));
				check(!weapon.equals("shardweaver") && !weapon.equals("hrimtusk") || zombies(s).stream().allMatch(z -> z.hasEffect(MobEffects.SLOWNESS)), weapon + " slows both: " + state(s));
				player(s).teleportTo(player(s).level(), 0.5, player(s).getY(), 0.5, Set.of(), 0, 0, true);
			});
			clear(game);
		}
		for (String weapon : new String[] {"crownbrand", "keeptide", "bonepillar"}) {
			game.getServer().runOnServer(s -> {
				hands(player(s), weapon);
				zombie(player(s), 0, 2);
				zombie(player(s), weapon.equals("keeptide") ? -3 : 0.3, weapon.equals("keeptide") ? -1 : 5);
			});
			combo(context, game, 2);
			game.getServer().runOnServer(s -> check(zombies(s).stream().anyMatch(z -> z.getHealth() == z.getMaxHealth()), "two hits with " + weapon + " are usual ones: " + state(s)));
			context.waitTicks(5);
			game.getServer().runOnServer(s -> zombies(s).stream().min(java.util.Comparator.comparingInt(Zombie::getId)).orElseThrow().setPos(player(s).position().add(0, 0, 2)));
			context.waitTicks(8);
			context.getInput().pressMouse(0);
			context.waitTicks(4);
			context.takeScreenshot("third_" + weapon);
			game.getServer().runOnServer(s -> {
				check(zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth() - 1), "the third with " + weapon + " reaches both: " + state(s) + " combo " + Combat.fighter(player(s)).combo);
				check(!weapon.equals("crownbrand") || zombies(s).stream().allMatch(z -> z.isOnFire()), "and burns them");
				check(!weapon.equals("bonepillar") || zombies(s).stream().anyMatch(z -> z.getY() > player(s).getY() + 0.3), "and throws them up: " + state(s));
			});
			clear(game);
		}
	}

	private static void shields(ClientGameTestContext context, TestSingleplayerContext game) {
		for (String shield : new String[] {"slag_bulwark", "temple_gate", "ivory_wall"}) {
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				hands(p, "crownbrand");
				p.setItemInHand(InteractionHand.OFF_HAND, stack(shield));
				zombie(p, 0, 2.5);
			});
			context.waitTicks(5);
			context.takeScreenshot("shield_" + shield);
			context.getInput().holdMouse(1);
			context.waitTicks(25);
			context.takeScreenshot("shield_" + shield + "_raised");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(3);
			context.takeScreenshot("shield_" + shield + "_worn");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				Zombie z = zombies(s).getFirst();
				check(p.isBlocking(), shield + " blocks");
				float lost = bite(p, z, 8);
				check(lost < 4, shield + " takes damage away: " + lost);
				if (shield.equals("slag_bulwark")) {
					check(Combat.fighter(p).slag > 4, "the Slag Bulwark keeps it: " + Combat.fighter(p).slag);
				}
				if (shield.equals("temple_gate")) {
					Combat.fighter(p).posture = 1;
					bite(p, z, 8);
					check(p.isUsingItem() && !p.getCooldowns().isOnCooldown(p.getOffhandItem()) && z.getHealth() < z.getMaxHealth(), "a wave comes instead of losing balance: " + state(s));
					Combat.fighter(p).posture = 1;
					bite(p, z, 8);
					check(!p.isUsingItem(), "but not twice");
				}
				if (shield.equals("ivory_wall")) {
					for (boolean first : new boolean[] {true, false}) {
						p.setHealth(20);
						p.invulnerableTime = 0;
						Boss boss = ModEntities.boss(BossKind.HRIMGARD).create(p.level(), EntitySpawnReason.COMMAND);
						boss.setPos(p.getX(), p.getY(), p.getZ() + 5);
						boss.strike(p.level(), p, 6, 0, true);
						check(p.getHealth() > 18 == first, "a red attack " + first + ": " + p.getHealth());
					}
				}
				p.setHealth(20);
			});
			context.getInput().releaseMouse(1);
			if (shield.equals("slag_bulwark")) {
				heavy(context);
				context.waitTicks(3);
				context.takeScreenshot("slag_bulwark_returned");
				game.getServer().runOnServer(s -> check(Combat.fighter(player(s)).slag == 0 && zombies(s).getFirst().isOnFire(), "a heavy hit gives it back"));
			}
			clear(game);
		}
		game.getServer().runOnServer(s -> hands(player(s), null));
	}
}
