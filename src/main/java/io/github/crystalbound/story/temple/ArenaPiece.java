package io.github.crystalbound.story.temple;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Chamber;
import io.github.crystalbound.story.arena.Land;
import io.github.crystalbound.story.arena.StoryArena;
import io.github.crystalbound.worldgen.WorldGen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** The arena of a temple: a great hall of the temple with the land of the boss in it. */
public final class ArenaPiece extends StructurePiece {
	private final ArenaSite arena;
	/** Of the temple, whose door the stairs begin at. */
	private final Rotation turn;

	/** Also for tests, an arena alone at any place. */
	public ArenaPiece(ArenaSite arena, Rotation turn) {
		super(WorldGen.STORY_ARENA_PIECE, 0, box(arena));
		this.arena = arena;
		this.turn = turn;
	}

	public ArenaPiece(StructurePieceSerializationContext context, CompoundTag tag) {
		this(tag.read("Arena", ArenaSite.CODEC).orElseThrow(), Rotation.values()[tag.getIntOr("Turn", 0) & 3]);
	}

	private static BoundingBox box(ArenaSite arena) {
		BlockPos center = arena.center();
		return new BoundingBox(center.getX() - Chamber.REACH, center.getY() - arena.depth() - 6, center.getZ() - Chamber.REACH,
				center.getX() + Chamber.REACH, top(arena), center.getZ() + (arena.cave() ? ArenaSite.PASSAGE : Chamber.REACH));
	}

	/** Above it the stairs belong to the temple. */
	static int top(ArenaSite arena) {
		return arena.center().getY() + Chamber.UP + 5;
	}

	public ArenaSite arena() {
		return arena;
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.store("Arena", ArenaSite.CODEC, arena);
		tag.putInt("Turn", turn.ordinal());
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
		BlockPos center = arena.center();
		TempleHall hall = new TempleHall(level, chunkBox, arena);
		hall.build();
		StoryArena.of(arena.boss()).build(new Land(level, chunkBox, center));
		hall.floor();
		TempleWay.build(level, chunkBox, TemplePalette.of(arena.boss()), arena, turn, Integer.MIN_VALUE, top(arena));
		// From now on nothing that grows or lies in the ground gets in.
		level.getChunk(chunk.x(), chunk.z()).setAttached(ModAttachments.ARENA, arena);
	}
}
