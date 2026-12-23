package io.github.crystalbound.story;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.story.last.LastTemple;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The dimension between the stars. The twelve arenas lie in it side by side, far apart from each other. */
public final class Cosmos {
	public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, Crystalbound.id("cosmos"));
	/** Height of the feet of whoever stands in an arena. */
	public static final int FLOOR = 100;
	/** About 100 blocks across. Whoever fights comes no further than {@link #EDGE}. */
	public static final int RADIUS = 50;
	public static final int EDGE = 42;
	static final int APART = 2048;
	/** So far below the arena somebody who has fallen is put back. */
	private static final int DEPTH = 24;
	private static final float FALL_DAMAGE = 4;
	/** Nobody waits longer than this in an arena without a boss. */
	private static final int LONELY = 100;
	private static final Map<UUID, Integer> ALONE = new HashMap<>();

	private Cosmos() {
	}

	static void register() {
		Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Crystalbound.id("cosmos"), CosmosGenerator.CODEC);
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> !isProtected(level, player) && (player.isCreative() || !LastTemple.isProtected(level, pos)));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel level = server.getLevel(LEVEL);
			if (level != null) {
				List.copyOf(level.players()).forEach(player -> tick(level, player));
			}
		});
	}

	public static boolean is(Level level) {
		return level.dimension() == LEVEL;
	}

	/** On the ground in the middle of its arena. */
	public static Vec3 center(StoryBoss boss) {
		return new Vec3(boss.ordinal() * APART + 0.5, FLOOR, 0.5);
	}

	/** The arena closest to a place. */
	public static StoryBoss arena(double x) {
		return StoryBoss.values()[Math.clamp(Math.round(x / APART), 0, StoryBoss.values().length - 1)];
	}

	/** Whether the fight for this boss is running. */
	public static Boss fighting(ServerLevel cosmos, StoryBoss boss) {
		return cosmos.getEntitiesOfClass(Boss.class, AABB.ofSize(center(boss), RADIUS * 4, 200, RADIUS * 4), b -> StoryBoss.of(b.bossKind()) == boss)
				.stream().findFirst().orElse(null);
	}

	/** Nothing can be built or broken here. */
	public static boolean isProtected(Level level, Player player) {
		return is(level) && !player.isCreative();
	}

	private static void tick(ServerLevel level, ServerPlayer player) {
		if (player.isSpectator() || !player.isAlive()) {
			return;
		}
		StoryBoss boss = arena(player.getX());
		Vec3 center = center(boss);
		if (player.getY() < FLOOR - DEPTH) {
			fallen(level, player, center);
		}
		if (player.isCreative()) {
			return;
		}
		Boss enemy = fighting(level, boss);
		boolean open = enemy != null || level.getBlockState(light(boss)).is(ModBlocks.COSMOS_LIGHT);
		int waited = open ? 0 : ALONE.getOrDefault(player.getUUID(), 0) + 1;
		if (waited > LONELY) {
			ALONE.remove(player.getUUID());
			home(player);
		} else {
			ALONE.put(player.getUUID(), waited);
		}
	}

	/** Never deadly: whoever falls comes back to the edge. */
	private static void fallen(ServerLevel level, ServerPlayer player, Vec3 center) {
		Vec3 out = player.position().subtract(center).multiply(1, 0, 1);
		Vec3 edge = center.add((out.lengthSqr() < 1 ? new Vec3(0, 0, 1) : out.normalize()).scale(EDGE - 2));
		player.teleport(new TeleportTransition(level, edge.add(0, 0.2, 0), Vec3.ZERO, yawTo(edge, center), 0, TeleportTransition.DO_NOTHING));
		player.resetFallDistance();
		if (!player.isCreative()) {
			player.invulnerableTime = 0;
			player.hurtServer(level, player.damageSources().generic(), Math.min(FALL_DAMAGE, player.getHealth() - 1));
		}
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, edge.x, edge.y + 1, edge.z, 40, 0.3, 0.8, 0.3, 0.05);
		level.playSound(null, player, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.7F);
	}

	static float yawTo(Vec3 from, Vec3 to) {
		return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
	}

	// ---- the way back ----
	private static BlockPos light(StoryBoss boss) {
		return BlockPos.containing(center(boss));
	}

	/** After the win a light in the middle leads back to the altar. */
	public static void openLight(ServerLevel level, StoryBoss boss) {
		level.setBlockAndUpdate(light(boss), ModBlocks.COSMOS_LIGHT.defaultBlockState());
		Vec3 at = center(boss);
		level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y + 1, at.z, 80, 0.3, 1.5, 0.3, 0.15);
		level.playSound(null, light(boss), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 4, 0.8F);
	}

	static void closeLight(ServerLevel level, StoryBoss boss) {
		if (level.getBlockState(light(boss)).is(ModBlocks.COSMOS_LIGHT)) {
			level.removeBlock(light(boss), false);
		}
	}

	/** Back to the altar, or to the point of respawn if nobody knows it. */
	public static void home(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		GlobalPos altar = player.removeAttached(ModAttachments.ALTAR);
		ServerLevel level = altar == null ? null : server.getLevel(altar.dimension());
		if (level == null) {
			player.teleport(player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING));
		} else {
			player.teleport(new TeleportTransition(level, Vec3.atBottomCenterOf(altar.pos()), Vec3.ZERO, player.getYRot(), 0, TeleportTransition.PLAY_PORTAL_SOUND));
		}
		player.resetFallDistance();
	}
}
