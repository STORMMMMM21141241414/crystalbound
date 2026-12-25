package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.MobScaling;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModData;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.PlaceLevel;
import io.github.crystalbound.core.WorldLevel;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.worldgen.BiomeLevels;
import io.github.crystalbound.worldgen.RareBiome;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Five new worlds with different seeds follow the level map. SEEDS=0/5 plays only the first of them. */
public class LevelMapTest implements FabricClientGameTest {
	private static final String[] SEEDS = {"1", "2026", "crystal", "-77", "8675309"};

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String[] part = System.getenv().getOrDefault("SEEDS", "0/1").split("/");
		for (int i = Integer.parseInt(part[0]); i < SEEDS.length; i += Integer.parseInt(part[1])) {
			String seed = SEEDS[i];
			try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
				game.getServer().runCommand("gamemode creative @a");
				game.getServer().runCommand("time set 5000");
				game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
				context.runOnClient(mc -> {
					mc.options.renderDistance().set(10);
					mc.options.broadcastOptions();
					mc.options.hideGui = true;
				});
				game.getServer().runOnServer(LevelMapTest::start);
				marsh(context, game, seed);
				for (int distance : new int[] {3000, 7000, 11_000}) {
					double angle = i * 1.3 + distance;
					place(context, game, (int) (Math.cos(angle) * distance), (int) (Math.sin(angle) * distance), seed + "_" + distance);
				}
				game.getServer().runOnServer(LevelMapTest::village);
				if (i == 0) {
					otherDimension(context, game, Level.NETHER, 35, 44);
					otherDimension(context, game, Level.END, 45, 50);
				}
			}
		}
	}

	private static void start(MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos spawn = player(server).blockPosition();
		check(PlaceLevel.of(level).surface(0, 0) <= 3, "the origin is easy");
		double limit = 3.5 + 47 * Math.hypot(spawn.getX(), spawn.getZ()) / 10_000;
		check(PlaceLevel.at(level, spawn) <= limit, "the start at " + spawn.toShortString() + " has level " + PlaceLevel.at(level, spawn));
		Set<String> easy = new TreeSet<>();
		for (int x = -1000; x <= 1000; x += 100) {
			for (int z = -1000; z <= 1000; z += 100) {
				String id = biome(level, x, z);
				easy.add(id);
				var entry = BiomeLevels.current().entry(id);
				double most = 3.5 + 47 * Math.hypot(x, z) / 10_000;
				check(entry == null || entry.min() <= most + 0.5, id + " is too hard for " + x + " " + z + ", at most level " + most + " is there");
			}
		}
		System.out.println("[crystalbound-test] around the origin: " + easy);
		Set<String> all = new TreeSet<>();
		for (int x = -12_000; x <= 12_000; x += 400) {
			for (int z = -12_000; z <= 12_000; z += 400) {
				String id = biome(level, x, z);
				BiomeLevels.Entry entry = BiomeLevels.current().entry(id);
				if (entry != null && !entry.fits(PlaceLevel.of(level).surface(x, z))) {
					throw new AssertionError(id + " at " + x + " " + z);
				}
				all.add(id);
			}
		}
		check(all.size() > 25, "all " + all.size() + " biomes fit the level of their place: " + all);
	}

	/** Out of the world generation, without the chunk. */
	private static String biome(ServerLevel level, int x, int z) {
		return level.getUncachedNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(300), QuartPos.fromBlock(z)).unwrapKey().orElseThrow().identifier().toString();
	}

	private static int locate(ServerLevel level, String what, Vec3 from) {
		try {
			return level.getServer().getCommands().getDispatcher().execute("locate " + what, level.getServer().createCommandSourceStack().withLevel(level).withPosition(from));
		} catch (CommandSyntaxException e) {
			throw new AssertionError(what, e);
		}
	}

	private static void marsh(ClientGameTestContext context, TestSingleplayerContext game, String seed) {
		BlockPos altar = game.getServer().computeOnServer(s -> {
			ServerLevel level = s.overworld();
			int distance = locate(level, "biome crystalbound:mist_marsh", Vec3.ZERO);
			check(distance < 1100, "/locate finds a Mist Marsh after " + distance + " blocks");
			check(locate(level, "biome #minecraft:is_ocean", Vec3.ZERO) >= 0 && locate(level, "biome minecraft:river", Vec3.ZERO) >= 0, "/locate finds seas and rivers");
			var arena = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id("mist_marsh_arena")));
			Pair<BlockPos, ?> found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(arena), BlockPos.ZERO, 100, false);
			BlockPos start = found.getFirst();
			ChunkAccess chunk = level.getChunk(start.getX() >> 4, start.getZ() >> 4);
			BlockPos center = chunk.getStartForStructure(arena.value()).getPieces().getFirst().getLocatorPosition();
			check(Math.hypot(center.getX(), center.getZ()) < 1500, "the first arena is near the origin: " + center.toShortString());
			check(level.getBlockState(center).is(RareBiome.MIST_MARSH.arena.trim()) && level.getBiome(center).is(RareBiome.MIST_MARSH.key), "its altar is in the marsh");
			int same = 0;
			for (int i = 0; i < 16; i++) {
				same += biome(level, center.getX() + (int) (Math.cos(i * Math.PI / 8) * 120), center.getZ() + (int) (Math.sin(i * Math.PI / 8) * 120)).endsWith("mist_marsh") ? 1 : 0;
			}
			check(same == 16, "the marsh surrounds the whole arena");
			check(Math.abs(PlaceLevel.at(level, center) - 5) <= 3, "the marsh has level " + PlaceLevel.at(level, center));
			// Creative flight, so that nobody falls down while the picture is taken.
			fly(player(s), level, center.offset(-65, 45, -65), -45, 30);
			return center;
		});
		check(altar != null, "marsh visited");
		BiomeTest.picture(context, "marsh_" + seed);
	}

	private static void place(ClientGameTestContext context, TestSingleplayerContext game, int x, int z, String name) {
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			int y = level.getChunk(x >> 4, z >> 4).getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15) + 1;
			fly(player(s), level, new BlockPos(x, y + 40, z), 45, 28);
		});
		BiomeTest.picture(context, "place_" + name);
		// On a busy machine the entities of a chunk come later than its blocks, and a zombie would not count as loaded.
		for (int i = 0; i < 400 && !game.getServer().computeOnServer(s -> s.overworld().areEntitiesLoaded(ChunkPos.pack(x >> 4, z >> 4))); i++) {
			context.waitTick();
		}
		context.waitTicks(5);
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			int expected = PlaceLevel.of(level).surface(x, z);
			ChunkAccess chunk = level.getChunk(x >> 4, z >> 4);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1;
			String id = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z)).unwrapKey().orElseThrow().identifier().toString();
			check(id.equals(biome(level, x, z)), "the chunk at " + x + " " + z + " is generated as " + id + ", level " + expected);
			boolean village = PlaceLevel.isVillage(level, new BlockPos(x, y, z));
			int here = village ? Math.min(10, expected) : expected;
			check(mobLevel(level, new BlockPos(x, y, z)) == here, "a zombie has the level of its place, " + here);
			int cave = Math.min(50, expected + 5);
			check(mobLevel(level, new BlockPos(x, -30, z)) == cave, "in a cave it has level " + cave);
			PalEntity pal = ModEntities.MOSSBUCK.create(level, EntitySpawnReason.NATURAL);
			pal.setPos(x + 0.5, y, z + 0.5);
			pal.finalizeSpawn(level, level.getCurrentDifficultyAt(pal.blockPosition()), EntitySpawnReason.NATURAL, null);
			check(Math.abs(pal.palLevel() - here) <= 2, "a companion has level " + pal.palLevel());
			// What a chunk from before this rule looks like.
			chunk.removeAttached(ModAttachments.LEVEL_MAP);
			int old = ModData.danger(level.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z)));
			check(PlaceLevel.at(level, new BlockPos(x, y, z)) == (village ? Math.min(10, old) : old), "an old chunk keeps the level of its biome, " + old);
			chunk.setAttached(ModAttachments.LEVEL_MAP, true);
		});
	}

	/** Lets a zombie appear. */
	private static int mobLevel(ServerLevel level, BlockPos pos) {
		Mob zombie = EntityType.ZOMBIE.create(level, EntitySpawnReason.NATURAL);
		zombie.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		level.addFreshEntity(zombie);
		int result = zombie.getAttachedOrElse(ModAttachments.DANGER, -1);
		check(Math.abs(zombie.getMaxHealth() - 20 * (1 + 0.04 * result)) < 0.01, "its health fits: " + zombie.getMaxHealth());
		zombie.discard();
		return result;
	}

	private static void village(MinecraftServer server) {
		ServerLevel level = server.overworld();
		int found = 0;
		int hard = 0;
		for (int i = 0; i < 8; i++) {
			BlockPos from = new BlockPos((int) (Math.cos(i * Math.PI / 4) * 9000), 64, (int) (Math.sin(i * Math.PI / 4) * 9000));
			BlockPos village = level.findNearestMapStructure(StructureTags.VILLAGE, from, 5, false);
			if (village == null) {
				continue;
			}
			found++;
			int around = PlaceLevel.of(level).surface(village.getX(), village.getZ());
			if (around > 10 && hard++ == 0) {
				level.getChunk(village.getX() >> 4, village.getZ() >> 4);
				BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, village);
				check(PlaceLevel.at(level, top) == 10, "the village at " + top.toShortString() + " has level 10 in the middle of level " + around);
				check(PlaceLevel.at(level, top.atY(-30)) == WorldLevel.cave(around), "but not the caves below");
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set 18000");
				level.updateSkyBrightness();
				check(MobScaling.dangerAt(level, top) == 10, "not even at night");
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set 5000");
				level.updateSkyBrightness();
			}
		}
		check(found >= 3 && hard >= 1, "villages near " + found + " of 8 places far away, " + hard + " of them on high levels");
	}

	private static void otherDimension(ClientGameTestContext context, TestSingleplayerContext game, ResourceKey<Level> dimension, int low, int high) {
		game.getServer().runOnServer(s -> fly(player(s), s.getLevel(dimension), new BlockPos(500, 70, 500), 0, 20));
		for (int i = 0; i < 60 && !game.getServer().computeOnServer(s -> s.getLevel(dimension).isPositionEntityTicking(new BlockPos(500, 70, 500))); i++) {
			context.waitTicks(20);
		}
		game.getServer().runOnServer(s -> {
			int level = mobLevel(s.getLevel(dimension), new BlockPos(500, 70, 500));
			check(level >= low && level <= high, dimension.identifier() + " has level " + level);
		});
	}

	private static void fly(ServerPlayer player, ServerLevel level, BlockPos pos, float yaw, float pitch) {
		player.getAbilities().flying = true;
		player.onUpdateAbilities();
		player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), yaw, pitch, true);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
