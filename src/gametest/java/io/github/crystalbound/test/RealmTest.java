package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Loot;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModData;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.realm.PileRecipe;
import io.github.crystalbound.realm.Realms;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** The new biomes: how they look, who lives there, what can be made of it. REALM=craft, gear or the name of a biome runs only that part. */
public class RealmTest implements FabricClientGameTest {
	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static ItemStack stack(String name, int count) {
		return GearTest.stack(name).copyWithCount(count);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String part = System.getenv().getOrDefault("REALM", "all");
		if (part.equals("all") || part.equals("craft") || part.equals("gear")) {
			try (TestSingleplayerContext game = context.worldBuilder().create()) {
				GearTest.prepare(context, game);
				if (!part.equals("gear")) {
					loot(game);
					scroll(context, game);
					craft(context, game);
					crafter(context, game);
				}
				if (!part.equals("craft")) {
					sets(context, game);
					relics(context, game);
					weapons(context, game);
				}
			}
		}
		for (Realms.Realm realm : Realms.ALL) {
			if (part.equals("all") || part.equals(realm.id())) {
				try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).create()) {
					if (realm.ground().cave()) {
						RealmATest.cave(context, game, realm);
					} else {
						visit(context, game, realm);
					}
				}
			}
		}
	}

	private static void loot(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			RandomSource random = RandomSource.create(7);
			for (Realms.Realm realm : Realms.ALL) {
				for (String id : io.github.crystalbound.ModEntities.PALS.stream().map(t -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath()).filter(i -> realm.id().equals(ModData.species(i).realm())).toList()) {
					var species = ModData.species(id);
					int part = 0;
					int pristine = 0;
					int foreign = 0;
					for (int i = 0; i < 2000; i++) {
						for (ItemStack stack : Loot.roll(species, 5, 0, random)) {
							String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
							part += name.equals(species.part()) ? 1 : 0;
							pristine += name.equals("pristine_" + species.part()) ? 1 : 0;
							foreign += Realms.ALL.stream().anyMatch(o -> o != realm && (o.parts().contains(name) || o.material().equals(name))) ? 1 : 0;
						}
					}
					check(part > 600 && pristine > 4 && pristine < part && foreign == 0, id + " leaves its part: " + part + ", pristine " + pristine);
				}
			}
		});
	}

	private static void scroll(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			for (Realms.Realm realm : Realms.ALL) {
				check(!Progression.get(p).packs().contains(realm.id()), realm.id() + " is not known yet");
				p.setItemInHand(InteractionHand.MAIN_HAND, stack(realm.id() + "_scroll", 2));
				p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
				check(Progression.get(p).packs().contains(realm.id()) && p.getMainHandItem().getCount() == 1, "a scroll teaches " + realm.id());
				p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
				check(p.getMainHandItem().getCount() == 1, "a second one is not wasted");
			}
			p.getInventory().clearContent();
		});
		context.waitTicks(5);
	}

	private static RecipeHolder<?> recipe(MinecraftServer s, String id) {
		return s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Crystalbound.id(id))).orElseThrow();
	}

	private static void craft(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			var piles = ((PileRecipe) recipe(s, "parasol_saber").value()).piles();
			for (var pile : piles) {
				p.getInventory().add(new ItemStack(pile.item().items().findFirst().orElseThrow(), pile.count() + 1));
			}
			p.level().setBlockAndUpdate(p.blockPosition().north(2), Blocks.CRAFTING_TABLE.defaultBlockState());
			p.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, who) -> new CraftingMenu(id, inventory, ContainerLevelAccess.create(p.level(), p.blockPosition().north(2))),
					net.minecraft.network.chat.Component.literal("Crafting")));
		});
		context.waitTicks(10);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			CraftingMenu menu = (CraftingMenu) p.containerMenu;
			menu.handlePlacement(false, false, recipe(s, "parasol_saber"), p.level(), p.getInventory());
			check(Gear.is(menu.getSlot(0).getItem(), "parasol_saber"), "the recipe book lays out piles");
			check(menu.getSlot(1).getItem().getCount() == 8, "each in one slot: " + menu.getSlot(1).getItem());
		});
		context.waitTicks(10);
		context.takeScreenshot("pile_recipe");
		game.getServer().runOnServer(s -> {
			// One item less is not enough.
			CraftingMenu menu = (CraftingMenu) player(s).containerMenu;
			menu.getSlot(1).remove(1);
			menu.broadcastChanges();
			check(menu.getSlot(0).getItem().isEmpty(), "seven of eight are too few");
			menu.handlePlacement(false, false, recipe(s, "parasol_saber"), player(s).level(), player(s).getInventory());
		});
		context.waitTicks(5);
		context.runOnClient(mc -> mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, 0, 0, ContainerInput.QUICK_MOVE, mc.player));
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(p.getInventory().countItem(ModItems.byName("parasol_saber")) == 1, "one saber");
			int left = p.containerMenu.getItems().stream().filter(i -> i.is(ModItems.byName("drift_parasol"))).mapToInt(ItemStack::getCount).sum();
			check(left <= 1, "the whole pile is used, left " + left);
			// Without the ingredients the book shows what is missing.
			var action = ((RecipeBookMenu) p.containerMenu).handlePlacement(false, false, recipe(s, "wick_wand"), p.level(), p.getInventory());
			check(action == RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE, "what is missing is only shown");
			var shown = recipe(s, "wick_wand");
			s.getRecipeManager().listDisplaysForRecipe((ResourceKey) shown.id(), entry ->
					p.connection.send(new net.minecraft.network.protocol.game.ClientboundPlaceGhostRecipePacket(p.containerMenu.containerId, entry.display())));
		});
		context.waitTicks(10);
		context.takeScreenshot("pile_ghost");
		context.runOnClient(mc -> mc.player.closeContainer());
		context.waitTicks(5);
	}

	private static void crafter(ClientGameTestContext context, TestSingleplayerContext game) {
		AtomicReference<BlockPos> at = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			at.set(p.blockPosition().offset(12, 0, 0));
			p.level().setBlockAndUpdate(at.get(), Blocks.CRAFTER.defaultBlockState());
			CrafterBlockEntity crafter = (CrafterBlockEntity) p.level().getBlockEntity(at.get());
			// As if somebody who knows the recipe had opened it.
			crafter.setAttached(io.github.crystalbound.ModAttachments.OPERATOR_PACKS, Set.of("*"));
			var piles = ((PileRecipe) recipe(s, "parasol_saber").value()).piles();
			for (int i = 0; i < piles.size(); i++) {
				crafter.setItem(i, new ItemStack(piles.get(i).item().items().findFirst().orElseThrow(), piles.get(i).count()));
			}
			p.level().setBlockAndUpdate(at.get().below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
		});
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			ServerLevel level = player(s).level();
			CrafterBlockEntity crafter = (CrafterBlockEntity) level.getBlockEntity(at.get());
			long sabers = level.getEntitiesOfClass(ItemEntity.class, new AABB(at.get()).inflate(6), i -> Gear.is(i.getItem(), "parasol_saber")).size();
			check(sabers == 1 && crafter.isEmpty(), "a crafter uses whole piles, too: " + sabers + ", empty " + crafter.isEmpty());
			level.setBlockAndUpdate(at.get(), Blocks.AIR.defaultBlockState());
			level.setBlockAndUpdate(at.get().below(), Blocks.GRASS_BLOCK.defaultBlockState());
		});
	}

	private static void sets(ClientGameTestContext context, TestSingleplayerContext game) {
		double[] usual = new double[1];
		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), null);
			usual[0] = player(s).getSpeed();
		});
		for (String set : new String[] {"whisper", "lantern", "fenwalker", "riverbound", "petalguard", "steppe", "tidesong", "resonance", "moonsnow", "origami", "hexbound", "antlerguard"}) {
			game.getServer().runOnServer(s -> GearTest.wear(player(s), set));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(25);
			context.takeScreenshot("set_" + set);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				check(Gear.fullSet(p).equals(set), "all four parts of " + set);
				Zombie z = GearTest.zombie(p, 0, 4);
				boolean faster = p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) > usual[0] * 1.04;
				check(faster == set.equals("whisper"), set + " and speed on grass");
				check(p.level().getBlockState(BlockPos.containing(p.getEyePosition())).is(ModBlocks.GLOW) == set.equals("lantern"), set + " and light");
				check(p.getVisibilityPercent(z) < 0.7 == set.equals("fenwalker"), set + " and being seen: " + p.getVisibilityPercent(z));
			});
			GearTest.clear(game);
		}
		game.getServer().runCommand("weather rain");
		context.waitTicks(130);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.wear(p, "riverbound");
			check(GearEffects.cooldown(p, 200) == 180, "skills are ready earlier in the rain");
			GearTest.wear(p, "steppe");
			check(GearEffects.cooldown(p, 200) == 200, "but only with that set");
			p.setSprinting(true);
			check(GearEffects.hunger(p) == 0.5F, "sprinting makes less hungry");
			p.setSprinting(false);
			check(GearEffects.hunger(p) == 1, "walking does not");
			GearTest.wear(p, "petalguard");
			Zombie z = GearTest.zombie(p, 0, 2);
			Zombie far = GearTest.zombie(p, 0, 6);
			GearEffects.dodged(p, Combat.fighter(p));
			check(Combat.blinded(z) && !Combat.blinded(far), "petals blind those nearby");
		});
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(GearEffects.swimming(p) == 1 && !GearEffects.deaf(p), "petals do not help against water and sound");
			GearTest.wear(p, "tidesong");
			check(GearEffects.swimming(p) == 1.2F, "faster in water");
			GearTest.wear(p, "resonance");
			check(GearEffects.deaf(p), "sound does not push");
			GearTest.wear(p, "moonsnow");
			p.setTicksFrozen(100);
		});
		context.waitTicks(3);
		game.getServer().runOnServer(s -> check(player(s).getTicksFrozen() == 0, "no freezing: " + player(s).getTicksFrozen()));
		context.takeScreenshot("petal_dodge");
		game.getServer().runCommand("weather clear");
		GearTest.clear(game);
		BlockPos[] light = new BlockPos[1];
		game.getServer().runOnServer(s -> {
			GearTest.wear(player(s), "lantern");
			light[0] = BlockPos.containing(player(s).getEyePosition());
		});
		context.waitTicks(15);
		game.getServer().runOnServer(s -> GearTest.wear(player(s), null));
		context.waitTicks(40);
		game.getServer().runOnServer(s -> check(!player(s).level().getBlockState(light[0]).is(ModBlocks.GLOW), "the light goes out"));
	}

	private static void relics(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			long before = Progression.get(p).experience();
			Progression.addExperience(p, 20);
			long gained = Progression.get(p).experience() - before;
			GearTest.relic(p, "wish_locket");
			check(GearEffects.experience(p, 100) == 105 && gained == 20, "more experience with the Wish Locket");
			GearTest.relic(p, "guiding_lamp");
			p.level().setBlockAndUpdate(p.blockPosition().offset(3, 0, 6), Blocks.CHEST.defaultBlockState());
		});
		context.waitTicks(25);
		context.takeScreenshot("guiding_lamp");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.level().setBlockAndUpdate(p.blockPosition().offset(3, 0, 6), Blocks.AIR.defaultBlockState());
			p.level().setBlockAndUpdate(p.blockPosition().offset(-2, 0, 5), Blocks.STONE_PRESSURE_PLATE.defaultBlockState());
			GearTest.relic(p, "vigil_candle");
		});
		context.waitTicks(25);
		context.takeScreenshot("vigil_candle");
		GearTest.clear(game);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.level().setBlockAndUpdate(p.blockPosition().offset(-2, 0, 5), Blocks.AIR.defaultBlockState());
			GearTest.relic(p, "spring_band");
			p.igniteForSeconds(10);
			GearEffects.dodged(p, Combat.fighter(p));
			check(!p.isOnFire(), "a dodge puts out the fire");
			GearTest.relic(p, "khans_tooth");
			Zombie z = GearTest.zombie(p, 0, 3);
			p.setHealth(p.getMaxHealth());
			check(Math.abs(GearEffects.factor(p, z) - 1.05) < 1e-6, "more damage with full health");
			p.setHealth(10);
			check(GearEffects.factor(p, z) == 1, "but not when hurt");
			p.setHealth(p.getMaxHealth());
			int air = p.getMaxAirSupply();
			GearTest.relic(p, "pearl_diadem");
			check(p.getMaxAirSupply() == air + 600, "longer breath: " + air + " " + p.getMaxAirSupply());
			GearTest.relic(p, "echo_bell");
			check(GearEffects.dodgeFocus(p) == 5, "more focus for a dodge");
			GearTest.relic(p, "moon_locket");
			check(GearEffects.factor(p, z) == 1, "nothing special about it");
			z.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 100));
			check(Math.abs(GearEffects.factor(p, z) - 1.08) < 1e-6, "more damage to the slow");
			float[] healed = new float[2];
			for (int i = 0; i < 2; i++) {
				GearTest.relic(p, i == 0 ? "khans_tooth" : "spring_prayer");
				p.setHealth(10);
				var food = new net.minecraft.world.food.FoodData();
				food.setSaturation(5);
				for (int tick = 0; tick < 10; tick++) {
					food.tick(p);
				}
				healed[i] = p.getHealth() - 10;
			}
			check(healed[0] > 0 && Math.abs(healed[1] / healed[0] - 1.2) < 0.01, "food heals more: " + healed[0] + " " + healed[1]);
			p.setHealth(p.getMaxHealth());
			p.setAttached(io.github.crystalbound.ModAttachments.ACCESSORIES, List.of());
		});
	}

	private static void weapons(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "parasol_saber");
			GearTest.zombie(player(s), 0, 2);
		});
		context.waitTicks(5);
		context.takeScreenshot("weapon_parasol_saber");
		GearTest.combo(context, game, 3);
		game.getServer().runOnServer(s -> check(GearTest.zombies(s).getFirst().getY() > player(s).getY() + 0.8, "the third hit lifts: " + GearTest.state(s)));
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "masked_spear");
			GearTest.zombie(player(s), 0, 2);
		});
		context.waitTicks(5);
		context.takeScreenshot("weapon_masked_spear");
		float[] lost = new float[4];
		game.getServer().runOnServer(s -> GearTest.zombies(s).getFirst().setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET)));
		GearTest.combo(context, game, 2);
		game.getServer().runOnServer(s -> lost[0] = GearTest.zombies(s).getFirst().getHealth());
		GearTest.hit(context, game);
		game.getServer().runOnServer(s -> {
			Zombie z = GearTest.zombies(s).getFirst();
			float third = lost[0] - z.getHealth();
			float each = (z.getMaxHealth() - lost[0]) / 2;
			check(third > each * 1.5, "the third stab hits twice: " + each + " " + third);
		});
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "candlebrand");
			// The light hit that starts the charge must not push it away.
			GearTest.zombie(player(s), 0, 2).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		});
		GearTest.heavy(context);
		context.waitTicks(3);
		context.takeScreenshot("weapon_candlebrand");
		game.getServer().runOnServer(s -> {
			check(!GearTest.zombies(s).getFirst().isOnFire() && Combat.fighter(player(s)).candle == 5, "the heavy hit only lights the blade: " + GearTest.state(s) + Combat.fighter(player(s)).candle);
		});
		GearTest.clear(game);
		game.getServer().runOnServer(s -> GearTest.zombie(player(s), 0, 2));
		GearTest.combo(context, game, 1);
		game.getServer().runOnServer(s -> check(GearTest.zombies(s).getFirst().isOnFire(), "the next hit burns: " + GearTest.state(s)));
		GearTest.clear(game);

		moreWeapons(context, game);
		evenMoreWeapons(context, game);
		fourthBatch(context, game);
		for (String weapon : new String[] {"wick_wand", "rumor_bow", "lurebow"}) {
			game.getServer().runOnServer(s -> {
				GearTest.hands(player(s), weapon);
				GearTest.zombie(player(s), 0, 7);
				GearTest.zombie(player(s), weapon.equals("lurebow") ? 6 : 3, 7.5);
			});
			GearTest.heavy(context);
			context.waitTicks(6);
			context.takeScreenshot("weapon_" + weapon);
			context.waitTicks(10);
			game.getServer().runOnServer(s -> {
				List<Zombie> all = GearTest.zombies(s).stream().sorted(java.util.Comparator.comparingInt(Zombie::getId)).toList();
				String state = GearTest.state(s);
				check(all.getFirst().getHealth() < all.getFirst().getMaxHealth(), weapon + " hits: " + state);
				switch (weapon) {
					case "wick_wand" -> check(all.getFirst().isOnFire(), "the wand sets on fire: " + state);
					case "rumor_bow" -> check(all.getLast().getHealth() < all.getLast().getMaxHealth(), "the arrow jumps on: " + state);
					default -> check(all.getLast().getX() - player(s).getX() < 4.5, "the lure draws: " + state);
				}
			});
			GearTest.clear(game);
		}

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "candlebrand");
			player(s).setItemInHand(InteractionHand.OFF_HAND, stack("mask_buckler", 1));
			GearTest.zombie(player(s), 0, 2);
		});
		context.waitTicks(10);
		context.getInput().holdMouse(1);
		context.waitTicks(3);
		game.getServer().runOnServer(s -> {
			Zombie z = GearTest.zombies(s).getFirst();
			check(!Combat.blinded(z), "it sees");
			float hurt = GearTest.bite(player(s), z, 5);
			check(hurt == 0 && Combat.blinded(z), "a perfect block blinds: " + hurt);
			check(!z.canAttack(player(s)), "the blind attack nobody");
		});
		context.takeScreenshot("shield_mask_buckler");
		context.getInput().releaseMouse(1);
		context.waitTicks(62);
		game.getServer().runOnServer(s -> check(!Combat.blinded(GearTest.zombies(s).getFirst()), "not for ever"));
		GearTest.clear(game);
	}

	private static void moreWeapons(ClientGameTestContext context, TestSingleplayerContext game) {
		var reach = net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE;
		var speed = net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED;
		double[] usual = new double[2];
		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "ribbon_rapier");
			GearTest.zombie(player(s), 0, 2);
		});
		context.waitTicks(12);
		context.takeScreenshot("weapon_ribbon_rapier");
		game.getServer().runOnServer(s -> {
			usual[0] = player(s).getAttributeValue(reach);
			usual[1] = player(s).getAttributeValue(speed);
		});
		GearTest.combo(context, game, 2);
		game.getServer().runOnServer(s -> check(player(s).getAttributeValue(reach) > usual[0] + 1.4, "the third hit reaches farther: " + player(s).getAttributeValue(reach)));
		GearTest.hit(context, game);
		game.getServer().runOnServer(s -> check(player(s).getAttributeValue(reach) == usual[0], "only the third"));
		GearTest.clear(game);

		game.getServer().runOnServer(s -> GearTest.hands(player(s), "bloom_foil"));
		context.waitTicks(15);
		context.takeScreenshot("weapon_bloom_foil");
		game.getServer().runOnServer(s -> check(player(s).getAttributeValue(speed) > usual[1] * 1.15, "faster: " + usual[1] + " " + player(s).getAttributeValue(speed)));

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "sunwheel_spear");
			GearTest.zombie(player(s), 0, 2);
		});
		context.waitTicks(5);
		context.takeScreenshot("weapon_sunwheel_spear");
		GearTest.combo(context, game, 2);
		game.getServer().runOnServer(s -> check(!GearTest.zombies(s).getFirst().isOnFire(), "not yet"));
		GearTest.hit(context, game);
		game.getServer().runOnServer(s -> check(GearTest.zombies(s).getFirst().isOnFire(), "the third stab burns: " + GearTest.state(s)));
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "resin_blade");
			GearTest.zombie(player(s), 0, 2);
		});
		context.waitTicks(5);
		context.takeScreenshot("weapon_resin_blade");
		GearTest.combo(context, game, 1);
		game.getServer().runOnServer(s -> check(GearTest.zombies(s).getFirst().hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "resin slows: " + GearTest.state(s)));
		GearTest.clear(game);

		for (String weapon : new String[] {"river_crook", "honeyed_bow"}) {
			var friend = new net.minecraft.world.entity.animal.wolf.Wolf[1];
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				GearTest.hands(p, weapon);
				GearTest.zombie(p, 0, 6);
				friend[0] = net.minecraft.world.entity.EntityType.WOLF.create(p.level(), EntitySpawnReason.COMMAND);
				friend[0].snapTo(p.position().add(4, 0, 0));
				friend[0].setNoAi(true);
				friend[0].tame(p);
				p.level().addFreshEntity(friend[0]);
				friend[0].setHealth(5);
			});
			GearTest.heavy(context);
			context.waitTicks(8);
			context.takeScreenshot("weapon_" + weapon);
			context.waitTicks(8);
			game.getServer().runOnServer(s -> {
				Zombie z = GearTest.zombies(s).getFirst();
				check(z.getHealth() < z.getMaxHealth(), weapon + " hits: " + GearTest.state(s));
				check(friend[0].getHealth() > 5.5 == weapon.equals("river_crook"), weapon + " and a friend: " + friend[0].getHealth());
				check(z.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS) == weapon.equals("honeyed_bow"), weapon + " and honey: " + GearTest.state(s));
				friend[0].discard();
			});
			GearTest.clear(game);
		}

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "resin_blade");
			player(s).setItemInHand(InteractionHand.OFF_HAND, stack("keystone_shield", 1));
			check(!GearEffects.rooted(player(s)), "only while blocking");
		});
		context.getInput().holdMouse(1);
		context.waitTicks(12);
		context.takeScreenshot("shield_keystone");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
			p.knockback(2, 0, 1);
			check(GearEffects.rooted(p) && p.getDeltaMovement().horizontalDistance() < 0.01, "nothing pushes back: " + p.getDeltaMovement());
		});
		context.getInput().releaseMouse(1);
		context.waitTicks(5);
	}

	private static void evenMoreWeapons(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "siren_staff");
			GearTest.zombie(player(s), 0, 6);
		});
		GearTest.heavy(context);
		context.waitTicks(6);
		context.takeScreenshot("weapon_siren_staff");
		context.waitTicks(8);
		game.getServer().runOnServer(s -> check(GearTest.zombies(s).getFirst().hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "the staff slows: " + GearTest.state(s)));
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "foamlance");
			GearTest.zombie(player(s), 0, 2);
			GearTest.zombie(player(s), 0, -3);
		});
		GearTest.heavy(context);
		context.waitTicks(4);
		context.takeScreenshot("weapon_foamlance");
		context.waitTicks(6);
		game.getServer().runOnServer(s -> check(GearTest.zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth()), "the wave reaches those behind: " + GearTest.state(s)));
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "resonant_edge");
			Zombie first = GearTest.zombie(p, 0, 2);
			Zombie near = GearTest.zombie(p, 2.5, 3);
			Zombie far = GearTest.zombie(p, 0, 12);
			Combat.stagger(first, 40);
			GearEffects.broken(p, first);
			check(Combat.tickEnemy(near) && !Combat.tickEnemy(far), "the sound stuns those nearby");
		});
		context.waitTicks(3);
		context.takeScreenshot("weapon_resonant_edge");
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "flutebow");
			p.getInventory().add(new ItemStack(Items.ARROW, 8));
			for (int i = 0; i < 4; i++) {
				GearTest.zombie(p, 0, 4 + i * 1.5);
			}
		});
		context.getInput().lookAt(0, 0);
		context.getInput().holdMouse(1);
		context.waitTicks(30);
		context.takeScreenshot("weapon_flutebow");
		context.getInput().releaseMouse(1);
		context.waitTicks(15);
		game.getServer().runOnServer(s -> {
			long hurt = GearTest.zombies(s).stream().filter(z -> z.getHealth() < z.getMaxHealth()).count();
			check(hurt == 3, "through two and into the third: " + GearTest.state(s));
		});
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "crescent_saber");
			Zombie z = GearTest.zombie(player(s), 0, 2);
			check(GearEffects.factor(player(s), z) == 1, "nothing at day");
		});
		game.getServer().runCommand("time set 18000");
		context.waitTicks(5);
		context.takeScreenshot("weapon_crescent_saber");
		game.getServer().runOnServer(s -> check(Math.abs(GearEffects.factor(player(s), GearTest.zombies(s).getFirst()) - 1.1) < 1e-6, "sharper at night"));
		game.getServer().runCommand("time set 6000");
		context.waitTicks(5);
		GearTest.clear(game);

		float[] lost = new float[2];
		for (int i = 0; i < 2; i++) {
			int n = i;
			game.getServer().runOnServer(s -> {
				GearTest.hands(player(s), "lunar_rod");
				GearTest.zombie(player(s), 0, n == 0 ? 4 : 18);
			});
			GearTest.heavy(context);
			context.waitTicks(4);
			context.takeScreenshot("weapon_lunar_rod_" + i);
			context.waitTicks(20);
			game.getServer().runOnServer(s -> {
				Zombie z = GearTest.zombies(s).getFirst();
				lost[n] = z.getMaxHealth() - z.getHealth();
			});
			GearTest.clear(game);
		}
		check(lost[0] > 0 && lost[1] > lost[0] * 1.2, "the bolt grows on its way: " + lost[0] + " " + lost[1]);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "resonant_edge");
			player(s).setItemInHand(InteractionHand.OFF_HAND, stack("gong_buckler", 1));
			GearTest.zombie(player(s), 0, 2);
			GearTest.zombie(player(s), 0, -3);
		});
		context.waitTicks(10);
		context.getInput().holdMouse(1);
		context.waitTicks(3);
		game.getServer().runOnServer(s -> {
			GearTest.bite(player(s), GearTest.zombies(s).stream().max(java.util.Comparator.comparingDouble(Zombie::getZ)).orElseThrow(), 5);
			check(GearTest.zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth()), "the gong hurts all around: " + GearTest.state(s));
		});
		context.waitTicks(1);
		context.takeScreenshot("shield_gong_buckler");
		context.getInput().releaseMouse(1);
		context.waitTicks(5);
		GearTest.clear(game);
	}

	/** Paper Isles, Witchroot Mire and Antler Forest. */
	private static void fourthBatch(ClientGameTestContext context, TestSingleplayerContext game) {
		var reach = net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE;
		var speed = net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED;
		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "foldblade");
			GearTest.zombie(player(s), 0, 2).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		});
		context.waitTicks(15);
		context.takeScreenshot("weapon_foldblade");
		double[] before = new double[2];
		game.getServer().runOnServer(s -> {
			before[0] = player(s).getAttributeValue(reach);
			before[1] = player(s).getAttributeValue(speed);
		});
		GearTest.heavy(context);
		context.waitTicks(4);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(p.getAttributeValue(reach) == before[0] - 1.5 && p.getAttributeValue(speed) > before[1] * 1.2,
					"the blade folds: " + before[0] + " " + before[1] + " to " + p.getAttributeValue(reach) + " " + p.getAttributeValue(speed));
		});
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "calligraph_staff");
			GearTest.zombie(player(s), 1.1, 4);
			GearTest.zombie(player(s), 0, 9);
		});
		GearTest.heavy(context);
		context.waitTicks(8);
		context.takeScreenshot("weapon_calligraph_staff");
		context.waitTicks(8);
		game.getServer().runOnServer(s -> check(GearTest.zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth()), "the line hurts: " + GearTest.state(s)));
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "brewstaff");
			Set<Element> all = new java.util.HashSet<>();
			for (int i = 0; i < 200; i++) {
				all.add(GearEffects.bolt(p, Element.NEUTRAL));
			}
			check(all.size() == 5 && !all.contains(Element.NEUTRAL), "all elements: " + all);
			GearTest.hands(p, "grasping_spear");
			GearTest.zombie(p, 0, 5);
		});
		GearTest.heavy(context);
		context.waitTicks(3);
		context.takeScreenshot("weapon_grasping_spear");
		context.waitTicks(15);
		game.getServer().runOnServer(s -> check(GearTest.zombies(s).getFirst().distanceTo(player(s)) < 3.5, "the spear pulls: " + GearTest.state(s)));
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "tine_longspear");
			GearTest.zombie(player(s), 0, 3);
		});
		GearTest.heavy(context);
		context.waitTicks(4);
		float[] health = new float[1];
		game.getServer().runOnServer(s -> health[0] = GearTest.zombies(s).getFirst().getHealth());
		context.waitTicks(45);
		game.getServer().runOnServer(s -> check(GearTest.zombies(s).getFirst().getHealth() < health[0], "the wound bleeds: " + health[0] + " " + GearTest.state(s)));
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "velvet_bow");
			GearTest.zombie(player(s), 0, 7).setTarget(null);
			GearEffects.afterHit(player(s), GearTest.zombies(s).getFirst(), player(s).getMainHandItem(), Element.NEUTRAL, false, false, false);
			check(Combat.blinded(GearTest.zombies(s).getFirst()), "it does not know who shot");
			GearTest.zombies(s).forEach(Zombie::discard);
		});

		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.wear(p, "hexbound");
			p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 200));
			check(p.getEffect(net.minecraft.world.effect.MobEffects.POISON).getDuration() == 100, "half as much poison");
			p.removeAllEffects();
			GearTest.wear(p, "antlerguard");
			check(Math.abs(GearEffects.posture(p) - 1 / 1.15) < 1e-6, "more posture");
			GearTest.wear(p, "origami");
			PalEntity pal = (PalEntity) ModEntities.byName("pufflet").create(p.level(), EntitySpawnReason.COMMAND);
			pal.snapTo(p.position().add(3, 0, 0));
			pal.setPalLevel(5);
			p.level().addFreshEntity(pal);
			var progress = Progression.get(p);
			GearTest.relic(p, "hex_charm");
			check(GearEffects.essence(p, pal) == 1, "nothing without poison");
			pal.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 200));
			check(GearEffects.essence(p, pal) == 1.5, "more essence with poison");
			GearTest.relic(p, "hunt_horn");
			check(pal.canAttack(p), "equals attack");
			Progression.set(p, progress.addExperience(1_000_000));
			check(!pal.canAttack(p), "the weak do not dare: " + Progression.get(p).level());
			pal.setLastHurtByMob(p);
			check(pal.canAttack(p), "unless somebody hurts them");
			Progression.set(p, progress);
			pal.discard();
			GearTest.relic(p, "folded_compass");
		});
		context.waitTicks(12);
		game.getServer().runOnServer(s -> check(player(s).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FALL_DAMAGE_MULTIPLIER) < 0.71, "light as paper"));
		context.getInput().holdKey(o -> o.keyShift);
		context.waitTicks(40);
		context.takeScreenshot("folded_compass");
		context.getInput().releaseKey(o -> o.keyShift);
		context.waitTicks(5);
	}

	static void visit(ClientGameTestContext context, TestSingleplayerContext game, Realms.Realm realm) {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("time set 5000");
		game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
		context.runOnClient(mc -> {
			mc.options.renderDistance().set(10);
			mc.options.broadcastOptions();
			mc.options.hideGui = true;
		});
		AtomicReference<BlockPos> spot = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			long begin = System.nanoTime();
			// Outwards from where its level begins, until there is a place in the middle of it. Its first corner says little.
			var climate = level.getChunkSource().randomState().sampler();
			var source = level.getChunkSource().getGenerator().getBiomeSource();
			java.util.function.BiPredicate<Integer, Integer> here = (x, z) -> source.getNoiseBiome(x >> 2, 18, z >> 2, climate).is(realm.biome());
			BlockPos best = null;
			int most = 0;
			int lowest = io.github.crystalbound.worldgen.BiomeLevels.current().entry("crystalbound:" + realm.id()).min();
			for (int r = Math.max(200, (lowest - 3) * 10_000 / 47); r < 14_000 && most < 45; r += 160) {
				int count = (int) (Math.PI * 2 * r / 160);
				for (int i = 0; i < count && most < 45; i++) {
					int x = (int) (Math.cos(Math.PI * 2 * i / count) * r);
					int z = (int) (Math.sin(Math.PI * 2 * i / count) * r);
					if (!here.test(x, z)) {
						continue;
					}
					int inside = 0;
					for (int dx = -3; dx <= 3; dx++) {
						for (int dz = -3; dz <= 3; dz++) {
							inside += here.test(x + dx * 24, z + dz * 24) ? 1 : 0;
						}
					}
					if (inside > most) {
						most = inside;
						best = new BlockPos(x, 0, z);
					}
				}
			}
			check(best != null, realm.id() + " exists");
			System.out.println("[crystalbound-test] found after " + (System.nanoTime() - begin) / 1_000_000 + " ms");
			System.out.println("[crystalbound-test] middle " + best.toShortString() + ", " + most + " of 49");
			var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, new ChunkPos(best.getX() >> 4, best.getZ() >> 4), 10);
			while (!loading.isDone()) {
				if (!level.getChunkSource().pollTask()) {
					Thread.onSpinWait();
				}
			}
			best = best.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, best.getX(), best.getZ()));
			spot.set(best);
			TreeMap<String, Integer> ground = new TreeMap<>();
			for (int x = -60; x <= 60; x += 3) {
				for (int z = -60; z <= 60; z += 3) {
					int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, best.getX() + x, best.getZ() + z);
					while (level.getBlockState(new BlockPos(best.getX() + x, y - 1, best.getZ() + z)).is(net.minecraft.tags.BlockTags.LEAVES)
							|| level.isEmptyBlock(new BlockPos(best.getX() + x, y - 1, best.getZ() + z))) {
						y--;
					}
					ground.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(new BlockPos(best.getX() + x, y - 1, best.getZ() + z)).getBlock()).getPath(), 1, Integer::sum);
				}
			}
			System.out.println("[crystalbound-test] ground of " + realm.id() + ": " + ground);
			String top = realm.ground().top().substring(realm.ground().top().indexOf(':') + 1);
			check(ground.getOrDefault(top, 0) > 200, "the ground is " + top);
			BiomeTest.look(player(s), level, best.offset(-50, 26, -50), best.offset(0, 2, 0));
		});
		BiomeTest.picture(context, "realm_" + realm.id());
		game.getServer().runOnServer(s -> BiomeTest.look(player(s), s.overworld(), spot.get().above(3), spot.get().offset(30, 6, 12)));
		BiomeTest.picture(context, "realm_" + realm.id() + "_near");
		if (realm.ground().sea()) {
			game.getServer().runOnServer(s -> {
				ServerLevel level = s.overworld();
				BlockPos floor = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, spot.get());
				BiomeTest.look(player(s), level, floor.above(4), floor.offset(20, 0, 10));
			});
			BiomeTest.picture(context, "realm_" + realm.id() + "_below");
		}
		game.getServer().runCommand("time set 18000");
		game.getServer().runOnServer(s -> BiomeTest.look(player(s), s.overworld(), spot.get().offset(-20, 10, 0), spot.get().offset(10, 2, 0)));
		BiomeTest.picture(context, "realm_" + realm.id() + "_night");
		game.getServer().runCommand("time set 5000");
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			spawns(s.overworld(), spot.get(), realm);
			trail(player(s), spot.get(), realm);
			if (realm.id().equals("paper_isles")) {
				var progress = Progression.get(player(s));
				for (int level : new int[] {1, 14, 26, 48}) {
					PlayerProgress next = PlayerProgress.EMPTY;
					while (next.level() < level) {
						next = next.addExperience(50);
					}
					Progression.set(player(s), next);
					long begin = System.nanoTime();
					boolean found = io.github.crystalbound.gear.RealmEffects.compass(s.overworld(), player(s));
					System.out.println("[crystalbound-test] compass for level " + level + ": " + found + " after " + (System.nanoTime() - begin) / 1_000_000 + " ms");
					check(found, "the compass finds an arena for level " + level);
				}
				Progression.set(player(s), progress);
				GearTest.relic(player(s), "folded_compass");
			}
		});
		if (realm.id().equals("paper_isles")) {
			context.runOnClient(mc -> mc.options.hideGui = false);
			game.getServer().runCommand("gamemode survival @a");
			context.getInput().holdKey(o -> o.keyShift);
			context.waitTicks(40);
			context.takeScreenshot("compass_way");
			context.getInput().releaseKey(o -> o.keyShift);
		}
		context.waitTicks(5);
	}

	static void spawns(ServerLevel level, BlockPos spot, Realms.Realm realm) {
		for (int round = 0; round < 4; round++) {
			for (int dx = -6; dx <= 6; dx++) {
				for (int dz = -6; dz <= 6; dz++) {
					var chunk = level.getChunkSource().getChunkNow((spot.getX() >> 4) + dx, (spot.getZ() >> 4) + dz);
					for (MobCategory category : chunk == null ? new MobCategory[0] : new MobCategory[] {MobCategory.CREATURE, MobCategory.WATER_CREATURE, MobCategory.AMBIENT}) {
						for (int i = 0; i < 30; i++) {
							NaturalSpawner.spawnCategoryForChunk(category, level, chunk, (type, pos, c) -> level.getBiome(pos).is(realm.biome()), (mob, c) -> { });
						}
					}
				}
			}
		}
		TreeMap<String, Integer> kinds = new TreeMap<>();
		var pals = new java.util.ArrayList<>(level.getEntities(EntityTypeTest.forClass(PalEntity.class), PalEntity::isAlive));
		// The cult has its camps everywhere.
		pals.removeIf(pal -> pal instanceof io.github.crystalbound.cult.Cultist);
		pals.forEach(pal -> kinds.merge(pal.speciesId(), 1, Integer::sum));
		// Below something it is more dangerous than the biome says.
		var levels = pals.stream().filter(pal -> realm.ground().cave() || pal.getY() > level.getHeight(Heightmap.Types.OCEAN_FLOOR, pal.getBlockX(), pal.getBlockZ()) - 1)
				.mapToInt(PalEntity::palLevel).summaryStatistics();
		System.out.println("[crystalbound-test] lives in " + realm.id() + ": " + kinds + ", levels " + levels.getMin() + " to " + levels.getMax());
		check(kinds.keySet().stream().allMatch(id -> realm.id().equals(ModData.species(id).realm())), "only its own companions: " + kinds);
		check(kinds.keySet().stream().filter(id -> !id.equals(realm.alpha())).count() == 4, "all four normal kinds appear");
		check(levels.getMax() <= highest(realm) + 3, "as strong as the place: " + levels);
		pals.forEach(PalEntity::discard);
	}

	private static int highest(Realms.Realm realm) {
		return io.github.crystalbound.worldgen.BiomeLevels.current().entry("crystalbound:" + realm.id()).max();
	}

	static void trail(ServerPlayer p, BlockPos spot, Realms.Realm realm) {
		p.teleportTo(p.level(), spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), 0, 0, true);
		p.getAbilities().instabuild = false;
		p.setItemInHand(InteractionHand.MAIN_HAND, stack("alpha_trail", 2));
		p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
		var alphas = p.level().getEntitiesOfClass(PalEntity.class, new AABB(spot).inflate(60), pal -> pal.speciesId().equals(realm.alpha()));
		check(alphas.size() == 1 && p.getMainHandItem().getCount() == 1, "the trail leads to the Alpha: " + alphas);
		PalEntity alpha = alphas.getFirst();
		// An Alpha has at most about 60 % of the health of a boss.
		check(alpha.getMaxHealth() > Math.min(ModData.species(realm.alpha()).health() * 1.9, 0.55 * (150 + 17 * alpha.palLevel())), "which is strong: " + alpha.getMaxHealth() + ", level " + alpha.palLevel());
	}
}
