package io.github.crystalbound.guild;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Whoever lights it wakes up beside it after the next death, once. See {@link Campsite}. */
final class CampfireBlock extends Block {
	private static final MapCodec<CampfireBlock> CODEC = simpleCodec(CampfireBlock::new);
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 7, 16);

	CampfireBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<CampfireBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
		if (by instanceof ServerPlayer player) {
			Campsite.light(player, pos);
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		double x = pos.getX() + 0.5;
		double z = pos.getZ() + 0.5;
		if (random.nextInt(8) == 0) {
			level.playLocalSound(x, pos.getY() + 0.5, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5F + random.nextFloat(), random.nextFloat() * 0.7F + 0.6F, false);
		}
		if (random.nextInt(3) == 0) {
			level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x + random.nextDouble() / 3 - 0.16, pos.getY() + 0.7, z + random.nextDouble() / 3 - 0.16, 0, 0.06, 0);
		}
		if (random.nextInt(5) == 0) {
			level.addParticle(ParticleTypes.LAVA, x, pos.getY() + 0.5, z, random.nextFloat() / 2, 5.0E-5, random.nextFloat() / 2);
		}
	}

	static final class CampfireItem extends BlockItem {
		CampfireItem(Block block, Properties properties) {
			super(block, properties);
		}

		@Override
		public InteractionResult place(BlockPlaceContext context) {
			if (context.getPlayer() instanceof ServerPlayer player && context.getLevel() instanceof ServerLevel level) {
				String problem = Campsite.problem(level, context.getClickedPos());
				if (problem != null) {
					player.sendOverlayMessage(Component.translatable("message.crystalbound.guild." + problem));
					// The client may already show the block and one item less.
					player.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(level, context.getClickedPos()));
					player.inventoryMenu.sendAllDataToRemote();
					return InteractionResult.FAIL;
				}
			}
			return super.place(context);
		}
	}
}
