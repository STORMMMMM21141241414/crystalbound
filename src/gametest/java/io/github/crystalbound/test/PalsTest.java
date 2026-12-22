package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModData;
import io.github.crystalbound.ModEntities;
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

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getServer().runCommand("gamemode creative @a");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("time set noon");
			game.getServer().runOnServer(s -> {
				everyBiomeHasFourOrFiveKinds(s.overworld());
				for (EntityType<PalEntity> type : ModEntities.PALS) {
					String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
					check(BuiltInRegistries.ITEM.containsKey(Identifier.parse(ModData.species(id).favoriteFood())), "favourite food of " + id + " exists");
				}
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
			if (!id.equals("the_void") && (kinds < 4 || kinds > 5)) {
				wrong.put(id, kinds);
			}
		});
		check(wrong.isEmpty(), "every biome has 4 or 5 kinds of companions, wrong: " + wrong);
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

	/** Whom companions and wild creatures attack, and when they stop. */
	private static void manners(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runCommand("difficulty normal");
		// A wild one that was hit fights back until it gets bait.
		PalEntity[] pal = new PalEntity[1];
		LivingEntity[] other = new LivingEntity[1];
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			pal[0] = strong(player, 5);
		});
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			pal[0].hurtServer(player.level(), player.damageSources().playerAttack(player), 1);
		});
		context.waitTicks(15);
		game.getServer().runOnServer(s -> {
			ServerPlayer player = player(s);
			check(pal[0].getTarget() == player, "a wild creature fights back");
			player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(io.github.crystalbound.ModItems.BAIT));
			pal[0].mobInteract(player, net.minecraft.world.InteractionHand.MAIN_HAND);
		});
		context.waitTicks(15);
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == null, "bait ends the fight");
			pal[0].hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 1);
		});
		context.waitTicks(15);
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == player(s), "until it is hit again");
			pal[0].setHealth(pal[0].getMaxHealth() * 0.05F);
		});
		context.waitTicks(10);
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == null, "a fleeing creature does not fight");
			pal[0].discard();

			// A companion helps, and stops when it has to sit.
			player(s).setHealth(20);
			pal[0] = strong(player(s), 3);
			pal[0].tame(player(s));
			other[0] = EntityType.HUSK.spawn(player(s).level(), player(s).blockPosition().offset(0, 0, 6), EntitySpawnReason.COMMAND);
			strengthen(other[0]);
			player(s).setLastHurtMob(other[0]);
		});
		context.waitTicks(40);
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == other[0] && other[0].getHealth() < 1000, "a companion attacks what its owner attacks");
			check(other[0].getLastHurtByPlayer() == player(s), "its hits count as the owner's");
			pal[0].setOrderedToSit(true);
		});
		context.waitTicks(10);
		float[] health = new float[1];
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == null, "a companion that has to sit does not fight");
			health[0] = other[0].getHealth();
		});
		context.waitTicks(60);
		game.getServer().runOnServer(s -> {
			check(other[0].getHealth() >= health[0], "and does not hurt anybody");
			pal[0].setOrderedToSit(false);
			other[0].discard();
			player(s).setHealth(20);
			ServerLevel level = player(s).level();
			// Not everything the owner hits is an enemy.
			for (EntityType<? extends LivingEntity> type : List.of(EntityType.HORSE, EntityType.WOLF, EntityType.ARMOR_STAND)) {
				LivingEntity friend = type.create(level, EntitySpawnReason.COMMAND);
				if (friend instanceof net.minecraft.world.entity.animal.equine.AbstractHorse horse) {
					horse.setTamed(true);
				}
				if (friend instanceof net.minecraft.world.entity.TamableAnimal wolf) {
					wolf.setTame(true, false);
				}
				check(!pal[0].wantsToAttack(friend, player(s)), "a companion spares " + type.toShortString());
			}
			var second = net.fabricmc.fabric.api.entity.FakePlayer.get(level);
			PalEntity theirs = strong(player(s), 8);
			theirs.tame(second);
			level.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.PVP, false, s);
			check(!pal[0].canAttack(second) && !pal[0].canAttack(theirs), "without PvP other players and their companions are safe");
			check(!theirs.hurtServer(level, player(s).damageSources().playerAttack(player(s)), 1), "also from the players themselves");
			level.getGameRules().set(net.minecraft.world.level.gamerules.GameRules.PVP, true, s);
			check(pal[0].canAttack(second), "with PvP they are not");
			check(!pal[0].canAttack(player(s)), "the owner is always safe");
			theirs.discard();
			// What was hit long ago is over.
			other[0] = EntityType.COW.spawn(level, player(s).blockPosition().offset(0, 0, 6), EntitySpawnReason.COMMAND);
			strengthen(other[0]);
			pal[0].setOrderedToSit(true);
			player(s).setLastHurtMob(other[0]);
		});
		context.waitTicks(120);
		game.getServer().runOnServer(s -> pal[0].setOrderedToSit(false));
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			check(pal[0].getTarget() == null, "old victims are left alone");
			pal[0].discard();
			other[0].discard();
		});
		game.getServer().runCommand("gamemode creative @a");
	}

	private static PalEntity strong(ServerPlayer player, int distance) {
		PalEntity pal = ModEntities.MOSSBUCK.spawn(player.level(), player.blockPosition().offset(0, 0, distance), EntitySpawnReason.COMMAND);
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
			for (BlockPos p : BlockPos.betweenClosed(corner, corner.offset(24, 7, 14))) {
				boolean wall = p.getX() == corner.getX() || p.getX() == corner.getX() + 24 || p.getZ() == corner.getZ() || p.getZ() == corner.getZ() + 14;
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
