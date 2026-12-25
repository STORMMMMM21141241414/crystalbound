package io.github.crystalbound.tier;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Network;
import io.github.crystalbound.Progression;
import io.github.crystalbound.RecipeLock;
import io.github.crystalbound.forge.ForgeMenu;
import io.github.crystalbound.gear.Accessories;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.Vec3;

/** Where gear above Common is made: a list of recipes at the forge, and at the master smith also a way to raise a piece to the next tier. */
public final class MasterSmith {
	/** Slots from here on are those of the accessories. */
	public static final int ACCESSORIES = 100;
	private static final double REACH = 8;

	/** A recipe the player knows. */
	public record Offer(Identifier id, ItemStack result, Tier tier, List<Cost> costs) {
		static final StreamCodec<RegistryFriendlyByteBuf, Offer> STREAM_CODEC = StreamCodec.composite(Identifier.STREAM_CODEC, Offer::id, ItemStack.STREAM_CODEC, Offer::result,
				ByteBufCodecs.STRING_UTF8.map(Tier::parse, Tier::id), Offer::tier, Cost.STREAM_CODEC.apply(ByteBufCodecs.list()), Offer::costs, Offer::new);
	}

	/** Opens the screen. {@code smith}: at the master smith, otherwise at a forge. */
	public record OpenPayload(boolean smith, int level, List<Offer> offers) implements CustomPacketPayload {
		public static final Type<OpenPayload> TYPE = new Type<>(Crystalbound.id("tier_open"));
		static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, OpenPayload::smith, ByteBufCodecs.VAR_INT, OpenPayload::level,
				Offer.STREAM_CODEC.apply(ByteBufCodecs.list()), OpenPayload::offers, OpenPayload::new);

		@Override
		public Type<OpenPayload> type() {
			return TYPE;
		}
	}

	/** Make this recipe. */
	public record CraftPayload(Identifier recipe) implements CustomPacketPayload {
		public static final Type<CraftPayload> TYPE = new Type<>(Crystalbound.id("tier_craft"));
		static final StreamCodec<RegistryFriendlyByteBuf, CraftPayload> CODEC = StreamCodec.composite(Identifier.STREAM_CODEC, CraftPayload::recipe, CraftPayload::new);

		@Override
		public Type<CraftPayload> type() {
			return TYPE;
		}
	}

	/** Raise what lies in this slot of the player. */
	public record RaisePayload(int slot) implements CustomPacketPayload {
		public static final Type<RaisePayload> TYPE = new Type<>(Crystalbound.id("tier_raise"));
		static final StreamCodec<RegistryFriendlyByteBuf, RaisePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, RaisePayload::slot, RaisePayload::new);

		@Override
		public Type<RaisePayload> type() {
			return TYPE;
		}
	}

	/** The button in the menu of the forge. */
	public record ForgePayload() implements CustomPacketPayload {
		public static final Type<ForgePayload> TYPE = new Type<>(Crystalbound.id("tier_forge"));
		static final StreamCodec<RegistryFriendlyByteBuf, ForgePayload> CODEC = StreamCodec.unit(new ForgePayload());

		@Override
		public Type<ForgePayload> type() {
			return TYPE;
		}
	}

	/** Where a player has opened the screen. */
	private record Visit(boolean smith, ServerLevel level, Vec3 at) {
		boolean near(ServerPlayer player) {
			return player.isAlive() && player.level() == level && player.position().distanceTo(at) < REACH;
		}
	}

	private static final Map<UUID, Visit> VISITS = new HashMap<>();

	private MasterSmith() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenPayload.TYPE, OpenPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CraftPayload.TYPE, CraftPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RaisePayload.TYPE, RaisePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ForgePayload.TYPE, ForgePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(CraftPayload.TYPE, (payload, context) -> craft(context.player(), payload.recipe()));
		ServerPlayNetworking.registerGlobalReceiver(RaisePayload.TYPE, (payload, context) -> raise(context.player(), payload.slot()));
		ServerPlayNetworking.registerGlobalReceiver(ForgePayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof ForgeMenu menu && menu.stillValid(context.player())) {
				context.player().closeContainer();
				open(context.player(), false);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> VISITS.remove(handler.player.getUUID()));
	}

	/** The master smith of a city talks to this player. */
	public static void open(ServerPlayer player) {
		open(player, true);
	}

	public static void open(ServerPlayer player, boolean smith) {
		VISITS.put(player.getUUID(), new Visit(smith, player.level(), player.position()));
		List<Offer> offers = player.level().getServer().getRecipeManager().getRecipes().stream().filter(holder -> holder.value() instanceof GearRecipe recipe
						&& (recipe.tier() == Tier.LEGENDARY) == smith && RecipeLock.allowed(player, holder))
				.map(holder -> offer(holder.id().identifier(), (GearRecipe) holder.value()))
				.sorted(Comparator.comparing(Offer::tier).thenComparing(offer -> offer.id().toString())).toList();
		Network.send(player, new OpenPayload(smith, Progression.get(player).level(), offers));
	}

	private static Offer offer(Identifier id, GearRecipe recipe) {
		return new Offer(id, recipe.result(), recipe.tier(), recipe.costs());
	}

	private static Visit visit(ServerPlayer player) {
		Visit visit = VISITS.get(player.getUUID());
		return visit != null && visit.near(player) ? visit : null;
	}

	/** Returns whether it was made. */
	public static boolean craft(ServerPlayer player, Identifier id) {
		Visit visit = visit(player);
		RecipeHolder<?> holder = player.level().getServer().getRecipeManager().byKey(ResourceKey.<Recipe<?>>create(Registries.RECIPE, id)).orElse(null);
		if (visit == null || holder == null || !(holder.value() instanceof GearRecipe recipe) || (recipe.tier() == Tier.LEGENDARY) != visit.smith || !RecipeLock.allowed(player, holder)
				|| !player.isCreative() && !Cost.pay(player.getInventory(), recipe.costs())) {
			return false;
		}
		ItemStack made = recipe.result();
		celebrate(player, recipe.tier());
		player.getInventory().placeItemBackInInventory(made);
		return true;
	}

	public static ItemStack piece(Player player, int slot) {
		return slot >= ACCESSORIES ? slot < ACCESSORIES + Accessories.SLOTS ? Accessories.get(player, slot - ACCESSORIES) : ItemStack.EMPTY
				: slot >= 0 && slot < player.getInventory().getContainerSize() ? player.getInventory().getItem(slot) : ItemStack.EMPTY;
	}

	/** Returns whether the piece is one tier higher now. */
	public static boolean raise(ServerPlayer player, int slot) {
		Visit visit = visit(player);
		ItemStack piece = piece(player, slot);
		if (visit == null || !visit.smith || piece.isEmpty() || piece.getCount() != 1 || !Tiers.isGear(piece)) {
			return false;
		}
		Tier next = Tier.of(piece).next();
		if (next == null || !player.isCreative() && (Progression.get(player).level() < next.minLevel || !Cost.pay(player.getInventory(), Tiers.raising(piece, next)))) {
			return false;
		}
		ItemStack better = piece.copy();
		Tiers.set(better, next);
		if (slot >= ACCESSORIES) {
			Accessories.set(player, slot - ACCESSORIES, better);
		} else {
			player.getInventory().setItem(slot, better);
		}
		celebrate(player, next);
		player.sendSystemMessage(Component.translatable("message.crystalbound.tier.raised", better.getHoverName(), next.title()));
		return true;
	}

	private static void celebrate(ServerPlayer player, Tier tier) {
		ServerLevel level = player.level();
		Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(1.2));
		level.playSound(null, player, SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 1, 0.9F);
		if (tier.atLeast(Tier.RARE)) {
			level.sendParticles(TierEffects.dust(tier, 1.2F), at.x, at.y, at.z, 20 * tier.ordinal(), 0.5, 0.4, 0.5, 0);
			level.playSound(null, player, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 0.8F + 0.2F * tier.ordinal());
		}
		if (tier == Tier.LEGENDARY) {
			level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 40, 0.3, 0.3, 0.3, 0.15);
			level.playSound(null, player, TierEffects.CHIME, SoundSource.PLAYERS, 1, 1);
		}
	}
}
