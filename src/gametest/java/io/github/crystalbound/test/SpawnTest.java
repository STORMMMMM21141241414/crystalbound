package io.github.crystalbound.test;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.entity.PalEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;

/** A normally generated world must contain wild companions without any help. */
public class SpawnTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).create()) {
			game.getServer().runCommand("gamemode creative @a");
			game.getServer().runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				var found = player.level().findClosestBiome3d(b -> b.is(BiomeTags.IS_SAVANNA), player.blockPosition(), 6400, 32, 64);
				PlayTest.check(found != null, "a savanna exists");
				BlockPos pos = found.getFirst();
				player.level().getChunk(pos);
				int y = player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
				player.teleportTo(pos.getX() + 0.5, y + 1, pos.getZ() + 0.5);
			});
			// One chunk gets a companion only now and then, so roll the game's own chunk spawning many times.
			game.getServer().runOnServer(s -> {
				ServerLevel level = s.getPlayerList().getPlayers().getFirst().level();
				ChunkPos center = s.getPlayerList().getPlayers().getFirst().chunkPosition();
				RandomSource random = RandomSource.create(1);
				int before = level.getEntities(EntityTypeTest.forClass(PathfinderMob.class), PathfinderMob::isAlive).size();
				int savannas = 0;
				// Every twentieth animal is one, so a tiny savanna needs more tries.
				for (int round = 0; round < 40 && level.getEntities(ModEntities.EMBERNEWT, PalEntity::isAlive).isEmpty(); round++) {
					for (int dx = -5; dx <= 5; dx++) {
						for (int dz = -5; dz <= 5; dz++) {
							ChunkPos chunk = new ChunkPos(center.x() + dx, center.z() + dz);
							level.getChunk(chunk.x(), chunk.z());
							BlockPos middle = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, chunk.getMiddleBlockPosition(0));
							if (level.getBiome(middle).is(BiomeTags.IS_SAVANNA)) {
								savannas++;
								for (int i = 0; i < 60; i++) {
									NaturalSpawner.spawnMobsForChunkGeneration(level, level.getBiome(middle), chunk, random);
								}
							}
						}
					}
				}
				int animals = level.getEntities(EntityTypeTest.forClass(PathfinderMob.class), PathfinderMob::isAlive).size() - before;
				int newts = level.getEntities(ModEntities.EMBERNEWT, PalEntity::isAlive).size();
				PlayTest.check(newts > 0, "wild Embernewts appear in a savanna: " + newts + " of " + animals + " new animals, " + savannas + " chunks");
			});
			context.waitTicks(20);
			game.getServer().runOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				PalEntity pal = player.level().getEntities(ModEntities.EMBERNEWT, PalEntity::isAlive).getFirst();
				player.teleportTo(pal.getX(), pal.getY() + 1.5, pal.getZ() - 4);
				player.setYRot(0);
			});
			context.waitTicks(40);
			context.getInput().lookAt(0, 25);
			context.waitTicks(5);
			context.takeScreenshot("wild_embernewt");
		}
	}
}
