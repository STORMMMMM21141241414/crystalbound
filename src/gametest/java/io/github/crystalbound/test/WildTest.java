package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.entity.CompanionSpawner;
import io.github.crystalbound.entity.PalEntity;
import java.util.TreeMap;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.entity.EntityTypeTest;

/** The game's own spawning brings companions into oceans, caves, the Nether and the End. */
public class WildTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).create()) {
			game.getServer().runCommand("gamemode creative @a");
			place(context, game, Level.OVERWORLD, "ocean", b -> b.is(BiomeTags.IS_OCEAN), 60, MobCategory.CREATURE);
			place(context, game, Level.OVERWORLD, "cave", b -> b.is(Biomes.LUSH_CAVES) || b.is(Biomes.DRIPSTONE_CAVES), 0, MobCategory.AMBIENT);
			place(context, game, Level.NETHER, "nether", b -> b.is(BiomeTags.IS_NETHER), 64, MobCategory.CREATURE);
			place(context, game, Level.END, "end", b -> b.is(BiomeTags.IS_END), 64, MobCategory.CREATURE);
		}
	}

	/** Why nothing comes: what lies around the player. */
	private static String around(ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
		StringBuilder text = new StringBuilder("; player at " + player.blockPosition().toShortString());
		for (int i = 0; i < 8; i++) {
			int x = player.getBlockX() + (int) (Math.cos(i * Math.PI / 4) * 36);
			int z = player.getBlockZ() + (int) (Math.sin(i * Math.PI / 4) * 36);
			int floor = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, x, z);
			BlockPos pos = new BlockPos(x, floor, z);
			text.append(" | ").append(floor).append(' ').append(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)).append(' ')
					.append(level.getBiome(pos).getRegisteredName()).append(' ').append(level.getBlockState(pos.below())).append(' ').append(level.getRawBrightness(pos, 0));
		}
		return text.toString();
	}

	private static void place(ClientGameTestContext context, TestSingleplayerContext game, ResourceKey<Level> dimension, String name,
			Predicate<Holder<Biome>> biome, int height, MobCategory category) {
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.getLevel(dimension);
			var found = level.findClosestBiome3d(biome, new BlockPos(0, height, 0), 6400, 32, 64);
			check(found != null, name + " exists");
			player(s).getAbilities().flying = true;
			player(s).onUpdateAbilities();
			BlockPos pos = found.getFirst();
			player(s).teleportTo(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, java.util.Set.of(), 0, 20, true);
		});
		context.waitTicks(60);
		game.getServer().runOnServer(s -> {
			ServerLevel level = player(s).level();
			ChunkPos center = player(s).chunkPosition();
			for (int dx = -4; dx <= 4; dx++) {
				for (int dz = -4; dz <= 4; dz++) {
					var chunk = level.getChunk(center.x() + dx, center.z() + dz);
					for (int i = 0; i < 400; i++) {
						NaturalSpawner.spawnCategoryForChunk(category, level, chunk, (type, pos, c) -> true, (mob, c) -> { });
					}
				}
			}
			TreeMap<String, Integer> kinds = new TreeMap<>();
			for (PalEntity pal : level.getEntities(EntityTypeTest.forClass(PalEntity.class), PalEntity::isAlive)) {
				kinds.merge(pal.speciesId(), 1, Integer::sum);
			}
			check(kinds.size() >= 3, "several kinds appear on their own, " + name + ": " + kinds);
			level.getEntities(EntityTypeTest.forClass(PalEntity.class), PalEntity::isAlive).stream()
					.min(java.util.Comparator.comparingDouble(player(s)::distanceToSqr))
					.ifPresent(pal -> player(s).teleportTo(pal.getX(), pal.getY() + 1, pal.getZ() - 4));
			player(s).getAbilities().flying = true;
			player(s).onUpdateAbilities();
			player(s).setYRot(0);
			// Hunted ones come back near the player.
			level.getEntities(EntityTypeTest.forClass(PalEntity.class), PalEntity::isAlive).forEach(PalEntity::discard);
			int tries = 0;
			while (tries < 400 && !CompanionSpawner.refill(level, player(s))) {
				tries++;
			}
			var back = level.getEntities(EntityTypeTest.forClass(PalEntity.class), PalEntity::isAlive);
			check(!back.isEmpty() && tries < 60, "new companions come, " + name + ": " + back.size() + " after " + tries + " tries" + (tries < 60 ? "" : around(level, player(s))));
			check(back.stream().allMatch(pal -> pal.distanceTo(player(s)) > 15), "but not right beside the player");
		});
		context.waitTicks(30);
		context.getInput().lookAt(0, 10);
		context.waitTicks(3);
		context.takeScreenshot("wild_" + name);
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
