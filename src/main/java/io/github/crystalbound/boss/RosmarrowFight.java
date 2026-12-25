package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A pure duel, without any mark on the ground: the sword itself shows the next stroke. High is a long blow straight ahead, low a sweep to
 * jump over, and from the side one that has to be blocked. Every hit heals the knight, but nearly everything can be blocked, and some perfect blocks bring it to its knees.
 * From half health its combo becomes longer, and the last stroke comes late.
 */
public final class RosmarrowFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** From the right, from the left and from above. */
		CUT(82),
		/** Four strokes and a late one. */
		DUEL(132),
		/** Runs at somebody with its point first. */
		THRUST(72),
		/** Turns twice with its sword stretched out. */
		WHIRL(88),
		/** Throws petals from the blade. */
		PETALS(86),
		/** Falls on somebody with its sword. */
		LEAP(86) {
			@Override
			public boolean airborne() {
				return true;
			}
		},
		/** The blade high: a long, narrow blow. A step aside is enough. */
		HIGH(56),
		/** The blade low: goes over the ground, whoever jumps is safe. */
		LOW(54),
		/** The blade at the side: wide, and too fast to run from. */
		SIDE(54),
		/** Raises the sword, stops, and strikes late. */
		FEINT(96),
		/** Bows. Whoever strikes now makes the knight angry, whoever bows as well calms it. */
		SALUTE(104),
		/** Thorns all over the arena, and four strokes. */
		GARDEN(222),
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
			return this != GARDEN;
		}
	}

	private static final Attack CUT = close(Move.CUT, 7, 13);
	private static final Attack DUEL = close(Move.DUEL, 8, 13);
	private static final List<Attack> REST = List.of(from(Move.THRUST, 5, 8), new Attack(Move.WHIRL, 3, 0, 12, true), from(Move.PETALS, 3, 8), from(Move.LEAP, 3, 9),
			close(Move.HIGH, 4, 13), close(Move.LOW, 4, 11), close(Move.SIDE, 4, 11), close(Move.FEINT, 4, 13), new Attack(Move.SALUTE, 2, 0, 24, false));
	private static final int BOW = 22;
	private static final int UP = 78;
	private static final int ANGER = 240;
	private static final int CALM = 300;
	/** So long somebody has to crouch before the knight while it bows. */
	private static final int RETURNED = 14;

	private static final int[] CUTS = {22, 38, 56};
	private static final int[] DUELS = {20, 34, 48, 62, 104};
	private static final int[] DANCE = {120, 136, 152};
	/** The marks appear so long before a stroke: enough for a step back, or for the shield. */
	private static final int MARK = 16;
	/** What a hit gives back, as a part of the damage. */
	private static final float THIRST = 1.4F;
	private static final int PARRIES = 5;
	private static final int FORGET = 300;
	private static final double SWORD = 8;

	private static final List<String> LIMBS = List.of("hips", "leg_r", "leg_r_shin", "leg_r_foot", "leg_l", "leg_l_shin", "leg_l_foot", "waist", "chest", "head", "arm_r", "arm_r_fore", "arm_l", "arm_l_fore");

	private int parries;
	private int angryUntil;
	private int calmUntil;
	private int bowed;
	private boolean struck;
	private int lastParry;

	RosmarrowFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected List<Attack> attacks() {
		return varied(Stream.concat(Stream.of(boss.enraged() ? DUEL : CUT), REST.stream()).toList());
	}

	@Override
	protected BossMove big() {
		return Move.GARDEN;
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
		return 10;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.25 : 0.2;
	}

	@Override
	protected double stride() {
		return 4.6;
	}

	// ---- honour ----
	private boolean bowing() {
		return boss.move() == Move.SALUTE && boss.moveTime(0) > BOW && boss.moveTime(0) < UP;
	}

	/** Anger makes every stroke faster. */
	@Override
	protected boolean quick(BossMove move) {
		return boss.tickCount < angryUntil && move.ordinal() > BossMove.DEATH && move != Move.GARDEN && !move.helpless();
	}

	@Override
	protected void struck(io.github.crystalbound.core.Element element) {
		if (bowing()) {
			struck = true;
		}
	}

	private void salute(ServerLevel level, int age) {
		if (age < BOW) {
			face(6);
			bowed = 0;
			struck = false;
		}
		if (age == BOW) {
			boss.sound(ModSounds.STEEL, 0.5F);
		}
		if (struck && age < UP) {
			angryUntil = boss.tickCount + ANGER;
			calmUntil = 0;
			boss.roar(1.2F);
			tell(level, "message.crystalbound.salute.angry");
			level.sendParticles(ParticleTypes.ANGRY_VILLAGER, true, true, boss.getX(), boss.getY() + headHeight(), boss.getZ(), 12, 1.5, 0.6, 1.5, 0);
			start(boss.enraged() ? Move.DUEL : Move.CUT);
			return;
		}
		if (age > BOW && age < UP) {
			bowed = level.getPlayers(p -> boss.canHit(p) && near(p) && p.isCrouching() && flat(p.position().subtract(boss.position())) < 16).isEmpty() ? 0 : bowed + 1;
			if (bowed == RETURNED) {
				calmUntil = boss.tickCount + CALM;
				angryUntil = 0;
				tell(level, "message.crystalbound.salute.calm");
				boss.sound(ModSounds.PETALS, 0.8F);
				level.sendParticles(ParticleTypes.CHERRY_LEAVES, true, true, boss.getX(), boss.getY() + 6, boss.getZ(), 80, 3, 3, 3, 0);
			}
		}
	}

	private void tell(ServerLevel level, String key) {
		level.getPlayers(this::near).forEach(p -> p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(key)));
	}

	// ---- blood and steel ----
	@Override
	protected void afterHit(LivingEntity victim) {
		if (boss.isDeadOrDying()) {
			return;
		}
		if (boss.tickCount < calmUntil) {
			// It fights without thirst as long as it feels honoured.
			return;
		}
		boss.heal(light() * THIRST);
		if (boss.level() instanceof ServerLevel level) {
			Vec3 from = victim.position().add(0, 1.2, 0);
			Vec3 way = part("chest", 0, -6, -6).subtract(from);
			for (int i = 0; i < 24; i++) {
				Vec3 at = from.add(way.scale(i / 24.0));
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()), true, true, at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0);
			}
		}
	}

	@Override
	public void parried(ServerPlayer player) {
		parries = boss.tickCount - lastParry > FORGET ? 1 : parries + 1;
		lastParry = boss.tickCount;
		boss.sound(ModSounds.STEEL, 1 + 0.1F * parries);
		if (parries >= PARRIES && !boss.move().helpless() && boss.move() != Move.GARDEN && !boss.isDeadOrDying()) {
			parries = 0;
			start(Move.DAZED);
		}
	}

	/** One stroke, announced shortly before it falls. The player has to look at the sword. */
	private void stroke(ServerLevel level, int age, int[] strokes, float last) {
		if (age < strokes[strokes.length - 1] - 4) {
			face(7);
			if (distance() > SWORD + 1.5) {
				step(spot().subtract(boss.position()), 0.36);
			}
		}
		for (int i = 0; i < strokes.length; i++) {
			boolean final_ = i == strokes.length - 1;
			if (age == strokes[i] - MARK) {
				boss.sound(ModSounds.STEEL, 0.75F);
			}
			if (age == strokes[i] - MARK) {
				BossEffect.circle(boss, ground(ahead(Math.min(SWORD, distance()), 0)), final_ ? 3.5F : 3.2F, MARK - 1, final_ ? last : light() * 0.8F);
			}
			if (age == strokes[i] - 2) {
				boss.sound(ModSounds.SWIPE, final_ ? 0.6F : 0.8F);
			}
		}
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case CUT -> stroke(level, age, CUTS, medium());
			case DUEL -> stroke(level, age, DUELS, light());
			case THRUST -> {
				if (age < 8) {
					face(9);
				}
				if (age == 8) {
					aim(6, 3.4F, 20);
					boss.sound(ModSounds.STEEL, 0.6F);
				}
				if (rushing(age, 28, 38)) {
					rush(level, 6, 2.6, medium());
				}
				if (age == 27) {
					boss.sound(ModSounds.SWIPE, 0.7F);
				}
			}
			case WHIRL -> {
				if (age < 12) {
					face(8);
				}
				if (age == 6) {
					for (int i = 0; i < 2; i++) {
						BossEffect.circle(boss, ground(boss.position()), 11.5F, 20 + 14 * i, medium());
					}
				}
				if (age == 22 || age == 36) {
					boss.sound(ModSounds.SWIPE, 0.6F);
				}
				if (age == 38 && boss.enraged()) {
					BossEffect.donut(boss, ground(boss.position()), 11.5F, 21, 20, medium(), false);
				}
			}
			case PETALS -> {
				face(5);
				if (age == 4 || age == 22 || age == 40) {
					petals(age == 40);
				}
				if (age == 22 || age == 40 || age == 58) {
					boss.sound(ModSounds.PETALS, 1);
				}
			}
			case LEAP -> {
				if (age < 10) {
					face(9);
				}
				if (age == 10) {
					from = boss.position();
					to = inside(ahead(Math.max(2, distance() - 5), 0), WALK_RADIUS);
					Vec3 point = ground(to.add(forward(boss.getYRot()).scale(6)));
					BossEffect.circle(boss, point, 5.5F, 34, heavy());
					BossEffect.ring(boss, waveGround(point), 0.55F, 28, 34, light());
				}
				jumping(age, 20, 43, 9);
			}
			case GARDEN -> garden(level, age);
			case SALUTE -> salute(level, age);
			case HIGH, FEINT -> {
				int strike = move == Move.HIGH ? 28 : boss.enraged() ? 70 : 62;
				if (age < strike - 9) {
					// It follows until shortly before the blow.
					face(move == Move.HIGH ? 7 : 5);
				}
				if (age == strike - 8) {
					BossEffect.line(boss, ground(boss.position()), boss.getYRot(), 15, 3.4F, 8, move == Move.HIGH ? medium() : heavy());
				}
				if (age == 26 && move == Move.FEINT) {
					// The blow that never comes.
					boss.sound(ModSounds.SWIPE, 0.9F);
				}
				if (age == strike - 2) {
					boss.sound(ModSounds.SWIPE, 0.6F);
				}
				if (age == strike && boss.enraged()) {
					BossEffect.wave(boss, waveGround(ahead(7, 0)), 0.5F, 14, 1, light());
				}
			}
			case LOW -> {
				if (age < 14) {
					face(8);
				}
				if (age == 12) {
					boss.sound(ModSounds.STEEL, 0.5F);
				}
				if (age == 14 || age == 30 && boss.enraged()) {
					// Only what touches the ground is hit.
					BossEffect.wave(boss, waveGround(boss.position()), 1.3F, 13, 12, medium());
				}
				if (age == 25) {
					boss.sound(ModSounds.SWIPE, 0.8F);
				}
			}
			case SIDE -> {
				if (age < 16) {
					face(9);
					if (distance() > SWORD) {
						step(spot().subtract(boss.position()), 0.4);
					}
				}
				if (age == 17) {
					arc(level, 6.5, 75, 7, 4.4F, 9, 0, medium());
				}
				if (age == 24) {
					boss.sound(ModSounds.SWIPE, 0.7F);
				}
			}
			default -> { }
		}
	}

	private void petals(boolean last) {
		int count = last || boss.enraged() ? 5 : 3;
		for (int i = 0; i < count; i++) {
			BossEffect.line(boss, ground(ahead(4, 0)), yawTo(spot()) + (i - (count - 1) / 2F) * 20, 34, 2.8F, 18, medium() * 0.85F);
		}
	}

	private void garden(ServerLevel level, int age) {
		if (age == 24) {
			boss.sound(ModSounds.THORNS, 1);
		}
		// Hedges of thorns turn around the knight, always with ways between them.
		if (age >= 14 && age <= 80 && (age - 14) % 22 == 0) {
			int beat = (age - 14) / 22;
			int rows = boss.enraged() ? 7 : 6;
			for (int i = 0; i < rows; i++) {
				BossEffect.line(boss, ground(boss.position()), beat * 26 + i * 360F / rows, 42, 4, 26, medium() * 0.6F);
			}
			for (LivingEntity victim : victims(level)) {
				BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 3, 26, medium() * 0.6F);
			}
		}
		if (age > 100 && age < 156) {
			stroke(level, age, DANCE, light() * 0.7F);
		}
		if (age == 156) {
			BossEffect.circle(boss, ground(ahead(7, 0)), 7.4F, 32, heavy() * 0.9F, true);
			BossEffect.ring(boss, waveGround(ahead(7, 0)), 0.6F, 42, 32, light());
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case CUT -> age == 56 ? 1.3F : 0;
			case DUEL -> age == 104 ? 1.8F : 0;
			case LEAP -> age == 44 ? 2.2F : 0;
			case GARDEN -> age == 24 ? 1.6F : age == 188 ? 2.6F : 0;
			default -> 0;
		};
	}
}
