package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Nets take away the room, then the legs come. From half health its light jumps between mirrors. */
public final class PrismaraFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Nets that hold whoever steps on them. */
		WEB(68),
		/** Six stabs of its front legs while it walks forward. */
		STABS(66),
		/** A fan of shards. */
		FAN(54),
		LEAP(66),
		/** Light that jumps from mirror to mirror. */
		MIRRORS(140),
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
			return this == STABS || this == LEAP;
		}

		@Override
		public boolean airborne() {
			return this == LEAP;
		}
	}

	static final List<Attack> ATTACKS = List.of(new Attack(Move.STABS, 5, 0, 16, false), everywhere(Move.LEAP, 3), from(Move.WEB, 3, 6), from(Move.FAN, 4, 6));

	private final List<Vec3> mirrors = new ArrayList<>();

	PrismaraFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.MIRRORS;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 7;
	}

	@Override
	protected double headHeight() {
		return 4;
	}

	@Override
	protected List<Attack> attacks() {
		return ATTACKS;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.LEAP || move == Move.FAN;
	}

	@Override
	protected double stride() {
		return 1.8;
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case WEB -> {
				face(6);
				if (age == 18 || age == 30 || age == 42) {
					boss.sound(ModSounds.WEB, 1.2F);
					for (LivingEntity victim : victims(level)) {
						lob(boss.position(), victim.position(), 3, 24, 140, light());
						if (boss.enraged()) {
							lob(boss.position(), around(victim.position(), 6, 10), 3, 26, 140, light());
						}
					}
				}
			}
			case STABS -> stabs(age);
			case FAN -> {
				if (age < 14) {
					face(12);
				}
				if (age == 26 || age == 38 && boss.enraged()) {
					boss.sound(ModSounds.CRYSTAL_STRIKE, 1.4F);
					shoot(0.75F, medium());
				}
				if (age == 14 || age == 26 && boss.enraged()) {
					boss.sound(ModSounds.CRYSTAL_WARNING, 0.8F);
					// Gaps wide enough to stand in, and the second fan flies through those of the first one.
					lanes(boss.position().add(0, 1.4, 0).add(forward(boss.getYRot()).scale(2.5)), age == 14 ? 7 : 6, 16, 12);
				}
			}
			case LEAP -> leap(age);
			case MIRRORS -> mirrors(age);
			default -> { }
		}
	}

	private void stabs(int age) {
		if (age < 2) {
			face(20);
		}
		if (age == 2) {
			from = boss.position();
			boss.sound(ModSounds.PRISMARA_HURT, 0.7F);
		}
		int stab = (age - 2) / 6;
		if (age >= 2 && (age - 2) % 6 == 0 && stab < 6) {
			Vec3 way = forward(boss.getYRot());
			double side = stab % 2 == 0 ? 1.2 : -1.2;
			Vec3 spot = from.add(way.scale(4.4 + stab * 2.1)).add(-way.z * side, 0, way.x * side);
			BossEffect.circle(boss, ground(spot), 2.3F, 16, medium());
		}
		if (age > 16 && age < 48 && flat(boss.position().subtract(home)) < WALK_RADIUS + 4) {
			step(forward(boss.getYRot()), 0.33);
		}
	}

	private void leap(int age) {
		if (age == 3) {
			from = boss.position();
			to = inside(spot(), WALK_RADIUS);
			BossEffect.circle(boss, ground(to), 4.6F, 33, medium());
		}
		if (age > 3 && age < 16 && flat(to.subtract(from)) > 1) {
			turn(yaw(to.subtract(from)), 20);
		}
		if (age == 17) {
			boss.sound(ModSounds.WEB, 0.7F);
		}
		jumping(age, 16, 36, 7);
		if (age == 36) {
			BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 18, 0, light());
		}
	}

	private void mirrors(int age) {
		face(2);
		if (age == 22) {
			mirrors.clear();
			double turn = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < 5; i++) {
				double angle = turn + i * Math.PI * 2 / 5;
				Vec3 spot = ground(inside(home.add(Math.cos(angle) * 19, 0, Math.sin(angle) * 19), WALK_RADIUS));
				mirrors.add(spot);
				BossEffect.prop(boss, spot, 0, 104);
			}
			boss.sound(ModSounds.CRYSTAL_STRIKE, 0.7F);
		}
		if (age < 34 || age > 100 || (age - 34) % 16 != 0) {
			return;
		}
		// From the boss to a mirror, on through its target and then to two more.
		List<Vec3> way = new ArrayList<>(mirrors);
		Collections.shuffle(way, new Random(random().nextLong()));
		Vec3 last = boss.position();
		for (int i = 0; i < 4; i++) {
			Vec3 next = way.get(i);
			ray(last, next);
			last = next;
		}
		Vec3 through = spot().subtract(last).multiply(1, 0, 1);
		if (through.lengthSqr() > 1) {
			ray(last, last.add(through.normalize().scale(Math.min(40, through.length() + 12))));
		}
	}

	private void ray(Vec3 a, Vec3 b) {
		BossEffect.line(boss, ground(a), yaw(b.subtract(a)), (float) flat(b.subtract(a)), 1.8F, 20, medium());
	}
}
