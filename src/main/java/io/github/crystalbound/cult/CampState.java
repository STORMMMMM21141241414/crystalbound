package io.github.crystalbound.cult;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.core.UUIDUtil;

/** {@code alive}: who is left of a camp. {@code cleared}: when the last one fell, or -1. */
public record CampState(List<UUID> alive, long cleared) {
	private static final Codec<CampState> ONE = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.listOf().fieldOf("alive").forGetter(CampState::alive),
			Codec.LONG.fieldOf("cleared").forGetter(CampState::cleared)).apply(i, CampState::new));
	/** All camps somebody has been to. */
	public static final Codec<Map<CampKey, CampState>> CODEC = Codec.mapPair(CampKey.CODEC.fieldOf("camp"), ONE.fieldOf("state")).codec().listOf().xmap(
			list -> new HashMap<>(list.stream().collect(Collectors.toMap(Pair::getFirst, Pair::getSecond))),
			map -> map.entrySet().stream().map(e -> Pair.of(e.getKey(), e.getValue())).toList());
}
