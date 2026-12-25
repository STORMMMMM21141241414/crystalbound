package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.worldgen.ArenaStructure;
import io.github.crystalbound.worldgen.RareBiome;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Every piece of a structure can be read again as what it was, and arenas outlive a restart, also those lost by an older version. */
public class PieceSaveTest implements FabricClientGameTest {
	private static final List<BlockPos> ALTARS = new ArrayList<>();
	private static final List<String> SAVED = new ArrayList<>();

	/** Everything that is saved with a world, a chunk, a creature or a player. */
	private static final List<String> ATTACHED = List.of("accessories", "alphas_seen", "arena", "arenas", "backpack", "baited", "bank", "bookmark", "bookmark_ready", "boss_luck", "boss_wins", "camps", "campsite", "cities", "city_dead", "city_villages", "cloaked", "clock_day", "contracts", "crimes", "cured", "danger", "enemy", "fighter", "focus", "golden_cloak", "graves", "grounded", "guard", "guild_ledger", "guild_standing", "hamlet_notes", "hamlets", "heavy_arrow", "herald_scenes", "known_hamlets", "last_tide", "last_town", "level_map", "locked_slots", "lost_screen", "master_hunter", "masters", "netted", "operator_packs", "other_skills", "places", "posture", "prayed", "progress", "quests", "quiet_halls", "quirk", "quirk_calls", "rank_test", "rumors", "second_set", "sharp", "shot_from", "sliding", "story", "story_world", "team", "temple", "trial_times", "upside", "upside_until", "village_sale", "wanted_alpha", "warding_lanterns", "waypoints", "winds");

	@Override
	public void runTest(ClientGameTestContext context) {
		// Before the first world: what is not known by now is dropped when the world is opened.
		List<String> late = ATTACHED.stream().filter(id -> net.fabricmc.fabric.impl.attachment.AttachmentRegistryImpl.get(Crystalbound.id(id)) == null).toList();
		System.out.println("[pieces] attachments not known at the start: " + late);
		check(late.isEmpty() || System.getenv("LATE") != null, "all attachments are known before a world is opened");
		PlayTest.awake(context);
		String land = System.getenv("LAND");
		if (land != null) {
			untouched(context, land.split(","));
			return;
		}
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("7")).create()) {
			game.getServer().runOnServer(PieceSaveTest::everyPiece);
			game.getServer().runOnServer(s -> {
				arena(s, "echo_canyon", false);
				arena(s, "mist_marsh", true);
			});
			// As 1.0.4 left them: nothing at all, a half, and nothing but the house of a player.
			game.getServer().runOnServer(s -> neverBuilt(s, "crystal_forest", 0, true));
			game.getServer().runOnServer(s -> neverBuilt(s, "glacier_crown", 1, false));
			game.getServer().runOnServer(s -> {
				neverBuilt(s, "titan_boneyard", 0, false);
				house = s.overworld().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, ALTARS.get(4).offset(20, 0, 20));
				s.overworld().setBlockAndUpdate(house, net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
			});
			save = game.getWorldSave();
		}
		try (TestSingleplayerContext game = save.open()) {
			game.getServer().runOnServer(s -> {
				look(s, 0, "echo_canyon", "an arena is still there after a restart");
				look(s, 1, "mist_marsh", "an arena lost by an older version is back");
			});
		}
		try (TestSingleplayerContext game = save.open()) {
			game.getServer().runOnServer(s -> look(s, 1, "mist_marsh", "and stays there"));
			for (int i = 2; i < 5; i++) {
				int index = i;
				long begin = System.currentTimeMillis();
				game.getServer().runOnServer(s -> s.overworld().getChunk(ALTARS.get(index)));
				context.waitTicks(3);
				for (int t = 0; t < 400 && game.getServer().computeOnServer(s -> io.github.crystalbound.worldgen.LostArenas.busy()); t++) {
					context.waitTicks(10);
				}
				System.out.println("[pieces] arena " + i + " was looked at for " + (System.currentTimeMillis() - begin) + " ms");
			}
			game.getServer().runOnServer(s -> {
				look(s, 2, "crystal_forest", "an arena that was never built is there");
				altar(s, 2, RareBiome.CRYSTAL_FOREST);
				look(s, 3, "glacier_crown", "an arena of which half was built is there");
				altar(s, 3, RareBiome.GLACIER_CROWN);
				ServerLevel level = s.overworld();
				var key = key("titan_boneyard");
				check(!level.structureManager().getStructureWithPieceAt(ALTARS.get(4), structure -> structure.is(key)).isValid(), "where somebody has built the arena is forgotten");
				check(level.getBlockState(house).is(net.minecraft.world.level.block.Blocks.OAK_PLANKS) && !level.getBlockState(ALTARS.get(4)).is(RareBiome.TITAN_BONEYARD.arena.trim()), "and the house still stands");
			});
			game.getServer().runCommand("gamemode spectator @a");
			game.getServer().runCommand("time set noon");
			game.getServer().runCommand("weather clear");
			context.runOnClient(mc -> mc.options.hideGui = true);
			for (int i = 2; i < 4; i++) {
				BlockPos altar = ALTARS.get(i);
				game.getServer().runCommand("tp @a " + (altar.getX() + 0.5) + " " + (altar.getY() + 95) + " " + (altar.getZ() - 105) + " 0 42");
				context.waitTicks(120);
				game.getClientLevel().waitForChunksRender();
				context.takeScreenshot("rebuilt_" + i);
			}
		}
		try (TestSingleplayerContext game = save.open()) {
			game.getServer().runOnServer(s -> {
				look(s, 2, "crystal_forest", "it is saved");
				altar(s, 2, RareBiome.CRYSTAL_FOREST);
				check(!s.overworld().structureManager().getStructureWithPieceAt(ALTARS.get(4), structure -> structure.is(key("titan_boneyard"))).isValid(), "and what is forgotten stays so");
			});
			context.waitTicks(5);
			check(!game.getServer().computeOnServer(s -> io.github.crystalbound.worldgen.LostArenas.busy()), "nothing is looked at again");
		}
	}

	private static ResourceKey<Structure> key(String biome) {
		return ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(biome + "_arena"));
	}

	private static String text(ServerLevel level, StructureStart start) {
		return start.createTag(StructurePieceSerializationContext.fromLevel(level), start.getChunkPos()).toString();
	}

	private static void arena(MinecraftServer server, String biome, boolean lose) {
		ServerLevel level = server.overworld();
		var arena = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key(biome));
		BlockPos found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(arena), BlockPos.ZERO, 100, false).getFirst();
		var chunk = level.getChunk(found);
		StructureStart start = chunk.getStartForStructure(arena.value());
		check(start != null && start.isValid(), biome + " has its arena");
		ALTARS.add(start.getPieces().getFirst().getLocatorPosition());
		SAVED.add(text(level, start));
		if (lose) {
			// What 1.0.4 leaves on the disk.
			chunk.setStartForStructure(arena.value(), StructureStart.INVALID_START);
		}
	}

	private static BlockPos house;

	private static void altar(MinecraftServer server, int index, RareBiome biome) {
		check(server.overworld().getBlockState(ALTARS.get(index)).is(biome.arena.trim()), "with its altar: " + biome.id());
	}

	/** Makes the land of an arena while the arena is lost. Of {@code parts} = 1 the western part is made before. */
	private static void neverBuilt(MinecraftServer server, String biome, int parts, boolean broughtBack) {
		ServerLevel level = server.overworld();
		var arena = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key(biome));
		BlockPos found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(arena), BlockPos.ZERO, 100, false).getFirst();
		ChunkPos home = new ChunkPos(found.getX() >> 4, found.getZ() >> 4);
		var chunk = level.getChunk(home.x(), home.z(), ChunkStatus.STRUCTURE_STARTS, true);
		StructureStart start = chunk.getStartForStructure(arena.value());
		ALTARS.add(start.getPieces().getFirst().getLocatorPosition());
		SAVED.add(text(level, start));
		for (int x = -7; parts > 0 && x <= -3; x++) {
			for (int z = -7; z <= 7; z++) {
				level.getChunk(home.x() + x, home.z() + z);
			}
		}
		level.getChunk(home.x(), home.z(), ChunkStatus.STRUCTURE_STARTS, true).setStartForStructure(arena.value(), StructureStart.INVALID_START);
		// With 2 parts somebody turned back before the middle of the arena was finished.
		for (int x = -7; x <= (parts == 2 ? -1 : 7); x++) {
			for (int z = -7; z <= 7; z++) {
				level.getChunk(home.x() + x, home.z() + z);
			}
		}
		if (parts == 2) {
			var middle = level.getChunkSource().getChunk(home.x(), home.z(), ChunkStatus.STRUCTURE_STARTS, true);
			System.out.println("[pieces] the middle of " + biome + " is only at " + middle.getPersistedStatus());
			check(!middle.getPersistedStatus().isOrAfter(ChunkStatus.FULL), "the middle is not finished");
			return;
		}
		check(!level.getBlockState(ALTARS.getLast()).is(RareBiome.valueOf(biome.toUpperCase(java.util.Locale.ROOT)).arena.trim()), biome + " has no altar");
		if (broughtBack) {
			// What 1.0.5 made of it.
			level.getChunk(home.x(), home.z()).setStartForStructure(arena.value(), start);
		}
	}

	private static void look(MinecraftServer server, int index, String biome, String what) {
		ServerLevel level = server.overworld();
		BlockPos altar = ALTARS.get(index);
		level.getChunk(altar);
		StructureStart start = level.structureManager().getStructureWithPieceAt(altar, structure -> structure.is(key(biome)));
		check(start.isValid() && start.getPieces().getFirst().getLocatorPosition().equals(altar), what);
		check(text(level, start).replaceAll("references:\\d+", "").equals(SAVED.get(index).replaceAll("references:\\d+", "")), what + ", exactly as before");
	}

	/** Land where nobody ever was gets its arena back in each of these biomes. */
	private static void untouched(ClientGameTestContext context, String[] biomes) {
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("7")).create()) {
			for (String biome : biomes) {
				game.getServer().runOnServer(s -> neverBuilt(s, biome, Integer.parseInt(System.getenv().getOrDefault("HALF", "0")), false));
			}
			save = game.getWorldSave();
		}
		int built = 0;
		try (TestSingleplayerContext game = save.open()) {
			for (int i = 0; i < biomes.length; i++) {
				BlockPos altar = ALTARS.get(i);
				game.getServer().runOnServer(s -> s.overworld().getChunk(altar));
				context.waitTicks(3);
				for (int t = 0; t < 400 && game.getServer().computeOnServer(s -> io.github.crystalbound.worldgen.LostArenas.busy()); t++) {
					context.waitTicks(10);
				}
				RareBiome biome = RareBiome.valueOf(biomes[i].toUpperCase(java.util.Locale.ROOT));
				boolean there = game.getServer().computeOnServer(s -> s.overworld().getBlockState(altar).is(biome.arena.trim()));
				System.out.println("[pieces] " + biomes[i] + (there ? " was built" : " was NOT built"));
				built += there ? 1 : 0;
			}
			if (System.getenv("HALF") != null) {
				game.getServer().runCommand("gamemode spectator @a");
				game.getServer().runCommand("time set noon");
				context.runOnClient(mc -> {
					mc.options.hideGui = true;
					mc.options.renderDistance().set(16);
				});
				for (int i = 0; i < biomes.length; i++) {
					BlockPos altar = ALTARS.get(i);
					game.getServer().runCommand("tp @a " + (altar.getX() - 30.5) + " " + (altar.getY() + 110) + " " + (altar.getZ() - 110) + " 0 45");
					context.waitTicks(300);
					context.takeScreenshot("seam_" + biomes[i]);
				}
			}
		}
		check(built == biomes.length, "untouched land gets its arenas back");
	}

	/** Makes each structure of the mod somewhere, saves it and reads it again. */
	private static void everyPiece(MinecraftServer server) {
		Set<String> seen = new TreeSet<>();
		for (var key : server.overworld().registryAccess().lookupOrThrow(Registries.STRUCTURE).listElements().filter(s -> s.key().identifier().getNamespace().equals("crystalbound")).toList()) {
			String name = key.key().identifier().getPath();
			ServerLevel level = name.startsWith("nether_") ? server.getLevel(Level.NETHER) : server.overworld();
			var context = StructurePieceSerializationContext.fromLevel(level);
			var generator = level.getChunkSource().getGenerator();
			StructureStart start = StructureStart.INVALID_START;
			for (int i = 0; i < 400 && !start.isValid(); i++) {
				ChunkPos at = new ChunkPos(700 + i % 20 * 37, 700 + i / 20 * 41);
				if (name.equals("last_temple")) {
					// There is only the one.
					BlockPos place = LastTemple.place();
					at = new ChunkPos((place.getX() >> 4) - 10 + i % 20, (place.getZ() >> 4) - 10 + i / 20);
				}
				start = key.value().generate(key, level.dimension(), level.registryAccess(), generator, generator.getBiomeSource(), level.getChunkSource().randomState(), level.getStructureManager(),
						level.getSeed(), at, 0, level, biome -> true);
			}
			if (!start.isValid()) {
				System.out.println("[pieces] nowhere: " + name);
				continue;
			}
			StructureStart again = StructureStart.loadStaticStart(context, start.createTag(context, start.getChunkPos()), level.getSeed());
			List<String> before = start.getPieces().stream().map(piece -> piece.getClass().getName() + piece.getBoundingBox()).toList();
			List<String> after = again.getPieces().stream().map(piece -> piece.getClass().getName() + piece.getBoundingBox()).toList();
			check(before.equals(after) && text(level, start).equals(text(level, again)), name + " is read again as it was, " + before.size() + " pieces");
			start.getPieces().forEach(piece -> seen.add(BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType()).toString()));
			if (key.value() instanceof ArenaStructure) {
				check(start.getPieces().getFirst() instanceof io.github.crystalbound.worldgen.ArenaPiece, name + " is an arena of a rare biome");
			}
		}
		Set<String> all = new TreeSet<>();
		BuiltInRegistries.STRUCTURE_PIECE.keySet().stream().filter(id -> id.getNamespace().equals("crystalbound")).forEach(id -> all.add(id.toString()));
		check(seen.containsAll(all), "every kind of piece was tried: " + all + ", seen " + seen);
	}
}
