package io.github.crystalbound.boss;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** What the arenas of a world looked like before the fights. The damage stays until the next boss is called. */
public final class BattleScars extends SavedData {
	private record Entry(BlockPos pos, BlockState state) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
				BlockState.CODEC.fieldOf("state").forGetter(Entry::state)).apply(i, Entry::new));
	}

	private static final Codec<BattleScars> CODEC = Entry.CODEC.listOf().xmap(BattleScars::new,
			scars -> scars.before.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue())).toList());
	private static final SavedDataType<BattleScars> TYPE = new SavedDataType<>(Crystalbound.id("battle_scars"), BattleScars::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	/** What was there before players built something in an arena, see {@link PlacedBlocks}. */
	private static final SavedDataType<BattleScars> PLACED = new SavedDataType<>(Crystalbound.id("placed_blocks"), BattleScars::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	final Map<BlockPos, BlockState> before = new LinkedHashMap<>();

	private BattleScars() {
	}

	private BattleScars(List<Entry> entries) {
		entries.forEach(e -> before.put(e.pos, e.state));
	}

	static BattleScars of(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	static BattleScars placed(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(PLACED);
	}
}
