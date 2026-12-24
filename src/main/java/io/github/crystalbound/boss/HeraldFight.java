package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.Network;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.herald.FloatingPiece;
import io.github.crystalbound.herald.HeraldEnd;
import io.github.crystalbound.herald.HeraldWing;
import io.github.crystalbound.herald.Island;
import io.github.crystalbound.herald.Payloads;
import io.github.crystalbound.herald.Pieces;
import io.github.crystalbound.herald.Scenes;
import io.github.crystalbound.skill.Skills;
import io.github.crystalbound.story.last.EyesPayload;
import io.github.crystalbound.worldgen.arena.Shapes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The last fight. Three times the full health, and he gets up again twice. He never grows: first a fast duel, then his shadow stands up behind him and
 * tears the island apart, and at last his robe falls and six wings unfold. Then there is no island any more, only pieces of it that float in the dark.
 * The ticks belong to the animations in tools/boss_herald.py.
 */
public final class HeraldFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(200),
		/** Three blows with the horn, the last one comes late. */
		COMBO(72),
		/** Runs through its target. */
		THRUST(50),
		/** Vanishes and stands where the player will be. */
		MIRROR(60),
		/** Lines of the floor burst open. Only in the first phase. */
		HORN(90),
		/** Pillars of light fall from the sky. The big attack of the first phase. */
		JUDGEMENT(130),
		/** A hand of his shadow tears a piece out of the island and throws it. Only in the second phase. */
		GRASP(110),
		/** His shadow falls over half of the arena. The big attack of the second phase. */
		ECLIPSE(110),
		/** Three attacks of the bosses before him in a row. Only in the second phase. */
		ECHO(220),
		/** The scenes between the phases. */
		RISE(140), UNVEIL(160),
		/** The end of all things: how the third phase begins, and once more, smaller, below a fifth of his health. */
		END(300), LAST(200),
		/** Two blows with his hands. */
		CLAW(60),
		/** The upper wings come down like blades and split a piece. */
		BLADES(76),
		/** The wings in the middle throw feathers of bone, which stay stuck in the ground. */
		VOLLEY(96),
		/** The lower wings close in front of him. */
		GUARD(140),
		/** All pairs that are left, one after the other. */
		SIX(170),
		/** The star in his chest draws everything in. */
		PULL(130),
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
			return this == COMBO || this == THRUST || this == MIRROR || this == CLAW || this == BLADES || this == SIX;
		}

		@Override
		public boolean airborne() {
			return this == END || this == LAST || this == PULL;
		}

		@Override
		public boolean helpless() {
			return this == DAZED;
		}
	}

	static final int PHASES = 3;
	private static final Attack COMBO = close(Move.COMBO, 5, 6);
	private static final Attack THRUST = from(Move.THRUST, 4, 4);
	private static final Attack MIRROR = everywhere(Move.MIRROR, 4);
	private static final Attack HORN = everywhere(Move.HORN, 4);
	private static final Attack GRASP = everywhere(Move.GRASP, 5);
	private static final Attack ECHO = everywhere(Move.ECHO, 4);
	private static final Attack CLAW = close(Move.CLAW, 4, 7);
	/** Without feathers to throw he comes closer. */
	private static final Attack CLAW_OFTEN = close(Move.CLAW, 9, 12);
	private static final Attack BLADES = everywhere(Move.BLADES, 4);
	private static final Attack VOLLEY = everywhere(Move.VOLLEY, 4);
	private static final Attack GUARD = everywhere(Move.GUARD, 3);
	private static final Attack SIX = everywhere(Move.SIX, 3);
	private static final Attack PULL = everywhere(Move.PULL, 3);
	private static final Attack LAST = everywhere(Move.LAST, 1);
	static final List<List<Attack>> ATTACKS = List.of(List.of(COMBO, THRUST, MIRROR, HORN), List.of(COMBO, THRUST, MIRROR, GRASP, ECHO), List.of(CLAW, BLADES, VOLLEY, GUARD, SIX, PULL));

	/** {@link Boss#form()}: his shadow stands behind him, his robe has fallen, and from the third bit on which pairs of wings are broken. */
	public static final int SHADOW = 1;
	public static final int BARE = 2;
	private static final int BROKEN = 4;
	/** The pairs of his wings. */
	public static final int UPPER = 0;
	public static final int MIDDLE = 1;
	public static final int LOWER = 2;
	public static final int WING_HEALTH = 250;
	/** Hits on the open chest. */
	private static final double STAR = 1.5;
	/** Ticks of {@link Move#DEATH} at which the wings break, one pair after the other, and at which he kneels. */
	private static final int[] BREAKS = {24, 48, 74};
	private static final int KNEELS = 104;

	/** Ticks of the scenes. */
	private static final int RISES = 34;
	private static final int UP = 100;
	private static final int BURSTS = 76;
	private static final int UNFOLDS = 112;
	/** The first and the second end of all things: when the wings are folded and when the star is let go. */
	private static final int FOLDED = 54;
	private static final int ENDS = 174;
	private static final int FOLDED_AGAIN = 28;
	private static final int ENDS_AGAIN = 100;
	/** How high he rises for it. */
	private static final double ABOVE = 6;
	private static final int ROCKS = 3;
	private static final double ROCK_FAR = 13;
	/** Whoever is thrown down by the wave does not lose any hearts for falling so shortly after it. */
	private static final int MERCY = 70;
	private static final float LAST_SHARE = 0.2F;

	/** What of the floor breaks in the first phase at most. */
	private static final double FIRST_SHARE = 0.1;
	private static final double FLOOR = 34;
	/** In the second phase the edge breaks off in so many pieces. Together they are half of the floor. */
	private static final int SECTORS = 6;
	private static final double EDGE = 24;
	private static final double EDGE_END = 37.5;
	/** Ticks of cracks before a piece of the edge falls. */
	private static final int WARNED = 34;
	/** Nobody gets further out than this, and nobody comes back from further below. */
	private static final double LOST = 54;
	private static final double DEEP = 14;
	/** Four hearts. */
	private static final float FALL_DAMAGE = 8;
	private static final int FORGOTTEN = 240;
	/** Every so often he does the same again at once. */
	private static final int AGAIN = 3;
	private static final int ECHO_TICKS = 60;

	private enum Echo {
		/** Cervane, Orrevane, Vhoor, Mournhild, Lethewyn and Morrowick. */
		HERD, STARS, SILENCE, HANDS, FORGET, LANTERN
	}

	private record Later(int tick, Runnable what) {
	}

	private int phase = 1;
	private int attacks;
	private final float[] wings = {WING_HEALTH, WING_HEALTH, WING_HEALTH};
	private boolean throughWing;
	private boolean lastDone;
	private final List<Later> later = new ArrayList<>();
	private Scenes scene;
	private int broken;
	private final List<Integer> sectors = new ArrayList<>();
	private final List<Echo> echoes = new ArrayList<>();
	private double rocksFrom;
	private int mercy;
	/** The island is gone. */
	private boolean hollow;
	private Vec3 torn = Vec3.ZERO;
	private Vec3 aimedAt = Vec3.ZERO;
	private Wreckage nothing;
	private boolean ready;

	HeraldFight(Beast boss) {
		super(boss);
	}

	// ---- what he is ----
	@Override
	public int phase() {
		return phase;
	}

	private boolean bare() {
		return (boss.form() & BARE) != 0;
	}

	public boolean broken(int pair) {
		return (boss.form() & BROKEN << pair) != 0;
	}

	public float wingHealth(int pair) {
		return broken(pair) ? 0 : wings[pair];
	}

	/** The lower wings are closed in front of him. */
	public boolean shut() {
		return boss.move() == Move.GUARD && boss.moveTime(0) > 10 && boss.moveTime(0) < 105 && !broken(LOWER);
	}

	/** There is no island any more. */
	public boolean hollow() {
		return hollow;
	}

	/** How many of “His” eyes are open right now. */
	public int eyes() {
		if (bare()) {
			return 420;
		}
		return (boss.form() & SHADOW) != 0 ? 80 : 5 + Math.round(3 * (1 - boss.getHealth() / boss.getMaxHealth()));
	}

	/** All eyes look at him instead of the player, because the end of all things begins. */
	public static boolean stared(Boss herald) {
		return herald.move() == Move.END && herald.moveTime(0) < FOLDED;
	}

	/** Whether falling costs nothing right now. */
	public boolean merciful() {
		return mercy > 0 || scene != null;
	}

	@Override
	boolean survives() {
		if (phase == PHASES) {
			return false;
		}
		phase++;
		signatures = phase == PHASES ? 99 : 0;
		altitude = 0;
		boss.setSilent(false);
		boss.setHealth(1);
		start(phase == 2 ? Move.RISE : Move.UNVEIL);
		return true;
	}

	@Override
	boolean untouchable() {
		BossMove move = boss.move();
		return move == Move.RISE || move == Move.UNVEIL || move == Move.END && boss.moveTime(0) < ENDS || move == Move.LAST && boss.moveTime(0) < ENDS_AGAIN;
	}

	/** Hits on the wings. Both of a pair share their health, and he feels all of it. */
	public boolean wing(ServerLevel level, int pair, DamageSource source, float damage) {
		if (broken(pair) || untouchable()) {
			return false;
		}
		throughWing = true;
		boolean hurt = boss.hurtServer(level, source, damage);
		throughWing = false;
		if (hurt && boss.isAlive()) {
			wings[pair] -= damage;
			level.sendParticles(ParticleTypes.CRIT, boss.getX(), boss.getY() + 1.6, boss.getZ(), 12, 1.6, 0.8, 1.6, 0.2);
			if (wings[pair] <= 0) {
				breakWing(level, pair);
				start(Move.DAZED);
			}
		}
		return hurt;
	}

	private void breakWing(ServerLevel level, int pair) {
		boss.setForm(boss.form() | BROKEN << pair);
		boss.sound(ModSounds.MASK_BREAK, 0.6F);
		boss.sound(ModSounds.SKIN_BREAK, 0.7F);
		Vec3 at = boss.position().add(0, 2.2 - pair * 0.8, 0);
		HeraldEnd.debris(level, at, 3, 0.5, 44, 0, at, List.of(Blocks.BONE_BLOCK.defaultBlockState(), Blocks.BONE_BLOCK.defaultBlockState(), Blocks.NETHER_WART_BLOCK.defaultBlockState()));
	}

	@Override
	protected double damageFactor(DamageSource source) {
		if (!bare() || throughWing || !(source.getEntity() instanceof LivingEntity attacker) || behind(attacker)) {
			return 1;
		}
		if (shut()) {
			boss.sound(ModSounds.STEEL, 0.7F);
			return 0;
		}
		return broken(LOWER) ? STAR : 1;
	}

	@Override
	protected BossMove big() {
		return phase == 1 ? Move.JUDGEMENT : phase == 2 ? Move.ECLIPSE : Move.LAST;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return bare() ? broken(MIDDLE) ? 2.6 : 4 : 2.6;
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

	/** He never touches the ground: the later in the fight, the higher he floats. Without his upper wings he cannot stay up there. */
	@Override
	protected double steps(double radius) {
		if (boss.isDeadOrDying() || boss.move() == Move.RISE || boss.move() == Move.AWAKEN) {
			return 0;
		}
		double sway = Math.sin(boss.tickCount * 0.07) * 0.18;
		if (bare()) {
			return boss.move() == Move.DAZED ? 0.7 : (broken(UPPER) ? 1 : 2.3) + sway;
		}
		return (boss.form() & SHADOW) != 0 ? 0.55 + sway : 0.12;
	}

	@Override
	protected List<Attack> attacks() {
		if (phase < PHASES) {
			return ATTACKS.get(phase - 1);
		}
		if (!lastDone && boss.getHealth() < boss.getMaxHealth() * LAST_SHARE) {
			return List.of(LAST);
		}
		List<Attack> open = new ArrayList<>(List.of(SIX, PULL, broken(MIDDLE) ? CLAW_OFTEN : CLAW));
		if (!broken(UPPER)) {
			open.add(BLADES);
		}
		if (!broken(MIDDLE)) {
			open.add(VOLLEY);
		}
		if (!broken(LOWER)) {
			open.add(GUARD);
		}
		return open;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.THRUST || move == Move.MIRROR || move == Move.CLAW || phase == 1 && move == Move.COMBO;
	}

	@Override
	protected void prepare() {
		super.prepare();
		if (phase == 1) {
			repeats = ++attacks % AGAIN == 0 ? 1 : 0;
		}
	}

	@Override
	protected void finish(BossMove move) {
		if (move == Move.RISE || move == Move.UNVEIL) {
			endScene();
		}
		if (move == Move.UNVEIL) {
			start(Move.END);
		} else if (move == Move.END || move == Move.LAST) {
			start(Move.DAZED);
		} else {
			super.finish(move);
		}
	}

	@Override
	protected void afterHit(LivingEntity victim) {
		if (!(victim instanceof ServerPlayer player)) {
			return;
		}
		if (boss.move() == Move.ECHO && echo((int) boss.moveTime(0)) == Echo.FORGET && Skills.forget(player, FORGOTTEN) != null) {
			player.level().playSound(null, player.blockPosition(), ModSounds.FORGET, boss.getSoundSource(), 1.4F, 1);
		}
		if (phase == 2) {
			// They all feel it.
			player.level().getPlayers(this::near).forEach(near -> Network.send(near, new EyesPayload(0, false, true, false)));
		}
	}

	// ---- the island ----
	/** On the island of the End, with everything that belongs to it. */
	private boolean staged(ServerLevel level) {
		return arena && level.dimension() == Level.END && Math.hypot(home.x, home.z) < 12;
	}

	private int floorY() {
		return Mth.floor(home.y) - 1;
	}

	/** The island breaks in its own way, see {@link Island}. What other bosses leave behind would be lost twice. */
	@Override
	public Wreckage wreckage(ServerLevel level) {
		if (home == null || !staged(level)) {
			return super.wreckage(level);
		}
		if (nothing == null) {
			// Scars from fights before there was an island that breaks.
			super.wreckage(level).restore(0);
			nothing = new Wreckage(level, home.add(0, 100_000, 0), true, boss.bossKind());
		}
		return nothing;
	}

	/** Where effects lie: on the piece that floats there, or on the ground. */
	private Vec3 on(Vec3 spot) {
		if (hollow) {
			FloatingPiece piece = Pieces.under(boss.level(), new Vec3(spot.x, home.y + 2.5, spot.z));
			if (piece == null) {
				piece = Pieces.nearest(boss.level(), spot);
			}
			if (piece != null) {
				return new Vec3(spot.x, piece.place(1).y, spot.z);
			}
		}
		return ground(spot);
	}

	private void after(int ticks, Runnable what) {
		later.add(new Later(boss.tickCount + ticks, what));
	}

	@Override
	protected void always(ServerLevel level) {
		if (!ready && staged(level)) {
			ready = true;
			Island.of(level).remember(level);
		}
		boss.setSilent(boss.move() == Move.ECHO && echo((int) boss.moveTime(0)) == Echo.SILENCE);
		mercy = Math.max(0, mercy - 1);
		for (Later one : List.copyOf(later)) {
			if (one.tick <= boss.tickCount) {
				later.remove(one);
				one.what.run();
			}
		}
		if (scene != null && scene.tick()) {
			skip(level);
		}
	}

	/** Everything that is still missing happens at once. */
	private void skip(ServerLevel level) {
		BossMove move = boss.move();
		for (int age = (int) boss.moveTime(0); age < move.length(boss.bossKind()); age++) {
			attack(level, move, age);
		}
		finish(move);
	}

	private void endScene() {
		if (scene != null) {
			scene.end();
			scene = null;
		}
	}

	@Override
	protected void ended(ServerLevel level) {
		boss.setSilent(false);
		endScene();
		later.clear();
		HeraldEnd.goBack(level);
		HeraldEnd.music(level.getPlayers(this::near), Payloads.Hush.END);
	}

	/** His wings break one after the other, he sinks to the ground, and nothing of him is larger than anybody else. */
	@Override
	void fall(int ticks) {
		if (!(boss.level() instanceof ServerLevel level)) {
			return;
		}
		for (int pair = 0; pair < BREAKS.length; pair++) {
			if (ticks == BREAKS[pair] && bare() && !broken(pair)) {
				breakWing(level, pair);
			}
		}
		if (ticks == FloatingPiece.RETURNING && staged(level)) {
			// The pieces are where they came from, now the rest follows.
			Island.of(level).restore();
			hollow = false;
		}
		if (ticks == KNEELS) {
			boss.playSound(ModSounds.HERALD_DEATH, 3, 1);
		}
		if (home != null) {
			double t = smooth(ticks / (double) KNEELS);
			Vec3 goal = hollow || staged(level) ? home.add(boss.position().subtract(home).multiply(1, 0, 1).scale(0.96)) : boss.position();
			boss.setPos(goal.x, Mth.lerp(t * 0.12, boss.getY(), floorAt(goal)), goal.z);
			if (ticks >= KNEELS) {
				boss.setPos(goal.x, floorAt(goal), goal.z);
			}
		}
	}

	/** Whoever has fallen comes back, but not for free. Called for everybody on the island in every tick, also after the fight. */
	public static void caught(ServerLevel level, Vec3 middle, ServerPlayer player, HeraldFight fight) {
		boolean gone = fight != null && fight.hollow;
		double far = Math.hypot(player.getX() - middle.x, player.getZ() - middle.z);
		boolean fallen = player.getY() < middle.y - DEEP && far < Island.RADIUS + 2;
		if (!fallen && !(gone && far > LOST) || player.isSpectator() || !player.isAlive()) {
			return;
		}
		boolean hurts = fallen && fight != null && fight.boss.isAlive() && !fight.merciful();
		Vec3 back = HeraldEnd.rescue(level, middle, player);
		player.setDeltaMovement(Vec3.ZERO);
		player.teleportTo(back.x, back.y + 0.1, back.z);
		player.hurtMarked = true;
		player.resetFallDistance();
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, back.x, back.y + 1, back.z, 40, 0.3, 0.7, 0.3, 0.1);
		if (hurts && fight.boss.canHit(player)) {
			player.invulnerableTime = 0;
			player.hurtServer(level, level.damageSources().fellOutOfWorld(), FALL_DAMAGE);
		}
	}

	/** Digs into the floor, never more of it than the first phase may take. {@code deep}: blocks in the middle. */
	private void dig(ServerLevel level, Vec3 at, double radius, int deep) {
		if (!staged(level) || phase != 1) {
			return;
		}
		Island island = Island.of(level);
		int most = (int) (Math.PI * FLOOR * FLOOR * FIRST_SHARE);
		List<BlockState> flying = new ArrayList<>();
		BlockPos middle = BlockPos.containing(at.x, floorY(), at.z);
		int wide = (int) Math.ceil(radius);
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-wide, 0, -wide), middle.offset(wide, 0, wide))) {
			double far = Math.hypot(pos.getX() + 0.5 - at.x, pos.getZ() + 0.5 - at.z) + Shapes.chance(pos.getX(), 4, pos.getZ()) * 0.7;
			if (far > radius || level.getBlockState(pos).isAir() || broken >= most) {
				continue;
			}
			broken++;
			flying.add(level.getBlockState(pos));
			int depth = Math.max(1, (int) Math.round(deep * (1 - far * far / (radius * radius))));
			for (int y = 0; y < depth; y++) {
				island.dig(pos.below(y));
			}
		}
		if (!flying.isEmpty()) {
			HeraldEnd.debris(level, new Vec3(at.x, home.y + 0.3, at.z), radius * 0.7, 0.45, Math.min(40, flying.size() * 2), 0, at, flying.subList(0, Math.min(8, flying.size())));
		}
	}

	private static int sector(double x, double z) {
		return Math.floorMod((int) Math.floor(Math.toDegrees(Math.atan2(z, x)) / (360.0 / SECTORS)), SECTORS);
	}

	/** A sixth of the edge cracks and then breaks off. */
	private void breakEdge(ServerLevel level, int sector, int warned) {
		if (!staged(level) || sectors.contains(sector) || hollow) {
			return;
		}
		sectors.add(sector);
		List<BlockPos> top = new ArrayList<>();
		int reach = (int) Math.ceil(EDGE_END);
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				double far = Math.hypot(x, z);
				// The edge that is left is torn, but on the whole not one block more is gone.
				double edge = EDGE + (Shapes.noise(x / 3.0, 11, z / 3.0) - 0.5) * 4;
				if (far >= edge && far <= EDGE_END && sector(x + 0.01, z + 0.01) == sector) {
					top.add(new BlockPos(x, floorY(), z));
				}
			}
		}
		for (int i = 0; i < 90; i++) {
			BlockPos pos = top.get(random().nextInt(top.size()));
			int from = random().nextInt(Math.max(1, warned / 2));
			after(from, () -> HeraldEnd.crack(level, pos, 5 + pos.getX() % 2));
			after(warned + 14, () -> HeraldEnd.crack(level, pos, -1));
		}
		after(warned / 2, () -> boss.sound(ModSounds.PLATFORM_CRACK, 0.6F));
		after(warned, () -> {
			Island island = Island.of(level);
			// From outside to inside, half a second for all of it.
			top.sort((a, b) -> Double.compare(b.distSqr(BlockPos.ZERO), a.distSqr(BlockPos.ZERO)));
			for (BlockPos pos : top) {
				for (int y = 6; y > -17; y--) {
					if (!level.getBlockState(pos.above(y)).isAir()) {
						island.dig(pos.above(y));
					}
				}
			}
			double angle = Math.toRadians((sector + 0.5) * 360 / SECTORS);
			Vec3 at = home.add(Math.cos(angle) * 30, 0, Math.sin(angle) * 30);
			boss.sound(ModSounds.PLATFORM_BREAK, 0.6F);
			HeraldEnd.debris(level, at, 9, 0.5, 90, 0, at, top.stream().limit(60).map(level::getBlockState).distinct().toList());
		});
	}

	private int freeSector(Vec3 near) {
		int wanted = sector(near.x - home.x, near.z - home.z);
		for (int off : new int[] {0, 1, -1, 2, -2, 3}) {
			int sector = Math.floorMod(wanted + off, SECTORS);
			if (!sectors.contains(sector)) {
				return sector;
			}
		}
		return -1;
	}

	/** Small stones rise around him before something big. */
	private void stones(ServerLevel level, int count) {
		HeraldEnd.debris(level, home, 20, 0.05, count, 1, home, List.of(Blocks.END_STONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState()));
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case COMBO -> age == 52 ? 0.7F : 0;
			case HORN -> age == 28 || age == 44 || age == 60 ? 1.2F : 0;
			case JUDGEMENT -> age == 44 ? 2 : 0;
			case GRASP -> age == 52 ? 1.4F : age == 86 ? 2.2F : 0;
			case ECLIPSE -> age == 80 ? 2.6F : 0;
			case RISE -> age == 26 ? 0.6F : age == UP ? 2.6F : 0;
			case UNVEIL -> age == BURSTS || age == UNFOLDS ? 2.4F : 0;
			case END -> age == ENDS ? 4 : age > FOLDED && age < ENDS && age % 12 == 0 ? 0.4F + 0.8F * (age - FOLDED) / (ENDS - FOLDED) : 0;
			case LAST -> age == ENDS_AGAIN ? 3.4F : 0;
			case BLADES -> age == 40 ? 2 : 0;
			case GUARD -> age == 108 ? 1.6F : 0;
			case SIX -> age == 30 || age == 116 ? 1.8F : 0;
			case PULL -> age == 100 ? 1.4F : 0;
			default -> 0;
		};
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case COMBO -> combo(age);
			case THRUST -> thrust(level, age);
			case MIRROR -> mirror(level, age);
			case HORN -> horn(level, age);
			case JUDGEMENT -> judgement(level, age);
			case GRASP -> grasp(level, age);
			case ECLIPSE -> eclipse(level, age);
			case ECHO -> echo(level, age);
			case RISE -> rise(level, age);
			case UNVEIL -> unveil(level, age);
			case END -> end(level, age);
			case LAST -> last(level, age);
			case CLAW -> claw(age);
			case BLADES -> blades(level, age, 40);
			case VOLLEY -> {
				face(5);
				volley(level, age, 22);
				volley(level, age, 44);
				volley(level, age, 66);
			}
			case GUARD -> guard(level, age, 108);
			case SIX -> six(level, age);
			case PULL -> pull(level, age);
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

	/** Vanishes like a picture in a mirror and strikes where the player is going. */
	private void mirror(ServerLevel level, int age) {
		if (age == 12) {
			glimmer(level);
		}
		if (age == 20) {
			Vec3 way = target instanceof ServerPlayer player ? player.getKnownMovement().multiply(1, 0, 1) : Vec3.ZERO;
			Vec3 goal = spot().add(way.length() > 0.6 ? way.normalize().scale(0.6 * 14) : way.scale(14));
			goal = inside(goal, WALK_RADIUS);
			Vec3 from = goal.subtract(boss.position()).multiply(1, 0, 1);
			Vec3 stand = inside(goal.subtract((way.length() > 0.05 ? way.scale(-1) : from.length() < 0.1 ? forward(boss.getYRot()) : from).normalize().scale(1.8)), WALK_RADIUS);
			boss.setPos(stand.x, boss.getY(), stand.z);
			boss.setYRot(yaw(goal.subtract(stand)));
			glimmer(level);
			BossEffect.blow(boss, ground(goal), 3, 20, medium());
		}
	}

	private void glimmer(ServerLevel level) {
		level.sendParticles(ParticleTypes.END_ROD, true, true, boss.getX(), boss.getY() + 1, boss.getZ(), 40, 0.3, 0.8, 0.3, 0.08);
		level.playSound(null, boss.getX(), boss.getY(), boss.getZ(), SoundEvents.ENDERMAN_TELEPORT, boss.getSoundSource(), 2, 1.5F);
	}

	/** Lines of the floor burst open, one after the other, each towards where somebody stands then. */
	private void horn(ServerLevel level, int age) {
		face(6);
		if (age == 24) {
			boss.sound(ModSounds.HERALD_ROAR, 1.3F);
		}
		if (age == 10 || age == 26 || age == 42) {
			Vec3 start = boss.position();
			float yaw = yawTo(spot());
			Vec3 way = forward(yaw);
			float length = (float) Math.min(30, Math.max(6, exit(start, way, FLOOR)));
			BossEffect.line(boss, ground(start.add(way.scale(1.5))), yaw, length, 2.6F, 18, light());
			after(18, () -> {
				boss.sound(ModSounds.PLATFORM_BREAK, 1.2F);
				for (double far = 3; far < length; far += 1.4) {
					dig(level, start.add(way.scale(far)), 1.3, 2);
				}
			});
		}
	}

	/** Light falls from the sky and stays for three seconds. */
	private void judgement(ServerLevel level, int age) {
		if (age < 30 && flat(boss.position().subtract(home)) > 1) {
			step(home.subtract(boss.position()), Math.max(0.3, flat(boss.position().subtract(home)) / 20));
		}
		if (age == 6) {
			stones(level, 60);
		}
		if (age == 30) {
			boss.sound(ModSounds.HERALD_ROAR, 0.8F);
		}
		if (age == 10) {
			for (LivingEntity victim : victims(level)) {
				light(level, victim.position(), 34, 4.5F);
			}
			for (int i = 0; i < 4; i++) {
				light(level, around(home, 8, 26), 34, 4);
			}
		}
		if (age == 58 || age == 76) {
			for (LivingEntity victim : victims(level)) {
				light(level, victim.position(), 28, 3.2F);
			}
		}
	}

	private void light(ServerLevel level, Vec3 spot, int delay, float radius) {
		Vec3 at = ground(inside(spot, FLOOR - 3));
		BossEffect.pillar(boss, at, radius, delay, 60, heavy(), true);
		after(delay, () -> dig(level, at, radius * 0.75, 2));
	}

	/** The hand of his shadow reaches down behind the edge, tears a piece out and throws it. */
	private void grasp(ServerLevel level, int age) {
		face(4);
		if (age == 18) {
			int sector = freeSector(spot());
			double angle = sector < 0 ? random().nextDouble() * Math.PI * 2 : Math.toRadians((sector + 0.5) * 360 / SECTORS);
			torn = home.add(Math.cos(angle) * 28, 0, Math.sin(angle) * 28);
			if (sector >= 0) {
				breakEdge(level, sector, WARNED);
			}
			boss.sound(ModSounds.FLESH, 0.5F);
		}
		if (age == 52) {
			aimedAt = inside(spot(), EDGE - 3);
			BossEffect.circle(boss, ground(aimedAt), 5, 34, heavy());
			if (staged(level)) {
				HeraldEnd.hurl(level, home, torn, aimedAt, 34);
			}
		}
		if (age == 86) {
			boss.sound(ModSounds.COLLAPSE, 0.8F);
			HeraldEnd.debris(level, ground(aimedAt).add(0, 0.5, 0), 3, 0.6, 70, 0, aimedAt, List.of(Blocks.END_STONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState()));
		}
	}

	/** Half of the arena lies in the shadow. Only the bright half is safe. */
	private void eclipse(ServerLevel level, int age) {
		if (age < 30 && flat(boss.position().subtract(home)) > 1) {
			step(home.subtract(boss.position()), Math.max(0.3, flat(boss.position().subtract(home)) / 20));
		}
		if (age == 4) {
			stones(level, 60);
			// Whoever is attacked always has to run, but never further than one can in the time.
			Vec3 way = spot().subtract(home).multiply(1, 0, 1);
			way = way.length() < 0.5 ? forward(random().nextFloat() * 360) : way.normalize().yRot((random().nextFloat() - 0.5F) * 1.2F);
			Vec3 along = new Vec3(-way.z, 0, way.x);
			BossEffect.line(boss, ground(home.add(way.scale(18)).subtract(along.scale(38))), yaw(along), 76, 36, 76, heavy() * 1.2F);
		}
		if (age == 34) {
			boss.sound(ModSounds.STAR_PULL, 0.6F);
		}
		if (age == 80) {
			boss.sound(ModSounds.HERALD_ROAR, 0.7F);
			int sector = freeSector(spot());
			if (sector >= 0) {
				breakEdge(level, sector, 20);
			}
		}
	}

	// ---- echo of the twelve ----
	private Echo echo(int age) {
		int index = age / ECHO_TICKS;
		return age < 20 || (age - 20) / ECHO_TICKS >= echoes.size() ? null : echoes.get((age - 20) / ECHO_TICKS);
	}

	/** Three of the bosses that are already beaten, one after the other. */
	private void echo(ServerLevel level, int age) {
		face(5);
		if (age == 0) {
			List<Echo> all = new ArrayList<>(List.of(Echo.values()));
			echoes.clear();
			for (int i = 0; i < 3; i++) {
				echoes.add(all.remove(random().nextInt(all.size())));
			}
		}
		Echo echo = echo(age);
		if (echo == null) {
			return;
		}
		int beat = (age - 20) % ECHO_TICKS;
		if (beat == 0) {
			boss.sound(ModSounds.HERALD_ROAR, 1.2F);
		}
		switch (echo) {
			case HERD -> herd(beat);
			case STARS -> stars(level, beat);
			case SILENCE -> silence(level, beat);
			case HANDS -> hands(level, beat);
			case FORGET -> forget(level, beat);
			case LANTERN -> {
				if (beat < 52) {
					behind(level, beat % 26);
				}
			}
		}
	}

	/** Three of these follow each other without a rest, so one alone is weaker. */
	private float echoing() {
		return light() * 0.7F;
	}

	/** Ghosts in lanes side by side. */
	private void herd(int age) {
		if (age != 2) {
			return;
		}
		boss.sound(ModSounds.HERD, 1.1F);
		float yaw = yawTo(spot());
		Vec3 way = forward(yaw);
		Vec3 side = new Vec3(-way.z, 0, way.x);
		double through = spot().subtract(home).dot(side);
		for (int i = -5; i <= 5; i++) {
			double off = through + i * 8;
			if (Math.abs(off) < 28) {
				double half = Math.sqrt(34 * 34 - off * off);
				BossEffect.herd(boss, ground(home.add(side.scale(off)).subtract(way.scale(half))), yaw, (float) half * 2, 3, 30, (int) Math.ceil((half * 2 + BossEffect.HERD_DEPTH) / 1.5), echoing());
			}
		}
	}

	private void stars(ServerLevel level, int age) {
		if (age <= 36 && age % 6 == 0) {
			victims(level).forEach(victim -> lob(boss.position(), age % 12 == 0 ? victim.position() : around(victim.position(), 3, 11), 2.6F, 28, 0, echoing()));
		}
	}

	private void silence(ServerLevel level, int age) {
		if (age >= 2 && age <= 38 && age % 12 == 2) {
			for (LivingEntity victim : victims(level)) {
				Vec3 at = ground(inside(victim.position(), CHARGE_RADIUS));
				BossEffect.circle(boss, at, 2.8F, 17, echoing() * 0.75F);
				level.sendParticles(ParticleTypes.DUST_PLUME, true, true, at.x, at.y + 0.1, at.z, 16, 1.2, 0.05, 1.2, 0.02);
			}
		}
	}

	private void hands(ServerLevel level, int age) {
		if (age == 2 || age == 18 || age == 34) {
			// Where somebody stands, and where the way out would be.
			victims(level).forEach(victim -> {
				BossEffect.pillar(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 1.8F, 22, 14, echoing(), false);
				for (int i = 0; i < 2; i++) {
					BossEffect.pillar(boss, ground(inside(around(victim.position(), 4, 9), CHARGE_RADIUS)), 1.8F, 22, 14, echoing(), false);
				}
			});
		}
	}

	private void forget(ServerLevel level, int age) {
		if (age == 2 || age == 24) {
			boss.sound(ModSounds.SOUL_WARNING, 1);
			for (LivingEntity victim : victims(level)) {
				BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 3.4F, 21, echoing() * 0.8F);
				for (int i = 0; i < 3; i++) {
					double angle = i * Math.PI * 2 / 3 + age;
					BossEffect.circle(boss, ground(inside(victim.position().add(Math.cos(angle) * 8, 0, Math.sin(angle) * 8), CHARGE_RADIUS)), 2.4F, 21, echoing() * 0.8F);
				}
			}
		}
	}

	/** Vanishes and strikes from behind. */
	private void behind(ServerLevel level, int age) {
		if (age == 4) {
			glimmer(level);
			Vec3 way = target == null ? forward(boss.getYRot()) : forward(target.getYRot());
			Vec3 spot = inside(spot().subtract(way.scale(2.6)), WALK_RADIUS);
			boss.setPos(spot.x, boss.getY(), spot.z);
			turn(yawTo(spot()), 360);
			glimmer(level);
		}
		if (age == 8) {
			BossEffect.blow(boss, ground(ahead(2.2, 0)), 2.5F, 14, echoing());
		}
	}

	// ---- the scenes ----
	/** The new strength comes slowly. */
	private void heal(int age, int from, int to) {
		if (age > from && age <= to) {
			boss.setHealth(Math.max(1, boss.getMaxHealth() * (age - from) / (to - from)));
		}
	}

	private void begin(ServerLevel level, int number, int ticks) {
		if (home != null) {
			boss.setPos(home.x, boss.getY(), home.z);
			boss.setYRot(-90);
			scene = Scenes.play(new ArrayList<>(level.getPlayers(player -> near(player) && player.isAlive() && !player.isSpectator())), number, ticks, home);
		}
	}

	/** He falls to his knees, and his shadow gets up instead of him. */
	private void rise(ServerLevel level, int age) {
		if (age == 0) {
			begin(level, 2, Move.RISE.length);
		}
		heal(age, 30, UP);
		if (age == RISES) {
			boss.setForm(SHADOW);
			boss.sound(ModSounds.FLESH, 0.5F);
			stones(level, 70);
		}
		if (age == UP) {
			boss.setEnraged(true);
			boss.roar(0.9F);
			boss.sound(ModSounds.SHOCKWAVE, 0.7F);
			int sector = freeSector(home.add(20, 0, 10));
			if (sector >= 0) {
				breakEdge(level, sector, 4);
			}
		}
	}

	/** His robe bursts, and six wings unfold. */
	private void unveil(ServerLevel level, int age) {
		if (age == 0) {
			begin(level, 3, Move.UNVEIL.length);
		}
		heal(age, 30, UNFOLDS);
		if (age == 20) {
			stones(level, 80);
		}
		if (age == BURSTS) {
			boss.setForm(SHADOW | BARE);
			boss.sound(ModSounds.STAR_BURST, 0.8F);
			Vec3 at = boss.position().add(0, 1.4, 0);
			HeraldEnd.debris(level, at, 1.2, 0.6, 80, 0, at, List.of(Blocks.WHITE_CONCRETE.defaultBlockState(), Blocks.GOLD_BLOCK.defaultBlockState(), Blocks.WHITE_WOOL.defaultBlockState()));
			HeraldWing.grow(level, (Beast) boss);
		}
		if (age == UNFOLDS) {
			boss.setEnraged(true);
			boss.roar(0.7F);
			boss.sound(ModSounds.SHOCKWAVE, 0.6F);
		}
	}

	// ---- the end of all things ----
	private double rockAngle(int rock) {
		return rocksFrom + rock * Math.PI * 2 / ROCKS;
	}

	private void end(ServerLevel level, int age) {
		altitude = ABOVE * smooth(Math.min(age / 42.0, (300 - age) / 60.0));
		if (age < ENDS && flat(boss.position().subtract(home)) > 0.5) {
			step(home.subtract(boss.position()), Math.max(0.2, flat(boss.position().subtract(home)) / 14));
		}
		face(3);
		if (age == 0) {
			HeraldEnd.music(level.getPlayers(this::near), Payloads.Hush.SILENCE);
			Vec3 way = spot().subtract(home);
			// Three rocks around him, the first one not far from whom he looks at.
			rocksFrom = flat(way) < 1 ? 0 : Math.atan2(way.z, way.x) + 0.35;
		}
		if (staged(level)) {
			if (age >= 40 && age < 48) {
				rocks(level, age - 40);
			}
			if (age == 41) {
				boss.sound(ModSounds.PLATFORM_BREAK, 0.5F);
			}
			if (age == FOLDED + 4) {
				Island.of(level).hollow(floorY() - 3);
			}
		}
		if (age == FOLDED) {
			BossEffect.nova(boss, boss.position().add(0, 1.6, 0), 48, ENDS - FOLDED, heavy() * 1.6F);
		}
		if (age > FOLDED && age < ENDS && age % 24 == 0) {
			stones(level, 34);
		}
		if (age == ENDS) {
			explode(level);
		}
		if (age == ENDS + 6) {
			boss.roar(0.6F);
			HeraldEnd.music(level.getPlayers(this::near), Payloads.Hush.LOUD);
		}
	}

	/** One more layer of the three rocks. They grow out of the floor within half a second. */
	private void rocks(ServerLevel level, int layer) {
		Island island = Island.of(level);
		for (int rock = 0; rock < ROCKS; rock++) {
			double angle = rockAngle(rock);
			Vec3 middle = home.add(Math.cos(angle) * ROCK_FAR, 0, Math.sin(angle) * ROCK_FAR);
			for (int x = -4; x <= 4; x++) {
				for (int z = -4; z <= 4; z++) {
					double wide = 3.3 - layer * 0.22 + Shapes.noise((x + rock * 9) / 1.8, layer / 2.0, z / 1.8) * 0.9;
					BlockPos pos = BlockPos.containing(middle.x + x, home.y + layer, middle.z + z);
					if (Math.hypot(x, z) < wide && level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos)).isEmpty()) {
						island.put(pos, (Shapes.hash(pos.getX(), pos.getY(), pos.getZ()) % 4 == 0 ? Blocks.OBSIDIAN : Blocks.END_STONE).defaultBlockState());
					}
				}
			}
		}
	}

	/** The island is gone. */
	private void explode(ServerLevel level) {
		mercy = MERCY;
		boss.sound(ModSounds.STAR_BURST, 0.5F);
		boss.sound(ModSounds.COLLAPSE, 0.6F);
		if (staged(level)) {
			List<Vec3> wanted = new ArrayList<>();
			for (int rock = 0; rock < ROCKS; rock++) {
				wanted.add(home.add(Math.cos(rockAngle(rock)) * (ROCK_FAR + 4), 0, Math.sin(rockAngle(rock)) * (ROCK_FAR + 4)));
			}
			HeraldEnd.breakUp(level, home, wanted, level.getPlayers(player -> near(player) && player.isAlive() && !player.isSpectator()));
			Island.of(level).shatter();
			hollow = true;
		}
		wave(level, 0.9);
		HeraldEnd.debris(level, home, 26, 0.9, 200, 0, home, List.of(Blocks.END_STONE.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState(), Blocks.END_STONE_BRICKS.defaultBlockState()));
	}

	/** Throws everybody back, but nobody off the piece right below them. */
	private void wave(ServerLevel level, double strength) {
		for (LivingEntity victim : victims(level)) {
			Vec3 way = victim.position().subtract(home).multiply(1, 0, 1).normalize();
			victim.push(way.x * strength * 0.45, 0.28, way.z * strength * 0.45);
			victim.hurtMarked = true;
		}
	}

	/** Once more and smaller. Then only four pieces are left. */
	private void last(ServerLevel level, int age) {
		lastDone = true;
		altitude = ABOVE * 0.8 * smooth(Math.min(age / 24.0, (200 - age) / 60.0));
		if (age < ENDS_AGAIN && flat(boss.position().subtract(home)) > 0.5) {
			step(home.subtract(boss.position()), Math.max(0.2, flat(boss.position().subtract(home)) / 10));
		}
		face(3);
		if (age == 4 && hollow) {
			HeraldEnd.fewer(level, level.getPlayers(player -> near(player) && boss.canHit(player)), ENDS_AGAIN - 4);
			boss.sound(ModSounds.PLATFORM_CRACK, 0.5F);
		}
		if (age == FOLDED_AGAIN) {
			BossEffect.nova(boss, boss.position().add(0, 1.6, 0), 34, ENDS_AGAIN - FOLDED_AGAIN, heavy() * 1.2F);
		}
		if (age == ENDS_AGAIN) {
			mercy = MERCY / 2;
			boss.sound(ModSounds.STAR_BURST, 0.7F);
			boss.roar(0.7F);
			wave(level, 0.6);
			HeraldEnd.debris(level, home, 18, 0.8, 120, 0, home, List.of(Blocks.END_STONE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState()));
		}
	}

	// ---- six wings ----
	private void claw(int age) {
		if (age < 12 || age > 18 && age < 26) {
			face(9);
			if (distance() > 2.2) {
				step(spot().subtract(boss.position()), 0.3);
			}
		}
		if (age == 2 || age == 16) {
			BossEffect.circle(boss, on(ahead(2.4, 0)), 3, 14, medium());
		}
	}

	/** Splits the piece on which his target stands. {@code strike}: tick of the blow. */
	private void blades(ServerLevel level, int age, int strike) {
		if (age < strike - 26) {
			face(12);
			double far = distance();
			if (Math.abs(far - 6) > 0.6) {
				step(spot().subtract(boss.position()).scale(far > 6 ? 1 : -1), 0.34);
			}
		}
		if (age == strike - 26) {
			float yaw = yawTo(spot());
			Vec3 at = on(spot());
			aimedAt = at.subtract(forward(yaw).scale(7));
			torn = at;
			BossEffect.line(boss, aimedAt, yaw, 14, 2.8F, 26, heavy());
		}
		if (age == strike) {
			boss.sound(ModSounds.STEEL, 0.5F);
			boss.sound(ModSounds.PLATFORM_BREAK, 0.7F);
			FloatingPiece piece = hollow ? Pieces.under(level, torn.add(0, 1, 0)) : null;
			if (piece != null && !piece.isCut()) {
				HeraldEnd.cut(piece, boss.getYRot());
			}
			HeraldEnd.debris(level, torn.add(0, 0.4, 0), 2.5, 0.5, 50, 0, torn, List.of(Blocks.END_STONE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState(), Blocks.BONE_BLOCK.defaultBlockState()));
		}
	}

	/** Three feathers of bone that stay where they hit. {@code throwing}: tick at which they leave the wings. */
	private void volley(ServerLevel level, int age, int throwing) {
		if (age != throwing) {
			return;
		}
		boss.sound(ModSounds.GALE, 1.5F);
		for (LivingEntity victim : victims(level)) {
			for (int i = 0; i < 3; i++) {
				Vec3 goal = on(i == 0 ? victim.position() : around(victim.position(), 2.2, 4.4));
				Vec3 from = boss.position().add(0, 2, 0).add(forward(boss.getYRot() + 90).scale((i - 1) * 3.4));
				int flight = 16;
				BossEffect.circle(boss, goal, 1.5F, flight, light());
				Vec3 way = goal.subtract(from);
				BossEffect.feather(boss, from, way.normalize(), (float) way.length() / flight, 0);
				after(flight, () -> {
					FloatingPiece piece = Pieces.under(level, goal.add(0, 1, 0));
					if (piece != null) {
						HeraldEnd.spike(piece, goal);
					}
					level.playSound(null, goal.x, goal.y, goal.z, SoundEvents.TRIDENT_HIT_GROUND, boss.getSoundSource(), 1.6F, 0.7F);
				});
			}
		}
	}

	/** Closed wings in front of him, until they burst open. */
	private void guard(ServerLevel level, int age, int bursts) {
		if (age < bursts - 24) {
			face(2.4F);
			if (distance() > 3) {
				step(spot().subtract(boss.position()), 0.13);
			}
		}
		if (age == 10) {
			boss.sound(ModSounds.STEEL, 0.6F);
		}
		if (age == bursts - 24) {
			BossEffect.circle(boss, on(boss.position()), 6.5F, 24, heavy());
		}
		if (age == bursts) {
			boss.sound(ModSounds.GALE, 0.8F);
			shove(level, 9, 0.7);
		}
	}

	/** One pair after the other does what it can do. Those that are broken leave a pause. */
	private void six(ServerLevel level, int age) {
		if (!broken(UPPER)) {
			blades(level, age, 30);
		}
		if (!broken(MIDDLE)) {
			volley(level, age, 66);
		}
		if (age >= 84 && !broken(LOWER)) {
			guard(level, age, 116);
		}
		if (age == 134) {
			BossEffect.circle(boss, on(ahead(2.4, 0)), 3.2F, 18, medium());
		}
	}

	/** Draws in blocks, arrows and players. Whoever has something solid between himself and the star is not moved. */
	private void pull(ServerLevel level, int age) {
		altitude = 1.6 * smooth(Math.min(age / 24.0, (130 - age) / 24.0));
		face(3);
		Vec3 star = boss.position().add(0, 1.5, 0);
		if (age == 26) {
			boss.sound(ModSounds.STAR_PULL, 0.8F);
		}
		if (age >= 28 && age < 92) {
			if (age % 14 == 0) {
				HeraldEnd.debris(level, home, 24, 0.5, 30, 2, star, List.of(Blocks.END_STONE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState()));
			}
			for (Entity entity : level.getEntitiesOfClass(Entity.class, AABB.ofSize(star, 64, 40, 64), entity -> entity != boss && !(entity instanceof BossEffect) && !(entity instanceof FloatingPiece) && !(entity instanceof HeraldWing))) {
				if (entity instanceof LivingEntity living && !boss.canHit(living) || age % 2 == 1 && entity instanceof ServerPlayer) {
					continue;
				}
				Vec3 way = star.subtract(entity.position().add(0, entity.getBbHeight() / 2, 0));
				double far = way.length();
				if (far < 1.5 || far > 32 || entity instanceof LivingEntity && Pieces.covered(boss, star, entity.getEyePosition())) {
					continue;
				}
				boolean player = entity instanceof LivingEntity;
				// Walking against it is just possible.
				Vec3 speed = way.normalize().multiply(1, player ? 0.1 : 1, 1).scale(player ? 0.085 : 0.16);
				entity.push(speed.x, speed.y, speed.z);
				entity.hurtMarked = true;
			}
		}
		if (age == 74) {
			BossEffect.circle(boss, on(boss.position()), 5.5F, 26, heavy());
		}
	}
}
