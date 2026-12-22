package io.github.crystalbound.worldgen;

import io.github.crystalbound.Crystalbound;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class WorldGen {
	public static final StructureType<ArenaStructure> ARENA =
			Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Crystalbound.id("arena"), () -> ArenaStructure.CODEC);
	public static final StructurePieceType ARENA_PIECE =
			Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Crystalbound.id("arena"), ArenaPiece::new);
	public static final LandmarkFeature LANDMARK =
			Registry.register(BuiltInRegistries.FEATURE, Crystalbound.id("landmark"), new LandmarkFeature());

	private WorldGen() {
	}

	/** Loads this class, which registers everything. */
	public static void register() {
	}
}
