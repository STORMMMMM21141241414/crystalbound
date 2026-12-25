package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsD;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;

/** The gear of Giant's Garden, Cloudstep Peaks and Abyss Gardens. The biomes themselves are visited by RealmTest. */
public class RealmDTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			GearTest.prepare(context, world);
			for (String set : new String[] {"garden", "cloudstep", "abyssal"}) {
				server(s -> GearTest.wear(player(s), set));
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(25);
				context.takeScreenshot("set_" + set);
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			}
			worn();
			giantsGarden();
			cloudstepPeaks();
			abyssGardens();
		}
	}

	private void worn() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.wear(p, "garden");
			check(Math.abs(GearEffects.posture(p) - 0.8) < 1e-6, "a block costs less posture");
			check(RealmEffectsD.wallRun(p) == 0, "wall runs as usual");
			GearTest.wear(p, "cloudstep");
			check(RealmEffectsD.wallRun(p) == 40 && GearEffects.posture(p) == 1, "wall runs last longer");
			GearTest.wear(p, "abyssal");
			p.setAirSupply(20);
			GearTest.relic(p, "giants_thimble");
		});
		context.waitTicks(12);
		server(s -> {
			ServerPlayer p = player(s);
			check(p.getAirSupply() == p.getMaxAirSupply(), "breath under water: " + p.getAirSupply());
			check(p.getMaxHealth() == 30, "five more hearts, as it is Epic: " + p.getMaxHealth());
			GearTest.relic(p, "summit_medal");
		});
		context.waitTicks(12);
		server(s -> {
			ServerPlayer p = player(s);
			check(p.getMaxHealth() == 20 && p.getHealth() <= 20, "and they go with it: " + p.getMaxHealth());
			p.getInventory().clearContent();
			Zombie zombie = GearTest.zombie(p, 0, 3);
			double level = GearEffects.factor(p, zombie);
			zombie.setPos(p.getX(), p.getY() - 2, p.getZ() + 3);
			check(Math.abs(GearEffects.factor(p, zombie) / level - 1 - 0.1 * io.github.crystalbound.gear.Accessories.power(p, "summit_medal")) < 1e-6, "more damage from above");
			check(RealmEffectsD.alphas(p.level(), p.blockPosition()) == 1, "Alphas as usual");
			GearTest.relic(p, "abyss_lure");
			check(RealmEffectsD.alphas(p.level(), p.blockPosition().offset(60, 0, 0)) == 2.5, "more Alphas");
			check(RealmEffectsD.alphas(p.level(), p.blockPosition().offset(200, 0, 0)) == 1, "but not far away");
		});
		GearTest.clear(game);
	}

	private void giantsGarden() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "needle_spear");
			Zombie first = GearTest.zombie(p, 0, 2);
			Zombie second = GearTest.zombie(p, 0, 3.5);
			Zombie third = GearTest.zombie(p, 0.3, 5);
			Zombie beside = GearTest.zombie(p, 3, 3);
			GearEffects.afterHit(p, first, p.getMainHandItem(), Element.NEUTRAL, false, false, true);
			check(second.getHealth() < second.getMaxHealth() && third.getHealth() < third.getMaxHealth() && beside.getHealth() == beside.getMaxHealth(), "a stab through all in a row: " + GearTest.state(s));
		});
		context.waitTicks(2);
		context.takeScreenshot("weapon_needle_spear");
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "tyrant_sword");
			Zombie weak = GearTest.zombie(p, 0, 2);
			Zombie other = GearTest.zombie(p, 0, 5);
			double before = GearEffects.factor(p, other);
			weak.setHealth(1);
			weak.hurtServer(p.level(), p.damageSources().playerAttack(p), 10);
			check(!weak.isAlive() && Math.abs(GearEffects.factor(p, other) / before - 1.15) < 1e-6, "a victory makes stronger: " + GearEffects.factor(p, other) / before);
		});
		context.waitTicks(3);
		context.takeScreenshot("weapon_tyrant_sword");
		context.waitTicks(165);
		server(s -> check(GearEffects.factor(player(s), GearTest.zombies(s).stream().filter(LivingEntity::isAlive).findFirst().orElseThrow()) == 1, "for 8 seconds"));
		GearTest.clear(game);
	}

	private void cloudstepPeaks() {
		for (String weapon : new String[] {"needle_spear", "nimbus_pole"}) {
			server(s -> {
				GearTest.hands(player(s), weapon);
				GearTest.zombie(player(s), 0, 8);
			});
			GearTest.heavy(context);
			context.waitTicks(2);
			if (weapon.equals("nimbus_pole")) {
				context.takeScreenshot("weapon_nimbus_pole");
			}
			server(s -> check(GearTest.zombies(s).getFirst().getHealth() < GearTest.zombies(s).getFirst().getMaxHealth() == weapon.equals("nimbus_pole"), weapon + " and an enemy 8 blocks away: " + GearTest.state(s)));
			context.waitTicks(20);
			GearTest.clear(game);
		}
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "skybow");
			Zombie zombie = GearTest.zombie(p, 0, 8);
			check(GearEffects.factor(p, zombie) == 1, "nothing from near");
			zombie.setPos(p.getX(), p.getY(), p.getZ() + 25);
			check(Math.abs(GearEffects.factor(p, zombie) - 1.2) < 1e-6, "20% from 25 blocks: " + GearEffects.factor(p, zombie));
			zombie.setPos(p.getX(), p.getY(), p.getZ() + 60);
			check(Math.abs(GearEffects.factor(p, zombie) - 1.4) < 1e-6, "never more than 40%");
		});
		context.waitTicks(3);
		context.takeScreenshot("weapon_skybow");
		GearTest.clear(game);
	}

	private void abyssGardens() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "coral_saber");
			// Zombies cannot be poisoned.
			PalEntity pal = (PalEntity) ModEntities.byName("runebuck").create(p.level(), EntitySpawnReason.COMMAND);
			pal.snapTo(p.position().add(0, 0, 3));
			pal.setNoAi(true);
			pal.setPalLevel(10);
			p.level().addFreshEntity(pal);
			GearEffects.afterHit(p, pal, p.getMainHandItem(), Element.NEUTRAL, false, false, true);
			check(!pal.hasEffect(MobEffects.POISON), "no poison before the third hit");
			GearEffects.afterHit(p, pal, p.getMainHandItem(), Element.NEUTRAL, true, false, true);
			check(pal.hasEffect(MobEffects.POISON), "the third hit poisons");
		});
		context.waitTicks(3);
		context.takeScreenshot("weapon_coral_saber");
		server(s -> player(s).level().getEntitiesOfClass(PalEntity.class, player(s).getBoundingBox().inflate(20)).forEach(PalEntity::discard));
		GearTest.clear(game);

		server(s -> {
			GearTest.hands(player(s), "bridal_staff");
			GearTest.zombie(player(s), 0, 8);
		});
		context.waitTicks(30);
		context.getInput().pressMouse(0);
		context.waitTicks(6);
		server(s -> {
			List<Bolt> bolts = player(s).level().getEntitiesOfClass(Bolt.class, player(s).getBoundingBox().inflate(20));
			check(bolts.size() == 1 && bolts.getFirst().distanceTo(player(s)) < 3, "the bolt circles: " + bolts);
			check(GearTest.zombies(s).getFirst().getHealth() == GearTest.zombies(s).getFirst().getMaxHealth(), "and has not hit yet");
		});
		context.waitTicks(4);
		context.takeScreenshot("weapon_bridal_staff");
		context.waitTicks(20);
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() < GearTest.zombies(s).getFirst().getMaxHealth(), "then it flies: " + GearTest.state(s)));
		GearTest.clear(game);
	}

	private void server(Consumer<MinecraftServer> task) {
		game.getServer().runOnServer(task::accept);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
