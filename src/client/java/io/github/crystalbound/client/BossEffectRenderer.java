package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.crystalbound.boss.BossEffect;
import io.github.crystalbound.boss.BossKind;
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

/** Draws the attacks of the bosses out of plain coloured shapes: warnings are see-through paint, strikes add light. */
public final class BossEffectRenderer extends EntityRenderer<BossEffect, BossEffectRenderer.State> {
	private static final float FLOOR = 0.07F;
	/** The tail of Noctyrr while it aims the lance, from the middle of its feet. */
	private static final float PRONG_FORWARD = 4.43F;
	private static final float PRONG_UP = 11.64F;
	private static final float PRONG_SIDE = 1.47F;
	private static final float TAU = Mth.TWO_PI;

	static final class State extends EntityRenderState {
		BossEffect.Kind kind;
		Palette colors;
		BossKind style;
		/** Strikes out of a clear sky. */
		boolean sun;
		/** Throws up mud or water. */
		boolean bog;
		boolean harmless;
		float age;
		float delay;
		float size;
		float length;
		/** Direction in radians, for the breath the current one. */
		float yaw;
		float pitch;
		double reach;
		/** How far a ball of mud flies. */
		float reachBack;
		float mouthX;
		float mouthZ;
		/** A blow of the dragon itself, or a lance from its tail. */
		boolean own;
		float burst;
		Vec3 flown = Vec3.ZERO;
		int seed;
		/** The camera, seen from the middle of the effect. */
		float eyeX;
		float eyeZ;
	}

	/** Colours from the hot core to the edge. */
	private record Palette(int core, int main, int edge) {
	}

	private static final Palette SUN = new Palette(0xFFF4C8, 0xFFB030, 0xFF5A10);
	private static final Palette STORM = new Palette(0xFFFFFF, 0xFFE860, 0xE0A010);

	/** Pale foam, mud and dark earth. */
	private static final Palette BOG = new Palette(0xDDE6A0, 0x6E5B34, 0x3C2F1C);

	/** What Calligrave writes with. */
	private static final Palette INK = new Palette(0x8890B8, 0x1C1A26, 0x0A0910);

	private static Palette palette(BossKind kind) {
		return switch (kind) {
			case SOLARETH -> SUN;
			case NOCTYRR -> STORM;
			case GULGRATH -> BOG;
			case VESPERGONG -> new Palette(0xFFF6DA, 0xF0B45C, 0xB85A2A);
			case CINDRAK -> new Palette(0xFFEBA8, 0xFF7A1C, 0xB8240A);
			case MYCELIA -> new Palette(0xDCFFF2, 0x46CDB0, 0x5A3796);
			case PRISMARA -> new Palette(0xFFECFF, 0xE274F2, 0x8238CC);
			case OSSURON -> new Palette(0xFFFBEC, 0xE4D8BA, 0x8C7A58);
			case KARKATHEL -> new Palette(0xEAFFFF, 0x46BEE0, 0x1C6A98);
			case HRIMGARD -> new Palette(0xFAFEFF, 0xB4E2FF, 0x5C9CDC);
			case NIHILEX -> new Palette(0xF2DCFF, 0x8A3AE4, 0x240C42);
			case MORROWICK -> new Palette(0xFFF4C0, 0xFFB03C, 0x6A3410);
			case CALLIGRAVE -> new Palette(0xFFFFFF, 0xE8E2D0, 0x3A3842);
			case CERVANE -> new Palette(0xE8FBFF, 0x6FC8FF, 0x2A5C9C);
			case MOURNHILD -> new Palette(0xE6FFF8, 0x9FC8C0, 0x3A5A56);
			case TZAKURU -> new Palette(0xF0FFD8, 0x6CD87C, 0x1F6644);
			case SKAELOR -> new Palette(0xFFFFFF, 0xD8ECFF, 0x5C94C0);
			case HOROLITH -> new Palette(0xFFFFFF, 0xFFD070, 0x7C4420);
			case VIPRESSA -> new Palette(0xF0FFC0, 0x9CE04C, 0x2B652C);
			case ROSMARROW -> new Palette(0xFFD8D8, 0xFF4058, 0x6C1020);
			case LETHEWYN -> new Palette(0xE8FFFC, 0x40E0D8, 0x12444C);
			case VHOOR -> new Palette(0xFFFFFF, 0xB8B4D0, 0x3C3A4C);
			case ORREVANE -> new Palette(0xFFFDF0, 0xFFB040, 0x7A2A10);
			case SAINT -> new Palette(0xFFFFFF, 0x9FD4FF, 0x24346E);
			case HERALD -> new Palette(0xFFFFFF, 0xFFE49A, 0x2C2A60);
			case VATMOTHER -> new Palette(0xF4FFC8, 0x7CE048, 0x1C5A20);
			case ACHROMA -> new Palette(0xFFFFFF, 0xA8E8FF, 0x4C6E9C);
			case MORTHANE -> new Palette(0xFFF4DC, 0xC8A878, 0x4A3828);
			case PYRRHEX -> new Palette(0xFFF6C0, 0xFF7A28, 0x7A1C08);
			case NADIRRA -> new Palette(0xFFE4DC, 0xF04058, 0x6A0E24);
		};
	}

	/** The storm of the overload hangs this high. */
	private static final float CLOUDS = 30;
	private static final int CLOUD = 0x17141F;
	private static final int BLACK = 0x07040C;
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
		state.style = effect.style();
		state.colors = state.style == BossKind.CALLIGRAVE && state.kind == BossEffect.Kind.SPIT ? INK : palette(state.style);
		state.sun = effect.style() == BossKind.SOLARETH;
		state.bog = effect.style() == BossKind.GULGRATH || effect.style() == BossKind.KARKATHEL;
		state.harmless = effect.harmless();
		state.age = effect.tickCount + partialTick;
		state.delay = effect.delay();
		state.size = effect.size();
		state.length = effect.length();
		state.pitch = effect.extra() * Mth.DEG_TO_RAD;
		state.burst = effect.burst();
		state.seed = state.kind == BossEffect.Kind.TEMPEST ? effect.stormSeed() : effect.getId() * 31;
		state.own = effect.extra() == 1 || state.kind == BossEffect.Kind.RING && effect.extra() == 2;
		state.reachBack = effect.extra();
		float yaw = effect.yaw();
		if (state.kind == BossEffect.Kind.BEAM) {
			yaw = effect.beamYaw(state.age);
			state.mouthX = (float) EffectMath.mouthX(yaw, effect.beamMiddle());
			state.mouthZ = (float) EffectMath.mouthZ(yaw, effect.beamMiddle());
			state.reach = state.age >= state.delay ? effect.beamReach(yaw) : 0;
		}
		if (state.kind == BossEffect.Kind.JET) {
			yaw = effect.beamYaw(state.age);
			state.reach = state.age >= state.delay ? effect.jetReach(yaw) : 0;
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
		state.eyeX = (float) (camera.pos.x - state.x);
		state.eyeZ = (float) (camera.pos.z - state.z);
		if (warning) {
			collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, buffer) -> warn(state, new Brush(p.pose(), buffer, Pass.WARNING, 1, state.colors.core)));
		}
		boolean stays = switch (state.kind) {
			case BEAM, JET, PROP, HERD, FEATHER, PILLAR, SPIT, TEMPEST -> true;
			case CIRCLE, LINE, RING, DONUT, NOVA -> false;
		};
		boolean over = !stays && state.age - state.delay > BossEffect.BLAST_TICKS;
		if (!warning && !over || state.kind == BossEffect.Kind.SPIT || state.kind == BossEffect.Kind.NOVA && !over || state.kind == BossEffect.Kind.BEAM || state.kind == BossEffect.Kind.JET) {
			float dim = warning ? 1 : dim(state, camera.pos);
			collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (p, buffer) -> strike(state, new Brush(p.pose(), buffer, Pass.PAINT, dim, state.colors.core)));
			collector.order(1).submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> strike(state, new Brush(p.pose(), buffer, Pass.LIGHT, dim, state.colors.core)));
		}
		super.submit(state, pose, collector, camera);
	}

	/** Whoever stands inside a strike must not be blinded, because the next warning is already on the floor. */
	private static float dim(State s, Vec3 eye) {
		double x = eye.x - s.x;
		double z = eye.z - s.z;
		double outside = switch (s.kind) {
			case CIRCLE, PILLAR, SPIT -> Math.hypot(x, z) - s.size;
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
	/** Only what happens above the ground, the marks on it are particles: {@link Marks}. */
	private static void warn(State s, Brush b) {
		Palette c = s.colors;
		float t = Mth.clamp(s.age / s.delay, 0, 1);
		float in = Math.min(1, s.age / 4);
		switch (s.kind) {
			case PILLAR -> {
				// A sun opens in the sky and aims with a thread of light that grows thicker.
				halo(b, s, c, in);
				b.column(0.05F + s.size * 0.07F * t * t, HALO, c.main, 0.25F + 0.5F * t);
				for (int i = 0; i < 3; i++) {
					float down = (s.age * (0.02F + 0.04F * t) + i / 3F) % 1;
					float r = s.size * (1.1F - 0.5F * down);
					b.band(r, r + 0.12F + s.size * 0.04F, HALO * (1 - down), c.main, 0.7F * in * down, 0.3F * in * down);
				}
			}
			case CIRCLE -> {
				float left = s.delay - s.age;
				if (s.style == BossKind.NIHILEX && s.size < 5 && !s.harmless && left < 9) {
					hand(b, s, left * left * 0.3F, Math.min(1, (9 - left) / 3));
				}
			}
			default -> { }
		}
	}

	// ---- strikes ----
	private static void strike(State s, Brush b) {
		Palette c = s.colors;
		float after = s.age - s.delay;
		float t = Mth.clamp(after / BossEffect.STRIKE_TICKS, 0, 1);
		float fade = (1 - t) * (1 - t);
		// Changes a few times per tick, so that lightning and fire flicker.
		int flicker = s.seed + (int) (s.age * 0.8F);
		if (s.bog && !s.harmless && after >= 0) {
			if (s.kind == BossEffect.Kind.CIRCLE || s.kind == BossEffect.Kind.RING && !s.own) {
				splash(b, s.kind == BossEffect.Kind.RING ? 4.5F : s.size, after, s.seed, c);
			}
		} else if (!s.harmless && after >= 0) {
			switch (s.kind) {
				case CIRCLE -> blast(b, s.size > 8 ? 5 : s.size, s.size <= 8, after, s.seed, c);
				case RING -> {
					if (!s.own) {
						blast(b, 5, true, after, s.seed, c);
					}
				}
				case PILLAR -> {
					if (after < BossEffect.BLAST_TICKS) {
						blast(b, s.size, true, after, s.seed, c);
					}
				}
				case NOVA -> blast(b, 13, true, after, s.seed, c);
				default -> { }
			}
		}
		if (!s.harmless && after >= 0) {
			grow(s, b, c, after);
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
				} else if (s.bog) {
					b.curtain(s.size * (0.5F + 0.5F * Math.min(1, after / 3)), 4 * (1 - t), c.main, 0.8F * fade);
				} else if (s.sun) {
					float grow = Math.min(1, after / 2);
					b.column(s.size * 0.95F * (1 - t * 0.3F), 34 * grow, c.edge, 0.4F * fade);
					b.column(s.size * 0.62F * (1 - t * 0.5F), 38 * grow, c.main, 0.55F * fade);
					b.column(s.size * 0.3F * (1 - t * 0.8F), 42 * grow, c.core, 0.95F * fade);
				} else if (s.style == BossKind.CINDRAK) {
					b.column(s.size * 0.9F * (1 - t * 0.3F), 9 * Math.min(1, after / 2), c.edge, 0.6F * fade);
					b.column(s.size * 0.6F * (1 - t * 0.5F), 13 * Math.min(1, after / 2), c.main, 0.7F * fade);
					b.column(s.size * 0.25F * (1 - t), 15 * Math.min(1, after / 2), c.core, 0.9F * fade);
				} else if (s.style != BossKind.NOCTYRR) {
					b.curtain(s.size * (0.5F + 0.5F * Math.min(1, after / 3)), 5 * (1 - t), c.main, 0.7F * fade);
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
				int count = s.sun ? 14 : s.style == BossKind.NOCTYRR ? 34 : 0;
				for (int i = 0; i < count; i++) {
					float a = TAU * (i + noise(s.seed, i)) / count;
					float r = Mth.lerp(noise(s.seed, i + 40), s.size, Math.min(44, s.length));
					float x = Mth.cos(a) * r;
					float z = Mth.sin(a) * r;
					if (s.sun) {
						b.at(x, z).column(0.7F * (1 - t), 14, c.core, 0.8F * fade);
						b.at(0, 0);
					} else {
						b.bolt(x + noise(flicker, i) * 6 - 3, CLOUDS, z + noise(flicker, i + 20) * 6 - 3, x, 0, z, 7, 1.5F, 0.2F, flicker + i * 7, c, fade);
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
				if (s.sun || s.style == BossKind.PRISMARA) {
					// The ray between two pillars of a constellation.
					float y = 1.4F;
					float in = Math.min(1, after / 1.5F);
					b.tube(0, y, 0, half * 0.9F, ex * in, y, ez * in, half * 0.9F, c.edge, 0.35F * fade, 0.35F * fade);
					b.tube(0, y, 0, half * 0.55F, ex * in, y, ez * in, half * 0.55F, c.main, 0.6F * fade, 0.6F * fade);
					b.tube(0, y, 0, half * 0.25F, ex * in, y, ez * in, half * 0.25F, c.core, fade, fade);
					for (float side : new float[] {-half * 0.6F, 0, half * 0.6F}) {
						b.fence(s.yaw, s.length, side, side == 0 ? 6 : 3.5F, side == 0 ? c.core : c.edge, 0.7F * fade, flicker);
					}
				} else if (s.style == BossKind.NOCTYRR) {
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
			case PILLAR -> pillar(s, b, c, after);
			case TEMPEST -> tempest(s, b, c, flicker);
			case NOVA -> nova(s, b, c, after);
			case SPIT -> spit(s, b, c, after);
			case JET -> jet(s, b, c, after, flicker);
			case PROP -> prop(s, b, c);
			case HERD -> herd(s, b, c, after);
		}
	}

	/** What shoots out of the ground: roots, crystals, bones, ice, or rings of sound. Stays a moment longer than the flash. */
	private static void grow(State s, Brush b, Palette c, float after) {
		boolean circle = s.kind == BossEffect.Kind.CIRCLE;
		boolean spikes = switch (s.style) {
			case MYCELIA, PRISMARA, OSSURON, HRIMGARD, CERVANE -> true;
			default -> false;
		};
		float out = Math.min(1, (after + 0.5F) / 2.5F) * (1 - Mth.clamp((after - 14) / 10, 0, 1));
		if (spikes && out > 0) {
			if (circle && (!s.own || s.style == BossKind.PRISMARA || s.style == BossKind.HRIMGARD)) {
				int count = Mth.clamp((int) (s.size * 4), 7, 40);
				for (int i = 0; i < count; i++) {
					float a = i * 2.4F + noise(s.seed, i);
					float r = s.size * 0.92F * Mth.sqrt((i + 0.4F) / count);
					// The middle one is the largest, those at the edge lean outwards.
					float high = (s.size > 6 ? 3 : 1.1F + s.size * 0.55F) * (1.25F - 0.6F * r / s.size) * (0.7F + 0.6F * noise(s.seed, i + 30)) * out;
					b.thorn(Mth.cos(a) * r, Mth.sin(a) * r, Mth.cos(a) * r / s.size * 0.5F, Mth.sin(a) * r / s.size * 0.5F, 0.16F + high * 0.13F, high, c);
				}
			} else if (s.kind == BossEffect.Kind.LINE && (s.style == BossKind.MYCELIA || s.style == BossKind.CERVANE || s.style == BossKind.TZAKURU)) {
				float x = -Mth.sin(s.yaw);
				float z = Mth.cos(s.yaw);
				int count = (int) (s.length * 1.3F);
				for (int i = 0; i < count; i++) {
					float along = s.length * (i + 0.5F) / count;
					float side = (noise(s.seed, i) - 0.5F) * s.size * 0.9F;
					float high = (1.6F + 1.9F * noise(s.seed, i + 50)) * out;
					b.thorn(x * along + z * side, z * along - x * side, z * side * 0.35F + x * 0.2F, -x * side * 0.35F + z * 0.2F, 0.32F, high, c);
				}
			} else if (s.kind == BossEffect.Kind.DONUT) {
				int count = 90;
				float outer = Math.min(40, s.length);
				for (int i = 0; i < count; i++) {
					float a = i * 2.4F;
					float r = Mth.sqrt(Mth.lerp((i + 0.5F) / count, s.size * s.size, outer * outer));
					b.thorn(Mth.cos(a) * r, Mth.sin(a) * r, Mth.cos(a) * 0.3F, Mth.sin(a) * 0.3F, 0.5F, (1.8F + 2.4F * noise(s.seed, i)) * out, c);
				}
			}
		}
		if (s.style == BossKind.VESPERGONG && circle && after < 14) {
			for (int i = 0; i < 4; i++) {
				float t = Mth.clamp((after - i * 1.6F) / 8, 0, 1);
				float r = s.size * (0.35F + 0.65F * t);
				b.band(r - 0.35F, r, 0.3F + i * 1.1F * t, i % 2 == 0 ? c.core : c.main, 0, 0.9F * (1 - t) * Math.min(1, t * 6));
			}
		}
		if (s.style == BossKind.NIHILEX && after < 24) {
			float fade = 1 - Mth.clamp((after - 8) / 14, 0, 1);
			if (circle && s.size < 5) {
				hand(b, s, 0, fade);
			} else if (circle || s.kind == BossEffect.Kind.DONUT) {
				float inner = circle ? 0 : s.size;
				float outer = Math.min(circle ? s.size : s.length, 40);
				for (int i = 0; i < 40; i++) {
					float a = i * 2.4F;
					float r = Mth.sqrt(Mth.lerp((i + 0.5F) / 40, inner * inner, outer * outer));
					b.at(Mth.cos(a) * r, Mth.sin(a) * r).column(0.55F * fade, (5 + 6 * noise(s.seed, i)) * Math.min(1, after / 3), i % 3 == 0 ? c.main : BLACK, 0.85F * fade);
				}
				b.at(0, 0);
			}
		}
	}

	/** A black hand that comes down with spread fingers. {@code up}: how far it still has to fall. */
	private static void hand(Brush b, State s, float up, float alpha) {
		float big = s.size / 3.4F;
		b.sphere(0, up + 1.5F * big, 0, 1.25F * big, BLACK, 0.95F * alpha, 10);
		b.sphere(0, up + 1.5F * big, 0, 1.4F * big, s.colors.main, 0.3F * alpha, 10);
		b.tube(0, up + 2 * big, 0, 0.7F * big, 0, up + 7 * big, 0, 0.25F * big, BLACK, 0.95F * alpha, 0);
		for (int i = 0; i < 5; i++) {
			float a = s.yaw + s.seed + (i == 0 ? 2.6F : (i - 2.5F) * 0.55F);
			float x = Mth.cos(a);
			float z = Mth.sin(a);
			float far = (i == 0 ? 2.1F : 2.9F) * big;
			b.tube(x * big, up + 1.6F * big, z * big, 0.34F * big, x * far * 0.8F, up + 1.7F * big, z * far * 0.8F, 0.27F * big, BLACK, 0.95F * alpha, 0.95F * alpha);
			b.tube(x * far * 0.8F, up + 1.7F * big, z * far * 0.8F, 0.27F * big, x * far, up, z * far, 0.05F, i % 2 == 0 ? s.colors.main : BLACK, 0.95F * alpha, 0.95F * alpha);
		}
	}

	private static final float ALONG = 0.95F;

	/** Fire, water, frost or a look: out of the mouth down to the ground and then along it. */
	private static void jet(State s, Brush b, Palette c, float after, int flicker) {
		EffectMath.Jet jet = EffectMath.jet(s.style);
		float x = -Mth.sin(s.yaw);
		float z = Mth.cos(s.yaw);
		float near = (float) jet.near();
		float up = (float) jet.up();
		if (after < 0) {
			float t = Mth.clamp(s.age / s.delay, 0, 1);
			// In front of the mouth, which looks towards the beginning of the sweep.
			b.sphere(x * near, up, z * near, (0.2F + 0.75F * t) * (1 + 0.12F * Mth.sin(s.age * 2)), c.main, 0.6F * t, 8);
			b.sphere(x * near, up, z * near, 0.1F + 0.45F * t, c.core, 0.8F * t, 8);
			for (int i = 0; i < 9; i++) {
				float in = 1 - (s.age * 0.07F + noise(s.seed, i)) % 1;
				float a = noise(s.seed, i + 10) * TAU;
				float r = 0.6F + 2.6F * in;
				b.sphere(x * near + Mth.cos(a) * r, up + (noise(s.seed, i + 20) - 0.5F) * 3 * in, z * near + Mth.sin(a) * r, 0.11F, c.main, (1 - in) * t, 5);
			}
			return;
		}
		float open = Math.min(1, after / 3) * Math.min(1, Math.max(0, s.length - after) / 3);
		float end = (float) s.reach;
		boolean cloud = jet.spread() > 0.05;
		int parts = 12;
		int[] colors = {s.style == BossKind.NIHILEX ? BLACK : c.edge, c.main, c.core};
		for (int layer = 0; layer < 3; layer++) {
			float thick = (layer == 0 ? 1 : layer == 1 ? 0.68F : 0.32F) * open * (cloud ? 0.55F : 1);
			float alpha = (layer == 2 ? 0.9F : 0.5F) * (cloud ? 0.55F : 1);
			for (int i = 0; i < parts; i++) {
				float a = Mth.lerp(i / (float) parts, near, end);
				float e = Mth.lerp((i + 1F) / parts, near, end);
				float ra = (float) (jet.half() + jet.spread() * a) * thick * (0.85F + 0.3F * noise(flicker + i, layer));
				float re = (float) (jet.half() + jet.spread() * e) * thick * (0.85F + 0.3F * noise(flicker + i + 1, layer));
				float far = cloud ? 1 - i / (float) parts * 0.8F : 1;
				b.tube(x * a, height(a - near, up), z * a, ra, x * e, height(e - near, up), z * e, re, colors[layer], alpha * far, alpha * far);
			}
		}
		if (cloud) {
			// Puffs that fly outwards, grow and cool down.
			for (int i = 0; i < 64; i++) {
				float k = (s.age * 0.075F + noise(s.seed, i)) % 1;
				float at = Mth.lerp(k, near, end);
				float wide = (float) (jet.half() + jet.spread() * at);
				float side = (noise(s.seed, i + 70) - 0.5F) * 1.5F * wide;
				float r = (0.25F + wide * 0.34F) * (0.8F + 0.4F * noise(s.seed, i + 140)) * open;
				int color = s.style == BossKind.CINDRAK ? k < 0.5F ? blend(c.main, c.edge, k * 2) : blend(c.edge, SMOKE, k * 2 - 1) : blend(c.edge, c.main, k);
				b.sphere(x * at + z * side, height(at - near, up) + (noise(s.seed, i + 210) - 0.3F) * wide * 0.7F, z * at - x * side, r, i % 6 == 0 ? c.core : color, (i % 6 == 0 ? 0.5F : 0.6F) * (1 - k * k) * open, 7);
			}
		} else {
			for (int i = 0; i < 22; i++) {
				float at = Mth.lerp(noise(flicker, i + 30), near + 5, end);
				float side = (noise(flicker, i + 50) - 0.5F) * 2.4F;
				if (s.style == BossKind.KARKATHEL) {
					b.sphere(x * at + z * side, 0.3F + 1.9F * noise(flicker, i + 70), z * at - x * side, 0.12F + 0.14F * noise(flicker, i + 90), i % 3 == 0 ? c.core : c.main, 0.8F * open, 5);
				} else {
					b.flame(x * at + z * side, 0, z * at - x * side, 0.3F, 1.5F + 3 * noise(flicker, i + 70), i % 3 == 0 ? c.main : BLACK, 0.8F * open);
				}
			}
		}
		// Where it meets the end of its way.
		b.at(x * end, z * end).band(0, 1.6F + 0.4F * noise(flicker, 9), FLOOR + 0.02F, c.main, 0.7F * open, 0);
		b.at(0, 0);
	}

	private static float height(float along, float up) {
		float t = Mth.clamp(along / (float) EffectMath.JET_FLOOR, 0, 1);
		return Mth.lerp(t, up, ALONG);
	}

	private static final int HERD_SIZE = 4;

	/** Ghosts of deer, one behind the other, that jump along their lane. */
	private static void herd(State s, Brush b, Palette c, float after) {
		float speed = (s.length + BossEffect.HERD_DEPTH) / Math.max(1, s.reachBack);
		for (int i = 0; i < HERD_SIZE; i++) {
			float along = after * speed - 1.5F - i * (BossEffect.HERD_DEPTH - 3) / (HERD_SIZE - 1);
			float seen = Mth.clamp(Math.min(along, s.length - along) / 4, 0, 1);
			if (seen > 0) {
				float side = (i % 2 == 0 ? 1 : -1) * s.size * (0.14F + 0.14F * noise(s.seed, i));
				deer(b, s.yaw, along, side, 1.15F + 0.35F * noise(s.seed, i + 9), along * 0.42F + i * 1.9F, c, 0.8F * seen);
			}
		}
	}

	/** @param along and {@code side}: its place in the direction of {@code yaw} */
	private static void deer(Brush b, float yaw, float along, float side, float size, float step, Palette c, float alpha) {
		float fx = -Mth.sin(yaw);
		float fz = Mth.cos(yaw);
		float up = 0.35F * Math.max(0, Mth.sin(step));
		float tilt = 0.16F * Mth.cos(step);
		// from forward, up, right, thickness to forward, up, right, thickness
		float[][] bones = {{-0.95F, 1.5F - tilt, 0, 0.36F, 0.85F, 1.55F + tilt, 0, 0.44F}, {0.75F, 1.65F + tilt, 0, 0.32F, 1.35F, 2.45F + tilt, 0, 0.2F}, {1.25F, 2.5F + tilt, 0, 0.23F, 1.95F, 2.3F + tilt, 0, 0.13F},
				{1.25F, 2.6F + tilt, 0.1F, 0.07F, 0.95F, 3.3F + tilt, 0.55F, 0.06F}, {0.95F, 3.3F + tilt, 0.55F, 0.06F, 1.3F, 3.95F + tilt, 0.7F, 0.02F}, {1.1F, 2.95F + tilt, 0.32F, 0.05F, 1.65F, 3.4F + tilt, 0.45F, 0.02F},
				{1.25F, 2.6F + tilt, -0.1F, 0.07F, 0.95F, 3.3F + tilt, -0.55F, 0.06F}, {0.95F, 3.3F + tilt, -0.55F, 0.06F, 1.3F, 3.95F + tilt, -0.7F, 0.02F}, {1.1F, 2.95F + tilt, -0.32F, 0.05F, 1.65F, 3.4F + tilt, -0.45F, 0.02F},
				leg(0.65F, 1.35F + tilt, 0.24F, step), leg(0.65F, 1.35F + tilt, -0.24F, step + 0.5F), leg(-0.75F, 1.35F - tilt, 0.24F, step + 2.9F), leg(-0.75F, 1.35F - tilt, -0.24F, step + 3.4F)};
		for (int i = 0; i < bones.length; i++) {
			float[] k = bones[i];
			float a = along + k[0] * size;
			float e = along + k[4] * size;
			float ra = side + k[2] * size;
			float re = side + k[6] * size;
			b.tube(fx * a - fz * ra, (k[1] + up) * size, fz * a + fx * ra, k[3] * size, fx * e - fz * re, (k[5] + up) * size, fz * e + fx * re, k[7] * size, i > 2 && i < 9 ? c.core : c.main, alpha, alpha * (i > 8 ? 0.25F : 0.9F));
		}
	}

	private static float[] leg(float forward, float up, float side, float step) {
		float swing = Mth.cos(step);
		return new float[] {forward, up, side, 0.16F, forward + swing * 0.85F, Math.max(0.02F, 0.3F - 0.3F * Math.abs(swing)), side, 0.07F};
	}

	/** A mirror out of crystal, or the shadow of somebody. */
	private static void prop(State s, Brush b, Palette c) {
		float in = Math.min(1, s.age / 6) * Mth.clamp((s.length - s.age) / 6, 0, 1);
		if (s.reachBack == 1) {
			float sway = 0.12F * Mth.sin(s.age * 0.5F);
			b.band(0, 1.3F, FLOOR + 0.03F, BLACK, 0.9F * in, 0.2F * in);
			for (int side = -1; side <= 1; side += 2) {
				b.tube(side * 0.16F, 0, 0, 0.13F, side * 0.14F, 0.75F, 0, 0.15F, BLACK, 0.95F * in, 0.95F * in);
				b.tube(side * 0.32F, 1.35F, 0, 0.12F, side * 0.45F, 0.65F, sway, 0.09F, BLACK, 0.95F * in, 0.95F * in);
			}
			b.tube(0, 0.7F, 0, 0.27F, 0, 1.45F, 0, 0.3F, BLACK, 0.95F * in, 0.95F * in);
			b.sphere(0, 1.7F, 0, 0.29F, BLACK, 0.95F * in, 8);
			b.sphere(0, 1.7F, 0.2F, 0.13F, c.core, 0.7F * in, 6);
			b.ribbon(0.75F, s.age * 0.35F, 2.6F, 0.3F, c.main, 0.8F * in);
			return;
		}
		if (s.reachBack >= 2) {
			lamp(s, b, c, in);
			return;
		}
		float y = 1.9F + 0.15F * Mth.sin(s.age * 0.12F);
		float turn = s.seed + s.age * 0.05F;
		float wx = Mth.cos(turn);
		float wz = Mth.sin(turn);
		for (int i = 0; i < 2; i++) {
			// Two faces of a flat diamond, with an edge of light.
			float d = i == 0 ? 0.14F : -0.14F;
			b.quad(-wz * d, y + 2 * in, wx * d, c.main, 0.75F * in, wx * 1.05F, y, wz * 1.05F, c.edge, 0.9F * in, -wz * d, y - 2 * in, wx * d, c.main, 0.75F * in, -wx * 1.05F, y, -wz * 1.05F, c.edge, 0.9F * in);
		}
		b.quad(-wx * 0.12F, y + 1.6F * in, -wz * 0.12F, c.core, 0.8F * in, wx * 0.3F, y + 0.5F, wz * 0.3F, c.core, 0.7F * in, wx * 0.1F, y - 1.6F * in, wz * 0.1F, c.core, 0.1F, -wx * 0.35F, y - 0.4F, -wz * 0.35F, c.core, 0.4F * in);
		b.band(0.8F, 1.1F, FLOOR + 0.03F, c.main, 0.2F * in, 0.8F * in);
		b.star(1.5F, FLOOR + 0.05F, 6, -turn, c.edge, 0.7F * in);
	}

	/** One of Morrowick's five lights. 2 burns steadily, all others flicker, each in its own time. */
	private static void lamp(State s, Brush b, Palette c, float in) {
		float beat = (s.age + s.reachBack * 11) % (26 + s.reachBack * 3);
		float on = s.reachBack > 2 && (beat < 3 || beat > 6 && beat < 8) ? 0.12F : 1;
		float bob = 2.2F + 0.1F * Mth.sin(s.age * 0.1F + s.reachBack);
		b.sphere(0, bob, 0, 0.55F, c.core, 0.95F * in * on, 10);
		b.sphere(0, bob, 0, 0.95F, c.main, 0.45F * in * on, 10);
		b.sphere(0, bob, 0, 1.7F, c.main, 0.16F * in * on, 10);
		for (int i = 0; i < 4; i++) {
			float a = TAU * (i + 0.5F) / 4;
			b.tube(Mth.cos(a) * 1.0F, bob - 1.2F, Mth.sin(a) * 1.0F, 0.09F, Mth.cos(a) * 1.0F, bob + 1.2F, Mth.sin(a) * 1.0F, 0.09F, BLACK, 0.95F * in, 0.95F * in);
		}
		b.band(0, 4.5F, FLOOR + 0.03F, c.main, 0.35F * in * on, 0);
	}

	/** Mud that shoots up, spreads and falls back in heavy drops. */
	private static void splash(Brush b, float size, float after, int seed, Palette c) {
		float t = after / 22;
		if (t >= 1) {
			return;
		}
		float fade = Math.min(1, (1 - t) * 2);
		b.curtain(size * (0.45F + 0.55F * slow(t)), size * 0.75F * 4 * t * (1 - t) + 0.3F, c.main, 0.75F * (1 - t));
		b.curtain(size * (0.3F + 0.5F * slow(t)), size * 1.1F * 4 * t * (1 - t), c.edge, 0.7F * (1 - t));
		b.band(0, size * (0.6F + 0.4F * slow(t)), FLOOR + 0.03F, c.edge, 0.7F * fade, 0.2F * fade);
		for (int i = 0; i < 26; i++) {
			float a = TAU * (i + noise(seed, i)) / 26;
			float out = size * (0.25F + (0.5F + 0.6F * noise(seed, i + 30)) * t);
			float up = size * (0.7F + 1.5F * noise(seed, i + 60)) * 4 * t * (1 - t);
			float radius = size * (0.05F + 0.07F * noise(seed, i + 90)) * (1 - 0.4F * t);
			b.sphere(Mth.cos(a) * out, up, Mth.sin(a) * out, radius, i % 6 == 0 ? c.core : i % 2 == 0 ? c.main : c.edge, i % 6 == 0 ? 0.5F * fade : 0.95F * fade, 6);
		}
	}

	/** A lump of mud in a high arc with a tail of drops, afterwards a puddle that bubbles. */
	private static void spit(State s, Brush b, Palette c, float after) {
		if (after < 0) {
			for (int i = 6; i >= 0; i--) {
				float age = s.age - i * 0.8F;
				if (age < 0) {
					continue;
				}
				double t = age / s.delay;
				float back = s.reachBack * (float) (1 - t);
				float x = Mth.sin(s.yaw) * back;
				float z = -Mth.cos(s.yaw) * back;
				float y = (float) EffectMath.spitHeight(t, s.reachBack, EffectMath.spitUp(s.style));
				float radius = (i == 0 ? 0.75F : 0.5F - i * 0.06F) * (0.9F + 0.15F * Mth.sin(s.age * 1.6F + i));
				b.sphere(x, y, z, radius, i % 2 == 0 ? c.edge : c.main, 1, 10);
				if (i == 0) {
					b.sphere(x, y + 0.14F, z, radius * 0.85F, c.main, 1, 10);
					if (s.style != BossKind.GULGRATH) {
						b.sphere(x, y, z, radius * 1.15F, c.core, 0.35F, 10);
					}
				}
			}
			return;
		}
		if (after < 22) {
			splash(b, s.size * 0.8F, after, s.seed, c);
		}
		float left = Mth.clamp((s.length - after) / 20, 0, 1) * Math.min(1, after / 4);
		b.band(0, s.size, FLOOR + 0.02F, c.edge, 0.62F * left, 0.5F * left);
		b.band(s.size * 0.86F, s.size, FLOOR + 0.03F, c.main, 0.2F * left, 0.6F * left);
		if (s.style == BossKind.PRISMARA) {
			// A net instead of bubbles.
			for (int i = 0; i < 4; i++) {
				float r = s.size * (0.25F + 0.24F * i);
				b.band(r - 0.09F, r, FLOOR + 0.05F, c.core, 0.55F * left, 0.55F * left);
			}
			for (int i = 0; i < 10; i++) {
				float a = TAU * i / 10;
				b.strip(a, 0, s.size, -0.05F, 0.05F, c.core, 0.6F * left);
			}
			return;
		}
		if (s.style == BossKind.CINDRAK) {
			for (int i = 0; i < 6; i++) {
				float a = i * 2.4F + s.seed;
				float r = s.size * 0.75F * noise(s.seed, i);
				b.flame(Mth.cos(a) * r, 0, Mth.sin(a) * r, 0.4F, 0.8F + 0.8F * noise(s.seed + (int) (s.age / 2), i), i % 2 == 0 ? c.main : c.edge, 0.9F * left);
			}
		}
		for (int i = 0; i < 7; i++) {
			float t = (s.age * 0.035F + noise(s.seed, i)) % 1;
			int turn = (int) (s.age * 0.035F + noise(s.seed, i));
			float a = TAU * noise(s.seed + turn, i + 20);
			float r = s.size * 0.8F * Mth.sqrt(noise(s.seed + turn, i + 40));
			b.sphere(Mth.cos(a) * r, 0.02F, Mth.sin(a) * r, 0.05F + 0.3F * t, c.main, 0.9F * left * (1 - t * t), 8);
		}
	}

	private static final float HALO = 24;

	/** The sun in the sky from which a pillar of light comes. */
	private static void halo(Brush b, State s, Palette c, float in) {
		float r = s.size * (0.6F + 0.5F * in);
		b.band(r * 0.8F, r, HALO, c.main, 0.9F * in, 0.6F * in);
		b.band(0, r * 0.45F, HALO + 0.1F, c.core, 0.9F * in, 0.3F * in);
		b.star(r * 1.7F, HALO + 0.2F, 12, s.age * 0.06F, c.main, 0.75F * in);
		b.star(r * 1.2F, HALO + 0.3F, 6, -s.age * 0.1F, c.edge, 0.8F * in);
	}

	/** Comes down from its sun, then stays as a turning column of light with rings and shards around it, and bursts. */
	private static void pillar(State s, Brush b, Palette c, float after) {
		float gone = Mth.clamp((after - s.length) / 9, 0, 1);
		if (gone >= 1) {
			return;
		}
		float left = 1 - gone;
		float r = s.size * Mth.lerp(slow(Math.min(1, after / 8)), 1.05F, 0.6F) * (1 + 0.05F * Mth.sin(s.age * 1.7F)) * left;
		float bright = Math.max(0.55F, 1 - after / 10) * left;
		boolean great = s.size > 5;
		float height = great ? 60 : 44;
		b.column(r, height, c.edge, 0.42F * bright);
		b.column(r * 0.66F, height, c.main, 0.6F * bright);
		b.column(r * 0.3F, height, c.core, 0.95F * bright);
		halo(b, s, c, left);
		// The sign on the ground stays as long as the light.
		b.star(s.size * (1 + 0.4F * gone), FLOOR + 0.06F, 8, s.age * 0.05F, c.main, 0.8F * left);
		b.star(s.size * 0.7F, FLOOR + 0.08F, 8, -s.age * 0.08F, c.core, 0.8F * left);
		b.band(s.size * 0.93F, s.size, FLOOR + 0.05F, c.edge, 0.7F * left, 0.4F * left);
		// Two ribbons wind up around it.
		for (int side = 0; side < (great ? 3 : 2); side++) {
			float from = TAU * side / (great ? 3 : 2) + s.age * 0.3F;
			b.ribbon(r * 1.25F + 0.2F, from, 26, great ? 1.8F : 0.9F, side == 0 ? c.core : c.main, 0.85F * left);
		}
		// Rings of light run down from the sun.
		for (int i = 0; i < 4; i++) {
			float down = (after * 0.045F + i / 4F) % 1;
			float ring = r * 1.35F + 0.5F;
			b.band(ring, ring + 0.2F + s.size * 0.05F, HALO * (1 - down), c.main, 0.85F * left * Math.min(1, down * 4), 0.2F * left);
		}
		for (int i = 0; i < (great ? 9 : 5); i++) {
			float a = TAU * i / (great ? 9 : 5) - s.age * 0.12F;
			float out = s.size * (0.95F + 1.6F * gone) ;
			float y = 2.2F + 0.7F * Mth.sin(s.age * 0.2F + i * 1.9F) + gone * 3;
			float big = (great ? 0.55F : 0.3F) * left;
			b.flame(Mth.cos(a) * out, y, Mth.sin(a) * out, big, big * 4, i % 2 == 0 ? c.core : c.main, 0.95F * left);
			b.flame(Mth.cos(a) * out, y, Mth.sin(a) * out, big, -big * 4, i % 2 == 0 ? c.core : c.main, 0.95F * left);
		}
		if (gone > 0) {
			b.sphere(0, 1.5F, 0, s.size * (0.4F + 0.6F * gone), c.core, 0.5F * left * left, 12);
		}
	}

	/** Clouds that turn above the arena, lightning between them, and all the bolts that strike the ground. */
	private static void tempest(State s, Brush b, Palette c, int flicker) {
		float in = Math.min(1, s.age / 14) * Mth.clamp((s.length + 10 - s.age) / 10, 0, 1);
		float rage = Mth.clamp(s.age / s.length, 0, 1);
		for (int i = 0; i < 42; i++) {
			int ring = i % 3;
			float r = s.size * (0.25F + 0.32F * ring) * (0.9F + 0.2F * noise(s.seed, i));
			float a = TAU * (i / 3) / 14 + ring * 0.7F + s.age * (0.03F - 0.008F * ring);
			float lit = noise(flicker / 2, i) > 0.93F - 0.12F * rage ? 1 : 0;
			b.sphere(Mth.cos(a) * r, CLOUDS + 1 + 3 * noise(s.seed, i + 50) + ring, Mth.sin(a) * r, 4.5F + 3 * noise(s.seed, i + 100), blend(CLOUD, c.edge, 0.55F * lit), 0.5F * in, 8);
		}
		// Lightning that crawls through the clouds.
		for (int i = 0; i < 4 + (int) (6 * rage); i++) {
			float a = noise(flicker / 2, i + 60) * TAU;
			float z = a + 0.5F + noise(flicker / 2, i + 80) * 0.8F;
			float r = s.size * (0.2F + 0.7F * noise(flicker / 2, i + 100));
			b.bolt(Mth.cos(a) * r, CLOUDS - 2, Mth.sin(a) * r, Mth.cos(z) * r, CLOUDS - 3, Mth.sin(z) * r, 6, 1.8F, 0.13F, flicker + i * 5, c, 0.8F * in);
		}
		// The dragon in the middle draws the storm to itself and lets it out over the floor.
		for (int i = 0; i < 4; i++) {
			if (noise(flicker, i + 130) < 0.65F) {
				float a = TAU * noise(flicker, i + 140);
				b.bolt(Mth.cos(a) * 9, CLOUDS - 2, Mth.sin(a) * 9, Mth.cos(a) * 1.5F, 13, Mth.sin(a) * 1.5F, 7, 1.6F, 0.24F, flicker + i * 13, c, 0.85F * in);
				b.bolt(Mth.cos(a) * 2, 9, Mth.sin(a) * 2, Mth.cos(a + 0.6F) * 9.5F, 0.3F, Mth.sin(a + 0.6F) * 9.5F, 5, 0.9F, 0.12F, flicker + i * 17, c, 0.8F * in);
			}
		}
		for (int n = 0; n < EffectMath.TEMPEST_BOLTS; n++) {
			float after = s.age - EffectMath.tempestTick(n, s.length);
			if (after < -EffectMath.TEMPEST_WARNING || after > 7) {
				continue;
			}
			float x = (float) EffectMath.tempestX(s.seed, n, s.size);
			float z = (float) EffectMath.tempestZ(s.seed, n, s.size);
			float hit = (float) EffectMath.TEMPEST_HIT;
			b.at(x, z);
			if (after < 0) {
				if (after > -4) {
					b.bolt(0, CLOUDS, 0, 0, 0, 0, 7, 0.8F, 0.03F, s.seed + n, c, 0.6F);
				}
			} else {
				// Not into the eyes of whoever is hit.
				float near = Mth.clamp((float) Math.hypot(s.eyeX - x, s.eyeZ - z) / 6, 0.3F, 1);
				float fade = (1 - after / 7) * near;
				int shape = s.seed + n * 7 + (int) (s.age * 0.7F);
				b.bolt(noise(s.seed, n) * 10 - 5, CLOUDS, noise(s.seed, n + 400) * 10 - 5, 0, 0, 0, 9, 1.9F, 0.2F, shape, c, fade);
				for (int i = 0; i < 2; i++) {
					float a = noise(s.seed + n, i) * TAU;
					// A branch that ends in the air, and one that crawls over the ground.
					b.bolt(noise(shape, i) * 2 - 1, 15 - i * 5, noise(shape, i + 5) * 2 - 1, Mth.cos(a) * 6, 6 - i * 3, Mth.sin(a) * 6, 4, 0.9F, 0.08F, shape + i, c, 0.8F * fade);
					b.bolt(0, 0.2F, 0, Mth.cos(a + 2) * 3.2F, 0.15F, Mth.sin(a + 2) * 3.2F, 4, 0.4F, 0.06F, shape + i + 9, c, fade);
				}
				b.band(0, hit * 1.2F, FLOOR + 0.04F, c.main, 0.9F * fade, 0);
				b.sphere(0, 0.6F, 0, 0.5F + 0.25F * after, c.main, 0.5F * fade, 6);
			}
		}
		b.at(0, 0);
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

		private final int core;

		Brush(Matrix4fc pose, VertexConsumer buffer, Pass pass, float dim, int core) {
			this.core = core;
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
			boolean light = ac == core;
			if (pass == Pass.PAINT && light || pass == Pass.LIGHT && !light) {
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

		/** A flat rectangle from {@code from} to {@code to} blocks ahead. */
		void strip(float yaw, float from, float to, float left, float right, int color, float alpha) {
			float x = -Mth.sin(yaw);
			float z = Mth.cos(yaw);
			quad(x * from + z * left, FLOOR, z * from - x * left, color, alpha, x * from + z * right, FLOOR, z * from - x * right, color, alpha,
					x * to + z * right, FLOOR, z * to - x * right, color, alpha, x * to + z * left, FLOOR, z * to - x * left, color, alpha);
		}

		/** Points around a middle, as on a drawing of the sun. */
		void star(float radius, float y, int points, float turn, int color, float alpha) {
			float wide = TAU / points * 0.3F;
			for (int i = 0; i < points; i++) {
				float a = turn + TAU * i / points;
				float base = radius * 0.5F;
				quad(Mth.cos(a - wide) * base, y, Mth.sin(a - wide) * base, color, alpha, Mth.cos(a) * radius, y, Mth.sin(a) * radius, color, alpha,
						Mth.cos(a + wide) * base, y, Mth.sin(a + wide) * base, color, alpha, Mth.cos(a) * base * 0.8F, y, Mth.sin(a) * base * 0.8F, color, alpha * 0.4F);
			}
		}

		/** Winds up around a column. */
		void ribbon(float radius, float from, float height, float wide, int color, float alpha) {
			int parts = 36;
			for (int i = 0; i < parts; i++) {
				float t = (float) i / parts;
				float u = (float) (i + 1) / parts;
				float a = from + t * 9;
				float z = from + u * 9;
				quad(Mth.cos(a) * radius, t * height, Mth.sin(a) * radius, color, alpha * (1 - t), Mth.cos(z) * radius, u * height, Mth.sin(z) * radius, color, alpha * (1 - u),
						Mth.cos(z) * radius, u * height + wide, Mth.sin(z) * radius, color, alpha * (1 - u) * 0.4F, Mth.cos(a) * radius, t * height + wide, Mth.sin(a) * radius, color, alpha * (1 - t) * 0.4F);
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

		/** A four-sided spike out of the ground, its tip moved by {@code lean} for every block of height. */
		void thorn(float x, float z, float leanX, float leanZ, float half, float height, Palette c) {
			float tx = x + leanX * height;
			float tz = z + leanZ * height;
			for (int i = 0; i < 4; i++) {
				float a = TAU * i / 4 + x;
				float e = TAU * (i + 1) / 4 + x;
				int color = i % 2 == 0 ? c.main : c.edge;
				quad(x + Mth.cos(a) * half, -0.1F, z + Mth.sin(a) * half, color, 1, x + Mth.cos(e) * half, -0.1F, z + Mth.sin(e) * half, color, 1, tx, height, tz, c.main, 1, tx, height, tz, c.main, 1);
			}
			quad(x - half * 0.3F, height * 0.35F, z, c.core, 0, x + half * 0.3F, height * 0.35F, z, c.core, 0, tx, height, tz, c.core, 0.9F, tx, height, tz, c.core, 0.9F);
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
