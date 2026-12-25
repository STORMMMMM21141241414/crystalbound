package io.github.crystalbound.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.crystalbound.boss.BossAnimation;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.HeraldFight;
import io.github.crystalbound.boss.PyrrhexFight;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Model of a boss: walks, breathes and looks around by itself, and plays the animation of its current move. */
final class BossModel extends EntityModel<BossRenderState> {
	/** So many ticks blend from one move into the next. */
	static final float BLEND = 5;
	/** Radians per walked distance. Such long legs take slow steps. */
	private static final float STEP = 0.2F;
	private static final float STRIDE = 0.45F;
	/** From the hip to the ground on long legs. */
	private static final float HIP = 18;

	private final Map<String, ModelPart> parts = new HashMap<>();
	private final List<Joint> joints = new ArrayList<>();
	/** Only there until the boss is enraged. */
	private final List<ModelPart> calmParts = new ArrayList<>();
	/** Only there once it is enraged. */
	/** What it only has in one of its forms. */
	private final Map<ModelPart, Integer> formParts = new HashMap<>();
	private final List<ModelPart> rageParts = new ArrayList<>();
	/** Those in the halo of the Saint. */
	private final List<ModelPart> stones = new ArrayList<>();
	/** Lamps of Horolith, one for each attack that comes again. */
	private final List<ModelPart> counts = new ArrayList<>();
	/** Of the five masks: the right half, the left half and the one on the ring. */
	private final ModelPart[][] masks;
	/** Only for Herald of the Cosmos. */
	private final Unveiled herald;
	/** Pyrrhex holds what he has forged, and his chains break one after the other. */
	private final boolean smith;
	private final Map<String, BossAnimation> animations;
	private final float hip;

	private record Joint(ModelPart part, String name, String kind, float phase, float amount) {
	}

	BossModel(ModelPart root, JsonObject json, BossKind kind) {
		super(root);
		animations = BossAnimation.read(kind);
		hip = switch (kind) {
			case NIHILEX, CALLIGRAVE, MOURNHILD, TZAKURU, SKAELOR, HOROLITH, VIPRESSA, ROSMARROW, LETHEWYN, VHOOR, ORREVANE, VATMOTHER, ACHROMA, NADIRRA -> 0;
			case PRISMARA -> 4;
			case GULGRATH, MYCELIA, KARKATHEL -> 5;
			case VESPERGONG, CINDRAK -> 8;
			case OSSURON, HRIMGARD -> 22;
			case SOLARETH, NOCTYRR -> HIP;
			case MORTHANE -> 24;
			case PYRRHEX -> 20;
			case MORROWICK -> 12;
			case CERVANE -> 24;
			case SAINT, HERALD -> 10;
		};
		for (JsonElement element : json.getAsJsonArray("parts")) {
			JsonObject part = element.getAsJsonObject();
			String name = part.get("name").getAsString();
			ModelPart model = (part.has("parent") ? parts.get(part.get("parent").getAsString()) : root).getChild(name);
			parts.put(name, model);
			if (name.startsWith("calm_")) {
				calmParts.add(model);
			}
			if (kind == BossKind.SAINT && name.startsWith("stone")) {
				stones.add(model);
			}
			if (kind == BossKind.HOROLITH && name.startsWith("count")) {
				counts.add(model);
			}
			if (name.matches("form\\d_.*")) {
				formParts.put(model, name.charAt(4) - '0');
			}
			if (name.startsWith("rage_")) {
				rageParts.add(model);
			}
			if (part.has("anim")) {
				JsonObject anim = part.getAsJsonObject("anim");
				joints.add(new Joint(model, name, anim.get("kind").getAsString(), anim.get("phase").getAsFloat(), anim.get("amount").getAsFloat()));
			}
		}
		herald = kind == BossKind.HERALD ? new Unveiled(parts) : null;
		smith = kind == BossKind.PYRRHEX;
		masks = kind == BossKind.TZAKURU ? IntStream.range(0, 5).mapToObj(n -> mask(parts, n)).toArray(ModelPart[][]::new) : new ModelPart[0][];
	}

	/** Both of his bodies are in one model: the robe of the first two phases, and what is below it. Of a broken wing only a stump is left. */
	private record Unveiled(Map<String, ModelPart> parts) {
		private static final String[] PAIRS = {"u", "m", "d"};

		void show(int form) {
			boolean bare = (form & HeraldFight.BARE) != 0;
			parts.get("body").visible = !bare;
			parts.get("bare").visible = bare;
			for (int pair = 0; pair < PAIRS.length; pair++) {
				boolean broken = (form >> 2 + pair & 1) == 1;
				for (String side : new String[] {"_r", "_l"}) {
					parts.get("wing_" + PAIRS[pair] + side).visible = !broken;
					parts.get("stump_" + PAIRS[pair] + side).visible = broken;
				}
			}
		}
	}

	private static ModelPart[] mask(Map<String, ModelPart> parts, int n) {
		return new ModelPart[] {parts.get("worn" + n + "a"), parts.get("worn" + n + "b"), parts.get("hung" + n)};
	}

	ModelPart part(String name) {
		return parts.get(name);
	}

	@Override
	public void setupAnim(BossRenderState state) {
		super.setupAnim(state);
		// Its crust or its house comes off with the roar.
		boolean calm = !state.enraged || state.move.ordinal() == BossMove.ROAR && state.moveTime < 26;
		calmParts.forEach(part -> part.visible = calm);
		rageParts.forEach(part -> part.visible = !calm);
		formParts.forEach((part, form) -> part.visible = state.form == form);
		int right = (state.form & 7) - 1;
		int left = (state.form >> 3) - 1;
		for (int n = 0; n < masks.length; n++) {
			masks[n][0].visible = n == right;
			masks[n][1].visible = n == left;
			masks[n][2].visible = n != right && n != left;
		}
		for (int i = 0; i < counts.size(); i++) {
			counts.get(i).visible = i < state.form;
		}
		for (int i = 0; i < stones.size(); i++) {
			// They go out one after another as he loses his health.
			stones.get(i).visible = i < Math.ceil(state.health * stones.size());
		}
		if (herald != null) {
			herald.show(state.form);
		}
		if (smith) {
			parts.get("hammer").visible = (state.form & PyrrhexFight.HAMMER) != 0;
			parts.get("whip").visible = (state.form & PyrrhexFight.WHIP) != 0;
			parts.get("bow").visible = (state.form & PyrrhexFight.BOW) != 0;
			for (int i = 0; i < 4; i++) {
				parts.get("chain" + i).visible = i >= state.form >> PyrrhexFight.CHAINS;
			}
		}
		float blend = blend(state);
		// The keyframes are made for a boss that otherwise stands still, or beams and blows would miss their aim.
		float idle = Mth.lerp(blend, animation(state.previousMove) == null ? 1 : 0, animation(state.move) == null ? 1 : 0);
		float walk = Math.min(1, state.walkAnimationSpeed) * idle;
		float stride = STRIDE * walk;
		root.y += hip * (1 - Mth.cos(stride * Mth.cos(state.walkAnimationPos * STEP)));
		joints.forEach(joint -> move(joint, state, idle, walk));

		BossAnimation next = animation(state.move);
		BossAnimation previous = blend < 1 ? animation(state.previousMove) : null;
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

	private static float blend(BossRenderState state) {
		float t = Mth.clamp(state.moveTime / BLEND, 0, 1);
		return t * t * (3 - 2 * t);
	}

	private BossAnimation animation(BossMove move) {
		return animations.get(move.id());
	}

	/** How strongly the boss shines, 1 is normal. */
	float glow(BossRenderState state) {
		float glow = Mth.lerp(blend(state), glow(state.previousMove, state.previousMoveTime), glow(state.move, state.moveTime));
		return state.enraged ? glow * (1.45F + Mth.sin(state.ageInTicks * 0.35F) * 0.25F) : glow;
	}

	private float glow(BossMove move, float time) {
		BossAnimation animation = animation(move);
		return animation == null ? 1 : animation.glow(time);
	}

	private static String name(String part, boolean mirrored) {
		return mirrored ? BossAnimation.mirror(part) : part;
	}

	private void pose(String name, BossRenderState state, float blend) {
		ModelPart part = parts.get(name);
		BossAnimation.Tracks next = tracks(name, state.move, state.mirrored);
		BossAnimation.Tracks previous = blend < 1 ? tracks(name, state.previousMove, state.previousMirrored) : null;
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

	private BossAnimation.Tracks tracks(String part, BossMove move, boolean mirrored) {
		BossAnimation animation = animation(move);
		return animation == null ? null : animation.parts().get(name(part, mirrored));
	}

	private float value(BossAnimation.Track track, BossMove move, float time, int axis, boolean negate, float normal) {
		if (track == null) {
			return normal;
		}
		float value = track.at(animation(move).wrap(time), axis);
		return negate ? -value : value;
	}

	private static float wrap(float angle) {
		return angle - Mth.TWO_PI * Math.round(angle / Mth.TWO_PI);
	}

	private void move(Joint joint, BossRenderState state, float idle, float walk) {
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
			// Hangs down and swings after every step.
			case "dangle" -> {
				part.xRot += (Mth.sin(time * 0.11F + phase) * 0.1F + Mth.sin(step * 2 + phase) * 0.22F * walk) * amount;
				part.zRot += Mth.sin(time * 0.083F + phase * 1.7F) * 0.12F * amount;
			}
			// Swells with every breath.
			case "pulse" -> {
				float swell = 1 + (0.09F + 0.09F * Mth.sin(time * 0.1F + phase)) * amount * idle;
				part.xScale *= swell;
				part.yScale *= 1 + (swell - 1) * 2.2F;
				part.zScale *= swell;
			}
			case "nod" -> part.xRot += Mth.sin(time * 0.05F + phase) * 0.06F * amount * idle;
			case "twitch" -> part.zRot += Mth.sin(time * 0.09F + phase) * 0.07F * amount;
			// Never slowed down: the angle grows with time, so a change of speed would make it jump.
			case "spin" -> part.zRot += time * 0.12F * amount;
			case "spin_y" -> part.yRot += time * 0.08F * amount;
			default -> throw new IllegalStateException("Unknown animation " + joint.kind);
		}
	}
}
