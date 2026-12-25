package io.github.crystalbound.client.map;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The chunks of one map the player has been to. The file is only ever written at its end, eight bytes for each chunk, so a
 * crash can cost no more than the last step.
 */
public final class WalkedChunks {
	private static final Logger LOGGER = LoggerFactory.getLogger("crystalbound");
	public static final String FILE = "crystalbound-walked.bin";

	/** A chunk by its place. */
	public record Spot(int x, int z) {
	}

	private final LongSet known = new LongOpenHashSet();
	private final @Nullable Path file;
	private int lastX;
	private int lastZ;
	private int lastRadius = -1;

	/** The chunks noted in a map's folder, or without a folder only for as long as the game runs. */
	public WalkedChunks(@Nullable Path folder) {
		file = folder == null ? null : folder.resolve(FILE);
		if (file == null || !Files.isRegularFile(file)) {
			return;
		}
		try {
			byte[] read = Files.readAllBytes(file);
			ByteBuffer bytes = ByteBuffer.wrap(read);
			while (bytes.remaining() >= Long.BYTES) {
				known.add(bytes.getLong());
			}
			if (bytes.hasRemaining()) {
				// The game ended in the middle of a write. What is added later must start on a whole number again.
				Files.write(file, java.util.Arrays.copyOf(read, bytes.position()));
			}
		} catch (IOException e) {
			LOGGER.warn("Cannot read {}", file, e);
		}
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	public boolean has(int x, int z) {
		return known.contains(key(x, z));
	}

	public int count() {
		return known.size();
	}

	/** The player stands in this chunk. Returns the chunks that are new. */
	public List<Spot> stand(int x, int z, int radius) {
		if (x == lastX && z == lastZ && radius == lastRadius) {
			return List.of();
		}
		lastX = x;
		lastZ = z;
		lastRadius = radius;
		List<Spot> fresh = new ArrayList<>();
		for (int cx = x - radius; cx <= x + radius; cx++) {
			for (int cz = z - radius; cz <= z + radius; cz++) {
				if (known.add(key(cx, cz))) {
					fresh.add(new Spot(cx, cz));
				}
			}
		}
		if (!fresh.isEmpty() && file != null) {
			ByteBuffer bytes = ByteBuffer.allocate(fresh.size() * Long.BYTES);
			fresh.forEach(spot -> bytes.putLong(key(spot.x(), spot.z())));
			try {
				Files.createDirectories(file.getParent());
				Files.write(file, bytes.array(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
			} catch (IOException e) {
				LOGGER.warn("Cannot write {}", file, e);
			}
		}
		return fresh;
	}
}
