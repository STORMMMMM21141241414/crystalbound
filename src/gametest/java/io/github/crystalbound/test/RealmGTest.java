package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsG;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/** The gear of Thunder Steps, Shattered Moor and Starfall Crater. The biomes themselves are visited by RealmTest. */
public class RealmGTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			GearTest.prepare(context, world);
			for (String set : new String[] {"thunderstep", "shattered", "starfall"}) {
				server(s -> GearTest.wear(player(s), set));
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(25);
				context.takeScreenshot("set_" + set);
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			}
			worn();
			thunderSteps();
			shatteredMoor();
			starfallCrater();
		}
	}

	private void worn() {
		server(s -> {
			ServerPlayer p = player(s);
			Progression.set(p, new PlayerProgress(50, 0, 0, 0, List.of(), Set.of(), Set.of(), new SkillBook(Set.of(Skill.DASH, Skill.AIR_DASH, Skill.GLIDE), List.of(), true)));
			GearTest.wear(p, null);
		});
		for (boolean set : new boolean[] {false, true}) {
			server(s -> {
				ServerPlayer p = player(s);
				GearTest.wear(p, set ? "thunderstep" : null);
				p.teleportTo(p.level(), 0.5, p.getY() + 14, 0.5, Set.of(), 0, 0, true);
			});
			context.waitTicks(3);
			int[] first = new int[1];
			dodge();
			server(s -> first[0] = Combat.fighter(player(s)).dodgedAt);
			context.waitTicks(4);
			dodge();
			server(s -> {
				check(first[0] > player(s).tickCount - 20, "dashes in the air");
				check(Combat.fighter(player(s)).dodgedAt > first[0] == set, "a second time only with the set: " + set + " " + first[0] + " " + Combat.fighter(player(s)).dodgedAt);
				first[0] = Combat.fighter(player(s)).dodgedAt;
			});
			context.waitTicks(4);
			dodge();
			server(s -> check(Combat.fighter(player(s)).dodgedAt == first[0], "never a third time"));
			context.waitTicks(50);
		}

		server(s -> {
			ServerPlayer p = player(s);
			p.setHealth(p.getMaxHealth());
			GearTest.wear(p, "shattered");
			Zombie zombie = GearTest.zombie(p, 0, 5);
			check(GearTest.bite(p, zombie, 4) == 0, "the first hit misses");
			check(GearTest.bite(p, zombie, 4) > 0, "but not the second");
			p.setHealth(p.getMaxHealth());
			GearTest.wear(p, null);
			GearTest.relic(p, "gravity_bead");
			GearTest.zombie(p, 3, 5);
			Combat.fighter(p).heavy = true;
			GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, false, true, true);
			Combat.fighter(p).heavy = false;
		});
		context.waitTicks(3);
		context.takeScreenshot("gravity_bead");
		context.waitTicks(9);
		server(s -> {
			List<Zombie> all = GearTest.zombies(s);
			check(all.get(0).distanceTo(all.get(1)) < 2, "both stand together: " + GearTest.state(s));
		});
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			GearTest.relic(p, "orbit_ring");
			var cow = net.minecraft.world.entity.EntityType.COW.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			cow.setPos(p.getX(), p.getY(), p.getZ() + 1.9);
			cow.setNoAi(true);
			p.level().addFreshEntity(cow);
		});
		context.waitTicks(30);
		server(s -> {
			ServerPlayer p = player(s);
			var cow = p.level().getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, p.getBoundingBox().inflate(5)).getFirst();
			check(cow.getHealth() == cow.getMaxHealth(), "stars leave everybody alone who wants nothing");
			cow.discard();
			GearTest.zombie(p, 0, 1.9).setTarget(p);
		});
		context.waitTicks(20);
		context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		context.waitTicks(5);
		context.takeScreenshot("orbit_ring");
		context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() < GearTest.zombies(s).getFirst().getMaxHealth(), "but hit who fights: " + GearTest.state(s)));
		GearTest.clear(game);

		// A glide from the same height with and without the feather
		double[] height = new double[2];
		for (int i = 0; i < 2; i++) {
			int n = i;
			server(s -> {
				ServerPlayer p = player(s);
				GearTest.relic(p, n == 0 ? "summit_medal" : "cloud_feather");
				p.teleportTo(p.level(), 0.5, p.getY() + 14, 0.5, Set.of(), 0, 0, true);
			});
			context.waitTicks(3);
			context.getInput().holdKey(o -> o.keyJump);
			context.waitTicks(28);
			server(s -> height[n] = player(s).getY());
			context.getInput().releaseKey(o -> o.keyJump);
			// Nobody shall die of the way down: who has just respawned cannot be hurt.
			server(s -> player(s).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 45)));
			context.waitTicks(10);
			server(s -> player(s).teleportTo(0.5, -60, 9));
			context.waitTicks(40);
		}
		check(height[1] > height[0] + 3, "the feather lifts: " + height[0] + " " + height[1]);

		Vec3[] ground = new Vec3[1];
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.relic(p, "summit_medal");
			GearTest.wear(p, "starfall");
			p.setHealth(p.getMaxHealth());
			ground[0] = p.position();
		});
		context.waitTicks(15);
		server(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), 0.5, p.level().getMinY() - 60, 0.5, Set.of(), 0, 0, true);
			p.invulnerableTime = 0;
			p.hurtServer(p.level(), p.damageSources().fellOutOfWorld(), 4);
		});
		context.waitTicks(5);
		server(s -> {
			ServerPlayer p = player(s);
			check(p.position().distanceTo(ground[0]) < 2 && p.getHealth() == p.getMaxHealth(), "back on the ground: " + p.position() + " " + p.getHealth());
		});
		context.waitTicks(25);
		server(s -> {
			ServerPlayer p = player(s);
			p.invulnerableTime = 0;
			p.hurtServer(p.level(), p.damageSources().fellOutOfWorld(), 4);
			check(p.getHealth() < p.getMaxHealth(), "only once in 5 minutes: " + p.getHealth() + " " + p.getAbsorptionAmount() + " " + p.isInvulnerableTo(p.level(), p.damageSources().fellOutOfWorld()) + " " + p.isAlive());
			p.setHealth(p.getMaxHealth());
			GearTest.wear(p, null);
		});
	}

	private void dodge() {
		context.getInput().pressKey(io.github.crystalbound.client.CrystalboundClient.DODGE);
		context.waitTicks(3);
	}

	private void thunderSteps() {
		server(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), 0.5, p.getY(), 0.5, Set.of(), 0, 0, true);
			GearTest.hands(p, "thunderspear");
			Zombie zombie = GearTest.zombie(p, 0, 3);
			check(GearEffects.factor(p, zombie) == 1, "an ordinary stab");
			Combat.fighter(p).heavy = true;
			check(GearEffects.factor(p, zombie) == 1, "a heavy one on the ground");
			p.setOnGround(false);
			check(GearEffects.factor(p, zombie) == 2, "twice from the air: " + GearEffects.factor(p, zombie));
			Combat.fighter(p).heavy = false;
			p.setOnGround(true);
			GearTest.hands(p, "stormstring_bow");
			for (double[] at : new double[][] {{2, 5}, {-2, 5}, {0, 6}, {3, 7}}) {
				GearTest.zombie(p, at[0], at[1]);
			}
			GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, false, false, false);
			check(GearTest.zombies(s).stream().filter(z -> z.getHealth() < z.getMaxHealth()).count() == 3, "it jumps to three others: " + GearTest.state(s));
		});
		context.waitTicks(2);
		context.takeScreenshot("weapon_stormstring_bow");
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "harvest_sword");
			p.setItemInHand(InteractionHand.OFF_HAND, GearTest.stack("basalt_buckler"));
			GearTest.zombie(p, 0, 6);
		});
		context.waitTicks(30);
		context.getInput().holdMouse(1);
		context.waitTicks(3);
		server(s -> GearTest.bite(player(s), GearTest.zombies(s).getFirst(), 5));
		context.waitTicks(2);
		context.takeScreenshot("shield_basalt_buckler");
		float[] health = new float[1];
		server(s -> {
			health[0] = GearTest.zombies(s).getFirst().getHealth();
			check(health[0] < GearTest.zombies(s).getFirst().getMaxHealth(), "lightning after a perfect block: " + GearTest.state(s));
		});
		context.waitTicks(25);
		server(s -> GearTest.bite(player(s), GearTest.zombies(s).getFirst(), 5));
		context.waitTicks(3);
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() == health[0], "nothing after a late one"));
		context.getInput().releaseMouse(1);
		GearTest.clear(game);
	}

	private void shatteredMoor() {
		server(s -> {
			ServerPlayer p = player(s);
			p.setHealth(p.getMaxHealth());
			GearTest.hands(p, "riftsword");
			Zombie zombie = GearTest.zombie(p, 0, 3);
			GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, false, true, true);
		});
		context.waitTicks(14);
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() == GearTest.zombies(s).getFirst().getMaxHealth(), "not yet"));
		context.waitTicks(8);
		context.takeScreenshot("weapon_riftsword");
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() < GearTest.zombies(s).getFirst().getMaxHealth(), "the second cut"));
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "gravity_staff");
			Zombie zombie = GearTest.zombie(p, 0, 7);
			GearTest.zombie(p, 4, 7);
			GearTest.zombie(p, -4, 7);
			GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, false, false, false);
		});
		context.waitTicks(4);
		context.takeScreenshot("weapon_gravity_staff");
		context.waitTicks(10);
		server(s -> check(GearTest.zombies(s).stream().allMatch(z -> Math.abs(z.getX() - player(s).getX()) < 2.2), "all in one place: " + GearTest.state(s)));
		GearTest.clear(game);
	}

	private void starfallCrater() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "comet_spear");
			Zombie near = GearTest.zombie(p, 0, 1);
			Zombie far = GearTest.zombie(p, 0, 6);
			Combat.fighter(p).heavy = true;
			check(near(GearEffects.factor(p, near), 1) && near(GearEffects.factor(p, far), 1.6), "stronger over a distance: " + GearEffects.factor(p, near) + " " + GearEffects.factor(p, far));
			Combat.fighter(p).heavy = false;
		});
		GearTest.clear(game);
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "zodiac_bow");
			Zombie left = GearTest.zombie(p, 2, 6);
			Zombie right = GearTest.zombie(p, -2, 6);
			Zombie back = GearTest.zombie(p, 0, 9);
			for (Zombie zombie : List.of(left, right, back, left)) {
				GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, false, false, false);
			}
		});
		context.waitTicks(5);
		server(s -> {
			check(GearTest.zombies(s).stream().allMatch(z -> z.getHealth() == z.getMaxHealth()), "four stars do nothing");
			ServerPlayer p = player(s);
			GearEffects.afterHit(p, GearTest.zombies(s).getLast(), p.getMainHandItem(), Element.NEUTRAL, false, false, false);
		});
		context.waitTicks(3);
		context.takeScreenshot("weapon_zodiac_bow");
		server(s -> check(GearTest.zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth()), "the fifth hurts all: " + GearTest.state(s)));
		GearTest.clear(game);
		server(s -> RealmEffectsG.starfall(player(s)));
		context.waitTicks(30);
		server(s -> {
			List<ItemEntity> found = player(s).level().getEntitiesOfClass(ItemEntity.class, player(s).getBoundingBox().inflate(40));
			check(found.stream().anyMatch(i -> i.getItem().is(GearTest.stack("star_iron").getItem())), "a star leaves iron: " + found);
		});
	}

	private static boolean near(double a, double b) {
		return Math.abs(a - b) < 0.02;
	}

	private void server(Consumer<MinecraftServer> task) {
		game.getServer().runOnServer(task::accept);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
