package io.github.crystalbound.city.life;

import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.entity.PalEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

/**
 * Whoever is inside the walls and not wanted there is safe: no monster can hurt them, those that have followed them forget them, and the watch comes for the monsters.
 * Slowly all wounds heal. Only the bosses of the arena do not care.
 */
public final class CityPeace {
	private static final double AROUND = 40;
	/** A monster that the guards cannot reach is gone after so many ticks. */
	private static final int LOST = 800;
	private static final int CALM = 100;
	private static final double BOSS = 64;

	private static final Set<UUID> INSIDE = new HashSet<>();
	private static final Map<UUID, Long> MONSTERS = new HashMap<>();

	private CityPeace() {
	}

	static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) -> !(victim instanceof ServerPlayer player && source.getEntity() instanceof Enemy && !(source.getEntity() instanceof Boss) && safe(player)));
	}

	static void forget() {
		INSIDE.clear();
		MONSTERS.clear();
	}

	/** Whether nothing can happen to this player right now, because the city protects them. */
	public static boolean safe(ServerPlayer player) {
		CitySite site = Cities.at(player.level(), player.blockPosition());
		return site != null && Crime.of(player, site.city()) == null && player.level().getEntitiesOfClass(Boss.class, player.getBoundingBox().inflate(BOSS), boss -> !boss.waiting()).isEmpty();
	}

	/** Once a second. */
	static void tick(ServerPlayer player) {
		ServerLevel level = player.level();
		CitySite site = Cities.at(level, player.blockPosition());
		if (site == null) {
			CitySite near = Cities.near(level, player.getX(), player.getZ(), 12);
			// Somebody on the threshold has not left yet.
			if (near == null && INSIDE.remove(player.getUUID())) {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.city.unsafe"));
			}
			return;
		}
		if (!safe(player)) {
			return;
		}
		City city = site.city();
		if (INSIDE.add(player.getUUID())) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.city.safe", Component.translatable("city.crystalbound." + city.id)));
		}
		if (player.tickCount - player.getLastHurtByMobTimestamp() > CALM && level.getGameTime() / 20 % 2 == 0 && player.getHealth() < player.getMaxHealth()) {
			player.heal(1);
		}
		long now = level.getGameTime();
		MONSTERS.values().removeIf(since -> now - since > LOST * 3);
		for (Mob monster : level.getEntitiesOfClass(Mob.class, AABB.ofSize(player.position(), AROUND * 2, 40, AROUND * 2), CityPeace::intrudes)) {
			boolean hunting = monster.getTarget() instanceof ServerPlayer;
			if (hunting) {
				monster.setTarget(null);
				monster.getNavigation().stop();
			}
			if (monster instanceof PalEntity) {
				// Wild ones only lose their way.
				continue;
			}
			long since = MONSTERS.computeIfAbsent(monster.getUUID(), id -> now);
			if (now - since > LOST && !monster.isPersistenceRequired() && !monster.hasCustomName()) {
				level.sendParticles(ParticleTypes.POOF, monster.getX(), monster.getY(0.5), monster.getZ(), 16, 0.3, 0.5, 0.3, 0.02);
				monster.discard();
			} else {
				CityLife.defend(level, city, monster);
			}
		}
	}

	private static boolean intrudes(LivingEntity who) {
		return who instanceof Enemy && who.isAlive() && !(who instanceof Boss) && Cities.at(who.level(), who.blockPosition()) != null;
	}
}
