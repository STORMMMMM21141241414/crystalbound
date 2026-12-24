package io.github.crystalbound.city;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.city.plan.Canvas;
import io.github.crystalbound.worldgen.arena.Shapes;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Puts the part of a city that lies in a chunk into the world, after the caves and before everything that grows.
 * A city is far too large for a structure, so it does not wait for one: each chunk copies its own part of the plan.
 */
public final class CityBuilder {
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final BlockState WATER = Blocks.WATER.defaultBlockState();
	private static final BlockState STONE = Blocks.STONE.defaultBlockState();
	private static final int SEA_LEVEL = 63;
	/** So deep below its ground a city closes the caves. */
	private static final int SOLID = 14;
	/** For the tests: how many chunks were built and how long that took. */
	public static final AtomicInteger CHUNKS = new AtomicInteger();
	public static final AtomicLong NANOS = new AtomicLong();

	private CityBuilder() {
	}

	public static void build(ChunkAccess chunk) {
		ChunkPos pos = chunk.getPos();
		CitySite site = Cities.near(pos.getMiddleBlockX(), pos.getMiddleBlockZ(), CitySite.EDGE - CitySite.WALLS + 12);
		if (site == null) {
			return;
		}
		Canvas plan = Cities.plan(site.city());
		long start = System.nanoTime();
		for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
			for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
				column(chunk, plan, site, x, z);
			}
		}
		NANOS.addAndGet(System.nanoTime() - start);
		CHUNKS.incrementAndGet();
	}

	/** 1 where the land belongs to the city alone, 0 where it is left as it was. */
	private static double share(double far, int x, int z) {
		double wave = (Shapes.noise(x / 26.0, 40, z / 26.0) - 0.5) * 18 + (Shapes.noise(x / 9.0, 41, z / 9.0) - 0.5) * 6;
		double t = (far - CitySite.WALLS + wave * Math.clamp((far - CitySite.WALLS) / 12, 0, 1)) / (CitySite.EDGE - CitySite.WALLS);
		return 1 - Shapes.smooth(t);
	}

	private static void column(ChunkAccess chunk, Canvas plan, CitySite site, int x, int z) {
		int dx = x - site.center().getX();
		int dz = z - site.center().getZ();
		double far = Math.hypot(dx + 0.5, dz + 0.5);
		if (far >= CitySite.EDGE + 1) {
			return;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
		int base = site.center().getY();
		int floor = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
		int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
		double share = share(far, x, z);
		int goal = base + plan.ground(dx, dz);
		if (share >= 0.999) {
			own(chunk, plan, pos, base, dx, dz, goal, floor, surface);
			return;
		}
		int ground = (int) Math.round(Shapes.mix(floor, goal, share));
		boolean wet = surface > floor && surface >= SEA_LEVEL - 2;
		BlockState road = plan.top(dx, dz);
		if (ground == floor && road == null) {
			return;
		}
		// The uppermost layers move up or down with the land, so grass stays grass and sand stays sand.
		BlockState[] skin = new BlockState[5];
		for (int i = 0; i < skin.length; i++) {
			skin[i] = chunk.getBlockState(pos.setY(floor - i));
			if (skin[i].isAir() || !skin[i].getFluidState().isEmpty()) {
				skin[i] = i == 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : i < 3 ? Blocks.DIRT.defaultBlockState() : STONE;
			}
		}
		boolean under = wet && ground < SEA_LEVEL - 1;
		if (!under && wet || skin[0].is(Blocks.DIRT)) {
			// Land that rises out of the water gets its own surface.
			skin[0] = (ground <= SEA_LEVEL ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState();
			skin[1] = skin[2] = (ground <= SEA_LEVEL ? Blocks.SAND : Blocks.DIRT).defaultBlockState();
			skin[3] = skin[4] = STONE;
		}
		for (int y = Math.min(floor, ground) - 6; y <= ground; y++) {
			set(chunk, pos.setY(y), ground - y < skin.length ? y == ground && road != null && !under ? road : skin[ground - y] : y > floor - 6 ? STONE : chunk.getBlockState(pos));
		}
		for (int y = ground + 1; y <= Math.max(surface, SEA_LEVEL - 1); y++) {
			set(chunk, pos.setY(y), wet && y < SEA_LEVEL ? WATER : AIR);
		}
	}

	private static void own(ChunkAccess chunk, Canvas plan, BlockPos.MutableBlockPos pos, int base, int dx, int dz, int ground, int floor, int surface) {
		for (int y = Math.min(floor - 1, ground - SOLID); y <= ground; y++) {
			set(chunk, pos.setY(y), plan.earth(dx, y - base, dz));
		}
		int water = plan.water(dx, dz) == Canvas.DRY ? Integer.MIN_VALUE : plan.water(dx, dz) + base;
		for (int y = ground + 1; y <= Math.max(surface, water); y++) {
			set(chunk, pos.setY(y), y <= water ? WATER : AIR);
		}
		boolean special = plan.hasThing(dx, dz);
		for (int v = Canvas.LOW; v < Canvas.HIGH; v++) {
			BlockState state = special ? thing(plan, dx, v, dz) : plan.get(dx, v, dz);
			if (state == null || v + base >= chunk.getMaxY()) {
				continue;
			}
			pos.setY(v + base);
			set(chunk, pos, state);
			if (state.hasBlockEntity()) {
				entity(chunk, plan, pos, state, new BlockPos(dx, v, dz));
			}
		}
	}

	private static BlockState thing(Canvas plan, int x, int y, int z) {
		Canvas.Thing thing = plan.things.get(new BlockPos(x, y, z));
		if (thing == null) {
			return plan.get(x, y, z);
		}
		return thing.what().equals("board") ? ModBlocks.QUEST_BOARD.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, thing.front())
				: CityItems.TROPHY_STAND.defaultBlockState().setValue(TrophyStandBlock.PART, thing.number()).setValue(HorizontalDirectionalBlock.FACING, thing.front());
	}

	private static void set(ChunkAccess chunk, BlockPos pos, BlockState state) {
		if (state != null && chunk.getBlockState(pos) != state) {
			chunk.setBlockState(pos, state, 0);
		}
	}

	private static void entity(ChunkAccess chunk, Canvas plan, BlockPos pos, BlockState state, BlockPos drawn) {
		CompoundTag tag = new CompoundTag();
		tag.putInt("x", pos.getX());
		tag.putInt("y", pos.getY());
		tag.putInt("z", pos.getZ());
		String[] words = plan.signs.get(drawn);
		if (words == null) {
			// Minecraft makes the usual block entity out of it when the chunk is finished.
			tag.putString("id", "DUMMY");
		} else {
			SignText text = new SignText();
			for (int i = 0; i < words.length && i < 4; i++) {
				text = text.setMessage(i, Component.literal(words[i]));
			}
			tag.putString("id", state.getBlock() instanceof SignBlock && !(state.getBlock() instanceof CeilingHangingSignBlock || state.getBlock() instanceof WallHangingSignBlock) ? "minecraft:sign" : "minecraft:hanging_sign");
			tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(NbtOps.INSTANCE, text).getOrThrow());
			tag.putBoolean("is_waxed", true);
		}
		chunk.setBlockEntityNbt(tag);
	}
}
