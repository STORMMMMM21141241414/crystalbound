package io.github.crystalbound.nether;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.ArenaWatch;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.PyrrhexFight;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The bosses of the Nether in their halls, and what their halls can do. */
public final class Halls {
	/** From anything in a hall to its middle. */
	private static final int REACH = 34;
	/** After a victory a hall is quiet for one day. */
	private static final int REST = ArenaWatch.REST;
	/** From here on somebody could see who waits in a hall. */
	private static final int SIGHT = 64;
	/** So long somebody sits on the throne before the queen notices. */
	private static final int SITTING = 40;

	private record Seat(ServerLevel level, BlockPos throne, ServerPlayer player, Entity chair, long since) {
	}

	private static final List<Seat> SEATS = new ArrayList<>();

	private Halls() {
	}

	static void say(@Nullable Player player, String text, Object... with) {
		if (player instanceof ServerPlayer server) {
			server.sendOverlayMessage(Component.translatable("message.crystalbound.nether." + text, with));
		}
	}

	// ---- finding things ----
	/** All blocks of a kind around a place, the nearest first. Looks only into sections that have some. */
	public static List<BlockPos> blocks(ServerLevel level, BlockPos middle, int reach, Predicate<BlockState> which) {
		List<BlockPos> found = new ArrayList<>();
		for (int cx = middle.getX() - reach >> 4; cx <= middle.getX() + reach >> 4; cx++) {
			for (int cz = middle.getZ() - reach >> 4; cz <= middle.getZ() + reach >> 4; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				for (int i = 0; i < chunk.getSectionsCount(); i++) {
					LevelChunkSection section = chunk.getSection(i);
					int low = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
					if (low + 15 < middle.getY() - reach || low > middle.getY() + reach || section.hasOnlyAir() || !section.maybeHas(which)) {
						continue;
					}
					for (int n = 0; n < 4096; n++) {
						int x = n & 15;
						int y = n >> 4 & 15;
						int z = n >> 8;
						if (which.test(section.getBlockState(x, y, z))) {
							BlockPos pos = new BlockPos((cx << 4) + x, low + y, (cz << 4) + z);
							if (Math.abs(pos.getX() - middle.getX()) <= reach && Math.abs(pos.getY() - middle.getY()) <= reach && Math.abs(pos.getZ() - middle.getZ()) <= reach) {
								found.add(pos);
							}
						}
					}
				}
			}
		}
		found.sort(Comparator.comparingDouble(middle::distSqr));
		return found;
	}

	/** The mark in the middle of the hall around a place, or null. */
	public static @Nullable BlockPos heart(ServerLevel level, BlockPos near) {
		List<BlockPos> hearts = blocks(level, near, REACH, state -> state.is(NetherPlaces.HEART));
		return hearts.isEmpty() ? null : hearts.getFirst();
	}

	/** Which hall a mark belongs to. */
	public static NetherKind kind(ServerLevel level, BlockPos heart) {
		return level.getBlockState(heart).getValue(NetherBlocks.KIND);
	}

	/** Who fights here right now. */
	public static @Nullable Boss boss(ServerLevel level, BlockPos near) {
		return level.getEntitiesOfClass(Boss.class, new AABB(near).inflate(70), boss -> !boss.isRemoved() && boss.isAlive()).stream().findFirst().orElse(null);
	}

	/** Where a boss stands in the middle of a hall. */
	public static Vec3 floor(BlockPos heart) {
		return Vec3.atBottomCenterOf(heart.above(2));
	}

	// ---- calling ----
	/** Whether somebody can be called here, with a word to the player if not. */
	static boolean awake(ServerLevel level, BlockPos heart, @Nullable Player player) {
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			say(player, "peaceful");
			return false;
		}
		long rest = ArenaWatch.rest(level, heart);
		if (rest > 0 && (player == null || !player.isCreative())) {
			say(player, "quiet", rest / 1200 + 1);
			return false;
		}
		return true;
	}

	/** After a victory. */
	public static void won(ServerLevel level, Vec3 home) {
		BlockPos heart = heart(level, BlockPos.containing(home));
		if (heart != null) {
			ArenaWatch.won(level, heart);
		}
	}

	/** Lets the boss of a hall wait there as soon as somebody comes near. */
	public static void watch(ServerLevel level, ServerPlayer player) {
		for (BlockPos heart : blocks(level, player.blockPosition(), SIGHT, state -> state.is(NetherPlaces.HEART))) {
			BossKind kind = kind(level, heart).boss;
			if (kind != null && boss(level, heart) == null && level.isPositionEntityTicking(heart)
					&& !ArenaWatch.rests(level, player, heart, kind, player.position().distanceTo(floor(heart)) < 24)) {
				ArenaWatch.put(level, kind, floor(heart), 0, player);
			}
		}
	}

	/** Lets the boss of a hall rise in its middle at once. */
	public static @Nullable Boss call(ServerLevel level, BlockPos heart, BossKind kind, @Nullable Player player) {
		if (!awake(level, heart, player) || boss(level, heart) != null) {
			return null;
		}
		Boss boss = ModEntities.boss(kind).create(level, EntitySpawnReason.TRIGGERED);
		Vec3 middle = floor(heart);
		boss.snapTo(middle.x, middle.y, middle.z, 0, 0);
		boss.enterArena(middle, false);
		level.addFreshEntity(boss);
		return boss;
	}

	/** All three valves have to be open at once. */
	static void valve(ServerLevel level, BlockPos pos, BlockState state, Player player) {
		BlockPos heart = heart(level, pos);
		if (heart == null || boss(level, pos) != null || !awake(level, heart, player)) {
			return;
		}
		List<BlockPos> valves = blocks(level, heart, 30, s -> s.is(NetherPlaces.VALVE));
		if (state.getValue(NetherBlocks.OPEN)) {
			// She has come and gone since then.
			valves.forEach(valve -> level.setBlockAndUpdate(valve, level.getBlockState(valve).setValue(NetherBlocks.OPEN, false)));
			level.playSound(null, pos, ModSounds.VALVE, SoundSource.BLOCKS, 1, 0.7F);
			return;
		}
		level.setBlockAndUpdate(pos, state.setValue(NetherBlocks.OPEN, true));
		level.playSound(null, pos, ModSounds.VALVE, SoundSource.BLOCKS, 1.4F, 1);
		level.sendParticles(ParticleTypes.ITEM_SLIME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.1);
		long closed = valves.stream().filter(valve -> !level.getBlockState(valve).getValue(NetherBlocks.OPEN)).count();
		if (closed > 0) {
			say(player, closed == 1 ? "valve" : "valves", closed);
		} else {
			call(level, heart, BossKind.VATMOTHER, player);
		}
	}

	static void trophy(ServerLevel level, BlockPos pos, BlockState state, Player player) {
		BlockPos heart = heart(level, pos);
		if (heart == null || boss(level, pos) != null) {
			return;
		}
		if (state.getValue(NetherBlocks.OPEN)) {
			level.setBlockAndUpdate(pos, state.setValue(NetherBlocks.OPEN, false));
			say(player, "trophy_back");
		} else if (awake(level, heart, player)) {
			level.setBlockAndUpdate(pos, state.setValue(NetherBlocks.OPEN, true));
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.5F, 0.6F);
			call(level, heart, BossKind.MORTHANE, player);
		}
	}

	/** Returns whether the fire has taken the scrap. */
	static boolean furnace(ServerLevel level, BlockPos pos, @Nullable Entity giver) {
		Player player = giver instanceof Player p ? p : null;
		BlockPos heart = heart(level, pos);
		if (heart == null || boss(level, pos) != null || !awake(level, heart, player)) {
			return false;
		}
		level.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 1, 40, 1, 0.6, 0.6, 0);
		level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 2, 0.6F);
		return call(level, heart, BossKind.PYRRHEX, player) != null;
	}

	/** Somebody has hit or touched an anvil. */
	static void anvil(ServerLevel level, BlockPos pos, Player player) {
		if (boss(level, pos) instanceof Boss boss && !boss.waiting() && boss.fight() instanceof PyrrhexFight fight) {
			fight.anvil(level, pos, player);
		} else {
			level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 1.4F);
		}
	}

	static void sit(ServerLevel level, BlockPos throne, BlockState state, ServerPlayer player) {
		BlockPos heart = heart(level, throne);
		if (heart == null || boss(level, throne) != null || player.isPassenger() || !awake(level, heart, player) || SEATS.stream().anyMatch(seat -> seat.throne.equals(throne))) {
			return;
		}
		Display.BlockDisplay chair = EntityType.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
		Vec3 at = Vec3.atCenterOf(throne).add(0, -1.7, 0).relative(state.getValue(NetherBlocks.FACING), 0.3);
		chair.snapTo(at.x, at.y, at.z, 0, 0);
		level.addFreshEntity(chair);
		player.startRiding(chair, true, true);
		level.playSound(null, throne, SoundEvents.WART_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.6F);
		SEATS.add(new Seat(level, throne, player, chair, level.getGameTime()));
	}

	static void tick(ServerLevel level) {
		SEATS.removeIf(seat -> {
			if (seat.level != level) {
				return false;
			}
			long sat = level.getGameTime() - seat.since;
			boolean there = seat.player.getVehicle() == seat.chair;
			if (there && sat < SITTING) {
				if (sat % 8 == 0) {
					level.sendParticles(ParticleTypes.CRIMSON_SPORE, seat.throne.getX() + 0.5, seat.throne.getY(), seat.throne.getZ() + 0.5, 20, 1.5, 0.6, 1.5, 0.02);
				}
				return false;
			}
			seat.player.stopRiding();
			seat.chair.discard();
			BlockPos heart = heart(level, seat.throne);
			if (there && heart != null) {
				call(level, heart, BossKind.NADIRRA, seat.player);
			}
			return true;
		});
		Songs.tick(level);
		Shows.tick(level);
	}

	static void clear() {
		SEATS.clear();
		Songs.clear();
		Shows.clear();
		NetherGear.clear();
	}

	// ---- the shrine ----
	static void pray(ServerPlayer player, BlockPos pos) {
		long now = player.level().getGameTime();
		long next = player.getAttachedOrElse(NetherPlaces.PRAYED, 0L);
		if (now < next) {
			say(player, "shrine_later", (next - now) / 1200 + 1);
			return;
		}
		player.setAttached(NetherPlaces.PRAYED, now + REST);
		player.setHealth(player.getMaxHealth());
		player.getFoodData().eat(20, 1);
		List.copyOf(player.getActiveEffects()).stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).forEach(e -> player.removeEffect(e.getEffect()));
		player.clearFire();
		player.level().sendParticles(ParticleTypes.FALLING_OBSIDIAN_TEAR, pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 0.5, 60, 1.6, 0.8, 1.6, 0);
		player.level().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 10, 0.4, 0.5, 0.4, 0);
		player.level().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2, 0.6F);
		say(player, "shrine");
	}
}
