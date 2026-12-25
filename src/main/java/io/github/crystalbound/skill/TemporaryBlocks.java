package io.github.crystalbound.skill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import java.util.ArrayList;
import java.util.List;
import io.github.crystalbound.gear.RealmEffectsC;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/** Craters and walls of ice that vanish again, also when the world was closed in between. */
public final class TemporaryBlocks extends SavedData {
	/** {@code now} is what was put there. If a player has changed it since, it stays. */
	private record Entry(BlockPos pos, BlockState before, BlockState now, long until) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
				BlockState.CODEC.fieldOf("before").forGetter(Entry::before), BlockState.CODEC.fieldOf("now").forGetter(Entry::now),
				Codec.LONG.fieldOf("until").forGetter(Entry::until)).apply(i, Entry::new));
	}

	private static final Codec<TemporaryBlocks> CODEC = Entry.CODEC.listOf().xmap(TemporaryBlocks::new, blocks -> List.copyOf(blocks.entries));
	private static final SavedDataType<TemporaryBlocks> TYPE =
			new SavedDataType<>(Crystalbound.id("temporary_blocks"), TemporaryBlocks::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
	private static final int CRATER_TICKS = 900;
	private static final int WALL_TICKS = 200;
	/** Neither neighbours nor drops. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

	private final List<Entry> entries;

	private TemporaryBlocks() {
		this(List.of());
	}

	private TemporaryBlocks(List<Entry> entries) {
		this.entries = new ArrayList<>(entries);
	}

	private static TemporaryBlocks of(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % 5 == 0) {
				of(level).restore(level);
			}
		});
	}

	private void restore(ServerLevel level) {
		if (entries.isEmpty()) {
			return;
		}
		List<Entry> due = entries.stream().filter(e -> level.getGameTime() >= e.until && level.isLoaded(e.pos)).toList();
		for (Entry entry : due) {
			if (level.getBlockState(entry.pos) == entry.now) {
				level.setBlock(entry.pos, entry.before, QUIET);
			}
		}
		if (!due.isEmpty()) {
			entries.removeAll(due);
			setDirty();
		}
	}

	private static void put(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState now, int ticks) {
		TemporaryBlocks blocks = of(level);
		BlockState before = level.getBlockState(pos);
		if (before == now || before.hasBlockEntity() || before.getDestroySpeed(level, pos) < 0 || !level.mayInteract(player, pos)
				|| blocks.entries.stream().anyMatch(e -> e.pos.equals(pos))) {
			return;
		}
		blocks.entries.add(new Entry(pos.immutable(), before, now, level.getGameTime() + ticks));
		blocks.setDirty();
		level.setBlock(pos, now, QUIET);
	}

	static void crater(ServerPlayer player, Vec3 at) {
		ServerLevel level = player.level();
		BlockPos middle = BlockPos.containing(at.x, at.y - 0.1, at.z);
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-3, -2, -3), middle.offset(3, 3, 3))) {
			double r = Math.sqrt(middle.distSqr(pos)) + (pos.hashCode() & 3) * 0.15;
			if (r < 3 && level.getFluidState(pos).isEmpty()) {
				put(level, player, pos, Blocks.AIR.defaultBlockState(), CRATER_TICKS);
			} else if (r < 3.9 && pos.getY() < middle.getY() + 1 && level.getBlockState(pos).isCollisionShapeFullBlock(level, pos)) {
				put(level, player, pos, ((pos.hashCode() & 7) == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE).defaultBlockState(), CRATER_TICKS);
			}
		}
	}

	/** An arc of ice in front of the player. */
	static void wall(ServerPlayer player, Vec3 way) {
		ServerLevel level = player.level();
		double yaw = Math.atan2(way.z, way.x);
		for (double a = -0.9; a <= 0.9; a += 0.1) {
			BlockPos foot = BlockPos.containing(player.getX() + Math.cos(yaw + a) * 3.4, player.getY() + 0.1, player.getZ() + Math.sin(yaw + a) * 3.4);
			for (int down = 0; down < 3 && level.getBlockState(foot.below()).canBeReplaced(); down++) {
				foot = foot.below();
			}
			int height = Math.abs(a) < 0.5 ? 4 : 3;
			for (int i = 0; i < height; i++) {
				if (level.getBlockState(foot.above(i)).canBeReplaced() && level.getFluidState(foot.above(i)).isEmpty()) {
					put(level, player, foot.above(i), Blocks.PACKED_ICE.defaultBlockState(), RealmEffectsC.ice(player, WALL_TICKS));
				}
			}
		}
	}
}
