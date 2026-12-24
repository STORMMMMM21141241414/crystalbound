package io.github.crystalbound.place;

import com.mojang.serialization.MapCodec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
	/** What only one kind of place gives. */
	private static final Map<PlaceKind, Block> TREASURES = new LinkedHashMap<>();

	static final Block CHEST = block("travelers_chest", ChestBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1, 3600000)
			.sound(SoundType.WOOD).lightLevel(state -> 5).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
	static final BlockEntityType<TravelersChest> CHEST_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Crystalbound.id("travelers_chest"),
			FabricBlockEntityTypeBuilder.create(TravelersChest::new, CHEST).build());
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

	private static void treasure(PlaceKind kind, String name, MapColor color, SoundType sound, int light, VoxelShape shape, VoxelShape turned) {
		Block block = block(name, p -> new Facing(p, shape, turned), BlockBehaviour.Properties.of().mapColor(color).strength(1, 6).sound(sound).lightLevel(state -> light).noOcclusion());
		ModItems.item(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix().rarity(Rarity.UNCOMMON).component(DataComponents.LORE,
				new ItemLore(List.of(Component.translatable("item.crystalbound.place_treasure", Component.translatable("structure.crystalbound.place_" + kind.id()))
						.withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))))));
		TREASURES.put(kind, block);
	}

	static void register() {
		treasure(PlaceKind.FALLEN_WATCHTOWER, "watch_banner", MapColor.COLOR_LIGHT_BLUE, SoundType.WOOD, 0, Block.box(2, 0, 6, 14, 16, 10), Block.box(6, 0, 2, 10, 16, 14));
		treasure(PlaceKind.HUNTERS_REST, "stag_trophy", MapColor.WOOD, SoundType.WOOD, 0, Block.box(2, 1, 8, 14, 15, 16), Block.box(1, 1, 2, 16, 15, 14));
		treasure(PlaceKind.SUNKEN_CARAVAN, "bottled_ship", MapColor.COLOR_CYAN, SoundType.GLASS, 3, Block.box(1, 0, 4, 15, 11, 12), Block.box(4, 0, 1, 12, 11, 15));
		treasure(PlaceKind.TOLL_BRIDGE, "toll_bell", MapColor.GOLD, SoundType.METAL, 0, Block.box(3, 0, 5, 13, 16, 11), Block.box(5, 0, 3, 11, 16, 13));
		treasure(PlaceKind.OLD_BATTLEFIELD, "soldiers_helm", MapColor.METAL, SoundType.METAL, 0, Block.box(4, 0, 4, 12, 16, 12), Block.box(4, 0, 4, 12, 16, 12));
		treasure(PlaceKind.WINDMILL_FARM, "little_windmill", MapColor.WOOD, SoundType.WOOD, 0, Block.box(3, 0, 3, 13, 16, 13), Block.box(3, 0, 3, 13, 16, 13));
		treasure(PlaceKind.STAR_OBSERVATORY, "brass_orrery", MapColor.GOLD, SoundType.METAL, 11, Block.box(2, 0, 2, 14, 14, 14), Block.box(2, 0, 2, 14, 14, 14));
		treasure(PlaceKind.FORGOTTEN_MINE, "crystal_cart", MapColor.COLOR_PURPLE, SoundType.METAL, 9, Block.box(2, 0, 1, 14, 14, 15), Block.box(1, 0, 2, 15, 14, 14));
		treasure(PlaceKind.GIANTS_TABLE, "giants_thimble", MapColor.METAL, SoundType.METAL, 0, Block.box(2, 0, 2, 14, 15, 14), Block.box(2, 0, 2, 14, 15, 14));
		treasure(PlaceKind.SMUGGLERS_DEN, "smugglers_lantern", MapColor.COLOR_PURPLE, SoundType.LANTERN, 13, Block.box(4, 0, 4, 12, 14, 12), Block.box(4, 0, 4, 12, 14, 12));
	}

	public static Block treasure(PlaceKind kind) {
		return TREASURES.get(kind);
	}

	public static List<Block> all() {
		List<Block> all = new ArrayList<>(TREASURES.values());
		all.addAll(List.of(CHEST, NOTICE, CARGO, WEAPON, TELESCOPE));
		return all;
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
