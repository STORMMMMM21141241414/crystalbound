package io.github.crystalbound;

import io.github.crystalbound.combat.Heavy;
import io.github.crystalbound.pack.Backpacks;
import io.github.crystalbound.skill.Movement;
import io.github.crystalbound.skill.Skills;
import io.github.crystalbound.storage.Storage;
import io.github.crystalbound.village.Quests;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class Network {
	public enum Action { BUY, SPEND, CHARGE, HEAVY, CAST, LEARN, ASSIGN, USE, MOVE, CLAIM, BACKPACK, PAGES, STASH, SORT, LOCK, FIND }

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

	/** An ability was used and is not ready again before this many ticks. {@code forgotten}: it was not used, the player cannot remember it. */
	public record CooldownPayload(int skill, int ticks, boolean forgotten) implements CustomPacketPayload {
		public static final Type<CooldownPayload> TYPE = new Type<>(Crystalbound.id("cooldown"));
		public static final StreamCodec<RegistryFriendlyByteBuf, CooldownPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, CooldownPayload::skill, ByteBufCodecs.VAR_INT, CooldownPayload::ticks, ByteBufCodecs.BOOL, CooldownPayload::forgotten, CooldownPayload::new);

		@Override
		public Type<CooldownPayload> type() {
			return TYPE;
		}
	}

	/** Ground that a companion is about to hit: a circle, or with a length above 0 a line. */
	public record MarkPayload(Vec3 at, float yaw, float size, float length, int ticks, int element) implements CustomPacketPayload {
		/** Instead of an element: red, because no shield helps. */
		public static final int UNBLOCKABLE = 99;
		public static final Type<MarkPayload> TYPE = new Type<>(Crystalbound.id("mark"));
		public static final StreamCodec<RegistryFriendlyByteBuf, MarkPayload> CODEC = StreamCodec.composite(Vec3.STREAM_CODEC, MarkPayload::at,
				ByteBufCodecs.FLOAT, MarkPayload::yaw, ByteBufCodecs.FLOAT, MarkPayload::size, ByteBufCodecs.FLOAT, MarkPayload::length,
				ByteBufCodecs.VAR_INT, MarkPayload::ticks, ByteBufCodecs.VAR_INT, MarkPayload::element, MarkPayload::new);

		@Override
		public Type<MarkPayload> type() {
			return TYPE;
		}
	}

	/** A player looks at a quest board. */
	public record BoardPayload() implements CustomPacketPayload {
		public static final Type<BoardPayload> TYPE = new Type<>(Crystalbound.id("board"));
		public static final StreamCodec<RegistryFriendlyByteBuf, BoardPayload> CODEC = StreamCodec.unit(new BoardPayload());

		@Override
		public Type<BoardPayload> type() {
			return TYPE;
		}
	}

	private Network() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(ActionPayload.TYPE, ActionPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PacksPayload.TYPE, PacksPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(RecipePages.PagesPayload.TYPE, RecipePages.PagesPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DangerPayload.TYPE, DangerPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(CooldownPayload.TYPE, CooldownPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BoardPayload.TYPE, BoardPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(MarkPayload.TYPE, MarkPayload.CODEC);
		Storage.register();
		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) -> handle(context.player(), payload));
		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> sendPacks(player));
	}

	private static void handle(ServerPlayer player, ActionPayload payload) {
		switch (payload.action()) {
			case BUY -> Progression.buy(player, payload.argument());
			case SPEND -> Progression.spend(player, payload.argument());
			case CHARGE -> Heavy.charge(player);
			case HEAVY -> Heavy.release(player);
			case CAST -> Heavy.cast(player);
			case LEARN -> Skills.learn(player, payload.argument());
			case ASSIGN -> Skills.assign(player, payload.argument());
			case USE -> Skills.use(player, payload.argument());
			case MOVE -> Movement.handle(player, payload.argument());
			case CLAIM -> Quests.claim(player, payload.argument());
			case BACKPACK -> Backpacks.open(player);
			case PAGES -> RecipePages.send(player, payload.argument());
			case STASH -> Storage.stash(player);
			case SORT -> Storage.sort(player, payload.argument());
			case LOCK -> Storage.lock(player, payload.argument());
			case FIND -> Storage.find(player);
		}
	}

	static void sendPacks(ServerPlayer player) {
		send(player, new PacksPayload(ModData.packs().stream().map(p -> new PackInfo(p.id(), p.icon(), p.level(), p.cost())).toList()));
	}

	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(player, payload.type())) {
			ServerPlayNetworking.send(player, payload);
		}
	}
}
