package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * The last fight. Three times the full health, and he gets up again twice. First a fast duel, then hands rise out of the ground, too, and
 * at last the stars fall. He is as small as whoever he fights, so his attacks reach far less than those of other bosses.
 */
public final class HeraldFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(200),
		/** Three blows with the horn, the last one comes late. */
		COMBO(72),
		/** Runs through its target. */
		THRUST(50),
		/** Vanishes and strikes from behind. */
		BLINK(48),
		/** Three waves of sound to jump over. */
		HORN(90),
		/** Hands reach for everybody from below. Only from the second phase on. */
		HANDS(80),
		/** Only in the third phase. */
		STARS(90),
		/** The great announcement: rings that come closer, and stars between them. */
		ANNOUNCE(150),
		/** On his knees, until he gets up again. */
		KNEEL(120),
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
			return this == COMBO || this == THRUST || this == BLINK;
		}
	}

	static final int PHASES = 3;
	private static final Attack COMBO = close(Move.COMBO, 5, 6);
	private static final Attack THRUST = from(Move.THRUST, 4, 4);
	private static final Attack BLINK = everywhere(Move.BLINK, 3);
	private static final Attack HORN = everywhere(Move.HORN, 2);
	private static final Attack HANDS = everywhere(Move.HANDS, 4);
	private static final Attack STARS = everywhere(Move.STARS, 4);
	static final List<List<Attack>> ATTACKS = List.of(List.of(COMBO, THRUST, BLINK, HORN), List.of(COMBO, THRUST, BLINK, HORN, HANDS), List.of(COMBO, THRUST, BLINK, HANDS, STARS));

	/** Tick of {@link Move#KNEEL} at which he gets up with new strength. */
	private static final int UP = 96;
	private int phase = 1;

	HeraldFight(Beast boss) {
		super(boss);
	}

	@Override
	public int phase() {
		return phase;
	}

	/** Falls to his knees instead of dying. */
	@Override
	boolean survives() {
		if (phase == PHASES) {
			return false;
		}
		phase++;
		signatures = 0;
		boss.setHealth(1);
		start(Move.KNEEL);
		return true;
	}

	@Override
	boolean untouchable() {
		return boss.move() == Move.KNEEL;
	}

	@Override
	protected BossMove big() {
		return Move.ANNOUNCE;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 2.6;
	}

	@Override
	protected double headHeight() {
		return 1.7;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.3 : 0.24;
	}

	@Override
	protected double stride() {
		return 0;
	}

	/** The floor of his stage is flat. */
	@Override
	protected double steps(double radius) {
		return 0;
	}

	@Override
	protected List<Attack> attacks() {
		return ATTACKS.get(phase - 1);
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.THRUST || move == Move.BLINK;
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case COMBO -> age == 52 ? 0.7F : 0;
			case KNEEL -> age == 26 ? 0.6F : age == UP ? 2.4F : 0;
			case HANDS -> age == 18 ? 0.9F : 0;
			case ANNOUNCE -> age == 128 ? 2 : 0;
			default -> 0;
		};
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case COMBO -> combo(age);
			case THRUST -> thrust(level, age);
			case BLINK -> blink(level, age);
			case HORN -> horn(age);
			case HANDS -> hands(level, age);
			case STARS -> stars(level, age, 22, 6);
			case ANNOUNCE -> announce(level, age);
			case KNEEL -> kneel(level, age);
			default -> { }
		}
	}

	private void combo(int age) {
		if (age < 12 || age > 16 && age < 24 || age > 30 && age < 46) {
			face(9);
			if (distance() > 2) {
				step(spot().subtract(boss.position()), 0.22);
			}
		}
		if (age == 4 || age == 16) {
			BossEffect.blow(boss, ground(ahead(2.2, 0)), 2.8F, 10, light());
		}
		if (age == 38) {
			BossEffect.circle(boss, ground(ahead(2.6, 0)), 3.4F, 14, heavy());
		}
	}

	private void thrust(ServerLevel level, int age) {
		if (age == 0) {
			aim(4, 2, 20);
		}
		if (rushing(age, 20, 27)) {
			rush(level, 0.8, 1.6, medium());
		}
	}

	private void blink(ServerLevel level, int age) {
		if (age == 12) {
			glimmer(level);
			Vec3 way = target == null ? forward(boss.getYRot()) : forward(target.getYRot());
			Vec3 spot = inside(spot().subtract(way.scale(2.6)), WALK_RADIUS);
			boss.setPos(spot.x, boss.getY(), spot.z);
			turn(yawTo(spot()), 360);
		}
		if (age == 20) {
			glimmer(level);
			BossEffect.blow(boss, ground(ahead(2.2, 0)), 3, 11, medium());
		}
		if (age > 12 && age < 24) {
			face(12);
		}
	}

	private void glimmer(ServerLevel level) {
		level.sendParticles(ParticleTypes.END_ROD, true, true, boss.getX(), boss.getY() + 1, boss.getZ(), 40, 0.3, 0.8, 0.3, 0.08);
		level.playSound(null, boss.getX(), boss.getY(), boss.getZ(), SoundEvents.ENDERMAN_TELEPORT, boss.getSoundSource(), 2, 1.5F);
	}

	private void horn(int age) {
		for (int beat : new int[] {26, 44, 62}) {
			if (age == beat - 10) {
				BossEffect.wave(boss, ground(boss.position()), 0.6F, 30, 10, light());
			}
		}
		if (age == 26) {
			boss.sound(ModSounds.HERALD_ROAR, 1.3F);
		}
	}

	private void hands(ServerLevel level, int age) {
		if (age >= 6 && age <= 54 && age % 12 == 6) {
			// Where somebody stands, and where the way out would be.
			victims(level).forEach(victim -> {
				BossEffect.pillar(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 1.8F, 22, 26, medium(), false);
				for (int i = 0; i < 2; i++) {
					BossEffect.pillar(boss, ground(inside(around(victim.position(), 4, 9), CHARGE_RADIUS)), 1.8F, 22, 26, medium(), false);
				}
			});
		}
	}

	private void stars(ServerLevel level, int age, int start, int every) {
		if (age >= start && age <= start + 48 && age % every == 0) {
			victims(level).forEach(victim -> {
				boolean onto = age % (every * 2) == 0;
				lob(boss.position(), onto ? victim.position() : around(victim.position(), 3, 11), 2.6F, 30, 0, medium());
			});
		}
	}

	private void announce(ServerLevel level, int age) {
		if (age < 34 && flat(boss.position().subtract(home)) > 1) {
			step(home.subtract(boss.position()), Math.max(0.35, flat(boss.position().subtract(home)) / 20));
		}
		if (age == 34) {
			boss.sound(ModSounds.HERALD_ROAR, 0.8F);
		}
		if (age == 30 || age == 60 || age == 90) {
			// First far away, then in the middle, then far away again.
			boolean near = age == 60;
			BossEffect.donut(boss, ground(home), near ? 0 : 11, near ? 11 : 34, 32, heavy(), true);
		}
		if (phase > 1) {
			stars(level, age, 40, phase == PHASES ? 8 : 16);
		}
		if (age == 118) {
			BossEffect.wave(boss, ground(boss.position()), 0.7F, 34, 10, medium());
		}
	}

	private void kneel(ServerLevel level, int age) {
		if (age > 30 && age < UP) {
			// The new strength comes slowly.
			boss.setHealth(boss.getMaxHealth() * (age - 30) / (UP - 30));
		}
		if (age == UP) {
			boss.setHealth(boss.getMaxHealth());
			boss.setEnraged(true);
			boss.roar(phase == PHASES ? 0.7F : 0.9F);
			shove(level, 14, 1.8);
		}
	}
}
