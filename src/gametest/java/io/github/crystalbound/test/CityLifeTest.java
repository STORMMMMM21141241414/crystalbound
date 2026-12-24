package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.life.CityGuard;
import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.city.life.Crime;
import io.github.crystalbound.city.life.Job;
import io.github.crystalbound.city.shop.Counter;
import io.github.crystalbound.city.CityItems;
import io.github.crystalbound.city.life.CityEntities;
import io.github.crystalbound.guild.contract.Contracts;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The people of a city. PART: watch (a hit brings the guards, the fine, protected blocks) or shops (every counter), CITY chooses the city. */
public class CityLifeTest implements FabricClientGameTest {
	private static final AtomicInteger LONGEST = new AtomicInteger();
	private static long began;
	private static long total;
	private static int ticks;
	private City city;
	private int seen;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		ServerTickEvents.START_SERVER_TICK.register(s -> began = System.nanoTime());
		ServerTickEvents.START_SERVER_TICK.register(CityTest::hurry);
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			long took = System.nanoTime() - began;
			total += took;
			ticks++;
			LONGEST.accumulateAndGet((int) (took / 1000), Math::max);
		});
		city = City.valueOf(System.getenv().getOrDefault("CITY", "CAIRNHOLD"));
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(System.getenv().getOrDefault("SEED", "4711"))).create()) {
			game.getServer().runCommand("gamerule minecraft:advance_time false");
			game.getServer().runCommand("gamerule minecraft:advance_weather false");
			game.getServer().runCommand("time set 2500");
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(8);
				// The server has to know it, too.
				mc.options.broadcastOptions();
			});
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				p.getInventory().add(new ItemStack(Items.EMERALD, 64));
				p.getInventory().add(new ItemStack(Items.EMERALD, 64));
				// Nobody attacks somebody who is invulnerable.
				p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, -1, 9, false, false));
			});
			if (System.getenv().getOrDefault("PART", "watch").equals("watch")) {
				watch(context, game);
			} else {
				shops(context, game);
			}
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static List<CityPerson> people(MinecraftServer s) {
		List<CityPerson> all = new java.util.ArrayList<>();
		s.overworld().getAllEntities().forEach(entity -> {
			if (entity instanceof CityPerson person && person.isAlive()) {
				all.add(person);
			}
		});
		return all;
	}

	private void go(ClientGameTestContext context, TestSingleplayerContext game, BlockPos plan, float yaw, int wait) {
		game.getServer().runOnServer(s -> {
			CitySite site = Cities.site(city);
			BlockPos at = site.at(plan);
			player(s).teleportTo(s.overworld(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), yaw, 5, true);
		});
		context.waitTicks(wait);
	}

	private static void face(ServerPlayer p, Entity who, double far) {
		Vec3 way = Vec3.directionFromRotation(0, who.getYRot()).scale(far);
		p.teleportTo(p.level(), who.getX() + way.x, who.getY(), who.getZ() + way.z, Set.of(), who.getYRot() + 180, 5, true);
	}

	private void watch(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> Cities.plan(city));
		go(context, game, new BlockPos(0, 1, 40), 180, 300);
		context.takeScreenshot("life_" + city.id + "_street");
		LONGEST.set(0);
		total = 0;
		ticks = 0;
		context.waitTicks(100);
		game.getServer().runOnServer(s -> {
			List<CityPerson> people = people(s);
			long moving = people.stream().filter(person -> !person.isNoAi()).count();
			System.out.println("[city] " + people.size() + " people are here, " + moving + " of them awake; ticks of " + total / 1000 / ticks + " us on average, " + LONGEST.get() + " us at most");
			check(people.size() > 15 && people.size() <= city.citizens + city.guards + 20, "people live in the city");
			check(people.stream().anyMatch(person -> person.job() == Job.CAPTAIN), "a captain stands at the gate");
			// Nobody but a player in creative mode changes a block.
			ServerPlayer p = player(s);
			check(!p.gameMode.destroyBlock(p.blockPosition().below()), "blocks of the city cannot be broken");
			check(!s.overworld().mayInteract(p, p.blockPosition()), "nothing can be placed in the city");
			// A blow of a wide blade that was meant for somebody else
			CityPerson citizen = people.stream().filter(person -> person.job() == Job.CITIZEN).findFirst().orElseThrow();
			citizen.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(p), 5);
			check(citizen.getHealth() == citizen.getMaxHealth() && Crime.of(p, city) == null, "area skills do not hurt citizens");
			LivingEntity zombie = EntityType.ZOMBIE.create(s.overworld(), EntitySpawnReason.COMMAND);
			CityPerson guard = people.stream().filter(person -> person.job() == Job.GUARD).min(java.util.Comparator.comparingDouble(person -> person.distanceToSqr(p))).orElseThrow();
			zombie.snapTo(guard.getX() + 6, guard.getY(), guard.getZ());
			s.overworld().addFreshEntity(zombie);
			seen = zombie.getId();
			face(p, citizen, 2);
			citizen.setNoAi(true);
		});
		int victim = game.getServer().computeOnServer(s -> {
			List<CityPerson> near = people(s).stream().filter(person -> person.job() == Job.CITIZEN && person.distanceTo(player(s)) < 4).toList();
			return near.isEmpty() ? -1 : near.getFirst().getId();
		});
		context.waitTicks(10);
		context.runOnClient(mc -> mc.gameMode.attack(mc.player, mc.level.getEntity(victim)));
		context.waitTicks(8);
		game.getServer().runOnServer(s -> {
			check(Crime.of(player(s), city) != null && !Crime.of(player(s), city).killed(), "a hit on a citizen is a crime");
			check(people(s).stream().filter(person -> person instanceof CityGuard guard && guard.getTarget() == player(s)).count() >= 2, "the guards come");
		});
		context.takeScreenshot("life_" + city.id + "_wanted");
		context.waitTicks(100);
		context.takeScreenshot("life_" + city.id + "_guards");
		game.getServer().runOnServer(s -> {
			check(people(s).stream().filter(person -> person instanceof CityGuard && person.distanceTo(player(s)) < 12).count() >= 2, "they have reached the player");
			check(!(s.overworld().getEntity(seen) instanceof LivingEntity zombie) || !zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth(), "guards fight monsters, too");
		});
		// To the captain
		CitySite site = Cities.site(city);
		BlockPos gate = Cities.plan(city).spots.stream().filter(spot -> spot.what().equals("captain")).findFirst().orElseThrow().pos();
		go(context, game, gate.offset(0, 0, 0), 0, 60);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			CityPerson captain = people(s).stream().filter(person -> person.job() == Job.CAPTAIN).findFirst().orElseThrow();
			face(p, captain, 2.5);
			captain.interact(p, InteractionHand.MAIN_HAND, captain.position());
		});
		context.waitTicks(10);
		context.takeScreenshot("life_" + city.id + "_fine");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			int before = p.getInventory().countItem(Items.EMERALD);
			Counter.choose(p, 0);
			check(Crime.of(p, city) == null && p.getInventory().countItem(Items.EMERALD) == before - Crime.HIT_FINE, "the captain takes 10 emeralds and it is forgotten");
			CityPerson captain = people(s).stream().filter(person -> person.job() == Job.CAPTAIN).findFirst().orElseThrow();
			check(captain.getMaxHealth() == 300, "guards have 300 health");
		});
		context.waitTicks(60);
		game.getServer().runOnServer(s -> check(people(s).stream().noneMatch(person -> person instanceof CityGuard guard && guard.getTarget() == player(s)), "the guards leave the player alone"));
	}

	private void shops(ClientGameTestContext context, TestSingleplayerContext game) {
		String[] only = System.getenv().getOrDefault("ONLY", "").split(",");
		for (var spot : Cities.plan(city).spots) {
			Job job = Job.parse(spot.what());
			if (job == null || job.fights() || job == Job.CAPTAIN || only.length > 0 && !only[0].isEmpty() && !List.of(only).contains(job.id())) {
				continue;
			}
			go(context, game, spot.pos(), 0, 1);
			Vec3 way = Vec3.directionFromRotation(0, spot.yaw()).scale(3);
			go(context, game, spot.pos().offset((int) Math.round(way.x), 0, (int) Math.round(way.z)), spot.yaw() + 180, 90);
			context.runOnClient(mc -> mc.setScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("shop_" + city.id + "_" + job.id());
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				CityPerson keeper = people(s).stream().filter(person -> person.job() == job && person.distanceTo(p) < 9).findFirst().orElse(null);
				check(keeper != null, "somebody works here: " + job.id());
				keeper.interact(p, InteractionHand.MAIN_HAND, keeper.position());
				System.out.println("[city] " + job.id() + ": " + Counter.names(p));
			});
			context.waitTicks(6);
			context.takeScreenshot("shop_" + city.id + "_" + job.id() + "_page");
			if (job == Job.SMITH) {
				context.runOnClient(mc -> check(mc.screen != null && mc.screen.getClass().getSimpleName().equals("TierScreen"), "the master smith shows Legendary gear"));
			}
			game.getServer().runOnServer(s -> trade(s, job));
			context.waitTicks(3);
			context.runOnClient(mc -> mc.setScreen(null));
			game.getServer().runOnServer(s -> player(s).closeContainer());
		}
		BlockPos board = Cities.plan(city).places.get("board");
		if (board != null) {
			go(context, game, board.offset(0, -1, 3), 180, 60);
			context.takeScreenshot("shop_" + city.id + "_board");
			game.getServer().runOnServer(s -> {
				Contracts.openBoard(player(s), Cities.site(city).at(board));
				check(Counter.names(player(s)).size() == 6, "six contracts hang on the board: " + Counter.names(player(s)));
			});
			context.waitTicks(6);
			context.takeScreenshot("shop_" + city.id + "_board_page");
			game.getServer().runOnServer(s -> {
				CityItems.CITY_MAP.use(s.overworld(), player(s), InteractionHand.MAIN_HAND);
			});
			context.waitTicks(6);
			context.takeScreenshot("shop_" + city.id + "_map");
		}
	}

	private static int count(ServerPlayer p, net.minecraft.world.item.Item item) {
		return p.getInventory().countItem(item);
	}

	private void trade(MinecraftServer s, Job job) {
		ServerPlayer p = player(s);
		int money = count(p, Items.EMERALD);
		switch (job) {
			case GENERAL -> {
				Counter.choose(p, 0);
				check(count(p, Items.TORCH) == 16 && count(p, Items.EMERALD) == money - 1, "torches cost an emerald");
			}
			case BANK -> {
				p.containerMenu.getSlot(3).set(new ItemStack(Items.DIAMOND, 7));
				check(p.containerMenu.slots.size() == 63, "the bank has 27 slots");
				p.closeContainer();
			}
			case ESSENCE -> {
				p.getInventory().add(new ItemStack(io.github.crystalbound.ModItems.essence(io.github.crystalbound.core.Element.FIRE), 2));
				CityPerson keeper = people(s).stream().filter(person -> person.job() == job).findFirst().orElseThrow();
				keeper.interact(p, InteractionHand.MAIN_HAND, keeper.position());
				check(!Counter.names(p).isEmpty(), "fire can be changed");
				Counter.choose(p, 0);
				check(count(p, io.github.crystalbound.ModItems.essence(io.github.crystalbound.core.Element.FIRE)) == 0, "two essences became one of another element");
			}
			case GUILD_MASTER -> {
				Counter.choose(p, 0);
				check(count(p, CityItems.WHETSTONE) == 1 && count(p, Items.EMERALD) == money - 6, "a whetstone costs 6 emeralds");
			}
			case INN -> {
				Counter.choose(p, 0);
				check(p.getRespawnConfig() != null && count(p, Items.EMERALD) == money - 2, "a bed costs 2 emeralds and is the new home");
			}
			default -> {
			}
		}
	}
}
