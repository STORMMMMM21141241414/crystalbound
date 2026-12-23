package io.github.crystalbound.story.last;

import io.github.crystalbound.Crystalbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** “His” eyes in the sky of the End. {@code open}: the share of them that is open, with 0 all close at the same moment. {@code stare}: all look at the player and none blinks. */
public record EyesPayload(float open, boolean stare) implements CustomPacketPayload {
	public static final Type<EyesPayload> TYPE = new Type<>(Crystalbound.id("story_eyes"));
	public static final StreamCodec<RegistryFriendlyByteBuf, EyesPayload> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, EyesPayload::open, ByteBufCodecs.BOOL, EyesPayload::stare, EyesPayload::new);

	@Override
	public Type<EyesPayload> type() {
		return TYPE;
	}
}
