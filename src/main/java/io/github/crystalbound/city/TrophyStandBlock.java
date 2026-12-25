package io.github.crystalbound.city;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.core.BossTrophy;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shows the part of a boss. A click goes through the bosses of the story the player has beaten, a click with the core of another boss shows that one.
 * The core itself stays with the player.
 */
public final class TrophyStandBlock extends Block {
	/** Nothing, then every {@link StoryBoss}, then every {@link BossTrophy}. */
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, StoryBoss.values().length + BossTrophy.values().length);
	private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 14, 13);

	TrophyStandBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(PART, 0).setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PART, HorizontalDirectionalBlock.FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		for (BossTrophy trophy : BossTrophy.values()) {
			if (stack.is(ModItems.byName(trophy.core))) {
				show(level, pos, state, StoryBoss.values().length + 1 + trophy.ordinal());
				return InteractionResult.SUCCESS;
			}
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player user, BlockHitResult hit) {
		if (user instanceof ServerPlayer player && (Cities.at(level, pos) == null || CityBuilding.isBuilt(level, pos))) {
			int count = StoryBoss.values().length;
			int now = state.getValue(PART) > count ? 0 : state.getValue(PART);
			int next = 0;
			for (int i = now + 1; i <= count && next == 0; i++) {
				next = Story.progress(player).hasBeaten(StoryBoss.values()[i - 1]) ? i : 0;
			}
			if (next == 0 && now == 0) {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.city.no_trophy"));
			}
			show(level, pos, state, next);
		}
		return InteractionResult.SUCCESS;
	}

	private static void show(Level level, BlockPos pos, BlockState state, int part) {
		if (!level.isClientSide()) {
			level.setBlockAndUpdate(pos, state.setValue(PART, part));
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 0.9F);
		}
	}
}
