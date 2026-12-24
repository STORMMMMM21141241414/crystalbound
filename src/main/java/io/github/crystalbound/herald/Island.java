package io.github.crystalbound.herald;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.Strategy;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/**
 * The main island of the End during the last fight. Everything within {@link #RADIUS} blocks is remembered before the first stone breaks and put
 * back afterwards, also when the world was closed in between. All changes go through a queue, so that no tick has too many of them.
 */
public final class Island extends SavedData {
	/** Nothing breaks further away from the middle than this. */
	public static final int RADIUS = 60;
	/** Blocks that change in one tick at most, and as long as there is not too much to do. */
	public static final int MOST = 2000;
	private static final int CALM = 700;
	/** Nobody falls deeper than to the first one. The pillars end below the second one. */
	private static final int LOW = 46;
	private static final int HIGH = 127;
	private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final Codec<PalettedContainer<BlockState>> BLOCKS = PalettedContainer.codecRW(BlockState.CODEC, Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY), AIR);

	private record Section(long pos, PalettedContainer<BlockState> blocks) {
		static final Codec<Section> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("pos").forGetter(Section::pos), BLOCKS.fieldOf("blocks").forGetter(Section::blocks)).apply(i, Section::new));
	}

	private static final Codec<Island> CODEC = RecordCodecBuilder.create(i -> i.group(Section.CODEC.listOf().optionalFieldOf("before", List.of()).forGetter(island -> island.broken ? island.before : List.of()),
			Codec.BOOL.optionalFieldOf("heart", false).forGetter(island -> island.heart)).apply(i, Island::new));
	private static final SavedDataType<Island> TYPE = new SavedDataType<>(Crystalbound.id("herald_island"), Island::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	private List<Section> before = List.of();
	/** Something is not as it was. */
	private boolean broken;
	/** He is beaten, and nobody has taken his Heart yet. */
	private boolean heart;
	private final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
	private final Map<Long, BlockState> puts = new HashMap<>();
	/** The layer that is taken away as a whole at the moment, and the last one of them, or 0. */
	private int layer;
	private int until;
	private int column;
	/** Number of the section that is put back next, or -1. */
	private int restoring = -1;
	private int cell;
	/** Most changes in one tick so far, for tests. */
	private int busiest;

	private Island() {
	}

	private Island(List<Section> before, boolean heart) {
		this.before = before;
		this.heart = heart;
		broken = !before.isEmpty();
	}

	public static Island of(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	public boolean whole() {
		return !broken;
	}

	public boolean restoring() {
		return restoring >= 0;
	}

	public boolean heartWaits() {
		return heart;
	}

	public void heartWaits(boolean waits) {
		heart = waits;
		setDirty();
	}

	public int busiest() {
		return busiest;
	}

	/** Remembers everything, right before a fight. */
	public void remember(ServerLevel level) {
		if (broken) {
			return;
		}
		List<Section> sections = new ArrayList<>();
		int most = SectionPos.blockToSectionCoord(RADIUS) + 1;
		for (int y = SectionPos.blockToSectionCoord(LOW); y <= SectionPos.blockToSectionCoord(HIGH); y++) {
			for (int x = -most; x < most; x++) {
				for (int z = -most; z < most; z++) {
					var section = level.getChunk(x, z).getSection(level.getSectionIndexFromSectionY(y));
					sections.add(new Section(SectionPos.asLong(x, y, z), section.getStates().copy()));
				}
			}
		}
		before = sections;
		forget();
	}

	private void forget() {
		queue.clear();
		puts.clear();
		layer = until = column = cell = busiest = 0;
		restoring = -1;
	}

	/** What stood here before the fight. */
	public BlockState was(BlockPos pos) {
		long at = SectionPos.asLong(pos);
		for (Section section : before) {
			if (section.pos == at) {
				return section.blocks.get(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
			}
		}
		return AIR;
	}

	public static boolean inside(double x, double z) {
		return Math.hypot(x, z) <= RADIUS;
	}

	public void dig(BlockPos pos) {
		put(pos, AIR);
	}

	/** Changes one block as soon as it is its turn. */
	public void put(BlockPos pos, BlockState state) {
		if (restoring < 0 && !before.isEmpty() && inside(pos.getX(), pos.getZ()) && pos.getY() >= LOW && pos.getY() <= HIGH) {
			long at = pos.asLong();
			if (puts.put(at, state) == null) {
				queue.enqueue(at);
			}
		}
	}

	/** Takes everything away from the lowest layer up to this height, and leaves what lies above as a thin shell. */
	public void hollow(int top) {
		if (restoring < 0 && !before.isEmpty()) {
			layer = Math.max(layer, LOW);
			until = Math.min(top, HIGH);
		}
	}

	/** Nothing is left. */
	public void shatter() {
		hollow(HIGH);
	}

	/** Puts everything back. */
	public void restore() {
		if (broken && restoring < 0) {
			forget();
			restoring = 0;
		}
	}

	/** Once in every tick. */
	public void tick(ServerLevel level) {
		if (restoring >= 0) {
			busiest = Math.max(busiest, restore(level));
			return;
		}
		int changed = 0;
		int now = queue.size() > MOST * 6 || layer > 0 ? MOST : CALM;
		while (changed < now && !queue.isEmpty()) {
			long at = queue.dequeueLong();
			changed += set(level, BlockPos.of(at), puts.remove(at));
		}
		changed = layers(level, changed);
		busiest = Math.max(busiest, changed);
		if (changed > 0 && !broken) {
			broken = true;
			setDirty();
		}
	}

	private int layers(ServerLevel level, int changed) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int wide = RADIUS * 2 + 1;
		int looked = 0;
		while (layer > 0 && layer <= until && changed < MOST && looked < 60_000) {
			int x = column / wide - RADIUS;
			int z = column % wide - RADIUS;
			looked++;
			if (inside(x, z)) {
				changed += set(level, pos.set(x, layer, z), AIR);
			}
			if (++column == wide * wide) {
				column = 0;
				layer++;
			}
		}
		return changed;
	}

	private static int set(ServerLevel level, BlockPos pos, BlockState state) {
		BlockState now = level.getBlockState(pos);
		if (now == state || now.hasBlockEntity() && !now.is(Blocks.END_PORTAL)) {
			// Whatever somebody keeps in a chest stays.
			return 0;
		}
		level.setBlock(pos, state, SILENT);
		return 1;
	}

	private int restore(ServerLevel level) {
		int changed = 0;
		int looked = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		while (restoring < before.size() && changed < MOST && looked < 200_000) {
			Section section = before.get(restoring);
			int x = SectionPos.sectionToBlockCoord(SectionPos.x(section.pos)) + (cell & 15);
			int z = SectionPos.sectionToBlockCoord(SectionPos.z(section.pos)) + (cell >> 4 & 15);
			int y = SectionPos.sectionToBlockCoord(SectionPos.y(section.pos)) + (cell >> 8);
			looked++;
			if (y >= LOW && inside(x, z)) {
				changed += set(level, pos.set(x, y, z), section.blocks.get(cell & 15, cell >> 8, cell >> 4 & 15));
			}
			if (++cell == 4096) {
				cell = 0;
				restoring++;
			}
		}
		if (restoring >= before.size()) {
			before = List.of();
			broken = false;
			restoring = -1;
			setDirty();
		}
		return changed;
	}

	/** Whether a place is solid ground of the island right now. */
	public static boolean ground(ServerLevel level, Vec3 spot) {
		BlockPos below = BlockPos.containing(spot.x, spot.y - 0.5, spot.z);
		return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
	}
}
