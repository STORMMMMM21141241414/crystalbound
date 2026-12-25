package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.Progression;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.entity.PalAbility;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsB;
import io.github.crystalbound.skill.Skills;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** What the gear of Dream Meadow, Gravewood, Idol Jungle and Bubble Marsh does. PART=sets, relics, weapons or shield runs only that. */
public class RealmBTest implements FabricClientGameTest {
	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String part = System.getenv().getOrDefault("PART", "all");
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			GearTest.prepare(context, game);
			if (part.equals("all") || part.equals("sets")) {
				sets(context, game);
			}
			if (part.equals("all") || part.equals("relics")) {
				relics(context, game);
			}
			if (part.equals("all") || part.equals("weapons")) {
				staffs(context, game);
				blades(context, game);
				bows(context, game);
			}
			if (part.equals("all") || part.equals("shield")) {
				shield(context, game);
			}
		}
	}

	private static void home(TestSingleplayerContext game, float yaw, float pitch) {
		game.getServer().runOnServer(s -> player(s).teleportTo(player(s).level(), 0.5, player(s).getY(), 0.5, Set.of(), yaw, pitch, true));
	}

	/** Enemies in the order in which they came. */
	private static List<Zombie> zombies(MinecraftServer s) {
		return GearTest.zombies(s).stream().sorted(Comparator.comparingInt(Zombie::getId)).toList();
	}

	private static Zombie firm(ServerPlayer p, double x, double z) {
		Zombie zombie = GearTest.zombie(p, x, z);
		zombie.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
		return zombie;
	}

	private static boolean hurt(Zombie zombie) {
		return zombie.getHealth() < zombie.getMaxHealth();
	}

	private static void sets(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> GearTest.hands(player(s), null));
		for (String set : new String[] {"dreamer", "gravewood", "jade", "bubbleguard"}) {
			game.getServer().runOnServer(s -> GearTest.wear(player(s), set));
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(25);
			context.takeScreenshot("set_" + set);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				check(Gear.fullSet(p).equals(set), "all four parts of " + set);
				for (Holder<MobEffect> effect : List.of(MobEffects.SLOWNESS, MobEffects.NAUSEA, MobEffects.BLINDNESS, MobEffects.DARKNESS)) {
					check(p.addEffect(new MobEffectInstance(effect, 100)) != set.equals("dreamer"), set + " against " + effect.getRegisteredName());
				}
				check(p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)), set + " does not stop poison");
				p.removeAllEffects();
				double sneaking = p.getAttributeValue(Attributes.SNEAKING_SPEED);
				check(Math.abs(sneaking - (set.equals("gravewood") ? 0.5 : 0.3)) < 1e-6, set + " and sneaking: " + sneaking);

				PalEntity pal = (PalEntity) ModEntities.byName("snailcastle").create(p.level(), EntitySpawnReason.COMMAND);
				pal.snapTo(p.position().add(0, 0, 2));
				pal.setPalLevel(5);
				p.level().addFreshEntity(pal);
				Combat.fighter(p).bubble = p.tickCount;
				p.setHealth(p.getMaxHealth());
				p.invulnerableTime = 0;
				pal.strike(p.level(), p, 1.2);
				float usual = p.getMaxHealth() - p.getHealth();
				p.setHealth(p.getMaxHealth());
				p.invulnerableTime = 0;
				// Hits with 1.2, too.
				PalAbility.STATIC_BURST.use(pal, p.level(), p);
				float ability = p.getMaxHealth() - p.getHealth();
				check(usual > 0 && ability > 0, set + ": both hurt: " + usual + " " + ability);
				check(ability < usual * 0.95 == set.equals("jade"), set + " and abilities: " + ability + " instead of " + usual);
				pal.discard();

				Boss boss = ModEntities.boss(BossKind.MYCELIA).create(p.level(), EntitySpawnReason.COMMAND);
				boss.setPos(p.getX(), p.getY(), p.getZ() + 5);
				p.setHealth(p.getMaxHealth());
				p.invulnerableTime = 0;
				p.hurtServer(p.level(), p.damageSources().mobAttack(boss), io.github.crystalbound.core.CombatMath.blow(8, BossKind.MYCELIA.level, p.getArmorValue(), p.getAttributeValue(Attributes.ARMOR_TOUGHNESS), p.getMaxHealth()));
				float bite = p.getMaxHealth() - p.getHealth();
				p.setHealth(p.getMaxHealth());
				p.invulnerableTime = 0;
				boss.strike(p.level(), p, 8, 0);
				float blow = p.getMaxHealth() - p.getHealth();
				System.out.println("[crystalbound-test] " + set + ": ability " + ability + " of " + usual + ", boss " + blow + " of " + bite);
				check(blow < bite * 0.95 == set.equals("jade"), set + " and bosses: " + blow + " instead of " + bite);
				p.setHealth(p.getMaxHealth());
			});
		}
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Zombie z = GearTest.zombie(p, 0, 4);
			Combat.fighter(p).bubble = 0;
			check(GearTest.bite(p, z, 6) == 0, "the bubble catches a hit");
			check(GearTest.bite(p, z, 6) > 0, "but only one");
			Combat.fighter(p).bubble = p.tickCount - 390;
			check(GearTest.bite(p, z, 6) > 0, "it is not back yet");
			p.setHealth(p.getMaxHealth());
		});
		context.waitTicks(25);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(Combat.fighter(p).bubble == 0, "twenty seconds later it is back");
			check(GearTest.bite(p, zombies(s).getFirst(), 6) == 0, "and catches again");
			p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
			Combat.fighter(p).bubble = 0;
			check(GearTest.bite(p, zombies(s).getFirst(), 6) > 0, "three parts have no bubble");
			GearTest.wear(p, null);
		});
		GearTest.clear(game);
	}

	private static void relics(ClientGameTestContext context, TestSingleplayerContext game) {
		int[] focus = new int[2];
		for (int i = 0; i < 2; i++) {
			int now = i;
			game.getServer().runOnServer(s -> {
				GearTest.hands(player(s), null);
				GearTest.relic(player(s), now == 0 ? "raven_eye" : "dreamcatcher");
				player(s).setAttached(ModAttachments.FOCUS, 10);
			});
			context.waitTicks(125);
			game.getServer().runOnServer(s -> focus[now] = Combat.focus(player(s)));
		}
		check(focus[0] == 10 && focus[1] >= 13 && focus[1] <= 14, "focus comes by itself: " + focus[0] + " and " + focus[1]);

		BlockPos[] wall = new BlockPos[1];
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.relic(p, "raven_eye");
			wall[0] = p.blockPosition().offset(3, 0, 4);
			BlockPos.betweenClosed(wall[0].offset(-1, 0, 0), wall[0].offset(3, 4, 0)).forEach(at -> p.level().setBlockAndUpdate(at, Blocks.STONE.defaultBlockState()));
			GearTest.zombie(p, 5, 7);
			GearTest.zombie(p, -2, 6);
		});
		context.waitTicks(25);
		context.takeScreenshot("raven_eye");
		game.getServer().runOnServer(s -> {
			check(zombies(s).getFirst().hasEffect(MobEffects.GLOWING) && !zombies(s).getLast().hasEffect(MobEffects.GLOWING), "only behind the wall: " + GearTest.state(s));
			BlockPos.betweenClosed(wall[0].offset(-1, 0, 0), wall[0].offset(3, 4, 0)).forEach(at -> player(s).level().removeBlock(at, false));
		});
		GearTest.clear(game);

		for (String relic : new String[] {"raven_eye", "idol_bead"}) {
			game.getServer().runOnServer(s -> {
				GearTest.relic(player(s), relic);
				Zombie z = GearTest.zombie(player(s), 0, 4);
				z.setLastHurtByMob(player(s));
				Combat.stagger(z, 20);
			});
			context.waitTicks(28);
			game.getServer().runOnServer(s -> check(Combat.staggered(zombies(s).getFirst()) == relic.equals("idol_bead"), "off balance longer with " + relic));
			context.waitTicks(16);
			game.getServer().runOnServer(s -> check(!Combat.staggered(zombies(s).getFirst()), "but not forever with " + relic));
			GearTest.clear(game);
		}

		for (String relic : new String[] {"raven_eye", "bubble_ring"}) {
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				PlayerProgress progress = Progression.get(p);
				GearTest.hands(p, "stitchblade");
				GearTest.relic(p, relic);
				Progression.set(p, new PlayerProgress(50, 0, 0, 0, List.of(), Set.of(), Set.of(), new SkillBook(Set.of(Skill.WHIRLWIND), List.of(), true)));
				Skills.assign(p, "0 " + Skill.WHIRLWIND.id());
				Combat.fighter(p).ready.clear();
				p.setAttached(ModAttachments.FOCUS, 100);
				Skills.use(p, "0");
				int paid = 100 - Combat.focus(p);
				int price = Skill.WHIRLWIND.focus;
				double less = 1 - 0.05 * io.github.crystalbound.gear.Accessories.power(p, "bubble_ring");
				check(paid == (int) (price * less) && RealmEffectsB.focus(p, 20) == (int) (20 * less) && relic.equals("bubble_ring") == less < 1, relic + " and the price of " + price + ": " + paid);
				Progression.set(p, progress);
			});
			context.waitTicks(20);
		}
		context.runOnClient(mc -> check(RealmEffectsB.focus(mc.player, 20) == (int) (20 * (1 - 0.05 * io.github.crystalbound.gear.Accessories.power(mc.player, "bubble_ring"))) && RealmEffectsB.focus(mc.player, 20) < 20, "the client knows the price"));
		game.getServer().runOnServer(s -> player(s).setAttached(ModAttachments.ACCESSORIES, List.of()));
	}

	private static void staffs(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "slumber_staff");
			Combat.fighter(player(s)).dreams = 0;
			firm(player(s), 0, 5);
		});
		context.waitTicks(20);
		context.getInput().pressMouse(0);
		context.waitTicks(12);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Zombie z = zombies(s).getFirst();
			check(Combat.fighter(p).dreams == 1, "a hit counts: " + Combat.fighter(p).dreams + " " + GearTest.state(s));
			for (int i = 0; i < 3; i++) {
				GearEffects.afterHit(p, z, p.getMainHandItem(), Element.NEUTRAL, false, false, false);
			}
			check(!Combat.held(z), "four are not enough");
			z.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.25);
			z.setTarget(p);
		});
		context.waitTicks(4);
		context.getInput().pressMouse(0);
		context.waitTicks(10);
		context.takeScreenshot("weapon_slumber_staff");
		double[] from = new double[1];
		game.getServer().runOnServer(s -> {
			check(Combat.held(zombies(s).getFirst()), "the fifth makes it sleep: " + GearTest.state(s));
			from[0] = zombies(s).getFirst().getZ();
		});
		context.waitTicks(30);
		game.getServer().runOnServer(s -> check(Combat.held(zombies(s).getFirst()) && Math.abs(zombies(s).getFirst().getZ() - from[0]) < 0.3, "it stays where it is: " + from[0] + " " + GearTest.state(s)));
		context.waitTicks(40);
		game.getServer().runOnServer(s -> check(!Combat.held(zombies(s).getFirst()) && from[0] - zombies(s).getFirst().getZ() > 0.5, "and wakes up again: " + from[0] + " " + GearTest.state(s)));
		GearTest.clear(game);
		home(game, 0, 0);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "totem_staff");
			for (int x = -1; x <= 1; x++) {
				firm(player(s), x * Math.tan(Math.toRadians(6)) * 9, 9);
			}
		});
		context.waitTicks(20);
		context.getInput().pressMouse(0);
		context.waitTicks(4);
		context.takeScreenshot("weapon_totem_staff");
		context.waitTicks(10);
		game.getServer().runOnServer(s -> {
			check(zombies(s).stream().allMatch(RealmBTest::hurt), "three heads, three targets: " + GearTest.state(s));
			check(player(s).level().getEntitiesOfClass(Bolt.class, player(s).getBoundingBox().inflate(30)).isEmpty(), "all bolts have hit");
		});
		GearTest.clear(game);
		// Close by all three hit the same one.
		game.getServer().runOnServer(s -> firm(player(s), 0, 2.2));
		context.waitTicks(20);
		context.getInput().pressMouse(0);
		context.waitTicks(10);
		float[] three = new float[1];
		game.getServer().runOnServer(s -> three[0] = zombies(s).getFirst().getMaxHealth() - zombies(s).getFirst().getHealth());
		GearTest.clear(game);
		game.getServer().runOnServer(s -> firm(player(s), zombieAside(), 9));
		context.waitTicks(20);
		context.getInput().pressMouse(0);
		context.waitTicks(14);
		game.getServer().runOnServer(s -> {
			float one = zombies(s).getFirst().getMaxHealth() - zombies(s).getFirst().getHealth();
			check(one > 0 && three[0] > one * 2.3, "close by all of them count: " + three[0] + " and one alone " + one);
		});
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "bubble_wand");
			firm(player(s), 0, 5);
		});
		context.waitTicks(20);
		context.getInput().pressMouse(0);
		context.waitTicks(16);
		context.takeScreenshot("weapon_bubble_wand");
		game.getServer().runOnServer(s -> {
			Zombie z = zombies(s).getFirst();
			check(Combat.held(z) && z.hasEffect(MobEffects.LEVITATION) && z.getY() > player(s).getY() + 0.1, "the bubble carries it up: " + GearTest.state(s));
		});
		context.waitTicks(35);
		game.getServer().runOnServer(s -> check(!Combat.held(zombies(s).getFirst()), "and bursts"));
		context.getInput().pressMouse(0);
		context.waitTicks(12);
		game.getServer().runOnServer(s -> check(!Combat.held(zombies(s).getFirst()), "no second one at once"));
		GearTest.clear(game);
	}

	private static double zombieAside() {
		return Math.tan(Math.toRadians(6)) * 9;
	}

	private static void blades(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "stitchblade");
			p.setHealth(10);
			Zombie z = GearTest.zombie(p, 0, 2);
			z.setHealth(1);
		});
		context.waitTicks(20);
		float[] before = new float[1];
		game.getServer().runOnServer(s -> before[0] = player(s).getHealth());
		context.getInput().pressMouse(0);
		context.waitTicks(3);
		context.takeScreenshot("weapon_stitchblade");
		game.getServer().runOnServer(s -> {
			float more = player(s).getHealth() - before[0];
			check(more > 1.5 && more < 3.1, "a victory closes wounds: " + before[0] + " to " + player(s).getHealth());
		});
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "threshold_blade");
			Zombie z = GearTest.zombie(p, 0, 2);
			Combat.fighter(p).combo = 0;
			z.yBodyRot = 180;
			float front = GearTest.blow(p, z);
			Combat.fighter(p).combo = 0;
			z.yBodyRot = 0;
			float back = GearTest.blow(p, z);
			check(Math.abs(back / front - 1.3) < 0.05, "from behind it hurts more: " + front + " " + back);
		});
		context.waitTicks(15);
		context.takeScreenshot("weapon_threshold_blade");
		GearTest.clear(game);

		double[] start = new double[1];
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "plumed_spear");
			start[0] = p.getY();
			p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
			p.teleportTo(p.level(), 0.5, p.getY() + 14, 0.5, Set.of(), 0, -50, true);
		});
		GearTest.heavy(context);
		double[] from = new double[2];
		game.getServer().runOnServer(s -> {
			check(!player(s).onGround(), "still in the air");
			from[0] = player(s).getY();
			from[1] = player(s).getZ();
		});
		context.waitTicks(5);
		context.takeScreenshot("weapon_plumed_spear");
		game.getServer().runOnServer(s -> {
			check(player(s).getY() > from[0] + 1.5 && player(s).getZ() > from[1] + 1.5, "up into the sky: " + (player(s).getY() - from[0]) + " " + (player(s).getZ() - from[1]));
			player(s).teleportTo(player(s).level(), 0.5, start[0], 0.5, Set.of(), 0, 0, true);
			player(s).removeAllEffects();
		});
		context.waitTicks(10);
		GearTest.clear(game);
	}

	private static void shot(ClientGameTestContext context) {
		context.getInput().holdMouse(1);
		context.waitTicks(26);
		context.getInput().releaseMouse(1);
	}

	private static void bows(ClientGameTestContext context, TestSingleplayerContext game) {
		for (boolean marked : new boolean[] {false, true}) {
			home(game, 0, 0);
			game.getServer().runOnServer(s -> {
				GearTest.hands(player(s), "raven_bow");
				firm(player(s), 0, 9);
			});
			if (marked) {
				GearTest.heavy(context);
				context.waitTicks(12);
				game.getServer().runOnServer(s -> {
					Zombie z = zombies(s).getFirst();
					check(hurt(z) && Combat.marked(z) && z.hasEffect(MobEffects.GLOWING), "a heavy shot marks: " + GearTest.state(s));
					z.setHealth(z.getMaxHealth());
				});
			}
			home(game, 25, -5);
			context.waitTicks(8);
			context.getInput().holdMouse(1);
			context.waitTicks(26);
			context.getInput().releaseMouse(1);
			context.waitTicks(3);
			context.takeScreenshot("weapon_raven_bow_" + marked);
			context.waitTicks(20);
			game.getServer().runOnServer(s -> check(hurt(zombies(s).getFirst()) == marked, "an arrow beside it, marked " + marked + ": " + GearTest.state(s)));
			GearTest.clear(game);
		}

		home(game, 0, 0);
		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "popping_bow");
			firm(player(s), 0, 7);
			firm(player(s), 1.8, 7.5);
			firm(player(s), 5, 7);
		});
		context.waitTicks(8);
		shot(context);
		context.waitTicks(5);
		context.takeScreenshot("weapon_popping_bow");
		context.waitTicks(8);
		game.getServer().runOnServer(s -> {
			List<Zombie> all = zombies(s);
			check(hurt(all.get(0)) && hurt(all.get(1)) && !hurt(all.get(2)), "it hurts who stands around: " + GearTest.state(s));
			check(all.get(0).getHealth() < all.get(1).getHealth(), "the others less");
		});
		GearTest.clear(game);
		home(game, 0, 25);
		game.getServer().runOnServer(s -> firm(player(s), 1.4, 3.5));
		context.waitTicks(8);
		shot(context);
		context.waitTicks(10);
		game.getServer().runOnServer(s -> {
			check(hurt(zombies(s).getFirst()), "on the ground, too: " + GearTest.state(s));
			check(player(s).level().getEntitiesOfClass(AbstractArrow.class, player(s).getBoundingBox().inflate(20)).isEmpty(), "and the arrow is gone");
		});
		GearTest.clear(game);
		home(game, 0, 0);
	}

	private static void shield(ClientGameTestContext context, TestSingleplayerContext game) {
		float[] lost = new float[4];
		String[] shields = {"temple_gate", "castle_gate"};
		for (int i = 0; i < 2; i++) {
			int now = i;
			game.getServer().runOnServer(s -> {
				GearTest.hands(player(s), "stitchblade");
				player(s).setItemInHand(InteractionHand.OFF_HAND, GearTest.stack(shields[now]));
				GearTest.zombie(player(s), 0, 2.5);
			});
			context.waitTicks(5);
			context.getInput().holdMouse(1);
			context.waitTicks(25);
			context.takeScreenshot("shield_" + shields[i] + "_raised");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(3);
			context.takeScreenshot("shield_" + shields[i] + "_worn");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				check(p.isBlocking(), shields[now] + " blocks");
				Zombie z = zombies(s).getFirst();
				FakePlayer friend = FakePlayer.get(p.level());
				friend.setGameMode(GameType.SURVIVAL);
				p.level().addNewPlayer(friend);
				for (int spot = 0; spot < 2; spot++) {
					// Four blocks behind the shield and to the side, then in front of it.
					friend.snapTo(p.getX() + (spot == 0 ? 3 : 0), p.getY(), p.getZ() + (spot == 0 ? -2.6 : 2));
					friend.setHealth(20);
					friend.invulnerableTime = 0;
					lost[now * 2 + spot] = Combat.incoming(friend, p.damageSources().mobAttack(z), 8);
					Combat.fighter(p).posture = 100;
				}
				p.level().removePlayerImmediately(friend, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
			});
			context.getInput().releaseMouse(1);
			context.waitTicks(5);
			GearTest.clear(game);
		}
		check(lost[0] == lost[1] && lost[2] < lost[3] * 0.5 && lost[1] == lost[3], "only the Castle Gate protects from afar: " + java.util.Arrays.toString(lost));
		game.getServer().runOnServer(s -> GearTest.hands(player(s), null));
	}
}
