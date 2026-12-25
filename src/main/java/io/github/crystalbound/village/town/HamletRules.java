package io.github.crystalbound.village.town;

import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.guild.contract.Contracts;
import io.github.crystalbound.village.Townsman;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** What clicks do in a village that has grown: the second board, the home for sale, and shops that are closed after a lost raid. */
public final class HamletRules {
	static final int HOME_PRICE = 60;
	/** How long a second click still means yes. */
	private static final int CONFIRM = 200;
	private static final Map<UUID, Long> ASKED = new HashMap<>();

	private HamletRules() {
	}

	static void register() {
		HamletNotes.register();
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level instanceof ServerLevel server && player instanceof ServerPlayer customer && !player.isSpectator() && isKeeper(entity)) {
				Hamlet hamlet = Hamlets.at(server, entity.blockPosition());
				if (hamlet != null && (hamlet.isClosed(server) || Raids.isRunning(hamlet))) {
					customer.sendOverlayMessage(Component.translatable(Raids.isRunning(hamlet) ? "message.crystalbound.raid.hiding" : "message.crystalbound.raid.closed"));
					return InteractionResult.FAIL;
				}
			}
			return InteractionResult.PASS;
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(level instanceof ServerLevel server) || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			Hamlet.Post post = post(server, hit.getBlockPos());
			if (post == null || !(player instanceof ServerPlayer guest)) {
				return InteractionResult.PASS;
			}
			if (hand != InteractionHand.MAIN_HAND) {
				return InteractionResult.FAIL;
			}
			Hamlet hamlet = Hamlets.at(server, post.pos());
			if (post.what().equals("board")) {
				Contracts.openBoard(guest, hit.getBlockPos(), 1);
				return InteractionResult.SUCCESS;
			}
			if (post.what().equals("sale")) {
				sell(server, guest, hamlet);
				return InteractionResult.SUCCESS;
			}
			if (isOwner(guest, hamlet)) {
				return InteractionResult.PASS;
			}
			guest.sendOverlayMessage(Component.translatable(hamlet.state().owner().isEmpty() ? "message.crystalbound.home.not_yours" : "message.crystalbound.home.sold", HOME_PRICE));
			return InteractionResult.FAIL;
		});
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> {
			Hamlet.Post post = level instanceof ServerLevel server && !player.isCreative() ? post(server, pos) : null;
			return post == null || post.what().startsWith("home_") && isOwner(player, Hamlets.at((ServerLevel) level, post.pos()));
		});
		// They hide during a raid and nobody of the cult gets them.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, damage) -> !(victim instanceof AbstractVillager && !(victim instanceof Townsman man && man.role() == Townsman.Role.GUARD) && source.getEntity() instanceof Enemy
				&& victim.level() instanceof ServerLevel level && Raids.isNear(level, victim.blockPosition())));
		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
			if (victim instanceof Townsman man && man.role() == Townsman.Role.GUARD && victim.level() instanceof ServerLevel level) {
				BlockPos home = man.hasHome() ? man.getHomePosition() : man.blockPosition();
				Hamlet hamlet = Hamlets.at(level, home);
				if (hamlet != null) {
					Hamlets.save(level, hamlet.fallen(home));
				}
			}
		});
	}

	private static boolean isKeeper(Entity entity) {
		return entity instanceof Villager || entity instanceof Townsman man && man.role() != Townsman.Role.GUARD || entity instanceof CityPerson person && person.hamlet() != 0 && !person.job().fights();
	}

	/** Whether this is a thing of a home that somebody else, or nobody yet, has bought. */
	public static boolean isForeign(ServerPlayer player, BlockPos pos) {
		Hamlet.Post post = post(player.level(), pos);
		return post != null && post.what().startsWith("home_") && !isOwner(player, Hamlets.at(player.level(), post.pos()));
	}

	private static boolean isOwner(Player player, Hamlet hamlet) {
		return hamlet != null && hamlet.state().owner().equals(player.getStringUUID());
	}

	/** The board, the sign or a thing of the home that is at this place. */
	private static Hamlet.Post post(ServerLevel level, BlockPos pos) {
		if (level.dimension() != Level.OVERWORLD) {
			return null;
		}
		for (Hamlet hamlet : Hamlets.all(level)) {
			if (hamlet.state().posts().isEmpty() || !hamlet.center().closerThan(pos, 220)) {
				continue;
			}
			for (Hamlet.Post post : hamlet.state().posts()) {
				boolean at = switch (post.what()) {
					case "sale", "home_chest_0", "home_chest_1" -> post.pos().equals(pos);
					// Both halves
					case "home_bed" -> post.pos().distManhattan(pos) <= 1 && level.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.BedBlock;
					case "board" -> post.pos().distManhattan(pos) <= 1 && level.getBlockState(pos).is(io.github.crystalbound.ModBlocks.QUEST_BOARD);
					default -> false;
				};
				if (at) {
					return post;
				}
			}
		}
		return null;
	}

	private static void sell(ServerLevel level, ServerPlayer player, Hamlet hamlet) {
		if (!hamlet.state().owner().isEmpty()) {
			player.sendOverlayMessage(Component.translatable(isOwner(player, hamlet) ? "message.crystalbound.home.yours" : "message.crystalbound.home.sold", HOME_PRICE));
			return;
		}
		if (player.getInventory().countItem(Items.EMERALD) < HOME_PRICE) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.home.price", HOME_PRICE));
			return;
		}
		Long before = ASKED.remove(player.getUUID());
		if (before == null || level.getGameTime() - before > CONFIRM || level.getGameTime() < before) {
			ASKED.put(player.getUUID(), level.getGameTime());
			player.sendOverlayMessage(Component.translatable("message.crystalbound.home.sure", HOME_PRICE));
			return;
		}
		player.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.EMERALD), HOME_PRICE, player.inventoryMenu.getCraftSlots());
		Hamlets.save(level, hamlet.sold(player.getStringUUID()));
		Growth.words(level, hamlet.post("sale").pos(), Component.empty(), Component.translatable("sign.crystalbound.home"), player.getName(), Component.empty());
		player.sendSystemMessage(Component.translatable("message.crystalbound.home.bought", hamlet.name()));
		level.playSound(null, player, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1);
	}
}
