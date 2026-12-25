package io.github.crystalbound.boss;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Hitboxes on the limbs of a boss. Both sides work out the pose from the same model and the same animations that are drawn, so a hit lands
 * where the limb is seen. Only walking and breathing are left out.
 */
public final class BossBody {
	/** Ticks that blend from one move into the next, as in BossModel. */
	private static final float BLEND = 5;
	private static final int FLOOR = 24;

	/** One part of the model. {@code parent} is an earlier number or -1. */
	private record Bone(String name, int parent, float[] pivot, float[] rotation, float scale, List<float[]> boxes) {
	}

	private record Skeleton(List<Bone> bones, Map<String, BossAnimation> animations) {
	}

	private static final Map<BossKind, Skeleton> ALL = new EnumMap<>(BossKind.class);

	private final Boss boss;
	private final Skeleton skeleton;
	private final List<BossPart> parts = new ArrayList<>();
	private final int[] bones;

	BossBody(Boss boss, List<String> limbs) {
		this.boss = boss;
		skeleton = skeleton(boss.bossKind());
		bones = new int[limbs.size()];
		for (int i = 0; i < bones.length; i++) {
			String name = limbs.get(i);
			bones[i] = skeleton.bones.stream().map(Bone::name).toList().indexOf(name);
			if (bones[i] < 0 || skeleton.bones.get(bones[i]).boxes.isEmpty()) {
				throw new IllegalArgumentException(boss.bossKind() + " has no part with boxes called " + name);
			}
			parts.add(new BossPart(boss, name));
		}
		number(boss.getId());
	}

	private static synchronized Skeleton skeleton(BossKind kind) {
		return ALL.computeIfAbsent(kind, k -> {
			try (Reader reader = new InputStreamReader(BossBody.class.getResourceAsStream("/assets/crystalbound/pal_models/" + k.id() + ".json"), StandardCharsets.UTF_8)) {
				List<Bone> bones = new ArrayList<>();
				Map<String, Integer> numbers = new HashMap<>();
				for (JsonElement element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("parts")) {
					JsonObject part = element.getAsJsonObject();
					String name = part.get("name").getAsString();
					List<float[]> boxes = new ArrayList<>();
					if (part.has("boxes")) {
						for (JsonElement box : part.getAsJsonArray("boxes")) {
							float[] from = numbers(box.getAsJsonObject().getAsJsonArray("from"));
							float[] size = numbers(box.getAsJsonObject().getAsJsonArray("size"));
							boxes.add(new float[] {from[0], from[1], from[2], from[0] + size[0], from[1] + size[1], from[2] + size[2]});
						}
					}
					numbers.put(name, bones.size());
					bones.add(new Bone(name, part.has("parent") ? numbers.get(part.get("parent").getAsString()) : -1, numbers(part.getAsJsonArray("pivot")),
							part.has("rotation") ? numbers(part.getAsJsonArray("rotation")) : new float[3], part.has("scale") ? part.get("scale").getAsFloat() : 1, boxes));
				}
				return new Skeleton(bones, BossAnimation.read(k));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
	}

	private static float[] numbers(JsonArray array) {
		float[] numbers = new float[array.size()];
		for (int i = 0; i < numbers.length; i++) {
			numbers[i] = array.get(i).getAsFloat();
		}
		return numbers;
	}

	/** The limbs that can be hit. */
	public List<BossPart> parts() {
		return parts;
	}

	/** Both sides count on from the number of the boss, so that a click finds its limb on the server. */
	void number(int id) {
		for (int i = 0; i < parts.size(); i++) {
			parts.get(i).setId(id + i + 1);
		}
	}

	/** Puts the hitboxes to where the limbs are now. */
	void follow() {
		((BossPart.Holder) boss.level()).crystalbound$bosses().add(boss);
		Matrix4f[] pose = pose();
		for (int i = 0; i < bones.length; i++) {
			parts.get(i).moveTo(bounds(pose[bones[i]], skeleton.bones.get(bones[i]).boxes));
		}
	}

	/** Where a point of a part is right now, in the world. The point is in pixels of the model. */
	public Vec3 locate(String part, float x, float y, float z) {
		int bone = skeleton.bones.stream().map(Bone::name).toList().indexOf(part);
		return world(pose()[bone].transformPosition(new Vector3f(x, y, z)));
	}

	private Matrix4f[] pose() {
		Matrix4f[] pose = new Matrix4f[skeleton.bones.size()];
		float blend = Mth.clamp(boss.moveTime(0) / BLEND, 0, 1);
		blend = blend * blend * (3 - 2 * blend);
		BossAnimation now = skeleton.animations.get(boss.move().id());
		BossAnimation before = blend < 1 ? skeleton.animations.get(boss.previousMove().id()) : null;
		for (int i = 0; i < pose.length; i++) {
			Bone bone = skeleton.bones.get(i);
			float[] position = bone.pivot.clone();
			float[] rotation = bone.rotation.clone();
			float[] scale = {bone.scale, bone.scale, bone.scale};
			BossAnimation.Tracks next = tracks(now, bone.name, boss.mirrored());
			BossAnimation.Tracks last = tracks(before, bone.name, boss.previousMirrored());
			if (next != null || last != null) {
				float time = now == null ? 0 : now.wrap(boss.moveTime(0));
				float old = before == null ? 0 : before.wrap(boss.previousMoveTime(0));
				for (int axis = 0; axis < 3; axis++) {
					float turned = value(next == null ? null : next.rotation(), time, axis, boss.mirrored() && axis > 0, 0);
					float turnedBefore = value(last == null ? null : last.rotation(), old, axis, boss.previousMirrored() && axis > 0, 0);
					float way = turned - turnedBefore;
					rotation[axis] += blend < 1 ? turnedBefore + (way - Mth.TWO_PI * Math.round(way / Mth.TWO_PI)) * blend : turned;
					position[axis] += Mth.lerp(blend, value(last == null ? null : last.position(), old, axis, boss.previousMirrored() && axis == 0, 0),
							value(next == null ? null : next.position(), time, axis, boss.mirrored() && axis == 0, 0));
					scale[axis] *= Mth.lerp(blend, value(last == null ? null : last.scale(), old, axis, false, 1), value(next == null ? null : next.scale(), time, axis, false, 1));
				}
			}
			pose[i] = (bone.parent < 0 ? new Matrix4f() : new Matrix4f(pose[bone.parent])).translate(position[0], position[1], position[2])
					.rotateZYX(rotation[2], rotation[1], rotation[0]).scale(scale[0], scale[1], scale[2]);
		}
		return pose;
	}

	private static BossAnimation.Tracks tracks(BossAnimation animation, String part, boolean mirrored) {
		return animation == null ? null : animation.parts().get(mirrored ? BossAnimation.mirror(part) : part);
	}

	private static float value(BossAnimation.Track track, float time, int axis, boolean negate, float normal) {
		if (track == null) {
			return normal;
		}
		float value = track.at(time, axis);
		return negate ? -value : value;
	}

	/** Pixels of the model to blocks. The model looks along -z, and its right side is at -x. */
	private Vec3 world(Vector3f point) {
		double size = boss.bossKind().scale / 16;
		Vec3 forward = Vec3.directionFromRotation(0, boss.getYRot());
		return boss.position().add(forward.scale(-point.z * size)).add(-forward.z * -point.x * size, (FLOOR - point.y) * size, forward.x * -point.x * size);
	}

	private AABB bounds(Matrix4f pose, List<float[]> boxes) {
		double[] low = {1e9, 1e9, 1e9};
		double[] high = {-1e9, -1e9, -1e9};
		for (float[] box : boxes) {
			for (int corner = 0; corner < 8; corner++) {
				Vec3 at = world(pose.transformPosition(new Vector3f(box[(corner & 1) * 3], box[1 + (corner >> 1 & 1) * 3], box[2 + (corner >> 2) * 3])));
				double[] point = {at.x, at.y, at.z};
				for (int axis = 0; axis < 3; axis++) {
					low[axis] = Math.min(low[axis], point[axis]);
					high[axis] = Math.max(high[axis], point[axis]);
				}
			}
		}
		return new AABB(low[0], low[1], low[2], high[0], high[1], high[2]);
	}
}
