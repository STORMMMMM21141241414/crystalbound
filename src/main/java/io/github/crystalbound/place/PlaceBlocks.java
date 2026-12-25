package io.github.crystalbound.place;

import com.mojang.serialization.MapCodec;
import io.github.crystalbound.Crystalbound;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The blocks of the places. Models and textures come from tools/places.py. */
public final class PlaceBlocks {
	/** Little blocks from before 1.0.8 that only stood around. In old worlds they turn into air and in inventories into an emerald. */
	private static final List<String> GONE = List.of("watch_banner", "stag_trophy", "bottled_ship", "toll_bell", "soldiers_helm", "little_windmill", "brass_orrery", "crystal_cart", "thimble_vase", "smugglers_lantern");

	static final Block CHEST = block("travelers_chest", ChestBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1, 3600000)
			.sound(SoundType.WOOD).lightLevel(state -> 5).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
	/** The contract of a Hunter's Rest. */
	static final Block NOTICE = block("hunters_notice", p -> new Station(p, Block.box(1, 0, 6, 15, 16, 10), Block.box(6, 0, 1, 10, 16, 15)), firm(MapColor.WOOD, SoundType.WOOD));
	/** Lies in a wreck until somebody takes it. */
	static final Block CARGO = block("sunken_cargo", p -> new Station(p, Block.box(1, 0, 2, 15, 12, 14), Block.box(2, 0, 1, 14, 12, 15)), firm(MapColor.WOOD, SoundType.WOOD).lightLevel(state -> 7));
	/** A weapon of a fallen soldier in the ground. */
	static final Block WEAPON = block("stuck_weapon", p -> new Station(p, Block.box(5, 0, 5, 11, 15, 11), Block.box(5, 0, 5, 11, 15, 11)), firm(MapColor.METAL, SoundType.METAL).noCollision());
	static final Block TELESCOPE = block("star_telescope", Telescope::new, firm(MapColor.GOLD, SoundType.COPPER));

	private PlaceBlocks() {
	}

	private static BlockBehaviour.Properties firm(MapColor color, SoundType sound) {
		return BlockBehaviour.Properties.of().mapColor(color).strength(-1, 3600000).sound(sound).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK);
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	static void register() {
		for (String name : GONE) {
			BuiltInRegistries.BLOCK.addAlias(Crystalbound.id(name), Identifier.withDefaultNamespace("air"));
			BuiltInRegistries.ITEM.addAlias(Crystalbound.id(name), Identifier.withDefaultNamespace("emerald"));
		}
		TravelersChest.register();
	}

	public static List<Block> all() {
		return List.of(CHEST, NOTICE, CARGO, WEAPON, TELESCOPE);
	}

	/** Looks at whoever places it. */
	private static class Facing extends HorizontalDirectionalBlock {
		private final VoxelShape north;
		private final VoxelShape east;

		/** {@code shape} is for the north and south, {@code turned} for the others. */
		Facing(BlockBehaviour.Properties properties, VoxelShape shape, VoxelShape turned) {
			super(properties);
			north = shape;
			east = turned;
			registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
		}

		@Override
		protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
			return simpleCodec(p -> new Facing(p, north, east));
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return state.getValue(FACING).getAxis() == Direction.Axis.Z ? north : east;
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING);
		}
	}

	/** Belongs to a place, which decides what happens on a click. */
	private static final class Station extends Facing {
		Station(BlockBehaviour.Properties properties, VoxelShape shape, VoxelShape turned) {
			super(properties, shape, turned);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer server) {
				Places.use(server, pos, state);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Turns by an eighth with every click. */
	static final class Telescope extends Block {
		static final IntegerProperty WAY = IntegerProperty.create("way", 0, 7);
		private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 24, 14);

		Telescope(BlockBehaviour.Properties properties) {
			super(properties);
			registerDefaultState(stateDefinition.any().setValue(WAY, 0));
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return SHAPE;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer server) {
				Places.use(server, pos, state);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(WAY);
		}
	}

	/** See {@link TravelersChest}. */
	private static final class ChestBlock extends Facing implements EntityBlock {
		ChestBlock(BlockBehaviour.Properties properties) {
			super(properties, Block.box(1, 0, 2, 15, 13, 14), Block.box(2, 0, 1, 14, 13, 15));
		}

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
			return new TravelersChest(pos, state);
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof TravelersChest chest && Places.mayOpen(server, pos)) {
				chest.open(server);
			}
			return InteractionResult.SUCCESS;
		}
	}
}
