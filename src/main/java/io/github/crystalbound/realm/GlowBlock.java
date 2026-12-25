package io.github.crystalbound.realm;

import io.github.crystalbound.gear.Gear;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The light around somebody in the Lantern Set. It vanishes by itself when they walk on. */
public final class GlowBlock extends AirBlock {
	private static final int CHECK = 10;
	private static final double NEAR = 1.6;

	public GlowBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
		level.scheduleTick(pos, this, CHECK);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.players().stream().anyMatch(p -> p.getEyePosition().distanceTo(pos.getCenter()) < NEAR && Gear.fullSet(p).equals("lantern"))) {
			level.scheduleTick(pos, this, CHECK);
		} else {
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		}
	}
}
