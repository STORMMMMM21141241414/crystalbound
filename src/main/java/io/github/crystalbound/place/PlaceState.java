package io.github.crystalbound.place;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;

/**
 * What has happened at a place.
 *
 * @param done    its task is solved and the last chest open
 * @param stage   how far the task is, counted by each kind in its own way
 * @param mobs    who has to fall, or who lives here
 * @param players who has got what every player gets only once
 */
public record PlaceState(boolean done, int stage, List<UUID> mobs, List<UUID> players) {
	public static final PlaceState NEW = new PlaceState(false, 0, List.of(), List.of());
	private static final Codec<PlaceState> ONE = RecordCodecBuilder.create(i -> i.group(Codec.BOOL.fieldOf("done").forGetter(PlaceState::done),
			Codec.INT.fieldOf("stage").forGetter(PlaceState::stage), UUIDUtil.CODEC.listOf().fieldOf("mobs").forGetter(PlaceState::mobs),
			UUIDUtil.CODEC.listOf().fieldOf("players").forGetter(PlaceState::players)).apply(i, PlaceState::new));
	/** On the Overworld, by {@link PlacePiece#key}. */
	static final AttachmentType<Map<String, PlaceState>> ALL = AttachmentRegistry.createPersistent(Crystalbound.id("places"), Codec.unboundedMap(Codec.STRING, ONE));

	static PlaceState of(ServerLevel level, String key) {
		return level.getAttachedOrElse(ALL, Map.of()).getOrDefault(key, NEW);
	}

	void save(ServerLevel level, String key) {
		Map<String, PlaceState> all = new HashMap<>(level.getAttachedOrElse(ALL, Map.of()));
		all.put(key, this);
		level.setAttached(ALL, all);
	}

	PlaceState solved() {
		return new PlaceState(true, stage, mobs, players);
	}

	PlaceState at(int now) {
		return new PlaceState(done, now, mobs, players);
	}

	PlaceState with(List<UUID> now) {
		return new PlaceState(done, stage, List.copyOf(now), players);
	}

	PlaceState without(UUID mob) {
		return with(mobs.stream().filter(id -> !id.equals(mob)).toList());
	}

	PlaceState got(UUID player) {
		List<UUID> now = new ArrayList<>(players);
		now.add(player);
		return new PlaceState(done, stage, mobs, List.copyOf(now));
	}
}
