package io.github.crystalbound.nether;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Everything the Nether of this mod registers. */
public final class NetherPlaces {
	public static final StructureType<NetherStructure> STRUCTURE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Crystalbound.id("nether"), () -> NetherStructure.CODEC);
	public static final StructurePieceType PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Crystalbound.id("nether"), NetherPiece::new);

	public static final Block HEART = block("hall_heart", NetherBlocks.Heart::new, firm(MapColor.COLOR_BLACK).sound(SoundType.DEEPSLATE));
	public static final Block VALVE = block("refinery_valve", NetherBlocks.Valve::new, firm(MapColor.METAL).sound(SoundType.COPPER).noOcclusion());
	public static final Block CHIME = block("quartz_chime", NetherBlocks.Chime::new, firm(MapColor.QUARTZ).sound(SoundType.AMETHYST).lightLevel(state -> state.getValue(NetherBlocks.LIT) ? 15 : 4));
	public static final Block TROPHY = block("hunters_trophy", NetherBlocks.Trophy::new, firm(MapColor.WOOD).sound(SoundType.WOOD).noOcclusion().noCollision());
	public static final Block FURNACE_MOUTH = block("furnace_mouth", NetherBlocks.Mouth::new, firm(MapColor.FIRE).sound(SoundType.NETHER_BRICKS).lightLevel(state -> 13).noOcclusion());
	public static final Block GREAT_ANVIL = block("great_anvil", NetherBlocks.GreatAnvil::new, firm(MapColor.METAL).sound(SoundType.ANVIL).noOcclusion());
	public static final Block THRONE = block("ceiling_throne", NetherBlocks.Throne::new, firm(MapColor.CRIMSON_STEM).sound(SoundType.WOOD).noOcclusion());
	public static final Block SHRINE_STONE = block("weeping_shrine", NetherBlocks.ShrineStone::new, firm(MapColor.COLOR_PURPLE).sound(SoundType.AMETHYST).lightLevel(state -> 11).noOcclusion());
	public static final Block MOVING_CHAIN = block("moving_chain", NetherBlocks.MovingChain::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4, 6).sound(SoundType.CHAIN).noOcclusion());
	public static final Block FOOTPRINT = block("hunters_footprint", NetherBlocks.Footprint::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).noCollision().noLootTable().instabreak()
			.sound(SoundType.SOUL_SOIL).noOcclusion().pushReaction(PushReaction.DESTROY));
	public static final Block TRAP = block("hunters_trap", NetherBlocks.Trap::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).noCollision().noLootTable().strength(1.5F)
			.sound(SoundType.CHAIN).noOcclusion().pushReaction(PushReaction.DESTROY));

	public static final EntityType<AshMerchant> GHOST = entity("ash_merchant", EntityType.Builder.of(AshMerchant::new, MobCategory.MISC).fireImmune().sized(0.6F, 1.95F).clientTrackingRange(10));
	public static final EntityType<TollGuard> TOLL_GUARD = entity("toll_guard", EntityType.Builder.of(TollGuard::new, MobCategory.MONSTER).fireImmune().sized(0.7F, 2.4F).clientTrackingRange(8));

	/** Halls in which a boss was beaten, and until when nobody comes there. */
	public static final AttachmentType<Map<String, Long>> QUIET = AttachmentRegistry.createPersistent(Crystalbound.id("quiet_halls"), Codec.unboundedMap(Codec.STRING, Codec.LONG));
	/** When a player may ask the shrine again. */
	public static final AttachmentType<Long> PRAYED = AttachmentRegistry.create(Crystalbound.id("prayed"), b -> b.persistent(Codec.LONG).copyOnDeath());

	private NetherPlaces() {
	}

	/** Nobody can take apart what a fight needs. */
	private static BlockBehaviour.Properties firm(MapColor color) {
		return BlockBehaviour.Properties.of().mapColor(color).strength(-1, 3600000).noLootTable().pushReaction(PushReaction.BLOCK);
	}

	private static Block block(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	static <T extends Entity> EntityType<T> entity(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	/** Blocks and creatures. Called before the bosses are used for the first time. */
	public static void register() {
		FabricDefaultAttributeRegistry.register(GHOST, AshMerchant.createAttributes());
		FabricDefaultAttributeRegistry.register(TOLL_GUARD, TollGuard.createAttributes());
		NetherCreatures.register();
		for (Block block : List.of(VALVE, CHIME, TROPHY, FURNACE_MOUTH, GREAT_ANVIL, THRONE, SHRINE_STONE, MOVING_CHAIN)) {
			ModItems.item(BuiltInRegistries.BLOCK.getKey(block).getPath(), p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		}
		Upside.register();
		Shows.register();
		NetherGear.register();
		ServerTickEvents.END_LEVEL_TICK.register(Halls::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Halls.clear());
	}
}
