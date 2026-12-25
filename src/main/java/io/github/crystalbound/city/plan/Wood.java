package io.github.crystalbound.city.plan;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Everything that is made of one kind of wood. */
public enum Wood {
	OAK(Blocks.OAK_LOG, Blocks.STRIPPED_OAK_LOG, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.OAK_SLAB, Blocks.OAK_FENCE, Blocks.OAK_FENCE_GATE, Blocks.OAK_TRAPDOOR, Blocks.OAK_DOOR, Blocks.OAK_WALL_SIGN),
	SPRUCE(Blocks.SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_FENCE_GATE, Blocks.SPRUCE_TRAPDOOR,
			Blocks.SPRUCE_DOOR, Blocks.SPRUCE_WALL_SIGN),
	DARK_OAK(Blocks.DARK_OAK_LOG, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_FENCE_GATE,
			Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_WALL_SIGN),
	MANGROVE(Blocks.MANGROVE_LOG, Blocks.STRIPPED_MANGROVE_LOG, Blocks.MANGROVE_PLANKS, Blocks.MANGROVE_STAIRS, Blocks.MANGROVE_SLAB, Blocks.MANGROVE_FENCE, Blocks.MANGROVE_FENCE_GATE,
			Blocks.MANGROVE_TRAPDOOR, Blocks.MANGROVE_DOOR, Blocks.MANGROVE_WALL_SIGN),
	ACACIA(Blocks.ACACIA_LOG, Blocks.STRIPPED_ACACIA_LOG, Blocks.ACACIA_PLANKS, Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB, Blocks.ACACIA_FENCE, Blocks.ACACIA_FENCE_GATE, Blocks.ACACIA_TRAPDOOR,
			Blocks.ACACIA_DOOR, Blocks.ACACIA_WALL_SIGN);

	public final Block log;
	public final Block stripped;
	public final Block planks;
	public final Block stairs;
	public final Block slab;
	public final Block fence;
	public final Block gate;
	public final Block trapdoor;
	public final Block door;
	public final Block sign;

	Wood(Block log, Block stripped, Block planks, Block stairs, Block slab, Block fence, Block gate, Block trapdoor, Block door, Block sign) {
		this.log = log;
		this.stripped = stripped;
		this.planks = planks;
		this.stairs = stairs;
		this.slab = slab;
		this.fence = fence;
		this.gate = gate;
		this.trapdoor = trapdoor;
		this.door = door;
		this.sign = sign;
	}
}
