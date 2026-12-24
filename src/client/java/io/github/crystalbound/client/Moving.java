package io.github.crystalbound.client;

import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.RealmEffectsA;
import io.github.crystalbound.gear.RealmEffectsG;
import io.github.crystalbound.Network.Action;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.skill.Movement;
import io.github.crystalbound.gear.RealmEffectsD;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.city.life.NetProjectile;
import io.github.crystalbound.combat.Combat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

/** Mobility: dodge, double jump, slide, wall run and glide. The client moves its player itself, so the server is only told. */
public final class Moving {
	private static final int WALL_TICKS = 60;
	private static final int SLIDE_PAUSE = 12;

	private static int dodgePause;
	/** Whether the second dash of this jump is spent, and ticks a glide has gone up. */
	private static boolean dashedAgain;
	private static int lifted;
	private static int airTicks;
	/** Jumps in the air since the last ground. */
	private static int jumps;
	private static boolean jumpWasDown;
	private static boolean shiftWasDown;
	private static int sliding;
	private static Vec3 slideWay = Vec3.ZERO;
	private static int wallTicks;
	/** Side of the wall in the last run, 1 or -1. */
	private static int wall;

	private Moving() {
	}

	static void register() {
		ClientTickEvents.START_CLIENT_TICK.register(Moving::tick);
	}

	/** 1 right after a dodge, 0 when the next one is ready. */
	static float dodgePause() {
		return (float) dodgePause / Movement.DODGE_COOLDOWN;
	}

	private static void send(String move) {
		CrystalboundClient.send(Action.MOVE, move);
	}

	private static Vec3 forward(LocalPlayer player) {
		return Vec3.directionFromRotation(0, player.getYRot());
	}

	private static void tick(Minecraft client) {
		boolean dodge = false;
		while (CrystalboundClient.DODGE.consumeClick()) {
			dodge = true;
		}
		LocalPlayer player = client.player;
		if (player == null || client.isPaused()) {
			return;
		}
		DashLook.tick(player);
		dodgePause = Math.max(0, dodgePause - 1);
		Input keys = player.input.keyPresses;
		boolean jump = keys.jump() && !jumpWasDown;
		boolean shift = keys.shift() && !shiftWasDown;
		jumpWasDown = keys.jump();
		shiftWasDown = keys.shift();
		if (player.onGround()) {
			airTicks = 0;
			jumps = 0;
			dashedAgain = false;
			lifted = 0;
			wallTicks = 0;
			wall = 0;
		} else {
			airTicks++;
		}
		if (!player.isAlive() || player.isSpectator() || player.getAbilities().flying || player.isPassenger() || player.isInWater() || player.isInLava()
				|| player.isFallFlying() || player.onClimbable() || player.isSleeping()) {
			sliding = 0;
			if (dodge && player.isAlive() && !player.isSpectator()) {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.dodge.not_here"));
			}
			return;
		}
		SkillBook book = CrystalboundClient.progress().skills();
		if (dodge && !book.has(Skill.DASH)) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.dodge.learn", CrystalboundClient.MENU.getTranslatedKeyMessage()));
		} else if (dodge && !player.onGround() && !book.has(Skill.AIR_DASH)) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.dodge.air"));
		}
		boolean again = dodgePause > 0 && dodgePause <= Movement.DODGE_COOLDOWN - RealmEffectsG.AGAIN && !dashedAgain && RealmEffectsG.dashesAgain(player);
		if (dodge && (dodgePause == 0 || again) && book.has(Skill.DASH) && (player.onGround() || book.has(Skill.AIR_DASH))) {
			dashedAgain |= again;
			dodge(player, client.options);
			return;
		}
		if (slide(player, book, shift)) {
			return;
		}
		if (airTicks > 1 && wallRun(player, book, keys, jump)) {
			return;
		}
		int most = (book.has(Skill.DOUBLE_JUMP) ? 1 : 0) + (Accessories.wears(player, "cloud_sandal") ? 1 : 0);
		if (jump && airTicks > 2 && jumps < most && !player.getAbilities().mayfly) {
			jumps++;
			Vec3 speed = player.getDeltaMovement();
			player.setDeltaMovement(speed.x, RealmEffectsA.jump(player, 0.52), speed.z);
			send("double_jump");
			return;
		}
		boolean rising = lifted > 0 && lifted < RealmEffectsG.LIFT;
		if (keys.jump() && airTicks > 4 && (rising || player.getDeltaMovement().y < -0.1) && book.has(Skill.GLIDE) && !player.hasAttached(ModAttachments.GROUNDED) && !NetProjectile.isCaught(player)) {
			boolean up = lifted < RealmEffectsG.LIFT && RealmEffectsG.lifts(player);
			lifted += up ? 1 : 0;
			Vec3 speed = player.getDeltaMovement();
			Vec3 way = forward(player).scale(0.5);
			player.setDeltaMovement(speed.x + (way.x - speed.x) * 0.12, up ? 0.3 : -0.1, speed.z + (way.z - speed.z) * 0.12);
			if (airTicks % 5 == 0) {
				send("glide");
			}
		}
	}

	/** Asks the keys themselves, the input of the player is one tick behind. */
	private static void dodge(LocalPlayer player, Options keys) {
		Vec3 ahead = forward(player);
		Vec3 left = new Vec3(ahead.z, 0, -ahead.x);
		Vec3 way = ahead.scale((keys.keyUp.isDown() ? 1 : 0) - (keys.keyDown.isDown() ? 1 : 0)).add(left.scale((keys.keyLeft.isDown() ? 1 : 0) - (keys.keyRight.isDown() ? 1 : 0)));
		// Without a direction away from the enemy.
		way = way.lengthSqr() < 0.01 ? ahead.scale(-1) : way.normalize();
		player.setDeltaMovement(way.x * 0.95, player.onGround() ? 0.2 : 0.12, way.z * 0.95);
		dodgePause = Movement.DODGE_COOLDOWN;
		DashLook.start(player, way);
		// So that this side knows it, too.
		Combat.fighter(player).dodgedAt = player.tickCount;
		sliding = 0;
		send("dodge");
	}

	/** Below zero it counts the pause after a slide. */
	private static boolean slide(LocalPlayer player, SkillBook book, boolean shift) {
		if (sliding < 0) {
			sliding++;
		}
		if (sliding == 0 && shift && player.isSprinting() && player.onGround() && book.has(Skill.SLIDE)) {
			sliding = Movement.SLIDE_TICKS;
			slideWay = forward(player);
			send("slide");
		}
		if (sliding <= 0) {
			return false;
		}
		double speed = 0.28 + 0.35 * sliding / Movement.SLIDE_TICKS;
		player.setDeltaMovement(slideWay.x * speed, player.getDeltaMovement().y, slideWay.z * speed);
		if (--sliding == 0) {
			sliding = -SLIDE_PAUSE;
		}
		return true;
	}

	private static boolean wallRun(LocalPlayer player, SkillBook book, Input keys, boolean jump) {
		if (!book.has(Skill.WALL_RUN) || !keys.forward() || keys.shift() || wallTicks >= WALL_TICKS + RealmEffectsD.wallRun(player) || player.horizontalCollision && wallTicks == 0 && !beside(player, 1) && !beside(player, -1)) {
			return false;
		}
		int side = beside(player, 1) ? 1 : beside(player, -1) ? -1 : 0;
		if (side == 0 || wallTicks == 0 && !player.isSprinting()) {
			return false;
		}
		Vec3 ahead = forward(player);
		if (jump) {
			// Off the wall. The next one can be run along again.
			Vec3 away = new Vec3(-ahead.z, 0, ahead.x).scale(-side * 0.42);
			player.setDeltaMovement(ahead.x * 0.38 + away.x, 0.52, ahead.z * 0.38 + away.z);
			wallTicks = 0;
			wall = side;
			jumps = 0;
			send("wall_run");
			return true;
		}
		// Not again along the wall just left, only along another or after touching the ground.
		if (wallTicks == 0 && wall == side) {
			return false;
		}
		wallTicks++;
		double climb = wallTicks < 14 ? 0.1 : wallTicks < 40 ? 0.02 : -0.06;
		player.setDeltaMovement(ahead.x * 0.34, climb, ahead.z * 0.34);
		if (wallTicks % 5 == 1) {
			send("wall_run");
		}
		return true;
	}

	/** Whether there is a wall to the right (1) or to the left (-1). */
	private static boolean beside(LocalPlayer player, int side) {
		Vec3 ahead = forward(player);
		return !player.level().noCollision(player, player.getBoundingBox().deflate(0.05, 0.3, 0.05).move(-ahead.z * side * 0.4, 0, ahead.x * side * 0.4));
	}
}
