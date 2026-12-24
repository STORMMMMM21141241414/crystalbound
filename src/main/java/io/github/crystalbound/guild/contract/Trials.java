package io.github.crystalbound.guild.contract;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.city.shop.Counter;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Fights a beaten boss once more in its own arena, against the clock. There is no loot and no experience, and nobody dies in a trial:
 * whoever would fall is brought back to the city.
 */
public final class Trials {
	private static final int TRAVEL = 60;
	private static final int REST = 100;
	/** Best times in ticks, by boss. */
	private static final AttachmentType<Map<String, Integer>> BEST = AttachmentRegistry.create(Crystalbound.id("trial_times"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).copyOnDeath());

	private static final class Trial {
		private final List<StoryBoss> bosses;
		private final ServerLevel home;
		private final Vec3 start;
		private final float yaw;
		/** Called at the end with whether all of them were beaten. */
		private final Consumer<Boolean> end;
		private int round;
		private int wait = TRAVEL;
		private int ticks;
		private Boss boss;
		private boolean over;

		private Trial(ServerPlayer player, List<StoryBoss> bosses, Consumer<Boolean> end) {
			this.bosses = bosses;
			this.home = player.level();
			this.start = player.position();
			this.yaw = player.getYRot();
			this.end = end;
		}

		private StoryBoss now() {
			return bosses.get(round);
		}
	}

	private static final Map<UUID, Trial> TRIALS = new HashMap<>();
	/** Whose arena stands where. */
	private static final Map<StoryBoss, ArenaSite> ARENAS = new EnumMap<>(StoryBoss.class);

	private Trials() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> Map.copyOf(TRIALS).forEach((id, trial) -> tick(server, id, trial)));
		ServerLivingEntityEvents.ALLOW_DEATH.register((victim, source, amount) -> {
			if (!(victim instanceof ServerPlayer player) || !TRIALS.containsKey(player.getUUID())) {
				return true;
			}
			player.setHealth(player.getMaxHealth());
			lose(player, "fallen");
			return false;
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TRIALS.clear();
			ARENAS.clear();
		});
	}

	/** Seconds to beat this boss again. */
	static int limit(StoryBoss boss) {
		return 300 + boss.level * 6;
	}

	/** The arena in which somebody has already beaten this boss, or null. */
	static ArenaSite arena(ServerLevel level, StoryBoss boss) {
		if (!ARENAS.containsKey(boss)) {
			for (BlockPos center : level.getAttachedOrElse(ModAttachments.ARENAS, Map.<BlockPos, Cosmos.Rest>of()).keySet()) {
				ArenaSite site = level.getChunk(center).getAttached(ModAttachments.ARENA);
				if (site != null) {
					ARENAS.put(site.boss(), site);
				}
			}
		}
		return ARENAS.get(boss);
	}

	/** Beaten by this player, in an arena that is known. */
	static List<StoryBoss> beaten(ServerPlayer player) {
		return java.util.Arrays.stream(StoryBoss.values()).filter(boss -> boss.kind() != null && Story.progress(player).hasBeaten(boss) && arena(player.level().getServer().overworld(), boss) != null).toList();
	}

	// ---- the master of the arena in Thornwall ----
	public static Counter.Page page(ServerPlayer player) {
		Counter.Page page = Counter.Page.of("arena");
		for (StoryBoss boss : beaten(player)) {
			Integer best = player.getAttachedOrElse(BEST, Map.of()).get(boss.id());
			page.add(new Counter.Offer(new ItemStack(Items.CLOCK), Guild.name(boss), Component.translatable("screen.crystalbound.shop.arena.trial", limit(boss) / 60, limit(boss) % 60),
					best == null ? Component.translatable("screen.crystalbound.shop.arena.never") : time(best), ItemStack.EMPTY, true), who -> begin(who, List.of(boss), won -> {
					}));
		}
		return page;
	}

	private static Component time(int ticks) {
		return Component.literal(String.format(java.util.Locale.ROOT, "%d:%02d", ticks / 1200, ticks / 20 % 60));
	}

	/** Also the test of a Veteran and, with three of them, the one of a Master. */
	static boolean begin(ServerPlayer player, List<StoryBoss> bosses, Consumer<Boolean> end) {
		if (TRIALS.containsKey(player.getUUID()) || bosses.isEmpty() || Guild.isInFight(player)) {
			return false;
		}
		if (player.level().getDifficulty() == Difficulty.PEACEFUL) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.arena.peaceful"));
			return false;
		}
		Trial trial = new Trial(player, bosses, end);
		TRIALS.put(player.getUUID(), trial);
		prepare(player, trial);
		Counter.close(player);
		return true;
	}

	private static void prepare(ServerPlayer player, Trial trial) {
		ServerLevel level = player.level().getServer().overworld();
		level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(arena(level, trial.now()).center()), 5);
		player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, TRAVEL + 20, 0, false, false));
		player.sendOverlayMessage(Component.translatable("message.crystalbound.trial.leaving", Guild.name(trial.now())));
		trial.wait = TRAVEL;
	}

	private static void tick(MinecraftServer server, UUID id, Trial trial) {
		ServerPlayer player = server.getPlayerList().getPlayer(id);
		if (player == null) {
			TRIALS.remove(id);
			if (trial.boss != null) {
				trial.boss.discard();
			}
			return;
		}
		if (trial.wait > 0) {
			if (--trial.wait == 0) {
				if (trial.over) {
					TRIALS.remove(id);
					player.teleportTo(trial.home, trial.start.x, trial.start.y, trial.start.z, java.util.Set.of(), trial.yaw, 0, true);
					player.resetFallDistance();
				} else {
					enter(player, trial);
				}
			}
			return;
		}
		if (trial.boss == null) {
			return;
		}
		trial.ticks++;
		int rest = limit(trial.now()) * 20 - trial.ticks;
		if (rest <= 0) {
			lose(player, "too_slow");
		} else if (trial.boss.isRemoved() || !arena(server.overworld(), trial.now()).contains(player.position()) && trial.ticks > 40) {
			lose(player, "left");
		} else if (rest % 20 == 0) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.trial.time", time(rest)));
		}
	}

	private static void enter(ServerPlayer player, Trial trial) {
		ServerLevel level = player.level().getServer().overworld();
		ArenaSite site = arena(level, trial.now());
		Boss old = Cosmos.fighting(level, site);
		if (old != null) {
			old.discard();
		}
		trial.boss = Cosmos.awaken(level, site);
		trial.ticks = 0;
		Vec3 edge = site.middle().add(0, 0, Cosmos.EDGE - 6);
		double y = level.noCollision(player.getDimensions(player.getPose()).makeBoundingBox(edge)) ? edge.y : level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) edge.x, (int) edge.z);
		player.teleportTo(level, edge.x, y, edge.z, java.util.Set.of(), 180, 0, true);
		player.resetFallDistance();
	}

	/** Whether this boss is there for a trial. Then it leaves nothing. */
	public static boolean isTrial(Boss boss) {
		return TRIALS.values().stream().anyMatch(trial -> trial.boss == boss);
	}

	/** The last blow in a trial. The boss vanishes without falling, because it was never really back. */
	public static void won(Boss boss) {
		for (Map.Entry<UUID, Trial> entry : TRIALS.entrySet()) {
			Trial trial = entry.getValue();
			if (trial.boss != boss) {
				continue;
			}
			ServerPlayer player = boss.level().getServer().getPlayerList().getPlayer(entry.getKey());
			ServerLevel level = (ServerLevel) boss.level();
			Fights.won(boss, player == null ? List.of() : List.of(player));
			level.sendParticles(ParticleTypes.END_ROD, true, true, boss.getX(), boss.getY() + 2, boss.getZ(), 160, 1.5, 2, 1.5, 0.2);
			level.playSound(null, boss, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 4, 0.7F);
			boss.discard();
			trial.boss = null;
			if (player == null) {
				return;
			}
			Map<String, Integer> best = new HashMap<>(player.getAttachedOrElse(BEST, Map.of()));
			boolean record = best.merge(trial.now().id(), trial.ticks, Math::min) == trial.ticks;
			player.setAttached(BEST, Map.copyOf(best));
			player.sendSystemMessage(Component.translatable("message.crystalbound.trial." + (record ? "record" : "won"), Guild.name(trial.now()), time(trial.ticks)));
			if (++trial.round < trial.bosses.size()) {
				player.setHealth(player.getMaxHealth());
				prepare(player, trial);
			} else {
				trial.over = true;
				trial.wait = REST;
				trial.end.accept(true);
			}
			return;
		}
	}

	private static void lose(ServerPlayer player, String why) {
		Trial trial = TRIALS.get(player.getUUID());
		if (trial.over) {
			return;
		}
		if (trial.boss != null) {
			trial.boss.discard();
			trial.boss = null;
		}
		player.sendSystemMessage(Component.translatable("message.crystalbound.trial." + why));
		player.clearFire();
		trial.over = true;
		trial.wait = 20;
		trial.end.accept(false);
	}

	/** For the tests. */
	public static Boss boss(ServerPlayer player) {
		Trial trial = TRIALS.get(player.getUUID());
		return trial == null ? null : trial.boss;
	}
}
