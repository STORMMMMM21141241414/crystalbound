package io.github.crystalbound.story.last;

import io.github.crystalbound.Crystalbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The screen turns black, stays so until this many ticks have passed, and comes back. 0 ends it early. */
public record BlackoutPayload(int ticks) implements CustomPacketPayload {
	public static final Type<BlackoutPayload> TYPE = new Type<>(Crystalbound.id("story_blackout"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BlackoutPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, BlackoutPayload::ticks, BlackoutPayload::new);

	@Override
	public Type<BlackoutPayload> type() {
		return TYPE;
	}
}
