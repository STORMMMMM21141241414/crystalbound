package io.github.crystalbound.client;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Model of any species, read from assets/crystalbound/pal_models. Those files come from tools/pal_models.py. */
class PalModel extends EntityModel<PalRenderState> {
	/** Models turn around this height while swimming up or down. */
	private static final float SWIM_CENTER = 17;

	private final List<Joint> joints = new ArrayList<>();
	private final float hover;

	private record Joint(ModelPart part, String kind, float phase, float amount) {
	}

	PalModel(ModelPart root, JsonObject json) {
		super(root);
		hover = json.get("hover").getAsFloat();
		Map<String, ModelPart> parts = new HashMap<>();
		for (JsonElement element : json.getAsJsonArray("parts")) {
			JsonObject part = element.getAsJsonObject();
			String name = part.get("name").getAsString();
			ModelPart model = (part.has("parent") ? parts.get(part.get("parent").getAsString()) : root).getChild(name);
			parts.put(name, model);
			if (part.has("anim")) {
				JsonObject anim = part.getAsJsonObject("anim");
				joints.add(new Joint(model, anim.get("kind").getAsString(), anim.get("phase").getAsFloat(), anim.get("amount").getAsFloat()));
			}
		}
	}

	static JsonObject read(String species) {
		return read("pal_models", species);
	}

	static JsonObject read(String folder, String name) {
		String path = "/assets/crystalbound/" + folder + "/" + name + ".json";
		try (Reader reader = new InputStreamReader(PalModel.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	static LayerDefinition layer(JsonObject json) {
		MeshDefinition mesh = new MeshDefinition();
		Map<String, PartDefinition> parts = new HashMap<>();
		for (JsonElement element : json.getAsJsonArray("parts")) {
			JsonObject part = element.getAsJsonObject();
			CubeListBuilder cubes = CubeListBuilder.create();
			if (part.has("boxes")) {
				for (JsonElement box : part.getAsJsonArray("boxes")) {
					float[] uv = floats(box, "uv");
					float[] from = floats(box, "from");
					float[] size = floats(box, "size");
					cubes.texOffs((int) uv[0], (int) uv[1]).addBox(from[0], from[1], from[2], size[0], size[1], size[2]);
				}
			}
			float[] pivot = floats(part, "pivot");
			float[] rotation = part.has("rotation") ? floats(part, "rotation") : new float[3];
			PartDefinition parent = part.has("parent") ? parts.get(part.get("parent").getAsString()) : mesh.getRoot();
			String name = part.get("name").getAsString();
			parts.put(name, parent.addOrReplaceChild(name, cubes,
					PartPose.offsetAndRotation(pivot[0], pivot[1], pivot[2], rotation[0], rotation[1], rotation[2])
							.withScale(part.has("scale") ? part.get("scale").getAsFloat() : 1)));
		}
		float[] texture = floats(json, "texture");
		return LayerDefinition.create(mesh, (int) texture[0], (int) texture[1]);
	}

	private static float[] floats(JsonElement json, String key) {
		JsonArray array = json.getAsJsonObject().getAsJsonArray(key);
		float[] values = new float[array.size()];
		for (int i = 0; i < values.length; i++) {
			values[i] = array.get(i).getAsFloat();
		}
		return values;
	}

	@Override
	public void setupAnim(PalRenderState state) {
		super.setupAnim(state);
		float time = state.ageInTicks;
		root.y -= hover == 0 ? 0 : hover + Mth.sin(time * 0.1F) * 0.6F;
		if (state.swimming) {
			float pitch = state.xRot * Mth.DEG_TO_RAD;
			root.xRot += pitch;
			root.y += SWIM_CENTER * (1 - Mth.cos(pitch));
			root.z -= SWIM_CENTER * Mth.sin(pitch);
		}
		// Attack: pull back, then lunge forward.
		root.z += Mth.sin(state.attack * Mth.TWO_PI) * 3;
		joints.forEach(joint -> move(joint, state));
	}

	private static void move(Joint joint, PalRenderState state) {
		ModelPart part = joint.part;
		float time = state.ageInTicks;
		float step = state.walkAnimationPos * 0.6662F;
		float walk = Math.min(1, state.walkAnimationSpeed);
		float phase = joint.phase;
		float amount = joint.amount;
		float hit = Mth.sin(state.attack * Mth.PI);
		switch (joint.kind) {
			case "leg" -> part.xRot += Mth.cos(step + phase) * 1.2F * walk * amount;
			case "arm" -> part.xRot += (Mth.cos(step + phase) * 0.8F * walk - hit * 1.4F + Mth.sin(time * 0.08F) * 0.04F) * amount;
			case "scuttle" -> {
				part.yRot += Mth.cos(step * 1.6F + phase) * 0.5F * walk * amount;
				part.zRot += Mth.sin(step * 1.6F + phase) * 0.25F * walk * amount;
			}
			case "look" -> {
				part.yRot += state.yRot * Mth.DEG_TO_RAD * amount;
				part.xRot += ((state.swimming ? 0 : state.xRot * Mth.DEG_TO_RAD) + hit * 0.4F) * amount;
				part.y += Mth.sin(time * 0.1F) * 0.2F * amount;
			}
			case "sway" -> part.yRot += (Mth.sin(time * 0.12F + phase) * 0.22F + Mth.cos(step + phase) * 0.35F * walk) * amount;
			case "wave" -> part.yRot += Mth.sin(time * 0.12F + step - phase) * (0.14F + 0.25F * walk) * amount;
			case "flap" -> part.zRot += Mth.sin(time * 0.3F * amount + phase) * 0.45F;
			case "tuck" -> part.zRot += Mth.cos(phase) * (0.06F + Math.abs(Mth.sin(time * 0.7F)) * (walk + hit)) * amount;
			case "twitch" -> part.zRot += Mth.sin(time * 0.09F + phase) * 0.07F * amount;
			case "nod" -> part.xRot += (Mth.sin(time * 0.08F + phase) * 0.08F + hit * 0.3F) * amount;
			case "dangle" -> {
				part.xRot += Mth.sin(time * 0.1F + phase) * 0.18F * amount;
				part.zRot += Mth.cos(time * 0.08F + phase) * 0.12F * amount;
			}
			case "pulse" -> {
				float pulse = Mth.sin(time * 0.12F + phase) * 0.05F * amount;
				part.xScale += pulse;
				part.zScale += pulse;
				part.yScale -= pulse;
			}
			case "spin" -> part.zRot += time * 0.12F * amount + hit * 3;
			case "spin_y" -> part.yRot += time * 0.08F * amount;
			default -> throw new IllegalStateException("Unknown animation " + joint.kind);
		}
	}
}
