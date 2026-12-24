package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.worldgen.ArenaStructure;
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
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Every piece of a structure can be read again as what it was, and arenas outlive a restart, also those lost by an older version. */
public class PieceSaveTest implements FabricClientGameTest {
	private static final List<BlockPos> ALTARS = new ArrayList<>();
	private static final List<String> SAVED = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		TestWorldSave save;
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("7")).create()) {
			game.getServer().runOnServer(PieceSaveTest::everyPiece);
			game.getServer().runOnServer(s -> {
				arena(s, "echo_canyon", false);
				arena(s, "mist_marsh", true);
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

	private static void look(MinecraftServer server, int index, String biome, String what) {
		ServerLevel level = server.overworld();
		BlockPos altar = ALTARS.get(index);
		level.getChunk(altar);
		StructureStart start = level.structureManager().getStructureWithPieceAt(altar, structure -> structure.is(key(biome)));
		check(start.isValid() && start.getPieces().getFirst().getLocatorPosition().equals(altar), what);
		check(text(level, start).replaceAll("references:\\d+", "").equals(SAVED.get(index).replaceAll("references:\\d+", "")), what + ", exactly as before");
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
