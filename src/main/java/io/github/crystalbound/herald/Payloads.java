package io.github.crystalbound.herald;

import io.github.crystalbound.Crystalbound;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What the server tells everybody about the last fight. */
public final class Payloads {
	private Payloads() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Scene.TYPE, Scene.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Debris.TYPE, Debris.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Hush.TYPE, Hush.CODEC);
	}

	/** The camera leaves the player. {@code scene}: 0 when it comes back, or the number of the phase that begins. */
	public record Scene(int scene, int ticks, Vec3 middle, boolean known) implements CustomPacketPayload {
		public static final Type<Scene> TYPE = new Type<>(Crystalbound.id("herald_scene"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Scene> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Scene::scene, ByteBufCodecs.VAR_INT, Scene::ticks, Vec3.STREAM_CODEC, Scene::middle,
				ByteBufCodecs.BOOL, Scene::known, Scene::new);

		@Override
		public Type<Scene> type() {
			return TYPE;
		}
	}

	/** Pieces of blocks that fly. They are only something to look at. {@code way}: 0 away from the middle, 1 slowly up, 2 towards the point {@code to}. */
	public record Debris(Vec3 at, Vec3 to, float wide, float force, int count, int way, List<BlockState> blocks) implements CustomPacketPayload {
		public static final Type<Debris> TYPE = new Type<>(Crystalbound.id("herald_debris"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Debris> CODEC = StreamCodec.composite(Vec3.STREAM_CODEC, Debris::at, Vec3.STREAM_CODEC, Debris::to, ByteBufCodecs.FLOAT, Debris::wide,
				ByteBufCodecs.FLOAT, Debris::force, ByteBufCodecs.VAR_INT, Debris::count, ByteBufCodecs.VAR_INT, Debris::way,
				ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY).apply(ByteBufCodecs.list()), Debris::blocks, Debris::new);

		@Override
		public Type<Debris> type() {
			return TYPE;
		}
	}

	/** What the music does. */
	public record Hush(int music) implements CustomPacketPayload {
		/** Nothing at all can be heard for two seconds. */
		public static final int SILENCE = 1;
		/** It comes back twice as loud. */
		public static final int LOUD = 2;
		/** It ends. */
		public static final int END = 3;
		public static final Type<Hush> TYPE = new Type<>(Crystalbound.id("herald_hush"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Hush> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Hush::music, Hush::new);

		@Override
		public Type<Hush> type() {
			return TYPE;
		}
	}
}
