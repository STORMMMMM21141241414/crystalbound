package io.github.crystalbound;

import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class Network {
	public enum Action { TOGGLE, NEXT, SELECT, STORE, BUY, SPEND }

	/** A button or key press. The server checks everything itself. */
	public record ActionPayload(Action action, String argument) implements CustomPacketPayload {
		public static final Type<ActionPayload> TYPE = new Type<>(Crystalbound.id("action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT.map(i -> Action.values()[Math.floorMod(i, Action.values().length)], Action::ordinal), ActionPayload::action,
				ByteBufCodecs.stringUtf8(64), ActionPayload::argument, ActionPayload::new);

		@Override
		public Type<ActionPayload> type() {
			return TYPE;
		}
	}

	public record PackInfo(String id, String icon, int level, int cost) {
		static final StreamCodec<RegistryFriendlyByteBuf, PackInfo> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, PackInfo::id,
				ByteBufCodecs.STRING_UTF8, PackInfo::icon,
				ByteBufCodecs.VAR_INT, PackInfo::level, ByteBufCodecs.VAR_INT, PackInfo::cost, PackInfo::new);
	}

	public record PacksPayload(List<PackInfo> packs) implements CustomPacketPayload {
		public static final Type<PacksPayload> TYPE = new Type<>(Crystalbound.id("packs"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PacksPayload> CODEC =
				PackInfo.CODEC.apply(ByteBufCodecs.list()).map(PacksPayload::new, PacksPayload::packs);

		@Override
		public Type<PacksPayload> type() {
			return TYPE;
		}
	}

	public record DangerPayload(String biomeKey, int danger) implements CustomPacketPayload {
		public static final Type<DangerPayload> TYPE = new Type<>(Crystalbound.id("danger"));
		public static final StreamCodec<RegistryFriendlyByteBuf, DangerPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8, DangerPayload::biomeKey, ByteBufCodecs.VAR_INT, DangerPayload::danger, DangerPayload::new);

		@Override
		public Type<DangerPayload> type() {
			return TYPE;
		}
	}

	private Network() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(ActionPayload.TYPE, ActionPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PacksPayload.TYPE, PacksPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DangerPayload.TYPE, DangerPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) -> handle(context.player(), payload));
		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> sendPacks(player));
	}

	private static void handle(ServerPlayer player, ActionPayload payload) {
		switch (payload.action()) {
			case TOGGLE -> Teams.toggle(player);
			case NEXT -> Teams.selectNext(player);
			case SELECT -> Teams.select(player, slot(payload.argument()));
			case STORE -> Teams.store(player, slot(payload.argument()));
			case BUY -> Progression.buy(player, payload.argument());
			case SPEND -> Progression.spend(player, payload.argument());
		}
	}

	private static int slot(String text) {
		return text.length() == 1 && Character.isDigit(text.charAt(0)) ? text.charAt(0) - '0' : -1;
	}

	static void sendPacks(ServerPlayer player) {
		send(player, new PacksPayload(ModData.packs().stream().map(p -> new PackInfo(p.id(), p.icon(), p.level(), p.cost())).toList()));
	}

	static void send(ServerPlayer player, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}
}
