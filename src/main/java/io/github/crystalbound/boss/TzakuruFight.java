package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.core.Element;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Wears the mask of one element and fights with it. Weapons and spells that beat this element hurt far more and break the mask after some
 * hits, all others hurt less. From half health it wears two halves at once.
 */
public final class TzakuruFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** Both fists from above. */
		SLAM(64),
		/** One hand sweeps the ground. */
		PALM(56),
		/** Puts on another mask. */
		CHANGE(46),
		/** Fire: three waves of flames. */
		BLAZE(84),
		/** Plant: roots in lines. */
		ROOTS(78),
		/** Earth: claps three times, and the ground jumps. */
		QUAKE(88),
		/** Lightning strikes wherever players run. */
		BOLTS(90),
		/** Water: three waves in half circles. */
		TIDE(92),
		/** All five masks one after another. */
		JUDGE(220),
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
			return this == SLAM || this == PALM;
		}
	}

	private static final List<Attack> HANDS = List.of(close(Move.SLAM, 5, 13), close(Move.PALM, 5, 11));
	/** In the order of the elements. */
	private static final List<Move> MAGIC = List.of(Move.BLAZE, Move.ROOTS, Move.QUAKE, Move.BOLTS, Move.TIDE);
	private static final BossBarColor[] BARS = {BossBarColor.RED, BossBarColor.GREEN, BossBarColor.WHITE, BossBarColor.YELLOW, BossBarColor.BLUE};
	private static final BossKind[] LOOKS = {BossKind.CINDRAK, BossKind.TZAKURU, BossKind.VESPERGONG, BossKind.NOCTYRR, BossKind.KARKATHEL};
	private static final int MASKS = 5;
	/** Attacks with one mask before it takes another one. */
	private static final int TURNS = 4;
	/** Hits with the right element until a mask breaks. */
	private static final int BREAKS = 7;
	private static final double RIGHT = 1.6;
	private static final double OTHER = 0.8;
	private static final double WRONG = 0.45;
	/** Behind its hands. */
	private static final int SWAP = 22;
	private static final int[] JUDGED = {24, 56, 88, 120, 152};

	private static final List<String> LIMBS = List.of("base_foot", "waist", "belly", "chest", "head", "arm_r", "arm_r_fore", "hand_r", "arm_l", "arm_l_fore", "hand_l", "hang0", "hang1", "hang2", "hang3", "hang4");

	private int turns;
	private int cracks;

	TzakuruFight(Beast boss) {
		super(boss);
		int first = boss.getRandom().nextInt(MASKS);
		wear(first, first);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected BossMove big() {
		return Move.JUDGE;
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
		return 9;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.18 : 0.14;
	}

	/** Its stone floats. */
	@Override
	protected double stride() {
		return 0;
	}

	// ---- masks ----
	/** The masks on its face: number of the right half + 1, and eight times that of the left half + 1. */
	public static int form(int right, int left) {
		return right + 1 + (left + 1 << 3);
	}

	private List<Element> worn() {
		int form = boss.form();
		return IntStream.of((form & 7) - 1, (form >> 3) - 1).distinct().mapToObj(n -> Element.values()[n]).toList();
	}

	@Override
	public double elementFactor(Element element, double strong) {
		List<Element> worn = worn();
		// With two halves the better one counts.
		if (worn.stream().anyMatch(element::beats)) {
			return RIGHT * strong / Element.STRONG;
		}
		return worn.stream().allMatch(mask -> mask == element || mask.beats(element)) ? WRONG : OTHER;
	}

	@Override
	protected void struck(Element element) {
		if (boss.move().helpless() || boss.move() == Move.JUDGE || boss.move() == Move.CHANGE || worn().stream().noneMatch(element::beats) || ++cracks < BREAKS) {
			return;
		}
		cracks = 0;
		turns = TURNS;
		boss.sound(ModSounds.MASK_BREAK, 1);
		if (boss.level() instanceof ServerLevel level) {
			Vec3 face = part("head", 0, -6, -8);
			level.sendParticles(ParticleTypes.CRIT, true, true, face.x, face.y, face.z, 60, 0.8, 0.8, 0.8, 0.4);
		}
		order(Move.DAZED);
	}

	private void wear(int right, int left) {
		boss.setForm(form(right, left));
		boss.tint(BARS[right]);
		cracks = 0;
	}

	/** Its magic looks like the element. */
	@Override
	protected BossKind look() {
		int spell = MAGIC.indexOf(boss.move());
		return LOOKS[spell >= 0 ? spell : (boss.form() & 7) - 1];
	}

	/** Never one that it already wears. */
	private void swap() {
		List<Integer> rest = new ArrayList<>(IntStream.range(0, MASKS).filter(n -> !worn().contains(Element.values()[n])).boxed().toList());
		int right = rest.remove(random().nextInt(rest.size()));
		int left = boss.enraged() ? rest.get(random().nextInt(rest.size())) : right;
		wear(right, left);
		turns = 0;
	}

	@Override
	protected List<Attack> attacks() {
		if (turns >= TURNS || boss.enraged() && worn().size() < 2) {
			return List.of(everywhere(Move.CHANGE, 1));
		}
		turns++;
		List<Attack> attacks = new ArrayList<>(HANDS);
		worn().forEach(mask -> attacks.add(from(MAGIC.get(mask.ordinal()), 7, 0)));
		return varied(attacks);
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.PALM;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.PALM;
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case SLAM -> {
				if (age < 10) {
					face(8);
				}
				if (age == 8) {
					BossEffect.circle(boss, ground(ahead(7.2, 0)), 5, 22, medium());
					BossEffect.ring(boss, waveGround(ahead(7.2, 0)), 0.5F, 26, 22, light());
				}
			}
			case PALM -> {
				if (age < 8) {
					face(8);
				}
				if (age == 8) {
					arc(level, 7.6, 66, 6, 3.6F, 18, boss.mirrored() ? 1 : -1, medium());
				}
				if (age == 23) {
					boss.sound(ModSounds.SWIPE, 0.6F);
				}
			}
			case CHANGE -> {
				face(4);
				if (age == 6) {
					boss.sound(ModSounds.MASK_CHANGE, 1);
				}
				if (age == SWAP) {
					swap();
				}
				if (age == 30) {
					BossEffect.ring(boss, waveGround(boss.position()), 0.5F, 16, 0, light());
				}
			}
			case BLAZE -> {
				face(3);
				if (age == 4 || age == 20 || age == 36) {
					blaze(level, boss.enraged() ? 4 : 3);
				}
			}
			case ROOTS -> {
				face(age < 16 ? 8 : 2);
				if (age == 6 || age == 26 || age == 46 && boss.enraged()) {
					roots(age == 26 ? 15 : 0);
				}
			}
			case QUAKE -> {
				face(3);
				if (age == 4 || age == 22 || age == 40) {
					quake((age - 4) / 18);
				}
			}
			case BOLTS -> {
				if (age >= 4 && age <= 64 && (age - 4) % (boss.enraged() ? 9 : 12) == 0) {
					bolts(level);
				}
			}
			case TIDE -> {
				face(4);
				if (age == 6 || age == 28 || age == 48) {
					tide(20, age == 28);
				}
			}
			case JUDGE -> judge(level, age);
			default -> { }
		}
	}

	private void blaze(ServerLevel level, int count) {
		for (LivingEntity victim : victims(level)) {
			BossEffect.pillar(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 2.4F, 26, 40, light(), false);
			double first = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < count; i++) {
				double angle = first + i * Math.PI * 2 / count;
				Vec3 at = victim.position().add(Math.cos(angle) * 8, 0, Math.sin(angle) * 8);
				BossEffect.pillar(boss, ground(inside(at, CHARGE_RADIUS)), 2.4F, 26, 40, light(), false);
			}
		}
	}

	private void roots(double shift) {
		int count = boss.enraged() ? 5 : 3;
		float length = (float) Math.min(42, Math.max(22, distance() + 10));
		for (int i = 0; i < count; i++) {
			BossEffect.line(boss, ground(ahead(3, 0)), yawTo(spot()) + (float) ((i - (count - 1) / 2.0) * 30 + shift), length, 2.8F, 24, medium());
		}
	}

	/** Rings of ground that jump, from the inside to the outside. */
	private void quake(int n) {
		BossEffect.donut(boss, ground(boss.position()), n == 0 ? 0 : 7 + 8 * (n - 1), 7 + 8 * n, 22, medium(), false);
		if (boss.enraged()) {
			BossEffect.circle(boss, ground(spot()), 3, 24, light());
		}
	}

	private void bolts(ServerLevel level) {
		for (LivingEntity victim : victims(level)) {
			BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 2.6F, 22, medium());
			BossEffect.circle(boss, ground(inside(around(victim.position(), 6, 12), CHARGE_RADIUS)), 2.6F, 22, medium());
		}
	}

	private void tide(int delay, boolean second) {
		BossEffect.wave(boss, waveGround(boss.position()), second ? 0.42F : 0.55F, 44, delay, medium());
		if (boss.enraged()) {
			BossEffect.wave(boss, waveGround(boss.position()), second ? 0.42F : 0.55F, 44, delay + 16, light());
		}
	}

	private void judge(ServerLevel level, int age) {
		face(2);
		for (int n = 0; n < MASKS; n++) {
			if (age == JUDGED[n] - 8) {
				boss.sound(ModSounds.MASK_CHANGE, 0.8F + 0.1F * n);
				boss.setForm(form(n, n));
				boss.tint(BARS[n]);
			}
			if (age == JUDGED[n]) {
				switch (n) {
					case 0 -> blaze(level, 5);
					case 1 -> roots(0);
					case 2 -> quake(1);
					case 3 -> bolts(level);
					default -> tide(8, false);
				}
			}
		}
		if (age == 150) {
			BossEffect.circle(boss, ground(boss.position()), 12, 30, heavy(), true);
		}
		if (age == 180) {
			boss.roar(0.7F);
			// Whatever it wore, it is a new one now.
			swap();
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case SLAM -> age == 30 ? 1.6F : 0;
			case QUAKE -> age == 26 || age == 44 || age == 62 ? 1.3F : 0;
			case ROOTS -> age > 24 && age < 60 && age % 6 == 0 ? 0.35F : 0;
			case JUDGE -> age == 180 ? 2.6F : 0;
			default -> 0;
		};
	}
}
