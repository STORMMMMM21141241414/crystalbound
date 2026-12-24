package io.github.crystalbound.place;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** A place while somebody is near it. */
final class Site {
	/** Marks everybody who belongs to a place. */
	static final String TAG = "crystalbound.place:";
	/** Somebody of a place who cannot be found for so many ticks is gone, as all monsters in a peaceful world. */
	private static final int MISSING = 200;

	final ServerLevel level;
	final PlacePiece piece;
	final String key;
	final List<ServerPlayer> players = new ArrayList<>();
	/** Who has read what there is to do here. */
	final Set<UUID> greeted = new HashSet<>();
	private final Map<UUID, Integer> missing = new HashMap<>();
	private ServerBossEvent bar;
	/** Ticks until the next step of something, each kind uses it in its own way. */
	int wait;
	/** Most enemies at once, for the bar. */
	int total;
	boolean searching;
	PlaceMaps.Mark goal;
	/** Where the ceiling is about to come down. */
	BlockPos falling;

	Site(ServerLevel level, PlacePiece piece) {
		this.level = level;
		this.piece = piece;
		key = piece.key();
	}

	PlaceState state() {
		return PlaceState.of(level, key);
	}

	void save(PlaceState state) {
		state.save(level, key);
	}

	/** Everybody who still has to fall and is loaded. Whoever has disappeared is taken off the list. */
	List<Mob> mobs(int passed) {
		List<Mob> here = new ArrayList<>();
		for (UUID id : state().mobs()) {
			if (level.getEntity(id) instanceof Mob mob && mob.isAlive()) {
				missing.remove(id);
				here.add(mob);
			} else if (missing.merge(id, passed, Integer::sum) > MISSING) {
				missing.remove(id);
				save(state().without(id));
			}
		}
		return here;
	}

	/** At the nearest free place, and never forgotten by the game. Its level comes from the place as for everybody else. */
	<T extends Mob> T appear(EntityType<T> type, BlockPos wanted, Component name) {
		T mob = type.create(level, EntitySpawnReason.STRUCTURE);
		BlockPos at = free(type, wanted);
		mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
		mob.setPersistenceRequired();
		mob.setCanPickUpLoot(false);
		mob.addTag(TAG + key);
		if (name != null) {
			mob.setCustomName(name);
		}
		return mob;
	}

	private BlockPos free(EntityType<?> type, BlockPos wanted) {
		BlockPos best = wanted;
		double least = Double.MAX_VALUE;
		for (BlockPos at : BlockPos.betweenClosed(wanted.offset(-3, -3, -3), wanted.offset(3, 3, 3))) {
			double far = at.distSqr(wanted);
			if (far < least && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) && level.noCollision(type.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))) {
				least = far;
				best = at.immutable();
			}
		}
		return best;
	}

	void bar(Component name, BossEvent.BossBarColor color, double progress) {
		if (bar == null) {
			bar = new ServerBossEvent(UUID.randomUUID(), name, color, BossEvent.BossBarOverlay.PROGRESS);
		}
		bar.setName(name);
		bar.setProgress((float) Math.clamp(progress, 0, 1));
		List.copyOf(bar.getPlayers()).stream().filter(player -> !players.contains(player)).forEach(bar::removePlayer);
		players.forEach(bar::addPlayer);
	}

	void noBar() {
		if (bar != null) {
			bar.removeAllPlayers();
			bar = null;
		}
	}

	/** A line above the hotbar for everybody here. */
	void say(String text, Object... values) {
		players.forEach(player -> player.sendOverlayMessage(Component.translatable("message.crystalbound.place." + text, values)));
	}

	List<ServerPlayer> within(BlockPos pos, double distance) {
		return players.stream().filter(player -> player.position().closerThan(Vec3.atBottomCenterOf(pos), distance)).toList();
	}
}
