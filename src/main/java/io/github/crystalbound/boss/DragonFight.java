package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What the two dragons do at which tick of a move. */
public final class DragonFight extends BossFight {
	private static final double FLY_HEIGHT = 9;
	private static final double CIRCLE_RADIUS = 25;
	private static final double DIVE_SPEED = 1.7;
	private static final double CHARGE_SPEED = 1.15;
	/** Tick of the pillars move at which the great one strikes. */
	private static final int GREAT_PILLAR = 104;
	private static final int[] BEATS = {50, 80, 110, 140, 170};

	private static final int[] CURRENTS = {80, 112, 144};
	private static final int[] BOLTS = {60, 88, 116, 144, 168};
	/** Morning, noon and evening of Solareth. */
	private int day;
	private int grounded;

	/** How far the body reaches ahead of where it stands when it rushes. */
	private static final float BODY = 6.5F;

	/** Where the pillars of light stand, for every player on whose way they are. */
	private final Map<Integer, List<Vec3>> stars = new java.util.LinkedHashMap<>();
	/** What a take-off is for. */
	private boolean toNova;
	private boolean toOverload;
	private int passes;
	private Vec3 from = Vec3.ZERO;
	private Vec3 to = Vec3.ZERO;
	private int flight;
	private int circling;

	DragonFight(DragonBoss boss) {
		super(boss);
	}

	private DragonKind kind() {
		return ((DragonBoss) boss).kind();
	}

	@Override
	public void order(BossMove move) {
		toNova = false;
		toOverload = false;
		passes = 1;
		super.order(move);
	}

	@Override
	protected List<AttackChoice.Attack> attacks() {
		java.util.List<AttackChoice.Attack> all = new java.util.ArrayList<>(AttackChoice.of(kind()));
		double health = boss.getHealth() / boss.getMaxHealth();
		if (kind() == DragonKind.NOCTYRR) {
			all.add(AttackChoice.everywhere(DragonMove.SURGE, 3));
			all.add(AttackChoice.everywhere(DragonMove.HUNT, 3));
		} else if (health < 0.75) {
			all.add(AttackChoice.everywhere(DragonMove.NOON, health > 0.4 ? 4 : 2));
			if (health < 0.5) {
				all.add(AttackChoice.everywhere(DragonMove.BURNING_SKY, 4));
			}
		}
		return all;
	}

	@Override
	protected double wantedDistance() {
		return kind() == DragonKind.SOLARETH ? 11 : 8;
	}

	@Override
	protected double headHeight() {
		return 9;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == DragonMove.BREATH || move == DragonMove.CLAWS || move == DragonMove.STORM;
	}

	@Override
	protected void prepare() {
		passes = boss.enraged() ? 3 : 1 + random().nextInt(2);
		super.prepare();
	}

	@Override
	protected void act(ServerLevel level, BossMove move, int age) {
		switch ((DragonMove) move) {
			case AWAKEN -> awaken(level, age);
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
			case NOON -> noon(level, age);
			case BURNING_SKY -> burningSky(level, age);
			case SURGE -> surge(level, age);
			case HUNT -> hunt(level, age);
			case CLAWS -> claws(age);
			case LEAP -> leap(age);
			case CHARGE_START -> aimCharge(age);
			case CHARGE -> charge(level, age);
			case SKID -> skid(age);
			case STORM -> storm(level, age);
			case LANCE -> lance(age);
			case TAIL_SWEEP -> whirl(age, 11, 28);
			case OVERLOAD -> overload(level, age);
			case IDLE, ROAR, STAGGER, STUNNED, DEATH -> { }
		}
	}

	/** The big attack always happens in the middle, so that everybody can reach a safe place. */
	@Override
	protected void signature() {
		if (kind() == DragonKind.SOLARETH) {
			toNova = true;
			start(DragonMove.TAKEOFF);
		} else {
			toOverload = true;
			start(DragonMove.LEAP);
		}
	}

	@Override
	protected void finish(BossMove move) {
		switch ((DragonMove) move) {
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
			case BURNING_SKY -> start(DragonMove.STAGGER);
			case HUNT -> {
				if (grounded >= 3) {
					start(DragonMove.STUNNED);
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

	// ---- Both dragons ----
	private void awaken(ServerLevel level, int age) {
		boolean sun = kind() == DragonKind.SOLARETH;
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

	private void whirl(int age, float radius, float damage) {
		if (age == 0) {
			BossEffect.circle(boss, ground(boss.position()), radius, 19, damage);
		}
		if (age == 14) {
			boss.sound(ModSounds.SWIPE, 0.6F);
		}
	}

	/** Tired in the evening. */
	@Override
	protected double damageFactor(net.minecraft.world.damagesource.DamageSource source) {
		return day == 3 ? 1.2 : 1;
	}

	@Override
	boolean untouchable() {
		return boss.form() == Boss.UNSEEN;
	}

	@Override
	protected void always(ServerLevel level) {
		if (boss.form() == Boss.UNSEEN && boss.move() != DragonMove.HUNT) {
			boss.setForm(0);
			altitude = 0;
		}
		if (kind() == DragonKind.SOLARETH && boss.move() != DragonMove.AWAKEN) {
			double health = boss.getHealth() / boss.getMaxHealth();
			int now = health > 0.75 ? 1 : health > 0.3 ? 2 : 3;
			if (now != day && !boss.isDeadOrDying()) {
				if (day != 0) {
					hint(level, "solareth.day" + now);
				}
				day = now;
			}
			// The light on its way over the sky.
			if (boss.tickCount % 5 == 0 && now > 1) {
				puff(level, now == 2 ? ParticleTypes.END_ROD : ParticleTypes.CRIMSON_SPORE, around(home, 4, 34).add(0, 6, 0), 3, 2, 0.01);
			}
		}
	}

	// ---- Solareth ----
	private void noon(ServerLevel level, int age) {
		face(2);
		if (age == 8) {
			hint(level, "solareth.noon");
			boss.sound(ModSounds.CONSTELLATION, 0.7F);
			clear(level, ArenaThing.Look.SHADE);
			int count = boss.enraged() ? 3 : 4;
			double first = random().nextDouble() * Math.PI * 2;
			Vec3 middle = target == null ? home : inside(target.position(), WALK_RADIUS - 8);
			for (int i = 0; i < count; i++) {
				double angle = first + i * Math.PI * 2 / count;
				thing(ArenaThing.Look.SHADE, ground(inside(middle.add(Math.cos(angle) * 13, 0, Math.sin(angle) * 13), CHARGE_RADIUS)), (float) Math.toDegrees(angle), 190).numbered(i, 0);
			}
		}
		if (age == 60) {
			boss.roar(1.2F);
		}
		if (age > 66 && age < 176) {
			if (age % 3 == 0) {
				for (int i = 0; i < 9; i++) {
					Vec3 at = around(home, 2, 38);
					level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y + 9, at.z, 0, 0, -1, 0, 0.6);
				}
			}
			if (age % 14 == 0) {
				for (LivingEntity victim : victims(level)) {
					if (!shaded(victim)) {
						puff(level, ParticleTypes.FLAME, victim.position().add(0, 1, 0), 14, 0.3, 0.03);
						boss.strike(level, victim, 9, 0, true);
						if (boss.canHit(victim)) {
							victim.igniteForSeconds(2);
						}
					}
				}
			}
			if (boss.enraged() && age == 120) {
				// The first of them does not stand it.
				things(ArenaThing.Look.SHADE).stream().filter(shade -> shade.number == 0).forEach(shade -> {
					shade.sound(ModSounds.COLLAPSE, 2, 1.3F);
					shade.vanish(level, true);
				});
			}
		}
	}

	private boolean shaded(LivingEntity victim) {
		return things(ArenaThing.Look.SHADE).stream().anyMatch(shade -> flat(shade.position().subtract(victim.position())) < 3.3 && victim.getY() < shade.getY() + 4.5);
	}

	/** Fire falls in walls that cross the arena. Every wall has gaps, and in the evening they stop. */
	private void burningSky(ServerLevel level, int age) {
		face(3);
		if (age == 12) {
			hint(level, "solareth.sky");
			boss.roar(0.8F);
		}
		if (age >= 30 && age <= 170 && (age - 30) % 20 == 0) {
			int wave = (age - 30) / 20;
			boss.sound(ModSounds.FEATHER, 0.7F);
			// A row further on each time, from one side to the other and back.
			double along = (wave % 8 - 3.5) * 9 * (wave % 2 == 0 ? 1 : -1);
			boolean across = wave % 2 == 0;
			int gap = random().nextInt(3) - 1;
			for (int i = -4; i <= 4; i++) {
				if (Math.floorMod(i, 3) == Math.floorMod(gap, 3)) {
					continue;
				}
				Vec3 at = home.add(across ? i * 8.5 : along, 0, across ? along : i * 8.5);
				if (flat(at.subtract(home)) < 42) {
					BossEffect.pillar(boss, ground(at), 3.4F, 26, 10, 24, false);
				}
			}
			for (LivingEntity victim : victims(level)) {
				BossEffect.pillar(boss, ground(victim.position()), 2.6F, 24, 6, 22, false);
			}
		}
		if (age == 196) {
			// Dusk.
			hint(level, "solareth.dusk");
			boss.sound(ModSounds.CONSTELLATION, 0.5F);
			puff(level, ParticleTypes.CRIMSON_SPORE, home.add(0, 8, 0), 200, 16, 0.02);
		}
	}

	private void surge(ServerLevel level, int age) {
		face(3);
		if (age == 10) {
			hint(level, "noctyrr.surge");
			boss.sound(ModSounds.OVERLOAD_CHARGE, 1.3F);
			clear(level, ArenaThing.Look.DRY);
			thing(ArenaThing.Look.WATER, ground(home).add(0, -0.42, 0), 0, 154).onTick(water -> water.go(new Vec3(water.getX(), Math.min(ground(home).y + 0.03, water.getY() + 0.02), water.getZ())));
			double first = random().nextDouble() * Math.PI * 2;
			Vec3 middle = target == null ? home : inside(target.position(), WALK_RADIUS - 8);
			int count = boss.enraged() ? 3 : 5;
			for (int i = 0; i < count; i++) {
				double angle = first + i * Math.PI * 2 / count;
				thing(ArenaThing.Look.DRY, ground(inside(middle.add(Math.cos(angle) * 11, 0, Math.sin(angle) * 11), CHARGE_RADIUS)).add(0, 0.15, 0), 0, 154).numbered(i, 0);
			}
		}
		for (int current : CURRENTS) {
			if (age > current - 26 && age < current && age % 2 == 0) {
				for (int i = 0; i < 3 + (age - current + 26) / 3; i++) {
					Vec3 at = around(home, 2, 40);
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, true, true, at.x, ground(at).y + 0.7, at.z, 4, 1, 0.05, 1, 0.1);
				}
			}
			if (age == current) {
				boss.sound(ModSounds.LANCE_CHARGE, 0.7F);
				boss.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F);
				for (int i = 0; i < 60; i++) {
					Vec3 at = around(home, 1, 41);
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, true, true, at.x, ground(at).y + 0.7, at.z, 10, 1.6, 0.1, 1.6, 0.3);
				}
				for (LivingEntity victim : victims(level)) {
					// It runs through the water, so a jump at the right moment helps as well.
					if (things(ArenaThing.Look.DRY).stream().noneMatch(stone -> stone.holds(victim)) && victim.getY() < ground(victim.position()).y + 0.5) {
						boss.strike(level, victim, 26, 0.3, true);
					}
				}
			}
		}
	}

	private void hunt(ServerLevel level, int age) {
		if (age == 0) {
			grounded = 0;
			clear(level, ArenaThing.Look.ROD);
		}
		if (age < 16) {
			face(4);
		}
		if (age == 18) {
			hint(level, "noctyrr.hunt");
			boss.sound(ModSounds.WING, 0.5F);
			puff(level, ParticleTypes.LARGE_SMOKE, boss.position().add(0, 6, 0), 160, 3, 0.05);
			boss.setForm(Boss.UNSEEN);
			Vec3 middle = target == null ? home : inside(target.position(), WALK_RADIUS - 8);
			double first = random().nextDouble() * Math.PI * 2;
			int count = boss.enraged() ? 2 : 3;
			for (int i = 0; i < count; i++) {
				double angle = first + i * Math.PI * 2 / count;
				ArenaThing rod = thing(ArenaThing.Look.ROD, ground(inside(middle.add(Math.cos(angle) * 9, 0, Math.sin(angle) * 9), CHARGE_RADIUS)), random().nextInt(360), 190).numbered(i, 3);
				rod.onHit((player, source, damage) -> {
					if (rod.mood() == 1) {
						return false;
					}
					rod.mood(1);
					rod.sound(SoundEvents.ANVIL_PLACE, 1, 1.5F);
					return true;
				});
			}
		}
		if (age > 18 && age < 176 && age % 26 == 0) {
			boss.sound(ModSounds.WING, 0.6F);
		}
		for (int bolt : BOLTS) {
			if (age > bolt - 16 && age < bolt && target != null) {
				// A dark cloud with sparks above whoever it hunts.
				puff(level, ParticleTypes.LARGE_SMOKE, target.position().add(0, 7, 0), 8, 1.3, 0.01);
				puff(level, ParticleTypes.ELECTRIC_SPARK, target.position().add(0, 6.4, 0), 3, 0.8, 0.1);
			}
			if (age == bolt && target != null) {
				ArenaThing rod = things(ArenaThing.Look.ROD).stream().filter(one -> one.mood() == 1 && one.distanceTo(target) < 11).min(java.util.Comparator.comparingDouble(target::distanceToSqr)).orElse(null);
				LightningBolt flash = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
				flash.setVisualOnly(true);
				flash.snapTo(rod != null ? rod.position().add(0, 3, 0) : target.position());
				level.addFreshEntity(flash);
				if (rod != null) {
					grounded++;
					puff(level, ParticleTypes.ELECTRIC_SPARK, rod.position().add(0, 4, 0), 80, 0.6, 0.5);
					if (--rod.hits <= 0) {
						rod.vanish(level, true);
					}
				} else {
					boss.strike(level, target, 30, 0.6, true);
				}
			}
		}
		if (age == 172) {
			if (target != null) {
				Vec3 at = inside(target.position().add(forward(target.getYRot()).scale(12)), WALK_RADIUS);
				boss.setPos(at.x, boss.getY(), at.z);
				turn(yawTo(target.position()), 360);
			}
			altitude = 16;
			boss.setForm(0);
			clear(level, ArenaThing.Look.ROD);
			if (grounded >= 3) {
				hint(level, "noctyrr.grounded");
				chip(0.05);
			}
		}
		if (age > 172) {
			altitude = Math.max(0, 16 * (1 - (age - 172) / 16.0));
			if (age == 188) {
				boss.sound(ModSounds.SLAM, 0.7F);
				BossEffect.ring(boss, waveGround(boss.position()), 0.7F, 28, 0, 20);
			}
		}
	}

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
				BossEffect.pillar(boss, ground(inside(sum.scale(1.0 / star.size()), WALK_RADIUS)), 8, 34, 26, 40, true);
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
		BossEffect.pillar(boss, spot, 3, 24, corner ? GREAT_PILLAR - age - 24 : 6, 26, false);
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
		rush(level, 2.5, 4, 34);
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
		rush(level, 2.5, 3.6, 36);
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
				BossEffect.donut(boss, ground(home), i % 2 == 0 ? 10 : 0, i % 2 == 0 ? 60 : 13, 27, 40, true);
			}
			// The storm also follows the players, the second time without a break.
			if (age == BEATS[i] - 18 || signatures > 1 && (age == BEATS[i] - 9 || age == BEATS[i])) {
				victims(level).forEach(v -> BossEffect.circle(boss, ground(v.position()), 2, 13, 20));
			}
		}
	}
}
