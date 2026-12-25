package io.github.crystalbound.gear;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.realm.TrailItem;
import io.github.crystalbound.skill.Abilities;
import io.github.crystalbound.worldgen.RareBiome;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** What the gear of the new biomes does. Called by {@link GearEffects}. */
public final class RealmEffects {
	private static final double CHESTS = 24;
	private static final double WATCHED = 16;
	private static final int BURNING_HITS = 5;
	private static final int BLIND = 60;
	private static final double FRIENDS = 8;

	private RealmEffects() {
	}

	/** Every ten ticks. */
	static void tick(ServerPlayer player, String set) {
		ServerLevel level = player.level();
		if (player.isSpectator()) {
			return;
		}
		if (set.equals("lantern")) {
			BlockPos pos = BlockPos.containing(player.getEyePosition());
			if (level.getBlockState(pos).isAir() && !level.getBlockState(pos).is(ModBlocks.GLOW)) {
				level.setBlockAndUpdate(pos, ModBlocks.GLOW.defaultBlockState());
			}
		}
		if (player.tickCount % 20 == 0 && Accessories.wears(player, "guiding_lamp")) {
			chests(level, player);
		}
		if (player.tickCount % 20 == 0 && Accessories.wears(player, "vigil_candle")) {
			watch(level, player);
		}
		if (player.isShiftKeyDown() && Accessories.wears(player, "folded_compass")) {
			compass(level, player);
		}
	}

	/** Where the next arena is and for whom it was last looked up. Looking for one takes a moment. */
	private record Way(BlockPos pos, RareBiome biome, int time, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
	}

	private static final java.util.Map<java.util.UUID, Way> WAYS = new java.util.concurrent.ConcurrentHashMap<>();

	/** The strongest boss a player of that level can beat. */
	static RareBiome goal(int level) {
		RareBiome best = RareBiome.MIST_MARSH;
		for (RareBiome biome : RareBiome.values()) {
			if (biome.bossLevel() <= level + 2 && biome.bossLevel() > best.bossLevel()) {
				best = biome;
			}
		}
		return best;
	}

	/** Whether it has found an arena. */
	public static boolean compass(ServerLevel level, ServerPlayer player) {
		RareBiome goal = goal(Progression.get(player).level());
		Way way = WAYS.get(player.getUUID());
		int now = level.getServer().getTickCount();
		if (way == null || way.biome != goal || way.dimension != level.dimension() || Math.abs(now - way.time) > 1200) {
			var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(goal.id() + "_arena")));
			var found = structure.map(s -> level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(s), player.blockPosition(), 100, false)).orElse(null);
			way = new Way(found == null ? null : found.getFirst(), goal, now, level.dimension());
			WAYS.put(player.getUUID(), way);
		}
		if (way.pos == null) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.compass_nothing"));
			return false;
		}
		Vec3 at = Vec3.atCenterOf(way.pos);
		player.sendOverlayMessage(Component.translatable("message.crystalbound.compass", Component.translatable("biome.crystalbound." + goal.id()), goal.bossLevel(),
				TrailItem.way(player, at), TrailItem.distance(player, at)));
		Vec3 step = at.subtract(player.position()).multiply(1, 0, 1).normalize();
		for (int i = 2; i < 7; i++) {
			show(player, ParticleTypes.END_ROD, player.position().add(step.scale(i)).add(0, 0.5, 0), 1, 0.03);
		}
		return true;
	}

	/** Calligraph Staff: ink along the way of a bolt hurts everybody but the one it has hit. */
	public static void write(ServerPlayer player, Vec3 from, Vec3 to, Element element, net.minecraft.world.entity.Entity hit) {
		Vec3 way = to.subtract(from);
		double length = way.length();
		if (length < 0.5) {
			return;
		}
		way = way.scale(1 / length);
		for (double far = 0.5; far < length; far += 0.35) {
			burst(player, from.add(way.scale(far)), ParticleTypes.SQUID_INK, 1, 0.03);
		}
		for (LivingEntity enemy : Abilities.around(player, from.add(to).scale(0.5), length / 2 + 2)) {
			Vec3 at = enemy.getBoundingBox().getCenter().subtract(from);
			double along = at.dot(way);
			if (enemy != hit && along > 0 && along < length && at.subtract(way.scale(along)).length() < 1 + enemy.getBbWidth() / 2) {
				Abilities.hurt(player, enemy, element, 0.5, 8);
			}
		}
	}

	static boolean onGrass(ServerPlayer player) {
		return player.getBlockStateOn().is(Blocks.GRASS_BLOCK) || player.getInBlockState().is(Blocks.SHORT_GRASS) || player.getInBlockState().is(Blocks.TALL_GRASS);
	}

	/** Sparks that fly from the player towards the three nearest chests. */
	private static void chests(ServerLevel level, ServerPlayer player) {
		ChunkPos middle = player.chunkPosition();
		java.util.List<BlockEntity> found = new java.util.ArrayList<>();
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(middle.x() + x, middle.z() + z);
				if (chunk != null) {
					chunk.getBlockEntities().values().stream().filter(b -> b instanceof ChestBlockEntity || b instanceof BarrelBlockEntity)
							.filter(b -> b.getBlockPos().getCenter().distanceTo(player.getEyePosition()) < CHESTS).forEach(found::add);
				}
			}
		}
		found.sort(Comparator.comparingDouble(b -> b.getBlockPos().getCenter().distanceToSqr(player.position())));
		for (BlockEntity chest : found.subList(0, Math.min(3, found.size()))) {
			Vec3 from = player.position().add(0, 1.1, 0);
			Vec3 way = chest.getBlockPos().getCenter().subtract(from);
			for (double far = 1; far < Math.min(5, way.length()); far += 0.5) {
				Vec3 at = from.add(way.normalize().scale(far));
				show(player, ParticleTypes.SMALL_FLAME, at, 1, 0.03);
			}
			show(player, ParticleTypes.END_ROD, chest.getBlockPos().getCenter().add(0, 0.7, 0), 3, 0.2);
		}
	}

	/** Stalkers nobody sees yet, and what is hidden in the ground. */
	private static void watch(ServerLevel level, ServerPlayer player) {
		for (PalEntity pal : level.getEntitiesOfClass(PalEntity.class, player.getBoundingBox().inflate(WATCHED), PalEntity::isInvisible)) {
			show(player, ParticleTypes.SMALL_FLAME, pal.getBoundingBox().getCenter(), 12, pal.getBbWidth() * 0.4);
		}
		for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-8, -4, -8), player.blockPosition().offset(8, 4, 8))) {
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof BasePressurePlateBlock || state.getBlock() instanceof TripWireBlock || state.is(Blocks.TNT) || state.is(Blocks.TRAPPED_CHEST)) {
				show(player, ParticleTypes.SMALL_FLAME, pos.getCenter(), 4, 0.25);
			}
		}
	}

	/** Only this player sees it, even through walls of leaves far away. */
	private static void show(ServerPlayer player, ParticleOptions particle, Vec3 at, int count, double spread) {
		player.level().sendParticles(player, particle, true, true, at.x, at.y, at.z, count, spread, spread, spread, 0.005);
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.05);
	}

	/** After a full hit, see {@link GearEffects#afterHit}. */
	static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, boolean third, boolean heavy, boolean melee) {
		ServerLevel level = player.level();
		Vec3 at = victim.getBoundingBox().getCenter();
		if (third && Gear.is(weapon, "parasol_saber")) {
			burst(player, victim.position(), ParticleTypes.CLOUD, 14, 0.3);
			if (!Combat.isBoss(victim)) {
				victim.setDeltaMovement(victim.getDeltaMovement().multiply(0.3, 0, 0.3).add(0, 0.7, 0));
				victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30));
				victim.needsSync = true;
			}
			level.playSound(null, victim, SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
		} else if (!melee && Gear.is(weapon, "rumor_bow")) {
			Abilities.around(player, at, 6).stream().filter(e -> e != victim).min(Comparator.comparingDouble(victim::distanceToSqr)).ifPresent(next -> {
				Vec3 way = next.getBoundingBox().getCenter().subtract(at);
				for (double t = 0; t <= 1; t += 0.1) {
					burst(player, at.add(way.scale(t)), ParticleTypes.NOTE, 1, 0.05);
				}
				Abilities.hurt(player, next, Element.NEUTRAL, 0.5, 8);
				level.playSound(null, next, SoundEvents.PARROT_AMBIENT, SoundSource.PLAYERS, 0.8F, 1.6F);
			});
		} else if (!melee && Gear.is(weapon, "wick_wand")) {
			victim.igniteForSeconds(4);
		} else if (third && Gear.is(weapon, "masked_spear")) {
			burst(player, at, ParticleTypes.CRIT, 16, 0.3);
			Abilities.hurt(player, victim, Element.PLANT, 0.8, 8);
			level.playSound(null, victim, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1, 0.8F);
		} else if (heavy && !melee && Gear.is(weapon, "lurebow")) {
			lure(player, victim, at);
		}
		if (third && Gear.is(weapon, "sunwheel_spear")) {
			victim.igniteForSeconds(5);
			burst(player, at, ParticleTypes.FLAME, 24, 0.35);
			level.playSound(null, victim, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
		} else if (melee && Gear.is(weapon, "resin_blade")) {
			slow(player, victim, 1, Blocks.HONEY_BLOCK);
		} else if (!melee && Gear.is(weapon, "honeyed_bow")) {
			slow(player, victim, 2, Blocks.HONEYCOMB_BLOCK);
		} else if (!melee && Gear.is(weapon, "siren_staff")) {
			slow(player, victim, 1, Blocks.TUBE_CORAL_BLOCK);
		} else if (heavy && melee && Gear.is(weapon, "foamlance") && Combat.fighter(player).foam != player.tickCount) {
			// Once for a stab, however many it goes through.
			Combat.fighter(player).foam = player.tickCount;
			GearEffects.wave(player, 4.5, 0.4);
		} else if (Gear.is(weapon, "river_crook")) {
			for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(FRIENDS), e -> e != player && e.isAlive()
					&& (e instanceof ServerPlayer other && !other.isSpectator() || e instanceof OwnableEntity pet && pet.getOwner() == player))) {
				if (friend.getHealth() < friend.getMaxHealth()) {
					friend.heal(friend.getMaxHealth() * 0.04F);
					level.sendParticles(ParticleTypes.HEART, friend.getX(), friend.getY(1.1), friend.getZ(), 2, 0.3, 0.2, 0.3, 0);
				}
			}
			burst(player, at, ParticleTypes.SPLASH, 20, 0.4);
		}
		if (heavy && melee && Gear.is(weapon, "foldblade") && Combat.fighter(player).foam != player.tickCount) {
			Combat.fighter(player).foam = player.tickCount;
			Combat.fighter(player).folded ^= true;
			level.playSound(null, player, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2F, Combat.fighter(player).folded ? 1.4F : 0.7F);
		} else if (heavy && melee && Gear.is(weapon, "grasping_spear") && !Combat.isBoss(victim)) {
			Vec3 way = player.position().subtract(victim.position()).multiply(1, 0, 1);
			if (way.length() > 2.2) {
				// After the push of the stab itself
				Combat.fighter(player).pulled.add(victim);
			}
		} else if (heavy && melee && Gear.is(weapon, "tine_longspear")) {
			Combat.bleed(player, victim);
		} else if (!melee && Gear.is(weapon, "velvet_bow") && victim instanceof Mob mob && mob.getTarget() != player && !Combat.isBoss(mob)) {
			Combat.blind(mob, 40);
			burst(player, mob.getEyePosition(), ParticleTypes.SQUID_INK, 6, 0.2);
		}
		GearEffects.reach(player);
		if (melee && Gear.is(weapon, "candlebrand")) {
			Fighter fighter = Combat.fighter(player);
			if (heavy) {
				fighter.candle = BURNING_HITS;
				burst(player, player.getEyePosition().add(player.getLookAngle()), ParticleTypes.FLAME, 30, 0.3);
				level.playSound(null, player, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
			} else if (fighter.candle > 0) {
				fighter.candle--;
				victim.igniteForSeconds(3);
				burst(player, at, ParticleTypes.FLAME, 14, 0.3);
				Abilities.hurt(player, victim, Element.FIRE, 0.3, 4);
			}
		}
	}

	private static void slow(ServerPlayer player, LivingEntity victim, int strength, Block block) {
		if (!Combat.isBoss(victim)) {
			victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, strength));
		}
		burst(player, victim.getBoundingBox().getCenter(), new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState()), 14, 0.3);
	}

	/** When a dodge starts. */
	static void dodged(ServerPlayer player) {
		if (player.isOnFire() && Accessories.wears(player, "spring_band")) {
			player.clearFire();
			burst(player, player.position().add(0, 1, 0), ParticleTypes.SPLASH, 40, 0.4);
			player.level().playSound(null, player, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6F, 1.3F);
		}
		if (Gear.fullSet(player).equals("petalguard")) {
			Vec3 at = player.position().add(0, 1, 0);
			burst(player, at, ParticleTypes.CHERRY_LEAVES, 70, 1.1);
			player.level().playSound(null, player, SoundEvents.CHERRY_LEAVES_BREAK, SoundSource.PLAYERS, 1, 1.2F);
			for (LivingEntity enemy : Abilities.around(player, at, 3)) {
				if (enemy instanceof Mob mob && !Combat.isBoss(mob)) {
					Combat.blind(mob, 40);
				}
			}
		}
	}

	private static void lure(ServerPlayer player, LivingEntity victim, Vec3 at) {
		burst(player, at, ParticleTypes.GLOW, 50, 0.6);
		player.level().playSound(null, victim, ModSounds.WEB, SoundSource.PLAYERS, 0.8F, 0.7F);
		for (LivingEntity enemy : Abilities.around(player, at, 12)) {
			Vec3 way = at.subtract(enemy.position()).multiply(1, 0, 1);
			if (enemy != victim && enemy instanceof Enemy && !Combat.isBoss(enemy) && way.length() > 2) {
				enemy.setDeltaMovement(way.normalize().scale(Math.min(1.3, way.length() * 0.16)).add(0, 0.3, 0));
				enemy.needsSync = true;
			}
		}
	}

	/** After a perfect block. */
	static void parried(ServerPlayer player, DamageSource source) {
		if (Gear.is(player.getUseItem(), "mask_buckler") && source.getEntity() instanceof Mob mob && !Combat.isBoss(mob)) {
			Combat.blind(mob, BLIND);
			burst(player, mob.getEyePosition(), ParticleTypes.SQUID_INK, 24, 0.25);
		}
		if (Gear.is(player.getUseItem(), "gong_buckler")) {
			Vec3 at = player.position().add(0, 1, 0);
			burst(player, at, ParticleTypes.WAX_ON, 60, 1.6);
			player.level().playSound(null, player, ModSounds.VESPERGONG_CALL, SoundSource.PLAYERS, 0.7F, 1.4F);
			for (LivingEntity enemy : Abilities.around(player, at, 4.5)) {
				Abilities.hurt(player, enemy, Element.EARTH, 0.6, 12);
			}
		}
	}
}
