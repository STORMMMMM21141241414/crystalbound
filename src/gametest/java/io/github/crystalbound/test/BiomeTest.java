package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import com.mojang.datafixers.util.Pair;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.worldgen.ArenaPiece;
import io.github.crystalbound.worldgen.RareBiome;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Every rare biome can be found and has its arena in the middle, with a free and flat fighting ground. */
public class BiomeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).create()) {
			game.getServer().runCommand("gamemode creative @a");
			game.getServer().runCommand("time set 5000");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(10);
				mc.options.broadcastOptions();
			});
			context.runOnClient(mc -> mc.options.hideGui = true);
			// BIOMES=0/3 visits only the first third, so that several games can share the work.
			String[] part = System.getenv().getOrDefault("BIOMES", "0/1").split("/");
			for (RareBiome biome : RareBiome.values()) {
				if (biome.ordinal() % Integer.parseInt(part[1]) == Integer.parseInt(part[0])) {
					visit(context, game, biome);
				}
			}
		}
	}

	private static void visit(ClientGameTestContext context, TestSingleplayerContext game, RareBiome biome) {
		AtomicReference<BlockPos> altar = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			long begin = System.nanoTime();
			ServerLevel level = s.overworld();
			var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
			var arena = structures.getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(biome.id() + "_arena")));
			Pair<BlockPos, ?> found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(arena), BlockPos.ZERO, 100, false);
			check(found != null, "arena exists: " + biome.id());
			BlockPos pos = found.getFirst();
			System.out.println("[arena] searched for " + (System.nanoTime() - begin) / 1_000_000 + " ms");
			var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
			StructureStart start = chunk.getStartForStructure(arena.value());
			check(start != null && start.isValid(), "arena starts here: " + biome.id());
			// Asking for everything at once is much faster than waiting for the chunks around a player.
			var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, chunk.getPos(), 11);
			while (!loading.isDone()) {
				if (!level.getChunkSource().pollTask()) {
					Thread.onSpinWait();
				}
			}
			System.out.println("[arena] all chunks after " + (System.nanoTime() - begin) / 1_000_000 + " ms");
			altar.set(start.getPieces().getFirst().getLocatorPosition());
			BlockPos center = altar.get();
			check(level.getBiome(center).is(biome.key), "arena is in its biome: " + biome.id());
			int floor = center.getY() - 4;
			java.util.List<String> blocked = new java.util.ArrayList<>();
			int holes = 0;
			int radius = (int) ArenaPiece.GROUND;
			for (int x = -radius; x <= radius; x++) {
				for (int z = -radius; z <= radius; z++) {
					double distance = Math.hypot(x, z);
					if (distance > radius) {
						continue;
					}
					if (!level.getBlockState(new BlockPos(center.getX() + x, floor, center.getZ() + z)).isSolidRender()) {
						holes++;
					}
					if (distance > 9 && distance < 33) {
						for (int y = 1; y < 25; y++) {
							BlockPos at = new BlockPos(center.getX() + x, floor + y, center.getZ() + z);
							var state = level.getBlockState(at);
							// Lichen and flowers are in nobody's way.
							if (!state.is(Blocks.SNOW) && !state.getCollisionShape(level, at).isEmpty()) {
								blocked.add(state + " " + x + " " + y + " " + z);
							}
						}
					}
				}
			}
			check(holes == 0 && blocked.isEmpty(), "fighting ground is flat and free: " + biome.id() + ", holes " + holes + ", blocked " + blocked);
			check(level.getBlockState(center).is(biome.arena.trim()), "altar is in the middle: " + biome.id());
			check(level.getChunkSource().getGenerator().getMobsAt(level.getBiome(center), level.structureManager(), MobCategory.MONSTER, center.above()).isEmpty(),
					"no monsters in the arena: " + biome.id());
			System.out.println("[arena] " + biome.id() + " at " + center.toShortString());
			look(player(s), level, center.offset(-100, 78, -100), center.offset(0, -4, 0));
		});
		picture(context, "arena_" + biome.id());
		game.getServer().runOnServer(s -> look(player(s), s.overworld(), altar.get().offset(-28, 1, -8), altar.get().offset(20, 9, 4)));
		picture(context, "inside_" + biome.id());
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos spot = altar.get().offset(170, 0, 0);
			int y = level.getChunk(spot.getX() >> 4, spot.getZ() >> 4).getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, spot.getX() & 15, spot.getZ() & 15);
			look(player(s), level, spot.atY(Math.max(y, 62) + 20), spot.offset(60, 0, 30).atY(Math.max(y, 62) - 15));
		});
		picture(context, "biome_" + biome.id());
		game.getServer().runOnServer(s -> spawn(player(s), biome));
	}

	/** Lets the game spawn creatures on its own around the player. */
	private static void spawn(ServerPlayer player, RareBiome biome) {
		ServerLevel level = player.level();
		for (int dx = -6; dx <= 6; dx++) {
			for (int dz = -6; dz <= 6; dz++) {
				var chunk = level.getChunkSource().getChunkNow(player.chunkPosition().x() + dx, player.chunkPosition().z() + dz);
				for (MobCategory category : chunk == null ? new MobCategory[0] : new MobCategory[] {MobCategory.CREATURE, MobCategory.WATER_CREATURE, MobCategory.AMBIENT}) {
					for (int i = 0; i < 60; i++) {
						NaturalSpawner.spawnCategoryForChunk(category, level, chunk, (type, pos, c) -> level.getBiome(pos).is(biome.key), (mob, c) -> { });
					}
				}
			}
		}
		TreeMap<String, Integer> kinds = new TreeMap<>();
		var pals = level.getEntities(EntityTypeTest.forClass(PalEntity.class), PalEntity::isAlive);
		pals.forEach(pal -> kinds.merge(pal.speciesId(), 1, Integer::sum));
		check(kinds.size() >= 3, "several kinds appear on their own, " + biome.id() + ": " + kinds);
		pals.forEach(PalEntity::discard);
	}

	/** Looks at the sky while the chunks load, because drawing them again and again is what takes the most time. */
	static void picture(ClientGameTestContext context, String name) {
		long start = System.nanoTime();
		context.waitTicks(4);
		float pitch = context.computeOnClient(mc -> mc.player.getXRot());
		context.runOnClient(mc -> mc.player.setXRot(-90));
		int loaded = 0;
		for (int i = 0; i < 30 && loaded < 340; i++) {
			context.waitTicks(10);
			loaded = context.computeOnClient(mc -> mc.level.getChunkSource().getLoadedChunksCount());
		}
		context.runOnClient(mc -> mc.player.setXRot(pitch));
		context.waitTicks(25);
		context.takeScreenshot(name);
		System.out.println("[arena] " + name + ": " + loaded + " chunks, " + (System.nanoTime() - start) / 1_000_000 + " ms");
	}

	static void look(ServerPlayer player, ServerLevel level, BlockPos from, BlockPos to) {
		double dx = to.getX() - from.getX();
		double dy = to.getY() - from.getY();
		double dz = to.getZ() - from.getZ();
		float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		player.getAbilities().flying = true;
		player.onUpdateAbilities();
		player.teleportTo(level, from.getX() + 0.5, from.getY(), from.getZ() + 0.5, java.util.Set.of(), yaw, pitch, true);
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
