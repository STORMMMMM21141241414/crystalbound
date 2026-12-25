package io.github.crystalbound.city.life;

import io.github.crystalbound.city.City;
import io.github.crystalbound.city.Cities;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;

/** Cats on the market, hounds beside the watch, hens in the lanes. Like the people they are only there while somebody is near, and they belong to the city. */
final class CityAnimals {
	private static final String TAG = "crystalbound_city_animal";
	private static final int MOST = 16;
	private static final double SEEN = 64;
	private static final double CLOSE = 14;
	private static final double GONE = 84;
	/** Those that this game has brought. Any other with the tag comes from a save. */
	private static final Set<UUID> OURS = new HashSet<>();

	private final Mob[] here = new Mob[MOST];
	private final BlockPos[] homes = new BlockPos[MOST];
	private final List<EntityType<? extends Mob>> kinds = new ArrayList<>();

	CityAnimals(City city, List<BlockPos> walks, BlockPos market) {
		Random random = new Random(city.ordinal() * 77L + 5);
		for (int i = 0; i < MOST; i++) {
			// Half of them stay where most people are.
			List<BlockPos> busy = i % 8 < 4 ? walks.stream().filter(walk -> walk.closerThan(market, 45)).toList() : walks;
			homes[i] = (busy.isEmpty() ? walks : busy).get(random.nextInt((busy.isEmpty() ? walks : busy).size()));
			kinds.add(switch (city) {
				case CAIRNHOLD -> i % 4 == 0 ? EntityType.WOLF : i % 4 == 1 ? EntityType.CHICKEN : EntityType.CAT;
				case THORNWALL -> i % 4 == 3 ? EntityType.CAT : i % 4 == 2 ? EntityType.CHICKEN : EntityType.WOLF;
				case BELLMERE -> i % 2 == 0 ? EntityType.CAT : i % 4 == 1 ? EntityType.CHICKEN : EntityType.WOLF;
			});
		}
	}

	static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob && entity.entityTags().contains(TAG) && !OURS.contains(entity.getUUID())) {
				entity.discard();
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() || !entity.entityTags().contains(TAG) || !(entity instanceof Mob mob)) {
				return InteractionResult.PASS;
			}
			if (hand == InteractionHand.MAIN_HAND && level instanceof ServerLevel server) {
				server.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + mob.getBbHeight() + 0.2, mob.getZ(), 3, 0.25, 0.15, 0.25, 0);
				mob.playAmbientSound();
				mob.getLookControl().setLookAt(player);
			}
			// Nobody tames, shears or feeds what belongs to the city.
			return InteractionResult.SUCCESS;
		});
	}

	static void forget() {
		OURS.clear();
	}

	void tick(ServerLevel level, List<ServerPlayer> near) {
		for (int i = 0; i < MOST; i++) {
			Mob mob = here[i];
			if (mob != null && mob.isAlive() && !mob.isRemoved()) {
				if (CityLife.nearest(near, mob.getX(), mob.getY(), mob.getZ()) > GONE || Cities.at(level, mob.blockPosition()) == null) {
					leave(i);
				} else if (homes[i].distToCenterSqr(mob.position()) > 20 * 20 && mob.getNavigation().isDone()) {
					mob.getNavigation().moveTo(homes[i].getX() + 0.5, homes[i].getY(), homes[i].getZ() + 0.5, 1);
				}
				continue;
			}
			here[i] = null;
			double far = CityLife.nearest(near, homes[i].getX(), homes[i].getY(), homes[i].getZ());
			if (far > CLOSE && far < SEEN && level.isPositionEntityTicking(homes[i])) {
				here[i] = appear(level, kinds.get(i), homes[i]);
				return;
			}
		}
	}

	private static Mob appear(ServerLevel level, EntityType<? extends Mob> kind, BlockPos at) {
		Mob mob = kind.create(level, EntitySpawnReason.STRUCTURE);
		if (mob == null) {
			return null;
		}
		mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextInt(360), 0);
		mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.STRUCTURE, null);
		if (mob instanceof TamableAnimal animal) {
			// Tame, so that cats do not flee and hounds do not hunt.
			animal.setTame(true, false);
		}
		mob.addTag(TAG);
		mob.setInvulnerable(true);
		mob.setPersistenceRequired();
		OURS.add(mob.getUUID());
		level.addFreshEntity(mob);
		return mob;
	}

	private void leave(int number) {
		OURS.remove(here[number].getUUID());
		here[number].discard();
		here[number] = null;
	}

	void leave() {
		for (int i = 0; i < MOST; i++) {
			if (here[i] != null) {
				leave(i);
			}
		}
	}

	/** How many are here, for tests. */
	int count() {
		int count = 0;
		for (Mob mob : here) {
			count += mob != null && mob.isAlive() ? 1 : 0;
		}
		return count;
	}
}
