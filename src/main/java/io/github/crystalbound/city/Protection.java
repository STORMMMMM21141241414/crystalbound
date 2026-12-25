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
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;

/** Nobody but a player in creative mode changes the blocks of a city, but everybody may add some, see {@link CityBuilding}. No monster appears in it. */
public final class Protection {
	/** Things of the plan that open a screen, and how far around their place a click counts. */
	private static final Map<String, Integer> PLACES = Map.of("board", 2, "map", 4, "notes", 3);

	private Protection() {
	}

	static void register() {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> player.isCreative() || Cities.at(level, pos) == null || CityBuilding.isBuilt(level, pos));
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
			if (level instanceof ServerLevel server && Cities.at(level, pos) != null) {
				CityBuilding.broken(server, pos);
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			CitySite site = Cities.at(level, hit.getBlockPos());
			if (site == null || level.isClientSide() || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (!player.isCreative() && CityBuilding.isBuilt(level, hit.getBlockPos())) {
				// A fire would spread to the houses.
				return stack.getItem() instanceof FlintAndSteelItem || stack.getItem() instanceof FireChargeItem ? InteractionResult.FAIL : InteractionResult.PASS;
			}
			boolean builds = !player.isCreative() && stack.getItem() instanceof BlockItem;
			// The ground beside a board counts as a part of it, but who holds a block wants to build on it.
			if (builds && (player.isSecondaryUseActive() || hit.getDirection() == Direction.UP && !opens(level, hit.getBlockPos()))) {
				return stack.useOn(new UseOnContext(player, hand, hit));
			}
			String place = place(site, hit.getBlockPos());
			if (place != null && player instanceof ServerPlayer server && !(player.isCreative() && player.isSecondaryUseActive())) {
				if (hand == InteractionHand.MAIN_HAND) {
					use(server, place, hit.getBlockPos());
				}
				return InteractionResult.SUCCESS;
			}
			if (builds && !opens(level, hit.getBlockPos())) {
				// The chests of the city stay closed.
				return stack.useOn(new UseOnContext(player, hand, hit));
			}
			// A click with something in the hand while sneaking would use it on the block.
			return !player.isCreative() && player.isSecondaryUseActive() && !stack.isEmpty() ? InteractionResult.FAIL : InteractionResult.PASS;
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
		return opens(level, pos) || place(site, pos) != null || CityBuilding.allows(level, player, pos);
	}

	private static boolean opens(Level level, BlockPos pos) {
		Block block = level.getBlockState(pos).getBlock();
		return block instanceof DoorBlock || block instanceof FenceGateBlock || block instanceof TrapDoorBlock || block instanceof ButtonBlock || block instanceof BellBlock || block instanceof CraftingTableBlock;
	}
}
