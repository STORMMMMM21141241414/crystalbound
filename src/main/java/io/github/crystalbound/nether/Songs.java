package io.github.crystalbound.nether;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AchromaFight;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The melodies of the White Conservatory. Chimes play them one tone after the other, with light, and somebody plays them back. */
public final class Songs {
	/** Between two tones that are played. */
	private static final int BEAT = 12;
	private static final int SHINE = 9;
	/** A melody that nobody goes on with is forgotten. */
	private static final int PATIENCE = 200;
	/** From a riddle to its chimes and bars. */
	private static final int ROOM = 7;

	private static final class Song {
		private final List<Integer> tones;
		private int played;
		private long touched;

		private Song(List<Integer> tones, long now) {
			this.tones = tones;
			touched = now;
		}
	}

	private record Note(ServerLevel level, BlockPos near, int tone, boolean stage, long tick) {
	}

	private static final Map<GlobalPos, Song> SONGS = new HashMap<>();
	private static final List<Note> NOTES = new ArrayList<>();

	private Songs() {
	}

	/** The melody of a hall or a riddle. Always the same for one place. */
	public static List<Integer> melody(BlockPos middle, int length) {
		RandomSource random = RandomSource.create(middle.asLong() * 31 + length);
		List<Integer> tones = new ArrayList<>();
		for (int i = 0; i < length; i++) {
			int next = random.nextInt(4);
			// Never the same twice, or nobody could see it.
			tones.add(!tones.isEmpty() && tones.getLast() == next ? (next + 1) % 4 : next);
		}
		return List.copyOf(tones);
	}

	/** All chimes with one tone light up and ring. */
	public static void ring(ServerLevel level, BlockPos near, int tone, boolean stage) {
		boolean heard = false;
		for (BlockPos pos : Halls.blocks(level, near, stage ? 24 : ROOM, state -> state.is(NetherPlaces.CHIME) && state.getValue(NetherBlocks.TONE) == tone && state.getValue(NetherBlocks.STAGE) == stage)) {
			level.setBlockAndUpdate(pos, level.getBlockState(pos).setValue(NetherBlocks.LIT, true));
			level.scheduleTick(pos, NetherPlaces.CHIME, SHINE);
			level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 0, tone / 4.0, 0, 0, 1);
			if (!heard) {
				heard = true;
				level.playSound(null, pos, ModSounds.QUARTZ_CHIME, SoundSource.BLOCKS, stage ? 3 : 1.2F, pitch(tone));
			}
		}
	}

	/** Four tones that always sound well together. */
	public static float pitch(int tone) {
		return new float[] {0.75F, 0.94F, 1.12F, 1.5F}[tone & 3];
	}

	/** Plays a melody, beginning after {@code delay} ticks. */
	public static void play(ServerLevel level, BlockPos middle, List<Integer> tones, boolean stage, int delay, int beat) {
		for (int i = 0; i < tones.size(); i++) {
			NOTES.add(new Note(level, middle, tones.get(i), stage, level.getGameTime() + delay + (long) i * beat));
		}
	}

	static void tick(ServerLevel level) {
		NOTES.removeIf(note -> {
			if (note.level != level || note.tick > level.getGameTime()) {
				return false;
			}
			ring(level, note.near, note.tone, note.stage);
			return true;
		});
	}

	static void clear() {
		SONGS.clear();
		NOTES.clear();
	}

	static void touched(ServerLevel level, BlockPos pos, BlockState state, Player player) {
		boolean stage = state.getValue(NetherBlocks.STAGE);
		int tone = state.getValue(NetherBlocks.TONE);
		if (!stage) {
			riddle(level, pos, tone);
			return;
		}
		BlockPos heart = Halls.heart(level, pos);
		if (heart == null || NOTES.stream().anyMatch(note -> note.level == level && note.near.closerThan(pos, 60))) {
			return;
		}
		Boss boss = Halls.boss(level, pos);
		if (boss != null) {
			if (!boss.waiting() && boss.fight() instanceof AchromaFight fight) {
				ring(level, heart, tone, true);
				fight.played(level, tone);
			}
			return;
		}
		if (!Halls.awake(level, heart, player)) {
			return;
		}
		if (repeat(level, heart, tone, 5, true)) {
			Halls.call(level, heart, BossKind.ACHROMA, player);
		}
	}

	private static void riddle(ServerLevel level, BlockPos pos, int tone) {
		// The room is found by its bars. Without any it has been solved.
		List<BlockPos> bars = Halls.blocks(level, pos, ROOM, state -> state.is(Blocks.IRON_BARS));
		ring(level, pos, tone, false);
		if (bars.isEmpty() || NOTES.stream().anyMatch(note -> note.level == level && note.near.closerThan(pos, ROOM * 2))) {
			return;
		}
		if (repeat(level, bars.getFirst(), tone, 4, false)) {
			bars.forEach(bar -> level.destroyBlock(bar, false));
			level.playSound(null, pos, ModSounds.CRYSTAL_STRIKE, SoundSource.BLOCKS, 1, 1.3F);
		}
	}

	/** One more tone of a melody. The first touch only lets it sound. Returns whether it is complete. */
	private static boolean repeat(ServerLevel level, BlockPos middle, int tone, int length, boolean stage) {
		GlobalPos key = GlobalPos.of(level.dimension(), middle);
		long now = level.getGameTime();
		Song song = SONGS.get(key);
		if (song == null || now - song.touched > PATIENCE) {
			song = new Song(melody(middle, length), now);
			SONGS.put(key, song);
			play(level, middle, song.tones, stage, 14, BEAT);
			song.touched = now + 14 + (long) length * BEAT;
			return false;
		}
		if (stage) {
			ring(level, middle, tone, true);
		}
		song.touched = now;
		if (song.tones.get(song.played) != tone) {
			// Wrong: it plays the melody once more.
			song.played = 0;
			level.playSound(null, middle, ModSounds.CRYSTAL_WARNING, SoundSource.BLOCKS, 1, 0.6F);
			play(level, middle, song.tones, stage, 24, BEAT);
			song.touched = now + 24 + (long) length * BEAT;
			return false;
		}
		if (++song.played < song.tones.size()) {
			return false;
		}
		SONGS.remove(key);
		return true;
	}
}
