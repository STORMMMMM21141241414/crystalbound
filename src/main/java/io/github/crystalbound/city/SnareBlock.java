package io.github.crystalbound.city;

import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.city.life.NetProjectile;
import io.github.crystalbound.combat.Combat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Snaps shut under the first monster, holds it for four seconds and breaks. A large one only gets hurt. */
final class SnareBlock extends Block {
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 3, 15);
	private static final int HOLD = 80;
	private static final float DAMAGE = 10;

	SnareBlock(Properties properties) {
		super(properties);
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
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos other, BlockState otherState, net.minecraft.util.RandomSource random) {
		return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	@Override
	protected void entityInside(BlockState state, Level world, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
		if (world instanceof ServerLevel level && entity instanceof Mob mob && mob instanceof Enemy && !(mob instanceof CityPerson) && !Combat.isBoss(mob) && mob.isAlive()) {
			level.destroyBlock(pos, false);
			level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.3F, 0.7F);
			mob.hurtServer(level, level.damageSources().generic(), DAMAGE);
			if (NetProjectile.isSmall(mob)) {
				Combat.hold(mob, HOLD);
			}
		}
	}
}
