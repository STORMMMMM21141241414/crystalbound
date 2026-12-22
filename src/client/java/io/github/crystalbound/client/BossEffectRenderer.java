package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.crystalbound.boss.BossEffect;
import io.github.crystalbound.boss.DragonKind;
import io.github.crystalbound.boss.EffectMath;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;

/** Draws the attacks of the dragons out of plain coloured shapes: warnings are see-through paint, strikes add light. */
public final class BossEffectRenderer extends EntityRenderer<BossEffect, BossEffectRenderer.State> {
	private static final float FLOOR = 0.07F;
	/** The tail of Noctyrr while it aims the lance, from the middle of its feet. */
	private static final float PRONG_FORWARD = 4.43F;
	private static final float PRONG_UP = 11.64F;
	private static final float PRONG_SIDE = 1.47F;
	private static final float TAU = Mth.TWO_PI;

	static final class State extends EntityRenderState {
		BossEffect.Kind kind;
		boolean sun;
		boolean harmless;
		float age;
		float delay;
		float size;
		float length;
		/** Direction in radians, for the breath the current one. */
		float yaw;
		float pitch;
		double reach;
		float mouthX;
		float mouthZ;
		/** A blow of the dragon itself, or a lance from its tail. */
		boolean own;
		float burst;
		Vec3 flown = Vec3.ZERO;
		int seed;
	}

	/** Colours from the hot core to the edge. */
	private record Palette(int core, int main, int edge, int paint, int dark) {
	}

	private static final Palette SUN = new Palette(0xFFF4C8, 0xFFB030, 0xFF5A10, 0xFF5A08, 0x2A0A00);
	private static final Palette STORM = new Palette(0xFFFFFF, 0xFFE860, 0xE0A010, 0xFFD020, 0x141000);

	private static final int DUST = 0xB9AA90;
	private static final int SMOKE = 0x2B2725;

	public BossEffectRenderer(EntityRendererProvider.Context context) {
		super(context);
		BossEffect.clientStrike = CameraShake::add;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(BossEffect effect, State state, float partialTick) {
		super.extractRenderState(effect, state, partialTick);
		state.kind = effect.effectKind();
		state.sun = effect.style() == DragonKind.SOLARETH;
		state.harmless = effect.harmless();
		state.age = effect.tickCount + partialTick;
		state.delay = effect.delay();
		state.size = effect.size();
		state.length = effect.length();
		state.pitch = effect.extra() * Mth.DEG_TO_RAD;
		state.burst = effect.burst();
		state.seed = effect.getId() * 31;
		state.own = effect.extra() == 1;
		float yaw = effect.yaw();
		if (state.kind == BossEffect.Kind.BEAM) {
			yaw = effect.beamYaw(state.age);
			state.mouthX = (float) EffectMath.mouthX(yaw, effect.beamMiddle());
			state.mouthZ = (float) EffectMath.mouthZ(yaw, effect.beamMiddle());
			state.reach = state.age >= state.delay ? effect.beamReach(yaw) : 0;
		}
		state.yaw = yaw * Mth.DEG_TO_RAD;
		state.flown = state.kind == BossEffect.Kind.FEATHER ? effect.flown(state.age) : Vec3.ZERO;
	}

	@Override
	protected boolean affectedByCulling(BossEffect effect) {
		return false;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		boolean warning = state.age < state.delay;
		if (warning) {
			collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, buffer) -> warn(state, new Brush(p.pose(), buffer, Pass.WARNING, 1)));
		}
		boolean over = state.kind != BossEffect.Kind.BEAM && state.kind != BossEffect.Kind.FEATHER && state.age - state.delay > BossEffect.BLAST_TICKS;
		if (!warning && !over || state.kind == BossEffect.Kind.NOVA && !over || state.kind == BossEffect.Kind.BEAM) {
			float dim = warning ? 1 : dim(state, camera.pos);
			collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, buffer) -> strike(state, new Brush(p.pose(), buffer, Pass.PAINT, dim)));
			collector.order(1).submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> strike(state, new Brush(p.pose(), buffer, Pass.LIGHT, dim)));
		}
		super.submit(state, pose, collector, camera);
	}

	/** Whoever stands inside a strike must not be blinded, because the next warning is already on the floor. */
	private static float dim(State s, Vec3 eye) {
		double x = eye.x - s.x;
		double z = eye.z - s.z;
		double outside = switch (s.kind) {
			case CIRCLE -> Math.hypot(x, z) - s.size;
			// Only its blast. The wave itself has to stay visible.
			case RING -> s.own || s.age - s.delay > 11 ? 9 : Math.hypot(x, z) - 6;
			case LINE -> {
				double along = -Mth.sin(s.yaw) * x + Mth.cos(s.yaw) * z;
				double across = Math.abs(Mth.cos(s.yaw) * x + Mth.sin(s.yaw) * z) - s.size / 2;
				yield Math.max(across, Math.max(-along, along - s.length));
			}
			case NOVA -> 1.2;
			default -> 9;
		};
		return Mth.clampedLerp((float) outside / 2, 0.16F, 1);
	}

	// ---- warnings ----
	private static void warn(State s, Brush b) {
		Palette c = s.sun ? SUN : STORM;
		float t = Mth.clamp(s.age / s.delay, 0, 1);
		float pulse = 0.5F + 0.5F * Mth.sin(s.age * (0.5F + t * 0.9F));
		float in = Math.min(1, s.age / 4);
		switch (s.kind) {
			case CIRCLE -> {
				b.band(0, s.size, FLOOR, c.paint, 0.16F * in, 0.3F * in);
				b.band(0, s.size * t, FLOOR, c.paint, 0.3F * in, 0.5F * in);
				b.outline(s.size, c, in, pulse);
			}
			case DONUT -> {
				b.band(s.size, s.length, FLOOR, c.paint, 0.28F * in, 0.2F * in);
				b.band(s.size, Mth.lerp(t, s.size, s.length), FLOOR, c.paint, 0.35F * in, 0.45F * in);
				b.outline(s.size, c, in, pulse);
				b.outline(s.length, c, in, pulse);
			}
			case LINE -> {
				float half = s.size / 2;
				b.strip(s.yaw, 0, s.length, -half, half, c.paint, 0.22F * in);
				b.strip(s.yaw, 0, s.length * t, -half, half, c.paint, 0.35F * in);
				for (int side = -1; side <= 1; side += 2) {
					b.strip(s.yaw, 0, s.length, side * half, side * (half + 0.12F), c.dark, 0.75F * in);
					b.strip(s.yaw, 0, s.length, side * (half - 0.2F), side * half, c.main, (0.65F + 0.35F * pulse) * in);
				}
				// Arrows run in the direction of the attack.
				for (float at = s.age * 0.5F % 4; at < s.length - 1; at += 4) {
					b.arrow(s.yaw, at, half * 0.7F, c.main, 0.6F * in);
				}
			}
			case RING -> {
				float radius = 4 * (1 - t) + 0.5F;
				b.band(radius, radius + 0.5F, FLOOR, c.main, 0.8F, 0.4F);
			}
			default -> { }
		}
	}

	// ---- strikes ----
	private static void strike(State s, Brush b) {
		Palette c = s.sun ? SUN : STORM;
		float after = s.age - s.delay;
		float t = Mth.clamp(after / BossEffect.STRIKE_TICKS, 0, 1);
		float fade = (1 - t) * (1 - t);
		// Changes a few times per tick, so that lightning and fire flicker.
		int flicker = s.seed + (int) (s.age * 0.8F);
		if (!s.harmless && after >= 0) {
			switch (s.kind) {
				case CIRCLE -> blast(b, s.size > 8 ? 5 : s.size, s.size <= 8, after, s.seed, c);
				case RING -> {
					if (!s.own) {
						blast(b, 5, true, after, s.seed, c);
					}
				}
				case NOVA -> blast(b, 13, true, after, s.seed, c);
				default -> { }
			}
		}
		if (after > BossEffect.STRIKE_TICKS && (s.kind == BossEffect.Kind.CIRCLE || s.kind == BossEffect.Kind.LINE || s.kind == BossEffect.Kind.DONUT)) {
			return;
		}
		switch (s.kind) {
			case CIRCLE -> {
				if (s.harmless) {
					return;
				}
				b.band(0, s.size, FLOOR, c.main, 0.8F * fade, 0.1F * fade);
				b.band(s.size * (0.6F + 0.3F * t), s.size * (0.9F + 0.1F * t), FLOOR + 0.05F, c.core, 0, 0.8F * fade);
				if (s.own) {
					b.curtain(s.size * (0.4F + 0.6F * Math.min(1, after / 3)), 3 * (1 - t), c.main, 0.6F * fade);
					for (int i = 0; i < 16; i++) {
						float a = TAU * (i + noise(s.seed, i)) / 16;
						float r = s.size * (0.35F + 0.6F * noise(s.seed, i + 40)) * (0.7F + 0.3F * t);
						b.flame(Mth.cos(a) * r, 0, Mth.sin(a) * r, 0.3F + s.size * 0.05F, (2 + 3 * noise(s.seed, i + 20)) * Math.min(1, after / 2),
								i % 4 == 0 ? c.core : i % 2 == 0 ? c.main : c.edge, 0.8F * fade);
					}
				} else if (s.sun) {
					float grow = Math.min(1, after / 2);
					b.column(s.size * 0.95F * (1 - t * 0.3F), 34 * grow, c.edge, 0.4F * fade);
					b.column(s.size * 0.62F * (1 - t * 0.5F), 38 * grow, c.main, 0.55F * fade);
					b.column(s.size * 0.3F * (1 - t * 0.8F), 42 * grow, c.core, 0.95F * fade);
				} else {
					float thick = 0.16F + s.size * 0.05F;
					b.bolt(0, 34, 0, 0, 0, 0, 9, 1.7F, thick, flicker, c, fade);
					for (int i = 0; i < 3; i++) {
						float a = noise(s.seed, i) * TAU;
						b.bolt(noise(flicker, i) * 5 - 2.5F, 16, noise(flicker, i + 7) * 5 - 2.5F, Mth.cos(a) * s.size * 0.85F, 0, Mth.sin(a) * s.size * 0.85F,
								6, 1.0F, thick * 0.5F, flicker + 11 * i, c, fade * 0.8F);
					}
				}
			}
			case DONUT -> {
				if (s.harmless) {
					return;
				}
				b.band(s.size, s.length, FLOOR, c.main, 0.7F * fade, 0.5F * fade);
				b.curtain(s.size, 5 * (1 - t), c.main, 0.6F * fade);
				b.curtain(s.length, 7 * (1 - t), c.main, 0.6F * fade);
				for (int i = 0; i < 14; i++) {
					float a = TAU * (i + noise(s.seed, i)) / 14;
					float r = Mth.lerp(noise(s.seed, i + 40), s.size, s.length);
					float x = Mth.cos(a) * r;
					float z = Mth.sin(a) * r;
					if (s.sun) {
						b.at(x, z).column(0.7F * (1 - t), 14, c.core, 0.8F * fade);
						b.at(0, 0);
					} else {
						b.bolt(x + noise(flicker, i) * 4 - 2, 15, z + noise(flicker, i + 20) * 4 - 2, x, 0, z, 5, 1.2F, 0.14F, flicker + i * 7, c, fade);
					}
				}
			}
			case LINE -> {
				if (s.harmless) {
					return;
				}
				float half = s.size / 2;
				b.strip(s.yaw, 0, s.length, -half, half, c.main, 0.6F * fade);
				float ex = -Mth.sin(s.yaw) * s.length;
				float ez = Mth.cos(s.yaw) * s.length;
				if (s.sun) {
					for (float side : new float[] {-half * 0.6F, 0, half * 0.6F}) {
						b.fence(s.yaw, s.length, side, side == 0 ? 6 : 3.5F, side == 0 ? c.core : c.edge, 0.7F * fade, flicker);
					}
				} else {
					float y = Math.min(1.6F, half + 0.3F);
					int parts = Mth.clamp((int) (s.length / 3), 4, 16);
					float sx = 0;
					float sz = 0;
					if (s.own) {
						// From the two prongs of the tail down to the line, and only then along it.
						float x = -Mth.sin(s.yaw);
						float z = Mth.cos(s.yaw);
						sx = x * 13;
						sz = z * 13;
						for (int side = -1; side <= 1; side += 2) {
							b.bolt(x * PRONG_FORWARD - z * PRONG_SIDE * side, PRONG_UP, z * PRONG_FORWARD + x * PRONG_SIDE * side, sx, y, sz, 5, 0.5F, 0.24F, flicker + side, c, fade);
						}
					}
					b.bolt(sx, y, sz, ex, y, ez, parts, 0.35F, 0.32F * Math.min(2, s.size / 2), s.seed, c, fade);
					b.bolt(sx, y, sz, ex, y, ez, parts, half * 0.9F, 0.12F, flicker, c, fade);
					b.bolt(sx, y, sz, ex, y, ez, parts, half * 1.1F, 0.1F, flicker + 5, c, fade * 0.8F);
				}
			}
			case RING -> {
				float radius = after * s.size;
				float left = Mth.clamp((s.length - radius) / 6, 0, 1);
				b.wave(radius, c, left, s.age);
			}
			case BEAM -> breath(s, b, c, after, flicker);
			case FEATHER -> feather(s, b, c);
			case NOVA -> nova(s, b, c, after);
		}
	}

	/** An explosion: a flash, a dome of pressed air, dust along the ground, and a ball of fire that rises and turns into smoke. */
	private static void blast(Brush b, float size, boolean fire, float after, int seed, Palette c) {
		float flash = 1 - after / 5;
		if (flash > 0) {
			b.sphere(0, size * 0.4F, 0, size * (1.1F - flash * 0.6F), c.core, 0.9F * flash, 10);
		}
		float dome = after / 11;
		if (dome < 1) {
			b.sphere(0, 0, 0, size * (0.6F + 2 * slow(dome)), c.main, 0.22F * (1 - dome), 20);
		}
		float dust = after / 22;
		if (dust < 1) {
			// Stays where the blast hits. Only real waves run outwards, because those hurt.
			float radius = size * (0.5F + 0.5F * slow(dust));
			b.band(radius * 0.4F, radius, FLOOR + 0.08F, DUST, 0, 0.4F * (1 - dust));
			b.curtain(radius, 1.2F + size * 0.25F, DUST, 0.38F * (1 - dust));
		}
		if (!fire) {
			return;
		}
		for (int i = 0; i < 11; i++) {
			float life = BossEffect.BLAST_TICKS * (0.6F + 0.4F * noise(seed, i + 60));
			float t = after / life;
			if (t >= 1) {
				continue;
			}
			float a = TAU * (i + noise(seed, i)) / 11;
			float out = size * (i < 3 ? 0.15F : 0.35F + 0.75F * noise(seed, i + 20)) * slow(Math.min(1, t * 2.2F));
			float up = size * (0.25F + (i < 3 ? 1.5F : 0.7F) * noise(seed, i + 40)) * slow(Math.min(1, t * 1.8F)) + after * 0.045F * (1 + size * 0.12F);
			float radius = size * (0.24F + 0.2F * noise(seed, i + 80)) * (0.45F + 0.75F * slow(Math.min(1, after / 9)));
			float cool = Mth.clamp((after - 2) / (9 + 9 * noise(seed, i + 100)), 0, 1);
			int color = cool < 0.35F ? blend(c.main, c.edge, cool / 0.35F) : blend(c.edge, SMOKE, (cool - 0.35F) / 0.65F);
			b.sphere(Mth.cos(a) * out, up + radius * 0.5F, Mth.sin(a) * out, radius, color, 0.62F * (1 - t) * Math.min(1, (1 - t) * 2.5F), size > 8 ? 18 : 10);
		}
	}

	/** Fast at first. */
	private static float slow(float t) {
		return 1 - (1 - t) * (1 - t) * (1 - t);
	}

	private static int blend(int from, int to, float t) {
		int color = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			color |= (int) Mth.lerp(t, from >> shift & 255, to >> shift & 255) << shift;
		}
		return color;
	}

	private static void breath(State s, Brush b, Palette c, float after, int flicker) {
		float sin = -Mth.sin(s.yaw);
		float cos = Mth.cos(s.yaw);
		// Everything is measured from the mouth.
		b.at(s.mouthX, s.mouthZ);
		float up = (float) EffectMath.MOUTH_UP;
		if (after < 0) {
			// Light gathers in the throat.
			float t = Mth.clamp(s.age / s.delay, 0, 1);
			b.sphere(0, up, 0, 0.3F + t * 0.9F + 0.15F * Mth.sin(s.age * 2), c.main, 0.6F * t, 6);
			b.at(0, 0);
			return;
		}
		float in = Math.min(1, after / 3) * Math.min(1, Math.max(0, s.length - after) / 3);
		float floor = (float) Math.min(EffectMath.BREATH_FLOOR, s.reach);
		float end = (float) s.reach;
		float drop = up * (EffectMath.BREATH_FLOOR == floor ? 1 : floor / (float) EffectMath.BREATH_FLOOR);
		int[] colors = {c.edge, c.main, c.core};
		float[] widths = {1.55F, 1.05F, 0.5F};
		for (int layer = 0; layer < 3; layer++) {
			float w = widths[layer] * in;
			float shake = 0.75F + 0.45F * noise(flicker, layer);
			float alpha = layer == 2 ? 0.9F : 0.35F;
			// From the mouth down to the floor in four pieces that grow wider.
			for (int i = 0; i < 4; i++) {
				float a = i / 4F;
				float z = (i + 1) / 4F;
				float ra = (0.25F + a * 0.75F) * w * (0.85F + 0.3F * noise(flicker + i, layer));
				float rz = (0.25F + z * 0.75F) * w * (0.85F + 0.3F * noise(flicker + i + 1, layer));
				float da = floor * a;
				float dz = floor * z;
				b.tube(sin * da, up - drop * a, cos * da, ra, sin * dz, up - drop * z, cos * dz, rz, colors[layer], alpha, alpha);
			}
			// Then as a low wall of flames along the floor.
			int parts = 7;
			for (int i = 0; i < parts && end > floor; i++) {
				float a = Mth.lerp(i / (float) parts, floor, end);
				float z = Mth.lerp((i + 1) / (float) parts, floor, end);
				float ra = w * shake * (0.95F + 0.5F * noise(flicker + i * 3, layer + 5));
				float rz = w * shake * (0.95F + 0.5F * noise(flicker + i * 3 + 3, layer + 5));
				float fade = alpha * (1 - i / (float) parts * 0.55F);
				b.tube(sin * a, ra * 0.6F, cos * a, ra, sin * z, rz * 0.6F, cos * z, rz, colors[layer], fade, fade * 0.9F);
			}
		}
		for (int i = 0; i < 26; i++) {
			float along = Mth.lerp(noise(flicker, i + 30), floor, end);
			float side = (noise(flicker, i + 50) - 0.5F) * 4;
			b.flame(sin * along + cos * side, 0, cos * along - sin * side, 0.55F, 1.8F + 3 * noise(flicker, i + 70), i % 5 == 0 ? c.core : i % 2 == 0 ? c.main : c.edge, 0.65F * in);
		}
		b.at(s.mouthX + sin * floor, s.mouthZ + cos * floor).band(0, 2.8F * in, FLOOR, c.core, 0.7F, 0);
		b.at(0, 0);
	}

	private static void feather(State s, Brush b, Palette c) {
		float x = (float) s.flown.x;
		float y = (float) s.flown.y;
		float z = (float) s.flown.z;
		if (s.burst >= 0 && s.age >= s.burst) {
			float t = Mth.clamp((s.age - s.burst) / 6, 0, 1);
			b.sphere(x, y, z, 0.4F + t * 1.8F, c.main, 0.7F * (1 - t), 6);
			b.sphere(x, y, z, 0.3F + t, c.core, 0.9F * (1 - t), 6);
			return;
		}
		Vec3 way = Vec3.directionFromRotation(s.pitch * Mth.RAD_TO_DEG, s.yaw * Mth.RAD_TO_DEG);
		float dx = (float) way.x;
		float dy = (float) way.y;
		float dz = (float) way.z;
		// Sideways and up as seen from the feather, turning around its flight.
		float flat = Math.max(0.001F, Mth.sqrt(dx * dx + dz * dz));
		float sx = dz / flat;
		float sz = -dx / flat;
		float ux = -dy * dx / flat;
		float uz = -dy * dz / flat;
		float spin = s.age * 0.9F + s.seed;
		float trail = Math.min(5, s.age * s.size);
		for (int blade = 0; blade < 2; blade++) {
			float cos = Mth.cos(spin + blade * Mth.HALF_PI);
			float sin = Mth.sin(spin + blade * Mth.HALF_PI);
			float wx = sx * cos + ux * sin;
			float wy = flat * sin;
			float wz = sz * cos + uz * sin;
			b.blade(x, y, z, dx, dy, dz, wx, wy, wz, 1.5F, 0.55F, c.edge, 0.9F);
			b.blade(x, y, z, dx, dy, dz, wx, wy, wz, 1.2F, 0.3F, c.core, 1);
			b.quad(x - wx * 0.35F, y - wy * 0.35F, z - wz * 0.35F, c.main, 0.6F, x + wx * 0.35F, y + wy * 0.35F, z + wz * 0.35F, c.main, 0.6F,
					x - dx * trail, y - dy * trail, z - dz * trail, c.edge, 0, x - dx * trail, y - dy * trail, z - dz * trail, c.edge, 0);
		}
	}

	private static void nova(State s, Brush b, Palette c, float after) {
		if (after < 0) {
			float t = s.age / s.delay;
			// Shrinks for a moment before it bursts.
			float hold = Mth.clamp((s.delay - s.age) / 8, 0, 1);
			float radius = (1 + 4 * t * t) * (0.35F + 0.65F * hold) * (1 + 0.05F * Mth.sin(s.age * (0.6F + t)));
			b.sphere(0, 0, 0, radius * 1.35F, c.edge, 0.22F, 12);
			b.sphere(0, 0, 0, radius, c.main, 0.4F, 12);
			b.sphere(0, 0, 0, radius * 0.7F, c.core, 0.7F, 10);
			for (int i = 0; i < 16; i++) {
				float yaw = noise(s.seed, i) * TAU + s.age * 0.03F * (i % 2 == 0 ? 1 : -1);
				float pitch = (noise(s.seed, i + 20) - 0.5F) * 2.6F;
				float long_ = radius * (1.6F + 1.4F * noise(s.seed, i + 40)) * (0.8F + 0.2F * Mth.sin(s.age * 0.4F + i));
				b.ray(yaw, pitch, radius * 0.8F, long_, 0.16F * radius, c.main, 0.65F);
			}
			return;
		}
		float t = Mth.clamp(after / BossEffect.NOVA_TICKS, 0, 1);
		float grow = 1 - (1 - t) * (1 - t) * (1 - t);
		float radius = 3 + (s.size - 3) * grow;
		float fade = (1 - t) * (1 - t);
		b.sphere(0, 0, 0, radius, c.edge, 0.5F * fade, 32);
		b.sphere(0, 0, 0, radius * 0.93F, c.main, 0.4F * fade, 32);
		b.sphere(0, 0, 0, 7 * (1 - t), c.core, 0.95F * fade, 12);
		for (int i = 0; i < 20; i++) {
			b.ray(noise(s.seed, i) * TAU, (noise(s.seed, i + 20) - 0.5F) * 2.4F, 1, radius * (0.6F + 0.5F * noise(s.seed, i + 40)), 1.1F, c.core, 0.7F * fade);
		}
	}

	private static float noise(int seed, int n) {
		int h = seed * 374761393 + n * 668265263;
		h = (h ^ h >>> 13) * 1274126177;
		return ((h ^ h >>> 16) & 0xFFFF) / 65535F;
	}

	/**
	 * Light alone turns white in front of a bright sky or floor. So strikes are drawn in two passes: the coloured parts as
	 * paint and after that the hot core as light.
	 */
	private enum Pass { WARNING, PAINT, LIGHT }

	/** Puts simple shapes into a buffer. Light is drawn from both sides, because its render type hides back faces. */
	private static final class Brush {
		private final Matrix4fc pose;
		private final VertexConsumer buffer;
		private final Pass pass;
		private final float dim;
		private float strength = 1;
		private float ox;
		private float oz;

		Brush(Matrix4fc pose, VertexConsumer buffer, Pass pass, float dim) {
			this.pose = pose;
			this.buffer = buffer;
			this.pass = pass;
			this.dim = dim;
		}

		/** Moves the middle of the following shapes. */
		Brush at(float x, float z) {
			ox = x;
			oz = z;
			return this;
		}

		private void point(float x, float y, float z, int color, float alpha) {
			int a = (int) (Mth.clamp(alpha * strength, 0, 1) * dim * 255);
			buffer.addVertex(pose, x + ox, y, z + oz).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, a);
		}

		void quad(float ax, float ay, float az, int ac, float aa, float bx, float by, float bz, int bc, float ba,
				float cx, float cy, float cz, int cc, float ca, float dx, float dy, float dz, int dc, float da) {
			boolean core = ac == SUN.core || ac == STORM.core;
			if (pass == Pass.PAINT && core || pass == Pass.LIGHT && !core) {
				return;
			}
			// Paint has to be thicker than light to keep its colour.
			strength = pass == Pass.PAINT ? 1.6F : 1;
			point(ax, ay, az, ac, aa);
			point(bx, by, bz, bc, ba);
			point(cx, cy, cz, cc, ca);
			point(dx, dy, dz, dc, da);
			if (pass == Pass.LIGHT) {
				point(dx, dy, dz, dc, da);
				point(cx, cy, cz, cc, ca);
				point(bx, by, bz, bc, ba);
				point(ax, ay, az, ac, aa);
			}
		}

		/** A flat ring, or a disc if it starts at 0. */
		void band(float inner, float outer, float y, int color, float innerAlpha, float outerAlpha) {
			int parts = Mth.clamp((int) (outer * 4), 20, 72);
			for (int i = 0; i < parts; i++) {
				float a = TAU * i / parts;
				float z = TAU * (i + 1) / parts;
				quad(Mth.cos(a) * inner, y, Mth.sin(a) * inner, color, innerAlpha, Mth.cos(a) * outer, y, Mth.sin(a) * outer, color, outerAlpha,
						Mth.cos(z) * outer, y, Mth.sin(z) * outer, color, outerAlpha, Mth.cos(z) * inner, y, Mth.sin(z) * inner, color, innerAlpha);
			}
		}

		/** Bright and dark next to each other, so that it can be seen on any ground. */
		void outline(float radius, Palette c, float in, float pulse) {
			float wide = 0.16F + radius * 0.012F;
			band(Math.max(0, radius - wide), radius, FLOOR + 0.01F, c.main, 0.9F * in, (0.65F + 0.35F * pulse) * in);
			band(radius, radius + wide * 0.7F, FLOOR + 0.01F, c.dark, 0.75F * in, 0.6F * in);
		}

		/** A flat rectangle from {@code from} to {@code to} blocks ahead. */
		void strip(float yaw, float from, float to, float left, float right, int color, float alpha) {
			float x = -Mth.sin(yaw);
			float z = Mth.cos(yaw);
			quad(x * from + z * left, FLOOR, z * from - x * left, color, alpha, x * from + z * right, FLOOR, z * from - x * right, color, alpha,
					x * to + z * right, FLOOR, z * to - x * right, color, alpha, x * to + z * left, FLOOR, z * to - x * left, color, alpha);
		}

		void arrow(float yaw, float at, float half, int color, float alpha) {
			float x = -Mth.sin(yaw);
			float z = Mth.cos(yaw);
			for (int side = -1; side <= 1; side += 2) {
				float w = half * side;
				quad(x * (at + 1), FLOOR, z * (at + 1), color, alpha, x * (at + 0.55F), FLOOR, z * (at + 0.55F), color, alpha,
						x * (at - 0.45F) + z * w, FLOOR, z * (at - 0.45F) - x * w, color, alpha, x * at + z * w, FLOOR, z * at - x * w, color, alpha);
			}
		}

		/** A pillar of light that fades out at the top. */
		void column(float radius, float height, int color, float alpha) {
			wall(radius, radius * 0.85F, height, 14, color, alpha);
		}

		void curtain(float radius, float height, int color, float alpha) {
			wall(radius, radius, height, Mth.clamp((int) (radius * 3), 20, 64), color, alpha);
		}

		private void wall(float bottom, float top, float height, int parts, int color, float alpha) {
			for (int i = 0; i < parts; i++) {
				float a = TAU * i / parts;
				float z = TAU * (i + 1) / parts;
				quad(Mth.cos(a) * bottom, 0, Mth.sin(a) * bottom, color, alpha, Mth.cos(z) * bottom, 0, Mth.sin(z) * bottom, color, alpha,
						Mth.cos(z) * top, height, Mth.sin(z) * top, color, 0, Mth.cos(a) * top, height, Mth.sin(a) * top, color, 0);
			}
		}

		/** A rolling wall of light: steep in front, with a long glowing back. */
		void wave(float radius, Palette c, float alpha, float age) {
			int parts = Mth.clamp((int) (radius * 3), 24, 80);
			for (int i = 0; i < parts; i++) {
				float a = TAU * i / parts;
				float z = TAU * (i + 1) / parts;
				float ha = crest(i % parts, age);
				float hz = crest((i + 1) % parts, age);
				float front = radius + 0.55F;
				float back = Math.max(0, radius - 0.5F);
				float tail = Math.max(0, radius - 3.2F);
				ringQuad(a, z, front, 0, 0, radius, ha, hz, c.edge, 0.4F * alpha, c.main, 0.6F * alpha);
				ringQuad(a, z, front - 0.2F, ha * 0.55F, hz * 0.55F, radius, ha + 0.03F, hz + 0.03F, c.core, 0, c.core, 0.95F * alpha);
				ringQuad(a, z, radius, ha, hz, back, ha * 0.5F, hz * 0.5F, c.main, 0.6F * alpha, c.main, 0.4F * alpha);
				ringQuad(a, z, radius, ha + 0.03F, hz + 0.03F, back, ha * 0.5F, hz * 0.5F, c.core, 0.95F * alpha, c.core, 0);
				ringQuad(a, z, back, ha * 0.5F, hz * 0.5F, tail, FLOOR, FLOOR, c.main, 0.4F * alpha, c.edge, 0);
			}
		}

		private static float crest(int i, float age) {
			return 0.85F + 0.15F * Mth.sin(i * 2.4F + age * 1.3F);
		}

		private void ringQuad(float a, float z, float r1, float ya1, float yz1, float r2, float ya2, float yz2, int c1, float a1, int c2, float a2) {
			quad(Mth.cos(a) * r1, ya1, Mth.sin(a) * r1, c1, a1, Mth.cos(z) * r1, yz1, Mth.sin(z) * r1, c1, a1,
					Mth.cos(z) * r2, yz2, Mth.sin(z) * r2, c2, a2, Mth.cos(a) * r2, ya2, Mth.sin(a) * r2, c2, a2);
		}

		/** A row of flames along a line. */
		void fence(float yaw, float length, float side, float height, int color, float alpha, int seed) {
			float x = -Mth.sin(yaw);
			float z = Mth.cos(yaw);
			int parts = Mth.clamp((int) (length / 1.4F), 4, 26);
			for (int i = 0; i < parts; i++) {
				float at = length * (i + 0.5F) / parts;
				flame(x * at + z * side, 0, z * at - x * side, 0.8F, height * (0.6F + 0.7F * noise(seed + i, 3)), color, alpha);
			}
		}

		/** Two crossed quads that come to a point. */
		void flame(float x, float y, float z, float half, float height, int color, float alpha) {
			float d = half * 0.7F;
			quad(x - d, y, z - d, color, alpha, x + d, y, z + d, color, alpha, x + d * 0.15F, y + height, z + d * 0.15F, color, 0, x - d * 0.15F, y + height, z - d * 0.15F, color, 0);
			quad(x - d, y, z + d, color, alpha, x + d, y, z - d, color, alpha, x + d * 0.15F, y + height, z - d * 0.15F, color, 0, x - d * 0.15F, y + height, z + d * 0.15F, color, 0);
		}

		/** Six-sided and open at the ends. */
		void tube(float ax, float ay, float az, float ar, float bx, float by, float bz, float br, int color, float alphaA, float alphaB) {
			float dx = bx - ax;
			float dy = by - ay;
			float dz = bz - az;
			float length = Math.max(0.001F, Mth.sqrt(dx * dx + dy * dy + dz * dz));
			dx /= length;
			dy /= length;
			dz /= length;
			// Two directions at right angles to the tube.
			boolean steep = Math.abs(dy) > 0.95F;
			float sx = steep ? 1 : dz;
			float sy = 0;
			float sz = steep ? 0 : -dx;
			float size = Math.max(0.001F, Mth.sqrt(sx * sx + sz * sz));
			sx /= size;
			sz /= size;
			float ux = dy * sz - dz * sy;
			float uy = dz * sx - dx * sz;
			float uz = dx * sy - dy * sx;
			for (int i = 0; i < 6; i++) {
				float c1 = Mth.cos(TAU * i / 6);
				float s1 = Mth.sin(TAU * i / 6);
				float c2 = Mth.cos(TAU * (i + 1) / 6);
				float s2 = Mth.sin(TAU * (i + 1) / 6);
				quad(ax + (sx * c1 + ux * s1) * ar, ay + uy * s1 * ar, az + (sz * c1 + uz * s1) * ar, color, alphaA,
						ax + (sx * c2 + ux * s2) * ar, ay + uy * s2 * ar, az + (sz * c2 + uz * s2) * ar, color, alphaA,
						bx + (sx * c2 + ux * s2) * br, by + uy * s2 * br, bz + (sz * c2 + uz * s2) * br, color, alphaB,
						bx + (sx * c1 + ux * s1) * br, by + uy * s1 * br, bz + (sz * c1 + uz * s1) * br, color, alphaB);
			}
		}

		/** A jagged bolt with a white core and a coloured glow. */
		void bolt(float ax, float ay, float az, float bx, float by, float bz, int parts, float jag, float thick, int seed, Palette c, float alpha) {
			float px = ax;
			float py = ay;
			float pz = az;
			for (int i = 1; i <= parts; i++) {
				float t = (float) i / parts;
				boolean last = i == parts;
				float x = Mth.lerp(t, ax, bx) + (last ? 0 : (noise(seed, i * 3) - 0.5F) * 2 * jag);
				float y = Mth.lerp(t, ay, by) + (last ? 0 : (noise(seed, i * 3 + 1) - 0.5F) * jag);
				float z = Mth.lerp(t, az, bz) + (last ? 0 : (noise(seed, i * 3 + 2) - 0.5F) * 2 * jag);
				tube(px, py, pz, thick * 2.6F, x, y, z, thick * 2.6F, c.main, 0.3F * alpha, 0.3F * alpha);
				tube(px, py, pz, thick, x, y, z, thick, c.core, alpha, alpha);
				px = x;
				py = y;
				pz = z;
			}
		}

		void sphere(float x, float y, float z, float radius, int color, float alpha, int around) {
			int rows = Math.max(4, around / 2);
			for (int row = 0; row < rows; row++) {
				float a = Mth.PI * row / rows;
				float b = Mth.PI * (row + 1) / rows;
				for (int i = 0; i < around; i++) {
					float p = TAU * i / around;
					float q = TAU * (i + 1) / around;
					float ra = Mth.sin(a) * radius;
					float rb = Mth.sin(b) * radius;
					quad(x + Mth.cos(p) * ra, y + Mth.cos(a) * radius, z + Mth.sin(p) * ra, color, alpha, x + Mth.cos(q) * ra, y + Mth.cos(a) * radius, z + Mth.sin(q) * ra, color, alpha,
							x + Mth.cos(q) * rb, y + Mth.cos(b) * radius, z + Mth.sin(q) * rb, color, alpha, x + Mth.cos(p) * rb, y + Mth.cos(b) * radius, z + Mth.sin(p) * rb, color, alpha);
				}
			}
		}

		/** A beam from the middle that fades out, as two crossed quads. */
		void ray(float yaw, float pitch, float from, float to, float half, int color, float alpha) {
			float flat = Mth.cos(pitch);
			float dx = Mth.cos(yaw) * flat;
			float dy = Mth.sin(pitch);
			float dz = Mth.sin(yaw) * flat;
			float sx = -Mth.sin(yaw) * half;
			float sz = Mth.cos(yaw) * half;
			quad(dx * from - sx, dy * from, dz * from - sz, color, alpha, dx * from + sx, dy * from, dz * from + sz, color, alpha, dx * to, dy * to, dz * to, color, 0, dx * to, dy * to, dz * to, color, 0);
			float ux = -Mth.cos(yaw) * dy * half;
			float uy = flat * half;
			float uz = -Mth.sin(yaw) * dy * half;
			quad(dx * from - ux, dy * from - uy, dz * from - uz, color, alpha, dx * from + ux, dy * from + uy, dz * from + uz, color, alpha, dx * to, dy * to, dz * to, color, 0, dx * to, dy * to, dz * to, color, 0);
		}

		/** A leaf shape: pointed in front, wide in the middle. */
		void blade(float x, float y, float z, float dx, float dy, float dz, float wx, float wy, float wz, float length, float half, int color, float alpha) {
			float tx = x + dx * length * 0.6F;
			float ty = y + dy * length * 0.6F;
			float tz = z + dz * length * 0.6F;
			float ex = x - dx * length;
			float ey = y - dy * length;
			float ez = z - dz * length;
			quad(tx, ty, tz, color, alpha, x + wx * half, y + wy * half, z + wz * half, color, alpha, ex, ey, ez, color, alpha * 0.3F, x - wx * half, y - wy * half, z - wz * half, color, alpha);
		}
	}
}
