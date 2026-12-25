package io.github.crystalbound.nether;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.story.StoryPlace;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** One of the eight structures of the Nether. */
public final class NetherStructure extends Structure implements StoryPlace.Titled {
	public static final MapCodec<NetherStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
			NetherKind.CODEC.fieldOf("kind").forGetter(s -> s.kind)).apply(i, NetherStructure::new));

	/** Lava fills everything below 32. */
	private static final int LOWEST = 34;
	/** Bedrock and what hangs from it. */
	private static final int ROOF = 6;
	private static final int[][] TRIES = {{0, 0}, {12, 0}, {-12, 0}, {0, 12}, {0, -12}};

	private final NetherKind kind;

	private NetherStructure(StructureSettings settings, NetherKind kind) {
		super(settings);
		this.kind = kind;
	}

	public NetherKind kind() {
		return kind;
	}

	@Override
	public String title() {
		return "structure.crystalbound.nether_" + kind.id();
	}

	@Override
	public int titleColor() {
		return 0xFF8A5C;
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		int x = context.chunkPos().getMiddleBlockX();
		int z = context.chunkPos().getMiddleBlockZ();
		int floor = floor(context, x, z);
		if (floor < 0 || !Incendium.allows(kind, context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(floor), QuartPos.fromBlock(z), context.randomState().sampler()),
				context.biomeSource())) {
			return Optional.empty();
		}
		BlockPos middle = new BlockPos(x, floor, z);
		Rotation turn = Rotation.getRandom(context.random());
		return Optional.of(new GenerationStub(middle, pieces -> pieces.addPiece(new NetherPiece(kind, middle, turn))));
	}

	/**
	 * The rule for the height, for a Nether of 128 blocks as well as for one of 192: between the sea of lava and the roof, on the ground of
	 * the highest cave near the middle, but always so deep that the whole building fits below the roof. A bridge hangs high in the cave.
	 */
	private int floor(GenerationContext context, int x, int z) {
		int lowest = Math.max(LOWEST, context.heightAccessor().getMinY() + LOWEST) + (kind == NetherKind.BRIDGE ? 12 : 0);
		int highest = context.heightAccessor().getMinY() + Math.min(context.chunkGenerator().getGenDepth(), context.heightAccessor().getHeight()) - ROOF - kind.up;
		if (highest < lowest) {
			return -1;
		}
		int best = lowest + (highest - lowest) / 3;
		int widest = 0;
		for (int[] at : TRIES) {
			NoiseColumn column = context.chunkGenerator().getBaseColumn(x + at[0], z + at[1], context.heightAccessor(), context.randomState());
			int free = 0;
			for (int y = highest + kind.up; y >= lowest - 1; y--) {
				if (column.getBlock(y).isAir()) {
					free++;
					continue;
				}
				if (free > widest && y <= highest) {
					widest = free;
					best = kind == NetherKind.BRIDGE ? y + Math.min(free / 2, 20) : y;
				}
				free = 0;
			}
			if (free > widest) {
				// Only lava below.
				widest = free;
				best = lowest + (kind == NetherKind.BRIDGE ? 6 : 0);
			}
		}
		return Math.clamp(best, lowest, highest);
	}

	@Override
	public StructureType<?> type() {
		return NetherPlaces.STRUCTURE;
	}
}
