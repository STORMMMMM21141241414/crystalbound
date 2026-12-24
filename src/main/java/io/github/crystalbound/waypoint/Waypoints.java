package io.github.crystalbound.waypoint;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.end.Reveal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** All waypoints of the world. The list decides, the blocks follow it. */
public final class Waypoints {
	public static final Block BLOCK = block();
	/** From here a player can travel. */
	private static final double REACH = 8;
	private static final int CHECK = 10;

	/** On the Overworld, for all dimensions. */
	private static final AttachmentType<List<Waypoint>> ALL = AttachmentRegistry.createPersistent(Crystalbound.id("waypoints"), Waypoint.CODEC.listOf());

	public record ListPayload(List<Waypoint> all) implements CustomPacketPayload {
		public static final Type<ListPayload> TYPE = new Type<>(Crystalbound.id("waypoints"));
		static final StreamCodec<RegistryFriendlyByteBuf, ListPayload> CODEC = Waypoint.STREAM_CODEC.apply(ByteBufCodecs.list()).map(ListPayload::new, ListPayload::all);

		@Override
		public Type<ListPayload> type() {
			return TYPE;
		}
	}

	/** A player stands before a waypoint. {@code naming}: it was just placed. {@code problem}: why nobody can travel now, or empty. */
	public record OpenPayload(GlobalPos here, boolean naming, String problem) implements CustomPacketPayload {
		public static final Type<OpenPayload> TYPE = new Type<>(Crystalbound.id("waypoint_open"));
		static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> CODEC = StreamCodec.composite(GlobalPos.STREAM_CODEC, OpenPayload::here, ByteBufCodecs.BOOL, OpenPayload::naming,
				ByteBufCodecs.STRING_UTF8, OpenPayload::problem, OpenPayload::new);

		@Override
		public Type<OpenPayload> type() {
			return TYPE;
		}
	}

	/** A new name, colour or marker for the waypoint at this place. */
	public record EditPayload(Waypoint changed) implements CustomPacketPayload {
		public static final Type<EditPayload> TYPE = new Type<>(Crystalbound.id("waypoint_edit"));
		static final StreamCodec<RegistryFriendlyByteBuf, EditPayload> CODEC = Waypoint.STREAM_CODEC.map(EditPayload::new, EditPayload::changed);

		@Override
		public Type<EditPayload> type() {
			return TYPE;
		}
	}

	public record TravelPayload(GlobalPos from, GlobalPos to) implements CustomPacketPayload {
		public static final Type<TravelPayload> TYPE = new Type<>(Crystalbound.id("waypoint_travel"));
		static final StreamCodec<RegistryFriendlyByteBuf, TravelPayload> CODEC = StreamCodec.composite(GlobalPos.STREAM_CODEC, TravelPayload::from, GlobalPos.STREAM_CODEC, TravelPayload::to, TravelPayload::new);

		@Override
		public Type<TravelPayload> type() {
			return TYPE;
		}
	}

	/** The screen fills with stars for this many ticks, or with 0 empties again. */
	public record StarsPayload(int ticks) implements CustomPacketPayload {
		public static final Type<StarsPayload> TYPE = new Type<>(Crystalbound.id("waypoint_stars"));
		static final StreamCodec<RegistryFriendlyByteBuf, StarsPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, StarsPayload::ticks, StarsPayload::new);

		@Override
		public Type<StarsPayload> type() {
			return TYPE;
		}
	}

	private Waypoints() {
	}

	private static Block block() {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Crystalbound.id("waypoint"));
		return Registry.register(BuiltInRegistries.BLOCK, key, new WaypointBlock(BlockBehaviour.Properties.of().setId(key)
				.mapColor(MapColor.COLOR_PURPLE).strength(2, 1200).sound(SoundType.AMETHYST).lightLevel(state -> 12).noOcclusion().pushReaction(PushReaction.BLOCK)));
	}

	public static void register() {
		ModItems.item("waypoint", p -> new WaypointBlock.WaypointItem(BLOCK, p), new Item.Properties().useBlockDescriptionPrefix());
		PayloadTypeRegistry.clientboundPlay().register(ListPayload.TYPE, ListPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(OpenPayload.TYPE, OpenPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StarsPayload.TYPE, StarsPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(EditPayload.TYPE, EditPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TravelPayload.TYPE, TravelPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(EditPayload.TYPE, (payload, context) -> edit(context.server(), payload.changed()));
		ServerPlayNetworking.registerGlobalReceiver(TravelPayload.TYPE, (payload, context) -> travel(context.player(), payload.from(), payload.to()));
		ServerPlayerEvents.JOIN.register(player -> Network.send(player, new ListPayload(all(player.level().getServer()))));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % CHECK == 0) {
				check(server);
			}
		});
		WaypointTravel.register();
	}

	public static List<Waypoint> all(MinecraftServer server) {
		return server.overworld().getAttachedOrElse(ALL, List.of());
	}

	public static Waypoint at(MinecraftServer server, GlobalPos at) {
		return all(server).stream().filter(w -> w.at().equals(at)).findFirst().orElse(null);
	}

	private static void set(MinecraftServer server, List<Waypoint> all) {
		if (!all.equals(all(server))) {
			server.overworld().setAttached(ALL, List.copyOf(all));
			server.getPlayerList().getPlayers().forEach(player -> Network.send(player, new ListPayload(List.copyOf(all))));
		}
	}

	private static void change(MinecraftServer server, GlobalPos at, UnaryOperator<Waypoint> change) {
		set(server, all(server).stream().map(w -> w.at().equals(at) ? change.apply(w) : w).toList());
	}

	static void remove(MinecraftServer server, GlobalPos at) {
		set(server, all(server).stream().filter(w -> !w.at().equals(at)).toList());
	}

	/** However a block may have gone, its waypoint goes as well. The others take the colour of the list. Only looks where the world is loaded. */
	private static void check(MinecraftServer server) {
		for (Waypoint waypoint : all(server)) {
			BlockPos pos = waypoint.at().pos();
			ServerLevel level = server.getLevel(waypoint.at().dimension());
			LevelChunk chunk = level == null ? null : level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
			if (chunk == null) {
				continue;
			}
			BlockState state = chunk.getBlockState(pos);
			if (!state.is(BLOCK)) {
				remove(server, waypoint.at());
			} else if (state.getValue(WaypointBlock.COLOR) != waypoint.color()) {
				level.setBlockAndUpdate(pos, state.setValue(WaypointBlock.COLOR, waypoint.color()));
			}
		}
	}

	/** Where the story takes place nobody travels, and nothing can be built where building is protected. */
	static boolean allowed(ServerLevel level, BlockPos pos, ServerPlayer player) {
		return !Guild.isStoryPlace(level, pos) && (player == null || level.mayInteract(player, pos));
	}

	static void tell(ServerPlayer player, String what) {
		player.sendOverlayMessage(Component.translatable("message.crystalbound.waypoint." + what));
	}

	/** A new one gets a number and the next colour, until the player gives it a name. */
	private static void add(ServerLevel level, BlockPos pos) {
		MinecraftServer server = level.getServer();
		List<Waypoint> all = new ArrayList<>(all(server));
		GlobalPos at = GlobalPos.of(level.dimension(), pos);
		all.removeIf(w -> w.at().equals(at));
		int number = 1;
		while (named(all, name(number))) {
			number++;
		}
		all.add(new Waypoint(at, name(number), WaypointColor.values()[(number - 1) % WaypointColor.values().length], true));
		set(server, all);
		check(server);
	}

	private static String name(int number) {
		return Component.translatable("waypoint.crystalbound.name", number).getString();
	}

	private static boolean named(List<Waypoint> all, String name) {
		return all.stream().anyMatch(w -> w.name().equals(name));
	}

	static void placed(ServerLevel level, BlockPos pos, ServerPlayer player) {
		add(level, pos);
		if (player != null) {
			open(player, pos, true);
		}
	}

	static void open(ServerPlayer player, BlockPos pos, boolean naming) {
		GlobalPos here = GlobalPos.of(player.level().dimension(), pos);
		if (at(player.level().getServer(), here) == null) {
			add(player.level(), pos);
		}
		String problem = problem(player);
		Network.send(player, new OpenPayload(here, naming, problem == null ? "" : problem));
	}

	private static void edit(MinecraftServer server, Waypoint changed) {
		change(server, changed.at(), before -> new Waypoint(before.at(), Waypoint.name(changed.name(), before.name()), changed.color(), changed.marker()));
		check(server);
	}

	/** Why the player cannot travel now, or null. */
	public static String problem(ServerPlayer player) {
		return inBossFight(player) ? "in_fight" : Reveal.isRunning(player) || Guild.isStoryPlace(player.level(), player.blockPosition()) ? "silent" : null;
	}

	static boolean inBossFight(ServerPlayer player) {
		ArenaSite site = Cosmos.near(player.level(), player.blockPosition());
		if (site != null && Cosmos.fighting(player.level(), site) != null) {
			return true;
		}
		return player.level().getEntitiesOfClass(Boss.class, player.getBoundingBox().inflate(160), boss -> boss.isAlive() && !boss.waiting()).stream()
				.anyMatch(boss -> boss.distanceTo(player) < 80 || boss.fight().participants().contains(player));
	}

	private static void travel(ServerPlayer player, GlobalPos from, GlobalPos to) {
		MinecraftServer server = player.level().getServer();
		if (from.equals(to) || at(server, from) == null || from.dimension() != player.level().dimension() || !player.isAlive() || player.isSpectator()
				|| player.position().distanceTo(from.pos().getCenter()) > REACH) {
			return;
		}
		Waypoint goal = at(server, to);
		ServerLevel level = server.getLevel(to.dimension());
		String problem = goal == null || level == null ? "gone" : Guild.isStoryPlace(level, to.pos()) ? "silent" : problem(player);
		if (problem != null) {
			tell(player, problem);
			return;
		}
		WaypointTravel.begin(player, goal, level);
	}
}
