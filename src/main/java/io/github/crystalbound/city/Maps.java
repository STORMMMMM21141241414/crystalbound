package io.github.crystalbound.city;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Network;
import io.github.crystalbound.village.town.Hamlets;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Drawn maps with places on them: the map of the cities and the great map in the Hall of the Hunt. */
public final class Maps {
	public enum Sign {
		CITY, VILLAGE, ALPHA, YOU, RUMOR
	}

	public record Mark(Sign sign, int x, int z, int color, Component name) {
		private static final StreamCodec<RegistryFriendlyByteBuf, Mark> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT.map(i -> Sign.values()[Math.floorMod(i, 5)], Sign::ordinal), Mark::sign,
				ByteBufCodecs.INT, Mark::x, ByteBufCodecs.INT, Mark::z, ByteBufCodecs.INT, Mark::color, ComponentSerialization.STREAM_CODEC, Mark::name, Mark::new);
	}

	public record MapPayload(Component title, Component text, List<Mark> marks) implements CustomPacketPayload {
		public static final Type<MapPayload> TYPE = new Type<>(Crystalbound.id("drawn_map"));
		private static final StreamCodec<RegistryFriendlyByteBuf, MapPayload> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, MapPayload::title, ComponentSerialization.STREAM_CODEC, MapPayload::text,
				Mark.CODEC.apply(ByteBufCodecs.list()), MapPayload::marks, MapPayload::new);

		@Override
		public Type<MapPayload> type() {
			return TYPE;
		}
	}

	private Maps() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(MapPayload.TYPE, MapPayload.CODEC);
	}

	/** The three cities and the villages this player has seen. */
	public static void cities(ServerPlayer player) {
		show(player, "cities", List.of());
	}

	/** @param more marks beside the cities, the villages and the player */
	public static void show(ServerPlayer player, String name, List<Mark> more) {
		List<Mark> marks = new ArrayList<>();
		for (City city : City.values()) {
			CitySite site = Cities.site(city);
			if (site != null) {
				marks.add(new Mark(Sign.CITY, site.center().getX(), site.center().getZ(), city.color, Component.translatable("city.crystalbound." + city.id)));
			}
		}
		Hamlets.known(player).forEach(hamlet -> marks.add(new Mark(Sign.VILLAGE, hamlet.center().getX(), hamlet.center().getZ(), 0x8A6A3C, Component.literal(hamlet.name()))));
		marks.addAll(io.github.crystalbound.village.town.Rumors.marks(player));
		marks.addAll(more);
		if (player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD) {
			BlockPos here = player.blockPosition();
			marks.add(new Mark(Sign.YOU, here.getX(), here.getZ(), 0xD04030, Component.translatable("screen.crystalbound.map.you")));
		}
		Network.send(player, new MapPayload(Component.translatable("screen.crystalbound.map." + name), Component.translatable("screen.crystalbound.map." + name + ".text"), marks));
	}
}
