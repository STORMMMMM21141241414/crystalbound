package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.life.CityGuard;
import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.city.life.Crime;
import io.github.crystalbound.city.life.CityLife;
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
			} else if (System.getenv("PART").equals("build")) {
				build(context, game);
				save = game.getWorldSave();
			} else if (System.getenv("PART").equals("grave")) {
				game.getServer().runOnServer(s -> Cities.plan(city));
				BlockPos gate = Cities.plan(city).spots.stream().filter(spot -> spot.what().equals("captain")).findFirst().orElseThrow().pos();
				grave(context, game, "a click with a block in the hand", city == City.THORNWALL ? gate.offset(4, 0, 6) : new BlockPos(0, 1, 40), 0);
				grave(context, game, "a click while sneaking, beside the board", Cities.plan(city).places.get("board"), 1);
				grave(context, game, "a hit", Cities.plan(city).places.get("board"), 2);
			} else if (System.getenv("PART").equals("mood")) {
				mood(context, game);
			} else {
				shops(context, game);
			}
		}
		if (save != null) {
			try (TestSingleplayerContext game = save.open()) {
				context.waitTicks(60);
				game.getServer().runOnServer(s -> {
					ServerPlayer p = player(s);
					check(io.github.crystalbound.Progression.get(p).skills().extra() == 1, "the point of a book is still there after a restart");
					check(!p.gameMode.destroyBlock(own.below()), "the street still belongs to the city");
					check(s.overworld().getBlockState(own).is(net.minecraft.world.level.block.Blocks.STONE) && p.gameMode.destroyBlock(own), "and the own block to the player");
				});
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

	private net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
	private BlockPos own;

	/** Players may add blocks and take them away again, those of the city stay. */
	private void build(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> Cities.plan(city));
		BlockPos gate = Cities.plan(city).spots.stream().filter(spot -> spot.what().equals("captain")).findFirst().orElseThrow().pos();
		go(context, game, city == City.THORNWALL ? gate.offset(4, 0, 6) : new BlockPos(0, 1, 40), 180, 300);
		BlockPos g = game.getServer().computeOnServer(s -> {
			ServerPlayer p = player(s);
			p.removeAllEffects();
			p.getInventory().clearContent();
			// Three blocks of street in a row with air above
			BlockPos found = BlockPos.findClosestMatch(p.blockPosition().below(), 20, 6, pos -> {
				for (int i = 0; i < 9; i++) {
					BlockPos at = pos.offset(i % 3, 0, i / 3);
					if (!s.overworld().getBlockState(at).isFaceSturdy(s.overworld(), at, net.minecraft.core.Direction.UP) || !s.overworld().isEmptyBlock(at.above()) || !s.overworld().isEmptyBlock(at.above(2)) || !s.overworld().isEmptyBlock(at.above(3))) {
						return false;
					}
				}
				return s.overworld().getEntitiesOfClass(CityPerson.class, new net.minecraft.world.phys.AABB(pos).inflate(5)).isEmpty();
			}).orElseThrow();
			check(Cities.at(s.overworld(), found) != null, "the street belongs to the city");
			p.teleportTo(s.overworld(), found.getX() + 0.5, found.getY() + 1, found.getZ() + 2.5, Set.of(), 180, 30, true);
			return found;
		});
		context.waitTicks(20);
		BlockPos a = g.above();
		put(context, game, new ItemStack(Items.STONE, 16), g, net.minecraft.core.Direction.UP);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(s.overworld().getBlockState(a).is(net.minecraft.world.level.block.Blocks.STONE) && p.getMainHandItem().getCount() == 15, "a block can be placed in the city: " + s.overworld().getBlockState(a) + " at " + a + " on " + s.overworld().getBlockState(g) + ", player " + p.position() + " with " + p.getMainHandItem() + ", there " + s.overworld().getEntities(null, new net.minecraft.world.phys.AABB(a)) + ", screen " + p.containerMenu + ", places " + Cities.plan(city).places.entrySet().stream().filter(e -> List.of("board", "map", "notes").contains(e.getKey())).map(e -> e.getKey() + " " + Cities.site(city).at(e.getValue())).toList());
			check(!p.gameMode.destroyBlock(g), "the street below cannot be broken");
			check(s.overworld().mayInteract(p, a) && p.gameMode.destroyBlock(a) && s.overworld().isEmptyBlock(a), "the own block can");
		});
		// Sand falls from the side of a pillar.
		put(context, game, new ItemStack(Items.STONE, 16), g, net.minecraft.core.Direction.UP);
		put(context, game, new ItemStack(Items.STONE, 16), a, net.minecraft.core.Direction.UP);
		put(context, game, new ItemStack(Items.SAND, 16), a.above(), net.minecraft.core.Direction.EAST);
		context.waitTicks(20);
		context.takeScreenshot("build_" + city.id);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(s.overworld().getBlockState(a.east()).is(net.minecraft.world.level.block.Blocks.SAND), "the sand has fallen: " + s.overworld().getBlockState(a.east()));
			check(p.gameMode.destroyBlock(a.east()) && p.gameMode.destroyBlock(a.above()) && p.gameMode.destroyBlock(a), "it can be broken where it lies");
		});
		put(context, game, new ItemStack(Items.OAK_DOOR), g, net.minecraft.core.Direction.UP);
		game.getServer().runOnServer(s -> check(s.overworld().getBlockState(a.above()).is(net.minecraft.world.level.block.Blocks.OAK_DOOR) && player(s).gameMode.destroyBlock(a.above()) && s.overworld().isEmptyBlock(a), "a door, broken at its upper half"));
		put(context, game, new ItemStack(Items.CHEST), g, net.minecraft.core.Direction.UP);
		put(context, game, new ItemStack(Items.STICK), a, net.minecraft.core.Direction.UP);
		context.waitTicks(10);
		context.runOnClient(mc -> {
			check(mc.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen, "the own chest opens: " + mc.screen);
			mc.player.closeContainer();
		});
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(io.github.crystalbound.storage.Storage.near(p, 16).stream().anyMatch(chest -> chest.places().contains(a)), "Quick Stash uses it");
			check(p.gameMode.destroyBlock(a), "and breaks");
			// Something of the city, which has nothing to do with the player
			s.overworld().setBlockAndUpdate(a, net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState());
		});
		context.waitTicks(5);
		put(context, game, new ItemStack(Items.STONE_SLAB, 16), a, net.minecraft.core.Direction.UP);
		game.getServer().runOnServer(s -> {
			check(s.overworld().getBlockState(a).equals(net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState()), "no second slab on one of the city");
			s.overworld().setBlockAndUpdate(a, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
		});
		context.waitTicks(5);
		put(context, game, new ItemStack(Items.STONE, 16), a, net.minecraft.core.Direction.UP);
		game.getServer().runOnServer(s -> {
			check(player(s).containerMenu == player(s).inventoryMenu && s.overworld().getBlockState(a.above()).is(net.minecraft.world.level.block.Blocks.STONE), "a chest of the city stays closed, but holds a block");
			check(io.github.crystalbound.storage.Storage.near(player(s), 32).isEmpty(), "Quick Stash and the finder leave the chests of the city alone");
			check(player(s).gameMode.destroyBlock(a.above()), "which can be broken");
			s.overworld().removeBlock(a, false);
		});
		context.waitTicks(5);
		put(context, game, new ItemStack(Items.TNT, 16), g, net.minecraft.core.Direction.UP);
		context.waitTicks(5);
		context.runOnClient(mc -> check(mc.player.getMainHandItem().getCount() == 16 && mc.level.isEmptyBlock(a), "no TNT, and the client knows it"));
		put(context, game, new ItemStack(Items.STONE, 16), g, net.minecraft.core.Direction.UP);
		put(context, game, new ItemStack(Items.FLINT_AND_STEEL), a, net.minecraft.core.Direction.UP);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(s.overworld().isEmptyBlock(a.above()), "no fire");
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
			p.teleportTo(s.overworld(), a.getX() + 0.5, a.getY() + 1, a.getZ() + 0.5, Set.of(), 0, 90, true);
			p.gameMode.useItem(p, s.overworld(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
			check(s.overworld().getBlockState(a.above()).isAir() && p.getMainHandItem().is(Items.WATER_BUCKET), "no water");
			own = a;
			io.github.crystalbound.Progression.set(p, io.github.crystalbound.core.BossBook.SKILL.read(io.github.crystalbound.Progression.get(p)));
		});
	}

	/** Somebody dies in the city and comes back for the grave. {@code how}: 0 click, 1 click while sneaking, 2 hit. */
	private void grave(ClientGameTestContext context, TestSingleplayerContext game, String name, BlockPos where, int how) {
		game.getServer().runCommand("gamemode creative @a");
		go(context, game, where, 180, 200);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.removeAllEffects();
			p.getInventory().clearContent();
			p.getInventory().setItem(5, new ItemStack(Items.DIAMOND, 40));
			p.getInventory().setItem(30, new ItemStack(Items.BREAD, 3));
			p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			p.kill(p.level());
		});
		context.waitTicks(20);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(20);
		BlockPos stone = game.getServer().computeOnServer(s -> {
			ServerPlayer p = player(s);
			BlockPos at = p.getLastDeathLocation().orElseThrow().pos();
			check(Cities.at(s.overworld(), at) != null && s.overworld().getBlockState(at).toString().contains("grave=true"), name + ": the grave stands in the city");
			p.teleportTo(s.overworld(), at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, Set.of(), 0, 60, true);
			p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, -1, 9, false, false));
			return at;
		});
		context.waitTicks(60);
		if (how == 0) {
			context.takeScreenshot("grave_" + city.id);
		}
		if (how == 1) {
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(5);
		}
		if (how == 2) {
			game.getServer().runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 16)));
			context.waitTicks(3);
			context.runOnClient(mc -> mc.gameMode.startDestroyBlock(stone, net.minecraft.core.Direction.UP));
			context.waitTicks(5);
		} else {
			put(context, game, new ItemStack(Items.STONE, 16), stone, net.minecraft.core.Direction.UP);
		}
		if (how == 1) {
			context.getInput().releaseKey(options -> options.keyShift);
		}
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(p.getInventory().getItem(5).getCount() == 40 && p.getInventory().getItem(30).getCount() == 3 && p.getInventory().countItem(Items.STONE) == 16, name + ": everything is back at its place: " + p.getInventory().getNonEquipmentItems());
			check(s.overworld().isEmptyBlock(stone) && s.overworld().isEmptyBlock(stone.above()), name + ": the grave is gone and nothing was built on it");
		});
		context.runOnClient(mc -> check(mc.screen == null && mc.player.getInventory().countItem(Items.STONE) == 16 && mc.player.getInventory().countItem(Items.DIAMOND) == 40, name + ": the client sees the same, and no board is open"));
	}

	/** A click of the player on a side of a block. */
	private static void put(ClientGameTestContext context, TestSingleplayerContext game, ItemStack stack, BlockPos pos, net.minecraft.core.Direction side) {
		game.getServer().runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, stack));
		context.waitTicks(3);
		context.runOnClient(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
				new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.5)), side, pos, false)));
		context.waitTicks(5);
	}

	private void watch(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> Cities.plan(city));
		// The gate of Thornwall is far from the middle.
		BlockPos gate = Cities.plan(city).spots.stream().filter(spot -> spot.what().equals("captain")).findFirst().orElseThrow().pos();
		go(context, game, city == City.THORNWALL ? gate.offset(4, 0, 6) : new BlockPos(0, 1, 40), 180, 300);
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
			zombie.snapTo(guard.getX() + 1, guard.getY(), guard.getZ());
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

	private void beside(ClientGameTestContext context, TestSingleplayerContext game, Vec3 from, Vec3 to, String picture) {
		game.getServer().runOnServer(s -> {
			Vec3 way = to.subtract(from);
			float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
			player(s).teleportTo(s.overworld(), from.x, from.y, from.z, Set.of(), yaw, 8, true);
		});
		context.waitTicks(30);
		context.takeScreenshot("mood_" + city.id + "_" + picture);
	}

	/** What a street looks like over the day, and that nothing can happen to anybody there. */
	private void mood(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			Cities.plan(city);
			player(s).removeAllEffects();
		});
		go(context, game, new BlockPos(0, 1, 40), 180, 260);
		CityLife.Errand music = game.getServer().computeOnServer(s -> CityLife.errands(city).getLast());
		System.out.println("[city] " + city.id + ": the bard is at " + music.look() + ", the crowd at " + music.front() + ", " + Cities.plan(city).homes.size() + " beds");
		Vec3 bard = Vec3.atBottomCenterOf(music.look());
		Vec3 crowd = Vec3.atBottomCenterOf(music.front());
		beside(context, game, crowd, bard, "bard");
		game.getServer().runOnServer(s -> check(people(s).stream().anyMatch(person -> person.job() == Job.BARD && player(s).hasLineOfSight(person)), "everybody can see the bard"));
		context.waitTicks(200);
		LONGEST.set(0);
		total = 0;
		ticks = 0;
		int[] chats = {0};
		int[] words = {0};
		Set<Integer> walked = new java.util.HashSet<>();
		for (int i = 0; i < 60; i++) {
			context.waitTicks(10);
			game.getServer().runOnServer(s -> people(s).forEach(person -> {
				chats[0] = Math.max(chats[0], (int) people(s).stream().filter(CityPerson::isChatting).count());
				words[0] += person.speech().getString().isEmpty() ? 0 : 1;
				if (!person.getNavigation().isDone()) {
					walked.add(person.getId());
				}
			}));
			if (i % 20 == 10) {
				context.takeScreenshot("mood_" + city.id + "_stage_" + i);
			}
		}
		game.getServer().runOnServer(s -> {
			List<CityPerson> people = people(s);
			System.out.println("[city] " + city.id + ": " + people.size() + " people, " + walked.size() + " have walked, " + chats[0] + " chat at once, " + words[0] + " words, " + CityLife.animals(city) + " animals; ticks of "
					+ total / 1000 / ticks + " us on average, " + LONGEST.get() + " us at most");
			check(people.stream().anyMatch(person -> person.job() == Job.BARD), "a bard plays");
			check(people.stream().anyMatch(person -> person.job() == Job.CHILD), "children play in the street");
			check(chats[0] >= 2 && words[0] > 20, "people talk to each other");
			check(CityLife.animals(city) >= 4, "animals live here: " + CityLife.animals(city));
			check(walked.size() > 12, "people are on their way");
		});
		// Two who are talking
		for (int i = 0; i < 40; i++) {
			Vec3[] pair = game.getServer().computeOnServer(s -> people(s).stream().filter(person -> person.isChatting() && !person.speech().getString().isEmpty()).min(java.util.Comparator.comparingDouble(person -> person.distanceToSqr(player(s))))
					.map(person -> new Vec3[] {person.position().add(Vec3.directionFromRotation(0, person.getYRot()).scale(0.9)), Vec3.directionFromRotation(0, person.getYRot() + 90)}).orElse(null));
			if (pair != null) {
				game.getServer().runOnServer(s -> {
					Vec3 at = pair[0].add(pair[1].scale(3.4));
					player(s).teleportTo(s.overworld(), at.x, at.y, at.z, Set.of(), (float) Math.toDegrees(Math.atan2(pair[1].x, -pair[1].z)), 0, true);
				});
				context.waitTicks(8);
				context.takeScreenshot("mood_" + city.id + "_chat");
				break;
			}
			context.waitTicks(10);
		}
		// A monster that has come in
		beside(context, game, crowd, bard, "again");
		int zombie = game.getServer().computeOnServer(s -> {
			ServerPlayer p = player(s);
			check(io.github.crystalbound.city.life.CityPeace.safe(p), "the player is safe");
			net.minecraft.world.entity.monster.zombie.Zombie monster = EntityType.ZOMBIE.create(s.overworld(), EntitySpawnReason.COMMAND);
			monster.snapTo(p.getX() + 1, p.getY(), p.getZ());
			monster.setPersistenceRequired();
			monster.setTarget(p);
			s.overworld().addFreshEntity(monster);
			float before = p.getHealth();
			check(!p.hurtServer(s.overworld(), s.overworld().damageSources().mobAttack(monster), 8) && p.getHealth() == before, "a monster cannot hurt anybody in the city");
			p.setHealth(10);
			return monster.getId();
		});
		context.waitTicks(80);
		context.takeScreenshot("mood_" + city.id + "_monster");
		for (int i = 0; i < 30 && game.getServer().computeOnServer(s -> s.overworld().getEntity(zombie) instanceof LivingEntity left && left.isAlive()); i++) {
			context.waitTicks(20);
		}
		game.getServer().runOnServer(s -> {
			check(!(s.overworld().getEntity(zombie) instanceof LivingEntity left) || !left.isAlive(), "the watch has dealt with the monster");
			check(player(s).getHealth() > 11, "wounds heal in the city: " + player(s).getHealth());
		});
		for (String time : new String[] {"12100", "15000", "19000"}) {
			game.getServer().runCommand("time set " + time);
			context.waitTicks(260);
			context.takeScreenshot("mood_" + city.id + "_" + time);
			game.getServer().runOnServer(s -> System.out.println("[city] at " + time + ": " + people(s).stream().filter(person -> !person.isSleeping() && person.job() == Job.CITIZEN).count() + " citizens are up, " + people(s).stream().filter(CityPerson::isSleeping).count() + " people sleep"));
			beside(context, game, crowd, crowd.add(crowd.subtract(bard)), time + "_back");
			beside(context, game, crowd, bard, time + "_bard");
		}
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
			if (job == Job.GUILD_MASTER) {
				game.getServer().runOnServer(s -> {
					ServerPlayer p = player(s);
					var realms = io.github.crystalbound.realm.Realms.ALL;
					int[] paid = new int[4];
					for (int from = 0; from < realms.size(); from += 2) {
						// Two biomes at a time: that fits into the inventory.
						p.getInventory().clearContent();
						p.removeAttached(io.github.crystalbound.guild.Guild.LEDGER);
						for (var realm : realms.subList(from, from + 2)) {
							p.getInventory().add(new ItemStack(ModItems.byName(realm.material()), 3));
							for (String part : realm.parts()) {
								p.getInventory().add(new ItemStack(ModItems.byName(part), 5));
								p.getInventory().add(new ItemStack(ModItems.byName("pristine_" + part)));
							}
						}
						Counter.choose(p, Counter.TABS + 3);
						check(Counter.names(p).size() == 22, "five parts, five pristine ones and a material of each biome: " + Counter.names(p));
						for (int i = 0; i < 22; i++) {
							int before = count(p, Items.EMERALD);
							Counter.choose(p, i);
							int more = count(p, Items.EMERALD) - before;
							check(more >= 1 && more <= 6, "everything is worth something: " + Counter.names(p).get(i) + " " + more);
							if (i % 11 == 0) {
								paid[more]++;
							}
						}
						check(p.getInventory().getNonEquipmentItems().stream().allMatch(stack -> stack.isEmpty() || stack.is(Items.EMERALD)), "and all of it is sold");
					}
					System.out.println("[city] biomes that pay 1, 2, 3: " + java.util.Arrays.toString(paid));
					check(paid[1] > 0 && paid[2] > 0 && paid[3] > 0, "dangerous biomes pay more");
					p.getInventory().clearContent();
					p.removeAttached(io.github.crystalbound.guild.Guild.LEDGER);
					var last = realms.stream().filter(realm -> io.github.crystalbound.tier.ChestLoot.tier(realm).ordinal() == 2).findFirst().orElseThrow();
					for (String part : last.parts()) {
						p.getInventory().add(new ItemStack(ModItems.byName(part), 12));
						p.getInventory().add(new ItemStack(ModItems.byName("pristine_" + part), 2));
					}
					Counter.choose(p, Counter.TABS + 3);
				});
				context.waitTicks(4);
				context.takeScreenshot("shop_" + city.id + "_monster_loot");
				game.getServer().runOnServer(s -> {
					player(s).getInventory().clearContent();
					player(s).getInventory().add(new ItemStack(Items.EMERALD, 64));
				});
			}
			if (job == Job.GENERAL) {
				game.getServer().runOnServer(s -> {
					ServerPlayer p = player(s);
					Counter.choose(p, Counter.TABS + 1);
					check(Counter.names(p).size() == 17, "shulker boxes in every color: " + Counter.names(p));
					p.getInventory().clearContent();
					p.getInventory().add(new ItemStack(Items.EMERALD, 59));
					for (int choice : new int[] {0, 16, 1}) {
						Counter.choose(p, choice);
					}
					var bought = p.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty() && !stack.is(Items.EMERALD)).toList();
					check(bought.size() == 2 && bought.getFirst().is(Items.SHULKER_BOX) && count(p, Items.EMERALD) == 19, "20 emeralds for a box, and nothing for 19: " + bought);
				});
				context.waitTicks(4);
				context.takeScreenshot("shop_" + city.id + "_shulkers");
				game.getServer().runOnServer(s -> player(s).getInventory().add(new ItemStack(Items.EMERALD, 64)));
			}
			if (job == Job.STALL) {
				int[] kinds = new int[1];
				for (int tab = 1; tab <= 5; tab++) {
					int number = tab;
					game.getServer().runOnServer(s -> {
						ServerPlayer p = player(s);
						Counter.choose(p, Counter.TABS + number);
						List<String> names = Counter.names(p);
						kinds[0] += names.size();
						p.getInventory().clearContent();
						p.getInventory().add(new ItemStack(Items.EMERALD, 2));
						for (int choice : new int[] {0, names.size() - 1, 1}) {
							Counter.choose(p, choice);
						}
						var bought = p.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).toList();
						check(bought.size() == 2 && bought.stream().allMatch(stack -> stack.getCount() == 16 && stack.getItem() instanceof net.minecraft.world.item.BlockItem), "one emerald for 16 blocks, and nothing without one: " + bought);
					});
					context.waitTicks(4);
					context.takeScreenshot("stall_blocks_" + tab);
				}
				check(kinds[0] == 119, "119 kinds of blocks: " + kinds[0]);
				game.getServer().runOnServer(s -> player(s).getInventory().add(new ItemStack(Items.EMERALD, 64)));
			}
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
