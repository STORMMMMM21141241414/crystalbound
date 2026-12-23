package io.github.crystalbound.story.last;

import com.google.common.hash.Hashing;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.story.KeystoneItem;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryWorld;
import io.github.crystalbound.worldgen.ArenaStructure;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** The one temple at the end of the story. Where it stands is worked out when a world is opened for the first time and then saved. */
public final class LastTemple {
	private static final int NEAREST = 10_500;
	private static final int FARTHEST = 12_000;
	private static final int FROM_SPAWN = 10_000;
	private static final int SEA_LEVEL = 63;
	private static final int HIGHEST = 170;
	/** The building reaches so far from its middle, see {@link LastTemplePlan}. */
	static final int REACH = 100;
	/** Villages and other temples stay further away than this. */
	private static final int FREE = 230;
	private static final int TRIES = 600;
	/** The ground of the temple in the world that is open right now, or null. World generation asks from many threads. */
	private static volatile BlockPos place;

	private LastTemple() {
	}

	public static void register() {
		// With it the portal shows the stars of the End.
		BlockEntityType.END_PORTAL.addValidBlock(ModBlocks.COSMOS_PORTAL);
		ServerLifecycleEvents.SERVER_STARTED.register(LastTemple::settle);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> place = null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (place != null && server.getTickCount() % 20 == 0) {
				ServerLevel level = server.overworld();
				if (level.players().stream().anyMatch(player -> flat(player.blockPosition(), place) < 128)) {
					refresh(level);
				}
			}
		});
	}

	private static void settle(MinecraftServer server) {
		StoryWorld world = Story.world(server);
		if (world.temple().isEmpty()) {
			BlockPos found = search(server.overworld());
			Story.setWorld(server, world.withTemple(found));
			world = Story.world(server);
		}
		place = world.temple().orElseThrow();
	}

	public static BlockPos place() {
		return place;
	}

	static boolean startsIn(int chunkX, int chunkZ) {
		BlockPos at = place;
		return at != null && at.getX() >> 4 == chunkX && at.getZ() >> 4 == chunkZ;
	}

	/** Whether something that starts in this chunk could reach into the temple. */
	public static boolean near(ChunkPos chunk) {
		BlockPos at = place;
		return at != null && Math.hypot(chunk.getMiddleBlockX() - at.getX(), chunk.getMiddleBlockZ() - at.getZ()) < FREE;
	}

	static double flat(BlockPos a, BlockPos b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
	}

	// ---- where it stands ----
	/** Always the same order of places for the same seed. The first good one counts, and with every try the ground may be a little steeper. */
	static BlockPos search(ServerLevel level) {
		Random random = new Random(Hashing.sha256().hashLong(level.getSeed() ^ 0x3F3F3FL).asLong());
		BlockPos spawn = level.getRespawnData().pos();
		BlockPos last = null;
		for (int i = 0; i < TRIES; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double radius = NEAREST + random.nextDouble() * (FARTHEST - NEAREST);
			int x = (int) (Math.cos(angle) * radius);
			int z = (int) (Math.sin(angle) * radius);
			if (Math.hypot(x - spawn.getX(), z - spawn.getZ()) < FROM_SPAWN + REACH || !dry(level, x, z) || explored(level, x, z)
					|| ArenaStructure.near(level.getChunkSource().getGenerator(), level.registryAccess(), level.getChunkSource().randomState(), level.getSeed(), new ChunkPos(x >> 4, z >> 4))) {
				continue;
			}
			int[] heights = heights(level, x, z);
			int low = heights[1];
			int high = heights[heights.length - 2];
			if (low < SEA_LEVEL - 1 || high > HIGHEST) {
				continue;
			}
			last = new BlockPos(x, heights[heights.length / 2], z);
			if (high - low <= 12 + i / 6) {
				return last;
			}
		}
		if (last == null) {
			// Only water at this distance. Then it stands on its own ground in the sea.
			double angle = random.nextDouble() * Math.PI * 2;
			last = new BlockPos((int) (Math.cos(angle) * FARTHEST), SEA_LEVEL + 1, (int) (Math.sin(angle) * FARTHEST));
		}
		LoggerFactory.getLogger("crystalbound").info("No flat ground for the last temple, it stands at {}", last);
		return last;
	}

	/** No sea and no river under any corner. */
	private static boolean dry(ServerLevel level, int x, int z) {
		var source = level.getChunkSource().getGenerator().getBiomeSource();
		var sampler = level.getChunkSource().randomState().sampler();
		for (int i = -1; i <= 1; i++) {
			for (int j = -1; j <= 1; j++) {
				var biome = source.getNoiseBiome(QuartPos.fromBlock(x + i * REACH), QuartPos.fromBlock(SEA_LEVEL + 5), QuartPos.fromBlock(z + j * REACH), sampler);
				if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_DEEP_OCEAN) || biome.is(BiomeTags.IS_RIVER)) {
					return false;
				}
			}
		}
		return true;
	}

	private static int[] heights(ServerLevel level, int x, int z) {
		int[] heights = new int[25];
		for (int i = 0; i < heights.length; i++) {
			heights[i] = level.getChunkSource().getGenerator().getFirstOccupiedHeight(x + (i % 5 - 2) * REACH / 2, z + (i / 5 - 2) * REACH / 2, Heightmap.Types.OCEAN_FLOOR_WG, level,
					level.getChunkSource().randomState());
		}
		java.util.Arrays.sort(heights);
		return heights;
	}

	/** Whether somebody has been here before: then the chunks are saved without a temple. */
	private static boolean explored(ServerLevel level, int x, int z) {
		Path folder = regions(level);
		for (int i = -1; i <= 1; i += 2) {
			for (int j = -1; j <= 1; j += 2) {
				if (Files.exists(folder.resolve("r." + (x + i * (REACH + 16) >> 9) + "." + (z + j * (REACH + 16) >> 9) + ".mca"))) {
					return true;
				}
			}
		}
		return false;
	}

	static Path regions(ServerLevel level) {
		return DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
	}

	// ---- the portal ----
	/** A place of the building in the world. */
	public static BlockPos at(BlockPos plan) {
		return place.offset(plan);
	}

	/** Makes the frames, the portal, the gate and the door look like the saved state of the story, also after a new cycle. */
	public static void refresh(ServerLevel level) {
		StoryWorld world = Story.world(level.getServer());
		for (StoryBoss boss : StoryBoss.values()) {
			BlockPos pos = at(LastTemplePlan.frame(boss));
			boolean lit = world.lit() || (world.keystones() & boss.bit()) != 0;
			change(level, pos, ModBlocks.KEYSTONE_FRAME, state -> state.setValue(KeystoneFrameBlock.LIT, lit));
		}
		for (BlockPos plan : LastTemplePlan.portal()) {
			BlockPos pos = at(plan);
			if (level.isLoaded(pos) && level.getBlockState(pos.below()).is(LastTemplePlan.UNDER_PORTAL)) {
				Block wanted = world.lit() ? ModBlocks.COSMOS_PORTAL : net.minecraft.world.level.block.Blocks.AIR;
				if (!level.getBlockState(pos).is(wanted)) {
					level.setBlock(pos, wanted.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		for (BlockPos plan : LastTemplePlan.door()) {
			change(level, at(plan), ModBlocks.STAR_DOOR, state -> state.setValue(StarDoorBlock.OPEN, world.lit()));
		}
	}

	private static void change(ServerLevel level, BlockPos pos, Block block, java.util.function.UnaryOperator<BlockState> to) {
		if (level.isLoaded(pos)) {
			BlockState state = level.getBlockState(pos);
			if (state.is(block) && to.apply(state) != state) {
				level.setBlock(pos, to.apply(state), Block.UPDATE_ALL);
			}
		}
	}

	/** Somebody puts a Keystone into a frame. False if it does not belong there. */
	static boolean place(ServerPlayer player, ItemStack stack, StoryBoss frame, BlockPos pos) {
		ServerLevel level = player.level();
		StoryWorld world = Story.world(level.getServer());
		if (!(stack.getItem() instanceof KeystoneItem keystone) || keystone.boss != frame || world.lit() || (world.keystones() & frame.bit()) != 0 || !KeystoneItem.fits(stack, level)) {
			return false;
		}
		stack.consume(1, player);
		world = world.place(frame);
		Story.setWorld(level.getServer(), world);
		Vec3 at = Vec3.atCenterOf(pos).add(0, 0.6, 0);
		level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 30, 0.2, 0.3, 0.2, 0.05);
		level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.5F, 0.6F + 0.05F * Integer.bitCount(world.keystones()));
		if (world.lit()) {
			for (BlockPos plan : LastTemplePlan.portal()) {
				Vec3 spot = Vec3.atCenterOf(at(plan));
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, true, true, spot.x, spot.y + 0.5, spot.z, 40, 0.4, 0.6, 0.4, 0.2);
			}
			level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 3, 0.7F);
		}
		refresh(level);
		return true;
	}

	/** Nobody can go around the way through the dungeon by breaking the walls. */
	public static boolean isProtected(Level level, BlockPos pos) {
		BlockPos at = place;
		return at != null && level.dimension() == Level.OVERWORLD && LastTemplePlan.isProtected(pos.subtract(at));
	}
}
