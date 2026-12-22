package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Teaches rhythm: three rings of sound, three jumps. From half health the pillars throw the sound back. */
public final class VespergongFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Three rings of sound to jump over, one after the other. */
		PULSE(84),
		/** Takes off and dives through its target. */
		SWOOP(74),
		/** Right wing, left wing. */
		SLASH(48),
		/** Four great rings, and the pillars throw them back. */
		SCREECH(110),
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
			return this == SLASH;
		}

		@Override
		public boolean airborne() {
			return this == SWOOP;
		}
	}

	private static final int[] BEATS = {22, 40, 58};
	private static final int[] GREAT_BEATS = {28, 46, 64, 82};

	static final List<Attack> ATTACKS = List.of(close(Move.SLASH, 5, 8), everywhere(Move.PULSE, 4), everywhere(Move.SWOOP, 4));

	VespergongFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.SCREECH;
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
		return 5;
	}

	@Override
	protected List<Attack> attacks() {
		return ATTACKS;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.SWOOP || move == Move.SLASH;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.SLASH;
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case PULSE -> pulse(age);
			case SWOOP -> swoop(level, age);
			case SLASH -> slash(age);
			case SCREECH -> screech(age);
			default -> { }
		}
	}

	private void pulse(int age) {
		face(4);
		for (int beat : BEATS) {
			if (age == beat - 10) {
				BossEffect.wave(boss, waveGround(boss.position()), 0.55F, 27, 10, light());
			}
			if (age == beat) {
				boss.sound(ModSounds.VESPERGONG_CALL, 1);
			}
		}
		if (age == BEATS[2] && boss.enraged()) {
			echo(nearest(spot()), 26);
		}
	}

	/** The pillar that throws the sound back. */
	private int nearest(Vec3 spot) {
		int best = 0;
		for (int n = 1; n < 8; n++) {
			if (flat(pillar(n).subtract(spot)) < flat(pillar(best).subtract(spot))) {
				best = n;
			}
		}
		return best;
	}

	private void echo(int pillar, int delay) {
		BossEffect.wave(boss, pillar(pillar), 0.5F, 26, delay, light());
	}

	private void swoop(ServerLevel level, int age) {
		if (age < 8) {
			face(14);
		}
		if (age == 8) {
			aim(7, 6, 26);
		}
		if (age == 12 || age == 25) {
			boss.sound(ModSounds.WING, 1.2F);
		}
		altitude = age < 12 ? 0 : age < 30 ? 6 * smooth((age - 10) / 18.0) : 6 * (1 - smooth((age - 28) / 8.0));
		if (age == 31) {
			boss.sound(ModSounds.VESPERGONG_CALL, 1.4F);
		}
		if (rushing(age, 32, 52)) {
			rush(level, 2, 3.2, medium());
			if (age % 4 == 0) {
				// Its claws tear up the ground.
				wreckage(level).crater(ground(boss.position()), 1.8, 1, 14);
			}
		}
	}

	private void slash(int age) {
		if (age < 4 || age > 18 && age < 22) {
			face(12);
		}
		int side = boss.mirrored() ? -1 : 1;
		if (age == 4) {
			BossEffect.blow(boss, waveGround(ahead(4, side)), 3.3F, 12, medium());
		}
		if (age == 22) {
			BossEffect.blow(boss, waveGround(ahead(4.6, -side)), 3.3F, 10, medium());
		}
		if (age == 13 || age == 29) {
			boss.sound(ModSounds.SWIPE, 0.8F);
		}
		if (age > 22 && age < 31) {
			step(forward(boss.getYRot()), 0.12);
		}
	}

	private void screech(int age) {
		face(3);
		if (age == 26) {
			boss.roar(1.1F);
		}
		for (int i = 0; i < GREAT_BEATS.length; i++) {
			if (age == GREAT_BEATS[i] - 10) {
				BossEffect.wave(boss, waveGround(boss.position()), 0.6F, 42, 10, medium());
			}
			// Every second ring comes back from two pillars on opposite sides.
			if (age == GREAT_BEATS[i] + 6 && i % 2 == 1) {
				int pillar = nearest(spot()) + i;
				echo(pillar % 8, 24);
				echo((pillar + 4) % 8, 24);
			}
		}
	}
}
