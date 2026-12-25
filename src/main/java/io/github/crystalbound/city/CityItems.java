package io.github.crystalbound.city;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.city.life.NetProjectile;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.guild.CloakItem;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.guild.contract.Alphas;
import io.github.crystalbound.guild.contract.Contracts;
import io.github.crystalbound.realm.TrailItem;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/** What only the headquarters of the guild and the shops of the cities sell. */
public final class CityItems {
	/** Until when the weapons of a player are sharp. */
	public static final AttachmentType<Long> SHARP = AttachmentRegistry.create(Crystalbound.id("sharp"), b -> b.persistent(Codec.LONG).syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly()));
	/** Until when more Alphas come to a player. */
	private static final AttachmentType<Long> BAITED = AttachmentRegistry.create(Crystalbound.id("baited"), b -> b.persistent(Codec.LONG));
	/** Everybody sees who wears the cloak of a master. */
	public static final AttachmentType<Boolean> GOLDEN = AttachmentRegistry.create(Crystalbound.id("golden_cloak"), b -> b.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
	public static final int SHARP_TICKS = 20 * 60 * 10;
	private static final int FLARE_TICKS = 20 * 60 * 2;
	private static final int BAIT_TICKS = 20 * 60 * 10;
	private static final double SHARPER = 1.05;
	private static final double BAIT = 6;

	public static final Block TROPHY_STAND = block("trophy_stand", TrophyStandBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion());
	public static final Block SNARE = block("snare_trap", SnareBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.6F).sound(SoundType.CHAIN).noOcclusion().noCollision()
			.pushReaction(PushReaction.DESTROY));

	public static final Item WHETSTONE = use("whetstone", 16, CityItems::sharpen);
	public static final Item NET = use("net", 16, (player, stack) -> {
		NetProjectile.throwBy(player.level(), player);
		player.getCooldowns().addCooldown(stack, 20);
		return true;
	});
	public static final Item SIGNAL_FLARE = use("signal_flare", 16, CityItems::signal);
	public static final Item BEAST_LURE = use("beast_lure", 16, CityItems::lure);
	public static final Item ALPHA_BAIT = use("alpha_bait", 16, (player, stack) -> {
		player.setAttached(BAITED, player.level().getGameTime() + BAIT_TICKS);
		player.sendOverlayMessage(Component.translatable("message.crystalbound.city.baited"));
		player.level().playSound(null, player, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 1, 0.8F);
		return true;
	});
	public static final Item CITY_MAP = use("city_map", 1, (player, stack) -> {
		Maps.cities(player);
		return false;
	});
	/** A gift for the rank of a hunter. */
	public static final Item HUNTERS_HORN = ModItems.item("hunters_horn", properties -> new UseItem(properties, CityItems::blow), new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
			.component(DataComponents.LORE, info("hunters_horn")));
	/** A gift for the rank of a master. */
	public static final Item GOLDEN_CLOAK = ModItems.item("golden_cloak", CloakItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).component(DataComponents.LORE, info("golden_cloak")));
	public static final Item TROPHY_STAND_ITEM = ModItems.item("trophy_stand", properties -> new BlockItem(TROPHY_STAND, properties), new Item.Properties().useBlockDescriptionPrefix()
			.component(DataComponents.LORE, info("trophy_stand")));
	public static final Item SNARE_ITEM = ModItems.item("snare_trap", properties -> new BlockItem(SNARE, properties), new Item.Properties().useBlockDescriptionPrefix().component(DataComponents.LORE, info("snare_trap")));

	private interface Use {
		/** True if the item is used up. */
		boolean by(ServerPlayer player, ItemStack stack);
	}

	private static final class UseItem extends Item {
		private final Use use;

		private UseItem(Properties properties, Use use) {
			super(properties);
			this.use = use;
		}

		@Override
		public InteractionResult use(Level level, Player user, InteractionHand hand) {
			if (user instanceof ServerPlayer player) {
				ItemStack stack = player.getItemInHand(hand);
				if (use.by(player, stack)) {
					stack.consume(1, player);
				}
			}
			return InteractionResult.SUCCESS;
		}
	}

	private record Flare(UUID owner, ServerLevel level, Vec3 at, long end) {
	}

	private record Lure(UUID owner, EntityType<?> alpha, long due, long end) {
	}

	private static final List<Flare> FLARES = new ArrayList<>();
	private static final List<Lure> LURES = new ArrayList<>();

	private CityItems() {
	}

	private static ItemLore info(String item) {
		return new ItemLore(List.of(Component.translatable("item.crystalbound." + item + ".info").withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))));
	}

	private static Item use(String name, int size, Use use) {
		return ModItems.item(name, properties -> new UseItem(properties, use), new Item.Properties().stacksTo(size).component(DataComponents.LORE, info(name)));
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(CityItems::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			FLARES.clear();
			LURES.clear();
		});
	}

	// ---- whetstone ----
	private static boolean sharpen(ServerPlayer player, ItemStack stack) {
		player.setAttached(SHARP, player.level().getGameTime() + SHARP_TICKS);
		player.level().playSound(null, player, SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
		player.level().sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.1, player.getZ(), 12, 0.3, 0.2, 0.3, 0.2);
		player.sendOverlayMessage(Component.translatable("message.crystalbound.city.sharp"));
		return true;
	}

	/** A sharp weapon helps against usual monsters, never against a boss. */
	public static double sharpness(ServerPlayer player, LivingEntity victim) {
		return player.getAttachedOrElse(SHARP, 0L) > player.level().getGameTime() && !Combat.isBoss(victim) ? SHARPER : 1;
	}

	// ---- flare ----
	private static boolean signal(ServerPlayer player, ItemStack stack) {
		ServerLevel level = player.level();
		FLARES.add(new Flare(player.getUUID(), level, player.position(), level.getGameTime() + FLARE_TICKS));
		player.addEffect(new MobEffectInstance(MobEffects.GLOWING, FLARE_TICKS, 0, false, false));
		level.playSound(null, player, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 3, 0.8F);
		for (ServerPlayer friend : level.players()) {
			if (friend != player) {
				friend.sendSystemMessage(Component.translatable("message.crystalbound.city.flare", player.getDisplayName(), TrailItem.way(friend, player.position()), TrailItem.distance(friend, player.position())));
			}
		}
		Contracts.signal(player);
		player.getCooldowns().addCooldown(stack, 40);
		return true;
	}

	private static void burn(Flare flare, long now) {
		if (now % 4 == 0) {
			for (ServerPlayer watcher : flare.level.players()) {
				for (int y = 0; y < 90; y += 6) {
					flare.level.sendParticles(watcher, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, flare.at.x, flare.at.y + y, flare.at.z, 0, 0, 0.07, 0, 1);
				}
				flare.level.sendParticles(watcher, ParticleTypes.FLAME, true, true, flare.at.x, flare.at.y + 0.3, flare.at.z, 4, 0.1, 0.2, 0.1, 0.02);
			}
		}
	}

	// ---- lure ----
	private static boolean lure(ServerPlayer player, ItemStack stack) {
		ServerLevel level = player.level();
		List<EntityType<?>> alphas = Alphas.kinds(level.getBiome(player.blockPosition()).value(), true);
		if (alphas.isEmpty() || Cities.at(level, player.blockPosition()) != null) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.city.no_alpha"));
			return false;
		}
		long now = level.getGameTime();
		// Somewhere in the first four minutes, so that a second try still fits into the five.
		LURES.add(new Lure(player.getUUID(), alphas.get(player.getRandom().nextInt(alphas.size())), now + 400 + player.getRandom().nextInt(4400), now + 6000));
		level.playSound(null, player, SoundEvents.RAVAGER_AMBIENT, SoundSource.PLAYERS, 0.7F, 0.6F);
		player.sendOverlayMessage(Component.translatable("message.crystalbound.city.lure"));
		return true;
	}

	/** True when there is nothing left to do. */
	private static boolean attract(MinecraftServer server, Lure lure, long now) {
		if (now > lure.end) {
			return true;
		}
		ServerPlayer player = server.getPlayerList().getPlayer(lure.owner);
		if (now < lure.due || now % 20 != 0 || player == null || !player.isAlive()) {
			return false;
		}
		PalEntity alpha = Alphas.appear(player.level(), player, lure.alpha, 26, 44);
		if (alpha == null) {
			return false;
		}
		alpha.setTarget(player);
		player.sendSystemMessage(Component.translatable("message.crystalbound.trail_alpha", alpha.getType().getDescription(), TrailItem.way(player, alpha.position()), TrailItem.distance(player, alpha.position())));
		player.level().playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.6F, 0.8F);
		return true;
	}

	/** How much more often Alphas come to whoever stands around this place. */
	public static double bait(ServerLevel level, BlockPos pos) {
		return level.players().stream().anyMatch(player -> player.getAttachedOrElse(BAITED, 0L) > level.getGameTime() && player.blockPosition().closerThan(pos, 70)) ? BAIT : 1;
	}

	// ---- horn ----
	private static boolean blow(ServerPlayer player, ItemStack stack) {
		player.level().playSound(null, player, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(), SoundSource.PLAYERS, 2, 1);
		player.getCooldowns().addCooldown(stack, 100);
		Contracts.point(player);
		return false;
	}

	private static void tick(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		FLARES.removeIf(flare -> flare.end < now);
		FLARES.forEach(flare -> burn(flare, now));
		LURES.removeIf(lure -> attract(server, lure, now));
		if (now % 10 == 0) {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				boolean golden = player.getInventory().contains(stack -> stack.is(GOLDEN_CLOAK) && stack.has(Guild.WORN));
				if (golden != player.getAttachedOrElse(GOLDEN, false)) {
					player.setAttached(GOLDEN, golden);
				}
			}
		}
	}
}
