package io.github.crystalbound.city;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SpongeBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Players may build in a city and take away again what they have built. Its own blocks stay as they are. */
public final class CityBuilding {
	private CityBuilding() {
	}

	/** Whether a player has put the block there. */
	public static boolean isBuilt(Level level, BlockPos pos) {
		Set<BlockPos> built = level.getChunkAt(pos).getAttached(CityAttachments.BUILT);
		return built != null && built.contains(pos);
	}

	/** Whether this click on a block of a city may put another one beside it. */
	public static boolean builds(Player player, InteractionHand hand, BlockPos pos) {
		return player.getItemInHand(hand).getItem() instanceof BlockItem && Cities.at(player.level(), pos) != null;
	}

	/** Free places are open to those who hold a block, and nobody loses the use of what they have built. */
	static boolean allows(Level level, Player player, BlockPos pos) {
		return isBuilt(level, pos) || level.isEmptyBlock(pos) && (builds(player, InteractionHand.MAIN_HAND, pos) || builds(player, InteractionHand.OFF_HAND, pos));
	}

	/**
	 * Whether this block may not go there. Some would change the city around them, and one that joins another of its kind, such as a second slab,
	 * would take it along when it is broken.
	 */
	public static boolean refuses(ServerLevel level, Player player, BlockPos pos, BlockState state) {
		if (player == null || player.isCreative() || Cities.at(level, pos) == null) {
			return false;
		}
		Block block = state.getBlock();
		return block instanceof TntBlock || block instanceof PistonBaseBlock || block instanceof SpongeBlock || level.getBlockState(pos).is(block) && !isBuilt(level, pos);
	}

	/** The client already shows the block and one item less. */
	public static void refused(ServerPlayer player, BlockPos pos) {
		player.sendOverlayMessage(Component.translatable("message.crystalbound.city.not_here"));
		player.connection.send(new ClientboundBlockUpdatePacket(player.level(), pos));
		player.inventoryMenu.sendAllDataToRemote();
	}

	public static void placed(ServerLevel level, BlockPos pos, BlockState state) {
		if (Cities.at(level, pos) == null) {
			return;
		}
		remember(level, pos);
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			remember(level, state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below());
		} else if (state.getBlock() instanceof BedBlock) {
			remember(level, pos.relative(BedBlock.getConnectedDirection(state)));
		}
		falls(level, pos);
	}

	static void broken(ServerLevel level, BlockPos pos) {
		Set<BlockPos> built = level.getChunkAt(pos).getAttached(CityAttachments.BUILT);
		if (built == null || !built.contains(pos)) {
			return;
		}
		Set<BlockPos> rest = new HashSet<>(built);
		rest.remove(pos);
		level.getChunkAt(pos).setAttached(CityAttachments.BUILT, rest.isEmpty() ? null : Set.copyOf(rest));
		if (isBuilt(level, pos.above())) {
			falls(level, pos.above());
		}
	}

	/** Sand and its like belong to the player where they land, too. */
	private static void falls(ServerLevel level, BlockPos pos) {
		BlockPos ground = pos;
		while (ground.getY() > level.getMinY() && FallingBlock.isFree(level.getBlockState(ground.below()))) {
			ground = ground.below();
		}
		if (ground.equals(pos)) {
			return;
		}
		for (BlockPos sand = pos; level.getBlockState(sand).getBlock() instanceof FallingBlock; sand = sand.above()) {
			remember(level, ground);
			ground = ground.above();
		}
	}

	private static void remember(ServerLevel level, BlockPos pos) {
		if (Cities.at(level, pos) == null) {
			return;
		}
		Set<BlockPos> built = new HashSet<>(level.getChunkAt(pos).getAttachedOrElse(CityAttachments.BUILT, Set.of()));
		if (built.add(pos.immutable())) {
			level.getChunkAt(pos).setAttached(CityAttachments.BUILT, Set.copyOf(built));
		}
	}
}
