package io.github.crystalbound.story.last;

import io.github.crystalbound.Crystalbound;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * “His” eyes in the sky of the End. {@code count}: how many of them are open. {@code wide}: they are open as far as they can and never blink.
 * {@code blink}: all of them close for a moment, and nothing else changes. {@code hollow}: there is no island any more, so nothing hides those below.
 */
public record EyesPayload(int count, boolean wide, boolean blink, boolean hollow) implements CustomPacketPayload {
	public static final Type<EyesPayload> TYPE = new Type<>(Crystalbound.id("story_eyes"));
	public static final StreamCodec<RegistryFriendlyByteBuf, EyesPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, EyesPayload::count, ByteBufCodecs.BOOL, EyesPayload::wide,
			ByteBufCodecs.BOOL, EyesPayload::blink, ByteBufCodecs.BOOL, EyesPayload::hollow, EyesPayload::new);

	@Override
	public Type<EyesPayload> type() {
		return TYPE;
	}
}
