package io.github.crystalbound.story;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The stone on the altar of a temple. Whoever touches it is pulled into the arena. */
public final class StoryAltarBlock extends Block {
	public static final IntegerProperty BOSS = IntegerProperty.create("boss", 0, StoryBoss.values().length - 1);
	private static final MapCodec<StoryAltarBlock> CODEC = simpleCodec(StoryAltarBlock::new);
	private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

	public StoryAltarBlock(Properties properties) {
		super(properties);
	}

	public BlockState of(StoryBoss boss) {
		return defaultBlockState().setValue(BOSS, boss.ordinal());
	}

	@Override
	protected MapCodec<StoryAltarBlock> codec() {
		return CODEC;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level instanceof ServerLevel server) {
			StoryTravel.touch(StoryBoss.values()[state.getValue(BOSS)], server, pos, player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 1, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.02 + random.nextDouble() * 0.04, 0);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BOSS);
	}
}
