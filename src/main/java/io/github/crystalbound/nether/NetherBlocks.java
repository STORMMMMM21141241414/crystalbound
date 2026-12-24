package io.github.crystalbound.nether;

import io.github.crystalbound.boss.Boss;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The blocks with which the bosses of the Nether are called and fought. What happens then is in {@link Halls}. */
public final class NetherBlocks {
	public static final EnumProperty<NetherKind> KIND = EnumProperty.create("kind", NetherKind.class);
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** A valve that is open, a trophy that is gone. */
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** From the lowest to the highest. */
	public static final IntegerProperty TONE = IntegerProperty.create("tone", 0, 3);
	/** Whether a chime belongs to the hall of Achroma and not to a riddle beside it. */
	public static final BooleanProperty STAGE = BooleanProperty.create("stage");

	private NetherBlocks() {
	}

	/** Marks the middle of a hall, below its floor. */
	static final class Heart extends Block {
		private static final MapCodec<Heart> CODEC = simpleCodec(Heart::new);

		Heart(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected MapCodec<Heart> codec() {
			return CODEC;
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(KIND);
		}
	}

	/** Has a front. */
	abstract static class Facing extends Block {
		private final Function<Direction, VoxelShape> shape;

		Facing(BlockBehaviour.Properties properties, VoxelShape north) {
			super(properties);
			var shapes = Shapes.rotateHorizontal(north);
			shape = shapes::get;
			registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING);
		}

		@Override
		protected BlockState rotate(BlockState state, Rotation rotation) {
			return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return shape.apply(state.getValue(FACING));
		}
	}

	/** One of the three valves of the refinery. */
	static final class Valve extends Facing {
		private static final MapCodec<Valve> CODEC = simpleCodec(Valve::new);

		Valve(BlockBehaviour.Properties properties) {
			super(properties, box(2, 2, 9, 14, 14, 16));
			registerDefaultState(defaultBlockState().setValue(OPEN, false));
		}

		@Override
		protected MapCodec<Valve> codec() {
			return CODEC;
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(OPEN);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (level instanceof ServerLevel server) {
				Halls.valve(server, pos, state, player);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Rings when it is hit or touched. */
	static final class Chime extends Block {
		private static final MapCodec<Chime> CODEC = simpleCodec(Chime::new);

		Chime(BlockBehaviour.Properties properties) {
			super(properties);
			registerDefaultState(defaultBlockState().setValue(TONE, 0).setValue(LIT, false).setValue(STAGE, false));
		}

		@Override
		protected MapCodec<Chime> codec() {
			return CODEC;
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(TONE, LIT, STAGE);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (level instanceof ServerLevel server) {
				Songs.touched(server, pos, state, player);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
			if (level instanceof ServerLevel server) {
				Songs.touched(server, pos, state, player);
			}
		}

		@Override
		protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
			if (state.getValue(LIT)) {
				level.setBlockAndUpdate(pos, state.setValue(LIT, false));
			}
		}
	}

	/** The crown of antlers on the wall of the lodge. */
	static final class Trophy extends Facing {
		private static final MapCodec<Trophy> CODEC = simpleCodec(Trophy::new);

		Trophy(BlockBehaviour.Properties properties) {
			super(properties, box(1, 1, 8, 15, 15, 16));
			registerDefaultState(defaultBlockState().setValue(OPEN, false));
		}

		@Override
		protected MapCodec<Trophy> codec() {
			return CODEC;
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(OPEN);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (level instanceof ServerLevel server) {
				Halls.trophy(server, pos, state, player);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Waits for a netherite scrap. */
	static final class Mouth extends Facing {
		private static final MapCodec<Mouth> CODEC = simpleCodec(Mouth::new);

		Mouth(BlockBehaviour.Properties properties) {
			super(properties, box(0, 0, 4, 16, 16, 16));
		}

		@Override
		protected MapCodec<Mouth> codec() {
			return CODEC;
		}

		@Override
		protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
			if (!stack.is(Items.NETHERITE_SCRAP)) {
				return InteractionResult.TRY_WITH_EMPTY_HAND;
			}
			if (level instanceof ServerLevel server && Halls.furnace(server, pos, player)) {
				stack.consume(1, player);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer server) {
				Halls.say(server, "furnace");
			}
			return InteractionResult.SUCCESS;
		}

		/** Somebody has thrown it. */
		@Override
		protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
			if (level instanceof ServerLevel server && entity instanceof ItemEntity item && item.getItem().is(Items.NETHERITE_SCRAP) && Halls.furnace(server, pos, item.getOwner())) {
				item.getItem().shrink(1);
				if (item.getItem().isEmpty()) {
					item.discard();
				}
			}
		}
	}

	/** On it lies what Pyrrhex is forging. */
	static final class GreatAnvil extends Facing {
		private static final MapCodec<GreatAnvil> CODEC = simpleCodec(GreatAnvil::new);

		GreatAnvil(BlockBehaviour.Properties properties) {
			super(properties, box(1, 0, 3, 15, 16, 13));
		}

		@Override
		protected MapCodec<GreatAnvil> codec() {
			return CODEC;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (level instanceof ServerLevel server) {
				Halls.anvil(server, pos, player);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
			if (level instanceof ServerLevel server) {
				Halls.anvil(server, pos, player);
			}
		}
	}

	/** Stands on the ceiling. */
	static final class Throne extends Facing {
		private static final MapCodec<Throne> CODEC = simpleCodec(Throne::new);

		Throne(BlockBehaviour.Properties properties) {
			super(properties, box(1, 6, 1, 15, 16, 15));
		}

		@Override
		protected MapCodec<Throne> codec() {
			return CODEC;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer server) {
				Halls.sit(server.level(), pos, state, server);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Heals everybody once a day. */
	static final class ShrineStone extends Block {
		private static final MapCodec<ShrineStone> CODEC = simpleCodec(ShrineStone::new);
		private static final VoxelShape SHAPE = box(3, 0, 3, 13, 14, 13);

		ShrineStone(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected MapCodec<ShrineStone> codec() {
			return CODEC;
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return SHAPE;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer server) {
				Halls.pray(server, pos);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Chains that run up and down by themselves. */
	static final class MovingChain extends RotatedPillarBlock {
		private static final VoxelShape UPRIGHT = box(5, 0, 5, 11, 16, 11);
		private static final VoxelShape EAST = box(0, 5, 5, 16, 11, 11);
		private static final VoxelShape SOUTH = box(5, 5, 0, 11, 11, 16);

		MovingChain(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return switch (state.getValue(AXIS)) {
				case X -> EAST;
				case Y -> UPRIGHT;
				case Z -> SOUTH;
			};
		}
	}

	/** Shows where the hunter has gone. Those of a fight fade, see {@link #OPEN}. */
	static final class Footprint extends Facing {
		private static final MapCodec<Footprint> CODEC = simpleCodec(Footprint::new);

		Footprint(BlockBehaviour.Properties properties) {
			super(properties, box(3, 0, 1, 13, 1, 15));
			registerDefaultState(defaultBlockState().setValue(OPEN, false));
		}

		@Override
		protected MapCodec<Footprint> codec() {
			return CODEC;
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(OPEN);
		}

		@Override
		protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
			if (state.getValue(OPEN)) {
				level.removeBlock(pos, false);
			}
		}
	}

	/** A trap of the hunter. It goes when the hunt is over. */
	static final class Trap extends Block {
		private static final MapCodec<Trap> CODEC = simpleCodec(Trap::new);
		private static final VoxelShape SHAPE = box(1, 0, 1, 15, 2, 15);

		Trap(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected MapCodec<Trap> codec() {
			return CODEC;
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return SHAPE;
		}

		@Override
		protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
			if (!(Halls.boss(level, pos) instanceof Boss boss) || boss.waiting()) {
				level.removeBlock(pos, false);
			} else {
				level.scheduleTick(pos, this, 100);
			}
		}

		@Override
		protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean moved) {
			level.scheduleTick(pos, this, 100);
		}
	}
}
