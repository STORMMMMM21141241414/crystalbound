package io.github.crystalbound.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.boss.DragonKind;
import io.github.crystalbound.boss.DragonMove;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DragonAnimationTest {
	private static final Set<DragonMove> SHARED = EnumSet.of(DragonMove.AWAKEN, DragonMove.ROAR, DragonMove.DEATH);
	/** Forward, up and right of the dragon in blocks. */
	private static final float[] BREATH_28 = {7.11F, 2.70F, -3.90F};
	private static final float[] LANCE_34 = {2.74F, 11.65F, 0};

	private static Set<DragonMove> moves(DragonKind kind) {
		Set<DragonMove> moves = kind == DragonKind.SOLARETH
				? EnumSet.range(DragonMove.STAGGER, DragonMove.NOVA)
				: EnumSet.range(DragonMove.CLAWS, DragonMove.OVERLOAD);
		moves.addAll(SHARED);
		return moves;
	}

	@ParameterizedTest
	@EnumSource
	void everyMoveHasAnAnimationOfItsLength(DragonKind kind) {
		Map<String, DragonAnimation> animations = DragonAnimation.read(kind);
		assertEquals(moves(kind).stream().map(DragonMove::id).collect(Collectors.toSet()), animations.keySet());
		moves(kind).forEach(move -> assertEquals(move.length(kind), animations.get(move.id()).length(), move.id()));
		Set<DragonMove> loops = EnumSet.of(DragonMove.FLY, DragonMove.DIVE, DragonMove.CHARGE);
		moves(kind).forEach(move -> assertEquals(loops.contains(move), animations.get(move.id()).loop(), move.id()));
	}

	@ParameterizedTest
	@EnumSource
	void animatedPartsExist(DragonKind kind) {
		Set<String> parts = new HashSet<>();
		PalModel.read(kind.id()).getAsJsonArray("parts").forEach(part -> parts.add(part.getAsJsonObject().get("name").getAsString()));
		DragonAnimation.read(kind).forEach((name, animation) -> animation.parts().forEach((part, tracks) -> {
			assertTrue(parts.contains(part), name + ": " + part);
			assertTrue(parts.contains(DragonAnimation.mirror(part)), name + " mirrored: " + part);
			for (DragonAnimation.Track track : Arrays.asList(tracks.rotation(), tracks.position(), tracks.scale())) {
				if (track != null) {
					assertEquals(0, track.ticks()[0], name + ": " + part);
					assertTrue(track.ticks()[track.ticks().length - 1] <= animation.length(), name + ": " + part);
				}
			}
		}));
	}

	@Test
	void easingsAreTheOnesOfThePythonTool() {
		// EASE in tools/boss_anims.py at 0.25.
		assertEquals(0.15625F, DragonAnimation.ease(' ', 0.25F), 1e-5F);
		assertEquals(0.015625F, DragonAnimation.ease('!', 0.25F), 1e-5F);
		assertEquals(0.578125F, DragonAnimation.ease('^', 0.25F), 1e-5F);
		assertEquals(0.25F, DragonAnimation.ease('~', 0.25F), 1e-5F);
		assertEquals(0.8171875F, DragonAnimation.ease('*', 0.25F), 1e-5F);
		for (char easing : " !^~*".toCharArray()) {
			assertEquals(0, DragonAnimation.ease(easing, 0), 1e-5F);
			assertEquals(1, DragonAnimation.ease(easing, 1), 1e-5F);
		}
	}

	@Test
	void mirrorsNames() {
		for (List<String> pair : List.of(List.of("wing_r0", "wing_l0"), List.of("foreleg_r_shin", "foreleg_l_shin"), List.of("arm_r", "arm_l"))) {
			assertEquals(pair.get(1), DragonAnimation.mirror(pair.get(0)));
			assertEquals(pair.get(0), DragonAnimation.mirror(pair.get(1)));
		}
		assertEquals("neck0", DragonAnimation.mirror("neck0"));
	}

	/** The numbers come from "where" in tools/boss_anims.py, the effects start there. */
	@Test
	void posesMatchThePythonTool() {
		DragonModel solareth = model(DragonKind.SOLARETH);
		DragonRenderState breath = state(DragonMove.BREATH, 28);
		assertPosition(solareth, breath, "jaw", new Vector3f(0, 0, -12), BREATH_28);
		breath.mirrored = true;
		assertPosition(solareth, breath, "jaw", new Vector3f(0, 0, -12), new float[] {BREATH_28[0], BREATH_28[1], -BREATH_28[2]});
		assertPosition(model(DragonKind.NOCTYRR), state(DragonMove.LANCE, 34), "rod", new Vector3f(0, 0, 8), LANCE_34);
	}

	@Test
	void movesBlendTheShortWay() {
		DragonModel model = model(DragonKind.SOLARETH);
		DragonRenderState state = state(DragonMove.IDLE, 2.5F);
		state.previousMove = DragonMove.TAIL_WHIP;
		state.previousMoveTime = 42;
		model.setupAnim(state);
		float yaw = model.part("body").yRot;
		assertEquals(0, Math.sin(yaw), 0.02, "the whip ends after a whole turn, idle must not turn back");
		assertEquals(1, Math.cos(yaw), 0.02);
	}

	private static DragonRenderState state(DragonMove move, float time) {
		DragonRenderState state = new DragonRenderState();
		state.move = move;
		state.moveTime = time;
		return state;
	}

	private static DragonModel model(DragonKind kind) {
		JsonObject json = PalModel.read(kind.id());
		return new DragonModel(PalModel.layer(json).bakeRoot(), json, kind);
	}

	private static void assertPosition(DragonModel model, DragonRenderState state, String name, Vector3f point, float[] expected) {
		model.setupAnim(state);
		PoseStack stack = new PoseStack();
		model.root().translateAndRotate(stack);
		assertTrue(walk(PalModel.read(name.equals("rod") ? "noctyrr" : "solareth"), model, name, stack));
		Vector3f found = stack.last().pose().transformPosition(new Vector3f(point).div(16));
		float blocks = DragonKind.SCALE;
		// ModelPart works in blocks, 16 pixels each.
		assertArrayEquals(expected, new float[] {-found.z * blocks, (1.5F - found.y) * blocks, -found.x * blocks}, 0.03F);
	}

	private static boolean walk(JsonObject json, DragonModel model, String name, PoseStack stack) {
		for (var element : json.getAsJsonArray("parts")) {
			JsonObject part = element.getAsJsonObject();
			if (part.get("name").getAsString().equals(name)) {
				if (part.has("parent")) {
					walk(json, model, part.get("parent").getAsString(), stack);
				}
				ModelPart modelPart = model.part(name);
				assertNotNull(modelPart);
				modelPart.translateAndRotate(stack);
				return true;
			}
		}
		return false;
	}
}
