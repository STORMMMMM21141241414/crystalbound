package io.github.crystalbound.boss;

import io.github.crystalbound.herald.Island;
import io.github.crystalbound.nether.Halls;
import io.github.crystalbound.nether.NetherKind;
import io.github.crystalbound.pack.Backpacks;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.last.LastTemple;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Whoever dies in a fight against a boss finds everything outside of the arena and does not have to go back in without it. */
public final class DeathSpot {
	/** Everybody arrives here in the End. */
	public static final Vec3 END = new Vec3(100.5, 49.1, 0.5);
	/** Before the first steps of the last temple. */
	private static final BlockPos TEMPLE = new BlockPos(0, 0, -106);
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
		ArenaSite site = Cosmos.at(level, player.position());
		if (site != null) {
			return Vec3.atBottomCenterOf(site.exit());
		}
		if (level.dimension() == Level.END && Island.inside(player.getX(), player.getZ())) {
			// Keepsakes gives everything back.
			return null;
		}
		return level.getEntitiesOfClass(Boss.class, new AABB(player.blockPosition()).inflate(200, 400, 200), boss -> !boss.isRemoved() && boss.fight().fights(player))
				.stream().findFirst().map(boss -> outside(level, boss.bossKind(), boss.fight().home())).orElse(null);
	}

	/** Outside of the arena of a boss, whose middle is {@code home}. */
	public static @Nullable Vec3 outside(ServerLevel level, BossKind kind, Vec3 home) {
		ArenaSite site = Cosmos.at(level, home);
		if (site != null) {
			return Vec3.atBottomCenterOf(site.exit());
		}
		if (level.dimension() == Level.END) {
			return END;
		}
		if (kind == BossKind.SAINT && LastTemple.place() != null) {
			BlockPos at = LastTemple.at(TEMPLE);
			return new Vec3(at.getX() + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) + 0.1, at.getZ() + 0.5);
		}
		return kind.nether() ? hall(level, home) : land(level, home);
	}

	/** On the ground around the arena, as near and as level as possible. The first try is the south, where one waits for the end of a fight, too. */
	private static @Nullable Vec3 land(ServerLevel level, Vec3 home) {
		Vec3 best = null;
		double least = Double.MAX_VALUE;
		for (int far = 58; far <= 94; far += 12) {
			for (int i = 0; i < 16; i++) {
				int x = (int) Math.floor(home.x + Math.sin(i * Math.PI / 8) * far);
				int z = (int) Math.floor(home.z + Math.cos(i * Math.PI / 8) * far);
				int y = top(level, x, z);
				BlockPos pos = new BlockPos(x, y, z);
				BlockState ground = level.getBlockState(pos.below());
				boolean water = ground.is(Blocks.WATER);
				if (burns(level, pos) || !water && !level.getBlockState(pos).getFluidState().isEmpty()) {
					continue;
				}
				double worse = Math.abs(y - home.y) + (far - 58) / 6.0 + (water ? 60 : 0) + (water || ground.isFaceSturdy(level, pos.below(), Direction.UP) ? 0 : 40);
				for (Direction side : Direction.Plane.HORIZONTAL) {
					// Not onto a pillar or into a hole.
					worse += Math.abs(top(level, x + side.getStepX(), z + side.getStepZ()) - y) > 1 ? 15 : 0;
					worse += burns(level, new BlockPos(x, y, z).relative(side)) ? 60 : 0;
				}
				if (worse < least) {
					least = worse;
					best = new Vec3(x + 0.5, y + 0.1, z + 0.5);
				}
			}
		}
		return best;
	}

	private static int top(ServerLevel level, int x, int z) {
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
	}

	private static boolean burns(ServerLevel level, BlockPos pos) {
		return hot(level.getBlockState(pos)) || hot(level.getBlockState(pos.below()));
	}

	private static boolean hot(BlockState state) {
		return state.is(Blocks.LAVA) || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.CAMPFIRE)
				|| state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.POWDER_SNOW);
	}

	/** Outside of a hall of the Nether, where there is some room above the ground. Where lava lies all around it, behind the fight at a door of the hall. */
	private static Vec3 hall(ServerLevel level, Vec3 home) {
		BlockPos heart = Halls.heart(level, BlockPos.containing(home));
		int reach = heart == null ? NetherKind.REFINERY.reach : Halls.kind(level, heart).reach;
		Vec3 spot = around(level, home, reach + 2, reach + 34, 40, 6);
		if (spot == null) {
			spot = around(level, home, reach + 2, reach + 50, 70, 3);
		}
		if (spot == null) {
			spot = around(level, home, (int) BossFight.NETHER_EDGE + 1, reach + 1, 12, 2);
		}
		return spot != null ? spot : home;
	}

	/** The nearest free place on the edge of a square around the middle, from {@code least} to {@code most} blocks away and rather on the same height. */
	private static @Nullable Vec3 around(ServerLevel level, Vec3 home, int least, int most, int heights, int room) {
		for (int far = least; far <= most; far += 4) {
			for (int n = 0; n <= heights; n++) {
				int y = (int) Math.floor(home.y) + (n % 2 == 0 ? n / 2 : -n / 2 - 1);
				for (int i = 0; i < 32; i++) {
					double x = Math.sin(i * Math.PI / 16);
					double z = Math.cos(i * Math.PI / 16);
					double stretch = far / Math.max(Math.abs(x), Math.abs(z));
					BlockPos pos = BlockPos.containing(home.x + x * stretch, y, home.z + z * stretch);
					if (free(level, pos, room)) {
						return new Vec3(pos.getX() + 0.5, y + 0.1, pos.getZ() + 0.5);
					}
				}
			}
		}
		return null;
	}

	private static boolean free(ServerLevel level, BlockPos pos, int room) {
		if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
			return false;
		}
		for (int up = 0; up < room; up++) {
			if (!level.getBlockState(pos.above(up)).isAir()) {
				return false;
			}
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (burns(level, pos.relative(side)) || !level.getBlockState(pos.relative(side)).isAir() || level.getBlockState(pos.relative(side).below()).isAir()) {
				return false;
			}
		}
		return !burns(level, pos);
	}
}
