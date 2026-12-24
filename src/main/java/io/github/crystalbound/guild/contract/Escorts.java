package io.github.crystalbound.guild.contract;

import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.life.CityEntities;
import io.github.crystalbound.entity.CompanionSpawner;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.village.town.Hamlets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The way of a caravan from a village to a city. It waits for its escort in the village and is attacked on the road. */
public final class Escorts {
	/** Around the middle of the village. */
	private static final int MEET = 40;
	/** Blocks between two attacks. */
	private static final int ROAD = 260;
	private static final int ARRIVED = 30;

	private static final class Trek {
		private Caravaner driver;
		private double walked;
		private net.minecraft.world.phys.Vec3 last;
	}

	private static final Map<String, Trek> TREKS = new HashMap<>();

	private Escorts() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 5) {
				tick(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TREKS.clear());
	}

	private static void tick(MinecraftServer server) {
		TREKS.entrySet().removeIf(entry -> {
			boolean wanted = server.getPlayerList().getPlayers().stream().anyMatch(player -> Contracts.book(player).running().stream().anyMatch(contract -> contract.id().equals(entry.getKey()) && !contract.isDone()));
			if (!wanted && entry.getValue().driver != null) {
				entry.getValue().driver.leave();
			}
			return !wanted;
		});
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level().dimension() != Level.OVERWORLD || !player.isAlive() || player.isSpectator()) {
				continue;
			}
			for (Contract contract : Contracts.book(player).running()) {
				if (contract.kind() == Contract.Kind.ESCORT && !contract.isDone()) {
					walk(player, contract);
				}
			}
		}
	}

	private static void walk(ServerPlayer player, Contract contract) {
		ServerLevel level = player.level();
		Trek trek = TREKS.computeIfAbsent(contract.id(), id -> new Trek());
		if (trek.driver != null && trek.driver.isDeadOrDying()) {
			trek.driver = null;
			trek.walked = 0;
			player.sendSystemMessage(Component.translatable("message.crystalbound.escort.lost", contract.extra()));
			Contracts.progress(player, each -> each.id().equals(contract.id()), each -> each.with(0));
			return;
		}
		// The caravan waits at the stop, if the village has one.
		BlockPos start = Hamlets.stop(level, contract.hamlet()).or(contract::goal).orElse(player.blockPosition());
		if (contract.have() == 0) {
			if (Math.hypot(start.getX() - player.getX(), start.getZ() - player.getZ()) < MEET) {
				trek.driver = appear(level, player);
				if (trek.driver != null) {
					trek.last = trek.driver.position();
					player.sendSystemMessage(Component.translatable("message.crystalbound.escort.begin", Component.translatable("city.crystalbound." + contract.what())));
					Contracts.progress(player, each -> each.id().equals(contract.id()), each -> each.with(1));
				}
			}
			return;
		}
		if (trek.driver == null || trek.driver.isRemoved()) {
			// After a pause of the game, or left behind far away: it has kept up on its own.
			trek.driver = appear(level, player);
			if (trek.driver == null) {
				return;
			}
			trek.last = trek.driver.position();
		}
		Caravaner driver = trek.driver;
		if (driver.leader() == null || driver.leader().isRemoved() || !driver.leader().isAlive()) {
			driver.follow(player);
		}
		if (driver.leader() != player) {
			return;
		}
		trek.walked += Math.min(20, driver.position().subtract(trek.last).horizontalDistance());
		trek.last = driver.position();
		CitySite goal = Cities.site(City.valueOf(contract.what().toUpperCase(Locale.ROOT)));
		if (goal != null && goal.distance(player.getX(), player.getZ()) < CitySite.WALLS - 10 && driver.distanceTo(player) < ARRIVED) {
			Contracts.progress(player, each -> each.id().equals(contract.id()), each -> each.with(2));
			driver.leave();
			TREKS.remove(contract.id());
		} else if (trek.walked > ROAD) {
			trek.walked = 0;
			attack(level, player, driver);
		}
	}

	private static Caravaner appear(ServerLevel level, ServerPlayer player) {
		for (int i = 0; i < 40; i++) {
			BlockPos at = CompanionSpawner.height(level, player, player.getBlockX() + player.getRandom().nextInt(13) - 6, player.getBlockZ() + player.getRandom().nextInt(13) - 6);
			if (at != null && level.getFluidState(at).isEmpty() && level.noCollision(CityEntities.CARAVANER.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))) {
				Caravaner driver = CityEntities.CARAVANER.create(level, EntitySpawnReason.EVENT);
				driver.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
				driver.follow(player);
				level.addFreshEntity(driver);
				driver.bringLlama(level);
				return driver;
			}
		}
		return null;
	}

	/** Somebody wants the goods. */
	private static void attack(ServerLevel level, ServerPlayer player, Caravaner driver) {
		if (Cities.near(level, player.getX(), player.getZ(), 40) != null) {
			return;
		}
		List<EntityType<?>> kinds = Alphas.kinds(level.getBiome(player.blockPosition()).value(), false);
		if (kinds.isEmpty()) {
			return;
		}
		EntityType<?> kind = kinds.get(player.getRandom().nextInt(kinds.size()));
		boolean any = false;
		for (int i = 0; i < 3; i++) {
			PalEntity robber = Alphas.appear(level, player, kind, 16, 26);
			if (robber != null) {
				robber.setTarget(i == 0 ? player : driver);
				any = true;
			}
		}
		if (any) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.escort.attack"));
			level.playSound(null, driver, SoundEvents.LLAMA_ANGRY, SoundSource.NEUTRAL, 2, 0.8F);
		}
	}

	/** For the tests. */
	public static Caravaner driver(String contract) {
		Trek trek = TREKS.get(contract);
		return trek == null ? null : trek.driver;
	}
}
