package io.github.crystalbound.boss;

import io.github.crystalbound.herald.Island;
import io.github.crystalbound.pack.Backpacks;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Cosmos;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Whoever dies in a fight against a boss finds everything in the arena, where somebody can reach it. */
public final class DeathSpot {
	/** Everybody arrives here in the End. */
	public static final Vec3 END = new Vec3(100.5, 49.1, 0.5);
	/** So many blocks away from the water it still looks for a dry place. */
	private static final int DRY = 12;
	/** So far from the middle a player can still go during a fight. */
	private static final double REACH = 40;
	private static final Map<ServerPlayer, Vec3> SPOTS = new WeakHashMap<>();

	private DeathSpot() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player && SPOTS.get(player) instanceof Vec3 spot) {
				player.setLastDeathLocation(Optional.of(GlobalPos.of(player.level().dimension(), BlockPos.containing(spot))));
			}
		});
	}

	/** Before anything falls. */
	public static void died(ServerPlayer player) {
		SPOTS.remove(player);
		if (player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return;
		}
		Vec3 spot = find(player);
		if (spot != null) {
			SPOTS.put(player, spot);
		}
	}

	/** Where the grave of a player stands. */
	public static void leads(ServerPlayer player, BlockPos grave) {
		SPOTS.put(player, Vec3.atBottomCenterOf(grave));
	}

	/** Only if there was no room for a grave. */
	public static void tell(ServerPlayer player) {
		if (of(player) instanceof Vec3 spot && (!player.getInventory().isEmpty() || !Backpacks.worn(player).isEmpty())) {
			BlockPos at = BlockPos.containing(spot);
			player.sendSystemMessage(Component.translatable("message.crystalbound.arena.things", at.getX(), at.getY(), at.getZ()));
		}
	}

	/** Where the things of a dead player go, or null if they stay where they are. */
	public static @Nullable Vec3 of(Object player) {
		return player instanceof ServerPlayer dead && dead.isDeadOrDying() ? SPOTS.get(dead) : null;
	}

	private static @Nullable Vec3 find(ServerPlayer player) {
		ServerLevel level = player.level();
		if (level.dimension() == Level.END && Island.inside(player.getX(), player.getZ())) {
			// Keepsakes gives everything back.
			return null;
		}
		ArenaSite site = Cosmos.at(level, player.position());
		if (site != null) {
			return inside(level, player.position(), site.middle(), REACH);
		}
		return level.getEntitiesOfClass(Boss.class, new AABB(player.blockPosition()).inflate(200, 400, 200), boss -> !boss.isRemoved() && boss.fight().fights(player))
				.stream().findFirst().map(boss -> inside(level, player.position(), boss.fight().home(), boss.bossKind().nether() ? BossFight.NETHER_EDGE - 2 : REACH)).orElse(null);
	}

	/** On the ground of an arena, below where somebody died or as near to it as possible on the way to the middle: not in the air, beside the edge, on a pillar or in lava. */
	private static Vec3 inside(ServerLevel level, Vec3 died, Vec3 home, double reach) {
		Vec3 way = home.subtract(died).multiply(1, 0, 1);
		if (way.length() > reach) {
			// Nobody comes further than the edge while the boss is awake.
			died = died.add(way.scale(1 - reach / way.length()));
			way = way.scale(reach / way.length());
		}
		int steps = (int) Math.ceil(way.length());
		// Where a boss lets the water rise, it may stand in it.
		for (boolean dry : new boolean[] {true, false}) {
			for (int step = 0; step <= (dry ? Math.min(steps, DRY) : steps); step++) {
				Vec3 at = steps == 0 ? died : died.add(way.scale((double) step / steps));
				int top = (int) Math.floor(Math.clamp(died.y + 0.5, home.y, home.y + 3));
				for (int y = top; y >= home.y - 4; y--) {
					BlockPos pos = BlockPos.containing(at.x, y, at.z);
					BlockState state = level.getBlockState(pos);
					if (state.canBeReplaced() && !burns(level, pos) && (!dry || state.getFluidState().isEmpty()) && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
						return Vec3.atBottomCenterOf(pos);
					}
				}
			}
		}
		return home;
	}

	private static boolean burns(ServerLevel level, BlockPos pos) {
		return hot(level.getBlockState(pos)) || hot(level.getBlockState(pos.below()));
	}

	private static boolean hot(BlockState state) {
		return state.is(Blocks.LAVA) || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.CAMPFIRE)
				|| state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.POWDER_SNOW);
	}
}
