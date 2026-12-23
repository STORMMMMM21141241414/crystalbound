package io.github.crystalbound.story.temple;

import io.github.crystalbound.story.StoryBoss;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Simple figures of the bosses for statues. They are only used for a boss that has no model yet. */
final class StatueFigure {
	private static final String ROBE = "-3 0 -2.5 3 4 2.5;-2.5 4 -2 2.5 11 2;-3.5 11 -1.5 3.5 14 1.5;-1.5 14 -1.5 1.5 17.5 1.5;";

	/** A box around its middle. */
	record Part(Matrix4f matrix, Vector3f half) {
	}

	private StatueFigure() {
	}

	/** Each part: two corners and an angle in degrees. It looks to -z and is about 20 high. With an m in front it is on both sides. */
	private static String text(StoryBoss boss) {
		return switch (boss) {
			case MORROWICK -> ROBE + "-2.4 14 -2.4 2.4 19 2.4;-1 19 -1 1 20 1;-7 6 -3 -4.5 10 -0.5;-6 10 -2 -3 11.5 -1";
			case CALLIGRAVE -> ROBE + "-2 17.5 -2 2 18.4 2;m 1.2 18 -2 2 20 -1.2;-0.4 18 -2 0.4 20 -1.2;m 3.5 13 1.5 6 17 2.2 -25;m 4 8 1.5 6.5 12 2.2 15;-6 2 -3 -5.2 18 -2.2 8;m 3.2 8 -3 4.6 13 -1 10";
			case CERVANE -> "m 1 0 -4 2.2 7 -2.8;m 1 0 3 2.2 7 4.2;-2.4 6.5 -4.5 2.4 11 5;-1.3 10 -6 1.3 15 -3.5;-1.2 13.5 -8 1.2 16 -4.5;m 1 15.5 -5.5 1.9 20 -4.6 -35;m 2.5 17 -5.5 6 17.9 -4.6 35;m 4.4 17 -5.5 5.3 20 -4.6 10";
			case MOURNHILD -> ROBE + "-2.2 14 -1.8 2.2 18.5 2.2;-4.5 0 2.5 4.5 18 4;-3 18 2.5 3 20 4;4.5 1 -3 5.4 16 -2.1;3.6 0 -3.2 6.3 4 -2;-6 7 -3 -4.4 9.6 -1.4;-5.5 10 -2.5 -3 11.5 -1";
			case TZAKURU -> "-4 0 -3 4 4 3;-3.5 4 -2.5 3.5 10 2.5;-4.5 10 -3.5 4.5 16 3;-6 16 -2 6 18 1;m 2 18 -1 5.5 20 0;-1 18 -1 1 20 0;m 4.5 9 -1 9 10.2 0.5;m 6.5 5.5 -2 9.5 6.5 1.5;m 7.6 6.5 -0.5 8.5 9 0.4";
			case HOROLITH -> "-2.5 0 -2 2.5 9 2;-3 9 -2 3 12 2;-4 10 2 4 20 3.2;-5.5 11.5 2 5.5 18.5 3.2;-0.5 15 1 0.5 19 2;0 14.5 1 4 15.5 2;-1.5 12 -1.5 1.5 15 1;m 3 5 -1.5 4.5 11 0 12";
			case SKAELOR -> ROBE + "m 3 12 1 9 14 2 30;m 3 10 1 8 11.8 2 8;m 3 7.5 1 7 9.2 2 -18;-3 19 1 3 20 2;m 2.2 15 1 3.2 20 2";
			case VIPRESSA -> "-5.5 0 -5 5.5 2.5 5;-4.5 2.5 -4 4.5 5 4;-3 5 -2.5 3 7 2.5;-1.6 7 -1.2 1.6 14 1.2;-3.6 14 0.3 3.6 19.5 1.4;-1.4 15 -2 1.4 18.5 0.8;m 1.6 11 -1 5 12.3 0.3 15;m 4.2 11.5 -1 5.4 16 0.2;4.5 2 3 5.5 9 4 -10";
			case ROSMARROW -> "m 0.4 0 -1.3 2.6 7 1.3;-3 7 -1.8 3 13.5 1.8;m 2.8 11.5 -2.2 5.6 14.5 2.2;-1.6 13.5 -1.6 1.6 17 1.6;-0.6 17 -1 0.6 20 3;m 3.4 7 -2.5 5 12 -0.5;-0.7 0 -4 0.7 11 -3;-2.6 9 -4 2.6 10 -3;-0.5 10 -4 0.5 13.5 -3;-3.4 1 1.8 3.4 13 2.8";
			case LETHEWYN -> "-3.5 0 -3 3.5 1.5 3;-1.6 1.5 -1.5 1.6 12 1.5;-3 12 -3 3 18 3;-2 18 -2 2 20 2;m 2.2 3 -3 3.2 12 -2;m 3 0 1 4 13 2 6;-0.6 2 -3.4 0.6 12 -2.4;m 3.2 8 -3 6 9.2 -1.6 -20";
			case VHOOR -> "-2.2 0 -2 2.2 3 2;-1.4 3 -1.2 1.4 15 1.2;-1.7 15 -1.6 1.7 20 1.6;m 1.4 12.5 -0.7 6 13.8 0.7 -12;m 5.2 4 -0.8 6.6 13 0.8;m 4.8 1.5 -1.4 7.2 4.5 1;m 1.7 16 0 4.5 17 1 20";
			case ORREVANE -> "-2.5 0 -2.5 2.5 1.5 2.5;-1.2 1.5 -1.2 1.2 7 1.2;-3 7 -3 3 13 3;-1 13 -1 1 20 1;m 3 9.2 -1 8 10.8 1;m 2.2 13 -0.8 7 14.6 0.8 42;m 2.2 5.4 -0.8 7 7 0.8 -42;-1 9 -5.5 1 11 -3";
		};
	}

	static List<Part> of(StoryBoss boss) {
		List<Part> parts = new ArrayList<>();
		for (String line : text(boss).split(";")) {
			boolean both = line.startsWith("m ");
			String[] words = (both ? line.substring(2) : line).split(" ");
			float[] n = new float[7];
			for (int i = 0; i < words.length; i++) {
				n[i] = Float.parseFloat(words[i]);
			}
			for (int side = 1; side >= (both ? -1 : 1); side -= 2) {
				Matrix4f matrix = new Matrix4f().translate((n[0] + n[3]) / 2 * side, (n[1] + n[4]) / 2, (n[2] + n[5]) / 2).rotateZ((float) Math.toRadians(n[6]) * side);
				parts.add(new Part(matrix, new Vector3f(n[3] - n[0], n[4] - n[1], n[5] - n[2]).mul(0.5F)));
			}
		}
		return parts;
	}
}
