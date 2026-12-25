package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * What the attacks of a boss sound like, what flies around and what they leave on the ground. The colours are in the client.
 *
 * @param warning while the mark is on the ground
 * @param splash when a shot lands
 * @param other every fourth particle
 * @param hot what glows in the middle of a crater
 * @param wet whether puddles bubble
 */
record Theme(SoundEvent warning, SoundEvent strike, SoundEvent splash, SoundEvent jet, ParticleOptions spark, ParticleOptions other, List<Block> scorched, Block hot, boolean wet) {
	private static final Map<BossKind, Theme> ALL = new EnumMap<>(BossKind.class);

	static {
		for (BossKind kind : BossKind.values()) {
			ALL.put(kind, create(kind));
		}
	}

	static Theme of(BossKind kind) {
		return ALL.get(kind);
	}

	private static ParticleOptions bits(Block block) {
		return new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState());
	}

	private static Theme create(BossKind kind) {
		return switch (kind) {
			case SOLARETH -> new Theme(ModSounds.SUN_WARNING, ModSounds.SUN_STRIKE, ModSounds.SUN_STRIKE, ModSounds.BREATH, ParticleTypes.FLAME, ParticleTypes.FLAME,
					List.of(Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.COBBLED_DEEPSLATE), Blocks.MAGMA_BLOCK, false);
			case NOCTYRR -> new Theme(ModSounds.STORM_WARNING, ModSounds.STORM_STRIKE, ModSounds.STORM_STRIKE, ModSounds.STORM_STRIKE, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.ELECTRIC_SPARK,
					List.of(Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT, Blocks.GILDED_BLACKSTONE, Blocks.BLACKSTONE, Blocks.OBSIDIAN), Blocks.OCHRE_FROGLIGHT, false);
			case GULGRATH -> new Theme(ModSounds.BOG_WARNING, ModSounds.SPLAT, ModSounds.SPLAT, ModSounds.SPLAT, bits(Blocks.MUD), ParticleTypes.SPORE_BLOSSOM_AIR,
					List.of(Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.MUD, Blocks.PACKED_MUD, Blocks.MUD), Blocks.MOSS_BLOCK, true);
			case VESPERGONG -> new Theme(ModSounds.CANYON_WARNING, ModSounds.CANYON_STRIKE, ModSounds.CANYON_STRIKE, ModSounds.CANYON_STRIKE, ParticleTypes.END_ROD, bits(Blocks.RED_SANDSTONE),
					List.of(Blocks.TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.GRANITE), Blocks.RAW_COPPER_BLOCK, false);
			case CINDRAK -> new Theme(ModSounds.ASH_WARNING, ModSounds.ASH_STRIKE, ModSounds.ASH_STRIKE, ModSounds.BREATH, ParticleTypes.FLAME, ParticleTypes.LAVA,
					List.of(Blocks.BLACKSTONE, Blocks.BASALT, Blocks.SMOOTH_BASALT, Blocks.MAGMA_BLOCK, Blocks.BLACKSTONE), Blocks.MAGMA_BLOCK, false);
			case MYCELIA -> new Theme(ModSounds.SPORE_WARNING, ModSounds.ROOTS, ModSounds.SPORE_STRIKE, ModSounds.SPORE_STRIKE, ParticleTypes.WARPED_SPORE, ParticleTypes.GLOW,
					List.of(Blocks.PODZOL, Blocks.MYCELIUM, Blocks.ROOTED_DIRT, Blocks.WARPED_NYLIUM, Blocks.ROOTED_DIRT), Blocks.SHROOMLIGHT, true);
			case PRISMARA -> new Theme(ModSounds.CRYSTAL_WARNING, ModSounds.CRYSTAL_STRIKE, ModSounds.WEB, ModSounds.CRYSTAL_STRIKE, bits(Blocks.AMETHYST_BLOCK), ParticleTypes.END_ROD,
					List.of(Blocks.CALCITE, Blocks.AMETHYST_BLOCK, Blocks.SMOOTH_BASALT, Blocks.CALCITE, Blocks.SMOOTH_BASALT), Blocks.BUDDING_AMETHYST, false);
			case OSSURON -> new Theme(ModSounds.BONE_WARNING, ModSounds.BONE_STRIKE, ModSounds.BONE_STRIKE, ModSounds.BONE_STRIKE, bits(Blocks.BONE_BLOCK), ParticleTypes.WHITE_ASH,
					List.of(Blocks.COARSE_DIRT, Blocks.SANDSTONE, Blocks.BONE_BLOCK, Blocks.COARSE_DIRT, Blocks.SMOOTH_SANDSTONE), Blocks.BONE_BLOCK, false);
			case KARKATHEL -> new Theme(ModSounds.TIDE_WARNING, ModSounds.TIDE_STRIKE, ModSounds.TIDE_STRIKE, ModSounds.WATER_JET, ParticleTypes.SPLASH, ParticleTypes.BUBBLE_POP,
					List.of(Blocks.PRISMARINE, Blocks.DARK_PRISMARINE, Blocks.GRAVEL, Blocks.PRISMARINE, Blocks.CLAY), Blocks.WET_SPONGE, true);
			case HRIMGARD -> new Theme(ModSounds.FROST_WARNING, ModSounds.FROST_STRIKE, ModSounds.FROST_STRIKE, ModSounds.ICE_BREATH, ParticleTypes.SNOWFLAKE, bits(Blocks.PACKED_ICE),
					List.of(Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.BLUE_ICE, Blocks.PACKED_ICE, Blocks.DIORITE), Blocks.BLUE_ICE, false);
			case NIHILEX -> new Theme(ModSounds.VOID_WARNING, ModSounds.VOID_STRIKE, ModSounds.VOID_STRIKE, ModSounds.GAZE, ParticleTypes.REVERSE_PORTAL, ParticleTypes.WITCH,
					List.of(Blocks.OBSIDIAN, Blocks.BLACKSTONE, Blocks.CRYING_OBSIDIAN, Blocks.OBSIDIAN, Blocks.BLACK_CONCRETE), Blocks.CRYING_OBSIDIAN, false);
			case MORROWICK -> new Theme(ModSounds.LANTERN_WARNING, ModSounds.LANTERN_STRIKE, ModSounds.LANTERN_STRIKE, ModSounds.LANTERN_STRIKE, ParticleTypes.FLAME, bits(Blocks.DARK_OAK_PLANKS),
					List.of(Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.COARSE_DIRT, Blocks.MUD), Blocks.SHROOMLIGHT, false);
			case CALLIGRAVE -> new Theme(ModSounds.PAPER_WARNING, ModSounds.PAPER_STRIKE, ModSounds.INK, ModSounds.PAPER_STRIKE, ParticleTypes.WHITE_ASH, bits(Blocks.WHITE_WOOL),
					List.of(Blocks.DIORITE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.CALCITE, Blocks.BLACK_CONCRETE), Blocks.SEA_LANTERN, false);
			case CERVANE -> new Theme(ModSounds.ANTLER_WARNING, ModSounds.ANTLER_STRIKE, ModSounds.WISP, ModSounds.ANTLER_STRIKE, ParticleTypes.SOUL_FIRE_FLAME, bits(Blocks.MOSS_BLOCK),
					List.of(Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL, Blocks.STONE), Blocks.VERDANT_FROGLIGHT, false);
			case MOURNHILD -> new Theme(ModSounds.GRAVE_WARNING, ModSounds.GRAVE_STRIKE, ModSounds.GRAVE_STRIKE, ModSounds.GRAVE_STRIKE, ParticleTypes.SOUL, bits(Blocks.COARSE_DIRT),
					List.of(Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.SOUL_SOIL, Blocks.COARSE_DIRT, Blocks.COBBLESTONE), Blocks.SOUL_SAND, false);
					case TZAKURU -> new Theme(ModSounds.JADE_WARNING, ModSounds.JADE_STRIKE, ModSounds.JADE_STRIKE, ModSounds.JADE_STRIKE, ParticleTypes.HAPPY_VILLAGER, bits(Blocks.MOSS_BLOCK),
							List.of(Blocks.ROOTED_DIRT, Blocks.MOSSY_COBBLESTONE, Blocks.STONE, Blocks.ROOTED_DIRT, Blocks.MUD), Blocks.VERDANT_FROGLIGHT, false);
			case SKAELOR -> new Theme(ModSounds.SKY_WARNING, ModSounds.SKY_STRIKE, ModSounds.SKY_STRIKE, ModSounds.SKY_STRIKE, ParticleTypes.CLOUD, ParticleTypes.WHITE_ASH,
					List.of(Blocks.CALCITE, Blocks.ANDESITE, Blocks.DIORITE, Blocks.CALCITE, Blocks.STONE), Blocks.PEARLESCENT_FROGLIGHT, false);
			case HOROLITH -> new Theme(ModSounds.CLOCK_WARNING, ModSounds.CLOCK_STRIKE, ModSounds.CLOCK_STRIKE, ModSounds.CLOCK_STRIKE, ParticleTypes.ELECTRIC_SPARK, bits(Blocks.WAXED_CUT_COPPER),
					List.of(Blocks.BLACK_CONCRETE, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.BLACK_CONCRETE, Blocks.POLISHED_BLACKSTONE), Blocks.SEA_LANTERN, false);
			case VIPRESSA -> new Theme(ModSounds.VENOM_WARNING, ModSounds.VENOM_STRIKE, ModSounds.VENOM_STRIKE, ModSounds.VENOM_STRIKE, ParticleTypes.ITEM_SLIME, bits(Blocks.MANGROVE_LEAVES),
					List.of(Blocks.MUD, Blocks.PACKED_MUD, Blocks.MOSSY_COBBLESTONE, Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS), Blocks.VERDANT_FROGLIGHT, false);
			case ROSMARROW -> new Theme(ModSounds.ROSE_WARNING, ModSounds.ROSE_STRIKE, ModSounds.ROSE_STRIKE, ModSounds.ROSE_STRIKE, ParticleTypes.CRIMSON_SPORE, bits(Blocks.RED_WOOL),
					List.of(Blocks.MANGROVE_ROOTS, Blocks.DARK_OAK_WOOD, Blocks.RED_WOOL, Blocks.MOSS_BLOCK, Blocks.MANGROVE_ROOTS), Blocks.SHROOMLIGHT, false);
			case LETHEWYN -> new Theme(ModSounds.SOUL_WARNING, ModSounds.SOUL_STRIKE, ModSounds.SOUL_STRIKE, ModSounds.SOUL_STRIKE, ParticleTypes.SCULK_SOUL, bits(Blocks.PRISMARINE),
					List.of(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.SCULK, Blocks.PRISMARINE, Blocks.DARK_PRISMARINE), Blocks.SEA_LANTERN, false);
			case VHOOR -> new Theme(SoundEvents.EMPTY, SoundEvents.EMPTY, SoundEvents.EMPTY, SoundEvents.EMPTY, ParticleTypes.WHITE_ASH, bits(Blocks.TUFF),
					List.of(Blocks.DEEPSLATE_TILES, Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.DEEPSLATE_BRICKS, Blocks.TUFF_BRICKS), Blocks.PEARLESCENT_FROGLIGHT, false);
			case ORREVANE -> new Theme(ModSounds.STAR_WARNING, ModSounds.STAR_STRIKE, ModSounds.STAR_STRIKE, ModSounds.STAR_STRIKE, ParticleTypes.FLAME, bits(Blocks.BLACKSTONE),
					List.of(Blocks.BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT), Blocks.SHROOMLIGHT, false);
			case SAINT -> new Theme(ModSounds.COSMOS_WARNING, ModSounds.COSMOS_STRIKE, ModSounds.COSMOS_STRIKE, ModSounds.COSMOS_STRIKE, ParticleTypes.END_ROD, ParticleTypes.REVERSE_PORTAL,
					List.of(Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS), Blocks.SEA_LANTERN, false);
			case HERALD -> new Theme(ModSounds.COSMOS_WARNING, ModSounds.COSMOS_STRIKE, ModSounds.COSMOS_STRIKE, ModSounds.COSMOS_STRIKE, ParticleTypes.END_ROD, bits(Blocks.SMOOTH_QUARTZ),
					List.of(Blocks.END_STONE, Blocks.END_STONE_BRICKS, Blocks.SANDSTONE, Blocks.END_STONE, Blocks.SMOOTH_SANDSTONE), Blocks.SEA_LANTERN, false);
			case VATMOTHER -> new Theme(ModSounds.VAT_WARNING, ModSounds.VAT_STRIKE, ModSounds.VAT_STRIKE, ModSounds.VAT_STRIKE, ParticleTypes.ITEM_SLIME, bits(Blocks.LIME_CONCRETE_POWDER),
					List.of(Blocks.GREEN_CONCRETE, Blocks.MOSS_BLOCK, Blocks.GREEN_TERRACOTTA, Blocks.WAXED_OXIDIZED_COPPER, Blocks.MUD), Blocks.SLIME_BLOCK, true);
			case ACHROMA -> new Theme(ModSounds.QUARTZ_WARNING, ModSounds.QUARTZ_STRIKE, ModSounds.QUARTZ_STRIKE, ModSounds.QUARTZ_STRIKE, ParticleTypes.ELECTRIC_SPARK, bits(Blocks.SMOOTH_QUARTZ),
					List.of(Blocks.CALCITE, Blocks.DIORITE, Blocks.QUARTZ_BRICKS, Blocks.CALCITE, Blocks.POLISHED_DIORITE), Blocks.PEARLESCENT_FROGLIGHT, false);
			case MORTHANE -> new Theme(ModSounds.THORN_WARNING, ModSounds.THORN_STRIKE, ModSounds.THORN_STRIKE, ModSounds.THORN_STRIKE, ParticleTypes.PALE_OAK_LEAVES, bits(Blocks.PALE_OAK_LOG),
					List.of(Blocks.COARSE_DIRT, Blocks.ROOTED_DIRT, Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.SOUL_SOIL), Blocks.BONE_BLOCK, false);
			case PYRRHEX -> new Theme(ModSounds.FORGE_WARNING, ModSounds.FORGE_STRIKE, ModSounds.FORGE_STRIKE, ModSounds.FORGE_STRIKE, ParticleTypes.FLAME, ParticleTypes.LAVA,
					List.of(Blocks.BLACKSTONE, Blocks.BASALT, Blocks.GILDED_BLACKSTONE, Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT), Blocks.MAGMA_BLOCK, false);
			case NADIRRA -> new Theme(ModSounds.ROOT_WARNING, ModSounds.ROOT_STRIKE, ModSounds.ROOT_STRIKE, ModSounds.ROOT_STRIKE, ParticleTypes.CRIMSON_SPORE, bits(Blocks.NETHER_WART_BLOCK),
					List.of(Blocks.NETHER_BRICKS, Blocks.CRIMSON_HYPHAE, Blocks.NETHER_WART_BLOCK, Blocks.NETHER_BRICKS, Blocks.NETHERRACK), Blocks.SHROOMLIGHT, false);
		};
	}
}
