package io.github.crystalbound.story;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.Network;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.story.arena.StoryArena;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Brightness;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** The way from an altar to the arena: whoever stands close floats up between stars and stones, and lands before the boss. */
public final class StoryTravel {
	/** Until everybody is there. */
	public static final int TICKS = 90;
	private static final double AROUND = 10;
	private static final int STONES = 12;
	private static final List<StoryTravel> RUNNING = new ArrayList<>();

	/** The screen fills with stars for this many ticks, or with 0 empties again. */
	public record Payload(int ticks) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(Crystalbound.id("story_travel"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Payload::ticks, Payload::new);

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	private final StoryBoss boss;
	private final ServerLevel level;
	private final BlockPos altar;
	private final List<ServerPlayer> players;
	private final List<Display.BlockDisplay> stones = new ArrayList<>();
	private int age;

	private StoryTravel(StoryBoss boss, ServerLevel level, BlockPos altar, List<ServerPlayer> players) {
		this.boss = boss;
		this.level = level;
		this.altar = altar;
		this.players = players;
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> List.copyOf(RUNNING).forEach(StoryTravel::tick));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNNING.clear());
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayer player) || !travels(player)
				|| source.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
	}

	public static boolean travels(ServerPlayer player) {
		return RUNNING.stream().anyMatch(travel -> travel.players.contains(player));
	}

	/** Somebody touches the altar. Tells the reason if nothing happens. */
	public static boolean begin(StoryBoss boss, ServerLevel level, BlockPos altar, ServerPlayer toucher) {
		ServerLevel cosmos = level.getServer().getLevel(Cosmos.LEVEL);
		if (travels(toucher)) {
			return false;
		}
		String problem = cosmos == null || boss.kind() == null ? "silent" : level.getDifficulty() == Difficulty.PEACEFUL ? "peaceful"
				: RUNNING.stream().anyMatch(t -> t.boss == boss) || Cosmos.fighting(cosmos, boss) != null || cosmos.players().stream().anyMatch(p -> p.isAlive() && Cosmos.arena(p.getX()) == boss)
						? "closed" : null;
		if (problem != null) {
			toucher.sendOverlayMessage(Component.translatable("message.crystalbound.altar." + problem));
			return false;
		}
		Vec3 middle = Vec3.atCenterOf(altar);
		List<ServerPlayer> players = new ArrayList<>(level.getPlayers(p -> p.isAlive() && !p.isSpectator() && !travels(p) && (p == toucher || p.position().distanceTo(middle) <= AROUND)));
		StoryTravel travel = new StoryTravel(boss, level, altar.immutable(), players);
		RUNNING.add(travel);
		travel.start(cosmos);
		return true;
	}

	private void start(ServerLevel cosmos) {
		// The arena has to be there when they arrive.
		cosmos.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(BlockPos.containing(Cosmos.center(boss))), 5);
		for (ServerPlayer player : players) {
			player.stopRiding();
			player.closeContainer();
			player.setAttached(ModAttachments.ALTAR, GlobalPos.of(level.dimension(), player.blockPosition()));
			player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, TICKS + 5, 0, false, false, false));
			player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, TICKS + 5, 5, false, false, false));
			Network.send(player, new Payload(TICKS));
		}
		StoryText.show(players, StoryText.Kind.CALL, 0xCFE8FF, "story.crystalbound.calling");
		BlockState floor = level.getBlockState(altar.below(2));
		for (int i = 0; i < STONES; i++) {
			stones.add(stone(floor.isAir() ? Blocks.STONE_BRICKS.defaultBlockState() : floor));
		}
		level.playSound(null, altar, ModSounds.AWAKEN, SoundSource.BLOCKS, 2, 1.4F);
		level.playSound(null, altar, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2, 0.6F);
	}

	/** A piece of the floor that circles around everybody. */
	private Display.BlockDisplay stone(BlockState state) {
		Display.BlockDisplay stone = EntityType.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
		stone.setBlockState(state);
		float size = 0.35F + level.getRandom().nextFloat() * 0.45F;
		stone.setTransformation(new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf().rotateXYZ(level.getRandom().nextFloat() * 3,
				level.getRandom().nextFloat() * 3, 0), new org.joml.Vector3f(size, size, size), new org.joml.Quaternionf()));
		stone.setPosRotInterpolationDuration(3);
		stone.setBrightnessOverride(Brightness.FULL_BRIGHT);
		stone.setPos(Vec3.atCenterOf(altar).add(0, -1, 0));
		stone.addTag("crystalbound_travel");
		level.addFreshEntity(stone);
		return stone;
	}

	private void tick() {
		players.removeIf(player -> player.hasDisconnected() || !player.isAlive() || player.level() != level);
		if (players.isEmpty()) {
			end();
			return;
		}
		age++;
		Vec3 middle = players.getFirst().position();
		double share = age / (double) TICKS;
		for (int i = 0; i < stones.size(); i++) {
			double angle = i * Math.PI * 2 / STONES + age * (0.03 + 0.08 * share);
			double radius = 3.4 + i % 3 * 0.9 - share * 0.8;
			stones.get(i).setPos(middle.add(Math.cos(angle) * radius, -1 + (i * 0.7 % 3) * Math.min(1, share * 3) + Math.sin(age * 0.1 + i) * 0.2, Math.sin(angle) * radius));
		}
		for (ServerPlayer player : players) {
			player.resetFallDistance();
			for (int arm = 0; arm < 3; arm++) {
				double angle = arm * Math.PI * 2 / 3 - age * 0.16;
				double radius = 1.7 - share;
				level.sendParticles(ParticleTypes.END_ROD, player.getX() + Math.cos(angle) * radius, player.getY() + age * 0.13 % 2.4, player.getZ() + Math.sin(angle) * radius, 1, 0, 0, 0, 0.005);
			}
		}
		if (age % 4 == 0) {
			level.sendParticles(ParticleTypes.END_ROD, altar.getX() + 0.5, altar.getY() + 1.2, altar.getZ() + 0.5, 6, 0.1, 1.2, 0.1, 0.03);
		}
		if (age >= TICKS) {
			arrive();
		}
	}

	private void arrive() {
		ServerLevel cosmos = level.getServer().getLevel(Cosmos.LEVEL);
		Vec3 center = Cosmos.center(boss);
		Cosmos.closeLight(cosmos, boss);
		StoryArena.of(boss).prepare(cosmos, center);
		List<ServerPlayer> all = List.copyOf(players);
		end();
		Boss enemy = ModEntities.boss(boss.kind()).create(cosmos, EntitySpawnReason.TRIGGERED);
		enemy.snapTo(center.x, center.y, center.z, 0, 0);
		enemy.enterArena(center, false);
		cosmos.addFreshEntity(enemy);
		for (int i = 0; i < all.size(); i++) {
			ServerPlayer player = all.get(i);
			player.removeEffect(MobEffects.LEVITATION);
			player.removeEffect(MobEffects.SLOWNESS);
			// Side by side at the southern edge, where the boss looks.
			double angle = Math.PI / 2 + (i - (all.size() - 1) / 2.0) * 0.09;
			Vec3 spot = center.add(Math.cos(angle) * (Cosmos.EDGE - 5), 0.1, Math.sin(angle) * (Cosmos.EDGE - 5));
			player.teleport(new TeleportTransition(cosmos, spot, Vec3.ZERO, Cosmos.yawTo(spot, center), -8, TeleportTransition.DO_NOTHING));
			player.resetFallDistance();
			Network.send(player, new Payload(0));
		}
		level.sendParticles(ParticleTypes.END_ROD, altar.getX() + 0.5, altar.getY() + 2, altar.getZ() + 0.5, 120, 0.6, 1.5, 0.6, 0.2);
	}

	private void end() {
		stones.forEach(stone -> stone.discard());
		RUNNING.remove(this);
	}

	/** Only for tests: whether somebody is on the way. */
	public static boolean isRunning() {
		return !RUNNING.isEmpty();
	}

	static void touch(StoryBoss boss, ServerLevel level, BlockPos altar, Player player) {
		if (player instanceof ServerPlayer server) {
			begin(boss, level, altar, server);
		}
	}
}
