package io.github.crystalbound.nether;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** Puts the part of a {@link NetherPlan} into the world that lies in one chunk. */
public final class NetherPiece extends StructurePiece {
	private final NetherPlan plan;
	private final BlockPos middle;
	private final Rotation turn;

	NetherPiece(NetherKind kind, BlockPos middle, Rotation turn) {
		super(NetherPlaces.PIECE, 0, new BoundingBox(middle.getX() - kind.reach, middle.getY() - kind.down, middle.getZ() - kind.reach,
				middle.getX() + kind.reach, middle.getY() + kind.up, middle.getZ() + kind.reach));
		plan = NetherPlan.of(kind);
		this.middle = middle;
		this.turn = turn;
	}

	NetherPiece(StructurePieceSerializationContext context, CompoundTag tag) {
		this(NetherKind.valueOf(tag.getStringOr("Kind", "SHRINE")), new BlockPos(tag.getIntOr("X", 0), tag.getIntOr("Floor", 64), tag.getIntOr("Z", 0)),
				Rotation.values()[tag.getIntOr("Turn", 0) & 3]);
	}

	/** One at any place, for tests. */
	public static NetherPiece at(NetherKind kind, BlockPos floor) {
		return new NetherPiece(kind, floor, Rotation.NONE);
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.putString("Kind", plan.kind.name());
		tag.putInt("X", middle.getX());
		tag.putInt("Floor", middle.getY());
		tag.putInt("Z", middle.getZ());
		tag.putInt("Turn", turn.ordinal());
	}

	@Override
	public BlockPos getLocatorPosition() {
		return middle;
	}

	private BlockPos world(BlockPos pos) {
		return pos.rotate(turn).offset(middle);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos reference) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		Rotation back = switch (turn) {
			case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
			case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
			default -> turn;
		};
		for (int x = Math.max(chunkBox.minX(), boundingBox.minX()); x <= Math.min(chunkBox.maxX(), boundingBox.maxX()); x++) {
			for (int z = Math.max(chunkBox.minZ(), boundingBox.minZ()); z <= Math.min(chunkBox.maxZ(), boundingBox.maxZ()); z++) {
				BlockPos at = new BlockPos(x - middle.getX(), 0, z - middle.getZ()).rotate(back);
				for (int y = -plan.kind.down; y <= plan.kind.up; y++) {
					BlockState state = plan.get(at.getX(), y, at.getZ());
					if (state == null || state.isAir() && level.getBlockState(pos.set(x, middle.getY() + y, z)).isAir()) {
						continue;
					}
					level.setBlock(pos.set(x, middle.getY() + y, z), state.rotate(turn), Block.UPDATE_CLIENTS);
					if (!state.getFluidState().isEmpty()) {
						level.scheduleTick(pos.immutable(), state.getFluidState().getType(), 0);
					}
				}
			}
		}
		// Pillars go on until they stand on something.
		plan.feet.stream().map(this::world).filter(foot -> chunkBox.isInside(foot)).forEach(foot -> stand(level, foot));
		plan.chests.stream().map(this::world).filter(chunkBox::isInside).forEach(chest -> fill(level, chest));
		for (NetherPlan.Spot spot : plan.people) {
			BlockPos at = world(spot.pos());
			if (chunkBox.isInside(at)) {
				settle(level, spot, at);
			}
		}
		// Basalt columns of the chunks around it would grow through it.
		level.getChunk(chunk.x(), chunk.z()).setAttached(ModAttachments.TEMPLE, boundingBox);
	}

	private static void stand(WorldGenLevel level, BlockPos foot) {
		BlockState state = level.getBlockState(foot);
		for (BlockPos at = foot.below(); at.getY() > level.getMinY() + 4 && !level.getBlockState(at).isSolidRender(); at = at.below()) {
			level.setBlock(at, state, Block.UPDATE_CLIENTS);
		}
	}

	/** Loot is rolled when somebody opens the chest. */
	private void fill(ServerLevelAccessor level, BlockPos pos) {
		if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest && chest.isEmpty()) {
			// Gear for the danger of the place comes from tier/ChestLoot.
			chest.setLootTable(ResourceKey.<LootTable>create(Registries.LOOT_TABLE, Crystalbound.id("chests/nether_" + plan.kind.id())), level.getRandom().nextLong());
			chest.setChanged();
		}
	}

	private void settle(WorldGenLevel level, NetherPlan.Spot spot, BlockPos at) {
		if (spot.type().get().create(level.getLevel(), EntitySpawnReason.STRUCTURE) instanceof Mob mob) {
			mob.setPersistenceRequired();
			mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, turn.ordinal() * 90, 0);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
			level.addFreshEntityWithPassengers(mob);
		}
	}
}
