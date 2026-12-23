package io.github.crystalbound.story.end;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.Network;
import io.github.crystalbound.boss.Beast;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.mixin.EnderDragonFightAccessor;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.last.EyesPayload;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

/** What happens on the main island of the End: the Herald waits there, and after him comes the ending. */
public final class Ending {
	private static final double AROUND = 130;
	/** Ticks between the first player on the island and the Herald. */
	private static final int CALM = 60;
	/** The island is loaded this many chunks around the middle while somebody is there. */
	private static final int LOADED = 7;
	private static int calm;
	private static float open = -1;

	private Ending() {
	}

	public static void register() {
		Reveal.register();
		HeartItem.register();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			calm = 0;
			open = -1;
		});
	}

	/** Everybody on the island. */
	public static List<ServerPlayer> here(ServerLevel end) {
		return end.getPlayers(player -> player.isAlive() && Math.hypot(player.getX(), player.getZ()) < AROUND);
	}

	/** On the ground in the middle of the island. */
	public static Vec3 middle(EnderDragonFightAccessor fight) {
		BlockPos portal = fight.crystalbound$portal();
		return portal == null ? new Vec3(0.5, HeraldStage.floor() + 1, 0.5) : Vec3.atBottomCenterOf(portal);
	}

	/** Called in every tick instead of the fight against the dragon. */
	public static void tick(ServerLevel end, EnderDragonFightAccessor fight) {
		List<ServerPlayer> here = here(end);
		if (here.isEmpty()) {
			calm = 0;
			end.getChunkSource().removeTicketWithRadius(TicketType.DRAGON, new ChunkPos(0, 0), LOADED);
			return;
		}
		end.getChunkSource().addTicketWithRadius(TicketType.DRAGON, new ChunkPos(0, 0), LOADED);
		if (!isLoaded(end)) {
			return;
		}
		if (end.getServer().getTickCount() % 20 == 0) {
			eyes(end, here);
		}
		if (fight.crystalbound$isNew()) {
			prepare(end, fight);
			return;
		}
		if (Story.world(end.getServer()).finished()) {
			Reveal.tick(end, fight);
			return;
		}
		if (herald(end) != null || end.getDifficulty() == Difficulty.PEACEFUL) {
			calm = 0;
		} else if (here.stream().anyMatch(player -> !player.isSpectator()) && ++calm >= CALM) {
			calm = 0;
			Beast herald = (Beast) ModEntities.boss(BossKind.HERALD).create(end, EntitySpawnReason.TRIGGERED);
			Vec3 middle = middle(fight);
			// Whatever is left of a fight that was lost.
			HeraldInside.clear(end, middle);
			// Next to the pillar of an exit portal that is already there.
			Vec3 spot = end.getBlockState(BlockPos.containing(middle).above()).isAir() ? middle : middle.add(8, 0, 0);
			herald.snapTo(spot.x, spot.y, spot.z, -90, 0);
			herald.enterArena(middle, false);
			end.addFreshEntity(herald);
		}
	}

	private static boolean isLoaded(ServerLevel end) {
		// Up to the platform on which everybody arrives.
		for (int x = -3; x <= 6; x++) {
			for (int z = -3; z <= 3; z++) {
				if ((x <= 3 || Math.abs(z) <= 1) && !end.hasChunk(x, z)) {
					return false;
				}
			}
		}
		return true;
	}

	public static Beast herald(ServerLevel end) {
		return end.getEntities(EntityTypeTest.forClass(Beast.class), beast -> beast.bossKind() == BossKind.HERALD && !beast.isRemoved()).stream().findFirst().orElse(null);
	}

	/** The first time somebody comes here with this mod. Only an island nobody has fought on gets its stage. */
	private static void prepare(ServerLevel end, EnderDragonFightAccessor fight) {
		boolean old = fight.crystalbound$isOpen();
		end.getDragons().forEach(dragon -> dragon.discard());
		if (!old) {
			// Without the dragon the crystals heal nobody.
			end.getEntities(EntityTypeTest.forClass(EndCrystal.class), crystal -> true).forEach(crystal -> crystal.discard());
			HeraldStage.build(end);
			HeraldStage.road(end);
			fight.crystalbound$setPortal(new BlockPos(0, HeraldStage.floor() + 1, 0));
		}
		fight.crystalbound$setNew(false);
		if (old && fight.crystalbound$portal() == null) {
			fight.crystalbound$setPortal(end.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, new BlockPos(6, 0, 0)).atY(HeraldStage.podium(end)));
		}
	}

	// ---- eyes ----
	/** How many of “His” eyes are open, by the phase of the fight. */
	private static void eyes(ServerLevel end, List<ServerPlayer> here) {
		Beast herald = herald(end);
		boolean ends = Reveal.isRunning();
		float now = ends ? Reveal.eyes() : herald == null || herald.isDeadOrDying() ? 0 : switch (herald.phase()) {
			case 1 -> 0.12F;
			case 2 -> 0.6F;
			default -> 1;
		};
		// Again and again, for whoever has just arrived.
		if (now != open || end.getServer().getTickCount() % 100 == 0) {
			open = now;
			look(here, now, ends);
		}
	}

	static void look(Collection<ServerPlayer> players, float open, boolean stare) {
		players.forEach(player -> Network.send(player, new EyesPayload(open, stare)));
	}

	// ---- the end of the fight ----
	/** The last hit. */
	public static void won(ServerLevel end) {
		Story.setWorld(end.getServer(), Story.world(end.getServer()).withFinished(true));
		Reveal.start(here(end));
	}

	/** After the ending the way out and the way to the outer islands are open. */
	static void open(ServerLevel end, EnderDragonFightAccessor fight) {
		fight.crystalbound$exitPortal(true);
		fight.crystalbound$gateway();
		Vec3 at = middle(fight);
		end.sendParticles(ParticleTypes.REVERSE_PORTAL, true, true, at.x, at.y + 2, at.z, 200, 2, 2, 2, 0.3);
		end.playSound(null, BlockPos.containing(at), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 2, 0.8F);
	}

	/** The cycle begins again. */
	static void close(ServerLevel end) {
		if (end.getDragonFight() instanceof EnderDragonFightAccessor fight && fight.crystalbound$portal() != null) {
			BlockPos at = fight.crystalbound$portal();
			for (BlockPos pos : BlockPos.betweenClosed(at.offset(-4, -2, -4), at.offset(4, 4, 4))) {
				if (end.getBlockState(pos).is(Blocks.END_PORTAL)) {
					end.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				}
			}
		}
	}
}
