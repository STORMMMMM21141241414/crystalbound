package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.client.CrystalboundClient;
import io.github.crystalbound.client.SkillKeys;
import io.github.crystalbound.client.SkillScreen;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.core.SkillTree;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.skill.Skills;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Learning, moving with, and using the abilities of the trees. */
public class SkillTest implements FabricClientGameTest {
	private static BlockPos home;
	private static PalEntity dummy;
	private static double before;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			for (String command : List.of("gamerule minecraft:spawn_mobs false", "gamerule minecraft:natural_health_regeneration false", "time set noon", "gamemode survival @a")) {
				game.getServer().runCommand(command);
			}
			game.getServer().runOnServer(s -> {
				home = player(s).blockPosition();
				player(s).getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
				player(s).setHealth(100);
			});
			if (part(0)) {
				power(game);
				learn(context, game);
				mobility(context, game);
			}
			if (part(1)) {
				attacks(context, game, List.of(SkillTree.BLADE, SkillTree.ELEMENTS));
			}
			if (part(2)) {
				attacks(context, game, List.of(SkillTree.GUARDIAN, SkillTree.HUNTER));
				passives(context, game);
			}
		}
	}

	/** SKILL=0, 1 or 2 plays only a part, so that several can run at the same time. */
	private static boolean part(int number) {
		String wanted = System.getenv("SKILL");
		return wanted == null || wanted.isEmpty() || Integer.parseInt(wanted) == number;
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void know(TestSingleplayerContext game, Set<Skill> skills) {
		game.getServer().runOnServer(s -> {
			Progression.set(player(s), new PlayerProgress(50, 0, 0, 0, List.of(), Set.of(), Set.of(), new SkillBook(skills, List.of(), true)));
			Progression.applyStats(player(s));
			player(s).setAttached(ModAttachments.FOCUS, 100);
		});
	}

	private static void back(TestSingleplayerContext game, float yaw, float pitch) {
		game.getServer().runOnServer(s -> {
			player(s).teleportTo(player(s).level(), home.getX() + 0.5, home.getY(), home.getZ() + 0.5, Set.of(), yaw, pitch, true);
			player(s).setDeltaMovement(Vec3.ZERO);
		});
	}

	// ---- learning ----

	private static void learn(ClientGameTestContext context, TestSingleplayerContext game) {
		check(java.util.Arrays.stream(Skill.values()).flatMap(skill -> Skills.prices(skill).stream()).allMatch(price -> price.example() != Items.AIR && price.count() > 0),
				"everything abilities cost exists");
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			Skills.learn(player, "dash");
			check(Progression.get(player).skills().learned().isEmpty(), "level 1 has no points");
			Progression.set(player, new PlayerProgress(4, 0, 0, 0, List.of(), Set.of(), Set.of(), SkillBook.EMPTY));
			Skills.learn(player, "dash");
			check(Progression.get(player).skills().learned().isEmpty(), "it costs materials");
			player.getInventory().add(new ItemStack(ModItems.essence(Element.LIGHTNING), 10));
			player.getInventory().add(new ItemStack(ModItems.byName("hide"), 3));
			player.getInventory().add(new ItemStack(ModItems.byName("claw"), 3));
			Skills.learn(player, "dash");
			check(Progression.get(player).skills().has(Skill.DASH) && Progression.get(player).skillPoints() == 2, "dash is learned");
			check(Skills.owned(player, Skills.prices(Skill.DASH).get(0)) == 2 && Skills.owned(player, Skills.prices(Skill.DASH).get(1)) == 2, "and paid");
			Skills.learn(player, "light_feet");
			check(!Progression.get(player).skills().has(Skill.LIGHT_FEET), "the next one needs more essence");
			Progression.set(player, new PlayerProgress(50, 0, 0, 0, List.of(), Set.of(), Set.of(), new SkillBook(Set.of(Skill.DASH, Skill.SLIDE, Skill.FIRE_BOLT, Skill.FROST_RING), List.of("fire_bolt"), false)));
			for (Skills.Price price : Skills.prices(Skill.GRAPPLE)) {
				player.getInventory().add(new ItemStack(price.example(), price.count()));
			}
			player.setAttached(ModAttachments.FOCUS, 60);
			ItemStack core = new ItemStack(ModItems.byName("bog_core"));
			player.setItemInHand(InteractionHand.OFF_HAND, core);
			core.use(player.level(), player, InteractionHand.OFF_HAND);
			check(Progression.get(player).skills().lastSlot() && player.getOffhandItem().isEmpty(), "the Bog Core opens the last key");
		});
		context.waitTicks(10);
		context.takeScreenshot("hud_slots");
		context.getInput().pressKey(CrystalboundClient.MENU);
		context.waitForScreen(SkillScreen.class);
		PlayTest.click(context, "screen.crystalbound.tab.skills");
		context.waitTicks(3);
		context.takeScreenshot("skills_dash");
		PlayTest.click(context, "skill.crystalbound.grapple");
		context.waitTicks(2);
		context.takeScreenshot("skills_grapple");
		PlayTest.click(context, "screen.crystalbound.learn");
		context.waitTicks(5);
		context.takeScreenshot("skills_grapple_learned");
		game.getServer().runOnServer(s -> check(Progression.get(player(s)).skills().at(1) == Skill.GRAPPLE, "a learned ability takes the next free key: " + Progression.get(player(s)).skills().slots()));
		PlayTest.click(context, "skill.crystalbound.blink");
		context.waitTicks(2);
		context.takeScreenshot("skills_blink");
		PlayTest.click(context, "tree.crystalbound.elements");
		context.waitTicks(2);
		context.takeScreenshot("skills_fire_bolt");
		context.setScreen(() -> null);
		context.waitTicks(5);
	}

	// ---- moving ----

	private static double[] place(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(s -> new double[] {player(s).getX() - home.getX() - 0.5, player(s).getY() - home.getY(), player(s).getZ() - home.getZ() - 0.5});
	}

	private static void mobility(ClientGameTestContext context, TestSingleplayerContext game) {
		know(game, Set.of());
		back(game, 0, 0);
		context.waitTicks(10);
		context.getInput().pressKey(CrystalboundClient.DODGE);
		context.waitTicks(10);
		check(Math.abs(place(game)[2]) < 0.1, "no dodge without Dash");

		know(game, EnumSet.of(Skill.DASH, Skill.DOUBLE_JUMP, Skill.SLIDE, Skill.WALL_RUN, Skill.GLIDE, Skill.MOMENTUM));
		context.waitTicks(5);
		game.getServer().runOnServer(s -> player(s).setAttached(ModAttachments.FOCUS, 0));
		context.getInput().holdKey(options -> options.keyLeft);
		context.getInput().pressKey(CrystalboundClient.DODGE);
		context.waitTicks(2);
		context.getInput().releaseKey(options -> options.keyLeft);
		game.getServer().runOnServer(s -> {
			float health = player(s).getHealth();
			player(s).hurtServer(player(s).level(), player(s).damageSources().mobAttack(ModEntities.byName("puffram").create(player(s).level(), EntitySpawnReason.COMMAND)), 5);
			check(player(s).getHealth() == health && Combat.focus(player(s)) == CombatMath.FOCUS_DODGE, "a dodge in time avoids a hit and gives focus");
		});
		context.waitTicks(12);
		double side = place(game)[0];
		check(side > 2.5 && side < 7, "dodge to the left: " + side);
		context.getInput().pressKey(CrystalboundClient.DODGE);
		context.waitTicks(10);
		check(Math.abs(place(game)[0] - side) < 0.1 && Math.abs(place(game)[2]) < 0.4, "not again at once");

		back(game, 0, 0);
		context.waitTicks(20);
		double top = 0;
		context.getInput().holdKeyFor(options -> options.keyJump, 2);
		for (int i = 0; i < 24; i++) {
			if (i == 5) {
				context.getInput().holdKeyFor(options -> options.keyJump, 2);
			}
			context.waitTicks(1);
			top = Math.max(top, place(game)[1]);
		}
		check(top > 2, "double jump: " + top);

		back(game, 0, 0);
		context.waitTicks(20);
		context.getInput().holdKey(options -> options.keySprint);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(8);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(5);
		double low = game.getServer().computeOnServer(s -> (double) player(s).getBbHeight());
		context.takeScreenshot("slide");
		context.waitTicks(20);
		context.getInput().releaseKey(options -> options.keyShift);
		check(low < 0.7, "low while sliding: " + low);
		context.waitTicks(10);
		check(game.getServer().computeOnServer(s -> player(s).getBbHeight() > 1.7), "and tall again");

		// A long wall to the left.
		game.getServer().runOnServer(s -> BlockPos.betweenClosed(home.offset(1, 0, -2), home.offset(1, 9, 40)).forEach(pos -> player(s).level().setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState())));
		back(game, 0, 0);
		context.waitTicks(20);
		context.getInput().holdKeyFor(options -> options.keyJump, 3);
		int aloft = 0;
		for (int i = 0; i < 80; i++) {
			context.waitTicks(1);
			aloft += place(game)[1] > 0.8 ? 1 : 0;
			if (i == 30) {
				context.takeScreenshot("wall_run");
			}
		}
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keySprint);
		check(aloft > 45 && place(game)[2] > 12, "runs along the wall: " + aloft + " ticks, " + place(game)[2] + " blocks");

		game.getServer().runOnServer(s -> {
			player(s).setHealth(100);
			player(s).teleportTo(player(s).level(), home.getX() - 4, home.getY() + 30, home.getZ(), Set.of(), 90, 0, true);
		});
		context.waitTicks(6);
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(60);
		double[] air = place(game);
		check(air[1] > 12 && air[0] < -15, "glides: " + air[1] + " high, " + air[0]);
		context.takeScreenshot("glide");
		context.waitTicks(260);
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(10);
		game.getServer().runOnServer(s -> check(player(s).onGround() && player(s).getHealth() == 100, "and lands softly: " + player(s).getHealth() + " at " + player(s).getY()));

		know(game, EnumSet.of(Skill.GRAPPLE, Skill.BLINK));
		assign(game, Skill.GRAPPLE);
		game.getServer().runOnServer(s -> BlockPos.betweenClosed(home.offset(-3, 0, -14), home.offset(3, 9, -14)).forEach(pos -> player(s).level().setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState())));
		back(game, 180, -15);
		context.waitTicks(20);
		context.getInput().pressKey(SkillKeys.KEYS.getFirst());
		context.waitTicks(16);
		check(place(game)[2] < -6, "the hook pulls to the wall: " + place(game)[2]);
		assign(game, Skill.BLINK);
		back(game, 180, 0);
		context.waitTicks(20);
		context.getInput().pressKey(SkillKeys.KEYS.getFirst());
		context.waitTicks(5);
		check(place(game)[2] < -8 && place(game)[2] > -13, "blinks up to the wall, not into it: " + place(game)[2]);
	}

	private static void assign(TestSingleplayerContext game, Skill skill) {
		game.getServer().runOnServer(s -> {
			Skills.assign(player(s), "0 " + skill.id());
			player(s).setAttached(ModAttachments.FOCUS, 100);
		});
	}

	// ---- using ----

	private static void dummy(TestSingleplayerContext game, double distance) {
		back(game, 0, 0);
		game.getServer().runOnServer(s -> {
			player(s).level().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(PalEntity.class), p -> true).forEach(PalEntity::discard);
			dummy = ModEntities.byName("puffram").create(player(s).level(), EntitySpawnReason.COMMAND);
			dummy.snapTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5 + distance, 180, 0);
			player(s).level().addFreshEntity(dummy);
			dummy.setPalLevel(4);
			dummy.setNoAi(true);
			dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
			dummy.setHealth(1000);
			dummy.setPersistenceRequired();
			before = 1000;
		});
	}

	/** Only once the client knows where it stands, or it would turn back. */
	private static void aim(ClientGameTestContext context, TestSingleplayerContext game) {
		context.waitTicks(20);
		game.getServer().runOnServer(s -> player(s).lookAt(EntityAnchorArgument.Anchor.EYES, dummy.getBoundingBox().getCenter()));
		context.waitTicks(5);
	}

	private static double lost(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(s -> {
			double lost = before - dummy.getHealth();
			before = dummy.getHealth();
			return lost;
		});
	}

	/** How strong each has to be at least, compared to a normal hit. */
	private static double least(Skill skill) {
		return switch (skill) {
			case RISING_CUT -> 1.1;
			case WHIRLWIND -> 1.7;
			case GIANT_STRIKE -> 3.9;
			case SUNBLADE, INFUSION, STONE_ARMOR, TAUNT, ICE_BASTION, MARK, SMOKE_BOMB -> 0;
			case FIRE_BOLT -> 1;
			case FROST_RING -> 0.7;
			case STONE_SPIKES -> 1.2;
			case VINE_SNARE -> 0.4;
			case CHAIN_LIGHTNING -> 1.3;
			case TIDAL_WAVE -> 0.9;
			case METEOR -> 4.4;
			case TEMPEST -> 4;
			case SHIELD_BASH -> 0.6;
			case SNARE_TRAP -> 0.9;
			case TRIPLE_SHOT -> 0.4;
			case SPORE_FIELD -> 4;
			case CRYSTAL_VOLLEY -> 4;
			default -> throw new IllegalArgumentException(skill.id());
		};
	}

	/** Only the weapon and the points for it count, not the level of the player. */
	private static void power(TestSingleplayerContext game) {
		double[][] lost = new double[3][1];
		int[][] cases = {{5, 0}, {50, 0}, {50, 10}};
		for (int i = 0; i < 3; i++) {
			int n = i;
			know(game, EnumSet.noneOf(Skill.class));
			dummy(game, 3);
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				PlayerProgress progress = new PlayerProgress(cases[n][0], 0, 0, 10, List.of(), Set.of(), Set.of(), SkillBook.EMPTY);
				for (int point = 0; point < cases[n][1]; point++) {
					progress = progress.spend(io.github.crystalbound.core.PlayerStat.ATTACK);
				}
				Progression.set(p, progress);
				Progression.applyStats(p);
				p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
				float before = dummy.getHealth();
				io.github.crystalbound.skill.Abilities.hurt(p, dummy, Element.NEUTRAL, 1, 0);
				lost[n][0] = before - dummy.getHealth();
			});
		}
		check(lost[0][0] > 0 && Math.abs(lost[1][0] - lost[0][0]) < 0.01, "a higher level does not hit harder: " + lost[0][0] + " " + lost[1][0]);
		check(Math.abs(lost[2][0] / lost[1][0] - 1.4) < 0.01, "ten points do, by 40 %: " + lost[2][0]);
	}

	private static void attacks(ClientGameTestContext context, TestSingleplayerContext game, List<SkillTree> trees) {
		for (SkillTree tree : trees) {
			for (Skill skill : tree.skills()) {
				if (!skill.active()) {
					continue;
				}
				know(game, EnumSet.of(skill));
				boolean near = Set.of(Skill.RISING_CUT, Skill.WHIRLWIND, Skill.SHIELD_BASH, Skill.FROST_RING, Skill.SNARE_TRAP).contains(skill);
				dummy(game, near ? 2.4 : 6);
				assign(game, skill);
				game.getServer().runOnServer(s -> {
					player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(skill == Skill.TRIPLE_SHOT ? Items.BOW : Items.DIAMOND_SWORD));
					player(s).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
					player(s).getInventory().add(new ItemStack(Items.ARROW, 1));
					Combat.fighter(player(s)).lastElement = skill == Skill.INFUSION ? Element.FIRE : null;
				});
				aim(context, game);
				context.getInput().pressKey(SkillKeys.KEYS.getFirst());
				context.waitTicks(8);
				context.takeScreenshot("use_" + skill.id());
				game.getServer().runOnServer(s -> check(Combat.focus(player(s)) <= 100 - skill.focus + 18, skill.id() + " was used: " + Combat.focus(player(s)) + " focus"));
				context.waitTicks(20);
				if (skill == Skill.METEOR || skill == Skill.TEMPEST || skill == Skill.ICE_BASTION || skill == Skill.SPORE_FIELD) {
					context.takeScreenshot("use_" + skill.id() + "_later");
				}
				special(context, game, skill);
				boolean slow = skill == Skill.TEMPEST || skill == Skill.SPORE_FIELD || skill == Skill.CRYSTAL_VOLLEY;
				context.waitTicks(slow ? 190 : 20);
				double lost = lost(game);
				double normal = game.getServer().computeOnServer(s -> player(s).getMainHandItem().get(io.github.crystalbound.ModComponents.WEAPON).damage());
				check(lost >= normal * least(skill), skill.id() + " does " + Math.round(lost / normal * 100) / 100.0 + " times a normal hit");
			}
		}
	}

	private static void special(ClientGameTestContext context, TestSingleplayerContext game, Skill skill) {
		switch (skill) {
			case SUNBLADE -> {
				context.getInput().pressKey(options -> options.keyAttack);
				context.waitTicks(4);
				context.takeScreenshot("sunblade_slash");
				context.waitTicks(10);
				double lost = lost(game);
				check(lost > 5, "a blow of the sunblade reaches far: " + lost);
			}
			case ICE_BASTION -> {
				check(game.getServer().computeOnServer(s -> player(s).level().getBlockState(home.offset(0, 1, 3)).is(Blocks.PACKED_ICE)), "the wall stands");
				context.waitTicks(200);
				check(game.getServer().computeOnServer(s -> player(s).level().getBlockState(home.offset(0, 1, 3)).isAir()), "and melts");
			}
			case STONE_ARMOR -> game.getServer().runOnServer(s -> {
				float health = player(s).getHealth();
				player(s).hurtServer(player(s).level(), player(s).damageSources().magic(), 15);
				check(player(s).getHealth() == health, "stone armor takes 15 damage");
				player(s).invulnerableTime = 0;
				player(s).hurtServer(player(s).level(), player(s).damageSources().magic(), 15);
				check(Math.abs(health - player(s).getHealth() - 10) < 0.01, "and 5 of the next 15: " + (health - player(s).getHealth()));
				player(s).setHealth(100);
			});
			case MARK -> game.getServer().runOnServer(s -> {
				dummy.hurtServer(player(s).level(), player(s).damageSources().indirectMagic(player(s), player(s)), 10);
				double lost = before - dummy.getHealth();
				check(Math.abs(lost - 11) < 0.01, "a marked one takes more: " + lost);
			});
			case SMOKE_BOMB -> game.getServer().runOnServer(s -> check(Combat.hidden(player(s)) && !dummy.canAttack(player(s)), "the smoke hides"));
			case INFUSION -> game.getServer().runOnServer(s -> check(Combat.element(player(s)) == Element.FIRE, "the sword burns"));
			default -> { }
		}
	}

	private static void passives(ClientGameTestContext context, TestSingleplayerContext game) {
		know(game, EnumSet.of(Skill.LONG_COMBO, Skill.BLEED, Skill.CLEAVE, Skill.TOUGH_SKIN, Skill.THORNS, Skill.SECOND_WIND, Skill.LAST_TIDE, Skill.TRACKER, Skill.QUICK_DRAW, Skill.PARRY));
		dummy(game, 2.2);
		game.getServer().runOnServer(s -> {
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			player(s).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
		});
		aim(context, game);
		context.takeScreenshot("tracker");
		double[] hits = new double[5];
		for (int i = 0; i < 5; i++) {
			lost(game);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(3);
			hits[i] = lost(game);
			context.waitTicks(13);
		}
		double normal = CombatMath.weaponDamage(15);
		check(hits[1] < normal + 0.1 && hits[2] > normal * 1.4 && hits[3] > normal * 1.4 && hits[4] < normal * 1.3, "the third and fourth hits are strong: " + java.util.Arrays.toString(hits));
		// Wounds only bleed in somebody with a mind.
		game.getServer().runOnServer(s -> dummy.setNoAi(false));
		context.waitTicks(85);
		game.getServer().runOnServer(s -> dummy.setNoAi(true));
		double bled = lost(game);
		check(bled > normal * 0.2, "it bleeds: " + bled);
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			player.setHealth(100);
			player.invulnerableTime = 0;
			double health = dummy.getHealth();
			dummy.invulnerableTime = 0;
			player.hurtServer(player.level(), player.damageSources().mobAttack(dummy), 20);
			check(Math.abs(100 - player.getHealth() - 18.4) < 0.01, "tough skin: " + (100 - player.getHealth()));
			check(Math.abs(health - dummy.getHealth() - 18.4 * 0.2) < 0.1, "thorns: " + (health - dummy.getHealth()));
			player.setHealth(20);
		});
		context.waitTicks(70);
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			check(Math.abs(player.getHealth() - 60) < 1, "second wind: " + player.getHealth());
			player.invulnerableTime = 0;
			player.hurtServer(player.level(), player.damageSources().magic(), 500);
			check(player.isAlive() && Math.abs(player.getHealth() - 30) < 0.01, "last tide: " + player.getHealth());
			player.invulnerableTime = 0;
			player.setHealth(100);
		});
		dummy(game, 2.2);
		aim(context, game);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(3);
		game.getServer().runOnServer(s -> {
			player(s).hurtServer(player(s).level(), player(s).damageSources().mobAttack(dummy), 5);
			check(Combat.staggered(dummy), "a parry staggers");
		});
		context.getInput().releaseKey(options -> options.keyUse);
	}
}
