package io.github.crystalbound.client;

import io.github.crystalbound.ModParticles;
import io.github.crystalbound.boss.BossEffect;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.EffectMath;
import io.github.crystalbound.boss.Tell;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Shows where an attack will hit: edges of coloured ender particles, and a second line that reaches the edge at the moment of the strike. */
final class Marks {
	private static final int[] SUN = {0xFFD84A, 0xFFB020, 0xFF7A14, 0xFFF6C8};
	private static final int[] STORM = {0xFFE54A, 0xFFF6B8, 0xFFC41A, 0xFFFFFF};
	private static final int[] BOG = {0xB6F04A, 0x7FD43A, 0xE4F78A, 0xF6FFD0};
	private static final int[] CANYON = {0xFFC070, 0xF09040, 0xFFE6B8, 0xD86A34};
	private static final int[] ASH = {0xFF8A2A, 0xFFB850, 0xE8501A, 0xFFE0A0};
	private static final int[] SPORE = {0x4CE8C4, 0x8AF8E0, 0xB08AF8, 0xE0FFF6};
	private static final int[] CRYSTAL = {0xF08AFF, 0xC060F0, 0xFFC8FF, 0xFFFFFF};
	private static final int[] BONE = {0xFFF2CC, 0xE0C890, 0xFFFFF0, 0xC8A870};
	private static final int[] TIDE = {0x40C8FF, 0x2890E8, 0x90F0FF, 0xE8FFFF};
	private static final int[] FROST = {0xB8ECFF, 0x80C8FF, 0xE8FAFF, 0xFFFFFF};
	private static final int[] HOLLOW = {0xA858FF, 0x7830D8, 0xD0A0FF, 0xF4E4FF};
	private static final int[] LANTERN = {0xFFB03C, 0xE8781C, 0xFFD878, 0xFFF4C0};
	private static final int[] PAPER = {0xFFFFFF, 0xF4EEDC, 0xFFF4C8, 0xD8D0BC};
	private static final int[] SPIRIT = {0x6FC8FF, 0x3C8CF0, 0xB8ECFF, 0xF0FCFF};
	private static final int[] GRAVE = {0x9FC8C0, 0x5C9C94, 0xCFF4EA, 0xE8FBFF};
	private static final int[] VIPRESSA = {0x9CE04C, 0x5CB83C, 0xD8F088, 0xF0FFC0};
	private static final int[] ROSMARROW = {0xFF4058, 0xD02840, 0xFF9090, 0xFFD080};
	private static final int[] LETHEWYN = {0x40E0D8, 0x2C9C98, 0xC8FFF8, 0x6CB060};
	private static final int[] VHOOR = {0xD8D4DC, 0xA8A4AC, 0xF0EEF4, 0x8C8894};
	private static final int[] ORREVANE = {0xFFB040, 0xFFE8A0, 0xE0621C, 0xA8E4FF};
	private static final int[] JADE = {0x3FE08C, 0x5FCF60, 0xA8F0B0, 0xF0FFD8};
	private static final int[] CLOCK = {0xFFFFFF, 0xFFD070, 0xFFF0B8, 0xF0A040};
	private static final int[] SKY = {0xD8ECFF, 0x8CC4F0, 0xFFFFFF, 0xF0D890};
	private static final int[] HERALD = {0xFFE49A, 0xD9A83C, 0xFFF4C8, 0xFFFFFF};
	private static final int[] SLIME = {0x7CE048, 0x4CB838, 0xC8F880, 0xF4FFC8};
	private static final int[] QUARTZ = {0xFFFFFF, 0xA8E8FF, 0xEFE8DC, 0x74B8F0};
	private static final int[] THORNS = {0xE8D0A8, 0xB08C60, 0xFFF4DC, 0x8C7050};
	private static final int[] ROOTS = {0xFF6070, 0xD82848, 0xFFB0A0, 0xFFE4DC};
	/** Not to be blocked, only to be left. The same for every boss. */
	static final int[] RED = {0xFF1E1E, 0xFF4A3A, 0xD80A18, 0xFF8A7A};
	private static final double FLOOR = 0.12;
	/** Particles for each block of an edge and tick. */
	private static final double EDGE = 1.3;
	private static final double FRONT = 0.9;
	private static final RandomSource RANDOM = RandomSource.create();

	private Marks() {
	}

	static void register() {
		ParticleProviderRegistry.getInstance().register(ModParticles.MARK, sprites ->
				(type, level, x, y, z, dx, dy, dz, random) -> new MarkParticle(level, x, y, z, dx, dy, dz, sprites.get(random)));
		BossEffect.clientMark = Marks::tick;
	}

	private static void tick(BossEffect effect) {
		if (effect.tell() != Tell.MARK) {
			return;
		}
		int[] colors = colors(effect);
		Vec3 at = effect.position();
		if (effect.effectKind() == BossEffect.Kind.TEMPEST) {
			for (int n = 0; n < EffectMath.TEMPEST_BOLTS; n++) {
				int left = EffectMath.tempestTick(n, effect.length()) - effect.tickCount;
				if (left > 0 && left <= EffectMath.TEMPEST_WARNING) {
					Vec3 bolt = at.add(EffectMath.tempestX(effect.stormSeed(), n, effect.size()), 0, EffectMath.tempestZ(effect.stormSeed(), n, effect.size()));
					ring(bolt, EffectMath.TEMPEST_HIT, EDGE * first(left == EffectMath.TEMPEST_WARNING), left, colors);
				}
			}
			return;
		}
		int left = effect.delay() - effect.tickCount;
		if (effect.effectKind() == BossEffect.Kind.HERD) {
			// Its lane stays until the last one is through.
			left += (int) effect.extra();
		}
		if (left <= 0) {
			return;
		}
		double t = (double) effect.tickCount / effect.delay();
		double edge = EDGE * first(effect.tickCount <= 1);
		double size = effect.size();
		switch (effect.effectKind()) {
			case CIRCLE, PILLAR, SPIT -> {
				ring(at, size, edge, left, colors);
				ring(at, size * t, FRONT, Math.min(3, left), colors);
				inside(at, size, left, colors);
			}
			case DONUT -> {
				if (size > 0) {
					ring(at, size, edge, left, colors);
				}
				ring(at, effect.length(), edge, left, colors);
				ring(at, size + (effect.length() - size) * t, FRONT, Math.min(3, left), colors);
				for (int i = 0; i < 50; i++) {
					// Evenly over the dangerous ground, so that it can be told from the safe one.
					ringPoint(at, Math.sqrt(size * size + RANDOM.nextDouble() * (effect.length() * effect.length() - size * size)), left, colors);
				}
			}
			case RING -> ring(at, 4 * (1 - t) + 0.75, EDGE, Math.min(4, left), colors);
			case LINE -> line(effect, at, t, edge, left, colors);
			case HERD -> herd(effect, at, left, colors);
			case JET -> sector(effect, at, t, edge, left, colors);
			default -> { }
		}
	}

	private static int[] colors(BossEffect effect) {
		if (effect.unblockable()) {
			return RED;
		}
		return switch (effect.style()) {
			case SOLARETH -> SUN;
			case NOCTYRR -> STORM;
			case GULGRATH -> BOG;
			case VESPERGONG -> CANYON;
			case CINDRAK -> ASH;
			case MYCELIA -> SPORE;
			case PRISMARA -> CRYSTAL;
			case OSSURON -> BONE;
			case KARKATHEL -> TIDE;
			case HRIMGARD -> FROST;
			case NIHILEX -> HOLLOW;
			case MORROWICK -> LANTERN;
			case CALLIGRAVE -> PAPER;
			case CERVANE -> SPIRIT;
			case MOURNHILD -> GRAVE;
			case TZAKURU -> JADE;
			case SKAELOR -> SKY;
			case HOROLITH -> CLOCK;
			case VIPRESSA -> VIPRESSA;
			case ROSMARROW -> ROSMARROW;
			case LETHEWYN -> LETHEWYN;
			case VHOOR -> VHOOR;
			case ORREVANE -> ORREVANE;
			case SAINT -> SPIRIT;
			case HERALD -> HERALD;
			case VATMOTHER -> SLIME;
			case ACHROMA -> QUARTZ;
			case MORTHANE -> THORNS;
			case PYRRHEX -> ASH;
			case NADIRRA -> ROOTS;
		};
	}

	/** At the beginning many at once, so that the mark is there immediately. */
	static double first(boolean first) {
		return first ? 6 : 1;
	}

	static void ring(Vec3 at, double radius, double density, int left, int[] colors) {
		// Very large rings need fewer, because they are only seen from far away.
		for (int i = count(Math.PI * 2 * Math.min(radius, 24) * density); i > 0; i--) {
			ringPoint(at, radius, left, colors);
		}
	}

	private static void ringPoint(Vec3 at, double radius, int left, int[] colors) {
		double angle = RANDOM.nextDouble() * Math.PI * 2;
		add(at.x + Math.cos(angle) * radius, at.y, at.z + Math.sin(angle) * radius, left, colors);
	}

	private static void inside(Vec3 at, double radius, int left, int[] colors) {
		for (int i = count(radius * radius * 0.1); i > 0; i--) {
			ringPoint(at, Math.sqrt(RANDOM.nextDouble()) * radius, left, colors);
		}
	}

	/** Both sides and the far edge of the area that a jet sweeps over, and a front that turns the way it will turn. */
	private static void sector(BossEffect effect, Vec3 at, double t, double density, int left, int[] colors) {
		EffectMath.Jet jet = EffectMath.jet(effect.style());
		double wide = Math.toDegrees(Math.atan2(jet.half() + jet.spread() * jet.reach(), jet.reach()));
		double way = Math.signum(effect.extra() - effect.yaw());
		double from = effect.yaw() - wide * way;
		double to = effect.extra() + wide * way;
		for (int i = count((jet.reach() - jet.near()) * density); i > 0; i--) {
			double along = Mth.lerp(RANDOM.nextDouble(), jet.near(), jet.reach());
			polar(at, from, along, left, colors);
			polar(at, to, along, left, colors);
		}
		for (int i = count(Math.toRadians(Math.abs(to - from)) * jet.reach() * density); i > 0; i--) {
			polar(at, Mth.lerp(RANDOM.nextDouble(), from, to), jet.reach(), left, colors);
		}
		for (int i = count(jet.reach() * 1.6); i > 0; i--) {
			polar(at, Mth.lerp(t, from, to), Mth.lerp(RANDOM.nextDouble(), jet.near(), jet.reach()), Math.min(3, left), colors);
		}
	}

	private static void polar(Vec3 at, double yaw, double along, int left, int[] colors) {
		add(at.x + EffectMath.directionX(yaw) * along, at.y, at.z + EffectMath.directionZ(yaw) * along, left, colors);
	}

	private static void line(BossEffect effect, Vec3 at, double t, double density, int left, int[] colors) {
		double x = EffectMath.directionX(effect.yaw());
		double z = EffectMath.directionZ(effect.yaw());
		double half = effect.size() / 2;
		for (int i = count(effect.length() * 2 * density); i > 0; i--) {
			double along = RANDOM.nextDouble() * effect.length();
			double across = RANDOM.nextBoolean() ? half : -half;
			add(at.x + x * along + z * across, at.y, at.z + z * along - x * across, left, colors);
		}
		// Arrows run in the direction of the attack.
		for (double tip = effect.tickCount * 0.5 % 5; tip < effect.length(); tip += 5) {
			for (int i = count(half * 3); i > 0; i--) {
				double across = (RANDOM.nextDouble() * 2 - 1) * half * 0.8;
				double along = Math.max(0, tip - Math.abs(across));
				add(at.x + x * along + z * across, at.y, at.z + z * along - x * across, Math.min(3, left), colors);
			}
		}
		for (int i = count(effect.size() * FRONT * 2); i > 0; i--) {
			double across = (RANDOM.nextDouble() * 2 - 1) * half;
			add(at.x + x * effect.length() * t + z * across, at.y, at.z + z * effect.length() * t - x * across, Math.min(3, left), colors);
		}
	}

	/** Nine of these are there at once, so they need far fewer particles than a {@link #line}. */
	private static void herd(BossEffect effect, Vec3 at, int left, int[] colors) {
		double x = EffectMath.directionX(effect.yaw());
		double z = EffectMath.directionZ(effect.yaw());
		double half = effect.size() / 2;
		for (int i = count(effect.length() * 0.6 * (effect.tickCount <= 1 ? 4 : 1)); i > 0; i--) {
			double along = RANDOM.nextDouble() * effect.length();
			double across = RANDOM.nextBoolean() ? half : -half;
			add(at.x + x * along + z * across, at.y, at.z + z * along - x * across, left, colors);
		}
		for (double tip = effect.tickCount * 0.6 % 9; tip < effect.length(); tip += 9) {
			for (int i = 0; i < 4; i++) {
				double across = (RANDOM.nextDouble() * 2 - 1) * half * 0.8;
				double along = Math.max(0, tip - Math.abs(across));
				add(at.x + x * along + z * across, at.y, at.z + z * along - x * across, Math.min(4, left), colors);
			}
		}
	}

	/** Two edges and a front that runs along them. */
	static void lane(Vec3 at, Vec3 way, double width, double length, double t, double density, int left, int[] colors) {
		for (int i = count(length * 2 * density); i > 0; i--) {
			double along = RANDOM.nextDouble() * length;
			double across = RANDOM.nextBoolean() ? width / 2 : -width / 2;
			add(at.x + way.x * along + way.z * across, at.y, at.z + way.z * along - way.x * across, left, colors);
		}
		for (int i = count(width * 3); i > 0; i--) {
			double across = (RANDOM.nextDouble() - 0.5) * width;
			add(at.x + way.x * length * t + way.z * across, at.y, at.z + way.z * length * t - way.x * across, Math.min(3, left), colors);
		}
	}

	private static int count(double wanted) {
		return (int) (wanted + RANDOM.nextDouble());
	}

	/** Not through the settings for fewer particles: without its mark nobody could dodge an attack. */
	private static void add(double x, double y, double z, int left, int[] colors) {
		if (colors == VHOOR && RANDOM.nextInt(5) == 0) {
			Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.DUST_PLUME, x, y + FLOOR, z, 0, 0.02, 0);
		}
		if (Minecraft.getInstance().particleEngine.createParticle(ModParticles.MARK, x, y + FLOOR, z,
				(RANDOM.nextDouble() - 0.5) * 0.2, 0.1 + RANDOM.nextDouble() * 0.5, (RANDOM.nextDouble() - 0.5) * 0.2) instanceof MarkParticle particle) {
			// From afar they would be too small to be seen.
			particle.scale((float) Math.clamp(Minecraft.getInstance().gameRenderer.getMainCamera().position().distanceTo(new Vec3(x, y, z)) / 16, 1, 2.6));
			particle.color(colors[RANDOM.nextInt(colors.length)]);
			// Gone when the strike comes, so that no old mark looks like a new one.
			particle.setLifetime(Math.max(2, Math.min(left, 9 + RANDOM.nextInt(6))));
		}
	}
}
