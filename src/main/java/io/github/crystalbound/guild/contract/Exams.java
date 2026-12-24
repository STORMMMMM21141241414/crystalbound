package io.github.crystalbound.guild.contract;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Progression;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CityItems;
import io.github.crystalbound.city.life.Statues;
import io.github.crystalbound.city.shop.Counter;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryText;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The tests for the ranks of the guild. Each hall holds one of them, the last one every hall. */
public final class Exams {
	/** The test a player is taking outside the halls. */
	private static final AttachmentType<Rank> RUNNING = AttachmentRegistry.create(Crystalbound.id("rank_test"), b -> b.persistent(Rank.CODEC).copyOnDeath());
	/** Everybody sees who is a master. */
	public static final AttachmentType<Boolean> MASTER = AttachmentRegistry.create(Crystalbound.id("master_hunter"), b -> b.persistent(Codec.BOOL).copyOnDeath().syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));
	/** Who has hurt an Alpha together with somebody else does not pass. */
	private static final Map<UUID, UUID> HUNTERS = new HashMap<>();
	private static final UUID SEVERAL = new UUID(0, 0);

	private Exams() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
			if (victim instanceof PalEntity pal && pal.species().alpha() && source.getEntity() != null) {
				HUNTERS.merge(victim.getUUID(), source.getEntity().getUUID(), (a, b) -> a.equals(b) ? a : SEVERAL);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
			if (victim instanceof PalEntity pal && pal.species().alpha()) {
				UUID hunter = HUNTERS.remove(victim.getUUID());
				if (source.getEntity() instanceof ServerPlayer player && player.getAttached(RUNNING) == Rank.TRACKER) {
					if (player.getUUID().equals(hunter)) {
						pass(player, Rank.TRACKER);
					} else {
						player.sendSystemMessage(Component.translatable("message.crystalbound.rank.not_alone"));
					}
				}
			}
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> HUNTERS.clear());
	}

	static void clearedLargeCamp(ServerPlayer player) {
		if (player.getAttached(RUNNING) == Rank.HUNTER) {
			pass(player, Rank.HUNTER);
		}
	}

	/** Where the test for a rank is held. */
	private static boolean holds(City city, Rank rank) {
		return rank == Rank.MASTER || city == switch (rank) {
			case TRACKER -> City.CAIRNHOLD;
			case HUNTER -> City.THORNWALL;
			default -> City.BELLMERE;
		};
	}

	public static Counter.Page page(ServerPlayer player, City city) {
		Standing standing = Standing.of(player);
		Counter.Page page = new Counter.Page(Component.translatable("screen.crystalbound.ranks"),
				Component.translatable("screen.crystalbound.ranks.text", Component.translatable("rank.crystalbound." + standing.rank().id()), standing.renown(), Progression.get(player).level()), true);
		for (Rank rank : Rank.values()) {
			if (rank == Rank.NOVICE) {
				continue;
			}
			boolean has = standing.rank().isAtLeast(rank);
			String problem = has ? "done" : standing.rank().next() != rank ? "before" : standing.renown() < rank.renown || Progression.get(player).level() < rank.level ? "not_yet"
					: player.getAttached(RUNNING) == rank ? "running" : !holds(city, rank) ? "elsewhere" : null;
			ItemStack icon = new ItemStack(switch (rank) {
				case TRACKER -> Items.LEATHER_BOOTS;
				case HUNTER -> CityItems.HUNTERS_HORN;
				case VETERAN -> Items.CLOCK;
				default -> CityItems.GOLDEN_CLOAK;
			});
			page.add(new Counter.Offer(icon, Component.translatable("rank.crystalbound." + rank.id()), Component.translatable("rank.crystalbound." + rank.id() + ".test", rank.renown, rank.level),
					Component.translatable("screen.crystalbound.ranks." + (problem == null ? "start" : problem)), ItemStack.EMPTY, problem == null), who -> begin(who, rank));
		}
		return page;
	}

	private static boolean begin(ServerPlayer player, Rank rank) {
		if (rank == Rank.TRACKER || rank == Rank.HUNTER) {
			player.setAttached(RUNNING, rank);
			player.sendSystemMessage(Component.translatable("message.crystalbound.rank.begin." + rank.id()));
			return true;
		}
		// The strongest ones this player has beaten.
		List<StoryBoss> bosses = Trials.beaten(player).stream().sorted(Comparator.comparingInt((StoryBoss boss) -> boss.level).reversed()).limit(rank == Rank.MASTER ? 3 : 1).toList();
		if (bosses.size() < (rank == Rank.MASTER ? 3 : 1)) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.rank.no_boss"));
			return false;
		}
		return Trials.begin(player, bosses, won -> {
			if (won) {
				pass(player, rank);
			}
		});
	}

	/** Also used by the tests. */
	public static void pass(ServerPlayer player, Rank rank) {
		player.removeAttached(RUNNING);
		Standing.promote(player, rank);
		StoryText.show(List.of(player), StoryText.Kind.PLACE, 0xE8C060, Component.translatable("rank.crystalbound." + rank.id()), Component.translatable("rank.crystalbound." + rank.id() + ".gift"));
		player.level().playSound(null, player, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 1);
		if (rank == Rank.HUNTER) {
			player.getInventory().placeItemBackInInventory(new ItemStack(CityItems.HUNTERS_HORN));
		} else if (rank == Rank.MASTER) {
			player.getInventory().placeItemBackInInventory(new ItemStack(CityItems.GOLDEN_CLOAK));
			player.setAttached(MASTER, true);
			Statues.add(player);
		}
	}
}
