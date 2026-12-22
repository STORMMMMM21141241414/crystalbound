package io.github.crystalbound.client;

import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModComponents.Weapon;
import io.github.crystalbound.Network.Action;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.WeaponKind;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.HitResult;

/** The attack button with a weapon in the hand: a click is a normal hit, holding it charges a heavy one. */
public final class Attacking {
	/** Shorter presses are normal hits. */
	private static final int HOLD = 4;
	/** With an enemy this close, holding the button does not dig. */
	private static final double FIGHT = 8;

	private static int held;
	private static int charge = -1;
	private static boolean digging;

	private Attacking() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Attacking::tick);
	}

	public static Weapon weapon(LocalPlayer player) {
		return player == null ? null : player.getMainHandItem().get(ModComponents.WEAPON);
	}

	/** 0 to 1, or -1 while nothing is charged. */
	public static float charged() {
		return charge < 0 ? -1 : Math.min(1, (float) charge / CombatMath.CHARGE_TICKS);
	}

	/** A staff shoots instead of hitting. */
	public static boolean cast(LocalPlayer player) {
		Weapon weapon = weapon(player);
		if (weapon == null || weapon.kind() != WeaponKind.STAFF || player.isUsingItem()) {
			return false;
		}
		if (player.getAttackStrengthScale(0.5F) >= 0.9) {
			CrystalboundClient.send(Action.CAST, "");
			player.swing(InteractionHand.MAIN_HAND);
			player.resetAttackStrengthTicker();
		}
		return true;
	}

	/** Whether the held button belongs to the weapon and must not break blocks. */
	public static boolean holds() {
		return held > 0 && !digging;
	}

	private static boolean wantsToDig(Minecraft client) {
		return client.hitResult != null && client.hitResult.getType() == HitResult.Type.BLOCK && client.level.getEntitiesOfClass(LivingEntity.class,
				client.player.getBoundingBox().inflate(FIGHT), e -> e instanceof Enemy && e.isAlive()).isEmpty();
	}

	private static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		boolean down = player != null && client.screen == null && client.options.keyAttack.isDown() && weapon(player) != null && !player.isUsingItem() && player.isAlive()
				&& !player.isSpectator();
		if (!down) {
			if (charge >= CombatMath.CHARGE_TICKS && player != null && weapon(player) != null && client.screen == null) {
				CrystalboundClient.send(Action.HEAVY, "");
				player.swing(InteractionHand.MAIN_HAND);
				player.resetAttackStrengthTicker();
			}
			held = 0;
			charge = -1;
			digging = false;
			return;
		}
		if (held++ == 0) {
			digging = wantsToDig(client);
		}
		if (digging) {
			return;
		}
		if (held == HOLD) {
			charge = 0;
			CrystalboundClient.send(Action.CHARGE, "");
		} else if (charge >= 0 && ++charge == CombatMath.CHARGE_TICKS) {
			player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.4F, 1.6F);
		}
	}
}
