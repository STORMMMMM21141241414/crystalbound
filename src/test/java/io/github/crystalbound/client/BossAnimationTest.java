package io.github.crystalbound.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.boss.BossAnimation;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.DragonMove;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BossAnimationTest {
	/** Forward, up and right of the dragon in blocks. */
	private static final float[] BREATH_28 = {7.11F, 2.70F, -3.90F};
	private static final float[] LANCE_34 = {2.74F, 11.65F, 0};

	private static List<BossMove> moves(BossKind kind) {
		return kind.moves().stream().filter(move -> move.ordinal() != BossMove.IDLE).toList();
	}

	@ParameterizedTest
	@EnumSource
	void theFirstMovesAreTheSameForEveryBoss(BossKind kind) {
		assertEquals(List.of("idle", "awaken", "roar", "death"), Stream.of(BossMove.IDLE, BossMove.AWAKEN, BossMove.ROAR, BossMove.DEATH).map(n -> kind.move(n).id()).toList());
		assertTrue(kind.moves().getLast().ordinal() < 32, "more moves than fit into the synced number");
	}

	@ParameterizedTest
	@EnumSource
	void everyMoveHasAnAnimationOfItsLength(BossKind kind) {
		Map<String, BossAnimation> animations = BossAnimation.read(kind);
		assertEquals(moves(kind).stream().map(BossMove::id).collect(Collectors.toSet()), animations.keySet());
		moves(kind).forEach(move -> assertEquals(move.length(kind), animations.get(move.id()).length(), move.id()));
		moves(kind).forEach(move -> assertEquals(move.loops(), animations.get(move.id()).loop(), move.id()));
	}

	@ParameterizedTest
	@EnumSource
	void animatedPartsExist(BossKind kind) {
		Set<String> parts = new HashSet<>();
		PalModel.read(kind.id()).getAsJsonArray("parts").forEach(part -> parts.add(part.getAsJsonObject().get("name").getAsString()));
		BossAnimation.read(kind).forEach((name, animation) -> animation.parts().forEach((part, tracks) -> {
			assertTrue(parts.contains(part), name + ": " + part);
			assertTrue(parts.contains(BossAnimation.mirror(part)), name + " mirrored: " + part);
			for (BossAnimation.Track track : Arrays.asList(tracks.rotation(), tracks.position(), tracks.scale())) {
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
		assertEquals(0.15625F, BossAnimation.ease(' ', 0.25F), 1e-5F);
		assertEquals(0.015625F, BossAnimation.ease('!', 0.25F), 1e-5F);
		assertEquals(0.578125F, BossAnimation.ease('^', 0.25F), 1e-5F);
		assertEquals(0.25F, BossAnimation.ease('~', 0.25F), 1e-5F);
		assertEquals(0.8171875F, BossAnimation.ease('*', 0.25F), 1e-5F);
		for (char easing : " !^~*".toCharArray()) {
			assertEquals(0, BossAnimation.ease(easing, 0), 1e-5F);
			assertEquals(1, BossAnimation.ease(easing, 1), 1e-5F);
		}
	}

	@Test
	void mirrorsNames() {
		for (List<String> pair : List.of(List.of("wing_r0", "wing_l0"), List.of("foreleg_r_shin", "foreleg_l_shin"), List.of("arm_r", "arm_l"))) {
			assertEquals(pair.get(1), BossAnimation.mirror(pair.get(0)));
			assertEquals(pair.get(0), BossAnimation.mirror(pair.get(1)));
		}
		assertEquals("neck0", BossAnimation.mirror("neck0"));
	}

	/** The numbers come from "where" in tools/boss_anims.py, the effects start there. */
	@Test
	void posesMatchThePythonTool() {
		BossModel solareth = model(BossKind.SOLARETH);
		BossRenderState breath = state(DragonMove.BREATH, 28);
		assertPosition(solareth, breath, "jaw", new Vector3f(0, 0, -12), BREATH_28);
		breath.mirrored = true;
		assertPosition(solareth, breath, "jaw", new Vector3f(0, 0, -12), new float[] {BREATH_28[0], BREATH_28[1], -BREATH_28[2]});
		assertPosition(model(BossKind.NOCTYRR), state(DragonMove.LANCE, 34), "rod", new Vector3f(0, 0, 8), LANCE_34);
	}

	@Test
	void movesBlendTheShortWay() {
		BossModel model = model(BossKind.SOLARETH);
		BossRenderState state = state(DragonMove.IDLE, 2.5F);
		state.previousMove = DragonMove.TAIL_WHIP;
		state.previousMoveTime = 42;
		model.setupAnim(state);
		float yaw = model.part("body").yRot;
		assertEquals(0, Math.sin(yaw), 0.02, "the whip ends after a whole turn, idle must not turn back");
		assertEquals(1, Math.cos(yaw), 0.02);
	}

	private static BossRenderState state(BossMove move, float time) {
		BossRenderState state = new BossRenderState();
		state.move = move;
		state.moveTime = time;
		return state;
	}

	private static BossModel model(BossKind kind) {
		JsonObject json = PalModel.read(kind.id());
		return new BossModel(PalModel.layer(json).bakeRoot(), json, kind);
	}

	private static void assertPosition(BossModel model, BossRenderState state, String name, Vector3f point, float[] expected) {
		model.setupAnim(state);
		PoseStack stack = new PoseStack();
		model.root().translateAndRotate(stack);
		assertTrue(walk(PalModel.read(name.equals("rod") ? "noctyrr" : "solareth"), model, name, stack));
		Vector3f found = stack.last().pose().transformPosition(new Vector3f(point).div(16));
		float blocks = BossKind.SOLARETH.scale;
		// ModelPart works in blocks, 16 pixels each.
		assertArrayEquals(expected, new float[] {-found.z * blocks, (1.5F - found.y) * blocks, -found.x * blocks}, 0.03F);
	}

	private static boolean walk(JsonObject json, BossModel model, String name, PoseStack stack) {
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
