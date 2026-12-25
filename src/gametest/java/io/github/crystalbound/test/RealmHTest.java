package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsH;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.entity.PalEntity;
import net.minecraft.world.phys.Vec3;

/** The gear of the last five biomes. The biomes themselves are visited by RealmTest. */
public class RealmHTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			GearTest.prepare(context, world);
			server(s -> Progression.set(player(s), new PlayerProgress(50, 0, 0, 0, List.of(), Set.of(), Set.of(), new SkillBook(Set.of(Skill.DASH), List.of(), true))));
			for (String set : new String[] {"clockwork", "serpent", "silent", "worldroot", "tempest"}) {
				server(s -> GearTest.wear(player(s), set));
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(25);
				context.takeScreenshot("set_" + set);
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			}
			server(s -> GearTest.wear(player(s), null));
			clockworkCaves();
			serpentMangroves();
			silentDeep();
			worldroot();
			tempestCrown();
		}
	}

	private static float lost(Zombie zombie) {
		return zombie.getMaxHealth() - zombie.getHealth();
	}

	private static void strike(ServerPlayer p, Zombie zombie, boolean third, boolean melee) {
		GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, third, false, melee);
	}

	private void dodge() {
		context.getInput().pressKey(io.github.crystalbound.client.CrystalboundClient.DODGE);
		context.waitTicks(3);
	}

	/** Speed of an arrow after the string was held for a moment only. */
	private double shot() {
		context.getInput().holdMouse(1);
		context.waitTicks(4);
		context.getInput().releaseMouse(1);
		context.waitTicks(2);
		double[] speed = new double[1];
		server(s -> {
			List<AbstractArrow> arrows = player(s).level().getEntitiesOfClass(AbstractArrow.class, player(s).getBoundingBox().inflate(60));
			speed[0] = arrows.stream().mapToDouble(a -> a.getDeltaMovement().length()).max().orElse(0);
			arrows.forEach(AbstractArrow::discard);
		});
		return speed[0];
	}

	private void clockworkCaves() {
		double[] dig = new double[1];
		server(s -> {
			ServerPlayer p = player(s);
			dig[0] = p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
			check(GearEffects.cooldown(p, 100) == 100, "usual rest of a skill");
			GearTest.relic(p, "pocket_hour");
			check(GearEffects.cooldown(p, 100) == 92, "a shorter one: " + GearEffects.cooldown(p, 100));
			GearTest.hands(p, "second_hand");
			GearTest.wear(p, "clockwork");
			Zombie zombie = GearTest.zombie(p, 0, 3);
			for (int i = 1; i <= 24; i++) {
				check(GearEffects.factor(p, zombie) == (i % 12 == 0 ? 3 : 1), "hit " + i + ": " + GearEffects.factor(p, zombie));
				strike(p, zombie, false, true);
			}
		});
		context.waitTicks(12);
		server(s -> {
			ServerPlayer p = player(s);
			check(Math.abs(p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) - dig[0] * 1.2) < 0.01, "digs faster: " + p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED));
			GearTest.wear(p, null);
		});
		GearTest.clear(game);
		server(s -> GearTest.hands(player(s), "clockbow"));
		context.waitTicks(10);
		double before = shot();
		context.waitTicks(5);
		dodge();
		context.waitTicks(12);
		double drawn = shot();
		double after = shot();
		check(drawn > before * 1.8 && drawn > after * 1.8, "drawn at once, but only once: " + before + " " + drawn + " " + after);
	}

	private void serpentMangroves() {
		server(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), 0.5, p.getY(), 0.5, Set.of(), 0, 0, true);
			GearTest.hands(p, "gaze_staff");
			Zombie zombie = GearTest.zombie(p, 0, 4);
			for (int i = 0; i < 4; i++) {
				strike(p, zombie, false, false);
			}
			check(!Combat.staggered(zombie), "four looks do nothing");
			strike(p, zombie, false, false);
			check(Combat.staggered(zombie), "the fifth petrifies");
		});
		context.waitTicks(4);
		context.takeScreenshot("weapon_gaze_staff");
		context.waitTicks(45);
		server(s -> check(!Combat.staggered(GearTest.zombies(s).getFirst()), "not for long"));
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "viper_spear");
			strike(p, GearTest.zombie(p, 2, 4), false, true);
			Zombie more = GearTest.zombie(p, -2, 4);
			for (int i = 0; i < 9; i++) {
				strike(p, more, false, true);
			}
		});
		context.waitTicks(45);
		context.takeScreenshot("weapon_viper_spear");
		server(s -> {
			float one = lost(GearTest.zombies(s).stream().max(java.util.Comparator.comparingDouble(Zombie::getX)).orElseThrow());
			float five = lost(GearTest.zombies(s).stream().min(java.util.Comparator.comparingDouble(Zombie::getX)).orElseThrow());
			check(one > 0 && five > one * 3 && five < one * 6, "five doses at most: " + one + " " + five);
		});
		GearTest.clear(game);

		for (boolean bracelet : new boolean[] {false, true}) {
			server(s -> {
				ServerPlayer p = player(s);
				GearTest.hands(p, null);
				GearTest.relic(p, bracelet ? "coil_bracelet" : "pocket_hour");
				GearTest.wear(p, "serpent");
				p.setHealth(p.getMaxHealth());
				p.getFoodData().setFoodLevel(10);
				GearTest.bite(p, GearTest.zombie(p, 0, 3), 5);
				p.setHealth(5);
			});
			context.waitTicks(45);
			server(s -> {
				check(lost(GearTest.zombies(s).getFirst()) > 0, "who bites is poisoned: " + GearTest.state(s));
				check(player(s).getHealth() > 5 == bracelet, "the poison heals with the bracelet: " + bracelet + " " + player(s).getHealth());
				GearTest.wear(player(s), null);
			});
			GearTest.clear(game);
		}
	}

	private void silentDeep() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "hushblade");
			check(GearEffects.factor(p, GearTest.zombie(p, 0, 3)) == 1, "nothing for who stands");
		});
		context.getInput().holdKey(o -> o.keyShift);
		context.waitTicks(5);
		server(s -> {
			ServerPlayer p = player(s);
			Zombie zombie = GearTest.zombies(s).getFirst();
			check(GearEffects.factor(p, zombie) == 3, "three times for who sneaks: " + GearEffects.factor(p, zombie));
			strike(p, zombie, false, true);
			check(GearEffects.factor(p, zombie) == 1, "only the first hit");
		});
		context.getInput().releaseKey(o -> o.keyShift);
		context.waitTicks(5);
		GearTest.clear(game);
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "null_staff");
			PalEntity pal = (PalEntity) ModEntities.byName("cindercherub").create(p.level(), EntitySpawnReason.COMMAND);
			pal.setPos(p.getX(), p.getY(), p.getZ() + 5);
			check(!RealmEffectsH.muted(pal), "it can use abilities");
			GearEffects.afterHit(p, pal, p.getMainHandItem(), Element.NEUTRAL, false, false, false);
			check(RealmEffectsH.muted(pal), "not any more");
			pal.tickCount += 61;
			check(!RealmEffectsH.muted(pal), "but again after three seconds");

			check(steps(p), "steps can be heard");
			GearTest.wear(p, "silent");
			check(!steps(p), "not with the set");
			GearTest.wear(p, null);
			check(RealmEffectsH.smoke(p) == 0, "usual smoke");
			GearTest.relic(p, "quiet_collar");
			check(RealmEffectsH.smoke(p) == 60, "longer smoke");
		});
	}

	private static boolean steps(ServerPlayer p) {
		try {
			var method = net.minecraft.world.entity.player.Player.class.getDeclaredMethod("getMovementEmission");
			method.setAccessible(true);
			return ((Enum<?>) method.invoke(p)).name().equals("ALL");
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private void worldroot() {
		for (String set : new String[] {null, "worldroot"}) {
			server(s -> {
				ServerPlayer p = player(s);
				GearTest.wear(p, set);
				p.getFoodData().setFoodLevel(10);
				p.setHealth(5);
			});
			context.waitTicks(85);
			server(s -> check(player(s).getHealth() > 5 == (set != null), "heals by day: " + set + " " + player(s).getHealth()));
		}
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.wear(p, null);
			p.setHealth(p.getMaxHealth());
			GearTest.relic(p, "pocket_hour");
			Combat.addFocus(p, 500);
			check(Combat.focus(p) == 100, "usual focus: " + Combat.focus(p));
			GearTest.relic(p, "heartwood_sigil");
			Combat.addFocus(p, 500);
			check(Combat.focus(p) == 125, "more focus: " + Combat.focus(p));
			GearTest.hands(p, "worldleaf_blade");
			GearTest.zombie(p, 0, 4);
		});
		context.waitTicks(20);
		dodge();
		server(s -> check(GearTest.bite(player(s), GearTest.zombies(s).getFirst(), 5) == 0, "the bite misses"));
		context.waitTicks(3);
		context.takeScreenshot("weapon_worldleaf_blade");
		server(s -> check(lost(GearTest.zombies(s).getFirst()) > 0, "and is answered: " + GearTest.state(s)));
		GearTest.clear(game);
		server(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), 0.5, p.getY(), 0.5, Set.of(), 0, 0, true);
			GearTest.hands(p, "gaze_staff");
			Zombie zombie = GearTest.zombie(p, 0, 14);
			zombie.xo = zombie.getX() - 0.2;
			zombie.zo = zombie.getZ();
			check(RealmEffectsH.foresees(p, p.getEyePosition(), 1.8) == null, "another staff knows nothing");
			GearTest.hands(p, "oracle_staff");
			Vec3 way = RealmEffectsH.foresees(p, p.getEyePosition(), 1.8);
			check(way != null && way.x > 1.2 && way.x < 2, "ahead of who walks: " + way);
		});
		GearTest.clear(game);
	}

	private void tempestCrown() {
		server(s -> {
			ServerPlayer p = player(s);
			Zombie zombie = GearTest.zombie(p, 0, 4);
			RealmEffectsH.stun(p, zombie);
			check(p.hasEffect(MobEffects.SLOWNESS), "lightning stuns");
			p.removeAllEffects();
			GearTest.wear(p, "tempest");
			RealmEffectsH.stun(p, zombie);
			check(!p.hasEffect(MobEffects.SLOWNESS), "not with the set");
			GearTest.wear(p, null);
			GearTest.hands(p, "tempest_katana");
			strike(p, zombie, false, true);
		});
		context.waitTicks(4);
		server(s -> {
			check(lost(GearTest.zombies(s).getFirst()) == 0, "an ordinary hit calls nothing");
			strike(player(s), GearTest.zombies(s).getFirst(), true, true);
		});
		context.waitTicks(3);
		context.takeScreenshot("weapon_tempest_katana");
		server(s -> check(lost(GearTest.zombies(s).getFirst()) > 0, "the third calls lightning"));
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), 0.5, p.getY(), 0.5, Set.of(), 0, 0, true);
			GearTest.hands(p, "cyclone_spear");
			GearTest.zombie(p, 2.4, 6.5);
		});
		GearTest.heavy(context);
		context.waitTicks(14);
		context.takeScreenshot("weapon_cyclone_spear");
		context.waitTicks(20);
		server(s -> check(lost(GearTest.zombies(s).getFirst()) > 0 && GearTest.zombies(s).getFirst().getX() < player(s).getX() + 1.9, "drawn into the whirlwind: " + GearTest.state(s)));
		context.waitTicks(50);
		GearTest.clear(game);

		for (boolean band : new boolean[] {false, true}) {
			server(s -> {
				GearTest.relic(player(s), band ? "maelstrom_band" : "pocket_hour");
				GearTest.hands(player(s), null);
				GearTest.zombie(player(s), 1.5, 1);
			});
			context.waitTicks(50);
			dodge();
			context.takeScreenshot("relic_maelstrom_" + band);
			context.waitTicks(6);
			server(s -> check(lost(GearTest.zombies(s).getFirst()) > 0 == band, "a dodge hits all around: " + band + " " + GearTest.state(s)));
			GearTest.clear(game);
		}

		server(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), 0.5, p.getY(), 0.5, Set.of(), 0, 0, true);
			p.getFoodData().setFoodLevel(20);
			GearTest.hands(p, "harvest_sword");
			p.setItemInHand(InteractionHand.OFF_HAND, GearTest.stack("mastwall"));
			GearTest.zombie(p, 0, 7);
		});
		context.waitTicks(20);
		context.getInput().holdKey(o -> o.keySprint);
		context.getInput().holdKey(o -> o.keyUp);
		float[] left = new float[1];
		context.waitTicks(14);
		context.getInput().holdMouse(1);
		context.waitTicks(12);
		context.takeScreenshot("shield_mastwall");
		context.getInput().releaseKey(o -> o.keyUp);
		context.getInput().releaseKey(o -> o.keySprint);
		server(s -> {
			left[0] = lost(GearTest.zombies(s).getFirst());
			check(left[0] > 0 && GearTest.zombies(s).getFirst().getZ() > 8.5, "rammed away: " + GearTest.state(s) + " " + player(s).position());
		});
		context.waitTicks(40);
		server(s -> GearTest.zombies(s).getFirst().setPos(player(s).position().add(0, 0, 1.5)));
		context.waitTicks(10);
		server(s -> check(lost(GearTest.zombies(s).getFirst()) == left[0], "not while standing"));
		context.getInput().releaseMouse(1);
		GearTest.clear(game);
	}

	private void server(Consumer<MinecraftServer> task) {
		game.getServer().runOnServer(task::accept);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
