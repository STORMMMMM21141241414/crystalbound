package io.github.crystalbound.story;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Shines in the middle of an arena after the win and leads back to the altar. */
public final class CosmosLightBlock extends Block {
	private static final MapCodec<CosmosLightBlock> CODEC = simpleCodec(CosmosLightBlock::new);

	public CosmosLightBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<CosmosLightBlock> codec() {
		return CODEC;
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
		if (entity instanceof ServerPlayer player && !player.isSpectator() && Cosmos.is(level)) {
			level.getServer().schedule(new net.minecraft.server.TickTask(level.getServer().getTickCount(), () -> {
				if (Cosmos.is(player.level())) {
					Cosmos.home(player);
				}
			}));
		}
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		for (int i = 0; i < 4; i++) {
			level.addAlwaysVisibleParticle(ParticleTypes.END_ROD, true, pos.getX() + 0.5 + random.nextGaussian() * 0.15, pos.getY() + random.nextDouble() * 9, pos.getZ() + 0.5 + random.nextGaussian() * 0.15,
					0, 0.05, 0);
		}
	}
}
