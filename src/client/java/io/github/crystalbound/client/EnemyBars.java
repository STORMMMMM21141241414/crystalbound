package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.boss.DragonBoss;
import io.github.crystalbound.core.CombatMath;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import org.joml.Matrix4fc;

/** Health and posture above enemies that are fighting. */
public final class EnemyBars {
	private record Bars(float health, float posture, boolean staggered, float height) {
	}

	private static final RenderStateDataKey<Bars> KEY = RenderStateDataKey.create(() -> "crystalbound enemy bars");
	private static final double RANGE_SQUARED = 24 * 24;
	private static final float HALF = 0.55F;

	private EnemyBars() {
	}

	public static void extract(Entity entity, EntityRenderState state) {
		Bars bars = null;
		if (entity instanceof LivingEntity living && entity instanceof Enemy && !(entity instanceof DragonBoss) && living.isAlive() && !entity.isInvisible()
				&& state.distanceToCameraSq < RANGE_SQUARED && !Minecraft.getInstance().options.hideGui) {
			int posture = living.getAttachedOrElse(ModAttachments.POSTURE, 100);
			float health = living.getHealth() / living.getMaxHealth();
			if (health < 1 || posture != 100) {
				bars = new Bars(health, posture < 0 ? Math.min(1, -posture / (float) CombatMath.STAGGER_TICKS) : posture / 100F, posture < 0, entity.getBbHeight() + 0.3F);
			}
		}
		state.setData(KEY, bars);
	}

	public static void submit(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		Bars bars = state.getData(KEY);
		if (bars == null) {
			return;
		}
		pose.pushPose();
		// Above the name.
		pose.translate(0, bars.height + (state.nameTag != null ? 0.5F : 0), 0);
		pose.mulPose(camera.orientation);
		collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, buffer) -> {
			box(p.pose(), buffer, -HALF - 0.025F, HALF + 0.025F, -0.025F, 0.155F, 0, 0xE0140E18);
			box(p.pose(), buffer, -HALF, -HALF + 2 * HALF * bars.health, 0.065F, 0.13F, 0.004F, 0xFFD83A3A);
			box(p.pose(), buffer, -HALF, -HALF + 2 * HALF * bars.posture, 0, 0.04F, 0.004F, bars.staggered ? 0xFFFFFFFF : 0xFFE8B838);
		});
		pose.popPose();
	}

	private static void box(Matrix4fc pose, VertexConsumer buffer, float left, float right, float bottom, float top, float z, int color) {
		buffer.addVertex(pose, left, bottom, z).setColor(color);
		buffer.addVertex(pose, right, bottom, z).setColor(color);
		buffer.addVertex(pose, right, top, z).setColor(color);
		buffer.addVertex(pose, left, top, z).setColor(color);
	}
}
