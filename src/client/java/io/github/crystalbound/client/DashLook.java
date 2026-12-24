package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How a dodge looks: the body throws itself into the way it goes and leaves purple pictures of itself behind. */
public final class DashLook {
	/** Ticks the body needs until it stands upright again, and until the last picture is gone. */
	private static final float POSE_TICKS = 9;
	private static final float GHOST_TICKS = 7;
	/** So long pictures are left behind, one every second tick. */
	private static final int GHOSTS = 5;
	private static final int PURPLE = 0xB76BFF;
	private static final float LEAN = 38;

	/** A picture of the player. How old it is, is told by the tick it was left in. */
	private record Ghost(Vec3 place, int tick) {
	}

	/** A picture as it is drawn: where from the player, and its colour. */
	public record Shade(Vec3 offset, int colour) {
	}

	/** For one frame: way of the dodge, how far the body is thrown (0 to 1) and the pictures. */
	public record Look(Vec3 way, float amount, List<Shade> shades) {
	}

	private static final RenderStateDataKey<Look> LOOK = RenderStateDataKey.create(() -> "crystalbound dash");

	private static final List<Ghost> GHOST_LIST = new ArrayList<>();
	private static @Nullable LocalPlayer dasher;
	private static Vec3 way = Vec3.ZERO;
	private static int start;

	private DashLook() {
	}

	static void start(LocalPlayer player, Vec3 direction) {
		dasher = player;
		way = direction;
		start = player.tickCount;
		GHOST_LIST.clear();
		GHOST_LIST.add(new Ghost(player.position(), start));
	}

	static void tick(LocalPlayer player) {
		int age = player.tickCount - start;
		if (dasher != player || age > POSE_TICKS + GHOST_TICKS || age < 0) {
			dasher = null;
			GHOST_LIST.clear();
			return;
		}
		if (age > 0 && age < GHOSTS && age % 2 == 0) {
			GHOST_LIST.add(new Ghost(player.position(), player.tickCount));
		}
		if (age < GHOSTS + 1) {
			DustParticleOptions dust = new DustParticleOptions(PURPLE, 0.9F);
			for (int i = ClientSettings.fewerEffects() ? 4 : 0; i < 6; i++) {
				player.level().addParticle(dust, player.getRandomX(0.5), player.getRandomY(), player.getRandomZ(0.5), 0, 0, 0);
			}
		}
	}

	private static float age(float partial) {
		return dasher == null ? 1000 : dasher.tickCount - start + partial;
	}

	/** Quickly in, slowly out. */
	private static float amount(float partial) {
		float age = age(partial);
		return age < 0 || age >= POSE_TICKS ? 0 : age < 2 ? Mth.sin(age / 2 * Mth.HALF_PI) : age < 3 ? 1 : (float) (1 - Mth.smoothstep((age - 3) / (POSE_TICKS - 3)));
	}

	// ---- the body, seen from outside ----

	public static void extract(Avatar entity, AvatarRenderState state, float partial) {
		if (entity != dasher || age(partial) > POSE_TICKS + GHOST_TICKS) {
			state.setData(LOOK, null);
			return;
		}
		Vec3 here = entity.getPosition(partial);
		List<Shade> shades = new ArrayList<>();
		for (Ghost ghost : GHOST_LIST) {
			float left = 1 - (dasher.tickCount + partial - ghost.tick) / GHOST_TICKS;
			Vec3 offset = ghost.place.subtract(here);
			// Not inside the player, that only flickers.
			if (left > 0 && offset.lengthSqr() > 0.12) {
				shades.add(new Shade(offset, ARGB.color((int) (125 * left), PURPLE)));
			}
		}
		state.setData(LOOK, new Look(way, amount(partial), shades));
	}

	public static @Nullable Look of(EntityRenderState state) {
		return state.getData(LOOK);
	}

	/** Leans the whole body into the way. Before the body is turned, so the axes are those of the world. */
	public static void lean(EntityRenderState state, PoseStack pose) {
		Look look = of(state);
		if (look != null && look.amount > 0) {
			pose.mulPose(Axis.of(new Vec3(look.way.z, 0, -look.way.x).toVector3f()).rotationDegrees(LEAN * look.amount));
			// Low above the ground.
			pose.translate(0, -0.12F * look.amount, 0);
		}
	}

	/** Arms trail behind, the legs are wide apart. */
	public static void limbs(EntityRenderState state, float bodyRot, HumanoidModel<?> model) {
		Look look = of(state);
		if (look == null || look.amount <= 0) {
			return;
		}
		float much = look.amount;
		Vec3 front = Vec3.directionFromRotation(0, bodyRot);
		float ahead = (float) front.dot(look.way);
		// 1 to the left of the body.
		float left = (float) (front.z * look.way.x - front.x * look.way.z);
		model.rightArm.xRot = Mth.lerp(much, model.rightArm.xRot, 1.15F * ahead);
		model.leftArm.xRot = Mth.lerp(much, model.leftArm.xRot, 1.15F * ahead);
		model.rightArm.zRot = Mth.lerp(much, model.rightArm.zRot, 0.25F + 0.95F * Math.max(0, left));
		model.leftArm.zRot = Mth.lerp(much, model.leftArm.zRot, -0.25F - 0.95F * Math.max(0, -left));
		model.rightLeg.xRot = Mth.lerp(much, model.rightLeg.xRot, 0.75F * ahead);
		model.leftLeg.xRot = Mth.lerp(much, model.leftLeg.xRot, -0.55F * ahead);
		model.rightLeg.zRot = Mth.lerp(much, model.rightLeg.zRot, 0.55F * Math.abs(left));
		model.leftLeg.zRot = Mth.lerp(much, model.leftLeg.zRot, -0.55F * Math.abs(left));
		// The eyes stay on the enemy.
		model.head.xRot -= 0.5F * much * ahead;
	}

	// ---- the view of the player ----

	/** Degrees the picture tilts to the side of a dodge. */
	public static float roll() {
		Minecraft client = Minecraft.getInstance();
		if (dasher == null || ClientSettings.calmCamera() || !client.options.getCameraType().isFirstPerson()) {
			return 0;
		}
		Vec3 front = Vec3.directionFromRotation(0, dasher.getYRot());
		float left = (float) (front.z * way.x - front.x * way.z);
		return 3.5F * left * amount(client.getDeltaTracker().getGameTimeDeltaPartialTick(false)) * client.options.screenEffectScale().get().floatValue();
	}

	/** The view gets wider for a moment. */
	public static float fov(float partial) {
		return dasher == null || ClientSettings.calmCamera() ? 1 : 1 + 0.09F * amount(partial) * Minecraft.getInstance().options.fovEffectScale().get().floatValue();
	}
}
