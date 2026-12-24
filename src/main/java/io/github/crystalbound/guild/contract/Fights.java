package io.github.crystalbound.guild.contract;

import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.story.StoryBoss;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ShieldItem;

/** Watches how players fight a boss, because a contract may ask for more than a win. */
public final class Fights {
	static final int QUICK = 20 * 60 * 6;

	private static final class Watch {
		/** By boss: when this player first hurt it. */
		private final Map<UUID, Long> began = new HashMap<>();
		private long shield = -1;
		private long ability = -1;
		private long low = -1;
	}

	private static final Map<UUID, Watch> WATCHES = new HashMap<>();

	private Fights() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
			if (victim instanceof Boss boss && source.getEntity() instanceof ServerPlayer player) {
				watch(player).began.putIfAbsent(boss.getUUID(), player.level().getGameTime());
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
			if (victim instanceof Boss boss) {
				won(boss, boss.fight().participants());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Watch watch = WATCHES.get(player.getUUID());
				if (watch == null) {
					continue;
				}
				long now = player.level().getGameTime();
				if (player.isUsingItem() && player.getUseItem().getItem() instanceof ShieldItem) {
					watch.shield = now;
				}
				if (player.getHealth() < player.getMaxHealth() / 2) {
					watch.low = now;
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WATCHES.clear());
	}

	private static Watch watch(ServerPlayer player) {
		return WATCHES.computeIfAbsent(player.getUUID(), id -> new Watch());
	}

	public static void usedAbility(ServerPlayer player) {
		if (WATCHES.containsKey(player.getUUID())) {
			watch(player).ability = player.level().getGameTime();
		}
	}

	/** In its arena or in a trial. */
	static void won(Boss boss, List<ServerPlayer> fighters) {
		StoryBoss story = StoryBoss.of(boss.bossKind());
		if (story == null) {
			return;
		}
		for (ServerPlayer player : fighters) {
			Watch watch = watch(player);
			Long began = watch.began.remove(boss.getUUID());
			if (began != null) {
				Contracts.progress(player, contract -> contract.kind() == Contract.Kind.BOSS && contract.what().equals(story.id()) && holds(player, watch, began, contract.extra()), contract -> contract.with(1));
			}
		}
	}

	private static boolean holds(ServerPlayer player, Watch watch, long began, String condition) {
		return switch (condition) {
			case "no_shield" -> watch.shield < began;
			case "no_ability" -> watch.ability < began;
			case "steady" -> watch.low < began;
			case "quick" -> player.level().getGameTime() - began <= QUICK;
			default -> true;
		};
	}
}
