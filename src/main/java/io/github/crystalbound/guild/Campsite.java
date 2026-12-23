package io.github.crystalbound.guild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import io.github.crystalbound.worldgen.ArenaStructure;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;

/** The Hunter's Campfire of a player: where it burns, the place beside it, and where the player would wake up without it. */
record Campsite(GlobalPos fire, BlockPos spot, Optional<ServerPlayer.RespawnConfig> before) {
	private static final Codec<Campsite> CODEC = RecordCodecBuilder.create(i -> i.group(GlobalPos.CODEC.fieldOf("fire").forGetter(Campsite::fire),
			BlockPos.CODEC.fieldOf("spot").forGetter(Campsite::spot), ServerPlayer.RespawnConfig.CODEC.optionalFieldOf("before").forGetter(Campsite::before)).apply(i, Campsite::new));
	static final AttachmentType<Campsite> CAMPSITE = AttachmentRegistry.create(Crystalbound.id("campsite"), b -> b.persistent(CODEC).copyOnDeath());
	/** The island where the last fight takes place. */
	private static final int END_ISLAND = 300;

	static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				died(player);
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register(ModAttachments.RESPAWNED, (before, player, alive) -> {
			if (!alive) {
				awake(player);
			}
		});
	}

	/** An arena, a temple or the middle of the End. */
	static boolean isStoryPlace(ServerLevel level, BlockPos pos) {
		return Cosmos.isProtected(level, pos) || level.dimension() == Level.END && Math.hypot(pos.getX(), pos.getZ()) < END_ISLAND || level.dimension() == Level.OVERWORLD && LastTemple.covers(pos)
				|| level.structureManager().getStructureWithPieceAt(pos, structure -> structure.value() instanceof ArenaStructure || structure.value() instanceof StoryTempleStructure).isValid();
	}

	/** Why no campfire can burn here, or null. */
	static String problem(ServerLevel level, BlockPos pos) {
		return isStoryPlace(level, pos) ? "no_campfire" : beside(level, pos) == null ? "no_room" : null;
	}

	/** Room to stand next to the fire. */
	private static BlockPos beside(ServerLevel level, BlockPos fire) {
		for (int down = 0; down <= 1; down++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos spot = fire.relative(side).below(down);
				if (level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP) && passable(level, spot) && passable(level, spot.above())) {
					return spot;
				}
			}
		}
		return null;
	}

	private static boolean passable(ServerLevel level, BlockPos pos) {
		var state = level.getBlockState(pos);
		return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty() && state.getBlock().isPossibleToRespawnInThis(state);
	}

	static void light(ServerPlayer player, BlockPos fire) {
		ServerLevel level = player.level();
		BlockPos spot = beside(level, fire);
		if (spot == null) {
			return;
		}
		Campsite last = player.getAttached(CAMPSITE);
		Optional<ServerPlayer.RespawnConfig> before = last != null && last.counts(player) ? last.before : Optional.ofNullable(player.getRespawnConfig());
		Campsite site = new Campsite(GlobalPos.of(level.dimension(), fire), spot, before);
		player.setAttached(CAMPSITE, site);
		site.use(player);
		player.sendOverlayMessage(Component.translatable("message.crystalbound.guild.campfire"));
	}

	private void use(ServerPlayer player) {
		float yaw = Direction.getApproximateNearest(fire.pos().getX() - spot.getX(), 0, fire.pos().getZ() - spot.getZ()).toYRot();
		player.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(fire.dimension(), spot, yaw, 0), true), false);
	}

	/** Not any more after a night in a bed or a touch of a rest stone. */
	private boolean counts(ServerPlayer player) {
		ServerPlayer.RespawnConfig now = player.getRespawnConfig();
		return now != null && now.forced() && now.respawnData().globalPos().equals(GlobalPos.of(fire.dimension(), spot));
	}

	private boolean burns(MinecraftServer server) {
		ServerLevel level = server.getLevel(fire.dimension());
		return level != null && level.getBlockState(fire.pos()).is(Guild.CAMPFIRE);
	}

	/** Makes sure that the place is still there. */
	private static void died(ServerPlayer player) {
		Campsite site = player.getAttached(CAMPSITE);
		if (site == null) {
			return;
		}
		MinecraftServer server = player.level().getServer();
		BlockPos spot = site.counts(player) && site.burns(server) ? beside(server.getLevel(site.fire.dimension()), site.fire.pos()) : null;
		if (spot != null) {
			site = new Campsite(site.fire, spot, site.before);
			player.setAttached(CAMPSITE, site);
			site.use(player);
			return;
		}
		if (site.counts(player)) {
			player.setRespawnPosition(site.before.orElse(null), false);
		}
		player.removeAttached(CAMPSITE);
	}

	/** One death, then the fire is out. */
	private static void awake(ServerPlayer player) {
		Campsite site = player.getAttached(CAMPSITE);
		if (site == null || !site.counts(player)) {
			return;
		}
		player.removeAttached(CAMPSITE);
		player.setRespawnPosition(site.before.orElse(null), false);
		ServerLevel level = player.level().getServer().getLevel(site.fire.dimension());
		BlockPos fire = site.fire.pos();
		if (level != null && level.getBlockState(fire).is(Guild.CAMPFIRE)) {
			level.removeBlock(fire, false);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, fire.getX() + 0.5, fire.getY() + 0.4, fire.getZ() + 0.5, 25, 0.3, 0.2, 0.3, 0.01);
			level.playSound(null, fire, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1);
		}
		player.sendOverlayMessage(Component.translatable("message.crystalbound.guild.campfire_out"));
	}
}
