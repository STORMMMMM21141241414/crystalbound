package io.github.crystalbound.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.boss.ArenaWatch;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.story.arena.StoryArena;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.last.StarGateBlock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The arenas of the story below the temples. Its boss stands there in the dark, and whoever enters awakens it, and the gate stays closed until one side has lost. */
public final class Cosmos {
	/** Whoever fights comes no further than this from the middle. */
	public static final int EDGE = 42;
	/** So far below the arena somebody who has fallen is put back. */
	private static final int DEPTH = 24;
	private static final float FALL_DAMAGE = 4;
	private static final int DAY = 24000;
	/** So long a beaten boss does not come back. */
	public static final int REST = 3 * DAY;
	/** For everybody who is in an arena or on the way to it: what was told already. */
	private static final Map<UUID, BlockPos> TOLD = new HashMap<>();
	private static final Map<UUID, BlockPos> CALLED = new HashMap<>();

	/** Until when a boss stays away, and in which cycle it was beaten. */
	public record Rest(long until, int cycle) {
		private static final Codec<Rest> ONE = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("until").forGetter(Rest::until),
				Codec.INT.fieldOf("cycle").forGetter(Rest::cycle)).apply(i, Rest::new));
		private record Entry(BlockPos center, Rest rest) {
			private static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("center").forGetter(Entry::center),
					ONE.fieldOf("rest").forGetter(Entry::rest)).apply(i, Entry::new));
		}

		public static final Codec<Map<BlockPos, Rest>> CODEC = Entry.CODEC.listOf().xmap(
				list -> list.stream().collect(java.util.stream.Collectors.toMap(Entry::center, Entry::rest, (a, b) -> b)),
				map -> map.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue())).toList());
	}

	private Cosmos() {
	}

	static void register() {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> player.isCreative() || level instanceof ServerLevel server && io.github.crystalbound.boss.PlacedBlocks.isBuilt(server, pos) || !isProtected(level, pos) && !LastTemple.isProtected(level, pos));
		ServerTickEvents.END_SERVER_TICK.register(server -> List.copyOf(server.overworld().players()).forEach(player -> tick(server.overworld(), player)));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TOLD.clear();
			CALLED.clear();
		});
	}

	// ---- places ----
	/** The arena with parts in the chunk of a place, or null. */
	public static ArenaSite near(Level level, BlockPos pos) {
		if (level.dimension() != Level.OVERWORLD) {
			return null;
		}
		ChunkAccess chunk = level.getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), ChunkStatus.FULL, false);
		return chunk == null ? null : chunk.getAttached(ModAttachments.ARENA);
	}

	/** The arena somebody is in, or null. */
	public static ArenaSite at(Level level, Vec3 pos) {
		ArenaSite site = near(level, BlockPos.containing(pos));
		return site != null && site.contains(pos) ? site : null;
	}

	/** Nothing can be built or broken here. */
	public static boolean isProtected(Level level, BlockPos pos) {
		ArenaSite site = near(level, pos);
		return site != null && site.covers(pos);
	}

	/** The boss that is awake in an arena, or null. */
	public static Boss fighting(ServerLevel level, ArenaSite site) {
		return boss(level, site, false);
	}

	/** The boss that still stands there in the dark, or null. */
	public static Boss waiting(ServerLevel level, ArenaSite site) {
		return boss(level, site, true);
	}

	private static Boss boss(ServerLevel level, ArenaSite site, boolean waiting) {
		return level.getEntitiesOfClass(Boss.class, site.box(), boss -> !boss.isRemoved() && boss.waiting() == waiting && StoryBoss.of(boss.bossKind()) == site.boss()).stream().findFirst().orElse(null);
	}

	// ---- what happens there ----
	private static void tick(ServerLevel level, ServerPlayer player) {
		ArenaSite site = near(level, player.blockPosition());
		Vec3 at = player.position();
		boolean inside = site != null && site.contains(at);
		if (site == null || player.isSpectator() || !player.isAlive() || !inside && !site.onStairs(at)) {
			TOLD.remove(player.getUUID());
			CALLED.remove(player.getUUID());
			return;
		}
		Boss enemy = fighting(level, site);
		boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL;
		if (enemy == null && !peaceful && rest(level, site) == 0 && level.isPositionEntityTicking(site.center()) && waiting(level, site) == null) {
			ready(level, site);
			ArenaWatch.put(level, site.boss().kind(), site.middle(), 0, null);
		}
		if (site.onStairs(at)) {
			if (!player.onGround() && player.getDeltaMovement().y < 0) {
				// The light in the middle carries whoever jumps.
				player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10, 0, true, false));
				player.resetFallDistance();
			}
			if (enemy == null && !peaceful && rest(level, site) == 0 && !site.center().equals(CALLED.put(player.getUUID(), site.center()))) {
				StoryText.show(List.of(player), StoryText.Kind.CALL, 0xCFE8FF, "story.crystalbound.calling");
			}
		}
		if (inside && at.y < site.center().getY() - Math.min(DEPTH, site.depth() - 6)) {
			fallen(level, player, site);
		}
		if (enemy == null && inside && site.distance(at) < EDGE + 2 && !player.isCreative()) {
			long rest = rest(level, site);
			if (!peaceful && rest == 0) {
				enemy = awaken(level, site);
			} else if (!site.center().equals(TOLD.put(player.getUUID(), site.center())) && !isLit(level, site)) {
				player.sendOverlayMessage(peaceful ? Component.translatable("message.crystalbound.arena.peaceful")
						: Component.translatable("message.crystalbound.arena.rests", ModEntities.boss(site.boss().kind()).getDescription(), (rest + DAY - 1) / DAY));
			}
		}
		gate(level, site, enemy == null || enemy.isDeadOrDying());
		if (level.getGameTime() % 20 == 0) {
			// What fell down comes back as well.
			Vec3 edge = site.middle().add(0, 0.5, EDGE - 4);
			level.getEntitiesOfClass(ItemEntity.class, site.box(), item -> item.getY() < site.center().getY() - 8 && item.getDeltaMovement().lengthSqr() < 0.01)
					.forEach(item -> item.teleportTo(edge.x, edge.y, edge.z));
		}
	}

	/** Ticks until its boss comes back, 0 if it waits there. */
	public static long rest(ServerLevel level, ArenaSite site) {
		Rest rest = level.getAttachedOrElse(ModAttachments.ARENAS, Map.<BlockPos, Rest>of()).get(site.center());
		return rest == null || rest.cycle != Story.world(level.getServer()).cycle() ? 0 : Math.max(0, rest.until - level.getGameTime());
	}

	/** Everything a former fight has changed is as it was. */
	private static void ready(ServerLevel level, ArenaSite site) {
		if (isLit(level, site)) {
			level.removeBlock(site.center(), false);
		}
		StoryArena.of(site.boss()).prepare(level, site.middle());
	}

	/** The boss in the middle awakens. */
	public static Boss awaken(ServerLevel level, ArenaSite site) {
		Boss asleep = waiting(level, site);
		if (asleep != null) {
			asleep.wake();
			return asleep;
		}
		Vec3 center = site.middle();
		ready(level, site);
		Boss enemy = ModEntities.boss(site.boss().kind()).create(level, EntitySpawnReason.TRIGGERED);
		enemy.snapTo(center.x, center.y, center.z, 0, 0);
		enemy.enterArena(center, false);
		level.addFreshEntity(enemy);
		return enemy;
	}

	private static void gate(ServerLevel level, ArenaSite site, boolean open) {
		BlockPos corner = site.gate();
		if (!level.isLoaded(corner)) {
			return;
		}
		BlockState now = level.getBlockState(corner);
		if (!now.is(ModBlocks.STAR_GATE) || now.getValue(StarGateBlock.OPEN) == open) {
			return;
		}
		for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(site.gateWide() - 1, site.gateHigh() - 1, 0))) {
			if (level.getBlockState(pos).is(ModBlocks.STAR_GATE)) {
				level.setBlock(pos, now.setValue(StarGateBlock.OPEN, open), Block.UPDATE_CLIENTS);
			}
		}
		level.playSound(null, corner.offset(site.gateWide() / 2, 1, 0), open ? SoundEvents.BEACON_ACTIVATE : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 3, 0.6F);
	}

	/** Never deadly: whoever falls comes back to the edge. */
	private static void fallen(ServerLevel level, ServerPlayer player, ArenaSite site) {
		Vec3 center = site.middle();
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

	// ---- after the win ----
	private static boolean isLit(ServerLevel level, ArenaSite site) {
		return level.getBlockState(site.center()).is(ModBlocks.COSMOS_LIGHT);
	}

	/** The boss stays away for some days, and a light in the middle leads back to the hall. */
	public static void won(ServerLevel level, ArenaSite site) {
		Map<BlockPos, Rest> rests = new HashMap<>(level.getAttachedOrElse(ModAttachments.ARENAS, Map.<BlockPos, Rest>of()));
		rests.put(site.center(), new Rest(level.getGameTime() + REST, Story.world(level.getServer()).cycle()));
		level.setAttached(ModAttachments.ARENAS, Map.copyOf(rests));
		level.setBlockAndUpdate(site.center(), ModBlocks.COSMOS_LIGHT.defaultBlockState());
		Vec3 at = site.middle();
		level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y + 1, at.z, 80, 0.3, 1.5, 0.3, 0.15);
		level.playSound(null, site.center(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 4, 0.8F);
	}

	/** Back to the hall of the temple. */
	static void home(ServerPlayer player) {
		ArenaSite site = near(player.level(), player.blockPosition());
		if (site != null) {
			player.teleport(new TeleportTransition(player.level(), Vec3.atBottomCenterOf(site.exit()), Vec3.ZERO, player.getYRot(), 0, TeleportTransition.PLAY_PORTAL_SOUND));
			player.resetFallDistance();
		}
	}
}
