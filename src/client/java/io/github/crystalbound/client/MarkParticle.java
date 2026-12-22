package io.github.crystalbound.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.LightCoordsUtil;

/** Moves like the particles of an ender chest, but glows, is larger and has the colour of a dragon. */
final class MarkParticle extends SingleQuadParticle {
	private final double toX;
	private final double toY;
	private final double toZ;

	MarkParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, TextureAtlasSprite sprite) {
		super(level, x + dx, y + dy, z + dz, sprite);
		toX = x;
		toY = y;
		toZ = z;
		xd = dx;
		yd = dy;
		zd = dz;
		quadSize = 0.11F + random.nextFloat() * 0.07F;
		lifetime = 12;
	}

	/** Like the original every particle is a bit lighter or darker than the others. */
	void color(int color) {
		float light = 0.75F + random.nextFloat() * 0.25F;
		setColor((color >> 16 & 255) / 255F * light, (color >> 8 & 255) / 255F * light, (color & 255) / 255F * light);
	}

	@Override
	protected Layer getLayer() {
		return Layer.OPAQUE;
	}

	@Override
	public float getQuadSize(float partialTick) {
		float left = 1 - Math.min(1, (age + partialTick) / lifetime);
		return quadSize * (1 - left * left * left);
	}

	@Override
	public int getLightCoords(float partialTick) {
		return LightCoordsUtil.FULL_BRIGHT;
	}

	/** Drifts to its place on the mark. */
	@Override
	public void tick() {
		xo = x;
		yo = y;
		zo = z;
		if (age++ >= lifetime) {
			remove();
			return;
		}
		double t = (double) age / lifetime;
		double away = Math.max(0, 1 + t - 2 * t * t);
		x = toX + xd * away;
		y = toY + yd * (1 - t);
		z = toZ + zd * away;
	}
}
