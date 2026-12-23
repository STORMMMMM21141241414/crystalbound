package io.github.crystalbound.story.temple;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.worldgen.WorldGen;
import io.github.crystalbound.worldgen.arena.Shapes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Brightness;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.Vec3;

/** Fits the ground to the temple and puts the part of the {@link TemplePlan} there that lies in one chunk. */
public final class StoryTemplePiece extends StructurePiece {
	/** On the beam of light in the hall. */
	public static final String BEAM = "crystalbound_beam";
	private static final float BEAM_WIDTH = 1.6F;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	/** Paved this far around the lowest step. */
	private static final double PAVED = 5.5;

	private final TempleSite site;

	StoryTemplePiece(TempleSite site) {
		super(WorldGen.STORY_TEMPLE_PIECE, 0, site.box());
		this.site = site;
	}

	public StoryTemplePiece(StructurePieceSerializationContext context, CompoundTag tag) {
		this(TempleSite.load(tag));
	}

	/** A temple at any place, for tests. */
	public static StoryTemplePiece at(StoryBoss boss, BlockPos ground, boolean cave) {
		return new StoryTemplePiece(new TempleSite(boss, ground.getX(), ground.getY(), ground.getZ(), cave ? Rotation.CLOCKWISE_180 : Rotation.NONE, cave, cave ? ground.getY() + 3 : ground.getY() - StoryTempleStructure.BELOW));
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		site.save(tag);
	}

	public StoryBoss boss() {
		return site.boss();
	}

	/** Where the beam of light stands in the hall. */
	public BlockPos middle() {
		return world(TemplePlan.MIDDLE);
	}

	/** See {@link TempleSite#space}. */
	BoundingBox space() {
		return site.space();
	}

	public ArenaSite arena() {
		return site.arena();
	}

	/** The piece with its arena. */
	public ArenaPiece below() {
		return new ArenaPiece(site.arena(), site.turn());
	}

	/** Turns a place of the plan, where the entrance looks north and 0 is the ground, into one of the world. */
	public BlockPos world(BlockPos plan) {
		return site.world(plan.getX(), plan.getY(), plan.getZ());
	}

	/** What the temple has at a place of the plan, or null where it leaves the landscape alone. For tests. */
	public BlockState planned(BlockPos plan) {
		BlockState state = TemplePlan.of(site.boss()).get(plan.getX(), plan.getY(), plan.getZ());
		return state == null ? null : state.rotate(site.turn());
	}

	public boolean cave() {
		return site.cave();
	}

	@Override
	public BlockPos getLocatorPosition() {
		return middle();
	}

	/** Blocks between a place and the lowest step. */
	double distance(BlockPos pos) {
		BlockPos plan = site.plan(pos.getX(), pos.getZ());
		return TempleSite.outside(plan.getX(), plan.getZ());
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
		TemplePlan plan = TemplePlan.of(site.boss());
		TemplePalette look = TemplePalette.of(site.boss());
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = Math.max(chunkBox.minX(), boundingBox.minX()); x <= Math.min(chunkBox.maxX(), boundingBox.maxX()); x++) {
			for (int z = Math.max(chunkBox.minZ(), boundingBox.minZ()); z <= Math.min(chunkBox.maxZ(), boundingBox.maxZ()); z++) {
				BlockPos at = site.plan(x, z);
				ground(level, look, at.getX(), at.getZ(), pos.set(x, 0, z));
				for (int y = 0; y <= TemplePlan.HEIGHT; y++) {
					BlockState state = plan.get(at.getX(), y, at.getZ());
					if (state != null) {
						pos.set(x, site.floor() + y, z);
						if (!state.isAir() || !level.getBlockState(pos).isAir()) {
							level.setBlock(pos, state.rotate(site.turn()), Block.UPDATE_CLIENTS);
						}
					}
				}
			}
		}
		if (!site.cave()) {
			TempleWay.build(level, chunkBox, look, site.arena(), site.turn(), ArenaPiece.top(site.arena()), Integer.MAX_VALUE);
		}
		if (chunkBox.isInside(middle())) {
			beams(level);
		}
	}

	/** Digs or fills one column, so that nobody has to climb to the steps. */
	private void ground(WorldGenLevel level, TemplePalette look, int px, int pz, BlockPos.MutableBlockPos pos) {
		double out = TempleSite.outside(px, pz);
		if (out > TempleSite.APRON + (site.cave() ? 1.5 : 0)) {
			return;
		}
		int x = pos.getX();
		int z = pos.getZ();
		int floor = site.floor();
		boolean way = Math.abs(px) <= 3 && pz < 0;
		// Nothing grows on stones, so the front stays visible in a forest.
		boolean square = pz < -TemplePlan.DEEP && Math.abs(px) < TemplePlan.WIDE - 3 && out < TempleSite.APRON - 2.5 - Shapes.noise(px / 4.0, 6, pz / 4.0) * 3;
		boolean paved = square || out <= PAVED + Shapes.noise(px / 3.0, 2, pz / 3.0) * 3 - 1.5 || way && out < TempleSite.APRON - 1 - Shapes.chance(px, 4, pz) * 3;
		BlockState path = look.path().at(px, 0, pz);
		if (site.cave()) {
			// The ceiling comes down towards the edge.
			double share = out / TempleSite.APRON + Shapes.noise(px / 6.0, 8, pz / 6.0) * 0.25;
			int top = share >= 1 ? 0 : (int) (TempleSite.CAVERN * Math.sqrt(1 - share * share) - Shapes.noise(px / 4.0, 1, pz / 4.0) * 3);
			for (int y = 1; y <= top; y++) {
				level.setBlock(pos.set(x, floor + y, z), AIR, Block.UPDATE_CLIENTS);
			}
			// Water and lava stay outside.
			for (int y = top > 0 ? top + 1 : 0; y <= TempleSite.CAVERN; y++) {
				if (!level.getFluidState(pos.set(x, floor + y, z)).isEmpty()) {
					level.setBlock(pos, (floor + y < 0 ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
			if (top > 0) {
				fill(level, 0, look, path, path, pos, x, z);
			}
			return;
		}
		int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1 - floor;
		// Flat beside the steps, then a slope that one can still walk until it meets the landscape. Only before the entrance it stays that gentle.
		boolean front = pz < 0 && Math.abs(px) <= 10;
		double free = Math.max(0, out - 4) * 0.95 + (front ? 0 : Math.max(0, out - 8) * 2.5);
		if (TemplePlan.of(site.boss()).get(px, 0, pz) != null) {
			// What stands beside the temple needs firm ground as well.
			free = 0;
		}
		int height = (int) Math.rint(Math.clamp(ground, -free, free));
		BlockState top = level.getBlockState(pos.set(x, floor + ground, z));
		if (!top.isSolidRender()) {
			top = Blocks.GRASS_BLOCK.defaultBlockState();
		}
		BlockState below = top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.PODZOL) || top.is(Blocks.MYCELIUM) ? Blocks.DIRT.defaultBlockState() : top;
		// Trees and hills above it
		int highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1 - floor;
		for (int y = height + 1; y <= (out <= 7 || height < ground ? Math.max(highest, ground) : ground); y++) {
			if (!level.getBlockState(pos.set(x, floor + y, z)).isAir()) {
				level.setBlock(pos, AIR, Block.UPDATE_CLIENTS);
			}
		}
		if (height != ground || paved) {
			fill(level, height, look, paved ? path : top, out < 1 ? null : below, pos, x, z);
		}
	}

	/** One block on top, then what is below it until something firm comes. Null stands for the stones of the temple. */
	private void fill(WorldGenLevel level, int height, TemplePalette look, BlockState top, BlockState below, BlockPos.MutableBlockPos pos, int x, int z) {
		level.setBlock(pos.set(x, site.floor() + height, z), top, Block.UPDATE_CLIENTS);
		for (int y = height - 1; y >= height - (site.cave() ? TempleSite.DEPTH : TempleSite.SEABED); y--) {
			BlockState there = level.getBlockState(pos.set(x, site.floor() + y, z));
			boolean firm = there.isSolidRender() && !there.is(BlockTags.LOGS) && !there.is(BlockTags.LEAVES);
			if (firm && y < height - 2) {
				break;
			}
			if (!firm || there.is(Blocks.GRASS_BLOCK)) {
				level.setBlock(pos, below == null ? look.stone().at(x, y, z) : below, Block.UPDATE_CLIENTS);
			}
		}
	}

	/** Up to the ceiling or, where the roof is torn open, up to the sky. The other one comes from the end of the stairs. */
	private void beams(WorldGenLevel level) {
		Vec3 middle = Vec3.atBottomCenterOf(middle());
		beam(level, middle, Math.min(site.cave() ? 28 : 60, TemplePlan.of(site.boss()).beam), BEAM);
		if (!site.cave()) {
			double low = site.arena().center().getY();
			// In parts, since something as high as the stairs would vanish for whoever stands above it.
			int parts = (int) Math.ceil((middle.y - low) / 16);
			for (int i = 0; i < parts; i++) {
				double height = (middle.y - low) / parts;
				beam(level, new Vec3(middle.x, low + i * height, middle.z), (float) height, BEAM + "_below");
			}
		}
	}

	private static void beam(WorldGenLevel level, Vec3 at, float height, String tag) {
		Display.BlockDisplay beam = EntityType.BLOCK_DISPLAY.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		// The light of the arenas is two blocks high.
		beam.setBlockState(ModBlocks.COSMOS_LIGHT.defaultBlockState());
		beam.setTransformation(new com.mojang.math.Transformation(new org.joml.Vector3f(-BEAM_WIDTH / 2, 0, -BEAM_WIDTH / 2), new org.joml.Quaternionf(),
				new org.joml.Vector3f(BEAM_WIDTH, height / 2, BEAM_WIDTH), new org.joml.Quaternionf()));
		beam.setBrightnessOverride(Brightness.FULL_BRIGHT);
		beam.setPos(at);
		beam.addTag(tag);
		level.addFreshEntity(beam);
	}
}
