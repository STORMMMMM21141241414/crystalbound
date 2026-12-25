package io.github.crystalbound.test;

import static io.github.crystalbound.test.GearTest.clear;
import static io.github.crystalbound.test.GearTest.stack;
import static io.github.crystalbound.test.GearTest.zombie;
import static io.github.crystalbound.test.GearTest.zombies;
import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.skill.Skills;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.tier.Wins;
import io.github.crystalbound.trophy.Trophies;
import io.github.crystalbound.trophy.TrophyEffects;
import io.github.crystalbound.waypoint.Waypoints;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What is made of the materials of the story bosses. TROPHY=arms, worn or things runs only a part. */
public class TrophyTest implements FabricClientGameTest {
	private static Vec3 home;

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static Block block(String name) {
		return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("crystalbound", name));
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String part = System.getenv().getOrDefault("TROPHY", "all");
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			GearTest.prepare(context, game);
			game.getServer().runCommand("gamerule minecraft:natural_health_regeneration false");
			game.getServer().runOnServer(s -> {
				home = player(s).position();
				Progression.set(player(s), Progression.get(player(s)).addExperience(1_000_000));
			});
			if (part.equals("all") || part.equals("arms")) {
				arms(context, game);
			}
			if (part.equals("all") || part.equals("worn")) {
				worn(context, game);
			}
			if (part.equals("all") || part.equals("things")) {
				things(context, game);
			}
			if (part.equals("all") || part.equals("stands")) {
				stands(context, game);
			}
		}
	}

	/** All parts that a stand can show, in two rows from the front and one row from behind. */
	private static void stands(ClientGameTestContext context, TestSingleplayerContext game) {
		clear(game);
		game.getServer().runCommand("time set noon");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			BlockPos at = BlockPos.containing(home);
			var part = io.github.crystalbound.city.TrophyStandBlock.PART;
			for (int i = 0; i <= 23; i++) {
				BlockPos place = at.offset(5 - i % 12, i / 12, 6 + i / 12 * 2);
				p.level().setBlockAndUpdate(place.below(), Blocks.STONE.defaultBlockState());
				p.level().setBlockAndUpdate(place, block("trophy_stand").defaultBlockState().setValue(part, i));
			}
			p.teleportTo(p.level(), at.getX(), at.getY(), at.getZ() + 0.5, Set.of(), 0, 8, true);
		});
		context.waitTicks(40);
		context.takeScreenshot("trophy_stands");
	}

	private static void hold(TestSingleplayerContext game, String weapon) {
		clear(game);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), home.x, home.y, home.z, Set.of(), 0, 0, true);
			p.setItemSlot(EquipmentSlot.MAINHAND, stack(weapon));
			p.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
			zombie(p, 0, 4);
			zombie(p, 1.4, 5.2);
		});
	}

	private static void hit(MinecraftServer s, boolean third, boolean heavy, boolean melee) {
		ServerPlayer p = player(s);
		TrophyEffects.afterHit(p, zombies(s).getFirst(), p.getMainHandItem(), Element.NEUTRAL, third, heavy, melee);
	}

	private static List<Float> lost(MinecraftServer s) {
		return zombies(s).stream().map(z -> z.getMaxHealth() - z.getHealth()).toList();
	}

	private static void arms(ClientGameTestContext context, TestSingleplayerContext game) {
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		hold(game, "lampkeepers_pike");
		double[] light = new double[1];
		game.getServer().runOnServer(s -> light[0] = TrophyEffects.factor(player(s), zombies(s).getFirst()));
		game.getServer().runCommand("time set midnight");
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			double dark = TrophyEffects.factor(player(s), zombies(s).getFirst());
			check(dark > light[0] + 0.2 && dark <= 1.4, "the pike burns brighter in the dark: " + light[0] + " -> " + dark);
		});
		game.getServer().runCommand("time set 13500");

		hold(game, "quill_blade");
		context.waitTicks(3);
		game.getServer().runOnServer(s -> hit(s, true, false, true));
		context.waitTicks(16);
		context.takeScreenshot("trophy_quill_mark");
		game.getServer().runOnServer(s -> check(lost(s).stream().allMatch(l -> l == 0), "the mark waits"));
		context.waitTicks(8);
		context.takeScreenshot("trophy_quill_burst");
		game.getServer().runOnServer(s -> check(lost(s).stream().allMatch(l -> l > 0), "and hurts everybody around: " + lost(s)));

		hold(game, "ghost_antler_bow");
		game.getServer().runOnServer(s -> player(s).getInventory().setItem(9, new ItemStack(Items.ARROW, 20)));
		for (int i = 1; i <= 5; i++) {
			int shot = i;
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				zombies(s).forEach(z -> z.setHealth(z.getMaxHealth()));
				p.startUsingItem(InteractionHand.MAIN_HAND);
				p.getMainHandItem().releaseUsing(p.level(), p, p.getMainHandItem().getUseDuration(p) - 25);
				p.stopUsingItem();
			});
			context.waitTicks(shot == 5 ? 4 : 10);
			if (shot == 5) {
				context.takeScreenshot("trophy_ghost_stag");
				context.waitTicks(12);
				game.getServer().runOnServer(s -> check(lost(s).stream().allMatch(l -> l > 0), "the fifth arrow is a stag that runs through both: " + lost(s)));
			}
		}

		hold(game, "coffin_lid");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemSlot(EquipmentSlot.MAINHAND, stack("quill_blade"));
			p.setItemSlot(EquipmentSlot.OFFHAND, stack("coffin_lid"));
		});
		context.waitTicks(3);
		context.getInput().holdMouse(1);
		context.waitTicks(25);
		game.getServer().runOnServer(s -> {
			boolean blocking = player(s).isBlocking();
			float lost = GearTest.bite(player(s), zombies(s).getFirst(), 4);
			check(lost < 2 && zombies(s).getFirst().hasEffect(MobEffects.SLOWNESS), "the Coffin Lid slows whoever hits it: " + blocking + " " + player(s).getUseItem() + " " + lost + " " + zombies(s).getFirst().getActiveEffects());
		});
		context.getInput().releaseMouse(1);
		context.waitTicks(3);
		game.getServer().runOnServer(s -> player(s).setItemSlot(EquipmentSlot.OFFHAND, stack("willow_veil")));
		context.waitTicks(3);
		context.getInput().holdMouse(1);
		context.waitTicks(3);
		game.getServer().runOnServer(s -> {
			zombies(s).forEach(z -> z.setPos(player(s).getX() + (z.getX() - player(s).getX()) * 0.6, z.getY(), player(s).getZ() + 2));
			TrophyEffects.parried(player(s), player(s).damageSources().mobAttack(zombies(s).getFirst()));
			check(zombies(s).stream().allMatch(Combat::blinded), "the Willow Veil blinds all around");
		});
		context.getInput().releaseMouse(1);
		context.waitTicks(2);
		context.takeScreenshot("trophy_willow_veil");

		hold(game, "five_faced_staff");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Element before = p.getMainHandItem().get(ModComponents.WEAPON).element();
			for (int i = 1; i <= 5; i++) {
				p.setShiftKeyDown(true);
				p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
				check(p.getMainHandItem().get(ModComponents.WEAPON).element().ordinal() == (before.ordinal() + i) % 5, "the staff turns to " + p.getMainHandItem().get(ModComponents.WEAPON).element());
			}
			p.setShiftKeyDown(false);
		});

		hold(game, "minute_hand");
		game.getServer().runOnServer(s -> hit(s, false, false, true));
		context.waitTicks(10);
		game.getServer().runOnServer(s -> check(lost(s).getFirst() == 0, "the Minute Hand waits"));
		context.waitTicks(14);
		game.getServer().runOnServer(s -> check(lost(s).getFirst() > 0, "and strikes again: " + lost(s)));

		hold(game, "gale_staff");
		game.getServer().runOnServer(s -> {
			hit(s, false, false, false);
			check(zombies(s).getFirst().getDeltaMovement().z > 0.4, "the gale pushes away: " + zombies(s).getFirst().getDeltaMovement());
		});

		hold(game, "twin_fang");
		game.getServer().runOnServer(s -> {
			// The dead cannot be poisoned, so somebody else.
			var pig = EntityType.PIG.create(player(s).level(), EntitySpawnReason.COMMAND);
			pig.setPos(player(s).position().add(0, 0, 3));
			player(s).level().addFreshEntity(pig);
			TrophyEffects.afterHit(player(s), pig, player(s).getMainHandItem(), Element.PLANT, false, false, true);
			int weak = pig.getEffect(MobEffects.POISON).getAmplifier();
			TrophyEffects.afterHit(player(s), pig, player(s).getMainHandItem(), Element.PLANT, true, false, true);
			check(weak == 0 && (!pig.isAlive() || pig.getEffect(MobEffects.POISON).getAmplifier() == 2), "the Twin Fang poisons twice");
			pig.discard();
		});

		hold(game, "duelists_rose");
		game.getServer().runOnServer(s -> {
			hit(s, false, false, true);
			check(lost(s).getFirst() == 0, "the rose is closed");
			TrophyEffects.parried(player(s), player(s).damageSources().mobAttack(zombies(s).getFirst()));
			hit(s, false, false, true);
			check(lost(s).getFirst() > 0, "and blooms after a perfect block: " + lost(s));
		});
		context.waitTicks(3);
		context.takeScreenshot("trophy_rose");

		hold(game, "silent_bow");
		game.getServer().runOnServer(s -> {
			zombies(s).forEach(z -> z.setTarget(null));
			double unseen = TrophyEffects.factor(player(s), zombies(s).getFirst());
			zombies(s).getFirst().setTarget(player(s));
			check(Math.abs(unseen / TrophyEffects.factor(player(s), zombies(s).getFirst()) - 1.4) < 0.001, "the Silent Bow surprises");
		});

		hold(game, "falling_star");
		context.waitTicks(3);
		game.getServer().runOnServer(s -> hit(s, false, true, true));
		context.waitTicks(6);
		context.takeScreenshot("trophy_star_falls");
		context.waitTicks(5);
		context.takeScreenshot("trophy_star_lands");
		game.getServer().runOnServer(s -> check(lost(s).stream().allMatch(l -> l > 0), "the star hits both: " + lost(s)));
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
	}

	private static void wear(TestSingleplayerContext game, String accessory) {
		clear(game);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), home.x, home.y, home.z, Set.of(), 0, 0, true);
			p.setItemSlot(EquipmentSlot.MAINHAND, stack("quill_blade"));
			p.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
			Accessories.set(p, 0, stack(accessory));
			p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, p.getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard);
		});
	}

	private static void worn(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("time set 13500");
		wear(game, "keepers_light");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Zombie z = zombie(p, 0, 4);
			double dark = TrophyEffects.factor(p, z);
			p.level().setBlockAndUpdate(p.blockPosition().offset(1, 0, 0), Blocks.LANTERN.defaultBlockState());
			light(p);
			home = p.position();
			check(dark == 1, "without a light no more damage: " + dark);
		});
		context.waitTicks(10);
		game.getServer().runOnServer(s -> {
			check(TrophyEffects.factor(player(s), zombies(s).getFirst()) >= 1.15, "with one: " + TrophyEffects.factor(player(s), zombies(s).getFirst()));
			player(s).level().removeBlock(player(s).blockPosition().offset(1, 0, 0), false);
		});

		wear(game, "herd_charm");
		context.waitTicks(12);
		double[] speed = new double[1];
		game.getServer().runOnServer(s -> {
			speed[0] = player(s).getAttributeValue(Attributes.MOVEMENT_SPEED);
			EntityType.COW.spawn(player(s).level(), player(s).blockPosition().offset(3, 0, 0), EntitySpawnReason.COMMAND);
		});
		context.waitTicks(12);
		game.getServer().runOnServer(s -> check(player(s).getAttributeValue(Attributes.MOVEMENT_SPEED) > speed[0] * 1.14, "faster near animals"));

		wear(game, "grave_bell");
		game.getServer().runOnServer(s -> zombie(player(s), 0, -4).setTarget(player(s)));
		context.waitTicks(8);
		context.takeScreenshot("trophy_grave_bell");
		game.getServer().runOnServer(s -> check(zombies(s).getFirst().hasEffect(MobEffects.GLOWING), "the Grave Bell shows who is behind"));

		wear(game, "spare_minute");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			var progress = Progression.get(p);
			Progression.set(p, progress.withSkills(new SkillBook(Set.of(Skill.FIRE_BOLT, Skill.FROST_RING), List.of("fire_bolt", "", ""), false)));
			Combat.addFocus(p, 100);
			Skills.use(p, "0");
			check(Combat.fighter(p).ready.get(Skill.FIRE_BOLT) <= p.tickCount + 1, "the skill is ready again");
		});
		context.waitTicks(3);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Combat.addFocus(p, 100);
			Skills.use(p, "0");
			check(Combat.fighter(p).ready.get(Skill.FIRE_BOLT) > p.tickCount + 10, "but only once in two minutes");
		});

		wear(game, "memory_pearl");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(!Trophies.swapHands(p), "standing, the hands swap as usual");
			p.setShiftKeyDown(true);
			check(Trophies.swapHands(p) && Progression.get(p).skills().at(0) == null, "the second set is empty");
			Skills.assign(p, "0 frost_ring");
			check(Trophies.swapHands(p) && Progression.get(p).skills().at(0) == Skill.FIRE_BOLT, "the first one is back");
			check(Trophies.swapHands(p) && Progression.get(p).skills().at(0) == Skill.FROST_RING, "and the second one was kept");
			p.setShiftKeyDown(false);
		});

		wear(game, "second_skin");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setHealth(3);
			p.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 1));
		});
		context.waitTicks(15);
		game.getServer().runOnServer(s -> check(player(s).isAlive() && player(s).getHealth() >= 5 && !player(s).hasEffect(MobEffects.WITHER), "the skin is shed: " + player(s).getHealth() + " " + player(s).getActiveEffects() + " " + player(s).level().getDifficulty()));

		wear(game, "knights_oath");
		game.getServer().runOnServer(s -> {
			Zombie one = zombie(player(s), 0, 4);
			double alone = TrophyEffects.factor(player(s), one);
			zombie(player(s), 2, 4);
			check(alone >= 1.15 && TrophyEffects.factor(player(s), one) == 1, "single combat: " + alone);
		});

		wear(game, "dust_ring");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Zombie z = zombie(p, 0, 9);
			BlockPos.betweenClosed(p.blockPosition().offset(-3, 0, 5), p.blockPosition().offset(3, 3, 5)).forEach(pos -> p.level().setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState()));
		});
		context.waitTicks(22);
		context.takeScreenshot("trophy_dust_ring");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(zombies(s).getFirst().hasEffect(MobEffects.GLOWING), "seen through a wall");
			BlockPos.betweenClosed(p.blockPosition().offset(-3, 0, 5), p.blockPosition().offset(3, 3, 5)).forEach(pos -> p.level().removeBlock(pos, false));
		});

		wear(game, "small_sun");
		game.getServer().runOnServer(s -> zombie(player(s), 0, 2.6));
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(45);
		context.takeScreenshot("trophy_small_sun");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		game.getServer().runOnServer(s -> check(lost(s).getFirst() > 0 && player(s).level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, player(s).blockPosition()) > 6, "the sun shines and burns: " + lost(s)));

		// Three jumps: from the ground and twice in the air.
		wear(game, "cloud_sandal");
		game.getServer().runOnServer(s -> Progression.set(player(s), Progression.get(player(s)).withSkills(new SkillBook(Set.of(Skill.DOUBLE_JUMP), List.of(), false))));
		context.waitTicks(10);
		double[] top = new double[1];
		for (int i = 0; i < 3; i++) {
			context.getInput().holdKey(o -> o.keyJump);
			context.waitTicks(2);
			context.getInput().releaseKey(o -> o.keyJump);
			context.waitTicks(5);
		}
		top[0] = context.computeOnClient(mc -> mc.player.getY());
		check(top[0] - home.y > 3, "the third jump goes high: " + (top[0] - home.y));
		context.waitTicks(40);

		wear(game, "bookmark");
		context.waitTicks(10);
		context.getInput().holdKey(o -> o.keyShift);
		context.waitTicks(3);
		context.getInput().holdKey(o -> o.keyJump);
		context.waitTicks(2);
		context.getInput().releaseKey(o -> o.keyJump);
		context.waitTicks(15);
		context.getInput().releaseKey(o -> o.keyShift);
		game.getServer().runOnServer(s -> player(s).teleportTo(player(s).level(), home.x + 30, home.y, home.z, Set.of(), 0, -90, true));
		context.waitTicks(10);
		context.getInput().holdKey(o -> o.keyShift);
		context.waitTicks(75);
		context.getInput().releaseKey(o -> o.keyShift);
		game.getServer().runOnServer(s -> {
			check(player(s).position().distanceTo(home) < 3, "the Bookmark brings back: " + player(s).position());
			Accessories.set(player(s), 0, ItemStack.EMPTY);
		});
	}

	private static void light(ServerPlayer p) {
		p.level().getChunkSource().getLightEngine().checkBlock(p.blockPosition());
	}

	private static void use(ServerPlayer p, BlockPos pos) {
		p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
	}

	private static void things(ClientGameTestContext context, TestSingleplayerContext game) {
		clear(game);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), home.x, home.y, home.z, Set.of(), 0, 12, true);
			p.getInventory().clearContent();
			for (int i = 0; i < 7; i++) {
				Wins.won(p, StoryBoss.values()[i].id());
			}
			String[] names = {"warding_lantern", "keeping_gravestone", "night_clock", "victory_banner", "starfire_brazier"};
			for (int i = 0; i < names.length; i++) {
				p.level().setBlockAndUpdate(p.blockPosition().offset(4 - i * 2, 0, 4), block(names[i]).defaultBlockState());
				if (names[i].equals("victory_banner")) {
					use(p, p.blockPosition().offset(4 - i * 2, 0, 4));
				}
			}
			for (int i = 0; i < 5; i++) {
				BlockPos wall = p.blockPosition().offset(4 - i * 2, 2, 6);
				p.level().setBlockAndUpdate(wall, Blocks.STONE_BRICKS.defaultBlockState());
				p.level().setBlockAndUpdate(wall.north(), block("five_masks").defaultBlockState());
				for (int turn = 0; turn < i; turn++) {
					use(p, wall.north());
				}
			}
		});
		game.getServer().runCommand("time set noon");
		context.waitTicks(20);
		context.takeScreenshot("trophy_blocks_day");
		game.getServer().runCommand("time set 14000");
		context.waitTicks(20);
		context.takeScreenshot("trophy_blocks_night");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			BlockPos lantern = p.blockPosition().offset(4, 0, 4);
			check(Trophies.warded(p.level(), EntityType.ZOMBIE, lantern.offset(20, 5, 10)) && !Trophies.warded(p.level(), EntityType.ZOMBIE, lantern.offset(33, 0, 0)) && !Trophies.warded(p.level(), EntityType.COW, lantern),
					"the lantern wards monsters within 32 blocks and nothing else");
			check(!net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(ModEntities.PALS.getFirst(), p.level(), EntitySpawnReason.NATURAL, lantern.offset(3, 0, 3), p.getRandom()), "no companion appears there");
			check(Trophies.starfire(p.level(), p.blockPosition().offset(-4, 0, 1)), "a brazier near a forge counts");
			use(p, p.blockPosition().offset(0, 0, 4));
		});
		context.waitTicks(90);
		context.takeScreenshot("trophy_clock_morning");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			long time = Math.floorMod(p.level().clockManager().getTotalTicks(p.level().dimensionType().defaultClock().orElseThrow()), 24000L);
			check(time > 23400 || time < 1000, "the night has run past: " + time);
			p.level().removeBlock(p.blockPosition().offset(4, 0, 4), false);
			check(!Trophies.warded(p.level(), EntityType.ZOMBIE, p.blockPosition()), "without the lantern they come again");
			// The gravestone.
			p.level().removeBlock(p.blockPosition().offset(2, 0, 4), false);
			p.getInventory().setItem(3, stack("quill_blade"));
			p.getInventory().setItem(12, stack("keeping_gravestone"));
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			p.giveExperienceLevels(12);
			p.kill(p.level());
		});
		context.waitTicks(20);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(p.getInventory().isEmpty() && p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(40), item -> item.getAge() < 100).isEmpty(), "nothing lies around after death: " + p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(40)).stream().map(i -> i.getItem() + " age " + i.getAge() + " at " + i.position()).toList() + p.getInventory().getNonEquipmentItems().stream().filter(i -> !i.isEmpty()).toList());
			BlockPos grave = BlockPos.betweenClosedStream(BlockPos.containing(home).offset(-7, -7, -7), BlockPos.containing(home).offset(7, 7, 7)).filter(pos -> p.level().getBlockState(pos).is(block("keeping_gravestone"))).findFirst().orElseThrow().immutable();
			use(p, grave);
			check(Gear.is(p.getInventory().getItem(3), "quill_blade") && p.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET) && p.getInventory().countItem(stack("keeping_gravestone").getItem()) == 1
					&& !p.level().getBlockState(grave).is(block("keeping_gravestone")) && p.experienceLevel >= 12, "the stone gives everything back to its place");
			p.getInventory().clearContent();
			p.teleportTo(p.level(), home.x, home.y, home.z, Set.of(), 0, 0, true);
			// Antidote.
			var cow = EntityType.COW.spawn(p.level(), p.blockPosition().offset(3, 0, 0), EntitySpawnReason.COMMAND);
			for (LivingEntity one : new LivingEntity[] {p, cow}) {
				one.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
				one.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400));
			}
			p.setItemSlot(EquipmentSlot.MAINHAND, stack("serpent_antidote"));
			p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
			check(p.getActiveEffects().isEmpty() && cow.getActiveEffects().isEmpty() && !p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)), "the antidote heals the group and no poison works after it");
			cow.discard();
			// The saddle.
			var horse = EntityType.HORSE.spawn(p.level(), p.blockPosition().offset(0, 0, 3), EntitySpawnReason.COMMAND);
			horse.setAge(0);
			p.setItemSlot(EquipmentSlot.MAINHAND, stack("ghost_saddle"));
			var way = net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, horse, null);
			check(way.consumesAction() && horse.isTamed() && Trophies.saddled(horse), "the saddle tames a horse at once");
			check(!horse.dismountsUnderwater(), "nobody falls off under water");
			float healthy = horse.getHealth();
			horse.causeFallDamage(20, 1, p.damageSources().fall());
			check(horse.getHealth() == healthy, "no fall hurts it");
		});
		context.waitTicks(20);
		context.takeScreenshot("trophy_saddle");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.equine.AbstractHorse.class, p.getBoundingBox().inflate(20)).forEach(net.minecraft.world.entity.Entity::discard);
			p.setItemSlot(EquipmentSlot.FEET, stack("muffled_boots"));
			check(p.dampensVibrations() && TrophyEffects.visibility(p) == 0.5, "muffled steps");
			p.setItemSlot(EquipmentSlot.CHEST, stack("paper_glider"));
			p.teleportTo(p.level(), home.x, home.y + 30, home.z, Set.of(), 0, 10, true);
		});
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(8);
		context.getInput().holdKey(o -> o.keyJump);
		context.waitTicks(3);
		context.getInput().releaseKey(o -> o.keyJump);
		context.waitTicks(15);
		context.takeScreenshot("trophy_glider");
		game.getServer().runOnServer(s -> check(player(s).isFallFlying(), "the paper glides"));
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		// Wind and mirror.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.teleportTo(p.level(), home.x, home.y, home.z, Set.of(), 0, 0, true);
			BlockPos pos = p.blockPosition().offset(0, 0, 2);
			p.level().setBlockAndUpdate(pos, Waypoints.BLOCK.defaultBlockState());
			p.setItemSlot(EquipmentSlot.MAINHAND, stack("wind_charm"));
			use(p, pos);
			check(p.getMainHandItem().isEmpty(), "the wind moves into the waypoint");
		});
		context.waitTicks(10);
		context.getInput().holdKey(o -> o.keyJump);
		context.waitTicks(3);
		context.getInput().releaseKey(o -> o.keyJump);
		context.waitTicks(32);
		game.getServer().runOnServer(s -> check(player(s).getY() > home.y + 30, "the wind lifts: " + (player(s).getY() - home.y)));
		game.getServer().runOnServer(s -> player(s).setItemSlot(EquipmentSlot.MAINHAND, stack("memory_mirror")));
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			player(s).setShiftKeyDown(true);
			player(s).gameMode.useItem(player(s), player(s).level(), player(s).getMainHandItem(), InteractionHand.MAIN_HAND);
			player(s).setShiftKeyDown(false);
		});
		context.waitTicks(20);
		game.getServer().runOnServer(s -> player(s).teleportTo(player(s).level(), home.x + 50, home.y, home.z, Set.of(), 0, 0, true));
		context.waitTicks(20);
		game.getServer().runOnServer(s -> player(s).gameMode.useItem(player(s), player(s).level(), player(s).getMainHandItem(), InteractionHand.MAIN_HAND));
		context.waitTicks(10);
		context.takeScreenshot("trophy_mirror");
		check(context.computeOnClient(mc -> mc.screen != null && mc.screen.getClass().getSimpleName().equals("MirrorScreen")), "the mirror shows its picture");
		context.runOnClient(mc -> mc.setScreen(null));
	}
}
