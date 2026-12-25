package io.github.crystalbound.story.temple;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.crystalbound.story.StoryBoss;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Turns the model of a boss into a statue of blocks, which stands on the height 0. */
public final class TempleStatue {
	/** In blocks. */
	private static final float HEIGHT = 21;
	private static final int FLOOR = 24;
	/** Points that are tried along each edge of a block. */
	private static final int FINE = 4;
	/** Shows only while the boss is enraged. */
	private static final String HIDDEN = "rage_";

	/** One box of the model. The matrix leads from the box to the blocks. */
	private record Box(Matrix4f matrix, Vector3f from, Vector3f to, boolean glows) {
	}

	private TempleStatue() {
	}

	/** Places of the statue, true where it shines. It looks north. Empty if the boss has no model yet. */
	static Map<BlockPos, Boolean> build(StoryBoss boss, List<String> glow) {
		return blocks(model(boss, glow, new Matrix4f()), HEIGHT, Float.MAX_VALUE);
	}

	/**
	 * A statue without any light in it, from {@link StatueFigure a simple figure} as long as the boss has no model.
	 *
	 * @param wide how far it may reach from its middle
	 * @param dx   where it looks
	 */
	public static Set<BlockPos> stone(StoryBoss boss, float height, float wide, double dx, double dz) {
		Matrix4f turn = new Matrix4f().rotateY((float) Math.atan2(-dx, -dz));
		List<Box> boxes = model(boss, List.of(), turn);
		if (boxes.isEmpty()) {
			for (StatueFigure.Part part : StatueFigure.of(boss)) {
				boxes.add(new Box(new Matrix4f(turn).mul(part.matrix()), new Vector3f(part.half()).negate(), part.half(), false));
			}
		}
		return blocks(boxes, height, wide).keySet();
	}

	private static List<Box> model(StoryBoss boss, List<String> glow, Matrix4f turn) {
		List<Box> boxes = new ArrayList<>();
		try (InputStream stream = TempleStatue.class.getResourceAsStream("/assets/crystalbound/pal_models/" + boss.id() + ".json")) {
			if (stream == null) {
				return boxes;
			}
			try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
				read(JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("parts"), glow, turn, boxes);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return boxes;
	}

	private static Map<BlockPos, Boolean> blocks(List<Box> boxes, float height, float wide) {
		float top = 0;
		float side = 0;
		for (Box box : boxes) {
			for (int corner = 0; corner < 8; corner++) {
				Vector3f at = corner(box, corner);
				top = Math.max(top, at.y);
				side = Math.max(side, Math.max(Math.abs(at.x), Math.abs(at.z)));
			}
		}
		float scale = Math.min(height / top, wide / side);
		Map<BlockPos, Integer> filled = new HashMap<>();
		Map<BlockPos, Integer> shining = new HashMap<>();
		for (Box box : boxes) {
			fill(box, scale, filled, shining);
		}
		Map<BlockPos, Boolean> statue = new HashMap<>();
		int enough = FINE * FINE * FINE * 2 / 5;
		filled.forEach((pos, points) -> {
			if (points >= enough) {
				statue.put(pos, shining.getOrDefault(pos, 0) * 2 >= points);
			}
		});
		return statue;
	}

	private static void read(JsonArray parts, List<String> glow, Matrix4f base, List<Box> boxes) {
		Map<String, Matrix4f> poses = new HashMap<>();
		for (JsonElement element : parts) {
			JsonObject part = element.getAsJsonObject();
			String name = part.get("name").getAsString();
			Vector3f pivot = vector(part.getAsJsonArray("pivot"));
			Vector3f turn = part.has("rotation") ? vector(part.getAsJsonArray("rotation")) : new Vector3f();
			// The model stands upside down on y = 24.
			Matrix4f pose = part.has("parent") ? new Matrix4f(poses.get(part.get("parent").getAsString())) : new Matrix4f(base).translate(0, FLOOR, 0).scale(1, -1, 1);
			pose.translate(pivot).rotateZYX(turn.z, turn.y, turn.x).scale(part.has("scale") ? part.get("scale").getAsFloat() : 1);
			poses.put(name, pose);
			if (name.startsWith(HIDDEN) || !part.has("boxes")) {
				continue;
			}
			boolean glows = glow.stream().anyMatch(name::startsWith);
			for (JsonElement box : part.getAsJsonArray("boxes")) {
				Vector3f from = vector(box.getAsJsonObject().getAsJsonArray("from"));
				boxes.add(new Box(pose, from, vector(box.getAsJsonObject().getAsJsonArray("size")).add(from), glows));
			}
		}
	}

	private static Vector3f vector(JsonArray array) {
		return new Vector3f(array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat());
	}

	private static Vector3f corner(Box box, int corner) {
		return box.matrix.transformPosition(new Vector3f((corner & 1) == 0 ? box.from.x : box.to.x, (corner & 2) == 0 ? box.from.y : box.to.y, (corner & 4) == 0 ? box.from.z : box.to.z));
	}

	/** Counts the points of each block that lie in the box. Thin boxes grow until they are nearly a block thick. */
	private static void fill(Box box, float scale, Map<BlockPos, Integer> filled, Map<BlockPos, Integer> shining) {
		float thin = 0.45F / scale;
		Vector3f middle = new Vector3f(box.from).add(box.to).mul(0.5F);
		Vector3f half = new Vector3f(box.to).sub(box.from).mul(0.5F);
		half.set(Math.max(half.x, thin), Math.max(half.y, thin), Math.max(half.z, thin));
		Box thick = new Box(box.matrix, new Vector3f(middle).sub(half), new Vector3f(middle).add(half), box.glows);
		Vector3f low = new Vector3f(Float.MAX_VALUE);
		Vector3f high = new Vector3f(-Float.MAX_VALUE);
		for (int corner = 0; corner < 8; corner++) {
			Vector3f at = corner(thick, corner).mul(scale);
			low.min(at);
			high.max(at);
		}
		Matrix4f back = new Matrix4f(box.matrix).invert();
		Vector3f point = new Vector3f();
		// The middle of the model is the middle of a block.
		for (int x = Math.round(low.x); x <= Math.round(high.x); x++) {
			for (int y = Math.max(0, (int) Math.floor(low.y)); y <= (int) Math.floor(high.y); y++) {
				for (int z = Math.round(low.z); z <= Math.round(high.z); z++) {
					int points = 0;
					for (int i = 0; i < FINE * FINE * FINE; i++) {
						point.set(x - 0.5F + (i % FINE + 0.5F) / FINE, y + (i / FINE % FINE + 0.5F) / FINE, z - 0.5F + (i / FINE / FINE + 0.5F) / FINE).div(scale);
						back.transformPosition(point);
						if (Math.abs(point.x - middle.x) <= half.x && Math.abs(point.y - middle.y) <= half.y && Math.abs(point.z - middle.z) <= half.z) {
							points++;
						}
					}
					if (points > 0) {
						BlockPos pos = new BlockPos(x, y, z);
						filled.merge(pos, points, Integer::sum);
						if (box.glows) {
							shining.merge(pos, points, Integer::sum);
						}
					}
				}
			}
		}
	}
}
