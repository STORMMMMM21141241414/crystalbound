package io.github.crystalbound.story;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Network;
import java.util.Collection;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Every text of the story appears on the screen, never in the chat. The client shows one after the other. */
public final class StoryText {
	public enum Kind {
		/** The name of a place, between two lines. */
		PLACE,
		/** The teleport. */
		CALL,
		/** Name and title of somebody without an introduction of its own. */
		NAME,
		/** What a boss says. */
		LINE,
		/** The narrator: smaller, on two lines if it is long, without a name. */
		NARRATOR,
		/** The big line stands alone for three seconds. */
		ENDING
	}

	/** {@code small} may be empty. */
	public record Payload(Kind kind, int color, Component big, Component small) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Crystalbound.id("story_text"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT.map(i -> Kind.values()[Math.floorMod(i, Kind.values().length)], Kind::ordinal), Payload::kind,
				ByteBufCodecs.INT, Payload::color, ComponentSerialization.TRUSTED_STREAM_CODEC, Payload::big, ComponentSerialization.TRUSTED_STREAM_CODEC, Payload::small, Payload::new);

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	/** Forgets what is still waiting to be shown. */
	public record Clear() implements CustomPacketPayload {
		public static final Type<Clear> TYPE = new Type<>(Crystalbound.id("story_clear"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Clear> CODEC = StreamCodec.unit(new Clear());

		@Override
		public Type<Clear> type() {
			return TYPE;
		}
	}

	private StoryText() {
	}

	/** Ticks a text is shown. Three seconds for a short one, up to six for a long one. */
	public static int ticks(int letters) {
		return Math.clamp(60 + (letters - 20), 60, 120);
	}

	public static void show(Collection<ServerPlayer> players, Kind kind, int color, String key) {
		show(players, kind, color, Component.translatable(key), Component.empty());
	}

	public static void show(Collection<ServerPlayer> players, Kind kind, int color, Component big, Component small) {
		players.forEach(player -> Network.send(player, new Payload(kind, color, big, small)));
	}

	public static void show(ServerPlayer player, Kind kind, int color, String key) {
		show(List.of(player), kind, color, key);
	}
}
