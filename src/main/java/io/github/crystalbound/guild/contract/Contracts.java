package io.github.crystalbound.guild.contract;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CityItems;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.shop.Counter;
import io.github.crystalbound.cult.CampKey;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.guild.contract.Contract.Kind;
import io.github.crystalbound.realm.TrailItem;
import io.github.crystalbound.village.town.Hamlet;
import io.github.crystalbound.village.town.Hamlets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.phys.Vec3;

/** The contracts of the guild: the boards, what players have taken on, and what counts for it. */
public final class Contracts {
	/** So many can work on one contract. */
	private static final int TOGETHER = 4;
	private static final int SHARE_REACH = 16;
	/** An Alpha is there as soon as somebody comes this close to its place. */
	private static final int LAIR = 56;
	private static final int CAMP_REACH = 100;

	/**
	 * @param taken what this player took from a board, so it is not offered twice
	 * @param blocked for each dropped contract the day on which that happened
	 */
	public record Book(List<Contract> running, List<String> taken, List<Long> blocked) {
		static final Book EMPTY = new Book(List.of(), List.of(), List.of());
		private static final Codec<Book> CODEC = RecordCodecBuilder.create(i -> i.group(Contract.CODEC.listOf().fieldOf("running").forGetter(Book::running),
				Codec.STRING.listOf().fieldOf("taken").forGetter(Book::taken), Codec.LONG.listOf().fieldOf("blocked").forGetter(Book::blocked)).apply(i, Book::new));
	}

	public static final AttachmentType<Book> BOOK = AttachmentRegistry.create(Crystalbound.id("contracts"), b -> b.persistent(Book.CODEC).copyOnDeath()
			.syncWith(ByteBufCodecs.fromCodec(Book.CODEC), AttachmentSyncPredicate.targetOnly()));
	/** On an Alpha that belongs to a contract: which one. */
	private static final AttachmentType<String> WANTED = AttachmentRegistry.createPersistent(Crystalbound.id("wanted_alpha"), Codec.STRING);
	/** Where the Alphas of the contracts are now, by contract. */
	private static final Map<String, UUID> LAIRS = new HashMap<>();

	private Contracts() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
			if (source.getEntity() instanceof ServerPlayer player) {
				killed(player, victim);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(Contracts::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LAIRS.clear());
		Exams.register();
		Fights.register();
		Escorts.register();
		Quirks.register();
		Sightings.register();
		Trials.register();
	}

	public static Book book(ServerPlayer player) {
		return player.getAttachedOrElse(BOOK, Book.EMPTY);
	}

	/** Contracts this player may still take on now. */
	static int slots(ServerPlayer player) {
		Book book = book(player);
		long today = Guild.today(player);
		return Standing.rank(player).contracts - book.running.size() - (int) book.blocked.stream().filter(day -> day == today).count();
	}

	// ---- the board ----

	/** The board at this place: the one of a city if it stands in one, else the one of the village. */
	public static void openBoard(ServerPlayer player, BlockPos pos) {
		openBoard(player, pos, 0);
	}

	/** @param number 0 for the first board of a village, 1 for the one a Protected town has as well */
	public static void openBoard(ServerPlayer player, BlockPos pos, int number) {
		CitySite site = Cities.at(player.level(), pos);
		Hamlet hamlet = site != null ? null : Hamlets.at(player.level(), pos);
		if (site == null && hamlet == null) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.contract.no_board"));
			return;
		}
		City city = site == null ? null : site.city();
		Counter.open(player, Vec3.atCenterOf(pos), who -> cards(who, city, hamlet, number));
	}

	private static Counter.Page page(ServerPlayer player, int tab, City city, Hamlet hamlet, int number) {
		Standing standing = Standing.of(player);
		Rank next = standing.rank().next();
		Component rank = Component.translatable("rank.crystalbound." + standing.rank().id());
		Component text = next == null ? Component.translatable("screen.crystalbound.contracts.master", rank, standing.renown())
				: Component.translatable("screen.crystalbound.contracts.text", rank, standing.renown(), next.renown, Component.translatable("rank.crystalbound." + next.id()), Math.max(0, slots(player)));
		Component title = Component.translatable("screen.crystalbound.contracts");
		return new Counter.Page(title, text, true).tabs(tab, List.of(Component.translatable("screen.crystalbound.contracts.board"), Component.translatable("screen.crystalbound.contracts.mine", book(player).running.size()),
				Component.translatable("screen.crystalbound.contracts.shared")), List.<Function<ServerPlayer, Counter.Page>>of(who -> cards(who, city, hamlet, number), who -> mine(who, city, hamlet, number),
				who -> shared(who, city, hamlet, number)));
	}

	private static Counter.Page cards(ServerPlayer player, City city, Hamlet hamlet, int number) {
		Counter.Page page = page(player, 0, city, hamlet, number);
		for (Contract contract : Roll.of(player, city, hamlet, number)) {
			offer(page, player, contract);
		}
		return page;
	}

	private static void offer(Counter.Page page, ServerPlayer player, Contract contract) {
		boolean allowed = Standing.rank(player).isAtLeast(contract.kind().from);
		boolean taken = book(player).taken.contains(contract.id());
		Component side = !allowed ? Component.translatable("screen.crystalbound.contracts.from", Component.translatable("rank.crystalbound." + contract.kind().from.id()))
				: taken ? Component.translatable("screen.crystalbound.contracts.taken") : slots(player) <= 0 ? Component.translatable("screen.crystalbound.contracts.full") : reward(contract);
		page.add(new Counter.Offer(icon(contract), name(contract), describe(contract, player), side, ItemStack.EMPTY, allowed && !taken && slots(player) > 0), who -> accept(who, contract));
	}

	private static Counter.Page mine(ServerPlayer player, City city, Hamlet hamlet, int number) {
		Counter.Page page = page(player, 1, city, hamlet, number);
		for (Contract contract : book(player).running) {
			boolean done = isReady(player, contract, city, hamlet);
			page.add(new Counter.Offer(icon(contract), name(contract), describe(contract, player), done ? reward(contract) : progress(player, contract), ItemStack.EMPTY, done),
					who -> hand(who, contract.id(), city, hamlet));
			if (!done) {
				page.add(new Counter.Offer(new ItemStack(Items.SHEARS), Component.translatable("screen.crystalbound.contracts.drop"), Component.translatable("screen.crystalbound.contracts.drop.text", name(contract)),
						Component.empty(), ItemStack.EMPTY, true), who -> drop(who, contract.id()));
			}
		}
		return page;
	}

	/** What others who stand here work on. */
	private static Counter.Page shared(ServerPlayer player, City city, Hamlet hamlet, int number) {
		Counter.Page page = page(player, 2, city, hamlet, number);
		for (ServerPlayer friend : player.level().players()) {
			if (friend == player || friend.distanceTo(player) > SHARE_REACH) {
				continue;
			}
			for (Contract contract : book(friend).running) {
				if (members(player.level().getServer(), contract.id()).size() < TOGETHER && !contract.isDone() && book(player).running.stream().noneMatch(own -> own.id().equals(contract.id()))) {
					offer(page, player, contract.with(contract.kind() == Kind.ESCORT ? contract.have() : 0));
				}
			}
		}
		return page;
	}

	private static List<ServerPlayer> members(MinecraftServer server, String id) {
		return server.getPlayerList().getPlayers().stream().filter(player -> book(player).running.stream().anyMatch(contract -> contract.id().equals(id))).toList();
	}

	// ---- texts ----

	private static ItemStack icon(Contract contract) {
		return new ItemStack(switch (contract.kind()) {
			case HUNT -> Items.IRON_SWORD;
			case SUPPLY -> ModItems.byName(contract.what());
			case SURVEY -> CityItems.SIGNAL_FLARE;
			case ESCORT -> Items.SADDLE;
			case CULT -> Items.BLUE_BANNER;
			case ALPHA -> contract.bounty() ? Items.GOLDEN_SWORD : ModItems.byName("alpha_trail");
			case BOSS -> Items.WITHER_SKELETON_SKULL;
		});
	}

	private static Component entity(String id) {
		return Component.translatable("entity.crystalbound." + id);
	}

	static Component name(Contract contract) {
		return switch (contract.kind()) {
			case HUNT -> Component.translatable("contract.crystalbound.hunt", entity(contract.what()));
			case SURVEY -> Component.translatable("contract.crystalbound.survey", Component.translatable(Identifier.parse(contract.what()).toLanguageKey("biome")));
			case ALPHA -> Component.translatable("contract.crystalbound." + (contract.bounty() ? "bounty" : "alpha"), contract.extra().split("/")[0]);
			case BOSS -> entity(contract.what());
			default -> Component.translatable("contract.crystalbound." + contract.kind().id());
		};
	}

	private static Component describe(Contract contract, ServerPlayer player) {
		MutableComponent where = contract.goal().<MutableComponent>map(goal -> Component.translatable("contract.crystalbound.where", TrailItem.distance(player, Vec3.atCenterOf(goal)), TrailItem.way(player, Vec3.atCenterOf(goal))))
				.orElse(Component.empty());
		return switch (contract.kind()) {
			case HUNT -> Component.translatable("contract.crystalbound.hunt.text", contract.needed(), entity(contract.what()), least(contract), where);
			case SUPPLY -> Component.translatable("contract.crystalbound.supply.text", contract.needed(), Component.translatable("item.crystalbound." + contract.what()),
					contract.hamlet() == 0 ? Component.translatable("city.crystalbound." + contract.extra()) : Component.literal(contract.extra()), where);
			case SURVEY -> Component.translatable("contract.crystalbound.survey.text", where);
			case ESCORT -> Component.translatable("contract.crystalbound.escort.text", contract.extra(), Component.translatable("city.crystalbound." + contract.what()), where);
			case CULT -> Component.translatable("contract.crystalbound.cult.text", where);
			case ALPHA -> contract.bounty() ? Component.translatable("contract.crystalbound.bounty.text", entity(contract.what()), Component.translatable("quirk.crystalbound." + contract.extra().split("/")[1]), where)
					: Component.translatable("contract.crystalbound.alpha.text", entity(contract.what()), contract.level(), where);
			case BOSS -> Component.translatable("contract.crystalbound.boss.text", contract.level(), Component.translatable("condition.crystalbound." + contract.extra()));
		};
	}

	private static Component reward(Contract contract) {
		return Component.translatable("screen.crystalbound.contracts.reward", contract.kind().emeralds, contract.renown());
	}

	private static Component progress(ServerPlayer player, Contract contract) {
		int have = contract.kind() == Kind.SUPPLY ? Math.min(contract.needed(), player.getInventory().countItem(ModItems.byName(contract.what()))) : contract.have();
		return Component.translatable("screen.crystalbound.contracts.progress", have, contract.needed());
	}

	/** Monsters below this level are no challenge and do not count. */
	private static int least(Contract contract) {
		return Math.max(1, contract.level() - 5);
	}

	// ---- taking, dropping and handing in ----

	/** Also used by the tests. */
	public static boolean accept(ServerPlayer player, Contract contract) {
		if (slots(player) <= 0) {
			return false;
		}
		Book book = book(player);
		List<Contract> running = new ArrayList<>(book.running);
		running.add(contract);
		List<String> taken = new ArrayList<>(book.taken);
		String today = Guild.today(player) + "/";
		taken.removeIf(id -> !id.startsWith(today));
		taken.add(contract.id());
		long day = Guild.today(player);
		player.setAttached(BOOK, new Book(List.copyOf(running), List.copyOf(taken), book.blocked.stream().filter(blocked -> blocked == day).toList()));
		if (contract.kind() == Kind.SURVEY) {
			player.getInventory().placeItemBackInInventory(new ItemStack(CityItems.SIGNAL_FLARE));
		}
		player.level().playSound(null, player, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 1, 1);
		return true;
	}

	private static boolean drop(ServerPlayer player, String id) {
		Book book = book(player);
		List<Long> blocked = new ArrayList<>(book.blocked);
		blocked.add(Guild.today(player));
		player.setAttached(BOOK, new Book(book.running.stream().filter(contract -> !contract.id().equals(id)).toList(), book.taken, List.copyOf(blocked)));
		return true;
	}

	/** Supplies are only taken where they are needed, everything else on every board. */
	private static boolean isReady(ServerPlayer player, Contract contract, City city, Hamlet hamlet) {
		return switch (contract.kind()) {
			case SUPPLY -> (contract.hamlet() == 0 ? city != null && city.id.equals(contract.extra()) : hamlet != null && hamlet.key() == contract.hamlet())
					&& player.getInventory().countItem(ModItems.byName(contract.what())) >= contract.needed();
			case CULT -> contract.isDone() && player.getInventory().contains(Contracts::isCultBanner);
			default -> contract.isDone();
		};
	}

	/** The banner that hangs in the camps. */
	public static boolean isCultBanner(ItemStack stack) {
		return stack.is(Items.BLUE_BANNER) && stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers().size() == 4;
	}

	private static void take(ServerPlayer player, Predicate<ItemStack> which, int count) {
		player.getInventory().clearOrCountMatchingItems(which, count, player.inventoryMenu.getCraftSlots());
	}

	private static boolean hand(ServerPlayer player, String id, City city, Hamlet hamlet) {
		Contract contract = book(player).running.stream().filter(each -> each.id().equals(id)).findFirst().orElse(null);
		if (contract == null || !isReady(player, contract, city, hamlet)) {
			return false;
		}
		if (contract.kind() == Kind.SUPPLY) {
			Item part = ModItems.byName(contract.what());
			take(player, stack -> stack.is(part), contract.needed());
			// Whoever shares it has brought the parts together with this player.
			change(player.level().getServer(), id, player, shared -> shared.with(shared.needed()));
		} else if (contract.kind() == Kind.CULT) {
			take(player, Contracts::isCultBanner, 1);
		}
		pay(player, contract);
		return true;
	}

	/** Also used by the tests. */
	public static void pay(ServerPlayer player, Contract contract) {
		Book book = book(player);
		player.setAttached(BOOK, new Book(book.running.stream().filter(each -> !each.id().equals(contract.id())).toList(), book.taken, book.blocked));
		player.getInventory().placeItemBackInInventory(new ItemStack(Items.EMERALD, contract.kind().emeralds));
		player.sendSystemMessage(Component.translatable("message.crystalbound.contract.paid", name(contract), contract.kind().emeralds, contract.renown()));
		Standing.addRenown(player, contract.renown());
		player.level().playSound(null, player, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
		if (contract.hamlet() != 0) {
			Hamlets.finished(player.level().getServer().overworld(), contract.hamlet());
		}
	}

	// ---- what counts ----

	/** Changes the contract for everybody who shares it. {@code except} may be null. */
	private static void change(MinecraftServer server, String id, ServerPlayer except, UnaryOperator<Contract> next) {
		for (ServerPlayer member : members(server, id)) {
			if (member == except) {
				continue;
			}
			Book book = book(member);
			List<Contract> running = new ArrayList<>(book.running);
			for (int i = 0; i < running.size(); i++) {
				Contract before = running.get(i);
				if (!before.id().equals(id)) {
					continue;
				}
				Contract after = next.apply(before);
				running.set(i, after);
				if (after.isDone() && !before.isDone()) {
					member.sendSystemMessage(Component.translatable("message.crystalbound.contract." + (after.kind() == Kind.CULT ? "banner" : "done"), name(after)));
					member.level().playSound(null, member, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1, 1.4F);
				} else if (after.have() != before.have()) {
					member.sendOverlayMessage(Component.translatable("message.crystalbound.contract.progress", name(after), after.have(), after.needed()));
				}
			}
			member.setAttached(BOOK, new Book(List.copyOf(running), book.taken, book.blocked));
		}
	}

	/** Moves a contract of this player and of everybody who shares it. */
	static void progress(ServerPlayer player, Predicate<Contract> which, UnaryOperator<Contract> next) {
		for (Contract contract : book(player).running) {
			if (!contract.isDone() && which.test(contract)) {
				change(player.level().getServer(), contract.id(), null, next);
			}
		}
	}

	private static void killed(ServerPlayer player, LivingEntity victim) {
		if (!(victim instanceof PalEntity pal)) {
			return;
		}
		String species = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).getPath();
		progress(player, contract -> contract.kind() == Kind.HUNT && contract.what().equals(species) && pal.palLevel() >= least(contract), contract -> contract.with(contract.have() + 1));
		String wanted = victim.getAttached(WANTED);
		if (wanted != null) {
			LAIRS.remove(wanted);
			progress(player, contract -> contract.id().equals(wanted), contract -> contract.with(1));
		}
	}

	/** The last one of a camp has fallen. */
	public static void cleared(ServerLevel level, CampKey camp) {
		BlockPos start = net.minecraft.world.level.ChunkPos.unpack(camp.chunk()).getMiddleBlockPosition(64);
		for (ServerPlayer player : level.players()) {
			if (player.blockPosition().distSqr(start.atY(player.getBlockY())) < CAMP_REACH * CAMP_REACH) {
				progress(player, contract -> contract.kind() == Kind.CULT, contract -> contract.with(1));
				if (camp.kind().large) {
					Exams.clearedLargeCamp(player);
				}
			}
		}
	}

	/** Somebody has lit a signal. It counts in the right biome. */
	public static void signal(ServerPlayer player) {
		String biome = player.level().getBiome(player.blockPosition()).unwrapKey().map(key -> key.identifier().toString()).orElse("");
		progress(player, contract -> contract.kind() == Kind.SURVEY && contract.what().equals(biome), contract -> contract.with(1));
	}

	// ---- on the way ----

	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 13) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!player.isAlive() || player.isSpectator() || player.level().dimension() != Level.OVERWORLD) {
				continue;
			}
			for (Contract contract : book(player).running) {
				if (contract.isDone()) {
					continue;
				}
				if (contract.kind() == Kind.CULT && contract.goal().isEmpty()) {
					Optional<BlockPos> camp = Guild.nearestCamp(player.level(), player);
					if (camp != null && camp.isPresent()) {
						change(server, contract.id(), null, same -> same.at(camp.get()));
					}
				} else if (contract.kind() == Kind.ALPHA) {
					lair(player, contract);
				}
			}
		}
	}

	private static void lair(ServerPlayer player, Contract contract) {
		BlockPos goal = contract.goal().orElse(player.blockPosition());
		if (Math.hypot(goal.getX() - player.getX(), goal.getZ() - player.getZ()) > LAIR) {
			return;
		}
		UUID known = LAIRS.get(contract.id());
		if (known != null && player.level().getEntity(known) instanceof Entity alpha && alpha.isAlive()) {
			return;
		}
		PalEntity alpha = Alphas.appear(player.level(), player, BuiltInRegistries.ENTITY_TYPE.getValue(Crystalbound.id(contract.what())), 24, 40);
		if (alpha == null) {
			return;
		}
		String[] extra = contract.extra().split("/");
		alpha.enrage();
		alpha.setPalLevel(contract.level());
		alpha.setAttached(WANTED, contract.id());
		alpha.setCustomName(Component.literal(extra[0]).withStyle(style -> style.withColor(contract.bounty() ? 0xFFC83C : 0xF08070)));
		alpha.setPersistenceRequired();
		if (contract.bounty()) {
			Quirks.give(alpha, extra[1]);
		}
		alpha.setTarget(player);
		LAIRS.put(contract.id(), alpha.getUUID());
		player.sendSystemMessage(Component.translatable("message.crystalbound.contract.alpha", extra[0], TrailItem.way(player, alpha.position())));
		player.level().playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.7F, 0.7F);
	}

	/** Where to go for a contract right now, or null. */
	private static Vec3 target(ServerPlayer player, Contract contract) {
		if (contract.isDone()) {
			return Vec3.atCenterOf(Cities.nearest(player.blockPosition()).center());
		}
		UUID alpha = LAIRS.get(contract.id());
		if (alpha != null && player.level().getEntity(alpha) instanceof Entity there) {
			return there.position();
		}
		if (contract.kind() == Kind.ESCORT && contract.have() > 0) {
			return Vec3.atCenterOf(Cities.site(City.valueOf(contract.what().toUpperCase(java.util.Locale.ROOT))).center());
		}
		return (contract.kind() == Kind.ESCORT ? Hamlets.stop(player.level(), contract.hamlet()) : java.util.Optional.<BlockPos>empty()).or(contract::goal).map(Vec3::atCenterOf).orElse(null);
	}

	/** The horn of a hunter answers with the way to the nearest target. */
	public static void point(ServerPlayer player) {
		Contract best = null;
		Vec3 goal = null;
		for (Contract contract : book(player).running) {
			Vec3 at = player.level().dimension() == Level.OVERWORLD ? target(player, contract) : null;
			if (at != null && (goal == null || at.distanceToSqr(player.position()) < goal.distanceToSqr(player.position()))) {
				best = contract;
				goal = at;
			}
		}
		if (best == null) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.contract.no_target"));
			return;
		}
		player.sendSystemMessage(Component.translatable("message.crystalbound.contract.target", name(best), TrailItem.distance(player, goal), TrailItem.way(player, goal)));
		Vec3 step = goal.subtract(player.position()).multiply(1, 0, 1).normalize();
		for (int i = 2; i < 24; i++) {
			Vec3 at = player.position().add(step.scale(i));
			player.level().sendParticles(player, ParticleTypes.END_ROD, true, false, at.x, at.y + 1.2, at.z, 2, 0.05, 0.05, 0.05, 0.005);
		}
	}
}
