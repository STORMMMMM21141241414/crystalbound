package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.Network;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.skill.Skills;
import io.github.crystalbound.story.end.HeraldInside;
import io.github.crystalbound.story.last.BlackoutPayload;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The last fight. Three times the full health, and he gets up again twice. He never grows: first a fast duel, then his shadow stands up and
 * only bright ground is safe, and at last everybody stands inside him. There he hangs on strands that have to be cut, and then the duel
 * goes on while the walls come closer. What he does everybody has seen before, because it all belongs to the bosses before him.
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
		/** Five blows of Vhoor: without a sound, only dust shows where. */
		SILENT(84),
		/** Three waves of sound to jump over. */
		HORN(90),
		/** Hands reach for everybody from below. Only from the second phase on. */
		HANDS(80),
		/** Cervane's herd runs over the island. Only in the second phase. */
		HERD(110),
		/** Morrowick's darkness: nearly nothing can be seen while he strikes from behind. Only in the second phase. */
		NIGHT(150),
		/** Orrevane's stars. Only in the third phase. */
		STARS(90),
		/** Lethewyn's water: whoever is hit forgets an ability. Only in the third phase. */
		FORGET(80),
		/** The great announcement: rings that come closer, and stars between them. */
		ANNOUNCE(150),
		/** The end of the third phase: everything closes around small places that stay free. */
		DEVOUR(230),
		/** On his knees, until he gets up again. */
		KNEEL(120),
		/** Hangs on the strands inside himself, out of reach, and calls down what he has. */
		HANG(320),
		/** The last strand is cut. */
		FALL(120),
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

		@Override
		public boolean airborne() {
			return this == HANG || this == FALL;
		}

		@Override
		public boolean helpless() {
			return this == DAZED || this == FALL;
		}
	}

	static final int PHASES = 3;
	private static final Attack COMBO = close(Move.COMBO, 5, 6);
	private static final Attack THRUST = from(Move.THRUST, 4, 4);
	private static final Attack BLINK = everywhere(Move.BLINK, 3);
	private static final Attack HORN = everywhere(Move.HORN, 2);
	private static final Attack HANDS = everywhere(Move.HANDS, 4);
	private static final Attack STARS = everywhere(Move.STARS, 4);
	private static final Attack SILENT = everywhere(Move.SILENT, 3);
	private static final Attack HERD = everywhere(Move.HERD, 3);
	private static final Attack NIGHT = everywhere(Move.NIGHT, 2);
	private static final Attack FORGET = everywhere(Move.FORGET, 3);
	static final List<List<Attack>> ATTACKS = List.of(List.of(COMBO, THRUST, BLINK, HORN, SILENT), List.of(COMBO, THRUST, BLINK, HANDS, HERD, NIGHT), List.of(COMBO, THRUST, BLINK, STARS, FORGET));

	/** {@link Boss#form()}: his shadow stands behind him, he hangs inside himself, and the strands are cut. */
	public static final int SHADOW = 1;
	public static final int HELD = 2;
	public static final int LOOSE = 3;
	/** His shadow gets up at this tick of the first {@link Move#KNEEL}, and bends down over everything at this one of the second. */
	public static final int RISES = 34;
	public static final int BENDS = 30;
	/** Then the screen is black for so long. */
	private static final int CLOSED = 56;
	private static final int BLACK = 74;
	/** How fast his shadow turns, in radians. */
	private static final double TURN = Math.toRadians(0.34);
	/** Ticks somebody may stand in his shadow before a hand reaches for them, and ticks until the walls come one block closer. */
	private static final int COLD = 14;
	private static final int CLOSER = 150;
	/** Ticks for which an ability is forgotten. */
	private static final int FORGOTTEN = 240;
	/** Every so often he does the same again at once, as Horolith did. */
	private static final int AGAIN = 3;
	/** Tick of {@link Move#KNEEL} at which he gets up with new strength. */
	private static final int UP = 96;
	private int phase = 1;
	private int attacks;
	private double turn;
	private int walls = HeraldInside.WIDE;
	private int closing;
	/** The place that stays free in {@link Move#DEVOUR}. */
	private Vec3 way = Vec3.ZERO;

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
		altitude = 0;
		boss.setSilent(false);
		boss.setHealth(1);
		start(Move.KNEEL);
		return true;
	}

	@Override
	boolean untouchable() {
		return boss.move() == Move.KNEEL || boss.move() == Move.HANG;
	}

	@Override
	protected BossMove big() {
		return phase == PHASES ? Move.DEVOUR : Move.ANNOUNCE;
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
		return move == Move.THRUST || move == Move.BLINK || phase == 1 && move == Move.COMBO;
	}

	@Override
	protected void prepare() {
		super.prepare();
		if (phase == 1) {
			repeats = ++attacks % AGAIN == 0 ? 1 : 0;
		}
	}

	/** On the island of the End, with everything that belongs to it. */
	private boolean staged(ServerLevel level) {
		return arena && level.dimension() == Level.END;
	}

	@Override
	protected void finish(BossMove move) {
		if (move == Move.HANG || move == Move.KNEEL && boss.form() == HELD) {
			start(Move.HANG);
		} else {
			super.finish(move);
		}
	}

	@Override
	protected void afterHit(LivingEntity victim) {
		if (boss.move() == Move.FORGET && victim instanceof ServerPlayer player && Skills.forget(player, FORGOTTEN) != null) {
			player.level().playSound(null, player.blockPosition(), ModSounds.FORGET, boss.getSoundSource(), 1.4F, 1);
		}
	}

	// ---- the island ----
	@Override
	protected void always(ServerLevel level) {
		boss.setSilent(boss.move() == Move.SILENT);
		// Whoever is helpless does not attack, so the fall has to be here.
		if (boss.move() == Move.FALL) {
			double t = Math.min(1, boss.moveTime(0) / 16);
			altitude = HeraldInside.HIGH * (1 - t * t);
		}
		if (!staged(level)) {
			return;
		}
		if (boss.form() == SHADOW) {
			shadow(level);
		}
		if (boss.form() == LOOSE) {
			closeIn(level);
		}
	}

	/** Everything falls away. */
	@Override
	protected void ended(ServerLevel level) {
		boss.setSilent(false);
		if (staged(level) && boss.form() != 0) {
			boss.setForm(0);
			HeraldInside.clear(level, home);
		}
	}

	/** His shadow on the ground turns, and hands reach out of it for whoever stands there. */
	private void shadow(ServerLevel level) {
		if (boss.move() == Move.KNEEL || !HeraldInside.staged(level, home)) {
			return;
		}
		turn += TURN;
		if (boss.tickCount % 5 == 0) {
			HeraldInside.cast(level, turn);
		}
		if (boss.tickCount % COLD == 0) {
			for (LivingEntity victim : victims(level)) {
				Vec3 at = victim.position().subtract(home);
				if (boss.canHit(victim) && at.y < 1.5 && HeraldInside.inShadow(at.x, at.z, turn)) {
					BossEffect.pillar(boss, ground(victim.position()), 1.5F, 13, 12, light() * 0.8F, false);
				}
			}
		}
	}

	/** The walls come closer, and whoever stands there is pushed in. */
	private void closeIn(ServerLevel level) {
		if (boss.move() != Move.KNEEL && walls > HeraldInside.NARROW && ++closing >= CLOSER) {
			closing = 0;
			walls--;
			HeraldInside.walls(level, home, walls);
			boss.sound(ModSounds.FLESH, 0.8F);
		}
		for (LivingEntity victim : victims(level)) {
			Vec3 out = victim.position().subtract(home).multiply(1, 0, 1);
			if (boss.canHit(victim) && out.length() > walls - 0.7) {
				Vec3 in = home.add(out.normalize().scale(walls - 1.6));
				victim.teleportTo(in.x, victim.getY(), in.z);
				boss.strike(level, victim, light() * 0.5F, 0);
			}
		}
		Vec3 out = boss.position().subtract(home).multiply(1, 0, 1);
		if (out.length() > walls - 1.5) {
			Vec3 in = home.add(out.normalize().scale(walls - 1.5));
			boss.setPos(in.x, boss.getY(), in.z);
		}
	}

	private List<FleshStrand> strands(ServerLevel level) {
		return level.getEntitiesOfClass(FleshStrand.class, AABB.ofSize(home, 60, 30, 60), strand -> strand.holds(boss) && !strand.isRemoved());
	}

	/** Called by a strand at its last blow. */
	void cut(ServerLevel level, FleshStrand strand) {
		HeraldInside.cut(level, home, strand.index());
		boss.sound(ModSounds.FLESH, 1.2F);
		if (strands(level).stream().allMatch(other -> other == strand)) {
			HeraldInside.cutAll(level, home);
			boss.setForm(LOOSE);
			start(Move.FALL);
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case COMBO -> age == 52 ? 0.7F : 0;
			case KNEEL -> age == 26 ? 0.6F : age == UP && phase < PHASES ? 2.4F : 0;
			case HANDS -> age == 18 ? 0.9F : 0;
			case ANNOUNCE -> age == 128 ? 2 : 0;
			case FALL -> age == 16 ? 2 : 0;
			case DEVOUR -> age == 74 || age == 124 || age == 174 ? 2.6F : 0;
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
			case SILENT -> silent(level, age);
			case HERD -> herd(age);
			case NIGHT -> night(level, age);
			case FORGET -> forget(level, age);
			case HANG -> hang(level, age);
			case DEVOUR -> devour(level, age);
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
			BossEffect.circle(boss, ground(ahead(2.6, 0)), 3.4F, 14, medium());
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

	private void silent(ServerLevel level, int age) {
		face(8);
		if (age >= 8 && age <= 56 && age % 12 == 8) {
			for (LivingEntity victim : victims(level)) {
				Vec3 at = ground(inside(victim.position(), CHARGE_RADIUS));
				BossEffect.circle(boss, at, 2.8F, 17, light() * 0.75F);
				level.sendParticles(ParticleTypes.DUST_PLUME, true, true, at.x, at.y + 0.1, at.z, 16, 1.2, 0.05, 1.2, 0.02);
			}
		}
	}

	/** Ghosts in lanes side by side, first one way and then across. */
	private void herd(int age) {
		if (age != 4 && age != 44) {
			return;
		}
		boss.sound(ModSounds.HERD, 1.1F);
		float yaw = yawTo(spot()) + (age == 44 ? 90 : 0);
		Vec3 way = forward(yaw);
		Vec3 side = new Vec3(-way.z, 0, way.x);
		double through = spot().subtract(home).dot(side);
		for (int i = -5; i <= 5; i++) {
			double off = through + i * 8;
			if (Math.abs(off) < 28) {
				double half = Math.sqrt(34 * 34 - off * off);
				BossEffect.herd(boss, ground(home.add(side.scale(off)).subtract(way.scale(half))), yaw, (float) half * 2, 3, 30, (int) Math.ceil((half * 2 + BossEffect.HERD_DEPTH) / 1.5), light());
			}
		}
	}

	/** The client makes it dark, see Blackness. */
	private void night(ServerLevel level, int age) {
		int beat = age - 30;
		if (beat >= 0 && beat < 105) {
			behind(level, beat % 35, light());
		}
	}

	private void forget(ServerLevel level, int age) {
		if (age == 8 || age == 28 || age == 48) {
			boss.sound(ModSounds.SOUL_WARNING, 1);
			for (LivingEntity victim : victims(level)) {
				BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 3.4F, 21, light() * 0.8F);
				for (int i = 0; i < 3; i++) {
					double angle = i * Math.PI * 2 / 3 + age;
					BossEffect.circle(boss, ground(inside(victim.position().add(Math.cos(angle) * 8, 0, Math.sin(angle) * 8), CHARGE_RADIUS)), 2.4F, 21, light() * 0.8F);
				}
			}
		}
	}

	/** Out of reach. Whoever cuts the strands ends it. */
	private void hang(ServerLevel level, int age) {
		altitude = HeraldInside.HIGH + Math.sin(boss.tickCount * 0.05) * 0.25;
		boss.setPos(home.x, boss.getY(), home.z);
		face(4);
		if (age < 90) {
			stars(level, age, 22, 6);
		} else if (age > 110 && age < 190) {
			hands(level, age - 110);
		} else if (age > 210 && age < 290) {
			forget(level, age - 210);
		}
	}

	/** Everything closes like a mouth, three times, and each time only one small place is free. */
	private void devour(ServerLevel level, int age) {
		if (age < 24 && flat(boss.position().subtract(home)) > 1) {
			step(home.subtract(boss.position()), Math.max(0.35, flat(boss.position().subtract(home)) / 18));
		}
		if (age == 24 || age == 74 || age == 124) {
			// Never further away than somebody can run.
			way = inside(age == 24 ? spot() : way, 12);
			double angle = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < 12; i++) {
				Vec3 next = way.add(Math.cos(angle + i * 0.5236) * 7, 0, Math.sin(angle + i * 0.5236) * 7);
				if (inside(next, 14) == next) {
					way = next;
					break;
				}
			}
			BossEffect.donut(boss, ground(way), 4, 40, 50, heavy(), true);
			boss.sound(ModSounds.FLESH, 0.6F);
		}
		if (age == 74 || age == 124 || age == 174) {
			boss.sound(ModSounds.DEVOUR, 1);
		}
		if (age == 180) {
			BossEffect.wave(boss, ground(boss.position()), 0.6F, 34, 12, medium());
		}
	}

	private void blink(ServerLevel level, int age) {
		behind(level, age, medium());
	}

	/** Vanishes and strikes from behind. */
	private void behind(ServerLevel level, int age, float damage) {
		if (age == 12) {
			glimmer(level);
			Vec3 way = target == null ? forward(boss.getYRot()) : forward(target.getYRot());
			Vec3 spot = inside(spot().subtract(way.scale(2.6)), WALK_RADIUS);
			boss.setPos(spot.x, boss.getY(), spot.z);
			turn(yawTo(spot()), 360);
		}
		if (age == 18) {
			glimmer(level);
			BossEffect.blow(boss, ground(ahead(2.2, 0)), 2.5F, 13, damage);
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
		if (age >= 6 && age <= 54 && age % 16 == 6) {
			// Where somebody stands, and where the way out would be.
			victims(level).forEach(victim -> {
				BossEffect.pillar(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 1.8F, 22, 14, light(), false);
				for (int i = 0; i < 2; i++) {
					BossEffect.pillar(boss, ground(inside(around(victim.position(), 4, 9), CHARGE_RADIUS)), 1.8F, 22, 14, light(), false);
				}
			});
		}
	}

	private void stars(ServerLevel level, int age, int start, int every) {
		if (age >= start && age <= start + 36 && age % every == 0) {
			victims(level).forEach(victim -> {
				boolean onto = age % (every * 2) == 0;
				lob(boss.position(), onto ? victim.position() : around(victim.position(), 3, 11), 2.6F, 30, 0, light());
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
			stars(level, age, 40, 16);
		}
		if (age == 118) {
			BossEffect.wave(boss, ground(boss.position()), 0.7F, 34, 10, medium());
		}
	}

	private void kneel(ServerLevel level, int age) {
		if (staged(level)) {
			change(level, age);
		}
		if (age > 30 && age < UP) {
			// The new strength comes slowly.
			boss.setHealth(boss.getMaxHealth() * (age - 30) / (UP - 30));
		}
		if (age == UP) {
			boss.setHealth(boss.getMaxHealth());
			boss.setEnraged(true);
			// Inside of him it is still black and silent.
			if (phase < PHASES) {
				boss.roar(0.9F);
				shove(level, 14, 1.8);
			}
		}
	}

	/** What happens around him while he kneels. */
	private void change(ServerLevel level, int age) {
		if (phase == 2 && age == RISES) {
			boss.setForm(SHADOW);
			boss.sound(ModSounds.FLESH, 0.5F);
		}
		if (phase != PHASES) {
			return;
		}
		if (age == CLOSED) {
			level.getPlayers(this::near).forEach(player -> Network.send(player, new BlackoutPayload(BLACK - 12)));
		}
		if (age == CLOSED + 14) {
			boss.setForm(HELD);
			walls = HeraldInside.WIDE;
			closing = 0;
			HeraldInside.build(level, home);
			for (int i = 0; i < HeraldInside.STRANDS; i++) {
				FleshStrand strand = ModEntities.FLESH_STRAND.create(level, EntitySpawnReason.MOB_SUMMONED);
				Vec3 root = home.add(HeraldInside.root(i));
				strand.snapTo(root.x, root.y, root.z, yaw(home.subtract(root)), 0);
				strand.belongTo(boss, i);
				level.addFreshEntity(strand);
			}
		}
		if (age > CLOSED + 14) {
			boss.setPos(home.x, boss.getY(), home.z);
		}
	}
}
