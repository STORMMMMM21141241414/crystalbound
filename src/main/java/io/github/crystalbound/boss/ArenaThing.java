package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Something in an arena that belongs to the rule of a boss: a gong, a mirror, a piece of a star to climb on. It is put together from
 * blocks, players can strike it, and what happens then is said by the fight that has made it. Never saved.
 */
public final class ArenaThing extends Monster {
	/** One block of it, scaled: middle of its foot, then its size, then how far it leans to the side in degrees. */
	public record Piece(BlockState state, float x, float y, float z, float w, float h, float d, float lean) {
	}

	private static Piece at(Block block, double x, double y, double z, double w, double h, double d) {
		return at(block, x, y, z, w, h, d, 0);
	}

	private static Piece at(Block block, double x, double y, double z, double w, double h, double d, double lean) {
		return new Piece(block.defaultBlockState(), (float) x, (float) y, (float) z, (float) w, (float) h, (float) d, (float) lean);
	}

	private static Piece[] with(Piece[] first, Piece... more) {
		List<Piece> all = new ArrayList<>(List.of(first));
		all.addAll(List.of(more));
		return all.toArray(new Piece[0]);
	}

	/** Something as round as blocks can be. */
	private static Piece[] ball(Block block, double size) {
		return new Piece[] {at(block, 0, 0, 0, size * 0.7, size, size * 0.7), at(block, 0, size * 0.15, 0, size, size * 0.7, size * 0.7), at(block, 0, size * 0.15, 0, size * 0.7, size * 0.7, size)};
	}

	/** A floor of smaller blocks, so that nothing looks stretched. */
	private static Piece[] floor(double size, double height, Block... blocks) {
		int parts = (int) Math.round(size / 1.2);
		double part = size / parts;
		Piece[] all = new Piece[parts * parts];
		for (int i = 0; i < all.length; i++) {
			int x = i % parts;
			int z = i / parts;
			all[i] = at(blocks[(x * 7 + z * 13 + x * z) % blocks.length], (x + 0.5) * part - size / 2, 0, (z + 0.5) * part - size / 2, part, height, part);
		}
		return all;
	}

	private static final Piece[] GONG_FRAME = {at(Blocks.DARK_OAK_LOG, -1.6, 0, 0, 0.45, 4, 0.45), at(Blocks.DARK_OAK_LOG, 1.6, 0, 0, 0.45, 4, 0.45), at(Blocks.DARK_OAK_PLANKS, 0, 3.8, 0, 4.2, 0.45, 0.6)};
	private static final Piece[] FRAME = {at(Blocks.DARK_OAK_PLANKS, 0, 0.6, -0.1, 2.8, 3.4, 0.25), at(Blocks.GOLD_BLOCK, 0, 0.45, 0, 3, 0.22, 0.35), at(Blocks.GOLD_BLOCK, 0, 3.95, 0, 3, 0.22, 0.35),
			at(Blocks.GOLD_BLOCK, -1.45, 0.6, 0, 0.22, 3.4, 0.35), at(Blocks.GOLD_BLOCK, 1.45, 0.6, 0, 0.22, 3.4, 0.35)};
	private static final Piece[] FACE = {at(Blocks.WHITE_TERRACOTTA, 0, 0, 0, 3, 3.6, 0.5), at(Blocks.RED_TERRACOTTA, 0, 3.4, 0.05, 3.3, 0.5, 0.55), at(Blocks.BLACK_CONCRETE, -0.7, 1.9, 0.12, 0.75, 0.3, 0.5, 14),
			at(Blocks.BLACK_CONCRETE, 0.7, 1.9, 0.12, 0.75, 0.3, 0.5, -14), at(Blocks.BLACK_CONCRETE, 0, 0.7, 0.12, 1.3, 0.35, 0.5)};
	private static final Piece[] SCALE = {at(Blocks.POLISHED_BLACKSTONE, 0, 0, 0, 1.4, 0.4, 1.4), at(Blocks.GOLD_BLOCK, 0, 0.4, 0, 0.3, 4.2, 0.3)};
	private static final Piece[] SPIRIT = {at(Blocks.LIGHT_BLUE_STAINED_GLASS, 0, 1.3, 0, 1, 1, 2.2), at(Blocks.SEA_LANTERN, 0, 1.55, 0, 0.5, 0.5, 1.5), at(Blocks.LIGHT_BLUE_STAINED_GLASS, 0, 2, 1.15, 0.55, 1.1, 0.55),
			at(Blocks.LIGHT_BLUE_STAINED_GLASS, 0, 2.8, 1.5, 0.6, 0.6, 1), at(Blocks.BLUE_ICE, -0.4, 0, 0.8, 0.25, 1.4, 0.25), at(Blocks.BLUE_ICE, 0.4, 0, 0.8, 0.25, 1.4, 0.25), at(Blocks.BLUE_ICE, -0.4, 0, -0.8, 0.25, 1.4, 0.25),
			at(Blocks.BLUE_ICE, 0.4, 0, -0.8, 0.25, 1.4, 0.25), at(Blocks.SEA_LANTERN, -0.6, 3.3, 1.3, 0.15, 1.3, 0.15, 25), at(Blocks.SEA_LANTERN, 0.6, 3.3, 1.3, 0.15, 1.3, 0.15, -25),
			at(Blocks.SEA_LANTERN, -1, 3.7, 1.3, 0.12, 0.8, 0.12, 60), at(Blocks.SEA_LANTERN, 1, 3.7, 1.3, 0.12, 0.8, 0.12, -60)};
	private static final Piece[] BOWL = {at(Blocks.POLISHED_BLACKSTONE, 0, 0, 0, 0.8, 0.8, 0.8), at(Blocks.POLISHED_BLACKSTONE_BRICKS, 0, 0.8, 0, 2, 0.4, 2)};

	private static Piece[] belly() {
		List<Piece> all = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double a = i % 2 * 2.6 - 1.3;
			double b = i / 2 * 2.6 - 1.3;
			Block wall = i % 3 == 0 ? Blocks.CRIMSON_HYPHAE : Blocks.NETHER_WART_BLOCK;
			all.add(at(Blocks.NETHER_WART_BLOCK, a, -0.5, b, 2.6, 0.5, 2.6));
			all.add(at(wall, a, 5.2, b, 2.6, 0.5, 2.6));
			for (int side = -1; side <= 1; side += 2) {
				all.add(at(wall, a, b + 1.3, side * 2.85, 2.6, 2.6, 0.5));
				all.add(at(wall, side * 2.85, b + 1.3, a, 0.5, 2.6, 2.6));
			}
		}
		all.add(at(Blocks.LIME_STAINED_GLASS, 0, 0, 0, 5.2, 0.12, 5.2));
		return all.toArray(new Piece[0]);
	}

	private static Piece[] sheet() {
		List<Piece> all = new ArrayList<>();
		for (int x = 0; x < 11; x++) {
			for (int z = 0; z < 5; z++) {
				if (Math.hypot((x - 5) * 7.4, z * 7.4) < 39) {
					all.add(at((x + z) % 2 == 0 ? Blocks.QUARTZ_BLOCK : Blocks.CALCITE, (x - 5) * 7.4, 0, z * 7.4 + 3.7, 7.4, 0.25, 7.4));
					// Lines of writing.
					all.add(at(Blocks.BLACK_CONCRETE, (x - 5) * 7.4, 0.02, z * 7.4 + 2, 5.4, 0.28, 0.5));
					all.add(at(Blocks.BLACK_CONCRETE, (x - 5) * 7.4 - 0.7, 0.02, z * 7.4 + 5, 4, 0.28, 0.5));
				}
			}
		}
		return all.toArray(new Piece[0]);
	}

	/** What there is. The second and further lists are what it looks like in another {@link #mood()}. */
	public enum Look {
		/** Stands in front of a pillar. Shines before the sound comes back. */
		GONG(3.4F, 4.2F, false, with(GONG_FRAME, at(Blocks.CUT_COPPER, 0, 0.8, 0, 2.5, 2.5, 0.3), at(Blocks.GOLD_BLOCK, 0, 1.6, 0.1, 0.9, 0.9, 0.35)),
				with(GONG_FRAME, at(Blocks.OCHRE_FROGLIGHT, 0, 0.8, 0, 2.5, 2.5, 0.3), at(Blocks.GLOWSTONE, 0, 1.6, 0.1, 0.9, 0.9, 0.35))),
		MIRROR(2.6F, 4.4F, false, new Piece[] {at(Blocks.AMETHYST_BLOCK, 0, 0, 0, 1.4, 0.5, 1.4), at(Blocks.AMETHYST_BLOCK, 0, 0.5, -0.12, 2.6, 3.8, 0.2, 0), at(Blocks.PACKED_ICE, 0, 0.8, 0, 2, 3.2, 0.25)},
				new Piece[] {at(Blocks.AMETHYST_BLOCK, 0, 0, 0, 1.4, 0.5, 1.4), at(Blocks.AMETHYST_BLOCK, 0, 0.5, -0.12, 2.6, 3.8, 0.2, 0), at(Blocks.SEA_LANTERN, 0, 0.8, 0, 2, 3.2, 0.25)}),
		/** One of Lethewyn's portraits: empty, waves, eyes, hands, branches. */
		PORTRAIT(3, 4.2F, false, with(FRAME, at(Blocks.BLACK_CONCRETE, 0, 0.7, 0.05, 2.6, 3.2, 0.15)),
				with(FRAME, at(Blocks.CYAN_TERRACOTTA, 0, 0.7, 0.05, 2.6, 3.2, 0.15), at(Blocks.SEA_LANTERN, 0, 1.2, 0.12, 2.2, 0.25, 0.15), at(Blocks.SEA_LANTERN, 0, 2, 0.12, 2.2, 0.25, 0.15), at(Blocks.SEA_LANTERN, 0, 2.8, 0.12, 2.2, 0.25, 0.15)),
				with(FRAME, at(Blocks.GRAY_CONCRETE, 0, 0.7, 0.05, 2.6, 3.2, 0.15), at(Blocks.PEARLESCENT_FROGLIGHT, 0, 1.9, 0.12, 1.7, 0.8, 0.15), at(Blocks.BLACK_CONCRETE, 0, 1.95, 0.16, 0.5, 0.7, 0.15)),
				with(FRAME, at(Blocks.BROWN_CONCRETE, 0, 0.7, 0.05, 2.6, 3.2, 0.15), at(Blocks.BONE_BLOCK, 0, 0.9, 0.12, 0.9, 1.1, 0.15), at(Blocks.BONE_BLOCK, -0.5, 1.9, 0.12, 0.22, 1.2, 0.15), at(Blocks.BONE_BLOCK, 0, 1.9, 0.12, 0.22, 1.5, 0.15), at(Blocks.BONE_BLOCK, 0.5, 1.9, 0.12, 0.22, 1.2, 0.15)),
				with(FRAME, at(Blocks.GREEN_TERRACOTTA, 0, 0.7, 0.05, 2.6, 3.2, 0.15), at(Blocks.MOSS_BLOCK, -0.8, 0.9, 0.12, 0.25, 2.7, 0.15), at(Blocks.MOSS_BLOCK, 0, 0.9, 0.12, 0.25, 2.9, 0.15), at(Blocks.MOSS_BLOCK, 0.8, 0.9, 0.12, 0.25, 2.7, 0.15))),
		/** Tzakuru's order: kneel, stand, strike. */
		ORDER(3, 5, false, with(FACE, at(Blocks.LAPIS_BLOCK, 0, 5.2, 0, 0.6, 1.8, 0.4), at(Blocks.LAPIS_BLOCK, 0, 4.5, 0, 2, 0.5, 0.4), at(Blocks.LAPIS_BLOCK, 0, 4.1, 0, 1, 0.5, 0.4)),
				with(FACE, at(Blocks.QUARTZ_BLOCK, 0, 4.3, 0, 2.2, 0.45, 0.4), at(Blocks.QUARTZ_BLOCK, 0, 5.3, 0, 2.2, 0.45, 0.4)),
				with(FACE, at(Blocks.REDSTONE_BLOCK, 0, 5, 0, 0.4, 2, 0.4), at(Blocks.REDSTONE_BLOCK, 0, 4.7, 0, 1.5, 0.35, 0.4), at(Blocks.REDSTONE_BLOCK, 0, 4.1, 0, 0.3, 0.7, 0.4))),
		/** Tzakuru's scales: level, or down on the side of the weapon, the bow or the skills. */
		SCALES(2, 5, false, with(SCALE, at(Blocks.GOLD_BLOCK, 0, 4.4, 0, 5, 0.25, 0.3)),
				with(SCALE, at(Blocks.GOLD_BLOCK, 0, 4.4, 0, 5, 0.25, 0.3, 18), at(Blocks.IRON_BLOCK, -2.3, 2, 0, 0.25, 1.8, 0.25), at(Blocks.IRON_BLOCK, -2.3, 2.4, 0, 1, 0.2, 0.25)),
				with(SCALE, at(Blocks.GOLD_BLOCK, 0, 4.4, 0, 5, 0.25, 0.3, 18), at(Blocks.OAK_PLANKS, -2.3, 2.2, 0, 0.2, 1.8, 0.2, 12), at(Blocks.WHITE_WOOL, -2, 2.2, 0, 0.08, 1.8, 0.08)),
				with(SCALE, at(Blocks.GOLD_BLOCK, 0, 4.4, 0, 5, 0.25, 0.3, 18), at(Blocks.AMETHYST_BLOCK, -2.3, 2.2, 0, 0.9, 0.9, 0.9, 45))),
		/** Wet ink. */
		INK(2.4F, 0.3F, false, new Piece[] {at(Blocks.BLACK_CONCRETE, 0, 0, 0, 2.2, 0.1, 1.6), at(Blocks.BLACK_CONCRETE, 0.2, 0, 0.1, 1.5, 0.12, 2.3), at(Blocks.OBSIDIAN, -0.2, 0, 0, 1.1, 0.14, 1.2)}),
		/** What Calligrave has written into the air: fire, fall, wind. */
		WORD(6, 7, false, new Piece[] {at(Blocks.BLACK_CONCRETE, 0, 0, 0, 0.8, 6, 0.4), at(Blocks.BLACK_CONCRETE, -1.8, 0.4, 0, 0.6, 4, 0.4, 24), at(Blocks.BLACK_CONCRETE, 1.8, 0.4, 0, 0.6, 4, 0.4, -24), at(Blocks.MAGMA_BLOCK, 0, 0.6, 0.1, 0.4, 5, 0.4)},
				new Piece[] {at(Blocks.BLACK_CONCRETE, 0, 5.4, 0, 6, 0.8, 0.4), at(Blocks.BLACK_CONCRETE, 0, 1, 0, 0.8, 4.6, 0.4), at(Blocks.BLACK_CONCRETE, -0.9, 0.8, 0, 0.6, 2.6, 0.4, 38), at(Blocks.BLACK_CONCRETE, 0.9, 0.8, 0, 0.6, 2.6, 0.4, -38)},
				new Piece[] {at(Blocks.BLACK_CONCRETE, -0.4, 5, 0, 5.4, 0.6, 0.4, 8), at(Blocks.BLACK_CONCRETE, 0.4, 3, 0, 5.4, 0.6, 0.4, 8), at(Blocks.BLACK_CONCRETE, -0.4, 1, 0, 5.4, 0.6, 0.4, 8), at(Blocks.BLACK_CONCRETE, 2.6, 4.2, 0, 0.6, 1.8, 0.4, -20)}),
		/** A ghost of Cervane's herd that can be ridden. */
		STAG(1.8F, 2.4F, false, SPIRIT),
		/** The earth over somebody whom Mournhild has buried. */
		MOUND(2.6F, 1.7F, false, new Piece[] {at(Blocks.COARSE_DIRT, 0, 0, 0, 2.6, 0.7, 2.6), at(Blocks.PODZOL, 0.1, 0.6, 0, 1.9, 0.6, 1.9), at(Blocks.COARSE_DIRT, 0, 1.1, 0.1, 1.1, 0.5, 1.1), at(Blocks.MOSSY_COBBLESTONE, 0, 0, -1.6, 1.4, 2.3, 0.35)}),
		/** Hangs in the air while time stands still. */
		DART(0.6F, 0.6F, false, new Piece[] {at(Blocks.GOLD_BLOCK, 0, 0.2, 0, 0.18, 0.18, 1.6), at(Blocks.COPPER_BLOCK, 0, 0.1, 0.8, 0.4, 0.4, 0.35), at(Blocks.OCHRE_FROGLIGHT, 0, 0.05, -0.75, 0.5, 0.5, 0.1)}),
		/** A piece of Horolith's long hand. */
		CLOCKHAND(3.1F, 1.1F, true, floor(3.1, 1.1, Blocks.GOLD_BLOCK, Blocks.CUT_COPPER, Blocks.GOLD_BLOCK, Blocks.WAXED_CUT_COPPER)),
		/** A step in the sky. */
		CLOUD(5, 0.7F, true, floor(5, 0.7, Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.CALCITE, Blocks.WHITE_WOOL)),
		BEAD(1.5F, 1.5F, false, with(ball(Blocks.STRIPPED_MANGROVE_WOOD, 1.5), at(Blocks.GOLD_BLOCK, 0, 0.62, 0, 1.6, 0.26, 1.6))),
		/** A piece of Vipressa's body. */
		COIL(3.4F, 1.15F, true, new Piece[] {at(Blocks.GREEN_TERRACOTTA, 0, 0, 0, 3.4, 1, 1.7), at(Blocks.GREEN_TERRACOTTA, 0, 0, 0, 1.7, 1, 3.4), at(Blocks.MOSS_BLOCK, 0, 0.2, 0, 2.6, 0.95, 2.6), at(Blocks.YELLOW_TERRACOTTA, 0, 0, 0, 3, 0.35, 3)}),
		/** Broken off a world. */
		SHARD(3, 0.9F, true, with(floor(3, 0.9, Blocks.END_STONE, Blocks.OBSIDIAN, Blocks.END_STONE_BRICKS, Blocks.CRYING_OBSIDIAN), at(Blocks.END_STONE, 0.2, -0.7, 0.1, 1.6, 0.8, 1.7), at(Blocks.OBSIDIAN, -0.1, -1.2, 0, 0.7, 0.6, 0.8))),
		/** Burns, and has cooled. */
		STAR(3.6F, 4.2F, true, with(ball(Blocks.SHROOMLIGHT, 4.2), at(Blocks.MAGMA_BLOCK, 0, 1.2, 0, 3.7, 1.8, 3.7)), with(ball(Blocks.BLACKSTONE, 4.2), at(Blocks.BASALT, 0, 1.2, 0, 3.7, 1.8, 3.7))),
		/** One of Vhoor's hands, flat over the ground. */
		PALM(3, 1.2F, false, new Piece[] {at(Blocks.BLACKSTONE, 0, 0.4, 0, 1.7, 0.6, 1.7), at(Blocks.POLISHED_BLACKSTONE, -0.75, 0.2, 1.4, 0.32, 0.4, 1.5), at(Blocks.POLISHED_BLACKSTONE, -0.25, 0.2, 1.6, 0.32, 0.4, 1.9), at(Blocks.POLISHED_BLACKSTONE, 0.25, 0.2, 1.6, 0.32, 0.4, 1.9),
				at(Blocks.POLISHED_BLACKSTONE, 0.75, 0.2, 1.4, 0.32, 0.4, 1.5), at(Blocks.POLISHED_BLACKSTONE, 1.2, 0.3, 0.3, 1, 0.4, 0.4)}),
		/** Gas from the mud. */
		BUBBLE(2.4F, 2.4F, false, with(ball(Blocks.LIME_STAINED_GLASS, 2.4), at(Blocks.SLIME_BLOCK, 0, 0.8, 0, 0.8, 0.8, 0.8))),
		HEART(1.6F, 1.8F, false, new Piece[] {at(Blocks.REDSTONE_BLOCK, 0, 0.2, 0, 1, 1.1, 0.9), at(Blocks.NETHER_WART_BLOCK, -0.4, 0.8, 0, 0.8, 0.8, 0.8), at(Blocks.NETHER_WART_BLOCK, 0.4, 0.8, 0, 0.8, 0.8, 0.8), at(Blocks.CRIMSON_HYPHAE, 0.2, 1.4, 0, 0.25, 1.6, 0.25, 10), at(Blocks.CRIMSON_HYPHAE, -0.3, 1.4, 0, 0.2, 2, 0.2, -14)}),
		/** The inside of Gulgrath. */
		BELLY(5, 5, false, belly()),
		VENT(3.4F, 0.5F, false, new Piece[] {at(Blocks.TUFF, -1.3, 0, 0, 0.8, 0.5, 2.6), at(Blocks.TUFF, 1.3, 0, 0, 0.8, 0.5, 2.6), at(Blocks.TUFF, 0, 0, -1.3, 2.6, 0.45, 0.8), at(Blocks.TUFF, 0, 0, 1.3, 2.6, 0.45, 0.8), at(Blocks.PRISMARINE, 0, 0, 0, 1.8, 0.15, 1.8)}),
		SLAG(1.9F, 3, true, new Piece[] {at(Blocks.BLACKSTONE, 0, 0, 0, 1.9, 1.2, 1.9), at(Blocks.MAGMA_BLOCK, 0.1, 1.1, 0, 1.6, 0.9, 1.6), at(Blocks.BLACKSTONE, -0.1, 1.9, 0.1, 1.4, 1.1, 1.4)}),
		/** Grows and heals Mycelia. */
		SHROOM(1.6F, 1.3F, false, new Piece[] {at(Blocks.MUSHROOM_STEM, 0, 0, 0, 0.4, 0.8, 0.4), at(Blocks.WARPED_WART_BLOCK, 0, 0.7, 0, 1.4, 0.45, 1.4), at(Blocks.SHROOMLIGHT, 0, 0.6, 0, 1, 0.2, 1), at(Blocks.MUSHROOM_STEM, 0.7, 0, 0.5, 0.2, 0.45, 0.2), at(Blocks.WARPED_WART_BLOCK, 0.7, 0.4, 0.5, 0.6, 0.25, 0.6)}),
		/** Where a thread of Prismara ends. */
		KNOT(1.6F, 2.6F, false, new Piece[] {at(Blocks.AMETHYST_BLOCK, 0, 0, 0, 1.2, 0.7, 1.2), at(Blocks.WHITE_WOOL, 0, 0.6, 0, 0.3, 2, 0.3), at(Blocks.WHITE_WOOL, 0, 1.2, 0, 0.8, 0.8, 0.8, 20)},
				new Piece[] {at(Blocks.AMETHYST_BLOCK, 0, 0, 0, 1.2, 0.7, 1.2), at(Blocks.SEA_LANTERN, 0, 0.6, 0, 0.3, 2, 0.3), at(Blocks.SEA_LANTERN, 0, 1.2, 0, 0.8, 0.8, 0.8, 20)}),
		/** Bones of Ossuron's arm. */
		BONE(2.6F, 0.9F, true, with(floor(2.6, 0.9, Blocks.BONE_BLOCK, Blocks.CALCITE), at(Blocks.BONE_BLOCK, 0, -0.5, 0, 1.2, 0.6, 1.2))),
		/** One of the four on Karkathel's back. */
		TOWER(1.7F, 3.4F, false, new Piece[] {at(Blocks.PRISMARINE_BRICKS, 0, 0, 0, 1.4, 2.6, 1.4), at(Blocks.DARK_PRISMARINE, 0, 2.5, 0, 1.8, 0.5, 1.8), at(Blocks.DARK_PRISMARINE, -0.65, 3, -0.65, 0.4, 0.4, 0.4), at(Blocks.DARK_PRISMARINE, 0.65, 3, -0.65, 0.4, 0.4, 0.4),
				at(Blocks.DARK_PRISMARINE, -0.65, 3, 0.65, 0.4, 0.4, 0.4), at(Blocks.DARK_PRISMARINE, 0.65, 3, 0.65, 0.4, 0.4, 0.4), at(Blocks.BLACK_CONCRETE, 0, 1.4, 0.5, 0.6, 0.6, 0.6)}),
		SHELL(1.3F, 1.3F, false, with(ball(Blocks.POLISHED_BLACKSTONE, 1.2), at(Blocks.MAGMA_BLOCK, 0, 0.45, 0, 1.25, 0.2, 0.9))),
		/** Burns, and is out. */
		BRAZIER(2, 2, false, with(BOWL, at(Blocks.MAGMA_BLOCK, 0, 1.1, 0, 1.6, 0.2, 1.6), at(Blocks.SHROOMLIGHT, 0, 1.2, 0, 0.7, 0.8, 0.7, 12), at(Blocks.OCHRE_FROGLIGHT, 0.2, 1.3, 0.2, 0.4, 1, 0.4, -14)), with(BOWL, at(Blocks.COAL_BLOCK, 0, 1.1, 0, 1.6, 0.2, 1.6))),
		/** Broken roofs that throw shade. */
		SHADE(6, 5.4F, false, with(floorAt(6, 4.7, 0.6), at(Blocks.CHISELED_SANDSTONE, 0, 0, 0, 1, 4.7, 1))),
		/** A broken prong of Noctyrr, on the ground and put up. */
		ROD(1.8F, 1.2F, false, new Piece[] {at(Blocks.DEEPSLATE_TILES, 0, 0, 0, 1.4, 0.35, 1.4), at(Blocks.COPPER_BLOCK, 0.9, 0.3, 0, 0.3, 4, 0.3, 82)},
				new Piece[] {at(Blocks.DEEPSLATE_TILES, 0, 0, 0, 1.4, 0.35, 1.4), at(Blocks.COPPER_BLOCK, 0, 0.3, 0, 0.3, 4.4, 0.3), at(Blocks.LAPIS_BLOCK, 0, 4.5, 0, 0.5, 0.5, 0.5, 45)}),
		/** Water over the whole arena. */
		WATER(0.1F, 0.1F, false, new Piece[] {at(Blocks.BLUE_STAINED_GLASS, 0, 0, 0, 84, 0.5, 84)}),
		/** Half of the floor as a sheet that turns over. Its fold lies where it stands. */
		PAGE(0.1F, 0.1F, false, sheet()),
		/** Dry stone in the wet ground. */
		DRY(5, 0.5F, true, floor(5, 0.5, Blocks.SMOOTH_STONE, Blocks.POLISHED_ANDESITE, Blocks.SMOOTH_STONE, Blocks.STONE));

		public final float width;
		public final float height;
		/** Somebody can stand on it. */
		public final boolean solid;
		public final Piece[][] moods;

		Look(float width, float height, boolean solid, Piece[]... moods) {
			this.width = width;
			this.height = height;
			this.solid = solid;
			this.moods = moods;
		}

		private static Piece[] floorAt(double size, double y, double height) {
			Piece[] all = floor(size, height, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE);
			for (int i = 0; i < all.length; i++) {
				Piece p = all[i];
				all[i] = new Piece(p.state, p.x, (float) y, p.z, p.w, p.h, p.d, 0);
			}
			return all;
		}
	}

	/** What can be struck. Everything else does not stand in the way of a hit. */
	private static final java.util.Set<Look> TARGETS = java.util.EnumSet.of(Look.GONG, Look.MIRROR, Look.PORTRAIT, Look.MOUND, Look.BEAD, Look.BUBBLE, Look.HEART, Look.SLAG, Look.SHROOM, Look.KNOT,
			Look.TOWER, Look.SHELL, Look.ROD, Look.STAG);

	/** What a fight does when a player strikes something. False if nothing has happened. */
	public interface Struck {
		boolean by(ServerPlayer player, DamageSource source, float damage);
	}

	private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(ArenaThing.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(ArenaThing.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(ArenaThing.class, EntityDataSerializers.FLOAT);
	/** Ticks between two hits that count. */
	private static final int PAUSE = 8;

	private Boss owner;
	private int life;
	private Struck struck = (player, source, damage) -> false;
	private Consumer<ArenaThing> each = thing -> { };
	private int lastHit = -100;
	/** For the fight: which one of several this is, and how much it still stands. */
	int number;
	int hits;

	public ArenaThing(EntityType<? extends ArenaThing> type, Level level) {
		super(type, level);
		xpReward = 0;
		noPhysics = true;
		setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	/** @param life ticks until it is gone */
	static ArenaThing put(Boss owner, Look look, Vec3 at, float yaw, int life) {
		ArenaThing thing = ModEntities.ARENA_THING.create(owner.level(), EntitySpawnReason.MOB_SUMMONED);
		thing.owner = owner;
		thing.life = life;
		thing.entityData.set(LOOK, look.ordinal());
		thing.refreshDimensions();
		thing.snapTo(at.x, at.y, at.z, yaw, 0);
		thing.face(yaw);
		owner.level().addFreshEntity(thing);
		return thing;
	}

	ArenaThing onHit(Struck what) {
		struck = what;
		return this;
	}

	/** Called on the server in every tick, before anybody is carried. */
	ArenaThing onTick(Consumer<ArenaThing> what) {
		each = what;
		return this;
	}

	ArenaThing numbered(int number, int hits) {
		this.number = number;
		this.hits = hits;
		return this;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(LOOK, 0);
		data.define(MOOD, 0);
		data.define(SIZE, 1F);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (LOOK.equals(key) || SIZE.equals(key)) {
			refreshDimensions();
		}
	}

	@Override
	protected EntityDimensions getDefaultDimensions(Pose pose) {
		// Asked for the first time before there is any data.
		return entityData == null ? super.getDefaultDimensions(pose) : EntityDimensions.fixed(look().width * size(), look().height * size());
	}

	public Look look() {
		return Look.values()[Math.floorMod(entityData.get(LOOK), Look.values().length)];
	}

	public int mood() {
		return entityData.get(MOOD);
	}

	ArenaThing mood(int mood) {
		entityData.set(MOOD, mood);
		return this;
	}

	public float size() {
		return entityData.get(SIZE);
	}

	ArenaThing size(float size) {
		entityData.set(SIZE, size);
		refreshDimensions();
		return this;
	}

	public boolean belongsTo(Boss boss) {
		return owner == boss;
	}

	public int number() {
		return number;
	}

	/** Where it goes next. */
	void go(Vec3 at) {
		setPos(at.x, at.y, at.z);
	}

	void face(float yaw) {
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	/** Whether somebody stands on it. */
	public boolean holds(Entity entity) {
		AABB box = getBoundingBox();
		double gap = entity.getY() - box.maxY;
		return gap > -0.35 && gap < 0.3 && entity.getX() > box.minX - 0.3 && entity.getX() < box.maxX + 0.3 && entity.getZ() > box.minZ - 0.3 && entity.getZ() < box.maxZ + 0.3;
	}

	boolean touches(Entity entity) {
		return getBoundingBox().inflate(0.2).intersects(entity.getBoundingBox());
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return super.isPickable() && TARGETS.contains(look());
	}

	/** A touch does what a blow does. */
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand == InteractionHand.MAIN_HAND && look() == Look.STAG && player instanceof ServerPlayer server) {
			struck.by(server, damageSources().playerAttack(player), 0);
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public boolean showVehicleHealth() {
		return false;
	}

	@Override
	public boolean canBeCollidedWith(Entity other) {
		return look().solid && isAlive() && other instanceof Player;
	}

	@Override
	public boolean canBeAffected(MobEffectInstance effect) {
		return false;
	}

	@Override
	public boolean fireImmune() {
		return true;
	}

	@Override
	public boolean displayFireAnimation() {
		return false;
	}

	@Override
	public boolean isAffectedByPotions() {
		return false;
	}

	@Override
	public void tick() {
		Vec3 before = position();
		if (level() instanceof ServerLevel level) {
			if (owner == null || owner.isRemoved() || owner.isDeadOrDying() || tickCount > life) {
				vanish(level, tickCount <= life);
				return;
			}
			each.accept(this);
			if (isRemoved()) {
				return;
			}
		}
		double x = getX();
		double y = getY();
		double z = getZ();
		float pitch = getXRot();
		super.tick();
		if (!level().isClientSide()) {
			// Nothing else moves it, and it has no eyes to look ahead with.
			setXRot(pitch);
			setPos(x, y, z);
			setDeltaMovement(Vec3.ZERO);
		}
		if (look().solid) {
			Vec3 step = position().subtract(before);
			if (step.lengthSqr() > 1.0E-6 && step.length() < 3) {
				carry(step);
			}
		}
	}

	/** Whoever stands on it goes with it. Every client does that for its own player. */
	private void carry(Vec3 step) {
		if (level().isClientSide()) {
			for (Player player : level().players()) {
				if (player.isLocalPlayer() && holds(player.position(), step)) {
					player.setPos(player.getX() + step.x, Math.max(player.getY() + step.y, getBoundingBox().maxY), player.getZ() + step.z);
					player.resetFallDistance();
				}
			}
		}
	}

	private boolean holds(Vec3 feet, Vec3 step) {
		AABB box = getBoundingBox().move(step.scale(-1));
		double gap = feet.y - box.maxY;
		return gap > -0.4 && gap < 0.25 && feet.x > box.minX - 0.3 && feet.x < box.maxX + 0.3 && feet.z > box.minZ - 0.3 && feet.z < box.maxZ + 0.3;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (!(source.getEntity() instanceof ServerPlayer player) || owner == null || tickCount - lastHit < PAUSE || !isAlive()) {
			return false;
		}
		if (!struck.by(player, source, damage)) {
			return false;
		}
		lastHit = tickCount;
		if (!isRemoved()) {
			chips(level, 14);
			hurtTime = 6;
		}
		return true;
	}

	private void chips(ServerLevel level, int count) {
		AABB box = getBoundingBox();
		Piece[] pieces = look().moods[Math.floorMod(mood(), look().moods.length)];
		for (int i = 0; i < 3; i++) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, pieces[random.nextInt(pieces.length)].state), true, true, getX(), box.getCenter().y, getZ(), count, box.getXsize() / 4, box.getYsize() / 4, box.getZsize() / 4, 0.1);
		}
	}

	void vanish(ServerLevel level, boolean broken) {
		if (isRemoved()) {
			return;
		}
		ejectPassengers();
		if (broken) {
			chips(level, 26);
		} else {
			level.sendParticles(ParticleTypes.POOF, getX(), getY() + look().height / 2, getZ(), 12, look().width / 3, look().height / 3, look().width / 3, 0.02);
		}
		discard();
	}

	void sound(SoundEvent sound, float volume, float pitch) {
		level().playSound(null, BlockPos.containing(getX(), getY() + 1, getZ()), sound, getSoundSource(), volume, pitch);
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		return look() == Look.BELLY ? new Vec3(0, 0.15, -1.6) : new Vec3(0, look().height * 0.95, 0);
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return null;
	}

	/** Minecraft decides by the size of the box, and that of water or a page is tiny. */
	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 160 * 160;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}
}
