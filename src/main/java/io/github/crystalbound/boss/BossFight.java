package io.github.crystalbound.boss;

import io.github.crystalbound.core.Element;
import io.github.crystalbound.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The course of a fight on the server, the same for every boss: who is there, whom it attacks, when it turns, walks, rests, roars and
 * uses its big attack. What the boss does at which tick of a move is written in its own fight, for example {@link DragonFight}.
 * The ticks belong to the animations in tools/boss_anims.py.
 */
public abstract class BossFight {
	/** Pillars stand at 37 blocks, the moat begins at 46. */
	protected static final double WALK_RADIUS = 31;
	/** Nobody gets further out than two blocks more than this. */
	protected static final double CHARGE_RADIUS = 42;
	static final double NETHER_EDGE = 26;
	private static final double FIGHT_RADIUS = 80;
	private static final int RESET_TICKS = 200;
	/** In so many ticks a boss that waits has come down to the ground. */
	private static final int SETTLING = 40;
	/** Tick of every roar at which the shout begins. */
	private static final int SHOUT = 24;

	protected final Boss boss;
	private final Set<UUID> participants = new HashSet<>();
	/** Everybody the current rush has hit already. */
	private final Set<Integer> rushed = new HashSet<>();
	protected Vec3 home;
	protected boolean arena;
	private boolean paid;
	/** Read from a saved world, so nobody was here for a while. */
	private boolean interrupted;
	/** Only does what it is told, see {@link #order}. */
	protected boolean manual;
	private int players = 1;
	private int alone;
	private int pause = 20;
	/** How many big attacks there have been. */
	protected int signatures;
	/** Height of the feet above the ground in moves that are {@link BossMove#airborne}, negative below it. */
	protected double altitude;
	protected LivingEntity target;
	private boolean chooseAgain;
	private boolean calm;
	private BossMove last;
	/** How often the current attack is repeated. */
	protected int repeats;
	private Wreckage wreckage;
	private PlacedBlocks placed;
	private final Vigil vigil;
	private final Announcer announcer;
	/** What it has already shown in this fight. The first time everything comes more slowly. */
	private final Set<BossMove> shown = new HashSet<>();
	/** So high above the middle the fight ends. */
	private double top = 60;
	/** Who died in this fight. They wait outside until it is over. */
	private final Set<UUID> fallen = new HashSet<>();

	protected BossFight(Boss boss) {
		this.boss = boss;
		vigil = new Vigil(this, boss);
		announcer = new Announcer(boss);
	}

	// ---- What every boss has to say about itself ----
	/** Plays one tick of a move. {@code age} counts from 0. */
	protected abstract void act(ServerLevel level, BossMove move, int age);

	/** The attacks it chooses from right now. There always have to be two for every distance, because it never does the same twice. */
	protected abstract List<AttackChoice.Attack> attacks();

	/** The big attack: once at half health, once more at a quarter. */
	protected abstract void signature();

	/** So close it walks up to its target. */
	protected abstract double wantedDistance();

	/** Height of the head, from where it looks at its target. */
	protected abstract double headHeight();

	/** What follows when an animation is over. */
	protected void finish(BossMove move) {
		rest();
	}

	/** Whether the move may also be played the other way round. */
	protected boolean mirrors(BossMove move) {
		return false;
	}

	/** Whether it does this faster than usual right now. */
	protected boolean quick(BossMove move) {
		return false;
	}

	/** How an attack announces itself. */
	protected Tell tell(BossMove move) {
		return move.tell();
	}

	final void announce(ServerLevel level, BossEffect effect) {
		announcer.tick(level, effect);
	}

	/** Called right before an attack is chosen. */
	protected void prepare() {
		repeats = 0;
	}

	/** After somebody was hurt by the boss or one of its effects. */
	protected void afterHit(LivingEntity victim) {
	}

	/** How much of a hit gets through to it. */
	protected double damageFactor(DamageSource source) {
		return 1;
	}

	/** How strong an element is against it. {@code strong}: what the player gets for the right one. */
	public double elementFactor(Element element, double strong) {
		return 1;
	}

	/** After every hit of a player that has hurt it. */
	protected void struck(Element element) {
	}

	/** The same, for those who care about how they were hit. */
	protected void hitBy(ServerPlayer player, DamageSource source) {
	}

	/** After a perfect block against it or one of its effects. */
	public void parried(ServerPlayer player) {
	}

	/** Whose colours and sounds its attacks have. */
	protected BossKind look() {
		return boss.bossKind();
	}

	/** In every tick of the fight, whatever the boss does. */
	protected void always(ServerLevel level) {
	}

	protected double walkSpeed() {
		return boss.enraged() ? 0.34 : 0.24;
	}

	/** Which part of the fight this is, from 1. */
	public int phase() {
		return 1;
	}

	/** Called at the last hit. True if the boss goes on fighting after it. */
	boolean survives() {
		return false;
	}

	/** Nothing can hurt it right now. */
	boolean untouchable() {
		return false;
	}

	/** A small blow of a boss of this level. */
	final float small() {
		return 3 + 0.3F * boss.bossKind().level;
	}

	// ---- No easy tricks ----
	/** Whether the arena itself holds somebody up right now, so that being in the air is no trick. */
	protected boolean carries(ServerPlayer player) {
		return false;
	}

	/** So high above the ground somebody may stand. */
	protected double reachable() {
		return 4.6;
	}

	/** It never leaves its place, so it does not jump next to anybody. */
	protected boolean rooted() {
		return false;
	}

	/** Whether it may pull or push somebody who stays far away. Not where the ground ends next to them. */
	protected boolean gathers() {
		return true;
	}

	/** The edge of the fight. Stairs, gates and stands lie outside. */
	protected double edge() {
		// The halls of the Nether are smaller, and their doors stay open.
		return boss.bossKind().nether() ? NETHER_EDGE : 47;
	}

	/** Whether a place counts as part of the fight. */
	public boolean within(Vec3 at) {
		if (home == null) {
			return false;
		}
		double far = Math.hypot(at.x - home.x, at.z - home.z);
		return arena && !boss.bossKind().human() ? far <= edge() && at.y > home.y - 30 && at.y < home.y + top : far < FIGHT_RADIUS && Math.abs(at.y - home.y) < 60;
	}

	/** Whether somebody has a part in this fight in an arena. Also after a fall out of it. */
	boolean fights(ServerPlayer player) {
		return arena && home != null && (participants.contains(player.getUUID()) || within(player.position()));
	}

	/** The middle of the fighting ground. */
	public final Vec3 home() {
		return home != null ? home : boss.position();
	}

	/** Whether players may build here against it. */
	boolean building(BlockPos pos) {
		return arena && !boss.waiting() && !boss.isRemoved() && !boss.isDeadOrDying() && within(Vec3.atCenterOf(pos)) && pos.getY() >= home.y - 3;
	}

	public PlacedBlocks placed(ServerLevel level) {
		if (placed == null) {
			placed = new PlacedBlocks(level, boss);
		}
		return placed;
	}

	/** One hit never goes past this share of the health: the next part of the fight begins there. */
	protected float stop(float share) {
		return share > 0.5F ? 0.5F : share > 0.25F ? 0.25F : 0;
	}

	/** Lands next to its target. */
	protected void leapTo(ServerLevel level) {
		if (target == null) {
			return;
		}
		Vec3 way = boss.position().subtract(target.position()).multiply(1, 0, 1);
		Vec3 spot = inside(target.position().add((way.length() < 0.5 ? new Vec3(0, 0, 1) : way.normalize()).scale(wantedDistance())), WALK_RADIUS);
		Theme theme = Theme.of(look());
		for (int i = 0; i < 10; i++) {
			Vec3 at = boss.position().lerp(spot, i / 9.0);
			level.sendParticles(theme.spark(), true, true, at.x, home.y + 1.5, at.z, 10, 0.8, 1.2, 0.8, 0.05);
		}
		boss.setPos(spot.x, boss.getY(), spot.z);
		turn(yawTo(target.position()), 360);
		shove(level, 5, 0.6);
	}

	/** Whoever died in this fight is led out again, and nobody else leaves an arena without a gate. */
	private void guard(ServerLevel level) {
		if (!arena || boss.bossKind().human()) {
			return;
		}
		for (ServerPlayer player : level.getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
			boolean out = fallen.contains(player.getUUID());
			if (out && within(player.position())) {
				Vec3 spot = outside();
				player.teleportTo(spot.x, spot.y, spot.z);
				player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.crystalbound.arena.fallen"));
			} else if (!out && participants.contains(player.getUUID()) && !boss.bossKind().story() && near(player) && flat(player.position().subtract(home)) > edge()) {
				Vec3 spot = inside(player.position(), edge() - 4);
				player.teleportTo(spot.x, home.y + 0.1, spot.z);
				player.resetFallDistance();
				player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.crystalbound.arena.closed"));
				level.sendParticles(Theme.of(look()).spark(), true, true, spot.x, home.y + 1, spot.z, 40, 0.5, 1, 0.5, 0.05);
			}
		}
	}

	/** Where somebody waits who may not come in. */
	private Vec3 outside() {
		io.github.crystalbound.story.ArenaSite site = io.github.crystalbound.story.Cosmos.at(boss.level(), home);
		if (site != null) {
			return Vec3.atBottomCenterOf(site.exit());
		}
		int x = (int) Math.floor(home.x);
		int z = (int) Math.floor(home.z) + 58;
		return new Vec3(x + 0.5, boss.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) + 0.1, z + 0.5);
	}

	// ---- Beginning and end ----
	void enterArena(Vec3 center, boolean paid) {
		home = center;
		arena = true;
		this.paid = paid;
		// The temple above does not belong to it. Whoever fell waits there.
		io.github.crystalbound.story.ArenaSite site = io.github.crystalbound.story.Cosmos.at(boss.level(), center);
		if (site != null && site.exit().getY() > center.y + 20) {
			top = Math.min(top, site.exit().getY() - center.y - 3);
		}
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
			wreckage = new Wreckage(level, home != null ? home : boss.position(), arena, boss.bossKind());
		}
		return wreckage;
	}

	int playerCount() {
		return players;
	}

	/** Who has fought in it and is still near. */
	public List<ServerPlayer> participants() {
		return ((ServerLevel) boss.level()).getPlayers(p -> participants.contains(p.getUUID()) && !p.isSpectator() && near(p));
	}

	protected boolean near(LivingEntity entity) {
		return home != null && entity.level() == boss.level() && Math.hypot(entity.getX() - home.x, entity.getZ() - home.z) < FIGHT_RADIUS && Math.abs(entity.getY() - home.y) < 60;
	}

	/** For tests and commands: plays one move with everything that belongs to it and then waits for the next order. */
	public void order(BossMove move) {
		boss.wake();
		manual = true;
		repeats = 0;
		start(move);
	}

	/** Ends the effect of {@link #order}. */
	public void resume() {
		manual = false;
	}

	// ---- The rule of a boss ----
	private record Later(int tick, Runnable what) {
	}

	private final List<Later> later = new ArrayList<>();
	private final List<ArenaThing> things = new ArrayList<>();

	/** Does something in this many ticks, unless the boss is dead by then. */
	protected final void after(int ticks, Runnable what) {
		later.add(new Later(boss.tickCount + ticks, what));
	}

	/** What {@link #after} was still waiting for does not happen any more. */
	protected final void forgetLater() {
		later.clear();
	}

	private void due() {
		List<Later> now = later.stream().filter(one -> one.tick <= boss.tickCount).toList();
		later.removeAll(now);
		now.forEach(one -> one.what.run());
	}

	protected final ArenaThing thing(ArenaThing.Look look, Vec3 at, float yaw, int life) {
		ArenaThing thing = ArenaThing.put(boss, look, at, yaw, life);
		things.add(thing);
		return thing;
	}

	/** Everything of this kind that is still there. */
	public final List<ArenaThing> things(ArenaThing.Look look) {
		things.removeIf(ArenaThing::isRemoved);
		return things.stream().filter(thing -> thing.look() == look).toList();
	}

	protected final void clear(ServerLevel level, ArenaThing.Look look) {
		things(look).forEach(thing -> thing.vanish(level, false));
	}

	/** Costs it a share of its health, but never ends a part of the fight. */
	protected final void chip(double share) {
		if (!boss.isDeadOrDying()) {
			float most = boss.getMaxHealth();
			boss.setHealth(Math.max(Math.min(boss.getHealth(), most * stop(boss.getHealth() / most) + 1), boss.getHealth() - (float) (most * share)));
		}
	}

	/** Tells everybody in the fight something about its rule. */
	protected final void hint(ServerLevel level, String key) {
		level.getPlayers(this::near).forEach(player -> player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.crystalbound.rule." + key)));
	}

	/** Whether something of this kind stands between a place and somebody. */
	protected final boolean behindThing(ArenaThing.Look look, Vec3 from, LivingEntity victim) {
		Vec3 a = new Vec3(from.x, victim.getY() + 0.9, from.z);
		Vec3 b = victim.position().add(0, 0.9, 0);
		return things(look).stream().anyMatch(thing -> thing.getBoundingBox().inflate(0.4).clip(a, b).isPresent());
	}

	protected static void puff(ServerLevel level, net.minecraft.core.particles.ParticleOptions what, Vec3 at, int count, double spread, double speed) {
		level.sendParticles(what, true, true, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	protected static net.minecraft.core.particles.ParticleOptions bits(net.minecraft.world.level.block.Block block) {
		return new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState());
	}

	// ---- Every tick ----
	final void tick(ServerLevel level) {
		if (home == null) {
			home = boss.position();
		}
		if (interrupted) {
			leave(level);
			return;
		}
		if (boss.waiting()) {
			lurk(level);
			return;
		}
		if (boss.tickCount <= 1) {
			start(boss.bossKind().move(BossMove.AWAKEN));
		}
		if (!someoneThere(level)) {
			return;
		}
		findTarget(level);
		// A move starts at the end of a tick, so its first tick is the next one.
		int age = (int) boss.moveTime(0) - 1;
		BossMove move = boss.move();
		switch (move.ordinal()) {
			case BossMove.IDLE -> idle();
			case BossMove.AWAKEN -> {
				wreckage(level).repair(age);
				if (age == 2) {
					boss.sound(ModSounds.AWAKEN, 1);
				}
				if (age == 0 && target != null) {
					turn(yawTo(target.position()), 360);
				}
				act(level, move, age);
			}
			case BossMove.ROAR -> {
				face(4);
				if (age == SHOUT) {
					boss.setEnraged(true);
					boss.roar(0.9F);
					shove(level, 16, 2.2);
				}
				act(level, move, age);
			}
			case BossMove.DEATH -> { }
			default -> {
				// A move that is played faster has some ticks at once.
				for (int part = (int) (boss.moveTime(0) - boss.pace()); part <= age && boss.move() == move; part++) {
					act(level, move, part);
				}
			}
		}
		if (!move.loops() && boss.move() == move && age >= move.length(boss.bossKind()) - 1) {
			finish(move);
		}
		due();
		always(level);
		guard(level);
		if (!manual) {
			vigil.tick(level, level.getPlayers(p -> boss.canHit(p) && within(p.position())));
		}
		if (boss.tickCount % 2 == 0) {
			// Nothing that players have built stops its body.
			double body = boss.getBbWidth() / 2 + 0.8;
			Vec3 at = boss.position();
			placed(level).smash(block -> Math.hypot(block.x - at.x, block.z - at.z) < body && block.y > at.y - 0.6 && block.y < at.y + headHeight());
		}
		settle();
	}

	/** While it waits. It has to do as little as possible, because it may take long. */
	private void lurk(ServerLevel level) {
		if (boss.tickCount <= SETTLING) {
			if (boss.tickCount == 1) {
				act(level, boss.move(), 0);
			}
			settle();
		}
		if (boss.tickCount % 4 != 0) {
			return;
		}
		if (level.getDifficulty() == Difficulty.PEACEFUL) {
			boss.discard();
		} else if (!boss.bossKind().story() && !level.getPlayers(p -> boss.canHit(p) && enters(level, p)).isEmpty()) {
			boss.wake();
		}
	}

	/** Those of the story are awakened by their arena. */
	private boolean enters(ServerLevel level, ServerPlayer player) {
		double up = player.getY() - home.y;
		if (!within(player.position()) || up < -8 || up > (boss.bossKind().nether() ? 14 : 24)) {
			return false;
		}
		// Whoever walks past a hall of the Nether behind its walls has not come in yet.
		return !boss.bossKind().nether() || flat(player.position().subtract(home)) < 20 || boss.hasLineOfSight(player);
	}

	/** False if the boss has left. */
	private boolean someoneThere(ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (arena && player.isDeadOrDying() && participants.contains(player.getUUID())) {
				fallen.add(player.getUUID());
			}
		}
		List<ServerPlayer> here = level.getPlayers(p -> p.isAlive() && !p.isSpectator() && within(p.position()) && !fallen.contains(p.getUUID()));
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

	private void idle() {
		if (target == null) {
			return;
		}
		face(5);
		double distance = flat(target.position().subtract(boss.position()));
		boolean outside = inside(boss.position(), WALK_RADIUS) != boss.position();
		if (outside) {
			step(home.subtract(boss.position()), 0.35);
		} else if (distance > wantedDistance()) {
			Vec3 before = boss.position();
			step(target.position().subtract(before), walkSpeed());
			if (inside(boss.position(), WALK_RADIUS) != boss.position()) {
				boss.setPos(before);
			}
		}
		if (pause > 0) {
			pause--;
		} else if (!manual && boss.canHit(target)) {
			double off = Math.abs(Mth.wrapDegrees(yawTo(target.position()) - boss.getYRot()));
			// Somebody close behind gets the attack for that, for all others it turns around first.
			if (off > 20 && !(off > 100 && AttackChoice.reachesBehind(attacks(), distance, last))) {
				face(7);
			} else {
				next(distance);
			}
		}
	}

	/** Whether it still waits before the next attack. */
	protected final boolean pausing() {
		return pause > 0;
	}

	private void next(double distance) {
		int due = AttackChoice.signaturesDue(boss.getHealth() / boss.getMaxHealth());
		if (due > 0 && !boss.enraged()) {
			start(boss.bossKind().move(BossMove.ROAR));
		} else if (signatures < due) {
			signatures++;
			signature();
		} else {
			boolean behind = Math.abs(Mth.wrapDegrees(yawTo(target.position()) - boss.getYRot())) > 100;
			prepare();
			// What nobody has seen yet comes first.
			List<AttackChoice.Attack> options = attacks().stream().map(o -> shown.contains(o.move()) ? o : new AttackChoice.Attack(o.move(), o.weight() * 5, o.min(), o.max(), o.close())).toList();
			last = AttackChoice.choose(options, distance, behind, last, random().nextDouble());
			start(last);
		}
	}

	/** For fights that choose on their own what comes next: whether this was already shown. */
	protected final boolean known(BossMove move) {
		return shown.contains(move);
	}

	protected final void start(BossMove move) {
		rushed.clear();
		boolean attack = move.ordinal() > BossMove.DEATH && !move.helpless();
		boolean slow = attack && !manual && shown.add(move) && !quick(move);
		boss.play(move, mirrors(move) && random().nextBoolean(), quick(move), slow);
		calm = slow;
	}

	/** Some bosses may do an attack twice, if that is their style. */
	protected final void again(BossMove move) {
		if (repeats > 0 && !manual) {
			repeats--;
			start(move);
		} else {
			rest();
		}
	}

	protected final void rest() {
		// Between two attacks it may choose somebody else, but never during one.
		chooseAgain = true;
		// Something new comes alone.
		pause = AttackChoice.pause(boss.enraged(), random().nextDouble()) + (calm ? 20 : 0);
		start(boss.bossKind().move(BossMove.IDLE));
	}

	/** Pushes everybody away without hurting them. */
	protected final void shove(ServerLevel level, double radius, double strength) {
		boss.sound(ModSounds.SHOCKWAVE, 0.9F);
		level.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, boss.getX(), boss.getY() + 2, boss.getZ(), 1, 0, 0, 0, 0);
		level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(boss.position(), radius * 2 + boss.getBbWidth(), radius * 2 + 10, radius * 2 + boss.getBbWidth()), boss::canHit).forEach(e -> boss.push(e, strength));
	}

	// ---- Helpers ----
	protected final RandomSource random() {
		return boss.getRandom();
	}

	protected final List<LivingEntity> victims(ServerLevel level) {
		List<LivingEntity> victims = new ArrayList<>(level.getPlayers(p -> boss.canHit(p) && near(p)));
		if (victims.isEmpty() && target != null) {
			victims.add(target);
		}
		return victims;
	}

	/** The body itself hits everybody in the way, once per rush. {@code reach}: from its feet to the middle of the blow. */
	protected final void rush(ServerLevel level, double reach, double radius, float damage) {
		if (altitude > 4) {
			return;
		}
		Vec3 spot = ahead(reach, 0);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(spot.add(0, 3, 0), radius * 2, 7, radius * 2), boss::canHit)) {
			if (flat(victim.position().subtract(spot)) < radius + victim.getBbWidth() / 2 && rushed.add(victim.getId())) {
				boss.strike(level, victim, damage, 1.8);
			}
		}
	}

	protected static double flat(Vec3 v) {
		return Math.hypot(v.x, v.z);
	}

	protected static double smooth(double t) {
		double x = Math.clamp(t, 0, 1);
		return x * x * (3 - 2 * x);
	}

	protected static float yaw(Vec3 way) {
		return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
	}

	protected final float yawTo(Vec3 goal) {
		Vec3 way = goal.subtract(boss.position());
		return flat(way) < 0.5 ? boss.getYRot() : yaw(way);
	}

	protected static Vec3 forward(float yaw) {
		return Vec3.directionFromRotation(0, yaw);
	}

	/** A place in front of the boss, {@code right} blocks to its right. */
	protected final Vec3 ahead(double distance, double right) {
		Vec3 forward = forward(boss.getYRot());
		return boss.position().add(forward.scale(distance)).add(-forward.z * right, 0, forward.x * right);
	}

	/** Turns the body at most {@code most} degrees. */
	protected final void turn(float yaw, float most) {
		boss.setYRot(Mth.approachDegrees(boss.getYRot(), yaw, most));
	}

	/** Turns towards the target, the head first. */
	protected final void face(float most) {
		if (target != null) {
			turn(yawTo(target.position()), most);
		}
	}

	protected final void step(Vec3 way, double speed) {
		double length = flat(way);
		if (length > 0.01) {
			boss.setPos(boss.getX() + way.x / length * speed, boss.getY(), boss.getZ() + way.z / length * speed);
		}
	}

	/** The nearest place in the arena, or the same place if it is in there already. */
	protected Vec3 inside(Vec3 spot, double radius) {
		Vec3 out = spot.subtract(home).multiply(1, 0, 1);
		return out.length() <= radius ? spot : home.add(out.normalize().scale(radius));
	}

	/** How far it is along {@code direction} until the circle around the middle ends. */
	protected final double exit(Vec3 start, Vec3 direction, double radius) {
		double x = start.x - home.x;
		double z = start.z - home.z;
		double b = x * direction.x + z * direction.z;
		double root = b * b - (x * x + z * z - radius * radius);
		return root < 0 ? 0 : -b + Math.sqrt(root);
	}

	/** Once, when it dies. After that {@link #always} is not called any more. */
	protected void ended(ServerLevel level) {
	}

	/** A boss that dies in the air falls down. */
	void fall(int ticks) {
		double floor = floorAt(boss.position());
		boss.setPos(boss.getX(), Math.max(floor, boss.getY() - Math.min(1.2, ticks * 0.05)), boss.getZ());
	}

	/** Head, height above the ground and the edge of the arena, after everything else has moved. */
	private void settle() {
		Vec3 edge = inside(boss.position(), CHARGE_RADIUS + 2);
		if (edge != boss.position()) {
			boss.setPos(edge.x, boss.getY(), edge.z);
		}
		boolean air = boss.move().airborne();
		if (!air) {
			altitude = 0;
		}
		double y = floorAt(boss.position()) + altitude;
		boss.setPos(boss.getX(), air ? y : Mth.approach((float) boss.getY(), (float) y, 0.4F), boss.getZ());
		float head = boss.getYRot();
		float pitch = 0;
		if (target != null) {
			Vec3 way = target.getEyePosition().subtract(boss.position().add(0, headHeight(), 0));
			head += Mth.clamp(Mth.wrapDegrees(yaw(way) - boss.getYRot()), -60, 60);
			pitch = (float) Math.clamp(-Math.toDegrees(Math.atan2(way.y, flat(way))), -30, 30);
		}
		boss.setYHeadRot(Mth.approachDegrees(boss.getYHeadRot(), head, 8));
		boss.setXRot(pitch);
		boss.setDeltaMovement(Vec3.ZERO);
	}

	protected static boolean solid(ServerLevel level, BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	protected final Vec3 around(Vec3 middle, double least, double most) {
		double angle = random().nextDouble() * Math.PI * 2;
		double radius = least + (most - least) * random().nextDouble();
		return middle.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
	}

	/** Where effects are drawn. In the arena the ground is flat. */
	protected final Vec3 ground(Vec3 spot) {
		return new Vec3(spot.x, arena ? home.y + surface() : floorAt(spot), spot.z);
	}

	/** How far above the ground of its arena the marks lie. */
	protected double surface() {
		return 0;
	}

	/** Without an arena the boss may stand in its own crater, but a wave has to run over the ground around it. */
	protected final Vec3 waveGround(Vec3 spot) {
		Vec3 ground = ground(spot);
		double y = ground.y;
		for (int i = 0; i < 8 && !arena; i++) {
			y = Math.max(y, Math.min(ground.y + 2, floorAt(spot.add(Math.cos(i * Math.PI / 4) * 8, 0, Math.sin(i * Math.PI / 4) * 8))));
		}
		return new Vec3(ground.x, y, ground.z);
	}

	/** Height of the ground in an arena, by the distance from the middle: the altar has three steps. */
	protected double steps(double radius) {
		return radius < 3.5 ? 3 : radius < 6 ? 2 : radius < 8.5 ? 1 : 0;
	}

	/** What the boss stands on: the steps of the altar, or the landscape for a boss without an arena. */
	protected final double floorAt(Vec3 spot) {
		if (arena) {
			double radius = flat(spot.subtract(home));
			return home.y + steps(radius);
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
