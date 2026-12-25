package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.combat.Combat;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The temple on its back stops hits from behind. At half health it loses this house and becomes small and very fast. */
public final class KarkathelFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		CLAW(54),
		/** Water that throws back. */
		JET(80),
		/** Follows its target as a spinning shell. */
		SPIN(90),
		BUBBLES(64),
		/** The four towers on its back fire. */
		BROADSIDE(110),
		/** Water rises over the ground. */
		HIGHTIDE(150),
		/** Only without its house. */
		DASH(48),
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
			return this == CLAW || this == SPIN || this == DASH;
		}
	}

	private static final int SPIN_START = 26;
	private static final int SPIN_END = 62;

	static final List<Attack> CALM = List.of(close(Move.CLAW, 5, 8), new Attack(Move.JET, 4, 5, 28, false), from(Move.BUBBLES, 3, 0), everywhere(Move.SPIN, 3), from(Move.BROADSIDE, 5, 0), everywhere(Move.HIGHTIDE, 2));
	static final List<Attack> ANGRY = List.of(close(Move.CLAW, 3, 7), everywhere(Move.DASH, 6), new Attack(Move.JET, 2, 5, 28, false), from(Move.BUBBLES, 3, 0), everywhere(Move.HIGHTIDE, 3));

	private static final int TOWERS = 4;
	private static final int[] VOLLEY = {30, 46, 62, 78};
	private static final double HEIGHT = 0.9;

	/** Towers still on its back. */
	private int standing = TOWERS;
	private int returned;

	private Vec3 drift = Vec3.ZERO;

	KarkathelFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.SPIN;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 5;
	}

	@Override
	protected double headHeight() {
		return 3;
	}

	@Override
	protected List<Attack> attacks() {
		return boss.enraged() ? ANGRY : CALM;
	}

	@Override
	protected void prepare() {
		// Small and fast: it darts three times in a row.
		repeats = boss.enraged() ? 2 : 0;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.DASH;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.JET || move == Move.CLAW;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.42 : 0.16;
	}

	@Override
	protected double stride() {
		return 1.8;
	}

	/** The temple on its back stops most of a hit, until it falls off. */
	@Override
	protected double damageFactor(DamageSource source) {
		if (boss.enraged()) {
			return 1.15;
		}
		if (source.getEntity() instanceof LivingEntity attacker && behind(attacker) && !boss.move().helpless()) {
			boss.sound(ModSounds.SHELL, 1);
			if (boss.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.CRIT, boss.getX(), boss.getY() + 4, boss.getZ(), 20, 1.6, 1.6, 1.6, 0.3);
			}
			return 0.4;
		}
		return 1;
	}

	// ---- the siege ----
	/** Towers still on its back. */
	public int towers() {
		return standing;
	}

	private Vec3 seat(int i) {
		double angle = Math.toRadians(boss.getYRot()) + Math.PI / 4 + i * Math.PI / 2;
		return boss.position().add(-Math.sin(angle) * 2.5, 2.4, Math.cos(angle) * 2.5);
	}

	private void towers(ServerLevel level) {
		if (boss.enraged() || boss.move().ordinal() == BossMove.AWAKEN) {
			things(ArenaThing.Look.TOWER).forEach(tower -> tower.vanish(level, true));
			return;
		}
		if (standing > 0 && things(ArenaThing.Look.TOWER).isEmpty()) {
			for (int i = 0; i < standing; i++) {
				ArenaThing tower = thing(ArenaThing.Look.TOWER, seat(i), boss.getYRot(), Integer.MAX_VALUE).numbered(i, 4);
				tower.onTick(self -> {
					self.go(seat(self.number));
					self.face(boss.getYRot());
				}).onHit((player, source, damage) -> breach(level, tower, Combat.heavy(player, source) ? 2 : 1));
			}
		}
	}

	private boolean breach(ServerLevel level, ArenaThing tower, int force) {
		tower.sound(SoundEvents.DEEPSLATE_BRICKS_HIT, 1.5F, 0.8F);
		tower.hits -= force;
		if (tower.hits > 0) {
			return true;
		}
		tower.sound(ModSounds.COLLAPSE, 2, 1.4F);
		tower.vanish(level, true);
		chip(0.03);
		if (--standing == 0) {
			hint(level, "karkathel.towers");
			overwhelm();
		}
		return true;
	}

	private void broadside(ServerLevel level, int age) {
		face(4);
		if (age == 4) {
			returned = 0;
			boss.sound(ModSounds.INFLATE, 0.6F);
		}
		for (int volley : VOLLEY) {
			if (age == volley - 14) {
				things(ArenaThing.Look.TOWER).forEach(tower -> puff(level, ParticleTypes.SMOKE, tower.position().add(0, 1.8, 0), 12, 0.3, 0.02));
			}
			if (age != volley) {
				continue;
			}
			List<ArenaThing> towers = things(ArenaThing.Look.TOWER);
			// One after the other, and all of them in the last round.
			boolean last = volley == VOLLEY[VOLLEY.length - 1];
			for (int i = 0; i < Math.max(1, towers.size()); i++) {
				if (last || i == (volley - VOLLEY[0]) / 16 % Math.max(1, towers.size())) {
					Vec3 mouth = towers.isEmpty() ? ahead(3, 0).add(0, 3, 0) : towers.get(i).position().add(0, 2, 0);
					shell(level, mouth, last ? around(spot(), 0, 6) : spot());
				}
			}
		}
	}

	/** Flies slowly enough to be struck back. */
	private void shell(ServerLevel level, Vec3 mouth, Vec3 goal) {
		Vec3 aim = ground(inside(goal, CHARGE_RADIUS)).add(0, 0.7, 0);
		ArenaThing shell = thing(ArenaThing.Look.SHELL, mouth, 0, 200).numbered(0, 0);
		boss.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.4F);
		shell.onHit((player, source, damage) -> {
			if (shell.hits == 0) {
				shell.hits = 1;
				shell.sound(SoundEvents.SHIELD_BLOCK.value(), 1.5F, 0.8F);
			}
			return true;
		});
		shell.onTick(self -> {
			boolean home = self.hits == 1;
			Vec3 way = (home ? boss.position().add(0, 2.5, 0) : aim).subtract(self.position());
			level.sendParticles(home ? ParticleTypes.CRIT : ParticleTypes.SMOKE, true, true, self.getX(), self.getY() + 0.6, self.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
			if (way.length() > (home ? 2.4 : 0.5)) {
				self.go(self.position().add(way.normalize().scale(home ? 1.1 : 0.5)));
				if (home || victims(level).stream().noneMatch(e -> e.getBoundingBox().inflate(0.2).intersects(self.getBoundingBox()))) {
					return;
				}
			}
			puff(level, ParticleTypes.EXPLOSION, self.position(), 3, 0.6, 0);
			self.sound(ModSounds.SHOCKWAVE, 1.5F, 1.5F);
			self.vanish(level, true);
			if (home) {
				chip(0.025);
				if (++returned == 3) {
					overwhelm();
				}
			} else {
				victims(level).stream().filter(e -> e.position().distanceTo(self.position()) < 2.7).forEach(e -> boss.strike(level, e, medium(), 1));
			}
		});
	}

	// ---- the tide ----
	private void hightide(ServerLevel level, int age) {
		double floor = arena ? home.y : floorAt(boss.position());
		if (age == 4) {
			clear(level, ArenaThing.Look.DRY);
			clear(level, ArenaThing.Look.WATER);
			hint(level, "karkathel.tide");
			boss.sound(ModSounds.INFLATE, 0.5F);
			// Old stones rise out of the ground, fewer of them after half health.
			double turn = random().nextDouble() * Math.PI;
			int stones = boss.enraged() ? 2 : 4;
			for (int i = 0; i < stones; i++) {
				double angle = turn + i * Math.PI * 2 / stones;
				Vec3 at = home.add(Math.cos(angle) * 15, 0, Math.sin(angle) * 15);
				thing(ArenaThing.Look.DRY, new Vec3(at.x, floor - 0.4, at.z), 0, 146).onTick(self -> self.go(new Vec3(self.getX(), Math.min(floor + 0.6, self.getY() + 0.05), self.getZ())));
			}
			thing(ArenaThing.Look.WATER, new Vec3(home.x, floor - 0.9, home.z), 0, 146).onTick(self -> self.go(new Vec3(self.getX(), Math.clamp(self.getY() + (self.tickCount < 116 ? 0.022 : -0.05), floor - 0.9, floor + 0.35), self.getZ())));
		}
		if (age > 20 && age < 80 && age % 8 == 0) {
			boss.sound(SoundEvents.PLAYER_SPLASH, 0.5F + age / 100F);
		}
		if (age >= 82 && age <= 118 && age % 12 == 10) {
			for (LivingEntity victim : victims(level)) {
				puff(level, ParticleTypes.SPLASH, victim.position().add(0, 0.6, 0), 40, 2, 0.1);
				if (victim.getY() < floor + HEIGHT && !(target == victim && !(victim instanceof Player))) {
					boss.strike(level, victim, light() * 1.2F, 0.8, true);
					victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
				}
			}
		}
	}

	@Override
	protected void always(ServerLevel level) {
		towers(level);
		if (boss.move() == Move.ROAR && boss.moveTime(0) == 25) {
			// Its house breaks off.
			boss.sound(ModSounds.COLLAPSE, 1);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PRISMARINE_BRICKS.defaultBlockState()), true, true, boss.getX(), boss.getY() + 5, boss.getZ(), 260, 2, 2, 2, 0.3);
			level.sendParticles(ParticleTypes.EXPLOSION, true, true, boss.getX(), boss.getY() + 5, boss.getZ(), 8, 1.5, 1.5, 1.5, 0);
		}
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case CLAW -> {
				int side = boss.mirrored() ? -1 : 1;
				if (age < 5 || age > 24 && age < 27) {
					face(12);
				}
				if (age == 5) {
					BossEffect.blow(boss, waveGround(ahead(4.4, side)), 3.2F, 17, medium());
				}
				if (age == 27) {
					BossEffect.circle(boss, ground(ahead(4.8, -side * 0.6)), 3, 9, light());
				}
				if (age == 35) {
					boss.sound(ModSounds.BITE, 1);
				}
			}
			case JET -> {
				if (age < 7) {
					face(12);
				}
				if (age == 7) {
					BossEffect.jet(boss, ground(ahead(EffectMath.jet(boss.bossKind()).pivot(), 0)), boss.getYRot(), 19, 34, medium());
					boss.sound(ModSounds.INFLATE, 1.1F);
				}
			}
			case BROADSIDE -> broadside(level, age);
			case HIGHTIDE -> hightide(level, age);
			case SPIN -> spin(level, age);
			case BUBBLES -> bubbles(level, age);
			case DASH -> {
				if (age < 3) {
					face(40);
				}
				if (age == 3) {
					aim(5, 4, 13);
				}
				if (age == 14) {
					boss.sound(ModSounds.SWIPE, 1.2F);
				}
				if (rushing(age, 15, 29)) {
					rush(level, 2, 2.4, medium());
				}
				if (age == 28) {
					boss.sound(ModSounds.BITE, 1.3F);
				}
			}
			default -> { }
		}
	}

	/** Turns towards its target only slowly, so a sharp turn gets out of its way. */
	private void spin(ServerLevel level, int age) {
		if (age == 0) {
			drift = forward(yawTo(spot()));
			BossEffect.circle(boss, ground(boss.position()), 4.4F, SPIN_START, medium());
		}
		if (age >= SPIN_START && age < SPIN_END) {
			Vec3 way = spot().subtract(boss.position()).multiply(1, 0, 1);
			if (way.length() > 1) {
				drift = drift.add(way.normalize().scale(0.09)).normalize();
			}
			if (flat(boss.position().add(drift.scale(2)).subtract(home)) > CHARGE_RADIUS - 4) {
				// Bounces off the edge.
				drift = home.subtract(boss.position()).multiply(1, 0, 1).normalize();
			}
			step(drift, 0.35);
			rush(level, 0, 3.8, medium());
			if (age % 8 == 2) {
				boss.sound(ModSounds.SWIPE, 0.7F);
			}
			if (boss.enraged() && (age - SPIN_START) % 16 == 0) {
				BossEffect.wave(boss, waveGround(boss.position()), 0.6F, 24, 0, light());
			}
		}
	}

	private void bubbles(ServerLevel level, int age) {
		face(8);
		if (age != 22 && age != 32 && age != 42) {
			return;
		}
		boss.sound(ModSounds.SPIT, 1.5F);
		for (LivingEntity victim : victims(level)) {
			Vec3 way = victim.position().subtract(boss.position()).multiply(1, 0, 1);
			for (int i = -1; i <= 1; i++) {
				lob(ahead(2.7, 0), boss.position().add(way.yRot((float) (i * 7 / Math.max(7, way.length())))), 2.4F, 26, 60, light());
			}
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return move == Move.SPIN && age > SPIN_START && age < SPIN_END && age % 6 == 0 ? 0.6F : 0;
	}
}
