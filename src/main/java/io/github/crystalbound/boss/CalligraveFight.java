package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A king of paper who folds himself: as a tower he writes with ink, as a crane he dives and beats his wings, as a crab he clamps and
 * runs sideways, as a blade he cuts. From half health he also cuts copies of himself out of paper. One hit tears them.
 */
public final class CalligraveFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** The tower: three strokes of the brush throw ink that stays on the ground. */
		INK(76),
		/** The tower: tears sheets out of his fan that become copies of him. */
		COPIES(72),
		/** The crane shoots down along a lane. */
		DIVE(88),
		/** The crane beats its wings three times and sends sheets as sharp as knives. */
		GALE(96),
		/** The crab: the right pincer, the left one, then both. */
		CLAMP(100),
		/** The crab runs sideways, twice. */
		SCUTTLE(104),
		/** The blade falls forward three times. */
		CUT(104),
		/** The blade flies over somebody and falls with its point down. */
		PLUNGE(88) {
			@Override
			public boolean airborne() {
				return true;
			}
		},
		/** A sign in the air, and what it says happens. Whoever runs through its wet ink crosses it out. */
		WORD(136),
		/** Half of the floor turns over like a page. */
		PAGE(124),
		/** Blade and crane at their largest. */
		UNFOLD(186),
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
			return this == CLAMP || this == PLUNGE;
		}
	}

	static final List<Attack> ATTACKS = List.of(close(Move.CLAMP, 5, 13), close(Move.CUT, 5, 17), from(Move.DIVE, 4, 8), from(Move.SCUTTLE, 4, 6),
			from(Move.GALE, 4, 7), from(Move.INK, 3, 0), everywhere(Move.PLUNGE, 3), everywhere(Move.WORD, 4), everywhere(Move.PAGE, 4));
	private static final Attack COPIES = from(Move.COPIES, 6, 0);

	private static final List<String> LIMBS = List.of("core", "step0", "step2", "step4", "shaft", "head", "arm_r", "arm_r_fore", "hand_r", "arm_l", "arm_l_fore", "hand_l",
			"crane", "bill", "wing_r0", "wing_l0", "crab", "pincer_r", "pincer_l", "blade", "steel0", "steel1", "steel2");
	private static final int[] STROKES = {20, 33, 46};
	private static final int[] CUTS = {32, 52, 72};
	private static final int[] BEATS = {30, 48, 66};
	private static final int[] WAVES = {110, 130, 150};
	/** The crane and the crab need so long to take their form. */
	private static final int FOLDED = 16;

	private static final int SPOKEN = 108;
	private static final int[] TURNS = {66, 104};
	private static final double FOLD = 2.8;

	private float aimed;
	/** 0 fire, 1 fall, 2 wind. */
	private int word;
	private float fold;

	CalligraveFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected BossMove big() {
		return Move.UNFOLD;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 8;
	}

	@Override
	protected double headHeight() {
		return 11;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.17 : 0.13;
	}

	/** His slabs glide. */
	@Override
	protected double stride() {
		return 0;
	}

	@Override
	protected List<Attack> attacks() {
		return varied(boss.enraged() && copies() == 0 ? Stream.concat(ATTACKS.stream(), Stream.of(COPIES)).toList() : ATTACKS);
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.CLAMP;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.DIVE;
	}

	// ---- copies ----
	/** How many copies of him there are right now. */
	public int copies() {
		return boss.level().getEntitiesOfClass(PaperCopy.class, boss.getBoundingBox().inflate(70), copy -> copy.isAlive() && copy.isCopyOf(boss)).size();
	}

	private void cutOut(ServerLevel level, int count) {
		for (int i = 0; i < count; i++) {
			// Spread around whoever he fights, so that their lines come from different sides.
			double angle = Math.toRadians(yawTo(spot()) + (i + 0.5 - count / 2.0) * 110 + random().nextInt(30));
			Vec3 at = ground(inside(spot().add(-Math.sin(angle) * 11, 0, Math.cos(angle) * 11), CHARGE_RADIUS - 2));
			PaperCopy copy = ModEntities.PAPER_COPY.create(level, EntitySpawnReason.MOB_SUMMONED);
			copy.snapTo(at.x, at.y, at.z, yaw(spot().subtract(at)), 0);
			copy.belongTo(boss, 12 + 24 * i);
			level.addFreshEntity(copy);
			level.sendParticles(ParticleTypes.POOF, at.x, at.y + 1.8, at.z, 14, 0.5, 1, 0.5, 0.03);
		}
		boss.sound(ModSounds.PAPER_FOLD, 1.2F);
	}

	/** Where a copy ends that glides at somebody. */
	Vec3 beyond(Vec3 from, Vec3 victim) {
		Vec3 way = forward(yaw(victim.subtract(from)));
		return from.add(way.scale(Math.max(4, Math.min(flat(victim.subtract(from)) + 7, exit(from, way, CHARGE_RADIUS)))));
	}

	float copyDamage() {
		return light();
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		boolean folds = move != Move.INK && move != Move.COPIES && move != Move.UNFOLD && move != Move.WORD && move != Move.PAGE;
		if (folds && (age == 4 || age == move.length(boss.bossKind()) - 14)) {
			boss.sound(ModSounds.PAPER_FOLD, 1);
		}
		switch ((Move) move) {
			case WORD -> word(level, age);
			case PAGE -> page(level, age);
			case INK -> ink(level, age);
			case COPIES -> {
				face(3);
				if (age == 24) {
					cutOut(level, 3);
				}
			}
			case DIVE -> {
				if (age < FOLDED) {
					face(10);
				}
				if (age == 18) {
					aim(9, 5.4F, 28);
				}
				if (age == 41) {
					boss.sound(ModSounds.WING, 0.8F);
				}
				if (rushing(age, 46, 60)) {
					rush(level, 2.5, 3, medium());
				}
			}
			case GALE -> gale(age);
			case CLAMP -> clamp(age);
			case SCUTTLE -> scuttle(level, age);
			case CUT -> cut(age);
			case PLUNGE -> plunge(age);
			case UNFOLD -> unfold(age);
			default -> { }
		}
	}

	// ---- what he writes comes true ----
	private void word(ServerLevel level, int age) {
		face(4);
		if (age == 20) {
			clear(level, ArenaThing.Look.INK);
			word = random().nextInt(3);
			hint(level, "calligrave.word" + word);
			boss.sound(ModSounds.SWIPE, 0.6F);
			thing(ArenaThing.Look.WORD, ahead(5, 0).add(0, 8, 0), boss.getYRot(), SPOKEN - 16).mood(word).numbered(0, 0);
			int count = boss.enraged() ? 4 : 3;
			double first = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < count; i++) {
				double angle = first + i * Math.PI * 2 / count;
				Vec3 at = ground(inside(spot().add(Math.cos(angle) * 6.5, 0, Math.sin(angle) * 6.5), CHARGE_RADIUS - 2));
				thing(ArenaThing.Look.INK, at, random().nextFloat() * 360, SPOKEN - 16).onTick(patch -> {
					if (patch.tickCount > 8 && level.getPlayers(p -> !p.isSpectator() && patch.touches(p)).size() > 0) {
						patch.sound(ModSounds.PAPER_FOLD, 1.5F, 1.4F);
						patch.vanish(level, true);
						if (things(ArenaThing.Look.INK).isEmpty()) {
							cross(level);
						}
					}
				});
			}
		}
		if (age > 40 && age < SPOKEN && age % 10 == 0) {
			// The closer it comes, the louder.
			boss.sound(ModSounds.PAPER_FOLD, 0.6F + age / 120F);
			things(ArenaThing.Look.WORD).forEach(sign -> puff(level, word == 0 ? ParticleTypes.FLAME : word == 1 ? ParticleTypes.FALLING_OBSIDIAN_TEAR : ParticleTypes.CLOUD, sign.position().add(0, 3, 0), age / 5, 1.6, 0.05));
		}
		if (age == SPOKEN && !things(ArenaThing.Look.INK).isEmpty()) {
			clear(level, ArenaThing.Look.INK);
			clear(level, ArenaThing.Look.WORD);
			boss.sound(ModSounds.SHOCKWAVE, 0.7F);
			for (LivingEntity victim : victims(level)) {
				switch (word) {
					case 0 -> {
						puff(level, ParticleTypes.FLAME, victim.position().add(0, 1, 0), 120, 1.2, 0.15);
						boss.strike(level, victim, medium(), 0.4, true);
						if (boss.canHit(victim)) {
							victim.igniteForSeconds(4);
						}
					}
					case 1 -> {
						boss.strike(level, victim, light(), 0, true);
						if (boss.canHit(victim)) {
							victim.setDeltaMovement(0, 1.35, 0);
							victim.hurtMarked = true;
						}
						// The way down is worse.
						BossEffect.circle(boss, ground(victim.position()), 3.4F, 34, medium()).tell(Tell.SOUND);
					}
					default -> {
						puff(level, ParticleTypes.GUST, victim.position().add(0, 1, 0), 12, 1.5, 0);
						boss.strike(level, victim, medium(), 3.4, true);
					}
				}
			}
		}
	}

	private void cross(ServerLevel level) {
		if (boss.move() != Move.WORD) {
			return;
		}
		things(ArenaThing.Look.WORD).forEach(sign -> {
			puff(level, ParticleTypes.SQUID_INK, sign.position().add(0, 3, 0), 90, 1.6, 0.1);
			sign.vanish(level, true);
		});
		hint(level, "calligrave.crossed");
		chip(0.04);
		overwhelm();
	}

	/** Lifts the half where nobody is and lays it onto the other one. On the fold, and where the page was, nothing happens. */
	private void page(ServerLevel level, int age) {
		if (age < 14) {
			face(6);
		}
		for (int i = 0; i < (boss.enraged() ? 2 : 1); i++) {
			int down = TURNS[i];
			if (age == down - (i == 0 ? 50 : 34)) {
				Vec3 out = spot().subtract(home);
				if (i == 0) {
					// The sheet lies on the other side of the fold.
					fold = flat(out) < 1 ? boss.getYRot() : yaw(out) + 180;
					hint(level, "calligrave.page");
				} else {
					fold += 180;
				}
				float turn = 180F / (down - age);
				boss.sound(ModSounds.PAPER_FOLD, 0.5F);
				thing(ArenaThing.Look.PAGE, ground(home).add(0, 0.06, 0), fold, down - age + 12).onTick(sheet -> sheet.setXRot(-Math.min(180, sheet.tickCount * turn) / 2));
			}
			if (age > down - 30 && age < down && age % 6 == 0) {
				boss.sound(ModSounds.WING, 0.5F);
			}
			if (age == down) {
				Vec3 way = forward(fold + 180);
				boss.sound(ModSounds.SHOCKWAVE, 0.6F);
				for (LivingEntity victim : victims(level)) {
					Vec3 at = victim.position().subtract(home);
					double deep = at.x * way.x + at.z * way.z;
					if (deep > FOLD) {
						puff(level, ParticleTypes.POOF, victim.position().add(0, 0.5, 0), 40, 1.2, 0.1);
						boss.strike(level, victim, heavy(), 1.2, true);
					} else if (deep > -FOLD && boss.canHit(victim)) {
						// Slides along the fold.
						Vec3 along = forward(fold + 90).scale(victim.getLookAngle().dot(forward(fold + 90)) < 0 ? -1.5 : 1.5);
						victim.setDeltaMovement(along.x, 0.2, along.z);
						victim.hurtMarked = true;
					}
				}
			}
		}
	}

	private void ink(ServerLevel level, int age) {
		face(3);
		for (int stroke : STROKES) {
			if (age == stroke - 6) {
				boss.sound(ModSounds.SWIPE, 0.7F);
			}
			if (age != stroke) {
				continue;
			}
			for (LivingEntity victim : victims(level)) {
				lob(ahead(3, 0), victim.position(), 2.8F, 26, 110, light());
				for (int i = boss.enraged() ? 3 : 2; i > 0; i--) {
					lob(ahead(3, 0), around(victim.position(), 6, 13), 2.8F, 29, 110, light());
				}
			}
		}
	}

	private void gale(int age) {
		if (age < 14) {
			face(8);
		}
		for (int beat : BEATS) {
			if (age > beat && age < beat + 3) {
				face(20);
			}
			if (age == beat - 14) {
				lanes(ahead(2, 0).add(0, 3.4, 0), boss.enraged() ? 5 : 3, boss.enraged() ? 17 : 20, 14);
				boss.sound(ModSounds.WING, 0.9F);
			}
			if (age == beat) {
				shoot(1.5F, light());
				boss.sound(ModSounds.SWIPE, 0.8F);
			}
		}
	}

	private void clamp(int age) {
		if (age < 12 || age > 31 && age < 35 || age > 49 && age < 53) {
			face(12);
		}
		int side = boss.mirrored() ? -1 : 1;
		if (age == 12) {
			BossEffect.circle(boss, ground(ahead(7.6, 3.2 * side)), 3.7F, 18, medium());
		}
		if (age == 30) {
			boss.sound(ModSounds.SWIPE, 0.6F);
		}
		if (age == 35) {
			BossEffect.circle(boss, ground(ahead(7.6, -3.2 * side)), 3.7F, 13, medium());
		}
		if (age == 53) {
			BossEffect.circle(boss, ground(ahead(8, 0)), 5.2F, 17, medium());
			if (boss.enraged()) {
				BossEffect.ring(boss, waveGround(ahead(8, 0)), 0.5F, 26, 17, light());
			}
		}
	}

	private void scuttle(ServerLevel level, int age) {
		if (age < 14 || age > 48 && age < 52) {
			face(12);
		}
		if (age == 14) {
			aim(8, 7, 22);
		}
		if (age == 52) {
			aim(8, 7, 18);
		}
		if (rushing(age, 36, 48) || rushing(age, 70, 82)) {
			rush(level, 1.5, 2.9, medium());
			if (age % 3 == 0) {
				boss.sound(ModSounds.SWIPE, 1.4F);
			}
		}
	}

	private void cut(int age) {
		if (age < 10) {
			face(12);
		}
		for (int hit : CUTS) {
			if (age == hit - 20) {
				aimed = yawTo(spot());
				for (int i = boss.enraged() ? -1 : 0; i <= (boss.enraged() ? 1 : 0); i++) {
					BossEffect.line(boss, ground(boss.position()), aimed + i * 38, 17, 3.4F, 20, medium());
				}
			}
			if (age >= hit - 20 && age < hit - 4) {
				// Turns to its line while it is lifted.
				turn(aimed, 14);
			}
			if (age == hit - 5) {
				boss.sound(ModSounds.SWIPE, 0.7F);
			}
		}
	}

	private void plunge(int age) {
		if (age < FOLDED) {
			face(8);
		}
		if (age == 20) {
			from = boss.position();
			to = inside(spot(), WALK_RADIUS + 6);
			BossEffect.circle(boss, ground(to), 5, 28, medium());
		}
		jumping(age, 24, 44, 6);
		if (age == 42) {
			boss.sound(ModSounds.SWIPE, 0.5F);
		}
		if (age == 48) {
			BossEffect.ring(boss, waveGround(boss.position()), 0.5F, 26, 0, light());
			if (boss.enraged()) {
				// Cracks run out from where it sticks.
				float first = random().nextInt(60);
				for (int i = 0; i < 6; i++) {
					BossEffect.line(boss, ground(boss.position()), first + i * 60, 24, 2.4F, 24, light());
				}
			}
		}
	}

	private void unfold(int age) {
		if (age < 14) {
			face(6);
		}
		if (age == 20) {
			boss.sound(ModSounds.BREATH_CHARGE, 0.6F);
			BossEffect.circle(boss, ground(boss.position()), 12, 50, heavy(), true);
		}
		if (age == 46 || age == 90 || age == 172) {
			boss.sound(ModSounds.PAPER_FOLD, 0.7F);
		}
		if (age == 70) {
			boss.roar(0.8F);
		}
		for (int wave : WAVES) {
			if (age == wave - 12) {
				boss.sound(ModSounds.WING, 0.6F);
			}
			if (age == wave) {
				BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 38, 0, light());
				boss.sound(ModSounds.SHOCKWAVE, 1.1F);
			}
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case CLAMP -> age == 30 || age == 48 ? 0.9F : age == 70 ? 1.5F : 0;
			case CUT -> age == 32 || age == 52 || age == 72 ? 1.2F : 0;
			case PLUNGE -> age == 48 ? 1.8F : 0;
			case SCUTTLE -> age > 34 && age < 48 && age % 3 == 0 || age > 68 && age < 82 && age % 3 == 0 ? 0.4F : 0;
			case PAGE -> age == TURNS[0] || age == TURNS[1] && boss.enraged() ? 2 : 0;
			case UNFOLD -> age == 70 ? 2.6F : age == 110 || age == 130 || age == 150 ? 1 : age > 24 && age < 42 && age % 4 == 0 ? 0.5F : 0;
			default -> 0;
		};
	}
}
