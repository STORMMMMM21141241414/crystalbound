package io.github.crystalbound.city.shop;

import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.life.Crime;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.village.town.Hamlet;
import io.github.crystalbound.village.town.Hamlets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;

/** The caravans between the cities and the villages. For the traveller the way takes three seconds. */
public final class Caravans {
	public static final int PRICE = 3;
	private static final int TICKS = 60;

	private record Journey(ServerPlayer player, BlockPos goal, Component name, long end) {
	}

	private static final List<Journey> JOURNEYS = new ArrayList<>();

	private Caravans() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> List.copyOf(JOURNEYS).stream().filter(journey -> journey.end <= server.overworld().getGameTime()).forEach(Caravans::arrive));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> JOURNEYS.clear());
	}

	/** From a city to the other two and to every village this player has been to. */
	static Counter.Page page(ServerPlayer player, City here) {
		Counter.Page page = Counter.Page.of("caravan");
		for (City city : City.values()) {
			CitySite site = Cities.site(city);
			if (city != here && site != null) {
				page.add(offer(player, new ItemStack(Items.SADDLE), Component.translatable("city.crystalbound." + city.id), site.center()), who -> travel(who, arrival(site), Component.translatable("city.crystalbound." + city.id)));
			}
		}
		Hamlets.known(player).stream().sorted(Comparator.comparingDouble(hamlet -> hamlet.center().distToCenterSqr(player.position()))).filter(hamlet -> hamlet.center().distToCenterSqr(player.position()) > 100 * 100)
				.forEach(hamlet -> page.add(offer(player, new ItemStack(Items.HAY_BLOCK), Component.literal(hamlet.name()), hamlet.center()), who -> travel(who, hamlet.center(), Component.literal(hamlet.name()))));
		return page;
	}

	/** From a village only to its city. */
	public static Counter.Page page(ServerPlayer player, Hamlet hamlet) {
		CitySite site = Cities.site(hamlet.city());
		Component name = Component.translatable("city.crystalbound." + hamlet.city().id);
		return Counter.Page.of("caravan").add(offer(player, new ItemStack(Items.SADDLE), name, site.center()), who -> travel(who, arrival(site), name));
	}

	private static BlockPos arrival(CitySite site) {
		return site.at(Cities.plan(site.city()).places.get("arrive"));
	}

	private static Counter.Offer offer(ServerPlayer player, ItemStack icon, Component name, BlockPos goal) {
		int far = (int) Math.sqrt(goal.distToCenterSqr(player.getX(), goal.getY(), player.getZ()));
		return new Counter.Offer(icon, name, Component.translatable("screen.crystalbound.shop.caravan.trip", name), Component.translatable("screen.crystalbound.shop.blocks", far),
				new ItemStack(Items.EMERALD, PRICE), !Crime.isMurderer(player));
	}

	private static boolean travel(ServerPlayer player, BlockPos goal, Component name) {
		if (JOURNEYS.stream().anyMatch(journey -> journey.player == player)) {
			return false;
		}
		if (Guild.isInFight(player)) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.guild.in_fight"));
			return false;
		}
		ServerLevel level = player.level().getServer().overworld();
		level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ChunkPos.containing(goal), 3);
		player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, TICKS + 30, 0, false, false));
		player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, TICKS, 6, false, false));
		player.level().playSound(null, player, SoundEvents.LLAMA_CHEST, SoundSource.NEUTRAL, 1, 0.8F);
		player.sendOverlayMessage(Component.translatable("message.crystalbound.city.leaving", name));
		JOURNEYS.add(new Journey(player, goal, name, level.getGameTime() + TICKS));
		Counter.close(player);
		return true;
	}

	private static void arrive(Journey journey) {
		JOURNEYS.remove(journey);
		ServerPlayer player = journey.player;
		if (player.hasDisconnected() || !player.isAlive()) {
			return;
		}
		ServerLevel level = player.level().getServer().overworld();
		BlockPos at = floor(level, journey.goal);
		player.stopRiding();
		player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), player.getYRot(), 0, true);
		player.resetFallDistance();
		level.playSound(null, at, SoundEvents.LLAMA_AMBIENT, SoundSource.NEUTRAL, 1, 1);
	}

	/** Nobody arrives inside a wall or in a well. */
	private static BlockPos floor(ServerLevel level, BlockPos goal) {
		BlockPos best = null;
		for (BlockPos near : BlockPos.withinManhattan(goal, 8, 0, 8)) {
			level.getChunk(near);
			for (int y : new int[] {goal.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ())}) {
				BlockPos at = new BlockPos(near.getX(), y, near.getZ());
				if (level.getBlockState(at.below()).isSolid() && level.getFluidState(at).isEmpty() && level.noCollision(net.minecraft.world.entity.EntityType.PLAYER.getSpawnAABB(at.getX() + 0.5, y, at.getZ() + 0.5))) {
					return at;
				}
			}
			best = best == null ? new BlockPos(near.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near.getX(), near.getZ()), near.getZ()) : best;
		}
		return best;
	}
}
