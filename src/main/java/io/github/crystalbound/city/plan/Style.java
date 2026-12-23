package io.github.crystalbound.city.plan;

import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * What a house is made of.
 *
 * @param base the feet of the house
 * @param ground the walls of the lowest floor
 * @param walls one of these is chosen for the other floors
 * @param frame posts and beams
 * @param wood doors, shutters, floors and furniture
 * @param roofs one of these is chosen
 * @param slope how many blocks the roof rises per block
 */
public record Style(Paint base, Paint ground, List<Paint> walls, Block frame, Wood wood, List<Roof> roofs, Block chimney, Block chimneyTop, Block carpet, Block bed, int slope) {

	/** The stairs of a roof, its full block, its slab and the stairs along the edge. */
	public record Roof(Block stairs, Block full, Block slab, Block edge) {
	}

	public static BlockState stairs(Block block, Direction up) {
		return block.defaultBlockState().setValue(StairBlock.FACING, up);
	}

	/** Upside down, for eaves, arches and brackets. */
	public static BlockState hung(Block block, Direction up) {
		return stairs(block, up).setValue(StairBlock.HALF, Half.TOP);
	}

	public static BlockState topSlab(Block block) {
		return block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
	}

	public static BlockState beam(Block log, Direction.Axis axis) {
		return log.defaultBlockState().hasProperty(RotatedPillarBlock.AXIS) ? log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis) : log.defaultBlockState();
	}

	/** A trapdoor that stands open against the wall behind it. */
	public static BlockState shutter(Block block, Direction away) {
		return block.defaultBlockState().setValue(TrapDoorBlock.FACING, away).setValue(TrapDoorBlock.OPEN, true);
	}

	public static Paint plain(Block block) {
		BlockState state = block.defaultBlockState();
		return (x, y, z) -> state;
	}

	public static final BlockState LAMP = Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true);
}
