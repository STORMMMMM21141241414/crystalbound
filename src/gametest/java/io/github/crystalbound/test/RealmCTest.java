package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsC;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** The gear of Mirror Lakes, Aurora Shelf and Saffron Mesas. The biomes themselves are visited by RealmTest. */
public class RealmCTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			GearTest.prepare(context, world);
			for (String set : new String[] {"reflection", "aurora", "saffron"}) {
				server(s -> GearTest.wear(player(s), set));
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(25);
				context.takeScreenshot("set_" + set);
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			}
			sets();
			relics();
			mirrorLakes();
			auroraShelf();
			saffronMesas();
		}
	}

	private void sets() {
		server(s -> {
			ServerPlayer p = player(s);
			Zombie shooter = GearTest.zombie(p, 0, 8);
			GearTest.wear(p, "reflection");
			int glanced = 0;
			for (int i = 0; i < 20; i++) {
				p.setHealth(p.getMaxHealth());
				p.invulnerableTime = 0;
				Arrow arrow = new Arrow(p.level(), shooter, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
				glanced += p.hurtServer(p.level(), p.damageSources().arrow(arrow, shooter), 4) ? 0 : 1;
			}
			check(glanced == 2, "two of twenty arrows glance off: " + glanced);

			GearTest.wear(p, "saffron");
			float[] lost = new float[2];
			for (int i = 0; i < 2; i++) {
				p.setHealth(i == 0 ? p.getMaxHealth() : p.getMaxHealth() * 0.4F);
				p.invulnerableTime = 0;
				float before = p.getHealth();
				p.hurtServer(p.level(), p.damageSources().mobAttack(shooter), 4);
				lost[i] = before - p.getHealth();
			}
			check(Math.abs(lost[1] / lost[0] - 0.88) < 0.02, "12% less with 40% health: " + lost[0] + " " + lost[1]);
			p.setHealth(p.getMaxHealth());
			shooter.discard();

			GearTest.wear(p, "aurora");
			PalEntity pal = (PalEntity) ModEntities.byName("runebuck").create(p.level(), EntitySpawnReason.COMMAND);
			pal.snapTo(p.position().add(0, 0, 9));
			pal.setNoAi(true);
			pal.setPalLevel(10);
			p.level().addFreshEntity(pal);
			for (int i = 0; i < 10; i++) {
				p.setHealth(p.getMaxHealth());
				p.invulnerableTime = 0;
				Bolt.shoot(pal, Element.LIGHTNING, p.getEyePosition(), 3);
				Bolt bolt = p.level().getEntitiesOfClass(Bolt.class, pal.getBoundingBox().inflate(3)).getLast();
				bolt.setPos(p.getEyePosition().add(0, 0, 1.2));
				p.hurtServer(p.level(), p.damageSources().mobProjectile(bolt, pal), 3);
				if (i < 9) {
					bolt.discard();
				}
			}
			p.level().getEntitiesOfClass(Bolt.class, p.getBoundingBox().inflate(4), b -> b.getOwner() == pal).forEach(Bolt::discard);
		});
		context.waitTicks(16);
		server(s -> {
			PalEntity pal = player(s).level().getEntitiesOfClass(PalEntity.class, player(s).getBoundingBox().inflate(20)).getFirst();
			check(pal.getHealth() < pal.getMaxHealth(), "the tenth bolt flies back: " + pal.getHealth());
			pal.discard();
		});
	}

	private void relics() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.relic(p, "northern_tiara");
			check(RealmEffectsC.ice(p, 80) == 80 + (int) (40 * io.github.crystalbound.gear.Accessories.power(p, "northern_tiara")), "ice lasts longer");
			GearTest.relic(p, "gilded_coin");
			p.getInventory().clearContent();
			MerchantOffer offer = new MerchantOffer(new ItemCost(Items.DIRT, 1), new ItemStack(Items.EMERALD, 1), 9, 0, 0);
			for (int i = 0; i < 1000; i++) {
				RealmEffectsC.paid(p, offer);
			}
			int emeralds = p.getInventory().countItem(Items.EMERALD);
			check(emeralds > 100 && emeralds < 200, "about 15% more emeralds: " + emeralds);
			p.getInventory().clearContent();
			var trader = EntityType.VILLAGER.create(p.level(), EntitySpawnReason.COMMAND);
			trader.setTradingPlayer(p);
			trader.notifyTrade(new MerchantOffer(new ItemCost(Items.DIRT, 1), new ItemStack(Items.EMERALD, 20), 9, 0, 0));
			check(p.getInventory().countItem(Items.EMERALD) == 3, "a villager pays three more for twenty: " + p.getInventory().countItem(Items.EMERALD));
			p.getInventory().clearContent();

			GearTest.relic(p, "hand_mirror");
			Zombie zombie = GearTest.zombie(p, 0, 3);
			ItemStack stick = new ItemStack(Items.STICK);
			GearEffects.afterHit(p, zombie, stick, Element.FIRE, false, false, true);
			int before = Combat.focus(p);
			GearEffects.afterHit(p, zombie, stick, Element.FIRE, false, false, true);
			check(Combat.focus(p) == before, "nothing for the same element");
			if (before > 80) {
				Combat.addFocus(p, -50);
				before = Combat.focus(p);
			}
			GearEffects.afterHit(p, zombie, stick, Element.WATER, false, false, true);
			check(Combat.focus(p) == before + 10, "focus for another element: " + before + " to " + Combat.focus(p));
			GearEffects.afterHit(p, zombie, stick, Element.FIRE, false, false, true);
			check(Combat.focus(p) == before + 10, "not again at once");
		});
		GearTest.clear(game);
	}

	private void mirrorLakes() {
		server(s -> {
			GearTest.hands(player(s), "mirrorblade");
			GearTest.zombie(player(s), 0, 2);
		});
		GearTest.combo(context, game, 2);
		context.waitTicks(3);
		GearTest.hit(context, game);
		float[] health = new float[1];
		server(s -> health[0] = GearTest.zombies(s).getFirst().getHealth());
		context.waitTicks(5);
		context.takeScreenshot("weapon_mirrorblade");
		context.waitTicks(8);
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() < health[0], "the mirror image hits as well: " + health[0] + " " + GearTest.state(s)));
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "prism_bow");
			Zombie first = GearTest.zombie(p, 0, 6);
			GearTest.zombie(p, 3, 8);
			GearTest.zombie(p, -3, 8);
			GearTest.zombie(p, 0, 11);
			GearEffects.afterHit(p, first, p.getMainHandItem(), Element.NEUTRAL, false, true, false);
			List<Zombie> all = GearTest.zombies(s);
			check(all.stream().filter(z -> z.getHealth() < z.getMaxHealth()).count() == 2, "light hits two others: " + GearTest.state(s));
		});
		context.waitTicks(2);
		context.takeScreenshot("weapon_prism_bow");
		GearTest.clear(game);
	}

	private void auroraShelf() {
		server(s -> {
			GearTest.hands(player(s), "aurora_staff");
			GearTest.zombie(player(s), 0, 14);
		});
		GearTest.heavy(context);
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (int i = 0; i < 14; i++) {
			context.waitTick();
			server(s -> player(s).level().getEntitiesOfClass(Bolt.class, player(s).getBoundingBox().inflate(20)).forEach(b -> seen.add(b.getItem().toString())));
			if (i == 5) {
				context.takeScreenshot("weapon_aurora_staff");
			}
		}
		server(s -> check(seen.size() >= 3 && GearTest.zombies(s).getFirst().getHealth() < GearTest.zombies(s).getFirst().getMaxHealth(), "the bolt changes: " + seen + " " + GearTest.state(s)));
		GearTest.clear(game);

		server(s -> {
			GearTest.hands(player(s), "valkyr_lance");
			GearTest.zombie(player(s), 0, 2.5);
			GearTest.zombie(player(s), 1.5, 3.5);
		});
		GearTest.heavy(context);
		context.waitTicks(4);
		server(s -> check(GearTest.zombies(s).stream().anyMatch(LivingEntity::isFullyFrozen), "a heavy stab freezes: " + GearTest.state(s)));
		context.takeScreenshot("weapon_valkyr_lance");
		server(s -> {
			ServerPlayer p = player(s);
			Zombie frozen = GearTest.zombies(s).stream().filter(LivingEntity::isFullyFrozen).findFirst().get();
			List<Float> before = GearTest.zombies(s).stream().map(LivingEntity::getHealth).toList();
			GearTest.zombies(s).forEach(z -> z.invulnerableTime = 0);
			GearEffects.afterHit(p, frozen, p.getMainHandItem(), Element.WATER, false, false, true);
			List<Float> after = GearTest.zombies(s).stream().map(LivingEntity::getHealth).toList();
			check(!frozen.isFullyFrozen() && after.get(0) < before.get(0) && after.get(1) < before.get(1), "it shatters: " + before + " " + after);
		});
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			Zombie zombie = GearTest.zombie(p, 0, 2);
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, GearTest.stack("runeblock"));
			p.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
			RealmEffectsC.blocked(p, p.damageSources().mobAttack(zombie));
			check(zombie.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "the Runeblock slows");
			p.stopUsingItem();
		});
		GearTest.clear(game);
	}

	private void saffronMesas() {
		server(s -> {
			GearTest.hands(player(s), "dervish_sword");
			GearTest.zombie(player(s), 0, 2);
			GearTest.zombie(player(s), 0, -3);
		});
		GearTest.combo(context, game, 2);
		server(s -> {
			ServerPlayer p = player(s);
			Zombie behind = GearTest.zombies(s).stream().filter(z -> z.getZ() < p.getZ()).findFirst().orElseThrow();
			check(behind.getHealth() == behind.getMaxHealth(), "nothing behind yet");
			// Every hit takes the player a step forward.
			behind.setPos(p.getX(), p.getY(), p.getZ() - 2);
		});
		context.waitTicks(3);
		GearTest.hit(context, game);
		context.waitTicks(2);
		context.takeScreenshot("weapon_dervish_sword");
		server(s -> check(GearTest.zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth()), "the spin reaches behind: " + GearTest.state(s)));
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "vulture_bow");
			Zombie zombie = GearTest.zombie(p, 0, 5);
			double whole = GearEffects.factor(p, zombie);
			zombie.setHealth(zombie.getMaxHealth() * 0.4F);
			check(Math.abs(GearEffects.factor(p, zombie) / whole - 1.2) < 1e-6, "more damage to the wounded");
		});
		GearTest.clear(game);
	}

	private void server(Consumer<MinecraftServer> task) {
		game.getServer().runOnServer(task::accept);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
