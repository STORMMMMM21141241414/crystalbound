package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModData;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.entity.Habitat;
import io.github.crystalbound.entity.PalAbility;
import io.github.crystalbound.entity.PalEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Blocks;

/** Every biome has its kinds, every kind has a model and data, moves in its habitat and can use its abilities. */
public class PalsTest implements FabricClientGameTest {
	private static final int PER_PAGE = 10;
	private static final EntityType<PalEntity> BOGCROC = ModEntities.byName("bogcroc");

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getServer().runCommand("gamemode creative @a");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("time set noon");
			game.getServer().runOnServer(s -> {
				everyBiomeHasFourOrFiveKinds(s.overworld());
				for (EntityType<PalEntity> type : ModEntities.PALS) {
					String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
					check(BuiltInRegistries.ITEM.containsKey(io.github.crystalbound.Crystalbound.id(ModData.species(id).secondary())), "material of " + id + " exists");
				}
				loot();
			});
			gallery(context, game);
			abilities(context, game);
			manners(context, game);
			swimming(context, game);
		}
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void everyBiomeHasFourOrFiveKinds(ServerLevel level) {
		TreeMap<String, Integer> wrong = new TreeMap<>();
		level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().forEach(biome -> {
			int kinds = 0;
			for (MobCategory category : MobCategory.values()) {
				kinds += (int) biome.value().getMobSettings().getMobs(category).unwrap().stream()
						.filter(w -> ModEntities.PALS.contains(w.value().type())).count();
			}
			String id = biome.key().identifier().getPath();
			if (!id.equals("the_void") && !id.equals("cosmos") && !id.equals("thornwall") && (kinds < 4 || kinds > 5)) {
				wrong.put(id, kinds);
			}
		});
		check(wrong.isEmpty(), "every biome has 4 or 5 kinds of companions, wrong: " + wrong);
	}

	/** Counts what a thousand victories leave. */
	private static void loot() {
		var random = net.minecraft.util.RandomSource.create(5);
		for (double luck : new double[] {0, 0.3}) {
			int[] count = new int[3];
			for (int i = 0; i < 4000; i++) {
				for (var stack : io.github.crystalbound.Loot.roll(ModData.species("embernewt"), 20, luck, random)) {
					count[stack.is(ModItems.essence(io.github.crystalbound.core.Element.FIRE)) ? 0 : stack.is(ModItems.MEMORY_SHARD) ? 2 : 1]++;
				}
			}
			check(Math.abs(count[0] / 4000.0 - 0.4 * (1 + luck)) < 0.04 && Math.abs(count[1] / 4000.0 - 0.5 * (1 + luck)) < 0.04 && Math.abs(count[2] / 4000.0 - 0.05 * (1 + luck)) < 0.015,
					"loot chances with luck " + luck + ": " + java.util.Arrays.toString(count));
		}
		var kinds = new java.util.HashSet<net.minecraft.world.item.Item>();
		for (int i = 0; i < 200; i++) {
			io.github.crystalbound.Loot.roll(ModData.species("puffram"), 5, 0, random).forEach(stack -> kinds.add(stack.getItem()));
		}
		check(kinds.size() == 6, "neutral companions leave any essence, below level 15 no shards: " + kinds);
	}

	private static void abilities(ClientGameTestContext context, TestSingleplayerContext game) {
		for (PalAbility ability : PalAbility.values()) {
			game.getServer().runOnServer(s -> {
				ServerLevel level = player(s).level();
				BlockPos pos = player(s).blockPosition().offset(0, 0, 8);
				PalEntity pal = ModEntities.PALS.stream().map(t -> t.create(level, EntitySpawnReason.COMMAND))
						.filter(p -> p.species().abilities().contains(ability.name().toLowerCase())).findFirst().orElseThrow();
				LivingEntity husk = EntityType.HUSK.create(level, EntitySpawnReason.COMMAND);
				pal.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
				husk.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 3.8);
				level.addFreshEntity(pal);
				level.addFreshEntity(husk);
				pal.setPalLevel(1);
				pal.setTarget(husk);
				float before = husk.getHealth();
				ability.use(pal, level, husk);
				check(husk.getHealth() < before, ability + " by " + pal.speciesId() + " hurts its target");
				pal.discard();
				husk.discard();
			});
			context.waitTick();
		}
	}

	/** Whom companions attack. */
	private static void manners(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runCommand("difficulty normal");
		PalEntity[] pal = new PalEntity[2];
		LivingEntity[] other = new LivingEntity[1];
		game.getServer().runOnServer(s -> {
			pal[0] = strong(player(s), BOGCROC, 5);
			pal[0].setPalLevel(50);
		});
		context.waitTicks(40);
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == null, "in a harmless place nobody starts a fight, not even at level 50");
			pal[0].hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 1);
		});
		context.waitTicks(15);
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == player(s), "but fights back");
			pal[0].discard();
			player(s).setHealth(20);
			int far = 0;
			while (io.github.crystalbound.PlaceLevel.of(player(s).level()).surface(far, 0) < PalEntity.WILD_PLACE + 3) {
				far += 50;
				check(far < 30000, "there is a dangerous place");
			}
			player(s).teleportTo(far + 0.5, player(s).getY(), 0.5);
		});
		context.waitTicks(60);
		game.getServer().runOnServer(s -> {
			player(s).setHealth(20);
			int place = io.github.crystalbound.PlaceLevel.at(player(s).level(), player(s).blockPosition());
			check(place >= PalEntity.WILD_PLACE, "this place is dangerous: " + place + " at " + player(s).blockPosition().toShortString());
			pal[0] = strong(player(s), BOGCROC, 7);
			pal[0].setPalLevel(1);
			pal[1] = strong(player(s), BOGCROC, 22);
			pal[1].setPalLevel(20);
			other[0] = EntityType.COW.spawn(player(s).level(), player(s).blockPosition().offset(0, 0, 6), EntitySpawnReason.COMMAND);
		});
		for (int i = 0; i < 8; i++) {
			context.waitTicks(5);
			game.getServer().runOnServer(s -> player(s).setHealth(20));
		}
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == player(s), "in a dangerous place even a weak one attacks on its own");
			check(pal[1].getTarget() == null, "but not from far away");
			check(other[0].getHealth() == other[0].getMaxHealth(), "animals are left alone");
			player(s).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
		});
		context.waitTicks(10);
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == null, "nobody attacks in creative mode");
			pal[0].discard();
			pal[1].discard();
			other[0].discard();
		});
	}

	private static PalEntity strong(ServerPlayer player, EntityType<PalEntity> type, int distance) {
		PalEntity pal = type.spawn(player.level(), player.blockPosition().offset(0, 0, distance), EntitySpawnReason.COMMAND);
		strengthen(pal);
		return pal;
	}

	private static void strengthen(LivingEntity entity) {
		entity.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
		entity.setHealth(1000);
	}

	private static void swimming(ClientGameTestContext context, TestSingleplayerContext game) {
		List<PalEntity> swimmers = new ArrayList<>();
		List<BlockPos> start = new ArrayList<>();
		game.getServer().runOnServer(s -> {
			ServerLevel level = player(s).level();
			BlockPos corner = player(s).blockPosition().offset(-12, 1, 6);
			// Rows of six, so that everybody has a place.
			long count = ModEntities.PALS.stream().filter(type -> type.create(level, EntitySpawnReason.COMMAND).habitat() == Habitat.WATER).count();
			int deep = 6 + 4 * (int) ((count + 5) / 6);
			for (BlockPos p : BlockPos.betweenClosed(corner, corner.offset(24, 7, deep))) {
				boolean wall = p.getX() == corner.getX() || p.getX() == corner.getX() + 24 || p.getZ() == corner.getZ() || p.getZ() == corner.getZ() + deep;
				level.setBlock(p, wall ? Blocks.GLASS.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
			}
			for (EntityType<PalEntity> type : ModEntities.PALS) {
				PalEntity pal = type.create(level, EntitySpawnReason.COMMAND);
				if (pal.habitat() == Habitat.WATER) {
					int n = swimmers.size();
					BlockPos pos = corner.offset(3 + n % 6 * 3, 2 + n % 3, 3 + n / 6 * 4);
					check(PalEntity.canSpawn(type, Habitat.WATER, level, EntitySpawnReason.NATURAL, pos), pal.speciesId() + " may appear in water");
					pal.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
					check(pal.checkSpawnRules(level, EntitySpawnReason.NATURAL) && pal.checkSpawnObstruction(level), pal.speciesId() + " is not blocked by water");
					pal.setPalLevel(5);
					level.addFreshEntity(pal);
					swimmers.add(pal);
					start.add(pos);
				}
			}
		});
		context.getInput().lookAt(0, -12);
		context.waitTicks(300);
		context.takeScreenshot("swimmers");
		context.waitTicks(200);
		game.getServer().runOnServer(s -> {
			for (int i = 0; i < swimmers.size(); i++) {
				PalEntity pal = swimmers.get(i);
				check(pal.isAlive() && pal.getHealth() == pal.getMaxHealth() && pal.getAirSupply() == pal.getMaxAirSupply(), pal.speciesId() + " does not drown");
			}
			long moved = java.util.stream.IntStream.range(0, swimmers.size()).filter(i -> swimmers.get(i).distanceToSqr(start.get(i).getCenter()) > 2).count();
			check(moved >= swimmers.size() / 2, moved + " of " + swimmers.size() + " swim around");
			swimmers.forEach(PalEntity::discard);
		});
	}

	private static void gallery(ClientGameTestContext context, TestSingleplayerContext game) {
		context.getInput().lookAt(0, 14);
		for (int page = 0; page * PER_PAGE < ModEntities.PALS.size(); page++) {
			int first = page * PER_PAGE;
			game.getServer().runOnServer(s -> {
				ServerLevel level = player(s).level();
				level.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(PalEntity.class), p -> true).forEach(PalEntity::discard);
				for (int i = first; i < Math.min(first + PER_PAGE, ModEntities.PALS.size()); i++) {
					PalEntity pal = ModEntities.PALS.get(i).create(level, EntitySpawnReason.COMMAND);
					int n = i - first;
					int row = n / 5;
					pal.snapTo(player(s).getX() + (n % 5 - 2) * (1.9 + row * 0.6), player(s).getY() + row * 1.3, player(s).getZ() + 4.5 + row * 2.2, 150, 0);
					pal.setYBodyRot(150);
					pal.setYHeadRot(150);
					pal.setNoAi(true);
					pal.setNoGravity(true);
					pal.setPalLevel(1);
					level.addFreshEntity(pal);
				}
			});
			context.waitTicks(12);
			context.takeScreenshot("gallery_" + (page + 1));
		}
		game.getServer().runOnServer(s -> player(s).level().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(PalEntity.class), p -> true)
				.forEach(PalEntity::discard));
	}
}
