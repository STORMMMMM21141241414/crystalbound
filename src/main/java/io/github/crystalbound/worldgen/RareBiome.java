package io.github.crystalbound.worldgen;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.worldgen.arena.ArenaSite;
import io.github.crystalbound.worldgen.arena.BrokenIsland;
import io.github.crystalbound.worldgen.arena.EchoTheatre;
import io.github.crystalbound.worldgen.arena.ElderTrees;
import io.github.crystalbound.worldgen.arena.Exterior;
import io.github.crystalbound.worldgen.arena.IceCrown;
import io.github.crystalbound.worldgen.arena.MarshTemple;
import io.github.crystalbound.worldgen.arena.MushroomRing;
import io.github.crystalbound.worldgen.arena.OpenGeode;
import io.github.crystalbound.worldgen.arena.StormCliffs;
import io.github.crystalbound.worldgen.arena.SunkenCastle;
import io.github.crystalbound.worldgen.arena.TitanBones;
import io.github.crystalbound.worldgen.arena.VolcanoForge;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The rare biomes with their ground and the look of their boss arena. Colours, plants and spawns are in tools/biomes.py. */
public enum RareBiome {
	ASH_BASIN(false, Blocks.GRAY_CONCRETE_POWDER, Blocks.SMOOTH_BASALT, Blocks.LIGHT_GRAY_CONCRETE_POWDER,
			new Arena(VolcanoForge::new, Blocks.LAVA, Blocks.MAGMA_BLOCK, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.SHROOMLIGHT, Blocks.BASALT,
					List.of(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE),
					List.of(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.SMOOTH_BASALT, Blocks.BLACKSTONE))),
	MIST_MARSH(false, Blocks.MUD, Blocks.DIRT, Blocks.MOSS_BLOCK,
			new Arena(MarshTemple::new, Blocks.WATER, Blocks.MOSSY_STONE_BRICKS, Blocks.CHISELED_STONE_BRICKS, Blocks.VERDANT_FROGLIGHT, Blocks.MOSSY_STONE_BRICKS,
					List.of(Blocks.MUD_BRICKS, Blocks.PACKED_MUD, Blocks.MOSSY_COBBLESTONE),
					List.of(Blocks.MOSSY_STONE_BRICKS, Blocks.MUD_BRICKS, Blocks.STONE_BRICKS))),
	ECHO_CANYON(false, Blocks.ORANGE_TERRACOTTA, Blocks.TERRACOTTA, Blocks.RED_SANDSTONE,
			new Arena(EchoTheatre::new, null, Blocks.CALCITE, Blocks.CHISELED_RED_SANDSTONE, Blocks.OCHRE_FROGLIGHT, Blocks.CUT_RED_SANDSTONE,
					List.of(Blocks.SMOOTH_RED_SANDSTONE, Blocks.CUT_RED_SANDSTONE, Blocks.RED_SANDSTONE),
					List.of(Blocks.RED_SANDSTONE, Blocks.ORANGE_TERRACOTTA, Blocks.CUT_RED_SANDSTONE))),
	ELDER_GROVE(false, Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.PODZOL,
			new Arena(ElderTrees::new, Blocks.WATER, Blocks.STRIPPED_DARK_OAK_WOOD, Blocks.CHISELED_STONE_BRICKS, Blocks.SHROOMLIGHT, Blocks.DARK_OAK_WOOD,
					List.of(Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_COBBLESTONE),
					List.of(Blocks.MOSSY_STONE_BRICKS, Blocks.DARK_OAK_WOOD, Blocks.MOSS_BLOCK))),
	VOID_RIFT(false, Blocks.END_STONE, Blocks.END_STONE, Blocks.OBSIDIAN,
			new Arena(BrokenIsland::new, null, Blocks.PURPUR_BLOCK, Blocks.CRYING_OBSIDIAN, Blocks.PEARLESCENT_FROGLIGHT, Blocks.OBSIDIAN,
					List.of(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.OBSIDIAN, Blocks.BLACKSTONE),
					List.of(Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK, Blocks.END_STONE))),
	CRYSTAL_FOREST(false, Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.CALCITE,
			new Arena(OpenGeode::new, Blocks.WATER, Blocks.AMETHYST_BLOCK, Blocks.CHISELED_QUARTZ_BLOCK, Blocks.PEARLESCENT_FROGLIGHT, Blocks.AMETHYST_BLOCK,
					List.of(Blocks.SMOOTH_QUARTZ, Blocks.CALCITE, Blocks.QUARTZ_BRICKS),
					List.of(Blocks.QUARTZ_BRICKS, Blocks.PURPUR_BLOCK, Blocks.CALCITE))),
	GLACIER_CROWN(false, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.PACKED_ICE,
			new Arena(IceCrown::new, Blocks.POWDER_SNOW, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.CHISELED_STONE_BRICKS, Blocks.SEA_LANTERN, Blocks.BLUE_ICE,
					List.of(Blocks.POLISHED_DIORITE, Blocks.SNOW_BLOCK, Blocks.CALCITE),
					List.of(Blocks.PACKED_ICE, Blocks.POLISHED_DIORITE, Blocks.SNOW_BLOCK))),
	GLOWSHROOM_HOLLOW(false, Blocks.MYCELIUM, Blocks.DIRT, Blocks.WARPED_NYLIUM,
			new Arena(MushroomRing::new, Blocks.WATER, Blocks.WARPED_WART_BLOCK, Blocks.CHISELED_TUFF_BRICKS, Blocks.SHROOMLIGHT, Blocks.MUSHROOM_STEM,
					List.of(Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.DARK_PRISMARINE),
					List.of(Blocks.TUFF_BRICKS, Blocks.WARPED_HYPHAE, Blocks.POLISHED_TUFF))),
	TITAN_BONEYARD(false, Blocks.SAND, Blocks.SANDSTONE, Blocks.COARSE_DIRT,
			new Arena(TitanBones::new, null, Blocks.BONE_BLOCK, Blocks.CHISELED_SANDSTONE, Blocks.OCHRE_FROGLIGHT, Blocks.BONE_BLOCK,
					List.of(Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE),
					List.of(Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE))),
	SUNKEN_KINGDOM(true, Blocks.SAND, Blocks.SANDSTONE, Blocks.PRISMARINE,
			new Arena(SunkenCastle::new, Blocks.WATER, Blocks.DARK_PRISMARINE, Blocks.HONEYCOMB_BLOCK, Blocks.SEA_LANTERN, Blocks.PRISMARINE_BRICKS,
					List.of(Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS),
					List.of(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.PRISMARINE))),
	STORM_REEF(true, Blocks.GRAVEL, Blocks.DEEPSLATE, Blocks.TUFF,
			new Arena(StormCliffs::new, Blocks.WATER, Blocks.CALCITE, Blocks.CHISELED_DEEPSLATE, Blocks.SEA_LANTERN, Blocks.POLISHED_DEEPSLATE,
					List.of(Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.CRACKED_DEEPSLATE_TILES),
					List.of(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_BRICKS)));

	/** {@code moat} is null for a dry ditch; {@code crown} is what the pillars are made of; {@code exterior} builds everything outside the moat. */
	public record Arena(Function<ArenaSite, Exterior> exterior, Block moat, Block accent, Block trim, Block light, Block crown, List<Block> floor, List<Block> wall) {
	}

	public final boolean sea;
	public final Block top;
	public final Block under;
	public final Block patch;
	public final Arena arena;
	public final ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, Crystalbound.id(id()));

	RareBiome(boolean sea, Block top, Block under, Block patch, Arena arena) {
		this.sea = sea;
		this.top = top;
		this.under = under;
		this.patch = patch;
		this.arena = arena;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** The biome appears only where the level of the place is at most {@link RareBiomeMap#TOLERANCE} away from this. */
	public int bossLevel() {
		return switch (this) {
			case MIST_MARSH -> 5;
			case ECHO_CANYON -> 10;
			case ASH_BASIN -> 15;
			case GLOWSHROOM_HOLLOW -> 20;
			case CRYSTAL_FOREST -> 25;
			case TITAN_BONEYARD -> 30;
			case SUNKEN_KINGDOM -> 35;
			case GLACIER_CROWN -> 40;
			case VOID_RIFT -> 45;
			case ELDER_GROVE, STORM_REEF -> 50;
		};
	}
}
