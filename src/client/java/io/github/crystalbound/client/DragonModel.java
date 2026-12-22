package io.github.crystalbound.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.crystalbound.boss.DragonKind;
import io.github.crystalbound.boss.DragonMove;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Model of a dragon boss: walks, breathes and looks around by itself, and plays the animation of its current move. */
final class DragonModel extends EntityModel<DragonRenderState> {
	/** So many ticks blend from one move into the next. */
	static final float BLEND = 5;
	/** Radians per walked distance. Such long legs take slow steps. */
	private static final float STEP = 0.2F;
	private static final float STRIDE = 0.45F;
	private static final float HIP = 18;

	private final Map<String, ModelPart> parts = new HashMap<>();
	private final List<Joint> joints = new ArrayList<>();
	private final Map<String, DragonAnimation> animations;

	private record Joint(ModelPart part, String name, String kind, float phase, float amount) {
	}

	DragonModel(ModelPart root, JsonObject json, DragonKind kind) {
		super(root);
		animations = DragonAnimation.read(kind);
		for (JsonElement element : json.getAsJsonArray("parts")) {
			JsonObject part = element.getAsJsonObject();
			String name = part.get("name").getAsString();
			ModelPart model = (part.has("parent") ? parts.get(part.get("parent").getAsString()) : root).getChild(name);
			parts.put(name, model);
			if (part.has("anim")) {
				JsonObject anim = part.getAsJsonObject("anim");
				joints.add(new Joint(model, name, anim.get("kind").getAsString(), anim.get("phase").getAsFloat(), anim.get("amount").getAsFloat()));
			}
		}
	}

	ModelPart part(String name) {
		return parts.get(name);
	}

	@Override
	public void setupAnim(DragonRenderState state) {
		super.setupAnim(state);
		float blend = blend(state);
		// The keyframes are made for a dragon that otherwise stands still, or beams and blows would miss their aim.
		float idle = Mth.lerp(blend, animation(state.previousMove) == null ? 1 : 0, animation(state.move) == null ? 1 : 0);
		float walk = Math.min(1, state.walkAnimationSpeed) * idle;
		float stride = STRIDE * walk;
		root.y += HIP * (1 - Mth.cos(stride * Mth.cos(state.walkAnimationPos * STEP)));
		joints.forEach(joint -> move(joint, state, idle, walk));

		DragonAnimation next = animation(state.move);
		DragonAnimation previous = blend < 1 ? animation(state.previousMove) : null;
		if (previous != null) {
			previous.parts().keySet().forEach(name -> pose(name(name, state.previousMirrored), state, blend));
		}
		if (next != null) {
			for (String name : next.parts().keySet()) {
				String part = name(name, state.mirrored);
				if (previous == null || !previous.parts().containsKey(name(part, state.previousMirrored))) {
					pose(part, state, blend);
				}
			}
		}
	}

	private static float blend(DragonRenderState state) {
		float t = Mth.clamp(state.moveTime / BLEND, 0, 1);
		return t * t * (3 - 2 * t);
	}

	private DragonAnimation animation(DragonMove move) {
		return animations.get(move.id());
	}

	/** How strongly the dragon shines, 1 is normal. */
	float glow(DragonRenderState state) {
		float glow = Mth.lerp(blend(state), glow(state.previousMove, state.previousMoveTime), glow(state.move, state.moveTime));
		return state.enraged ? glow * (1.45F + Mth.sin(state.ageInTicks * 0.35F) * 0.25F) : glow;
	}

	private float glow(DragonMove move, float time) {
		DragonAnimation animation = animation(move);
		return animation == null ? 1 : animation.glow(time);
	}

	private static String name(String part, boolean mirrored) {
		return mirrored ? DragonAnimation.mirror(part) : part;
	}

	private void pose(String name, DragonRenderState state, float blend) {
		ModelPart part = parts.get(name);
		DragonAnimation.Tracks next = tracks(name, state.move, state.mirrored);
		DragonAnimation.Tracks previous = blend < 1 ? tracks(name, state.previousMove, state.previousMirrored) : null;
		float[] rotation = new float[3];
		float[] position = new float[3];
		float[] scale = new float[3];
		for (int axis = 0; axis < 3; axis++) {
			boolean flipTurn = axis > 0;
			boolean flipMove = axis == 0;
			float newRotation = value(next == null ? null : next.rotation(), state.move, state.moveTime, axis, state.mirrored && flipTurn, 0);
			float oldRotation = value(previous == null ? null : previous.rotation(), state.previousMove, state.previousMoveTime, axis,
					state.previousMirrored && flipTurn, 0);
			// The short way round: some moves end after a whole turn.
			rotation[axis] = blend < 1 ? oldRotation + wrap(newRotation - oldRotation) * blend : newRotation;
			position[axis] = Mth.lerp(blend,
					value(previous == null ? null : previous.position(), state.previousMove, state.previousMoveTime, axis, state.previousMirrored && flipMove, 0),
					value(next == null ? null : next.position(), state.move, state.moveTime, axis, state.mirrored && flipMove, 0));
			scale[axis] = Mth.lerp(blend,
					value(previous == null ? null : previous.scale(), state.previousMove, state.previousMoveTime, axis, false, 1),
					value(next == null ? null : next.scale(), state.move, state.moveTime, axis, false, 1));
		}
		part.xRot += rotation[0];
		part.yRot += rotation[1];
		part.zRot += rotation[2];
		part.x += position[0];
		part.y += position[1];
		part.z += position[2];
		part.xScale *= scale[0];
		part.yScale *= scale[1];
		part.zScale *= scale[2];
	}

	private DragonAnimation.Tracks tracks(String part, DragonMove move, boolean mirrored) {
		DragonAnimation animation = animation(move);
		return animation == null ? null : animation.parts().get(name(part, mirrored));
	}

	private float value(DragonAnimation.Track track, DragonMove move, float time, int axis, boolean negate, float normal) {
		if (track == null) {
			return normal;
		}
		float value = track.at(animation(move).wrap(time), axis);
		return negate ? -value : value;
	}

	private static float wrap(float angle) {
		return angle - Mth.TWO_PI * Math.round(angle / Mth.TWO_PI);
	}

	private void move(Joint joint, DragonRenderState state, float idle, float walk) {
		ModelPart part = joint.part;
		float time = state.ageInTicks;
		float step = state.walkAnimationPos * STEP;
		float phase = joint.phase;
		float amount = joint.amount;
		switch (joint.kind) {
			case "leg" -> {
				part.xRot += Mth.cos(step + phase) * STRIDE * walk;
				// The knee bends while the leg swings forward.
				parts.get(joint.name + "_shin").xRot += Math.max(0, Mth.sin(step + phase)) * 0.55F * walk;
			}
			case "arm" -> part.xRot += (Mth.cos(step + phase) * 0.6F * walk + Mth.sin(time * 0.05F) * 0.1F * idle) * amount;
			case "look" -> {
				part.yRot += state.yRot * Mth.DEG_TO_RAD * 0.4F * idle;
				part.xRot += state.xRot * Mth.DEG_TO_RAD * 0.6F * idle;
			}
			case "wave" -> {
				part.yRot += Mth.sin(time * 0.06F + step - phase) * (0.16F + 0.14F * walk) * amount * idle;
				if (joint.name.startsWith("neck")) {
					part.yRot += state.yRot * Mth.DEG_TO_RAD * 0.15F * idle;
					part.xRot += (state.xRot * Mth.DEG_TO_RAD * 0.1F + Mth.sin(time * 0.05F - phase) * 0.03F) * idle;
				}
			}
			case "flap" -> part.zRot += Mth.cos(phase) * Mth.sin(time * 0.05F) * 0.3F * amount * idle;
			case "nod" -> part.xRot += Mth.sin(time * 0.05F + phase) * 0.06F * amount * idle;
			case "twitch" -> part.zRot += Mth.sin(time * 0.09F + phase) * 0.07F * amount;
			// Never slowed down: the angle grows with time, so a change of speed would make it jump.
			case "spin" -> part.zRot += time * 0.12F * amount;
			default -> throw new IllegalStateException("Unknown animation " + joint.kind);
		}
	}
}
