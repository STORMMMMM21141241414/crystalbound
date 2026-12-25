package io.github.crystalbound.story.last;

import com.mojang.serialization.MapCodec;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.ArenaTouch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One of twelve around the portal in the last temple. Takes the Keystone of one boss. */
public final class KeystoneFrameBlock extends Block implements ArenaTouch {
	public static final IntegerProperty BOSS = IntegerProperty.create("boss", 0, StoryBoss.values().length - 1);
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	private static final MapCodec<KeystoneFrameBlock> CODEC = simpleCodec(KeystoneFrameBlock::new);
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

	public KeystoneFrameBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(BOSS, 0).setValue(LIT, false));
	}

	public BlockState of(StoryBoss boss) {
		return defaultBlockState().setValue(BOSS, boss.ordinal());
	}

	public static StoryBoss boss(BlockState state) {
		return StoryBoss.values()[state.getValue(BOSS)];
	}

	@Override
	protected MapCodec<KeystoneFrameBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		if (level.isClientSide()) {
			return stack.getItem() instanceof io.github.crystalbound.story.KeystoneItem ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		return LastTemple.place() != null && LastTemple.place((ServerPlayer) player, stack, boss(state), pos) ? InteractionResult.SUCCESS_SERVER : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (state.getValue(LIT) && random.nextInt(3) == 0) {
			level.addParticle(new DustParticleOptions(boss(state).color, 1), pos.getX() + random.nextDouble(), pos.getY() + 0.9 + random.nextDouble() * 0.7, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
		}
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BOSS, LIT);
	}
}
