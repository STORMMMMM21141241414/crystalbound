package io.github.crystalbound.test;

import io.github.crystalbound.ModItems;
import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.nether.NetherKind;
import io.github.crystalbound.pack.Backpack;
import io.github.crystalbound.pack.Backpacks;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.last.LastTemple;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Dies in the arenas and looks where the things are. WHERE is a list of rare biomes, structures of the Nether, story, last and end. */
public class DeathTest implements FabricClientGameTest {
	private static Vec3 home;
	private static Boss boss;
	private static Vec3 lies;

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String[] places = System.getenv().getOrDefault("WHERE", "mist_marsh,lodge,story,end").split(",");
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("7")).create()) {
			game.getServer().runCommand("gamerule minecraft:keep_inventory false");
			game.getServer().runCommand("gamerule minecraft:immediate_respawn false");
			game.getServer().runCommand("difficulty normal");
			for (String place : places) {
				BossKind kind = switch (place) {
					case "story" -> BossKind.MORROWICK;
					case "last" -> BossKind.SAINT;
					case "end" -> BossKind.HERALD;
					default -> nether(place) != null ? nether(place).boss : BossKind.GULGRATH;
				};
				var dimension = place.equals("end") ? Level.END : nether(place) != null ? Level.NETHER : Level.OVERWORLD;
				game.getServer().runOnServer(s -> home = home(s.getLevel(dimension), place));
				die(context, game, place, dimension, kind);
			}
		}
	}

	private static NetherKind nether(String place) {
		return List.of(NetherKind.values()).stream().filter(kind -> kind.id().equals(place)).findFirst().orElse(null);
	}

	static Vec3 home(ServerLevel level, String place) {
		if (place.equals("story")) {
			return Arenas.build(level, StoryBoss.MORROWICK).middle();
		}
		if (place.equals("last")) {
			BlockPos at = LastTemple.at(new BlockPos(0, 15, -44));
			return Vec3.atBottomCenterOf(at);
		}
		if (place.equals("end")) {
			net.minecraft.world.level.levelgen.feature.EndPlatformFeature.createEndPlatform(level, ServerLevel.END_SPAWN_POINT.below(), true);
			return new Vec3(0.5, 63, 0.5);
		}
		boolean below = nether(place) != null;
		var key = ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(below ? "nether_" + place : place + "_arena"));
		var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key);
		BlockPos found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), BlockPos.ZERO, 100, false).getFirst();
		ChunkPos chunk = new ChunkPos(found.getX() >> 4, found.getZ() >> 4);
		Structure own = structure.value();
		BlockPos at = level.getChunk(chunk.x(), chunk.z(), ChunkStatus.STRUCTURE_STARTS, true).getStartForStructure(own).getPieces().getFirst().getLocatorPosition();
		for (int x = -7; x <= 7; x++) {
			for (int z = -7; z <= 7; z++) {
				level.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
			}
		}
		return Vec3.atBottomCenterOf(below ? at.above() : at.below(4));
	}

	private static void die(ClientGameTestContext context, TestSingleplayerContext game, String place, ResourceKey<Level> dimension, BossKind kind) {
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.getLevel(dimension);
			ServerPlayer player = player(s);
			player.getInventory().clearContent();
			player.getInventory().add(new ItemStack(Items.DIAMOND, 40));
			player.getInventory().add(new ItemStack(Items.IRON_SWORD));
			player.giveExperienceLevels(10);
			Backpacks.wear(player, Backpacks.item(Backpack.SATCHEL));
			player.teleportTo(level, home.x + 4, home.y + 1, home.z, Set.of(), 0, 0, true);
		});
		// First the chunks have to stay loaded.
		context.waitTicks(30);
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.getLevel(dimension);
			if (place.equals("end") || place.equals("last")) {
				boss = ModEntities.boss(kind).create(level, EntitySpawnReason.TRIGGERED);
				boss.snapTo(home.x, home.y, home.z, 0, 0);
				boss.enterArena(home, false);
				level.addFreshEntity(boss);
			}
		});
		context.waitTicks(50);
		game.getServer().runOnServer(s -> {
			if (!place.equals("end") && !place.equals("last")) {
				boss = s.getLevel(dimension).getEntitiesOfClass(Boss.class, new AABB(BlockPos.containing(home)).inflate(60)).getFirst();
			}
			System.out.println("[death] " + place + " dies at " + player(s).position() + " in " + player(s).level().dimension().identifier() + ", boss at " + boss.position() + " removed " + boss.getRemovalReason() + " part " + boss.fight().within(player(s).position()) + " health " + player(s).getHealth());
			player(s).kill(player(s).level());
		});
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			if (place.equals("end")) {
				return;
			}
			lies = Vec3.atBottomCenterOf(player(s).getLastDeathLocation().orElseThrow().pos());
			check(lies.distanceTo(home) > 25, place + ": the compass leads out of the arena");
		});
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(20);
		if (place.equals("end")) {
			for (int i = 0; i < 40 && game.getServer().computeOnServer(s -> player(s).getInventory().countItem(Items.DIAMOND)) < 40; i++) {
				context.waitTicks(10);
			}
			context.waitTicks(10);
			game.getServer().runOnServer(s -> {
				System.out.println("[death] end: in " + player(s).level().dimension().identifier() + " at " + player(s).position() + " with " + java.util.stream.IntStream.range(0, player(s).getInventory().getContainerSize()).mapToObj(i -> player(s).getInventory().getItem(i)).filter(i -> !i.isEmpty()).toList()
						+ " around " + player(s).level().getEntitiesOfClass(ItemEntity.class, player(s).getBoundingBox().inflate(20)));
				check(player(s).level().dimension() != Level.END && player(s).getInventory().countItem(Items.DIAMOND) == 40 && player(s).getInventory().countItem(Backpacks.item(Backpack.SATCHEL).getItem()) == 1, "after the last fight everything comes back to its owner");
				boss.discard();
			});
			return;
		}
		game.getServer().runCommand("gamemode spectator @a");
		game.getServer().runOnServer(s -> {
			Vec3 way = home.subtract(lies).multiply(1, 0, 1).normalize();
			player(s).teleportTo(s.getLevel(dimension), lies.x - way.x * 6, lies.y + 3, lies.z - way.z * 6, Set.of(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), 15, true);
		});
		context.waitTicks(80);
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.getLevel(dimension);
			List<ItemEntity> things = level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(home, 500, 600, 500), item -> item.getItem().is(Items.DIAMOND) || item.getItem().is(Items.IRON_SWORD) || item.getItem().is(Backpacks.item(Backpack.SATCHEL).getItem()));
			BlockPos grave = BlockPos.containing(lies);
			System.out.println("[death] " + place + " home " + home + " grave " + grave + " on " + level.getBlockState(grave.below()).getBlock() + " things " + things.size());
			check(level.getBlockState(grave).is(ModItems.byName("keeping_gravestone") instanceof net.minecraft.world.item.BlockItem item ? item.getBlock() : null) && things.isEmpty(), place + ": the compass leads to a grave, and nothing lies around");
			check(kind.human() ? lies.distanceTo(home) > 55 : !boss.fight().within(lies) && lies.distanceTo(home) > 25, place + ": it stands outside of the arena, " + (int) lies.distanceTo(home) + " blocks from the middle");
			check(level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, new AABB(grave).inflate(8)).size() > 0, place + ": the experience lies there, too");
			check(io.github.crystalbound.story.Cosmos.at(level, lies) == null, place + ": not in the hollow of a temple");
		});
		context.takeScreenshot("death_" + place);
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.getLevel(dimension);
			BlockPos grave = BlockPos.containing(lies);
			ServerPlayer player = player(s);
			player.getInventory().clearContent();
			player.getInventory().setItem(0, new ItemStack(Items.DIRT, 5));
			check(level.mayInteract(player, grave), place + ": the grave answers to clicks");
			player.gameMode.useItemOn(player, level, player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(grave), net.minecraft.core.Direction.UP, grave, false));
			check(player.getInventory().getItem(0).is(Items.DIAMOND) && player.getInventory().getItem(0).getCount() == 40 && player.getInventory().getItem(1).is(Items.IRON_SWORD) && Backpacks.worn(player).is(Backpacks.item(Backpack.SATCHEL).getItem())
					&& player.getInventory().countItem(Items.DIRT) == 5, place + ": one click, and everything is where it was before");
			check(level.getBlockState(grave).isAir() && player.getInventory().countItem(ModItems.byName("keeping_gravestone")) == 0, place + ": the grave is gone, and nobody gets a stone for it");
			player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
		});
		game.getServer().runOnServer(s -> s.getLevel(dimension).getEntitiesOfClass(ItemEntity.class, AABB.ofSize(home, 500, 600, 500)).forEach(ItemEntity::discard));
		game.getServer().runOnServer(s -> boss.discard());
	}
}
