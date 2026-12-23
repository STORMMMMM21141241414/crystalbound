package io.github.crystalbound.story.last;

import io.github.crystalbound.Crystalbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Asks whether the cycle shall begin again, or tells how many have agreed so far. With 0 needed the question is over. */
public record HeartPayload(int agreed, int needed) implements CustomPacketPayload {
	public static final Type<HeartPayload> TYPE = new Type<>(Crystalbound.id("story_heart"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HeartPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, HeartPayload::agreed, ByteBufCodecs.VAR_INT, HeartPayload::needed, HeartPayload::new);

	@Override
	public Type<HeartPayload> type() {
		return TYPE;
	}
}
