package io.github.crystalbound.realm;

import com.mojang.datafixers.util.Pair;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.entity.CompanionSpawner;
import io.github.crystalbound.entity.PalEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Sold in the Hunter's Lodge. In one of the new biomes it leads to its Alpha, anywhere else it tells where the nearest of them is. */
public final class TrailItem extends Item {
	private static final int SEARCH = 4000;
	private static final int TRIES = 24;
	/** Most places around somebody in a cave are rock. */
	private static final int CAVE_TRIES = 400;
	private static final String[] WAYS = {"south", "south_west", "west", "north_west", "north", "north_east", "east", "south_east"};

	TrailItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level world, Player user, InteractionHand hand) {
		if (!(user instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}
		ServerLevel level = player.level();
		Realms.Realm here = realm(level.getBiome(player.blockPosition()));
		if (here == null) {
			Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(biome -> realm(biome) != null, player.blockPosition(), SEARCH, 64, 64);
			player.sendSystemMessage(found == null ? Component.translatable("message.crystalbound.trail_nothing")
					: Component.translatable("message.crystalbound.trail_biome", Component.translatable("biome.crystalbound." + realm(found.getSecond()).id()),
							way(player, Vec3.atCenterOf(found.getFirst())), distance(player, Vec3.atCenterOf(found.getFirst()))));
			// Only an answer costs nothing: the trail itself is still there.
			player.getCooldowns().addCooldown(player.getItemInHand(hand), 100);
			return InteractionResult.SUCCESS;
		}
		PalEntity alpha = appear(level, player, here);
		if (alpha == null) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.trail_no_place"));
			return InteractionResult.FAIL;
		}
		player.getItemInHand(hand).consume(1, player);
		player.sendSystemMessage(Component.translatable("message.crystalbound.trail_alpha", alpha.getType().getDescription(), way(player, alpha.position()), distance(player, alpha.position())));
		Vec3 step = alpha.position().subtract(player.position()).multiply(1, 0, 1).normalize();
		for (int i = 2; i < 14; i++) {
			Vec3 at = player.position().add(step.scale(i));
			level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.4, at.z, 3, 0.1, 0.1, 0.1, 0.01);
		}
		level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.5F, 0.8F);
		return InteractionResult.SUCCESS;
	}

	private static Realms.Realm realm(Holder<Biome> biome) {
		return biome.unwrapKey().filter(key -> key.identifier().getNamespace().equals(Crystalbound.MOD_ID)).map(key -> Realms.byId(key.identifier().getPath())).orElse(null);
	}

	private static PalEntity appear(ServerLevel level, ServerPlayer player, Realms.Realm realm) {
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Crystalbound.id(realm.alpha()));
		for (int i = 0; i < (realm.ground().cave() ? CAVE_TRIES : TRIES); i++) {
			double angle = player.getRandom().nextDouble() * Math.PI * 2;
			double far = realm.ground().cave() ? 14 + player.getRandom().nextDouble() * 26 : 28 + player.getRandom().nextDouble() * 16;
			int x = (int) Math.floor(player.getX() + Math.cos(angle) * far);
			int z = (int) Math.floor(player.getZ() + Math.sin(angle) * far);
			if (!level.isLoaded(new BlockPos(x, player.getBlockY(), z))) {
				continue;
			}
			BlockPos pos = realm.ground().cave() ? CompanionSpawner.height(level, player, x, z) : new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (pos != null && (realm.ground().sea() || level.getFluidState(pos.below()).isEmpty()) && level.noCollision(type.getSpawnAABB(x + 0.5, pos.getY(), z + 0.5))) {
				return (PalEntity) type.spawn(level, pos, EntitySpawnReason.EVENT);
			}
		}
		return null;
	}

	public static Component way(ServerPlayer player, Vec3 goal) {
		double angle = Math.toDegrees(Math.atan2(player.getX() - goal.x, goal.z - player.getZ()));
		return Component.translatable("message.crystalbound.way." + WAYS[Math.floorMod((int) Math.round(angle / 45), 8)]);
	}

	public static int distance(ServerPlayer player, Vec3 goal) {
		return (int) Math.round(goal.subtract(player.position()).horizontalDistance());
	}
}
