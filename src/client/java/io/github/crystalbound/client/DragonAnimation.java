package io.github.crystalbound.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.crystalbound.boss.DragonKind;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * One keyframe animation of a dragon, read from assets/crystalbound/boss_anims. Those files come from tools/bosses.py, and
 * the calculation is the same as "sample" in tools/boss_anims.py.
 */
record DragonAnimation(int length, boolean loop, Map<String, Tracks> parts, Track glow) {
	/** Changes of one part of the model. Rotation and position are added to the model, the scale multiplies it. Any may be null. */
	record Tracks(Track rotation, Track position, Track scale) {
	}

	/** Values at certain ticks. The easing of a key describes the way from the key before to it. */
	record Track(float[] ticks, char[] easings, float[][] values) {
		float at(float time, int axis) {
			if (time <= ticks[0]) {
				return values[0][axis];
			}
			for (int i = 1; i < ticks.length; i++) {
				if (time <= ticks[i]) {
					float from = values[i - 1][axis];
					return from + (values[i][axis] - from) * ease(easings[i], (time - ticks[i - 1]) / (ticks[i] - ticks[i - 1]));
				}
			}
			return values[values.length - 1][axis];
		}
	}

	static Map<String, DragonAnimation> read(DragonKind kind) {
		String path = "/assets/crystalbound/boss_anims/" + kind.id() + ".json";
		Map<String, DragonAnimation> animations = new HashMap<>();
		try (Reader reader = new InputStreamReader(DragonAnimation.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
			JsonParser.parseReader(reader).getAsJsonObject().entrySet()
					.forEach(entry -> animations.put(entry.getKey(), parse(entry.getValue().getAsJsonObject())));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return animations;
	}

	private static DragonAnimation parse(JsonObject json) {
		Map<String, Tracks> parts = new HashMap<>();
		json.getAsJsonObject("parts").entrySet().forEach(entry -> {
			JsonObject part = entry.getValue().getAsJsonObject();
			parts.put(entry.getKey(), new Tracks(track(part, "rot"), track(part, "pos"), track(part, "scale")));
		});
		return new DragonAnimation(json.get("length").getAsInt(), json.get("loop").getAsBoolean(), parts, track(json, "glow"));
	}

	private static Track track(JsonObject json, String name) {
		JsonArray keys = json.getAsJsonArray(name);
		if (keys == null || keys.isEmpty()) {
			return null;
		}
		int count = keys.size();
		Track track = new Track(new float[count], new char[count], new float[count][]);
		for (int i = 0; i < count; i++) {
			JsonArray key = keys.get(i).getAsJsonArray();
			String easing = key.get(1).getAsString();
			track.ticks[i] = key.get(0).getAsFloat();
			track.easings[i] = easing.isEmpty() ? ' ' : easing.charAt(0);
			track.values[i] = new float[key.size() - 2];
			for (int axis = 0; axis < track.values[i].length; axis++) {
				JsonElement value = key.get(axis + 2);
				track.values[i][axis] = value.getAsFloat();
			}
		}
		return track;
	}

	/** Loops start again at their end, everything else keeps its last pose. */
	float wrap(float time) {
		return loop ? time % length : Math.min(time, length);
	}

	float glow(float time) {
		return glow == null ? 1 : glow.at(wrap(time), 0);
	}

	static float ease(char easing, float t) {
		return switch (easing) {
			case ' ' -> t * t * (3 - 2 * t);
			case '!' -> t * t * t;
			case '^' -> 1 - (1 - t) * (1 - t) * (1 - t);
			case '~' -> t;
			case '*' -> 1 + 2.7F * (t - 1) * (t - 1) * (t - 1) + 1.7F * (t - 1) * (t - 1);
			default -> throw new IllegalArgumentException("Unknown easing " + easing);
		};
	}

	/** Name of the same part on the other side of the body: wing_r0 and wing_l0. */
	static String mirror(String part) {
		return part.matches(".*_r(\\d.*|_.*|)") ? part.replaceFirst("_r(?=\\d|_|$)", "_l") : part.replaceFirst("_l(?=\\d|_|$)", "_r");
	}
}
