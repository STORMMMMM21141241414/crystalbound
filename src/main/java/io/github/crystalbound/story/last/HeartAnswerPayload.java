package io.github.crystalbound.story.last;

import io.github.crystalbound.Crystalbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The answer of a player to {@link HeartPayload}. Whoever has agreed can still change their mind. */
public record HeartAnswerPayload(boolean yes) implements CustomPacketPayload {
	public static final Type<HeartAnswerPayload> TYPE = new Type<>(Crystalbound.id("story_heart_answer"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HeartAnswerPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, HeartAnswerPayload::yes, HeartAnswerPayload::new);

	@Override
	public Type<HeartAnswerPayload> type() {
		return TYPE;
	}
}
