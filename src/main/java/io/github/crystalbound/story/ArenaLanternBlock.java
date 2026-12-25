package io.github.crystalbound.story;

import com.mojang.serialization.MapCodec;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.MorrowickFight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** The great lanterns in Morrowick's arena. A touch or a blow lights them again. */
public final class ArenaLanternBlock extends Block implements ArenaTouch {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	private static final MapCodec<ArenaLanternBlock> CODEC = simpleCodec(ArenaLanternBlock::new);

	public ArenaLanternBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LIT, true));
	}

	@Override
	protected MapCodec<ArenaLanternBlock> codec() {
		return CODEC;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (state.getValue(LIT)) {
			// In the fight its light can be carried away.
			return player instanceof net.minecraft.server.level.ServerPlayer bearer && fight(level, pos) instanceof MorrowickFight fight && fight.take(bearer, pos) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
		}
		light(level, pos, player);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
		if (!state.getValue(LIT)) {
			light(level, pos, player);
		}
	}

	private static MorrowickFight fight(Level level, BlockPos pos) {
		return level.getEntitiesOfClass(Boss.class, new AABB(pos).inflate(70), boss -> boss.fight() instanceof MorrowickFight && !boss.waiting() && !boss.isDeadOrDying()).stream()
				.map(boss -> (MorrowickFight) boss.fight()).findFirst().orElse(null);
	}

	private void light(Level level, BlockPos pos, Player player) {
		if (level instanceof ServerLevel server) {
			if (fight(level, pos) instanceof MorrowickFight fight && !fight.kindle(player)) {
				server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1, 0.7F);
				return;
			}
			set(server, pos, true);
			server.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 40, 0.8, 0.8, 0.8, 0.06);
			server.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.6F, 1.2F);
		}
	}

	/** The whole lantern this block belongs to. */
	public static void set(ServerLevel level, BlockPos pos, boolean lit) {
		for (BlockPos part : BlockPos.betweenClosed(pos.offset(-2, -3, -2), pos.offset(2, 3, 2))) {
			BlockState state = level.getBlockState(part);
			if (state.getBlock() instanceof ArenaLanternBlock && state.getValue(LIT) != lit) {
				level.setBlockAndUpdate(part, state.setValue(LIT, lit));
			}
		}
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT);
	}
}
