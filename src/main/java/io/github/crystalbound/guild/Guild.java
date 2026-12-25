package io.github.crystalbound.guild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.nether.NetherKind;
import io.github.crystalbound.nether.NetherStructure;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.shop.MonsterLoot;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.core.Quest;
import io.github.crystalbound.cult.CampKey;
import io.github.crystalbound.cult.CampKind;
import io.github.crystalbound.cult.CampState;
import io.github.crystalbound.cult.CampStructure;
import io.github.crystalbound.cult.Camps;
import io.github.crystalbound.guild.contract.Contracts;
import io.github.crystalbound.guild.contract.Standing;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryProgress;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import io.github.crystalbound.village.Townsman;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** The Hunter Guild: its goods, what each player has bought today, and what the goods need to work. */
public final class Guild {
	public static final int DAY = 24000;
	/** The guild buys the materials of companions, so many for one emerald. */
	public static final int PILE = 5;
	/** Emeralds for one kind of material and day. */
	public static final int SALES = 12;
	private static final double REACH = 8;
	/** Far enough for every boss, because the search ends with the nearest one. */
	private static final int TEMPLES_REACH = 60000;
	private static final int CAMPS_REACH = 6000;
	/** Ticks since the last blow. */
	private static final int CALM = 100;

	/** What a player bought and sold on one day, by the name of the good or the material. */
	public record Ledger(long day, Map<String, Integer> entries) {
		private static final Codec<Ledger> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("day").forGetter(Ledger::day),
				Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("entries").forGetter(Ledger::entries)).apply(i, Ledger::new));

		public int count(String what, long today) {
			return today == day ? entries.getOrDefault(what, 0) : 0;
		}

		private Ledger add(String what, int count, long today) {
			Map<String, Integer> next = today == day ? new HashMap<>(entries) : new HashMap<>();
			next.merge(what, count, Integer::sum);
			return new Ledger(today, Map.copyOf(next));
		}
	}

	/** A guild master shows the goods. The names of the bosses are empty if there is no such boss. */
	public record ShopPayload(int master, String compass, String notes) implements CustomPacketPayload {
		public static final Type<ShopPayload> TYPE = new Type<>(Crystalbound.id("guild_shop"));
		static final StreamCodec<RegistryFriendlyByteBuf, ShopPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ShopPayload::master,
				ByteBufCodecs.STRING_UTF8, ShopPayload::compass, ByteBufCodecs.STRING_UTF8, ShopPayload::notes, ShopPayload::new);

		@Override
		public Type<ShopPayload> type() {
			return TYPE;
		}
	}

	/** {@code what} is a good to buy or a material to sell. */
	public record DealPayload(int master, String what, boolean medallions) implements CustomPacketPayload {
		public static final Type<DealPayload> TYPE = new Type<>(Crystalbound.id("guild_deal"));
		static final StreamCodec<RegistryFriendlyByteBuf, DealPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, DealPayload::master,
				ByteBufCodecs.stringUtf8(64), DealPayload::what, ByteBufCodecs.BOOL, DealPayload::medallions, DealPayload::new);

		@Override
		public Type<DealPayload> type() {
			return TYPE;
		}
	}

	/** Opens the notes about a boss. */
	public record NotesPayload(String boss) implements CustomPacketPayload {
		public static final Type<NotesPayload> TYPE = new Type<>(Crystalbound.id("guild_notes"));
		static final StreamCodec<RegistryFriendlyByteBuf, NotesPayload> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, NotesPayload::boss, NotesPayload::new);

		@Override
		public Type<NotesPayload> type() {
			return TYPE;
		}
	}

	public static final AttachmentType<Ledger> LEDGER = AttachmentRegistry.create(Crystalbound.id("guild_ledger"), b -> b.initializer(() -> new Ledger(-1, Map.of()))
			.persistent(Ledger.CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(Ledger.CODEC), AttachmentSyncPredicate.targetOnly()));
	/** Where the player was last in a town. */
	static final AttachmentType<GlobalPos> TOWN = AttachmentRegistry.create(Crystalbound.id("last_town"), b -> b.persistent(GlobalPos.CODEC).copyOnDeath());
	/** Everybody sees who wears the cloak of the hunters. */
	public static final AttachmentType<Boolean> CLOAKED = AttachmentRegistry.create(Crystalbound.id("cloaked"), b -> b.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	public static final DataComponentType<Quarry> QUARRY = component("quarry", Quarry.CODEC);
	/** The boss of some notes. */
	public static final DataComponentType<StoryBoss> SUBJECT = component("subject", Quarry.BOSS);
	public static final DataComponentType<Boolean> WORN = component("worn", Codec.BOOL);

	private static final ResourceKey<Block> CAMPFIRE_KEY = ResourceKey.create(Registries.BLOCK, Crystalbound.id(Good.HUNTERS_CAMPFIRE.id()));
	public static final Block CAMPFIRE = Registry.register(BuiltInRegistries.BLOCK, CAMPFIRE_KEY, new CampfireBlock(BlockBehaviour.Properties.of()
			.mapColor(MapColor.PODZOL).strength(1).sound(SoundType.WOOD).lightLevel(state -> 15).noOcclusion().pushReaction(PushReaction.DESTROY).setId(CAMPFIRE_KEY)));

	private static final Finder.Goal CAMPS = new Finder.Goal("camp_small", structure -> structure instanceof CampStructure);
	private static final Finder.Goal LARGE_CAMPS = new Finder.Goal("camp_large", structure -> structure instanceof CampStructure);
	/** Searches that go on, or whose result nobody has taken yet. */
	private static final List<Finder.Goal> NETHER = Arrays.stream(NetherKind.values()).map(kind -> new Finder.Goal("nether_" + kind.id(), structure -> structure instanceof NetherStructure)).toList();
	private static final Map<String, CompletableFuture<Optional<Finder.Found>>> SEARCHES = new HashMap<>();

	private Guild() {
	}

	private static <T> DataComponentType<T> component(String name, Codec<T> codec) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Crystalbound.id(name),
				DataComponentType.<T>builder().persistent(codec).networkSynchronized(ByteBufCodecs.fromCodec(codec)).build());
	}

	private static void item(Good good, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ModItems.item(good.id(), factory, properties);
	}

	public static void register() {
		item(Good.HUNTERS_COMPASS, HunterCompass::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
		item(Good.RATIONS, Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build()));
		item(Good.BOSS_NOTES, BossNotesItem::new, new Item.Properties().stacksTo(1));
		item(Good.CAMP_MAP, CampMapItem::new, new Item.Properties().stacksTo(1));
		item(Good.NETHER_MAP, NetherMapItem::new, new Item.Properties().stacksTo(1));
		item(Good.FOCUS_TONIC, FocusTonicItem::new, new Item.Properties().stacksTo(16).component(DataComponents.CONSUMABLE, Consumables.DEFAULT_DRINK));
		item(Good.REPAIR_KIT, RepairKitItem::new, new Item.Properties().stacksTo(16));
		item(Good.RETURN_SCROLL, ReturnScrollItem::new, new Item.Properties().stacksTo(16));
		item(Good.HUNTERS_CAMPFIRE, properties -> new CampfireBlock.CampfireItem(CAMPFIRE, properties), new Item.Properties().stacksTo(16).useBlockDescriptionPrefix());
		item(Good.HUNTERS_CLOAK, CloakItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
		PayloadTypeRegistry.clientboundPlay().register(ShopPayload.TYPE, ShopPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(NotesPayload.TYPE, NotesPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DealPayload.TYPE, DealPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DealPayload.TYPE, (payload, context) -> deal(context.player(), payload));
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Guild::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SEARCHES.clear());
		Campsite.register();
	}

	// ---- the shop ----

	public static void open(ServerPlayer player, Townsman master) {
		remember(player);
		Network.send(player, new ShopPayload(master.getId(), id(next(player, true)), id(next(player, false))));
	}

	private static String id(StoryBoss boss) {
		return boss == null ? "" : boss.id();
	}

	/** The lowest boss the player has not beaten, or null. With {@code temple} only one whose temple stands somewhere. */
	static StoryBoss next(ServerPlayer player, boolean temple) {
		StoryProgress progress = Story.progress(player);
		for (StoryBoss boss : StoryBoss.values()) {
			if (boss.kind() != null && !progress.hasBeaten(boss) && (!temple || temple(boss).stream().anyMatch(goal -> !Finder.structures(player.level().getServer().overworld(), goal).isEmpty()))) {
				return boss;
			}
		}
		return null;
	}

	public static long today(ServerPlayer player) {
		return player.level().getGameTime() / DAY;
	}

	/** Writes down that a player has bought or sold something today. */
	public static void note(ServerPlayer player, String what, int count) {
		player.setAttached(LEDGER, player.getAttachedOrCreate(LEDGER).add(what, count, today(player)));
	}

	/** Not a good: the master shows the board with the contracts. */
	public static final String CONTRACTS = "contracts";
	/** Opens the page for the parts of single monsters. */
	public static final String MONSTER_LOOT = "monster_loot";

	private static void deal(ServerPlayer player, DealPayload deal) {
		if (!player.isAlive() || !(player.level().getEntity(deal.master) instanceof Townsman master) || master.role() != Townsman.Role.HUNTER || !master.isAlive()
				|| master.distanceTo(player) > REACH) {
			return;
		}
		if (deal.what.equals(CONTRACTS)) {
			Contracts.openBoard(player, master.blockPosition());
			return;
		}
		if (deal.what.equals(MONSTER_LOOT)) {
			MonsterLoot.open(player, master);
			return;
		}
		Good good = Good.parse(deal.what);
		if (good == null ? sell(player, deal.what) : buy(player, good, deal.medallions)) {
			player.level().playSound(null, master, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.7F, 0.9F);
		}
	}

	private static boolean sell(ServerPlayer player, String material) {
		if (!Quest.MATERIALS.contains(material) || player.getAttachedOrCreate(LEDGER).count(material, today(player)) >= SALES || !pay(player, ModItems.byName(material), PILE)) {
			return false;
		}
		note(player, material, 1);
		player.getInventory().placeItemBackInInventory(new ItemStack(Items.EMERALD));
		return true;
	}

	private static boolean buy(ServerPlayer player, Good good, boolean medallions) {
		if (good.price(medallions) == 0 || good.limit > 0 && player.getAttachedOrCreate(LEDGER).count(good.id(), today(player)) >= good.limit) {
			return false;
		}
		ItemStack stack = goods(player, good, medallions);
		if (stack == null) {
			return false;
		}
		int price = medallions ? good.medallions : Standing.price(player, good.emeralds);
		if (!pay(player, medallions ? ModItems.CULT_MEDALLION : Items.EMERALD, price)) {
			return false;
		}
		if (!medallions) {
			Standing.paid(player, good.emeralds);
		}
		note(player, good.id(), 1);
		player.getInventory().placeItemBackInInventory(stack);
		return true;
	}

	/** The good as this player gets it, or null if there is none for them. */
	public static ItemStack goods(ServerPlayer player, Good good, boolean medallions) {
		ItemStack stack = new ItemStack(ModItems.byName(good.id()), good.count);
		if (good.needsBoss()) {
			StoryBoss boss = next(player, good == Good.HUNTERS_COMPASS);
			if (boss == null || good == Good.HUNTERS_COMPASS && owns(player, boss)) {
				return null;
			}
			if (good == Good.HUNTERS_COMPASS) {
				stack.set(QUARRY, new Quarry(boss, player.getUUID(), medallions));
			} else {
				stack.set(SUBJECT, boss);
			}
		}
		return stack;
	}

	/** A second compass to the same temple is of no use. */
	public static boolean owns(net.minecraft.world.entity.player.Player player, StoryBoss boss) {
		return player.getInventory().contains(stack -> stack.has(QUARRY) && stack.get(QUARRY).boss() == boss && stack.get(QUARRY).owner().equals(player.getUUID()));
	}

	private static boolean pay(ServerPlayer player, Item money, int price) {
		if (player.getInventory().countItem(money) < price) {
			return false;
		}
		player.getInventory().clearOrCountMatchingItems(stack -> stack.is(money), price, player.inventoryMenu.getCraftSlots());
		return true;
	}

	/** For a compass or a map that found nothing. */
	static void refund(ServerPlayer player, Good good, boolean medallions) {
		if (player.getAttachedOrCreate(LEDGER).count(good.id(), today(player)) > 0) {
			note(player, good.id(), -1);
		}
		player.getInventory().placeItemBackInInventory(new ItemStack(medallions ? ModItems.CULT_MEDALLION : Items.EMERALD, good.price(medallions)));
	}

	// ---- the searches ----

	/** The temples below the ground have a set of their own. */
	private static List<Finder.Goal> temple(StoryBoss boss) {
		Predicate<Structure> which = structure -> structure instanceof StoryTempleStructure temple && temple.boss() == boss;
		return List.of(new Finder.Goal("temples", which), new Finder.Goal("temples_below", which));
	}

	/** Null while the search goes on. The first call begins it. */
	static Optional<Finder.Found> temple(ServerLevel level, StoryBoss boss, ServerPlayer player) {
		return result(player.getUUID() + boss.id(), () -> Finder.nearest(level, temple(boss), player.blockPosition(), TEMPLES_REACH, found -> true));
	}

	/** The nearest camp that still has somebody in it. Shrines are too small and fortresses too strong for a map. */
	static Optional<Finder.Found> camp(ServerLevel level, ServerPlayer player) {
		return result(player.getUUID() + "camp", () -> Finder.nearest(level, List.of(CAMPS, LARGE_CAMPS), player.blockPosition(), CAMPS_REACH, found -> {
			if (io.github.crystalbound.city.Cities.blocks(found.pos().getX(), found.pos().getZ())) {
				return false;
			}
			CampKind kind = ((CampStructure) found.structure()).kind();
			CampState state = Camps.state(level, new CampKey(kind, found.start().pack()));
			// Nobody has been there yet if nothing is known.
			return state == null || state.cleared() < 0;
		}));
	}

	/** Null while the search goes on, empty if there is no camp far and wide. */
	public static Optional<BlockPos> nearestCamp(ServerLevel level, ServerPlayer player) {
		Optional<Finder.Found> found = camp(level, player);
		return found == null ? null : found.map(Finder.Found::pos);
	}

	/** The nearest arena that somebody has not heard of yet. Null while the search goes on. */
	public static Optional<BlockPos> nearestArena(ServerLevel level, ServerPlayer player, Predicate<BlockPos> isNew) {
		Optional<Finder.Found> found = result(player.getUUID() + "arena", () -> Finder.nearest(level, List.of(new Finder.Goal("arenas", structure -> true)), player.blockPosition(), CAMPS_REACH, each -> isNew.test(each.pos())));
		return found == null ? null : found.map(Finder.Found::pos);
	}

	/** The nearest of the eight buildings in the Nether. */
	static Optional<Finder.Found> nether(ServerLevel level, ServerPlayer player) {
		return result(player.getUUID() + "nether", () -> Finder.nearest(level, NETHER, player.blockPosition(), CAMPS_REACH, found -> true));
	}

	private static Optional<Finder.Found> result(String key, java.util.function.Supplier<CompletableFuture<Optional<Finder.Found>>> search) {
		CompletableFuture<Optional<Finder.Found>> running = SEARCHES.computeIfAbsent(key, k -> search.get());
		if (!running.isDone()) {
			return null;
		}
		SEARCHES.remove(key);
		return running.isCompletedExceptionally() ? Optional.empty() : running.join();
	}

	// ---- on the road ----

	private static void tick(ServerPlayer player) {
		if (player.tickCount % 10 == 0) {
			boolean cloaked = player.getInventory().contains(stack -> stack.has(WORN));
			if (cloaked != player.getAttachedOrElse(CLOAKED, false)) {
				player.setAttached(CLOAKED, cloaked);
			}
		}
		if ((player.tickCount + player.getId()) % 40 == 0 && player.onGround() && !player.isSpectator()
				&& player.level().structureManager().getStructureWithPieceAt(player.blockPosition(), StructureTags.VILLAGE).isValid()) {
			remember(player);
		}
	}

	private static void remember(ServerPlayer player) {
		GlobalPos here = GlobalPos.of(player.level().dimension(), player.blockPosition());
		if (!here.equals(player.getAttached(TOWN))) {
			player.setAttached(TOWN, here);
		}
	}

	/** Where nobody can settle: an arena, a temple or the middle of the End. */
	public static boolean isStoryPlace(ServerLevel level, BlockPos pos) {
		return Campsite.isStoryPlace(level, pos);
	}

	public static boolean isInFight(ServerPlayer player) {
		return inFight(player);
	}

	static boolean inFight(ServerPlayer player) {
		if (player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < CALM
				|| player.getLastHurtMob() != null && player.tickCount - player.getLastHurtMobTimestamp() < CALM) {
			return true;
		}
		return !player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48), mob -> mob.isAlive() && mob.getTarget() == player).isEmpty()
				|| !player.level().getEntitiesOfClass(Boss.class, player.getBoundingBox().inflate(80), boss -> boss.isAlive() && !boss.waiting()).isEmpty();
	}

	// ---- texts ----

	public static Component name(StoryBoss boss) {
		return Component.translatable("entity.crystalbound." + boss.id());
	}

	/** Its level and where it lives. */
	public static Component whereabouts(StoryBoss boss) {
		return Component.translatable("item.crystalbound.guild.whereabouts", boss.level, Component.translatable("biome.crystalbound." + boss.biome));
	}
}
