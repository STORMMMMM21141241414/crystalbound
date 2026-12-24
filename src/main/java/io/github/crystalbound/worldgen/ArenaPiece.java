package io.github.crystalbound.worldgen;

import io.github.crystalbound.worldgen.arena.ArenaSite;
import io.github.crystalbound.worldgen.arena.Exterior;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Builds an arena from formulas, so every chunk can place its own part. The fighting ground is the same everywhere; what lies outside the
 * moat is up to the {@link Exterior} of the biome.
 */
public final class ArenaPiece extends StructurePiece {
	/** Radius of the open fighting ground. */
	public static final double GROUND = Exterior.GROUND;

	private final ArenaSite site;
	private final Exterior exterior;

	public ArenaPiece(ArenaSite site) {
		super(WorldGen.ARENA_PIECE, 0, Exterior.box(site));
		this.site = site;
		exterior = site.biome().arena.exterior().apply(site);
	}

	public ArenaPiece(StructurePieceSerializationContext context, CompoundTag tag) {
		this(new ArenaSite(RareBiome.valueOf(tag.getStringOr("Arena", "ASH_BASIN")), tag.getIntOr("X", 0), tag.getIntOr("Floor", 0), tag.getIntOr("Z", 0),
				tag.getIntArray("Rim").orElse(new int[0])));
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putString("Arena", site.biome().name());
		tag.putInt("X", site.x());
		tag.putInt("Floor", site.floor());
		tag.putInt("Z", site.z());
		tag.putIntArray("Rim", site.rim());
	}

	/** The altar in the middle, where a boss can be summoned. */
	@Override
	public BlockPos getLocatorPosition() {
		return new BlockPos(site.x(), site.floor() + 4, site.z());
	}

	/** Whether the altar stands. A chunk without it has no part of the arena. */
	boolean hasAltar(ChunkAccess chunk) {
		return chunk.getBlockState(getLocatorPosition()).is(site.biome().arena.trim());
	}

	/** What the arena has in a chunk that is already finished. */
	Map<BlockPos, BlockState> plan(ServerLevel level, LevelChunk chunk) {
		ChunkPos pos = chunk.getPos();
		return exterior.plan(level, new BoundingBox(pos.getMinBlockX(), level.getMinY(), pos.getMinBlockZ(), pos.getMaxBlockX(), level.getMaxY(), pos.getMaxBlockZ()));
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
			BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
		exterior.build(level, chunkBox);
	}
}
