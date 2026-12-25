package io.github.crystalbound.story.last;

import com.mojang.serialization.MapCodec;
import io.github.crystalbound.story.ArenaTouch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Whoever touches it comes back here after a death. */
public final class RestStoneBlock extends Block implements ArenaTouch {
	private static final MapCodec<RestStoneBlock> CODEC = simpleCodec(RestStoneBlock::new);
	private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 15, 14);

	public RestStoneBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<RestStoneBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer server && level instanceof ServerLevel world) {
			// In front of the stone, on the side of whoever touches it.
			BlockPos spot = pos.relative(player.getDirection().getOpposite());
			server.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(level.dimension(), spot, player.getYRot(), 0), true), false);
			server.sendOverlayMessage(Component.translatable("message.crystalbound.rest_stone"));
			world.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 25, 0.3, 0.4, 0.3, 0.03);
			level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 1, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}
}
