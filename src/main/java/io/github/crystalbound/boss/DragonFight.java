package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The course of a fight on the server: who is there, where the dragon goes and what it does at which tick of a move.
 * The ticks belong to the animations in tools/boss_anims.py.
 */
public final class DragonFight {
	/** Pillars stand at 37 blocks, the moat begins at 46. */
	private static final double WALK_RADIUS = 31;
	private static final double CHARGE_RADIUS = 42;
	private static final double FIGHT_RADIUS = 80;
	private static final int RESET_TICKS = 200;
	private static final double FLY_HEIGHT = 9;
	private static final double CIRCLE_RADIUS = 25;
	private static final double DIVE_SPEED = 1.7;
	private static final double CHARGE_SPEED = 1.15;
	/** Tick of the pillars move at which the great one strikes. */
	private static final int GREAT_PILLAR = 104;
	private static final int[] BEATS = {50, 80, 110, 140, 170};

	private final DragonBoss boss;
	private final Set<UUID> participants = new HashSet<>();
	/** Everybody the current rush has hit already. */
	private final Set<Integer> rushed = new HashSet<>();
	private Vec3 home;
	private boolean arena;
	private boolean paid;
	/** Read from a saved world, so nobody was here for a while. */
	private boolean interrupted;
	private boolean manual;
	private int players = 1;
	private int alone;
	private int pause = 20;
	private int signatures;
	/** Where the pillars of light stand, for every player on whose way they are. */
	private final Map<Integer, List<Vec3>> stars = new java.util.LinkedHashMap<>();
	private double altitude;
	/** How far the body reaches ahead of where it stands when it rushes. */
	private static final float BODY = 6.5F;
	private LivingEntity target;
	private boolean chooseAgain;
	private DragonMove last = DragonMove.IDLE;
	/** What a take-off is for. */
	private boolean toNova;
	private boolean toOverload;
	private int passes;
	private int repeats;
	private Vec3 from = Vec3.ZERO;
	private Vec3 to = Vec3.ZERO;
	private int flight;
	private int circling;
	private Wreckage wreckage;

	DragonFight(DragonBoss boss) {
		this.boss = boss;
	}

	void enterArena(Vec3 center, boolean paid) {
		home = center;
		arena = true;
		this.paid = paid;
	}

	void save(ValueOutput output) {
		if (home != null) {
			output.store("Home", Vec3.CODEC, home);
			output.putBoolean("Arena", arena);
			output.putBoolean("Paid", paid);
		}
	}

	void load(ValueInput input) {
		input.read("Home", Vec3.CODEC).ifPresent(pos -> home = pos);
		arena = input.getBooleanOr("Arena", false);
		paid = input.getBooleanOr("Paid", false);
		interrupted = arena;
	}

	/** The damage to the ground. */
	public Wreckage wreckage(ServerLevel level) {
		if (wreckage == null) {
			wreckage = new Wreckage(level, home != null ? home : boss.position(), arena, boss.kind());
		}
		return wreckage;
	}

	int playerCount() {
		return players;
	}

	List<ServerPlayer> participants() {
		return ((ServerLevel) boss.level()).getPlayers(p -> participants.contains(p.getUUID()) && !p.isSpectator() && near(p));
	}

	private boolean near(LivingEntity entity) {
		return home != null && entity.level() == boss.level() && Math.hypot(entity.getX() - home.x, entity.getZ() - home.z) < FIGHT_RADIUS && Math.abs(entity.getY() - home.y) < 60;
	}

	/** For tests and /crystalbound dragon: plays one move with everything that belongs to it and then waits for the next order. */
	public void order(DragonMove move) {
		manual = true;
		repeats = 0;
		toNova = false;
		toOverload = false;
		passes = 1;
		start(move);
	}

	/** Ends the effect of {@link #order}. */
	public void resume() {
		manual = false;
	}

	// ---- Every tick ----
	void tick(ServerLevel level) {
		if (home == null) {
			home = boss.position();
		}
		if (interrupted) {
			leave(level);
			return;
		}
		if (boss.tickCount <= 1) {
			start(DragonMove.AWAKEN);
		}
		if (!someoneThere(level)) {
			return;
		}
		findTarget(level);
		// A move starts at the end of a tick, so its first tick is the next one.
		int age = (int) boss.moveTime(0) - 1;
		DragonMove move = boss.move();
		switch (move) {
			case IDLE -> idle(level);
			case AWAKEN -> awaken(level, age);
			case ROAR -> roar(level, age);
			case BITE -> bite(age);
			case BREATH -> breath(age);
			case FEATHERS -> feathers(age);
			case TAIL_WHIP -> whirl(age, 10, 26);
			case PILLARS -> pillars(level, age);
			case TAKEOFF -> takeoff(age);
			case FLY -> fly(age);
			case DIVE -> dive(level, age);
			case LAND -> land(age);
			case NOVA -> nova(age);
			case CLAWS -> claws(age);
			case LEAP -> leap(age);
			case CHARGE_START -> aimCharge(age);
			case CHARGE -> charge(level, age);
			case SKID -> skid(age);
			case STORM -> storm(level, age);
			case LANCE -> lance(age);
			case TAIL_SWEEP -> whirl(age, 11, 28);
			case OVERLOAD -> overload(level, age);
			case STAGGER, STUNNED, DEATH -> { }
		}
		boolean loop = move == DragonMove.IDLE || move == DragonMove.FLY || move == DragonMove.DIVE || move == DragonMove.CHARGE;
		if (!loop && boss.move() == move && age >= move.length(boss.kind()) - 1) {
			finish(move);
		}
		settle();
	}

	/** False if the dragon has left. */
	private boolean someoneThere(ServerLevel level) {
		List<ServerPlayer> here = level.getPlayers(p -> p.isAlive() && !p.isSpectator() && near(p));
		here.stream().filter(boss::canHit).forEach(p -> participants.add(p.getUUID()));
		players = (int) Math.max(1, here.stream().filter(boss::canHit).count());
		alone = here.isEmpty() ? alone + 1 : 0;
		if (alone == RESET_TICKS || arena && level.getDifficulty() == Difficulty.PEACEFUL) {
			if (arena) {
				leave(level);
				return false;
			}
			boss.setHealth(boss.getMaxHealth());
			boss.setEnraged(false);
			signatures = 0;
			participants.clear();
		}
		return true;
	}

	private void leave(ServerLevel level) {
		boss.leave(level, home.add(0, 4.2, 0), paid);
	}

	private void findTarget(ServerLevel level) {
		if (target == null || !target.isAlive() || !near(target) || !boss.canHit(target) || chooseAgain) {
			chooseAgain = false;
			List<ServerPlayer> victims = level.getPlayers(p -> boss.canHit(p) && near(p));
			if (!victims.isEmpty()) {
				target = victims.get(random().nextInt(victims.size()));
			} else {
				// Players in creative mode are not attacked, but looked at.
				target = level.getPlayers(p -> !p.isSpectator() && near(p)).stream().min(Comparator.comparingDouble(boss::distanceToSqr)).orElse(null);
			}
		}
	}

	private void idle(ServerLevel level) {
		if (target == null) {
			return;
		}
		face(5);
		double distance = flat(target.position().subtract(boss.position()));
		double wanted = boss.kind() == DragonKind.SOLARETH ? 11 : 8;
		boolean outside = flat(boss.position().subtract(home)) > WALK_RADIUS;
		if (outside) {
			step(home.subtract(boss.position()), 0.35);
		} else if (distance > wanted) {
			Vec3 before = boss.position();
			step(target.position().subtract(before), boss.enraged() ? 0.34 : 0.24);
			if (flat(boss.position().subtract(home)) > WALK_RADIUS) {
				boss.setPos(before);
			}
		}
		if (pause > 0) {
			pause--;
		} else if (!manual && boss.canHit(target)) {
			double off = Math.abs(Mth.wrapDegrees(yawTo(target.position()) - boss.getYRot()));
			// Somebody close behind gets the tail, for all others it turns around first.
			if (off > 20 && !(off > 100 && AttackChoice.reachesBehind(boss.kind(), distance, last))) {
				face(7);
			} else {
				next(distance);
			}
		}
	}

	private void next(double distance) {
		int due = AttackChoice.signaturesDue(boss.getHealth() / boss.getMaxHealth());
		if (due > 0 && !boss.enraged()) {
			start(DragonMove.ROAR);
		} else if (signatures < due) {
			signatures++;
			signature();
		} else {
			boolean behind = Math.abs(Mth.wrapDegrees(yawTo(target.position()) - boss.getYRot())) > 100;
			passes = boss.enraged() ? 3 : 1 + random().nextInt(2);
			repeats = boss.enraged() ? 1 : 0;
			last = AttackChoice.choose(boss.kind(), distance, behind, last, random().nextDouble());
			start(last);
		}
	}

	/** The big attack always happens in the middle, so that everybody can reach a safe place. */
	private void signature() {
		if (boss.kind() == DragonKind.SOLARETH) {
			toNova = true;
			start(DragonMove.TAKEOFF);
		} else {
			toOverload = true;
			start(DragonMove.LEAP);
		}
	}

	private void start(DragonMove move) {
		rushed.clear();
		boolean canMirror = move == DragonMove.BREATH || move == DragonMove.CLAWS || move == DragonMove.STORM;
		boss.play(move, canMirror && random().nextBoolean());
	}

	/** What follows when an animation is over. */
	private void finish(DragonMove move) {
		switch (move) {
			case TAKEOFF -> {
				circling = 0;
				start(DragonMove.FLY);
			}
			case NOVA -> start(DragonMove.LAND);
			case LAND -> {
				if (toNova) {
					toNova = false;
					start(DragonMove.STAGGER);
				} else {
					rest();
				}
			}
			case LEAP -> {
				if (toOverload) {
					toOverload = false;
					start(DragonMove.OVERLOAD);
				} else {
					rest();
				}
			}
			case OVERLOAD -> start(DragonMove.STUNNED);
			case CHARGE_START -> start(DragonMove.CHARGE);
			case SKID -> again(DragonMove.CHARGE_START);
			case BREATH -> {
				if (repeats > 0 && !manual) {
					repeats--;
					boss.play(DragonMove.BREATH, !boss.mirrored());
				} else {
					rest();
				}
			}
			case BITE -> {
				// Only if the player is still in front of it.
				if (target != null && flat(target.position().subtract(boss.position())) < 13 && Math.abs(Mth.wrapDegrees(yawTo(target.position()) - boss.getYRot())) < 30) {
					again(DragonMove.BITE);
				} else {
					rest();
				}
			}
			default -> rest();
		}
	}

	/** An enraged dragon does some attacks twice. */
	private void again(DragonMove move) {
		if (repeats > 0 && !manual) {
			repeats--;
			start(move);
		} else {
			rest();
		}
	}

	private void rest() {
		// Between two attacks it may choose somebody else, but never during one.
		chooseAgain = true;
		pause = AttackChoice.pause(boss.enraged(), random().nextDouble());
		start(DragonMove.IDLE);
	}

	// ---- Both dragons ----
	private void awaken(ServerLevel level, int age) {
		boolean sun = boss.kind() == DragonKind.SOLARETH;
		wreckage(level).repair(age);
		if (age == 2) {
			boss.sound(ModSounds.AWAKEN, 1);
		}
		if (age == 0 && target != null) {
			turn(yawTo(target.position()), 360);
		}
		if (!sun && age == 40) {
			LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
			bolt.setVisualOnly(true);
			bolt.snapTo(boss.position());
			level.addFreshEntity(bolt);
		}
		if (age == (sun ? 62 : 67)) {
			shove(level, 14, 1.8);
		}
		if (age == (sun ? 72 : 68)) {
			boss.roar(1);
		}
	}

	private void roar(ServerLevel level, int age) {
		face(4);
		if (age == 24) {
			boss.setEnraged(true);
			boss.roar(0.9F);
			shove(level, 16, 2.2);
		}
	}

	/** Pushes everybody away without hurting them. */
	private void shove(ServerLevel level, double radius, double strength) {
		boss.sound(ModSounds.SHOCKWAVE, 0.9F);
		level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, boss.getX(), boss.getY() + 2, boss.getZ(), 1, 0, 0, 0, 0);
		level.getEntitiesOfClass(LivingEntity.class, boss.getBoundingBox().inflate(radius), boss::canHit).forEach(e -> boss.push(e, strength));
	}

	private void whirl(int age, float radius, float damage) {
		if (age == 0) {
			BossEffect.circle(boss, ground(boss.position()), radius, 19, damage);
		}
		if (age == 14) {
			boss.sound(ModSounds.SWIPE, 0.6F);
		}
	}

	// ---- Solareth ----
	private void bite(int age) {
		// The mark stays where it is, so from then on the body does too.
		if (age <= 3) {
			face(9);
		}
		if (age == 3) {
			double distance = target == null ? 8.5 : Math.clamp(flat(target.position().subtract(boss.position())), 4, 9.5);
			BossEffect.blow(boss, waveGround(ahead(distance, 0)), 3.4F, 12, 30);
		}
		if (age >= 11 && age < 15) {
			step(forward(boss.getYRot()), 0.5);
		}
		if (age == 6) {
			boss.sound(ModSounds.DRAGON_ATTACK, 1.1F);
		}
		if (age == 15) {
			boss.sound(ModSounds.BITE, 0.9F);
		}
	}

	private void breath(int age) {
		if (age < 18) {
			face(6);
		}
		if (age == 6) {
			boss.sound(ModSounds.BREATH_CHARGE, 1);
		}
		if (age == 18) {
			float side = boss.mirrored() ? -57.4F : 57.4F;
			BossEffect.beam(boss, boss.getYRot() - side, boss.getYRot() + side, 9, 38, 20);
		}
	}

	private void feathers(int age) {
		if (age < 60) {
			face(4);
		}
		if (target == null || age != 26 && age != 42 && age != 58) {
			return;
		}
		boss.sound(ModSounds.WING, 1.2F);
		boss.sound(ModSounds.FEATHER, 1);
		Vec3 origin = ahead(4, 0).add(0, 9, 0);
		Vec3 aim = target.position().add(0, target.getBbHeight() / 2, 0).subtract(origin);
		int count = boss.enraged() ? 9 : 7;
		for (int i = 0; i < count; i++) {
			// The second fan fills the gaps of the others.
			double angle = (i - (count - 1) / 2.0 + (age == 42 ? 0.5 : 0)) * 10;
			BossEffect.feather(boss, origin, aim.yRot((float) -Math.toRadians(angle)).normalize(), 1.1F, 16);
		}
	}

	private void pillars(ServerLevel level, int age) {
		if (age == 28) {
			boss.roar(1.3F);
		}
		if (age == 0) {
			stars.clear();
		}
		if (age == 60) {
			connect();
		}
		if (age == GREAT_PILLAR - 34) {
			boss.sound(ModSounds.CONSTELLATION, 0.7F);
			for (List<Vec3> star : stars.values()) {
				Vec3 sum = star.stream().reduce(Vec3.ZERO, Vec3::add);
				BossEffect.pillar(boss, ground(inside(sum.scale(1.0 / star.size()), WALK_RADIUS)), 8, 34, 26, 40);
			}
		}
		if (age == GREAT_PILLAR - 6) {
			boss.roar(0.9F);
		}
		if (age < 24 || age > 58 || age % (boss.enraged() ? 7 : 9) != 0) {
			return;
		}
		for (LivingEntity victim : victims(level)) {
			// One below the player and the others around, in turns to all sides. The first ones stay until the great pillar falls.
			List<Vec3> star = stars.computeIfAbsent(victim.getId(), id -> new java.util.ArrayList<>());
			pillar(age, star, victim.position());
			int around = boss.enraged() ? 2 : 1;
			for (int i = 0; i < around; i++) {
				double angle = Math.toRadians((age * around + i) * 137.5) + random().nextDouble() * 0.5;
				double distance = 9 + random().nextDouble() * 5;
				pillar(age, star, inside(victim.position().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance), 40));
			}
		}
	}

	private void pillar(int age, List<Vec3> star, Vec3 at) {
		Vec3 spot = ground(at);
		boolean corner = star.size() < 8 && star.stream().allMatch(other -> flat(other.subtract(spot)) > 5);
		BossEffect.pillar(boss, spot, 3, 24, corner ? GREAT_PILLAR - age - 24 : 6, 26);
		if (corner) {
			star.add(spot);
		}
	}

	/** Rays of light from pillar to pillar, all around the player in the middle. */
	private void connect() {
		boolean any = false;
		for (List<Vec3> star : stars.values()) {
			Vec3 middle = star.stream().reduce(Vec3.ZERO, Vec3::add).scale(1.0 / star.size());
			star.sort(java.util.Comparator.comparingDouble(corner -> Math.atan2(corner.z - middle.z, corner.x - middle.x)));
			for (int i = 0; i < (star.size() == 2 ? 1 : star.size()) && star.size() > 1; i++) {
				Vec3 a = star.get(i);
				Vec3 way = star.get((i + 1) % star.size()).subtract(a);
				BossEffect.line(boss, a, yaw(way), (float) flat(way), 2.2F, 26, 24);
				any = true;
			}
		}
		if (any) {
			boss.sound(ModSounds.CONSTELLATION, 1);
		}
	}

	private void takeoff(int age) {
		if (toNova) {
			turn(yawTo(home), 6);
		} else {
			face(4);
		}
		if (age == 15) {
			boss.sound(ModSounds.WING, 0.7F);
		}
		altitude = FLY_HEIGHT * smooth((age - 14) / 11.0);
	}

	private void fly(int age) {
		if (age % 24 == 10) {
			boss.sound(ModSounds.WING, 0.95F);
		}
		altitude += (FLY_HEIGHT + 2 - altitude) * 0.15;
		if (toNova) {
			Vec3 way = home.subtract(boss.position()).multiply(1, 0, 1);
			if (way.length() < 1) {
				boss.setPos(home.x, boss.getY(), home.z);
				start(DragonMove.NOVA);
			} else {
				turn(yawTo(home), 8);
				step(way, Math.min(0.9, way.length()));
			}
			return;
		}
		circling++;
		int warning = 26;
		if (circling < 44) {
			// Around the arena, always a bit ahead on the circle.
			Vec3 out = boss.position().subtract(home);
			double angle = Math.atan2(out.z, out.x) + 0.45;
			Vec3 way = home.add(Math.cos(angle) * CIRCLE_RADIUS, 0, Math.sin(angle) * CIRCLE_RADIUS).subtract(boss.position());
			turn(yaw(way), 9);
			step(way, 0.95);
		} else if (circling == 44) {
			from = boss.position();
			Vec3 goal = target != null ? target.position() : home;
			Vec3 way = goal.subtract(from).multiply(1, 0, 1);
			if (way.length() < 4) {
				way = home.subtract(from).multiply(1, 0, 1);
			}
			Vec3 direction = way.length() < 1 ? forward(boss.getYRot()) : way.normalize();
			double length = Math.max(12, exit(from, direction, WALK_RADIUS));
			to = from.add(direction.scale(length));
			flight = (int) Math.ceil(length / DIVE_SPEED);
			BossEffect.line(boss, ground(from), yaw(direction), (float) length + BODY, 8.6F, warning, 0);
		} else {
			turn(yaw(to.subtract(from)), 16);
			if (circling >= 44 + warning) {
				start(DragonMove.DIVE);
				boss.roar(1.4F);
			}
		}
	}

	private void dive(ServerLevel level, int age) {
		double t = Math.min(1, (age + 1.0) / flight);
		Vec3 spot = from.lerp(to, t);
		boss.setPos(spot.x, boss.getY(), spot.z);
		boss.setYRot(yaw(to.subtract(from)));
		// Down quickly, along the ground, and up again at the end.
		altitude = (FLY_HEIGHT + 2) * (1 - smooth(t / 0.3)) + (passes > 1 ? FLY_HEIGHT * smooth((t - 0.8) / 0.2) : 0) + 0.8;
		rush(level, 4, 34);
		if (t > 0.2 && age % 4 == 0) {
			BossEffect.circle(boss, ground(boss.position()), 3.4F, 16, 22);
		}
		if (t >= 1) {
			passes--;
			circling = 0;
			start(passes > 0 ? DragonMove.FLY : DragonMove.LAND);
		}
	}

	private void land(int age) {
		altitude = age >= 8 ? 0 : altitude * 0.7;
		if (age == 8) {
			boss.sound(ModSounds.SLAM, 0.8F);
			if (!toNova) {
				BossEffect.ring(boss, waveGround(boss.position()), 0.8F, 26, 0, 20);
			}
		}
	}

	private void nova(int age) {
		altitude += (FLY_HEIGHT - altitude) * 0.2;
		if (age == 0) {
			// The sun between its wings: 4 behind and 6 above the feet.
			Vec3 sun = ahead(-4, 0);
			BossEffect.nova(boss, new Vec3(sun.x, floorAt(home) + FLY_HEIGHT + 6, sun.z), 75, 120, 60);
		}
		if (age == 124) {
			boss.roar(1.1F);
		}
	}

	// ---- Noctyrr ----
	private void claws(int age) {
		double side = boss.mirrored() ? -2 : 2;
		// Turns and steps between the blows, but not between a mark and its blow.
		if (age <= 4 || age > 15 && age <= 18 || age > 29 && age <= 34) {
			face(12);
			if (target != null && flat(target.position().subtract(boss.position())) > 6) {
				step(forward(boss.getYRot()), 0.3);
			}
		}
		if (age == 4) {
			BossEffect.blow(boss, waveGround(ahead(5.5, side)), 4.6F, 11, 24);
		} else if (age == 18) {
			BossEffect.blow(boss, waveGround(ahead(6, -side)), 4.6F, 11, 24);
		} else if (age == 34) {
			to = ahead(7, 0);
			BossEffect.circle(boss, ground(to), 5.5F, 14, 34);
		} else if (age == 48) {
			BossEffect.ring(boss, waveGround(to), 0.75F, 20, 0, 18);
		}
		if (age == 12 || age == 26 || age == 44) {
			boss.sound(ModSounds.SWIPE, 0.8F);
		}
		if (age == 8 || age == 36) {
			boss.sound(ModSounds.DRAGON_ATTACK, 0.7F);
		}
	}

	private void leap(int age) {
		if (age < 5) {
			face(12);
		}
		if (age == 4) {
			from = boss.position();
			to = toOverload || target == null ? home : inside(target.position(), WALK_RADIUS);
			BossEffect.circle(boss, ground(to), 6, 36, toOverload ? 28 : 36);
		}
		if (age > 4 && age <= 16 && flat(to.subtract(from)) > 1) {
			turn(yaw(to.subtract(from)), 15);
		}
		if (age == 16) {
			boss.sound(ModSounds.DRAGON_ATTACK, 0.65F);
			boss.sound(ModSounds.WING, 0.6F);
		}
		if (age > 16 && age <= 40) {
			double t = (age - 16) / 24.0;
			Vec3 spot = from.lerp(to, t);
			boss.setPos(spot.x, boss.getY(), spot.z);
			altitude = 4 * 11 * t * (1 - t);
		}
		if (age == 40) {
			altitude = 0;
			boss.sound(ModSounds.SLAM, 0.6F);
			BossEffect.ring(boss, waveGround(boss.position()), 0.8F, 28, 0, 20);
			if (boss.enraged() && !toOverload) {
				BossEffect.ring(boss, waveGround(boss.position()), 0.8F, 28, 16, 20);
			}
		}
	}

	private void aimCharge(int age) {
		if (age < 12) {
			face(15);
		}
		if (age == 12) {
			Vec3 direction = forward(boss.getYRot());
			BossEffect.line(boss, ground(boss.position()), boss.getYRot(), (float) Math.max(10, exit(boss.position(), direction, CHARGE_RADIUS)) + BODY, 7.8F, 18, 0);
			boss.sound(ModSounds.DRAGON_ATTACK, 0.55F);
		}
	}

	private void charge(ServerLevel level, int age) {
		Vec3 direction = forward(boss.getYRot());
		boss.setPos(boss.position().add(direction.scale(CHARGE_SPEED)));
		rush(level, 3.6, 36);
		if (age % 3 == 0) {
			wreckage(level).crater(ground(boss.position()), 1.8, level.getRandom().nextInt(3) == 0 ? 1 : 0, 25);
		}
		if (blocked(level, direction)) {
			boss.sound(ModSounds.COLLAPSE, 1);
			boss.sound(ModSounds.DRAGON_HURT, 0.6F);
			Vec3 chest = boss.position().add(direction.scale(5));
			wreckage(level).breakPillar(chest, boss.position());
			level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, chest.x, chest.y + 4, chest.z, 3, 1.5, 2, 1.5, 0);
			start(DragonMove.STUNNED);
		} else if (flat(boss.position().add(direction).subtract(home)) > CHARGE_RADIUS && direction.dot(boss.position().subtract(home)) > 0 || age > 70) {
			start(DragonMove.SKID);
		}
	}

	/** Something solid right in front, at the height of the chest. The altar does not count. */
	private boolean blocked(ServerLevel level, Vec3 direction) {
		if (arena && flat(boss.position().subtract(home)) < 14) {
			return false;
		}
		Vec3 side = new Vec3(-direction.z, 0, direction.x);
		for (double across = -1.8; across <= 1.8; across += 0.9) {
			Vec3 spot = boss.position().add(direction.scale(3)).add(side.scale(across));
			BlockPos low = BlockPos.containing(spot.x, ground(boss.position()).y + 2.5, spot.z);
			if (solid(level, low) && solid(level, low.above(2))) {
				return true;
			}
		}
		return false;
	}

	private void skid(int age) {
		if (age < 7 && flat(boss.position().subtract(home)) < CHARGE_RADIUS + 1) {
			boss.setPos(boss.position().add(forward(boss.getYRot()).scale(0.5 * (1 - age / 7.0))));
		} else if (age > 12) {
			face(10);
		}
	}

	private void storm(ServerLevel level, int age) {
		if (age < 8) {
			face(6);
		}
		if (age == 10 || age == 34) {
			for (int i = 0; i < 8; i++) {
				BossEffect.line(boss, ground(boss.position()), boss.getYRot() + i * 45 + (age == 34 ? 22.5F : 0), 40, 3, 22, 28);
			}
		}
		if (age == 58 || age == 34 && boss.enraged()) {
			for (LivingEntity victim : victims(level)) {
				BossEffect.circle(boss, ground(victim.position()), 3.5F, 22, 28);
				for (int i = 0; i < 6 && age == 58; i++) {
					double angle = Math.PI / 3 * i;
					BossEffect.circle(boss, ground(victim.position().add(Math.cos(angle) * 8.5, 0, Math.sin(angle) * 8.5)), 3, 22, 28);
				}
			}
		}
		if (age == 24) {
			boss.roar(1.2F);
		}
	}

	private void lance(int age) {
		if (target == null) {
			return;
		}
		int shot = age < 34 ? 34 : age < 48 ? 48 : 62;
		if (age < shot - 12) {
			face(shot == 34 ? 8 : 40);
		}
		if (age == shot - 12) {
			boss.setYRot(yawTo(target.position()));
			int spread = shot == 62 || boss.enraged() ? 1 : 0;
			for (int i = -spread; i <= spread; i++) {
				BossEffect.line(boss, ground(boss.position()), boss.getYRot() + i * 16, 45, 2.6F, 12, 30);
			}
			boss.sound(ModSounds.LANCE_CHARGE, 1);
		}
	}

	private void overload(ServerLevel level, int age) {
		if (age == 0) {
			boss.sound(ModSounds.OVERLOAD_CHARGE, 1);
		}
		if (age == 14) {
			BossEffect.tempest(boss, ground(home), 44, 172, 16);
		}
		for (int i = 0; i < BEATS.length; i++) {
			if (age == BEATS[i] - 27) {
				// In turns: only close to the dragon is safe, only far away is safe.
				BossEffect.donut(boss, ground(home), i % 2 == 0 ? 10 : 0, i % 2 == 0 ? 60 : 13, 27, 40);
			}
			// The storm also follows the players, the second time without a break.
			if (age == BEATS[i] - 18 || signatures > 1 && (age == BEATS[i] - 9 || age == BEATS[i])) {
				victims(level).forEach(v -> BossEffect.circle(boss, ground(v.position()), 2, 13, 20));
			}
		}
	}

	// ---- Helpers ----
	private RandomSource random() {
		return boss.getRandom();
	}

	private List<LivingEntity> victims(ServerLevel level) {
		List<LivingEntity> victims = new java.util.ArrayList<>(level.getPlayers(p -> boss.canHit(p) && near(p)));
		if (victims.isEmpty() && target != null) {
			victims.add(target);
		}
		return victims;
	}

	/** The body itself hits everybody in the way, once per rush. */
	private void rush(ServerLevel level, double radius, float damage) {
		if (altitude > 4) {
			return;
		}
		Vec3 spot = ahead(2.5, 0);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(spot.add(0, 3, 0), radius * 2, 7, radius * 2), boss::canHit)) {
			if (flat(victim.position().subtract(spot)) < radius + victim.getBbWidth() / 2 && rushed.add(victim.getId())) {
				boss.strike(level, victim, damage, 1.8);
			}
		}
	}

	private static double flat(Vec3 v) {
		return Math.hypot(v.x, v.z);
	}

	private static double smooth(double t) {
		double x = Math.clamp(t, 0, 1);
		return x * x * (3 - 2 * x);
	}

	private static float yaw(Vec3 way) {
		return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
	}

	private float yawTo(Vec3 goal) {
		Vec3 way = goal.subtract(boss.position());
		return flat(way) < 0.5 ? boss.getYRot() : yaw(way);
	}

	private static Vec3 forward(float yaw) {
		return Vec3.directionFromRotation(0, yaw);
	}

	/** A place in front of the dragon, {@code right} blocks to its right. */
	private Vec3 ahead(double distance, double right) {
		Vec3 forward = forward(boss.getYRot());
		return boss.position().add(forward.scale(distance)).add(-forward.z * right, 0, forward.x * right);
	}

	/** Turns the body at most {@code most} degrees. */
	private void turn(float yaw, float most) {
		boss.setYRot(Mth.approachDegrees(boss.getYRot(), yaw, most));
	}

	/** Turns towards the target, the head first. */
	private void face(float most) {
		if (target != null) {
			turn(yawTo(target.position()), most);
		}
	}

	private void step(Vec3 way, double speed) {
		double length = flat(way);
		if (length > 0.01) {
			boss.setPos(boss.getX() + way.x / length * speed, boss.getY(), boss.getZ() + way.z / length * speed);
		}
	}

	private Vec3 inside(Vec3 spot, double radius) {
		Vec3 out = spot.subtract(home).multiply(1, 0, 1);
		return out.length() <= radius ? spot : home.add(out.normalize().scale(radius));
	}

	/** How far it is along {@code direction} until the circle around the middle ends. */
	private double exit(Vec3 start, Vec3 direction, double radius) {
		double x = start.x - home.x;
		double z = start.z - home.z;
		double b = x * direction.x + z * direction.z;
		double root = b * b - (x * x + z * z - radius * radius);
		return root < 0 ? 0 : -b + Math.sqrt(root);
	}

	/** A dragon that dies in the air falls down. */
	void fall(int ticks) {
		double floor = floorAt(boss.position());
		boss.setPos(boss.getX(), Math.max(floor, boss.getY() - Math.min(1.2, ticks * 0.05)), boss.getZ());
	}

	/** Head, height above the ground and the edge of the arena, after everything else has moved. */
	private void settle() {
		if (flat(boss.position().subtract(home)) > CHARGE_RADIUS + 2) {
			Vec3 edge = inside(boss.position(), CHARGE_RADIUS + 2);
			boss.setPos(edge.x, boss.getY(), edge.z);
		}
		DragonMove move = boss.move();
		boolean air = move == DragonMove.TAKEOFF || move == DragonMove.FLY || move == DragonMove.DIVE || move == DragonMove.LAND || move == DragonMove.NOVA || move == DragonMove.LEAP;
		if (!air) {
			altitude = 0;
		}
		double y = floorAt(boss.position()) + altitude;
		boss.setPos(boss.getX(), air ? y : Mth.approach((float) boss.getY(), (float) y, 0.4F), boss.getZ());
		float head = boss.getYRot();
		float pitch = 0;
		if (target != null) {
			Vec3 way = target.getEyePosition().subtract(boss.position().add(0, 9, 0));
			head += Mth.clamp(Mth.wrapDegrees(yaw(way) - boss.getYRot()), -60, 60);
			pitch = (float) Math.clamp(-Math.toDegrees(Math.atan2(way.y, flat(way))), -30, 30);
		}
		boss.setYHeadRot(Mth.approachDegrees(boss.getYHeadRot(), head, 8));
		boss.setXRot(pitch);
		boss.setDeltaMovement(Vec3.ZERO);
	}

	private static boolean solid(ServerLevel level, BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	/** Where effects are drawn. In the arena the ground is flat. */
	private Vec3 ground(Vec3 spot) {
		return new Vec3(spot.x, arena ? home.y : floorAt(spot), spot.z);
	}

	/** Without an arena the dragon may stand in its own crater, but a wave has to run over the ground around it. */
	private Vec3 waveGround(Vec3 spot) {
		Vec3 ground = ground(spot);
		double y = ground.y;
		for (int i = 0; i < 8 && !arena; i++) {
			y = Math.max(y, Math.min(ground.y + 2, floorAt(spot.add(Math.cos(i * Math.PI / 4) * 8, 0, Math.sin(i * Math.PI / 4) * 8))));
		}
		return new Vec3(ground.x, y, ground.z);
	}

	/** What the dragon stands on: the steps of the altar, or the landscape for a dragon without an arena. */
	private double floorAt(Vec3 spot) {
		if (arena) {
			double radius = flat(spot.subtract(home));
			return home.y + (radius < 3.5 ? 3 : radius < 6 ? 2 : radius < 8.5 ? 1 : 0);
		}
		BlockPos.MutableBlockPos pos = BlockPos.containing(spot.x, home.y + 5, spot.z).mutable();
		for (int i = 0; i < 18; i++, pos.move(0, -1, 0)) {
			VoxelShape shape = boss.level().getBlockState(pos).getCollisionShape(boss.level(), pos);
			if (!shape.isEmpty()) {
				return i == 0 ? home.y : pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
			}
		}
		return home.y;
	}
}
