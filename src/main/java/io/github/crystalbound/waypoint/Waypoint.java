package io.github.crystalbound.waypoint;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringUtil;

/** {@code marker}: whether the HUD shows the way to it. */
public record Waypoint(GlobalPos at, String name, WaypointColor color, boolean marker) {
	public static final int NAME = 24;
	static final Codec<Waypoint> CODEC = RecordCodecBuilder.create(i -> i.group(GlobalPos.CODEC.fieldOf("at").forGetter(Waypoint::at), Codec.STRING.fieldOf("name").forGetter(Waypoint::name),
			WaypointColor.CODEC.fieldOf("color").forGetter(Waypoint::color), Codec.BOOL.fieldOf("marker").forGetter(Waypoint::marker)).apply(i, Waypoint::new));
	static final StreamCodec<RegistryFriendlyByteBuf, Waypoint> STREAM_CODEC = StreamCodec.composite(GlobalPos.STREAM_CODEC, Waypoint::at, ByteBufCodecs.STRING_UTF8, Waypoint::name,
			ByteBufCodecs.VAR_INT.map(i -> WaypointColor.values()[Math.floorMod(i, WaypointColor.values().length)], WaypointColor::ordinal), Waypoint::color,
			ByteBufCodecs.BOOL, Waypoint::marker, Waypoint::new);

	/** What a player may have typed becomes a name of one line, or stays the old one if nothing is left. */
	static String name(String typed, String before) {
		String name = StringUtil.filterText(typed).strip();
		return name.isEmpty() ? before : name.length() > NAME ? name.substring(0, NAME).strip() : name;
	}
}
