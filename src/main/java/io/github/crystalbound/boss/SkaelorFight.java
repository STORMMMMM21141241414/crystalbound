package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.story.arena.SkyArena;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Floats over platforms in the sky, pushes players with the wind and draws them close. From half health he breaks the platforms. */
public final class SkaelorFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** One palm from above. */
		PALM(58),
		/** A long sleeve sweeps the ground. */
		SLEEVE(58),
		/** Pushes everybody away, and blades of wind fly along. */
		GALE(110),
		/** Draws everybody close and bursts. */
		BREATH(96),
		/** Strips of cloth cut in lines. */
		STRIPS(92),
		/** Three rings from the wheel. */
		BELL(84),
		/** Breaks platforms. */
		SUNDER(90),
		/** Wind carries everybody to the next floor, and lightning strikes the one below. */
		UPDRAFT(230),
		/** Prayer beads follow somebody. A heavy hit sends them back. */
		BEADS(170),
		/** Rises above the storm, and falls. */
		ASCEND(210),
		DAZED(DAZED_TICKS);

		private final int length;

		Move(int length) {
			this.length = length;
		}

		@Override
		public int length(BossKind kind) {
			return length;
		}

		@Override
		public boolean blow() {
			return this == PALM || this == SLEEVE;
		}
	}

	private static final List<Attack> CALM = List.of(close(Move.PALM, 5, 13), close(Move.SLEEVE, 5, 11), everywhere(Move.GALE, 3), everywhere(Move.BREATH, 3), from(Move.STRIPS, 4, 6), everywhere(Move.BELL, 3), everywhere(Move.UPDRAFT, 4), everywhere(Move.BEADS, 4));
	private static final List<Attack> ANGRY = with(CALM, everywhere(Move.SUNDER, 5));

	/** The blow of {@link Move#SUNDER}. */
	private static final int CRUSH = 46;
	/** So long a broken platform is away. */
	private static final int AWAY = 300;
	private static final int MOST_AWAY = 3;
	/** Blocks per tick² for somebody who stands, half of it for somebody who crouches. */
	private static final double WIND = 0.055;

	private static final List<String> LIMBS = List.of("robe_foot", "skirt", "waist", "chest", "head", "roof", "arm_r", "arm_r_fore", "hand_r", "arm_l", "arm_l_fore", "hand_l");

	private static final int[] STORMS = {112, 178};
	/** From one floor to the next. */
	private static final double FLOOR = 7.5;
	private static final int DRAFTS = 4;
	private static final int[] THROWN = {28, 48, 68, 88, 104};
	private final List<Vec3> drafts = new ArrayList<>();
	private int returned;

	private final List<Integer> cracked = new ArrayList<>();
	/** Broken platforms, and when they come back. */
	private final Map<Integer, Integer> away = new HashMap<>();

	SkaelorFight(Beast boss) {
		super(boss);
	}

	private static List<Attack> with(List<Attack> attacks, Attack more) {
		List<Attack> all = new ArrayList<>(attacks);
		all.add(more);
		return List.copyOf(all);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected List<Attack> attacks() {
		return varied(boss.enraged() ? ANGRY : CALM);
	}

	/** The platforms are part of the way. */
	@Override
	protected double reachable() {
		return 60;
	}

	@Override
	protected BossMove big() {
		return Move.ASCEND;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 9;
	}

	@Override
	protected double headHeight() {
		return 10;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.21 : 0.16;
	}

	@Override
	protected double stride() {
		return 0;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.PALM || move == Move.SLEEVE;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.SLEEVE;
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case PALM -> {
				if (age < 10) {
					face(8);
				}
				if (age == 8) {
					BossEffect.circle(boss, ground(ahead(7, boss.mirrored() ? -1.5 : 1.5)), 4.6F, 22, medium());
					BossEffect.ring(boss, waveGround(ahead(7, 0)), 0.5F, 22, 22, light());
				}
			}
			case SLEEVE -> {
				if (age < 10) {
					face(8);
				}
				if (age == 9) {
					arc(level, 7.6, 70, 6, 3.6F, 18, boss.mirrored() ? 1 : -1, medium());
				}
				if (age == 24) {
					boss.sound(ModSounds.SWIPE, 0.8F);
				}
			}
			case GALE -> gale(level, age);
			case BREATH -> breath(level, age);
			case STRIPS -> {
				face(5);
				if (age == 4 || age == 24 || age == 44) {
					strips(age == 24);
				}
			}
			case BELL -> {
				face(3);
				if (age == 2) {
					for (int i = 0; i < 3; i++) {
						BossEffect.ring(boss, waveGround(boss.position()), 0.5F + i * 0.06F, 42, 20 + i * 20, medium() * 0.85F);
					}
				}
				if (age == 22 || age == 42 || age == 62) {
					boss.sound(ModSounds.SKY_BELL, 0.9F + (age - 22) * 0.005F);
				}
			}
			case SUNDER -> sunder(level, age);
			case UPDRAFT -> updraft(level, age);
			case BEADS -> beads(level, age);
			case ASCEND -> ascend(level, age);
			default -> { }
		}
	}

	private void gale(ServerLevel level, int age) {
		face(age < 26 ? 6 : 1.2F);
		if (age == 14) {
			boss.sound(ModSounds.GALE, 1);
		}
		int volleys = boss.enraged() ? 3 : 2;
		if (age >= 20 && (age - 20) % 22 == 0 && (age - 20) / 22 < volleys) {
			for (int i = -1; i <= 1; i++) {
				BossEffect.line(boss, ground(ahead(3, 0)), boss.getYRot() + i * 34 + ((age - 20) / 22 % 2 == 0 ? 0 : 17), 38, 3, 20, light());
			}
		}
		if (age > 26 && age < 88) {
			Vec3 way = forward(boss.getYRot());
			blow(level, way, 1);
			for (int i = 0; i < 7; i++) {
				Vec3 at = boss.position().add(way.scale(random().nextDouble() * 34)).add(random().nextGaussian() * 9, 0.4 + random().nextDouble() * 5, random().nextGaussian() * 9);
				level.sendParticles(ParticleTypes.CLOUD, true, true, at.x, at.y, at.z, 0, way.x, 0.03, way.z, 0.9);
			}
		}
	}

	/** Whoever crouches holds on much better. */
	private void blow(ServerLevel level, Vec3 way, double strength) {
		for (LivingEntity victim : victims(level)) {
			if (!boss.canHit(victim)) {
				continue;
			}
			double power = WIND * strength * (victim.isCrouching() ? 0.45 : 1) * (victim.onGround() ? 1 : 0.5);
			victim.push(way.x * power, 0, way.z * power);
			victim.hurtMarked = true;
		}
	}

	private void breath(ServerLevel level, int age) {
		if (age == 10) {
			boss.sound(ModSounds.GALE, 0.75F);
			BossEffect.circle(boss, ground(boss.position()), boss.enraged() ? 13 : 11, 56, heavy(), true);
		}
		if (age > 14 && age < 52) {
			for (LivingEntity victim : victims(level)) {
				Vec3 way = boss.position().subtract(victim.position()).multiply(1, 0, 1);
				if (boss.canHit(victim) && way.length() > 5) {
					double power = WIND * 0.9 * (victim.isCrouching() ? 0.45 : 1) * (victim.onGround() ? 1 : 0.5);
					victim.push(way.normalize().scale(power));
					victim.hurtMarked = true;
				}
			}
			for (int i = 0; i < 7; i++) {
				Vec3 at = around(boss.position(), 12, 28);
				Vec3 way = boss.position().subtract(at).normalize();
				level.sendParticles(ParticleTypes.CLOUD, true, true, at.x, at.y + 0.5 + random().nextDouble() * 4, at.z, 0, way.x, 0.05, way.z, 0.8);
			}
		}
		if (age == 66 && boss.enraged()) {
			BossEffect.ring(boss, waveGround(boss.position()), 0.65F, 42, 0, light());
		}
	}

	private void strips(boolean between) {
		int count = boss.enraged() ? 6 : 4;
		for (int i = 0; i < count; i++) {
			double angle = (i - (count - 1) / 2.0) * 26 + (between ? 13 : 0);
			BossEffect.line(boss, ground(ahead(3, 0)), yawTo(spot()) + (float) angle, 32, 2.6F, 22, medium());
		}
	}

	private void ascend(ServerLevel level, int age) {
		if (age == 10) {
			boss.sound(ModSounds.GALE, 0.6F);
		}
		// Spokes that turn on with every beat.
		if (age >= 20 && age <= 125 && (age - 20) % 21 == 0) {
			int beat = (age - 20) / 21;
			int spokes = boss.enraged() ? 7 : 6;
			for (int i = 0; i < spokes; i++) {
				BossEffect.line(boss, ground(boss.position()), beat * 23 + i * 360F / spokes, 42, 4, 24, medium());
			}
			boss.sound(ModSounds.SKY_BELL, 0.8F + beat * 0.06F);
		}
		if (age == 136) {
			BossEffect.circle(boss, ground(boss.position()), 14, 40, heavy(), true);
			BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 42, 42, medium());
		}
		if (age > 24 && age < 150 && age % 2 == 0) {
			double angle = age * 0.35;
			Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
			for (int i = 0; i < 4; i++) {
				Vec3 at = boss.position().add(out.yRot((float) (i * Math.PI / 2)).scale(14 + i * 5));
				level.sendParticles(ParticleTypes.CLOUD, true, true, at.x, at.y + 6 + i * 2, at.z, 0, -out.z, 0, out.x, 0.7);
			}
		}
	}

	// ---- the fight goes up ----
	private void updraft(ServerLevel level, int age) {
		face(3);
		int floors = boss.enraged() ? 2 : 1;
		if (age == 18) {
			hint(level, "skaelor.updraft");
			boss.sound(ModSounds.GALE, 1.3F);
			clear(level, ArenaThing.Look.CLOUD);
			drafts.clear();
			double first = random().nextDouble() * Math.PI;
			for (int i = 0; i < DRAFTS; i++) {
				double angle = first + i * Math.PI * 2 / DRAFTS;
				Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
				Vec3 at = ground(home.add(out.scale(16)));
				drafts.add(at);
				for (int floor = 1; floor <= floors; floor++) {
					// Beside the wind and around it, so that one can step off.
					for (int side = 0; side < 3; side++) {
						double turn = angle + Math.PI * 2 / 3 * side + floor;
						cloud(at.add(Math.cos(turn) * 4.6, FLOOR * floor - 0.7, Math.sin(turn) * 4.6), floor);
					}
				}
			}
		}
		if (age > 24 && age < 200) {
			for (Vec3 draft : drafts) {
				double top = FLOOR * (floors == 2 && age > STORMS[0] ? 2 : 1) + 1.6;
				if (age % 2 == 0) {
					for (int i = 0; i < 5; i++) {
						double angle = age * 0.4 + i * 1.3;
						level.sendParticles(ParticleTypes.CLOUD, true, true, draft.x + Math.cos(angle) * 1.8, draft.y + random().nextDouble() * top, draft.z + Math.sin(angle) * 1.8, 0, 0, 1, 0, 0.5);
					}
				}
				for (LivingEntity victim : victims(level)) {
					Vec3 off = victim.position().subtract(draft);
					if (flat(off) < 2.4 && off.y > -1 && off.y < top) {
						victim.setDeltaMovement(victim.getDeltaMovement().x, Math.min(0.62, victim.getDeltaMovement().y + 0.22), victim.getDeltaMovement().z);
						victim.resetFallDistance();
						victim.hurtMarked = true;
					}
				}
			}
		}
		for (int n = 0; n < floors; n++) {
			int storm = STORMS[n];
			int floor = n;
			double low = home.y + FLOOR * n;
			if (age > storm - 40 && age < storm && age % 3 == 0) {
				// The floor below crackles more and more.
				for (int i = 0; i < 4 + (age - storm + 40) / 4; i++) {
					Vec3 at = around(home, 2, 30);
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, true, true, at.x, low + 0.3, at.z, 3, 0.4, 0.2, 0.4, 0.1);
				}
			}
			if (age == storm) {
				boss.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2F);
				for (int i = 0; i < 26; i++) {
					Vec3 at = around(home, 2, 32);
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, true, true, at.x, low + 1.5, at.z, 30, 0.2, 1.6, 0.2, 0.2);
				}
				for (LivingEntity victim : victims(level)) {
					if (victim.getY() < low + FLOOR - 3) {
						boss.strike(level, victim, heavy(), 0.6, true);
					}
				}
				if (n > 0) {
					things(ArenaThing.Look.CLOUD).stream().filter(cloud -> cloud.number == floor).forEach(cloud -> cloud.vanish(level, true));
				}
			}
		}
		if (age == 206) {
			// Down again, but gently.
			for (LivingEntity victim : victims(level)) {
				victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90, 0, false, false));
			}
			clear(level, ArenaThing.Look.CLOUD);
		}
	}

	private void cloud(Vec3 at, int floor) {
		thing(ArenaThing.Look.CLOUD, at, 0, 215).numbered(floor, 0);
	}

	private void beads(ServerLevel level, int age) {
		face(4);
		if (age == 0) {
			returned = 0;
		}
		if (age == 10) {
			hint(level, "skaelor.beads");
		}
		int count = boss.enraged() ? 5 : 4;
		for (int i = 0; i < count; i++) {
			if (age == THROWN[i]) {
				List<LivingEntity> victims = victims(level);
				if (!victims.isEmpty()) {
					bead(level, victims.get(i % victims.size()), i);
				}
			}
		}
	}

	private void bead(ServerLevel level, LivingEntity victim, int n) {
		boss.sound(ModSounds.SKY_BELL, 1.3F + 0.08F * n);
		ArenaThing bead = thing(ArenaThing.Look.BEAD, ahead(3, n % 2 == 0 ? 3 : -3).add(0, 5, 0), 0, 170);
		// number: 1 on its way back. hits: ticks it still hangs in the air after a light hit.
		bead.onHit((player, source, damage) -> {
			if (Combat.heavy(player, source)) {
				bead.numbered(1, 0);
				bead.sound(SoundEvents.SHIELD_BLOCK.value(), 1.5F, 0.8F);
			} else {
				bead.hits = 14;
				bead.sound(SoundEvents.WOOD_HIT, 1.5F, 1.2F);
			}
			return true;
		});
		bead.onTick(self -> {
			boolean back = self.number == 1;
			if (!back && self.hits > 0) {
				self.hits--;
				return;
			}
			Vec3 way = (back ? boss.position().add(0, 6, 0) : victim.position().add(0, 0.4, 0)).subtract(self.position());
			level.sendParticles(back ? ParticleTypes.CRIT : ParticleTypes.CLOUD, true, true, self.getX(), self.getY() + 0.7, self.getZ(), 2, 0.2, 0.2, 0.2, 0.01);
			double speed = back ? 1.2 : boss.enraged() ? 0.4 : 0.32;
			self.go(self.position().add(way.normalize().scale(Math.min(speed, way.length()))));
			if (back && way.length() < 3.4) {
				self.vanish(level, true);
				boss.sound(ModSounds.SKY_BELL, 0.6F);
				chip(0.025);
				if (++returned >= 3) {
					hint(level, "skaelor.returned");
					overwhelm();
				}
			} else if (!back && self.touches(victim)) {
				self.sound(ModSounds.SHOCKWAVE, 1.2F, 1.5F);
				self.vanish(level, true);
				boss.strike(level, victim, medium() * 0.8F, 1.2);
			}
		});
	}

	// ---- platforms ----
	private void sunder(ServerLevel level, int age) {
		face(4);
		if (age == 4) {
			cracked.clear();
			if (staged()) {
				crack(level);
			}
			for (LivingEntity victim : victims(level)) {
				BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 5, CRUSH - 4, medium());
			}
			boss.sound(ModSounds.PLATFORM_CRACK, 1);
		}
		if (age > 4 && age < CRUSH) {
			for (int n : cracked) {
				tremble(level, n, 5 + age / 5);
			}
		}
		if (age == CRUSH) {
			boss.sound(ModSounds.PLATFORM_BREAK, 1);
			for (int n : cracked) {
				tremble(level, n, 120);
				SkyArena.set(level, home, n, false);
				away.put(n, boss.tickCount + AWAY);
			}
			cracked.clear();
		}
	}

	/** Those under the players first. At least half of them always stay. */
	private void crack(ServerLevel level) {
		int free = MOST_AWAY - away.size();
		for (LivingEntity victim : victims(level)) {
			int n = SkyArena.platform(victim.getX() - home.x, victim.getZ() - home.z);
			if (n >= 0 && cracked.size() < free && !away.containsKey(n) && !cracked.contains(n)) {
				cracked.add(n);
			}
		}
		int n = random().nextInt(SkyArena.PLATFORMS);
		if (cracked.size() < Math.min(free, 2) && !away.containsKey(n) && !cracked.contains(n)) {
			cracked.add(n);
		}
	}

	private void tremble(ServerLevel level, int platform, int count) {
		Vec3 middle = home.add(SkyArena.middle(platform));
		for (int i = 0; i < count; i++) {
			Vec3 at = middle.add(random().nextGaussian() * 5, 0.1, random().nextGaussian() * 5);
			if (SkyArena.platform(at.x - home.x, at.z - home.z) == platform) {
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()), true, true, at.x, at.y, at.z, 3, 0.4, 0.2, 0.4, 0.1);
			}
		}
	}

	@Override
	protected void always(ServerLevel level) {
		away.entrySet().removeIf(entry -> {
			if (entry.getValue() - boss.tickCount == 30) {
				tremble(level, entry.getKey(), 60);
			}
			if (entry.getValue() > boss.tickCount) {
				return false;
			}
			SkyArena.set(level, home, entry.getKey(), true);
			boss.sound(ModSounds.PLATFORM_CRACK, 1.4F);
			return true;
		});
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case PALM -> age == 30 ? 1.4F : 0;
			case BREATH -> age == 66 ? 2 : 0;
			case SUNDER -> age == CRUSH ? 2.4F : age > 6 && age < CRUSH && age % 6 == 0 ? 0.4F : 0;
			case ASCEND -> age == 176 ? 2.6F : 0;
			default -> 0;
		};
	}
}
