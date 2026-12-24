package io.github.crystalbound.city;

import io.github.crystalbound.city.plan.Canvas;
import io.github.crystalbound.guild.contract.Contracts;
import io.github.crystalbound.guild.contract.Sightings;
import io.github.crystalbound.city.shop.Shops;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;

/** Nobody but a player in creative mode changes a block of a city, and no monster appears in it. */
public final class Protection {
	/** Things of the plan that open a screen, and how far around their place a click counts. */
	private static final Map<String, Integer> PLACES = Map.of("board", 2, "map", 4, "notes", 3);

	private Protection() {
	}

	static void register() {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> player.isCreative() || Cities.at(level, pos) == null);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			CitySite site = Cities.at(level, hit.getBlockPos());
			if (site == null || level.isClientSide() || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			String place = place(site, hit.getBlockPos());
			if (place != null && player instanceof ServerPlayer server && !(player.isCreative() && player.isSecondaryUseActive())) {
				if (hand == InteractionHand.MAIN_HAND) {
					use(server, place, hit.getBlockPos());
				}
				return InteractionResult.SUCCESS;
			}
			// A click with something in the hand while sneaking would place it.
			return !player.isCreative() && player.isSecondaryUseActive() && !player.getItemInHand(hand).isEmpty() ? InteractionResult.FAIL : InteractionResult.PASS;
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			// They do not ask where they may appear.
			if (entity.tickCount == 0 && (entity instanceof Phantom || entity instanceof PatrollingMonster) && Cities.at(level, entity.blockPosition()) != null) {
				entity.discard();
			}
		});
	}

	private static String place(CitySite site, BlockPos pos) {
		Canvas plan = Cities.planned(site.city());
		if (plan == null) {
			return null;
		}
		for (Map.Entry<String, Integer> place : PLACES.entrySet()) {
			BlockPos at = plan.places.get(place.getKey());
			if (at != null && site.at(at).closerThan(pos, place.getValue())) {
				return place.getKey();
			}
		}
		return null;
	}

	private static void use(ServerPlayer player, String place, BlockPos pos) {
		switch (place) {
			case "board" -> Contracts.openBoard(player, pos);
			case "map" -> Sightings.show(player);
			default -> Shops.notes(player, pos);
		}
	}

	/** Whether somebody may click on this block, for {@code mayInteract} of a level. */
	public static boolean allows(Level level, Player player, BlockPos pos) {
		CitySite site = Cities.at(level, pos);
		if (site == null || player.isCreative()) {
			return true;
		}
		Block block = level.getBlockState(pos).getBlock();
		return block instanceof DoorBlock || block instanceof FenceGateBlock || block instanceof TrapDoorBlock || block instanceof ButtonBlock || block instanceof BellBlock || block instanceof CraftingTableBlock
				|| place(site, pos) != null;
	}
}
