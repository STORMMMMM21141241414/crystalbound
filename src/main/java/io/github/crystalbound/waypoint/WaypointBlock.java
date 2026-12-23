package io.github.crystalbound.waypoint;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A crystal between golden claws. What it is called and where it leads is kept in {@link Waypoints}. */
public final class WaypointBlock extends Block {
	public static final EnumProperty<WaypointColor> COLOR = EnumProperty.create("color", WaypointColor.class);
	private static final MapCodec<WaypointBlock> CODEC = simpleCodec(WaypointBlock::new);
	private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 3, 15), box(3, 3, 3, 13, 6, 13), box(5, 6, 5, 11, 16, 11));

	WaypointBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(COLOR, WaypointColor.AMETHYST));
	}

	@Override
	protected MapCodec<WaypointBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(COLOR);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
		if (level instanceof ServerLevel world) {
			Waypoints.placed(world, pos.immutable(), by instanceof ServerPlayer player ? player : null);
		}
	}

	/** At once, even if nobody is near. What does not tell the block is found by the check in {@link Waypoints}. */
	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
		Waypoints.remove(level.getServer(), GlobalPos.of(level.dimension(), pos.immutable()));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player user, BlockHitResult hit) {
		if (user instanceof ServerPlayer player) {
			Waypoints.open(player, pos.immutable(), false);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		double angle = random.nextDouble() * Math.PI * 2;
		double radius = 0.3 + random.nextDouble() * 0.35;
		level.addParticle(new DustParticleOptions(state.getValue(COLOR).rgb, 0.7F), pos.getX() + 0.5 + Math.cos(angle) * radius, pos.getY() + 0.3 + random.nextDouble() * 1.1, pos.getZ() + 0.5 + Math.sin(angle) * radius, 0, 0.02, 0);
		if (random.nextInt(6) == 0) {
			level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + Math.cos(angle) * 0.3, pos.getY() + 0.9, pos.getZ() + 0.5 + Math.sin(angle) * 0.3, 0, 0.03, 0);
		}
	}

	static final class WaypointItem extends BlockItem {
		WaypointItem(Block block, Properties properties) {
			super(block, properties);
		}

		@Override
		public InteractionResult place(BlockPlaceContext context) {
			if (context.getPlayer() instanceof ServerPlayer player && context.getLevel() instanceof ServerLevel level && !Waypoints.allowed(level, context.getClickedPos(), player)) {
				Waypoints.tell(player, "forbidden");
				// The client may already show the block and one item less.
				player.connection.send(new ClientboundBlockUpdatePacket(level, context.getClickedPos()));
				player.inventoryMenu.sendAllDataToRemote();
				return InteractionResult.FAIL;
			}
			return super.place(context);
		}
	}
}
