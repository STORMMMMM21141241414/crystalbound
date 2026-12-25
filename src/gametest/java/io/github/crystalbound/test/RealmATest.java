package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.forge.ForgeMenu;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsA;
import io.github.crystalbound.realm.Realms;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;

/** Kiln Barrens, Mirage Sea, Kite Highlands and Rootlight Caverns. REALM=gear or the name of a biome runs only that part. */
public class RealmATest implements FabricClientGameTest {
	private static final List<String> MINE = List.of("kiln_barrens", "mirage_sea", "kite_highlands", "rootlight_caverns");

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String part = System.getenv().getOrDefault("REALM", "all");
		if (part.equals("all") || part.equals("gear")) {
			try (TestSingleplayerContext game = context.worldBuilder().create()) {
				GearTest.prepare(context, game);
				sets(context, game);
				relics(context, game);
				weapons(context, game);
				bows(context, game);
				shield(context, game);
			}
		}
		for (String id : MINE) {
			if (part.equals("all") || part.equals(id)) {
				try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).create()) {
					Realms.Realm realm = Realms.byId(id);
					if (realm.ground().cave()) {
						cave(context, game, realm);
					} else {
						RealmTest.visit(context, game, realm);
					}
				}
			}
		}
	}

	private static float hurt(ServerPlayer p, DamageSource source, float damage) {
		p.setHealth(p.getMaxHealth());
		p.invulnerableTime = 0;
		p.hurtServer(p.level(), source, damage);
		float lost = p.getMaxHealth() - p.getHealth();
		p.setHealth(p.getMaxHealth());
		p.invulnerableTime = 0;
		return lost;
	}

	private static void sets(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("gamemode survival @a");
		for (String set : new String[] {"terracotta", "mirage", "skybound", "rootlight"}) {
			game.getServer().runOnServer(s -> {
				GearTest.hands(player(s), null);
				GearTest.wear(player(s), set);
			});
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(25);
			context.takeScreenshot("set_" + set);
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				check(Gear.fullSet(p).equals(set), "all four parts of " + set);
				check(hurt(p, p.damageSources().hotFloor(), 4) == 0 == set.equals("terracotta"), set + " and hot ground");
				check(hurt(p, p.damageSources().lava(), 4) > 0, set + " does not help against lava");
				p.clearFire();
				check(p.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) < 0.51 == set.equals("skybound"), set + " and falling: " + p.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER));
				check(p.hasEffect(MobEffects.NIGHT_VISION) == set.equals("rootlight"), set + " and the dark");
				Zombie z = GearTest.zombie(p, 0, 5);
				GearEffects.dodged(p, Combat.fighter(p));
				check(Combat.hidden(p) == set.equals("mirage") && p.hasEffect(MobEffects.INVISIBILITY) == set.equals("mirage"), set + " and a dodge");
				check(z.canAttack(p) != set.equals("mirage"), set + " and who sees it");
			});
			context.waitTicks(33);
			game.getServer().runOnServer(s -> check(!Combat.hidden(player(s)) && !player(s).isInvisible(), "only for a moment"));
			GearTest.clear(game);
		}
		game.getServer().runOnServer(s -> GearTest.wear(player(s), "terracotta"));
		context.waitTicks(45);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(!p.hasEffect(MobEffects.NIGHT_VISION), "the sight goes with the set");
			p.setHealth(p.getMaxHealth());
			p.level().setBlockAndUpdate(p.blockPosition().below(), Blocks.NETHERRACK.defaultBlockState());
			p.level().setBlockAndUpdate(p.blockPosition(), Blocks.FIRE.defaultBlockState());
		});
		context.waitTicks(40);
		context.takeScreenshot("terracotta_fire");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(p.level().getBlockState(p.blockPosition()).is(Blocks.FIRE), "it stands in the fire");
			check(p.getHealth() == p.getMaxHealth(), "fire does not burn it: " + p.getHealth());
			p.level().setBlockAndUpdate(p.blockPosition(), Blocks.AIR.defaultBlockState());
		});
		context.waitTicks(10);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(!p.isOnFire() && p.getHealth() == p.getMaxHealth(), "and it does not burn on");
			p.level().setBlockAndUpdate(p.blockPosition().below(), Blocks.GRASS_BLOCK.defaultBlockState());
			GearTest.wear(p, null);
		});
	}

	private static void relics(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(RealmEffectsA.essences(p, 4) == 4, "the usual price");
			GearTest.relic(p, "potters_ring");
			check(RealmEffectsA.essences(p, 4) == 3 && RealmEffectsA.essences(p, 1) == 1, "one essence less, but never none");
			ForgeMenu menu = new ForgeMenu(1, p.getInventory());
			menu.getSlot(ForgeMenu.ITEM).set(GearTest.stack("kilnfire_sword"));
			int with = menu.offer(ForgeMenu.Action.REINFORCE).essences();
			GearTest.relic(p, "oasis_eye");
			int without = menu.offer(ForgeMenu.Action.REINFORCE).essences();
			check(without > 1 && with == without - 1, "the forge asks for less: " + without + " " + with);
			check(RealmEffectsA.wind(p) == 1.25F, "Second Wind heals more");
			p.setHealth(4);
			p.heal(5);
			float usual = p.getHealth() - 4;
			GearTest.relic(p, "glowvein_pin");
			p.setHealth(4);
			p.heal(5);
			check(RealmEffectsA.wind(p) == 1 && Math.abs((p.getHealth() - 4) / usual - 1.12) < 0.001, "healed more: " + usual + " " + (p.getHealth() - 4));
			p.setHealth(p.getMaxHealth());
			check(RealmEffectsA.jump(p, 0.52) == 0.52, "the usual jump");
			GearTest.relic(p, "wind_knot");
		});
		context.waitTicks(5);
		// The client asks as well.
		check(context.computeOnClient(mc -> RealmEffectsA.jump(mc.player, 0.52)) > 0.6, "a higher second jump");
		game.getServer().runOnServer(s -> player(s).setAttached(io.github.crystalbound.ModAttachments.ACCESSORIES, List.of()));
	}

	private static float lost(Zombie z) {
		return z.getMaxHealth() - z.getHealth();
	}

	private static Zombie byAge(MinecraftServer s, int n) {
		return GearTest.zombies(s).stream().sorted(java.util.Comparator.comparingInt(Zombie::getId)).toList().get(n);
	}

	private static void firm(Zombie z) {
		z.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
	}

	private static void weapons(ClientGameTestContext context, TestSingleplayerContext game) {
		float[] before = new float[3];
		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "kilnfire_sword");
			firm(GearTest.zombie(player(s), 0, 2));
		});
		GearTest.heavy(context);
		context.waitTicks(6);
		context.takeScreenshot("weapon_kilnfire_sword");
		game.getServer().runOnServer(s -> before[0] = byAge(s, 0).getHealth());
		context.waitTicks(35);
		game.getServer().runOnServer(s -> {
			Zombie z = byAge(s, 0);
			check(z.isOnFire() && z.getHealth() < before[0] - 2, "the embers burn on: " + before[0] + " " + GearTest.state(s));
		});
		context.waitTicks(80);
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "bellows_staff");
			firm(GearTest.zombie(player(s), 0, 4));
			firm(GearTest.zombie(player(s), 0, 9));
		});
		context.waitTicks(20);
		context.getInput().holdMouse(0);
		context.waitTicks(28);
		context.takeScreenshot("weapon_bellows_staff");
		game.getServer().runOnServer(s -> check(byAge(s, 0).isOnFire() && !byAge(s, 1).isOnFire(), "a jet as far as it goes: " + GearTest.state(s)));
		context.getInput().releaseMouse(0);
		context.waitTicks(20);
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "dunebreaker");
			firm(GearTest.zombie(player(s), 0, 3));
		});
		GearTest.heavy(context);
		context.waitTicks(3);
		context.takeScreenshot("weapon_dunebreaker");
		game.getServer().runOnServer(s -> {
			check(lost(byAge(s, 0)) > 0, "the lunge hits");
			check(GearTest.bite(player(s), byAge(s, 0), 5) == 0, "blows go over it");
		});
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			check(GearTest.bite(player(s), byAge(s, 0), 5) > 0, "but only during the lunge");
			player(s).setHealth(player(s).getMaxHealth());
		});
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "tether_spear");
			firm(GearTest.zombie(player(s), 0, 4));
			firm(GearTest.zombie(player(s), 0, 10));
		});
		context.getInput().lookAt(0, 0);
		GearTest.heavy(context);
		context.waitTicks(6);
		context.takeScreenshot("weapon_tether_spear");
		game.getServer().runOnServer(s -> before[0] = byAge(s, 0).getHealth());
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			check(byAge(s, 0).getHealth() < before[0] && before[0] < byAge(s, 0).getMaxHealth(), "it hits on both ways: " + before[0] + " " + GearTest.state(s));
			check(lost(byAge(s, 1)) > 0, "and far away: " + GearTest.state(s));
			check(Gear.is(player(s).getMainHandItem(), "tether_spear") && player(s).level().getEntitiesOfClass(ItemEntity.class, player(s).getBoundingBox().inflate(30)).isEmpty(), "nothing stays behind");
		});
		GearTest.clear(game);
		// Seen from the side
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.getInput().lookAt(0, 0);
		GearTest.heavy(context);
		// Once it is on its way
		context.waitTicks(2);
		context.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 20));
		for (int i = 0; i < 4; i++) {
			context.waitTicks(3);
			context.takeScreenshot("weapon_tether_spear_thrown_" + i);
		}
		context.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() - 20));
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		context.waitTicks(20);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "rootpiercer");
			GearTest.zombie(player(s), 0, 2);
		});
		context.waitTicks(5);
		context.takeScreenshot("weapon_rootpiercer");
		GearTest.combo(context, game, 2);
		game.getServer().runOnServer(s -> check(!byAge(s, 0).hasEffect(MobEffects.SLOWNESS), "not yet"));
		GearTest.hit(context, game);
		game.getServer().runOnServer(s -> check(byAge(s, 0).hasEffect(MobEffects.SLOWNESS), "the third stab holds: " + GearTest.state(s)));
		GearTest.clear(game);

		game.getServer().runOnServer(s -> {
			GearTest.hands(player(s), "gleamrod");
			GearTest.zombie(player(s), 0, 5);
			GearTest.zombie(player(s), 4, 6);
			GearTest.zombie(player(s), -4, 6);
			GearTest.zombie(player(s), 0, 10);
		});
		context.waitTicks(20);
		context.getInput().pressMouse(0);
		context.waitTicks(5);
		context.takeScreenshot("weapon_gleamrod");
		context.waitTicks(12);
		game.getServer().runOnServer(s -> {
			check(GearTest.zombies(s).stream().allMatch(z -> lost(z) > 0), "the bolt splits to all: " + GearTest.state(s));
			check(lost(byAge(s, 1)) < lost(byAge(s, 0)) * 0.6, "small ones are weaker");
		});
		GearTest.clear(game);
	}

	private static void bows(ClientGameTestContext context, TestSingleplayerContext game) {
		var hits = new java.util.concurrent.atomic.AtomicInteger();
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, all, taken, blocked) -> {
			if (source.getDirectEntity() instanceof AbstractArrow && taken > 0) {
				hits.incrementAndGet();
			}
		});
		for (String bow : new String[] {"velvet_bow", "mirage_bow", "mirage_bow", "mirage_bow", "mirage_bow", "galebow"}) {
			game.getServer().runOnServer(s -> {
				GearTest.hands(player(s), bow);
				if (!bow.equals("galebow")) {
					firm(GearTest.zombie(player(s), 0, 6));
				}
			});
			context.getInput().lookAt(0, 0);
			context.getInput().holdMouse(1);
			context.waitTicks(30);
			context.getInput().releaseMouse(1);
			context.waitTicks(bow.equals("galebow") ? 8 : 2);
			context.takeScreenshot("weapon_" + bow);
			game.getServer().runOnServer(s -> {
				var arrows = player(s).level().getEntities(EntityTypeTest.forClass(AbstractArrow.class), a -> true);
				if (bow.equals("galebow")) {
					check(arrows.size() == 1 && Math.abs(arrows.getFirst().getDeltaMovement().y) < 0.05 && arrows.getFirst().isNoGravity(), "it flies straight: " + arrows.getFirst().getDeltaMovement());
					arrows.forEach(AbstractArrow::discard);
				}
			});
			context.waitTicks(12);
			game.getServer().runOnServer(s -> {
				if (!bow.equals("galebow")) {
					check(hits.getAndSet(0) == (bow.equals("mirage_bow") ? 2 : 1), bow + " and how many arrows hit: " + GearTest.state(s));
				}
			});
			GearTest.clear(game);
		}
	}

	private static void shield(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "kilnfire_sword");
			p.setItemInHand(InteractionHand.OFF_HAND, GearTest.stack("glazed_shield"));
			check(RealmEffectsA.factor(p, p.damageSources().onFire()) == 1, "only while blocking");
		});
		context.waitTicks(10);
		context.getInput().holdMouse(1);
		context.waitTicks(20);
		context.takeScreenshot("shield_glazed_shield");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(RealmEffectsA.factor(p, p.damageSources().onFire()) == 0.5 && RealmEffectsA.factor(p, p.damageSources().cactus()) == 1, "half the fire");
			PalEntity fire = (PalEntity) io.github.crystalbound.ModEntities.byName("cindercherub").create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			check(RealmEffectsA.factor(p, p.damageSources().mobAttack(fire)) == 0.5, "companions of fire count, too");
		});
		context.getInput().releaseMouse(1);
		context.waitTicks(5);
	}

	// ---- caves ----

	/** A free place with a floor, deep inside the biome. */
	private static BlockPos hall(ServerLevel level, BlockPos middle, Realms.Realm realm) {
		BlockPos best = null;
		int most = 0;
		for (int x = -64; x <= 64; x += 4) {
			for (int z = -64; z <= 64; z += 4) {
				for (int y = -50; y < 60; y++) {
					BlockPos pos = middle.offset(x, 0, z).atY(y);
					if (!level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).isSolidRender() || !level.getBiome(pos).is(realm.biome())) {
						continue;
					}
					int free = 0;
					for (int dx = -12; dx <= 12; dx += 3) {
						for (int dy = 1; dy <= 10; dy += 3) {
							for (int dz = -12; dz <= 12; dz += 3) {
								BlockPos other = pos.offset(dx, dy, dz);
								free += level.isEmptyBlock(other) && level.getBiome(other).is(realm.biome()) ? 1 : 0;
							}
						}
					}
					if (free > most) {
						most = free;
						best = pos;
					}
				}
			}
		}
		System.out.println("[crystalbound-test] hall " + best + ", " + most + " free of 324");
		return best;
	}

	/** One of the places near the hall from which one sees far. */
	private static void view(ServerPlayer p, BlockPos hall, int seed) {
		ServerLevel level = p.level();
		var random = net.minecraft.util.RandomSource.create(seed);
		BlockPos best = hall;
		BlockPos aim = hall.above();
		double most = 0;
		for (int i = 0; i < 4000; i++) {
			BlockPos from = hall.offset(random.nextInt(41) - 20, random.nextInt(13) - 2, random.nextInt(41) - 20);
			if (!BlockPos.betweenClosedStream(from.offset(-1, -1, -1), from.offset(1, 2, 1)).allMatch(level::isEmptyBlock)) {
				continue;
			}
			double angle = random.nextDouble() * Math.PI * 2;
			double free = 0;
			for (int ray = -1; ray <= 1; ray++) {
				var eye = from.getCenter().add(0, 1, 0);
				var to = eye.add(Math.cos(angle + ray * 0.35) * 40, -4, Math.sin(angle + ray * 0.35) * 40);
				free += Math.min(30, level.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.VISUAL,
						net.minecraft.world.level.ClipContext.Fluid.ANY, p)).getLocation().distanceTo(eye));
			}
			if (free > most) {
				most = free;
				best = from;
				aim = from.offset((int) (Math.cos(angle) * 20), -1, (int) (Math.sin(angle) * 20));
			}
		}
		BiomeTest.look(p, level, best, aim);
	}

	/** Like {@link RealmTest#visit}, but below the ground. */
	static void cave(ClientGameTestContext context, TestSingleplayerContext game, Realms.Realm realm) {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
		context.runOnClient(mc -> {
			mc.options.renderDistance().set(8);
			mc.options.broadcastOptions();
			mc.options.hideGui = true;
		});
		AtomicReference<BlockPos> spot = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			long begin = System.nanoTime();
			var climate = level.getChunkSource().randomState().sampler();
			var source = level.getChunkSource().getGenerator().getBiomeSource();
			BlockPos best = BlockPos.ZERO;
			int most = 0;
			// A tiny corner of it says little.
			for (int attempt = 0; attempt < 4 && most < 100; attempt++) {
				BlockPos start = attempt == 0 ? BlockPos.ZERO : best.offset(attempt == 1 ? 1200 : attempt == 2 ? -2400 : 0, 0, attempt == 3 ? -2400 : 0);
				var found = level.findClosestBiome3d(b -> b.is(realm.biome()), start, 6400, 32, 32);
				check(found != null, realm.id() + " exists");
				System.out.println("[crystalbound-test] " + realm.id() + " at " + found.getFirst().toShortString() + " after " + (System.nanoTime() - begin) / 1_000_000 + " ms");
				// From its edge into its middle.
				best = found.getFirst();
				most = 0;
				for (int x = -6; x <= 6; x++) {
					for (int z = -6; z <= 6; z++) {
						BlockPos at = found.getFirst().offset(x * 24, 0, z * 24);
						int inside = 0;
						for (int dx = -2; dx <= 2; dx++) {
							for (int dz = -2; dz <= 2; dz++) {
								for (int y = -48; y <= 48; y += 16) {
									inside += source.getNoiseBiome((at.getX() + dx * 24) >> 2, y >> 2, (at.getZ() + dz * 24) >> 2, climate).is(realm.biome()) ? 1 : 0;
								}
							}
						}
						if (inside > most) {
							most = inside;
							best = at;
						}
					}
				}
				System.out.println("[crystalbound-test] middle " + best.toShortString() + ", " + most + " of 175");
			}
			var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, new ChunkPos(best.getX() >> 4, best.getZ() >> 4), 8);
			while (!loading.isDone()) {
				if (!level.getChunkSource().pollTask()) {
					Thread.onSpinWait();
				}
			}
			BlockPos hall = hall(level, best, realm);
			check(hall != null, "it has a hall");
			spot.set(hall);
			TreeMap<String, Integer> ground = new TreeMap<>();
			TreeMap<String, Integer> ceiling = new TreeMap<>();
			for (BlockPos pos : BlockPos.betweenClosed(hall.offset(-40, -20, -40), hall.offset(40, 20, 40))) {
				if (level.isEmptyBlock(pos) && level.getBiome(pos).is(realm.biome())) {
					if (level.getBlockState(pos.below()).isSolidRender()) {
						ground.merge(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos.below()).getBlock()).getPath(), 1, Integer::sum);
					}
					if (level.getBlockState(pos.above()).isSolidRender()) {
						ceiling.merge(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos.above()).getBlock()).getPath(), 1, Integer::sum);
					}
				}
			}
			// What only its landmarks are made of
			var built = switch (realm.id()) {
				case "clockwork_caves" -> net.minecraft.world.level.block.Blocks.OCHRE_FROGLIGHT;
				case "silent_deep" -> net.minecraft.world.level.block.Blocks.PEARLESCENT_FROGLIGHT;
				default -> net.minecraft.world.level.block.Blocks.RED_TERRACOTTA;
			};
			long lights = BlockPos.betweenClosedStream(hall.offset(-72, -70, -72), hall.offset(72, 50, 72)).filter(pos -> level.getBlockState(pos).is(built)).count();
			check(lights > (realm.id().equals("rootlight_caverns") ? 40 : 6), "there are landmarks: " + lights);
			System.out.println("[crystalbound-test] ground of " + realm.id() + ": " + ground);
			System.out.println("[crystalbound-test] ceiling of " + realm.id() + ": " + ceiling);
			int all = ground.values().stream().mapToInt(i -> i).sum();
			int own = ground.getOrDefault(realm.ground().top().substring(10), 0) + ground.getOrDefault(realm.ground().patch().substring(10), 0);
			// The cavern of a temple may lie in the middle of it.
			check(own > all / (ceiling.getOrDefault("tuff_bricks", 0) > 1000 ? 6 : 3), "the ground is " + realm.ground().top() + " and " + realm.ground().patch() + ": " + own + " of " + all);
			// Whatever lies above it keeps its own ground.
			BlockPos above = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, hall);
			check(!level.getBiome(above.above(20)).is(realm.biome()), "it is only below the ground");
		});
		for (int i = 0; i < 5; i++) {
			int n = i;
			game.getServer().runOnServer(s -> view(player(s), spot.get(), n));
			if (i == 3) {
				game.getServer().runCommand("effect give @a minecraft:night_vision 600 0 true");
			}
			BiomeTest.picture(context, "realm_" + realm.id() + "_" + i);
		}
		game.getServer().runOnServer(s -> {
			RealmTest.spawns(s.overworld(), spot.get(), realm);
			RealmTest.trail(player(s), spot.get(), realm);
			var alpha = s.overworld().getEntities(EntityTypeTest.forClass(PalEntity.class), p -> p.speciesId().equals(realm.alpha())).getFirst();
			check(alpha.getY() < s.overworld().getHeight(Heightmap.Types.OCEAN_FLOOR, alpha.getBlockX(), alpha.getBlockZ()) - 5, "in the cave, too: " + alpha.position());
		});
		context.waitTicks(5);
	}
}
