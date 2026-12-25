package io.github.crystalbound.waypoint;

import io.github.crystalbound.Network;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.trophy.Trophies;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A player on the way from one waypoint to another: light winds around them, then stars fill the screen. */
final class WaypointTravel {
	private static final int TICKS = 40;
	/** Who walks away does not want to travel any more. */
	private static final double LEAVE = 2.5;
	private static final int AROUND = 3;
	private static final List<WaypointTravel> RUNNING = new ArrayList<>();

	private final ServerPlayer player;
	private final ServerLevel from;
	private final Vec3 start;
	private final Waypoint goal;
	private final ServerLevel level;
	private int age;

	private WaypointTravel(ServerPlayer player, Waypoint goal, ServerLevel level) {
		this.player = player;
		this.from = player.level();
		this.start = player.position();
		this.goal = goal;
		this.level = level;
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> List.copyOf(RUNNING).forEach(WaypointTravel::tick));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNNING.clear());
	}

	static void begin(ServerPlayer player, Waypoint goal, ServerLevel level) {
		if (RUNNING.stream().anyMatch(t -> t.player == player)) {
			return;
		}
		// The world has to be there on arrival.
		level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(goal.at().pos()), 3);
		RUNNING.add(new WaypointTravel(player, goal, level));
		Network.send(player, new Waypoints.StarsPayload(TICKS));
		player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.7F);
	}

	private void tick() {
		if (player.hasDisconnected() || player.isRemoved() || !player.isAlive() || player.level() != from) {
			end(null);
			return;
		}
		if (player.hurtTime > 0 || player.position().distanceTo(start) > LEAVE) {
			end("interrupted");
			return;
		}
		if (age % 5 == 0 && Waypoints.inBossFight(player)) {
			end("in_fight");
			return;
		}
		age++;
		double share = age / (double) TICKS;
		DustParticleOptions dust = new DustParticleOptions(goal.color().rgb, 1.1F);
		for (int arm = 0; arm < 3; arm++) {
			double angle = arm * Math.PI * 2 / 3 + age * 0.3;
			double radius = 1.3 - share * 0.8;
			double height = (share * 2.4 + arm * 0.8) % 2.4;
			from.sendParticles(dust, player.getX() + Math.cos(angle) * radius, player.getY() + height, player.getZ() + Math.sin(angle) * radius, 2, 0.03, 0.03, 0.03, 0);
			if (age % 2 == 0) {
				from.sendParticles(ParticleTypes.END_ROD, player.getX() - Math.cos(angle) * radius, player.getY() + 2.4 - height, player.getZ() - Math.sin(angle) * radius, 1, 0, 0, 0, 0.01);
			}
		}
		if (age >= TICKS) {
			arrive();
		}
	}

	private void arrive() {
		String problem = Waypoints.problem(player);
		BlockPos pos = goal.at().pos();
		if (problem == null && !level.getBlockState(pos).is(Waypoints.BLOCK)) {
			Waypoints.remove(level.getServer(), goal.at());
			problem = "gone";
		}
		// Only now the chunk is surely there, and only a loaded one knows its arena.
		if (problem == null && Guild.isStoryPlace(level, pos)) {
			problem = "silent";
		}
		Vec3 spot = problem == null ? spot() : null;
		if (spot == null) {
			end(problem == null ? "blocked" : problem);
			return;
		}
		from.playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 1.2F);
		from.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 30, 0.3, 0.8, 0.3, 0.08);
		player.stopRiding();
		Vec3 look = pos.getCenter().subtract(spot);
		spot = Trophies.arrival(player, level, pos, spot);
		player.teleportTo(level, spot.x, spot.y, spot.z, Set.of(), (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90, 10, true);
		player.resetFallDistance();
		level.playSound(null, pos, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 1.4F);
		level.sendParticles(new DustParticleOptions(goal.color().rgb, 1.4F), spot.x, spot.y + 1, spot.z, 40, 0.5, 0.8, 0.5, 0);
		level.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + 1, spot.z, 20, 0.3, 0.8, 0.3, 0.05);
		end(null);
	}

	private void end(String message) {
		RUNNING.remove(this);
		Network.send(player, new Waypoints.StarsPayload(0));
		if (message != null) {
			Waypoints.tell(player, message);
		}
	}

	/** The nearest place beside the goal with firm ground and nothing harmful, or null. */
	private Vec3 spot() {
		BlockPos center = goal.at().pos();
		return BlockPos.betweenClosedStream(center.offset(-AROUND, -2, -AROUND), center.offset(AROUND, 2, AROUND)).map(BlockPos::immutable)
				.filter(pos -> !pos.equals(center) && !pos.equals(center.above()) && firm(pos.below()) && free(pos) && free(pos.above())
						&& level.noCollision(player.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(pos))))
				.min(Comparator.comparingDouble(pos -> pos.distSqr(center))).map(Vec3::atBottomCenterOf).orElse(null);
	}

	private boolean firm(BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isFaceSturdy(level, pos, Direction.UP) && !state.is(Blocks.MAGMA_BLOCK);
	}

	private boolean free(BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty() && !state.is(BlockTags.FIRE) && !state.is(BlockTags.PORTALS)
				&& !state.is(Blocks.SWEET_BERRY_BUSH) && !state.is(Blocks.WITHER_ROSE) && !state.is(Blocks.POWDER_SNOW) && !state.is(Blocks.COBWEB);
	}
}
