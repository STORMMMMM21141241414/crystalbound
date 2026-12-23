package io.github.crystalbound.boss;

import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What the fights of the {@link Beast}s share. All of them awaken, roar, fall and get tired at the same ticks, their damage follows from
 * their level, and the big attack leaves them dazed. The enum of the moves is in each fight; its lengths are those in tools/beast_anims.py.
 */
public abstract class BeastFight extends BossFight {
	static final int RISE = 70;
	static final int FALL = 70;
	static final int DAZED_TICKS = 90;
	/** Every client shows the place of the boss this much later than its animation, so jumps begin and end earlier. */
	private static final int LAG = 3;
	protected static final double FAR = AttackChoice.FAR;

	protected Vec3 from = Vec3.ZERO;
	protected Vec3 to = Vec3.ZERO;
	/** The current move is the big attack: afterwards it is exhausted. */
	private boolean exhausting;

	protected BeastFight(Boss boss) {
		super(boss);
	}

	/** One tick of an attack. */
	protected abstract void attack(ServerLevel level, BossMove move, int age);

	/** The big attack. It is only used at half and at a quarter of the health. */
	protected abstract BossMove big();

	protected abstract BossMove dazed();

	/** Whether an enraged boss may do this twice in a row. */
	protected boolean twice(BossMove move) {
		return false;
	}

	/** On the client: how much the ground shakes at this moment of an attack, beside what its effects do. */
	protected float weight(BossMove move, int age) {
		return 0;
	}

	/** Parts of the model that can be hit one by one. Without any, the boss has one hitbox. */
	protected List<String> limbs() {
		return List.of();
	}

	/** Tick of the awakening at which it shouts. */
	protected int rise() {
		return RISE;
	}

	/** Between two footsteps, 0 for whoever floats. */
	protected double stride() {
		return 3.4;
	}

	@Override
	protected final void act(ServerLevel level, BossMove move, int age) {
		if (move.ordinal() == BossMove.AWAKEN) {
			if (age == rise()) {
				boss.roar(1);
				shove(level, 9, 1.4);
			}
		} else if (move.ordinal() > BossMove.DEATH && !move.helpless()) {
			attack(level, move, age);
		}
	}

	@Override
	public void order(BossMove move) {
		exhausting = false;
		super.order(move);
	}

	@Override
	protected final void signature() {
		exhausting = true;
		start(big());
	}

	@Override
	protected void finish(BossMove move) {
		if (move == big()) {
			boolean tired = exhausting;
			exhausting = false;
			if (tired) {
				start(dazed());
			} else {
				rest();
			}
		} else if (twice(move)) {
			again(move);
		} else {
			rest();
		}
	}

	/** Somebody has used its own rule against it: it stops whatever it does and is exhausted. */
	protected final void overwhelm() {
		if (boss.isDeadOrDying() || boss.move().helpless() || boss.move().ordinal() == BossMove.ROAR || boss.move().ordinal() == BossMove.AWAKEN) {
			return;
		}
		exhausting = false;
		if (boss.form() == Boss.UNSEEN) {
			boss.setForm(0);
		}
		boss.sound(io.github.crystalbound.ModSounds.COLLAPSE, 1.2F);
		start(dazed());
	}

	// ---- damage ----
	protected final float light() {
		return 3 + 0.3F * boss.bossKind().level;
	}

	protected final float medium() {
		return light() * 1.5F;
	}

	protected final float heavy() {
		return light() * 2.1F;
	}

	// ---- helpers ----
	/** Where the target is, or right in front of the boss. */
	protected final Vec3 spot() {
		return target == null ? ahead(8, 0) : target.position();
	}

	protected final double distance() {
		return flat(spot().subtract(boss.position()));
	}

	/** Shows a lane through the target, {@code beyond} blocks further than it stands. {@link #rushing} runs along it. */
	protected final void aim(double beyond, float width, int warning) {
		from = boss.position();
		Vec3 way = target == null ? forward(boss.getYRot()) : forward(yawTo(target.position()));
		double length = Math.max(1, Math.min(distance() + beyond, exit(from, way, CHARGE_RADIUS)));
		to = from.add(way.scale(length));
		boss.setYRot(yaw(way));
		BossEffect.line(boss, ground(from), yaw(way), (float) length + 4, width, warning, 0);
	}

	/** Moves from {@link #from} to {@link #to} between these ticks of the animation. */
	protected final boolean rushing(int age, int start, int end) {
		if (age <= start - LAG || age > end - LAG) {
			return false;
		}
		place((age + LAG - start) / (double) (end - start));
		return true;
	}

	private void place(double t) {
		Vec3 spot = from.lerp(to, t);
		boss.setPos(spot.x, boss.getY(), spot.z);
	}

	/** Jumps to {@link #to} in an arc. */
	protected final void jumping(int age, int start, int end, double height) {
		if (rushing(age, start, end)) {
			double t = (age + LAG - start) / (double) (end - start);
			altitude = 4 * height * t * (1 - t);
		} else if (age > end - LAG) {
			altitude = 0;
		}
	}

	private Vec3 muzzle = Vec3.ZERO;
	private Vec3 aimed = Vec3.ZERO;
	private int shots;
	private double spread;

	/** Shows the ways of shots that spread around the direction to the target. {@link #shoot} sends them. */
	protected final void lanes(Vec3 origin, int count, double angle, int warning) {
		muzzle = origin;
		aimed = spot().add(0, 0.9, 0).subtract(origin);
		if (flat(aimed) < 1) {
			aimed = forward(boss.getYRot());
		}
		shots = count;
		spread = angle;
		for (int i = 0; i < count; i++) {
			BossEffect.line(boss, ground(origin), yaw(shot(i)), 26, 1.4F, warning, 0);
		}
	}

	private Vec3 shot(int i) {
		return aimed.normalize().yRot((float) Math.toRadians((i - (shots - 1) / 2.0) * spread));
	}

	protected final void shoot(float speed, float damage) {
		for (int i = 0; i < shots; i++) {
			BossEffect.feather(boss, muzzle, shot(i), speed, damage);
		}
	}

	/** A shot in a high arc onto a mark. */
	protected final void lob(Vec3 origin, Vec3 goal, float radius, int flight, int stay, float damage) {
		BossEffect.spit(boss, new Vec3(origin.x, ground(origin).y + EffectMath.spitUp(boss.bossKind()), origin.z), ground(inside(goal, CHARGE_RADIUS)), radius, flight, stay, damage);
	}

	protected final Vec3 around(Vec3 middle, double least, double most) {
		double angle = random().nextDouble() * Math.PI * 2;
		double radius = least + (most - least) * random().nextDouble();
		return middle.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
	}

	/** One of the eight pillars of an arena. */
	protected final Vec3 pillar(int n) {
		double angle = (n + 0.5) * Math.PI / 4;
		return ground(home.add(Math.cos(angle) * 37, 0, Math.sin(angle) * 37));
	}

	protected final boolean behind(LivingEntity attacker) {
		Vec3 way = attacker.position().subtract(boss.position()).multiply(1, 0, 1);
		return way.lengthSqr() > 0.01 && way.normalize().dot(forward(boss.getYRot())) < 0.25;
	}

	protected static Attack close(BossMove move, int weight, double max) {
		return new Attack(move, weight, 0, max, false);
	}

	protected static Attack from(BossMove move, int weight, double min) {
		return new Attack(move, weight, min, FAR, false);
	}

	/** Also for somebody behind it. */
	protected static Attack everywhere(BossMove move, int weight) {
		return new Attack(move, weight, 0, FAR, true);
	}
}
