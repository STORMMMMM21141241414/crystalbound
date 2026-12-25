package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.city.shop.Counter;
import io.github.crystalbound.cult.Cultist;
import io.github.crystalbound.guild.contract.Contract;
import io.github.crystalbound.guild.contract.Contracts;
import io.github.crystalbound.village.Townsman;
import io.github.crystalbound.village.town.Building;
import io.github.crystalbound.village.town.Hamlet;
import io.github.crystalbound.village.town.Hamlets;
import io.github.crystalbound.village.town.Raids;
import io.github.crystalbound.village.town.Stage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A village near the city CITY becomes a Protected town through 15 contracts. PART: grow (default) or raid, which also tries the shops. */
public class VillageTownTest implements FabricClientGameTest {
	private static long began;
	private static long longest;
	private long key;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		ServerTickEvents.START_SERVER_TICK.register(s -> began = System.nanoTime());
		ServerTickEvents.START_SERVER_TICK.register(CityTest::hurry);
		ServerTickEvents.END_SERVER_TICK.register(s -> longest = Math.max(longest, System.nanoTime() - began));
		City city = City.valueOf(System.getenv().getOrDefault("CITY", "CAIRNHOLD"));
		boolean raid = System.getenv().getOrDefault("PART", "grow").equals("raid");
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(System.getenv().getOrDefault("SEED", "4711"))).create()) {
			game.getServer().runCommand("gamerule minecraft:advance_time false");
			game.getServer().runCommand("gamerule minecraft:send_command_feedback false");
			game.getServer().runCommand("gamerule minecraft:advance_weather false");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("time set 2500");
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(10);
				// The server has to know it, too.
				mc.options.broadcastOptions();
			});
			BlockPos center = game.getServer().computeOnServer(s -> {
				// Nobody attacks somebody who is invulnerable.
				player(s).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, -1, 9, false, false));
				Hamlet hamlet = Hamlets.nearest(s.overworld(), Cities.site(city));
				check(hamlet != null, "there is a village near " + city.id);
				key = hamlet.key();
				check(hamlet.city() == city, hamlet.name() + " belongs to " + city.id);
				return hamlet.center();
			});
			go(game, center.above(4));
			context.waitTicks(200);
			view(context, game, center, 62, 46, "0_village");
			BlockPos blocked = game.getServer().computeOnServer(s -> {
				int found = 0;
				for (Building building : Building.values()) {
					BlockPos place = Hamlets.place(s.overworld(), hamlet(s), building);
					System.out.println("[village] " + building.id() + " at " + place + ", in the way: " + Hamlets.inTheWay(s.overworld(), hamlet(s), building));
					found += place == null ? 0 : 1;
				}
				check(found == 7, "there is a place for every building");
				BlockPos place = Hamlets.place(s.overworld(), hamlet(s), Building.GARDEN);
				s.overworld().setBlockAndUpdate(place, Blocks.DIAMOND_BLOCK.defaultBlockState());
				return place;
			});
			go(game, center.above(2));
			context.waitTicks(20);
			contracts(game, 5);
			game.getServer().runOnServer(s -> {
				check(hamlet(s).stage() == Stage.MARKET, "5 contracts make it a Market village");
				check(hamlet(s).state().built().isEmpty(), "nothing appears during the day");
			});
			morning(context, game);
			game.getServer().runOnServer(s -> {
				System.out.println("[village] built " + hamlet(s).state().built() + ", longest tick " + longest / 1_000_000 + " ms");
				check(hamlet(s).has(Building.CARAVAN_STOP) && hamlet(s).has(Building.TAVERN) && hamlet(s).has(Building.SHOP) && hamlet(s).has(Building.WORKSHOP), "the market buildings stand after the night");
				check(!hamlet(s).has(Building.HOME), "a home comes only later");
			});
			contracts(game, 10);
			game.getServer().runOnServer(s -> check(hamlet(s).stage() == Stage.TOWN && hamlet(s).done() == 15, "15 contracts make it a Protected town"));
			longest = 0;
			morning(context, game);
			game.getServer().runOnServer(s -> {
				System.out.println("[village] built " + hamlet(s).state().built() + ", longest tick " + longest / 1_000_000 + " ms");
				check(hamlet(s).has(Building.GUARD_HOUSE) && hamlet(s).has(Building.HOME) && hamlet(s).state().built().contains("wall"), "guard house, home and wall stand");
				check(!hamlet(s).has(Building.GARDEN) && s.overworld().getBlockState(blocked).is(Blocks.DIAMOND_BLOCK), "the block of the player is still there");
				boolean sign = BlockPos.betweenClosedStream(blocked.offset(-6, -1, -6), blocked.offset(6, 2, 6)).anyMatch(pos -> s.overworld().getBlockState(pos).is(Blocks.OAK_SIGN));
				check(sign, "a sign asks to clear the place");
				s.overworld().setBlockAndUpdate(blocked, Blocks.AIR.defaultBlockState());
			});
			morning(context, game);
			game.getServer().runOnServer(s -> check(hamlet(s).has(Building.GARDEN), "the garden comes when the place is clear"));
			if (!raid) {
				view(context, game, center, 62, 46, "1_town");
				view(context, game, center, -70, 34, "2_town");
				for (String post : List.of("caravan", "tavern", "traveler", "trapper", "trader", "craftsman", "watch", "gardener", "sale", "gate")) {
					street(context, game, post);
				}
			} else {
				shops(context, game);
				raid(context, game, center);
			}
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private Hamlet hamlet(MinecraftServer s) {
		return Hamlets.byKey(s.overworld(), key);
	}

	private static void go(TestSingleplayerContext game, BlockPos pos) {
		game.getServer().runOnServer(s -> s.overworld().getChunk(pos));
		game.getServer().runOnServer(s -> player(s).teleportTo(s.overworld(), pos.getX() + 0.5, s.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()), pos.getZ() + 0.5, Set.of(), 0, 0, true));
	}

	/** From the air. */
	private static void view(ClientGameTestContext context, TestSingleplayerContext game, BlockPos center, int away, int up, String name) {
		game.getServer().runCommand("gamemode spectator @a");
		game.getServer().runOnServer(s -> player(s).teleportTo(s.overworld(), center.getX() + away, center.getY() + up, center.getZ() + away * 0.6, Set.of(), away > 0 ? 121 : -59, 36, true));
		context.waitTicks(60);
		try {
			game.getClientLevel().waitForChunksRender(1200);
		} catch (AssertionError slow) {
			System.out.println("[village] this machine still draws chunks");
		}
		context.runOnClient(mc -> mc.setScreen(null));
		context.waitTicks(3);
		context.takeScreenshot("town_" + name);
		game.getServer().runCommand("gamemode survival @a");
	}

	private void street(ClientGameTestContext context, TestSingleplayerContext game, String what) {
		boolean there = game.getServer().computeOnServer(s -> {
			Hamlet.Post post = hamlet(s).post(what);
			if (post == null) {
				return false;
			}
			boolean outside = List.of("caravan", "gardener", "watch", "sale", "gate").contains(what);
			float yaw = post.yaw();
			Vec3 way = Vec3.directionFromRotation(0, yaw).scale(outside ? 7 : 14);
			player(s).teleportTo(s.overworld(), post.pos().getX() + 0.5 + way.x, post.pos().getY() + 1.5, post.pos().getZ() + 0.5 + way.z, Set.of(), yaw + 180, 5, true);
			return true;
		});
		if (there) {
			game.getServer().runCommand("gamemode spectator @a");
			context.waitTicks(50);
			context.runOnClient(mc -> mc.setScreen(null));
			context.waitTicks(3);
			context.takeScreenshot("town_at_" + what);
			game.getServer().runCommand("gamemode survival @a");
		}
	}

	/** Parts for the village, handed in at its board like a player does it. */
	private void contracts(TestSingleplayerContext game, int count) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			for (int i = 0; i < count; i++) {
				int before = hamlet(s).done();
				Contract contract = new Contract("test/" + before, Contract.Kind.SUPPLY, 1, "hide", hamlet(s).name(), 12, 0, Optional.of(hamlet(s).center()), key, false);
				p.getInventory().clearContent();
				p.getInventory().add(new ItemStack(ModItems.byName("hide"), 12));
				check(Contracts.accept(p, contract), "contract " + (before + 1) + " is accepted");
				Contracts.openBoard(p, p.blockPosition());
				Counter.choose(p, Counter.TABS + 1);
				Counter.choose(p, 0);
				check(hamlet(s).done() == before + 1, "and handed in");
			}
		});
	}

	private static void morning(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("time add 24000");
		context.waitTicks(900);
	}

	private CityPerson keeper(MinecraftServer s, String job) {
		Hamlet.Post post = hamlet(s).post(job);
		Vec3 way = Vec3.directionFromRotation(0, post.yaw()).scale(2.5);
		player(s).teleportTo(s.overworld(), post.pos().getX() + 0.5 + way.x, post.pos().getY(), post.pos().getZ() + 0.5 + way.z, Set.of(), post.yaw() + 180, 5, true);
		List<CityPerson> here = s.overworld().getEntitiesOfClass(CityPerson.class, new AABB(post.pos()).inflate(3), person -> person.job().id().equals(job));
		return here.isEmpty() ? null : here.getFirst();
	}

	private void shops(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			player(s).getInventory().clearContent();
			player(s).getInventory().add(new ItemStack(Items.EMERALD, 64));
			player(s).getInventory().add(new ItemStack(Items.EMERALD, 64));
			player(s).getInventory().add(new ItemStack(ModItems.byName("hide"), 10));
		});
		for (String job : List.of("caravan", "tavern", "traveler", "trapper", "trader", "craftsman", "gardener")) {
			if (game.getServer().computeOnServer(s -> hamlet(s).post(job) == null)) {
				continue;
			}
			game.getServer().runOnServer(s -> keeper(s, job));
			context.waitTicks(50);
			game.getServer().runOnServer(s -> {
				CityPerson keeper = keeper(s, job);
				check(keeper != null, "somebody works here: " + job);
				keeper.interact(player(s), InteractionHand.MAIN_HAND, keeper.position());
				System.out.println("[village] " + job + ": " + Counter.names(player(s)));
				check(!Counter.names(player(s)).isEmpty(), job + " has something to offer");
			});
			context.waitTicks(8);
			context.takeScreenshot("town_shop_" + job);
			if (job.equals("gardener") || job.equals("craftsman") || job.equals("tavern")) {
				game.getServer().runOnServer(s -> {
					Counter.choose(player(s), 0);
					if (job.equals("gardener")) {
						check(player(s).getInventory().countItem(Items.BREAD) == 4, "the garden gives food");
						Counter.choose(player(s), 0);
						check(player(s).getInventory().countItem(Items.BREAD) == 4, "but only once a day");
					} else if (job.equals("craftsman")) {
						check(player(s).getInventory().countItem(ModItems.byName("hide")) == 0, "the workshop takes ten hides");
					}
				});
				context.waitTicks(100);
				context.takeScreenshot("town_shop_" + job + "_after");
			}
			context.runOnClient(mc -> mc.setScreen(null));
		}
		// The home
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Hamlet.Post sign = hamlet(s).post("sale");
			p.teleportTo(s.overworld(), sign.pos().getX() + 0.5, sign.pos().getY(), sign.pos().getZ() + 1.5, Set.of(), 180, 5, true);
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(sign.pos()), Direction.UP, sign.pos(), false);
			int money = p.getInventory().countItem(Items.EMERALD);
			for (int i = 0; i < 2; i++) {
				p.gameMode.useItemOn(p, s.overworld(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
			}
			check(hamlet(s).state().owner().equals(p.getStringUUID()) && p.getInventory().countItem(Items.EMERALD) == money - 60, "the home is bought for 60 emeralds");
		});
	}

	private List<Cultist> cult(MinecraftServer s) {
		return new ArrayList<>(s.overworld().getEntitiesOfClass(Cultist.class, AABB.ofSize(Vec3.atCenterOf(hamlet(s).center()), 260, 160, 260), cultist -> cultist.isAlive()));
	}

	private void raid(ClientGameTestContext context, TestSingleplayerContext game, BlockPos center) {
		game.getServer().runCommand("time set 160000");
		go(game, center.offset(5, 0, 5));
		context.waitTicks(40);
		game.getServer().runOnServer(s -> Raids.start(s.overworld(), hamlet(s)));
		context.waitTicks(20);
		context.takeScreenshot("raid_0_bell");
		game.getServer().runOnServer(s -> {
			check(Raids.isRunning(hamlet(s)), "the raid has begun");
			long guards = s.overworld().getEntitiesOfClass(CityPerson.class, new AABB(center).inflate(60), person -> person.job().fights()).size();
			check(guards == 6, "six guards of the city help: " + guards);
		});
		int[] sizes = new int[3];
		for (int wave = 0; wave < 3; wave++) {
			int number = wave;
			context.waitTicks(130);
			game.getServer().runOnServer(s -> {
				sizes[number] = cult(s).size();
				System.out.println("[village] wave " + (number + 1) + ": " + cult(s).stream().map(each -> each.getName().getString() + " " + each.palLevel()).toList());
			});
			check(sizes[number] > 0, "wave " + (number + 1) + " is here");
			if (wave == 0) {
				double before = game.getServer().computeOnServer(s -> cult(s).stream().mapToDouble(each -> Math.sqrt(each.distanceToSqr(Vec3.atCenterOf(center)))).average().orElse(0));
				context.waitTicks(300);
				double after = game.getServer().computeOnServer(s -> cult(s).stream().mapToDouble(each -> Math.sqrt(each.distanceToSqr(Vec3.atCenterOf(center)))).average().orElse(0));
				check(after < before - 8, "they come nearer: " + (int) before + " -> " + (int) after + " blocks");
				context.takeScreenshot("raid_1_fight");
			}
			game.getServer().runOnServer(s -> cult(s).forEach(each -> each.kill(s.overworld())));
		}
		int done = game.getServer().computeOnServer(s -> hamlet(s).done());
		context.waitTicks(140);
		context.takeScreenshot("raid_2_saved");
		game.getServer().runOnServer(s -> {
			check(!Raids.isRunning(hamlet(s)) && hamlet(s).done() == done + 1, "the saved village counts as a finished contract");
			check(hamlet(s).isCheap(s.overworld()) && !hamlet(s).isClosed(s.overworld()), "everything is cheaper for a day");
			ServerLevel level = s.overworld();
			check(level.getEntitiesOfClass(Townsman.class, new AABB(center).inflate(110, 40, 110), man -> man.role() == Townsman.Role.GUARD).size() >= 1, "guards live here");
		});
	}
}
