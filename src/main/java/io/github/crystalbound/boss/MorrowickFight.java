package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.story.ArenaLanternBlock;
import io.github.crystalbound.story.arena.LanternArena;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A fight for light: hits only count fully next to a burning lantern, and the boss puts them out one by one. Players light them again.
 * From half health it steals all light at once and carries it. As long as it does, it shines itself and hits harder.
 */
public final class MorrowickFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** Reaches for a lantern and puts it out, or for whoever it fights if none burns. */
		SNUFF(60),
		/** Both arms into the ground, with a wave. */
		SLAM(64),
		/** One arm sweeps the ground in front of it. */
		SWIPE(52),
		/** Shakes burning lanterns out of its branches. */
		EMBERS(80),
		STOMP(48),
		/** Opens its cage, and moths fly out that follow the brightest light. */
		MOTHS(76),
		/** Every light goes out, and it hides among five of its own. Only the real one never flickers. From half health on. */
		BLACKOUT(270),
		/** All light flies into its chest. */
		STEAL(130),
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
			return this == SLAM || this == SWIPE || this == STOMP;
		}
	}

	static final List<Attack> ATTACKS = List.of(close(Move.SLAM, 4, 13), close(Move.SWIPE, 5, 11), new Attack(Move.STOMP, 4, 0, 8, true), from(Move.EMBERS, 3, 6),
			from(Move.SNUFF, 5, 0), new Attack(Move.EMBERS, 1, 0, 6, false), everywhere(Move.MOTHS, 4));
	private static final List<Attack> RAGE = java.util.stream.Stream.concat(ATTACKS.stream(), java.util.stream.Stream.of(everywhere(Move.BLACKOUT, 4))).toList();

	private static final List<String> LIMBS = List.of("leg_r", "leg_r_shin", "leg_r_foot", "leg_l", "leg_l_shin", "leg_l_foot", "cage", "head",
			"arm_r", "arm_r_fore", "hand_r", "arm_l", "arm_l_fore", "hand_l");

	/** How far the light of a lantern reaches. */
	public static final double LIGHT = 12;
	/** What is left of a hit in the dark. */
	public static final double DARK = 0.35;
	/** For whoever carries a light. */
	private static final double BLAZING = 1.25;
	private static final int CARRY = 260;
	private static final double CARRYING = 1.25;

	/** Form in which it cannot be seen. */
	public static final int HIDDEN = 1;
	private static final int LIGHTS = 5;
	private static final double SPREAD = 15;
	/** While these ticks of the blackout pass, the lights stand there. */
	private static final int DARKEN = 30;
	private static final int REVEAL = 230;
	/** So long the moths live, and so close they bite. */
	private static final int MOTH_LIFE = 420;
	private static final double BITE = 2.3;
	/** What moths burning in its own flame cost it. */
	private static final float BURNT = 0.04F;
	/** So long somebody has to crouch to put out the light in their hand. */
	private static final int PUT_OUT = 12;

	private static final class Swarm {
		private Vec3 at;
		private int left = MOTH_LIFE;

		private Swarm(Vec3 at) {
			this.at = at;
		}
	}

	private final List<Swarm> swarms = new java.util.ArrayList<>();
	/** Who carries a light in their hand. */
	private ServerPlayer bearer;
	private int crouched;
	private final List<Vec3> lights = new java.util.ArrayList<>();
	private int nextBlackout;
	/** Lantern that is being put out, or -1. */
	private int aimed = -1;
	/** Ticks for which it still carries the light. */
	private int carries;

	MorrowickFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected BossMove big() {
		return Move.STEAL;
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
		return 9.5;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.2 : 0.15;
	}

	@Override
	protected double stride() {
		return 3.8;
	}

	@Override
	protected List<Attack> attacks() {
		return varied(boss.enraged() && carries == 0 && boss.tickCount > nextBlackout ? RAGE : ATTACKS);
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.SWIPE || move == Move.SNUFF;
	}

	@Override
	protected boolean twice(BossMove move) {
		return false;
	}

	@Override
	boolean untouchable() {
		return boss.move() == Move.BLACKOUT && (boss.moveTime(0) < DARKEN || boss.form() != HIDDEN);
	}

	@Override
	protected void struck(io.github.crystalbound.core.Element element) {
		if (boss.form() == HIDDEN && boss.level() instanceof ServerLevel level) {
			// Found: the false lights go out, and it stands there without strength.
			appear(level);
			start(Move.DAZED);
		}
	}

	// ---- the light in the hand ----
	/** Somebody touches a burning lantern. */
	public boolean take(ServerPlayer player, BlockPos lantern) {
		if (!staged() || boss.isDeadOrDying() || bearer != null || boss.move() == Move.BLACKOUT) {
			return false;
		}
		int near = lit().boxed().min(Comparator.comparingDouble(i -> lantern(i).distanceToSqr(Vec3.atCenterOf(lantern)))).orElse(-1);
		if (near < 0) {
			return false;
		}
		ArenaLanternBlock.set(player.level(), BlockPos.containing(lantern(near)), false);
		bearer = player;
		crouched = 0;
		player.level().playSound(null, player, SoundEvents.FIRECHARGE_USE, boss.getSoundSource(), 1, 1.5F);
		player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.crystalbound.light.taken"));
		return true;
	}

	/** Whether a dark lantern may be lit. Uses up the light in the hand, if there is one. */
	public boolean kindle(net.minecraft.world.entity.player.Player player) {
		if (boss.move() == Move.BLACKOUT) {
			return false;
		}
		if (player == bearer) {
			bearer = null;
		}
		return true;
	}

	private void carry(ServerLevel level) {
		if (bearer == null) {
			return;
		}
		if (!bearer.isAlive() || bearer.level() != level || !within(bearer.position())) {
			bearer = null;
			return;
		}
		crouched = bearer.isCrouching() ? crouched + 1 : 0;
		Vec3 hand = bearer.position().add(forward(bearer.getYRot() + 50).scale(0.55)).add(0, 1.1, 0);
		if (crouched >= PUT_OUT || boss.move() == Move.BLACKOUT) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, hand.x, hand.y, hand.z, 14, 0.15, 0.2, 0.15, 0.02);
			level.playSound(null, bearer, SoundEvents.FIRE_EXTINGUISH, boss.getSoundSource(), 1, 1.3F);
			bearer.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.crystalbound.light.out"));
			bearer = null;
			return;
		}
		level.sendParticles(ParticleTypes.FLAME, true, false, hand.x, hand.y, hand.z, 3, 0.08, 0.1, 0.08, 0.005);
		if (boss.tickCount % 2 == 0) {
			level.sendParticles(ParticleTypes.END_ROD, true, false, hand.x, hand.y, hand.z, 1, 0.12, 0.12, 0.12, 0.01);
		}
	}

	// ---- moths ----
	/** Where they are right now. */
	public List<Vec3> moths() {
		return swarms.stream().map(swarm -> swarm.at).toList();
	}

	private void swarms(ServerLevel level) {
		swarms.removeIf(swarm -> !flutter(level, swarm));
	}

	/** To a light in a hand first, then to the lantern next to its prey, and without any light back into the flame. */
	private boolean flutter(ServerLevel level, Swarm swarm) {
		if (--swarm.left <= 0) {
			return false;
		}
		Vec3 flame = boss.form() == HIDDEN ? null : part("cage", 0, -14, 0);
		boolean led = bearer != null;
		Vec3 goal = !staged() && !led ? spot().add(0, 1.2, 0) : led ? bearer.position().add(0, 1.2, 0)
				: lit().mapToObj(this::lantern).min(Comparator.comparingDouble(at -> at.distanceToSqr(spot()))).orElse(flame);
		if (goal != null) {
			Vec3 way = goal.subtract(swarm.at);
			swarm.at = swarm.at.add(way.length() < 0.6 ? Vec3.ZERO : way.normalize().scale(boss.enraged() ? 0.24 : 0.2));
		}
		if (flame != null && swarm.left < MOTH_LIFE - 80 && flat(swarm.at.subtract(boss.position())) < 4.5) {
			// Its own flame is the brightest of all once they are that close.
			level.sendParticles(ParticleTypes.LAVA, true, true, flame.x, flame.y, flame.z, 24, 1.2, 1.2, 1.2, 0);
			level.sendParticles(ParticleTypes.FLAME, true, true, flame.x, flame.y, flame.z, 60, 1.5, 1.5, 1.5, 0.1);
			boss.sound(SoundEvents.GENERIC_BURN, 0.6F);
			if (led) {
				boss.setHealth(Math.max(boss.getMaxHealth() * stop(boss.getHealth() / boss.getMaxHealth()) + 1, boss.getHealth() - boss.getMaxHealth() * BURNT));
			}
			return false;
		}
		for (int i = 0; i < 9; i++) {
			double turn = boss.tickCount * 0.35 + i * 0.7;
			double far = 0.5 + 1.3 * Math.abs(Math.sin(turn * 0.37 + i));
			level.sendParticles(i % 3 == 0 ? ParticleTypes.FIREFLY : ParticleTypes.WHITE_ASH, true, true, swarm.at.x + Math.cos(turn) * far, swarm.at.y + Math.sin(turn * 1.3) * 0.8, swarm.at.z + Math.sin(turn) * far, 1, 0.05, 0.05, 0.05, 0);
		}
		if (boss.tickCount % 12 == 0) {
			level.playSound(null, swarm.at.x, swarm.at.y, swarm.at.z, SoundEvents.BAT_LOOP, boss.getSoundSource(), 0.5F, 1.8F);
			for (LivingEntity victim : victims(level)) {
				if (victim.position().add(0, 1, 0).distanceTo(swarm.at) < BITE) {
					boss.strike(level, victim, stronger(light()) * 0.45F, 0.1);
				}
			}
		}
		return true;
	}

	// ---- blackout ----
	private void blackout(ServerLevel level, int age) {
		if (age == 12) {
			boss.sound(ModSounds.BREATH_CHARGE, 0.6F);
		}
		if (age == DARKEN) {
			if (staged()) {
				lit().boxed().toList().forEach(i -> putOut(level, i));
			}
			nextBlackout = boss.tickCount + 1200;
			lights.clear();
			double turn = random().nextDouble() * Math.PI * 2;
			int real = random().nextInt(LIGHTS);
			for (int i = 0; i < LIGHTS; i++) {
				double angle = turn + i * Math.PI * 2 / LIGHTS;
				Vec3 at = ground(home.add(Math.cos(angle) * SPREAD, 0, Math.sin(angle) * SPREAD));
				if (i == real) {
					boss.setPos(at.x, boss.getY(), at.z);
				} else {
					lights.add(at);
				}
				BossEffect.prop(boss, at, i == real ? 2 : 3 + i, REVEAL - DARKEN);
			}
			boss.setForm(HIDDEN);
			swarms.clear();
			for (LivingEntity victim : victims(level)) {
				victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 120, 0, false, false));
			}
		}
		if (age > DARKEN + 20 && age < REVEAL) {
			// Whoever trusts a false light gets burnt.
			lights.removeIf(at -> {
				boolean near = victims(level).stream().anyMatch(e -> flat(e.position().subtract(at)) < 2.6);
				if (near) {
					BossEffect.circle(boss, at, 4.2F, 12, medium()).tell(Tell.SOUND);
				}
				return near;
			});
			if (age % 40 == 0) {
				level.playSound(null, boss.blockPosition(), SoundEvents.LANTERN_HIT, boss.getSoundSource(), 1.4F, 0.6F);
			}
		}
		if (age == REVEAL) {
			lights.forEach(at -> BossEffect.circle(boss, at, 5, 20, heavy()).tell(Tell.LIGHT));
			appear(level);
			BossEffect.ring(boss, waveGround(boss.position()), 0.55F, 38, 14, medium()).tell(Tell.SOUND);
		}
	}

	private void appear(ServerLevel level) {
		boss.setForm(0);
		lights.clear();
		level.sendParticles(ParticleTypes.FLAME, true, true, boss.getX(), boss.getY() + 4, boss.getZ(), 90, 2, 3, 2, 0.1);
		boss.sound(ModSounds.LANTERN_STRIKE, 0.7F);
	}

	@Override
	protected void ended(ServerLevel level) {
		swarms.clear();
		bearer = null;
	}

	// ---- light ----
	private Vec3 lantern(int i) {
		return LanternArena.lantern(home, i);
	}

	private boolean isLit(int i) {
		BlockState state = boss.level().getBlockState(BlockPos.containing(lantern(i)));
		return state.getBlock() instanceof ArenaLanternBlock && state.getValue(ArenaLanternBlock.LIT);
	}

	private IntStream lit() {
		return IntStream.range(0, LanternArena.LANTERNS).filter(this::isLit);
	}

	/** Whether this place is in the light of a lantern. */
	private boolean bright(Vec3 spot) {
		return lit().anyMatch(i -> flat(lantern(i).subtract(spot)) < LIGHT);
	}

	/** Carrying the light, it can be seen everywhere. Otherwise it or whoever hits it has to be in the light. */
	@Override
	protected double damageFactor(DamageSource source) {
		Entity attacker = source.getEntity();
		if (attacker != null && attacker == bearer) {
			// Light is a weapon for both sides.
			return BLAZING;
		}
		if (!staged() || boss.form() == HIDDEN || carries > 0 || boss.move().helpless() || bright(boss.position()) || attacker != null && bright(attacker.position())) {
			return 1;
		}
		if (attacker != null && boss.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 4, boss.getZ(), 6, 1.2, 1.5, 1.2, 0.01);
			level.playSound(null, attacker, SoundEvents.CANDLE_EXTINGUISH, boss.getSoundSource(), 1, 0.6F);
		}
		return DARK;
	}

	private float stronger(float damage) {
		return carries > 0 ? (float) (damage * CARRYING) : damage;
	}

	@Override
	protected void always(ServerLevel level) {
		if (boss.form() == HIDDEN && boss.move() != Move.BLACKOUT) {
			appear(level);
		}
		carry(level);
		swarms(level);
		boolean trail = carries > 0 && --carries % 3 == 0;
		if (!staged()) {
			return;
		}
		if (trail) {
			Vec3 chest = part("cage", 0, -12, 0);
			level.sendParticles(ParticleTypes.END_ROD, chest.x, chest.y, chest.z, 3, 2, 2.5, 2, 0.02);
		}
		if (boss.tickCount % 8 == 0) {
			// Shows how far the light reaches.
			lit().forEach(i -> {
				Vec3 middle = lantern(i);
				for (int n = 0; n < 5; n++) {
					double angle = random().nextDouble() * Math.PI * 2;
					level.sendParticles(ParticleTypes.SMALL_FLAME, true, false, middle.x + Math.cos(angle) * LIGHT, home.y + 0.15, middle.z + Math.sin(angle) * LIGHT, 1, 0, 0, 0, 0.004);
				}
			});
		}
	}

	private void putOut(ServerLevel level, int i) {
		Vec3 at = lantern(i);
		ArenaLanternBlock.set(level, BlockPos.containing(at), false);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, true, true, at.x, at.y, at.z, 40, 1, 1, 1, 0.02);
		level.playSound(null, BlockPos.containing(at), SoundEvents.FIRE_EXTINGUISH, boss.getSoundSource(), 3, 0.6F);
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case SNUFF -> snuff(level, age);
			case SLAM -> {
				if (age < 10) {
					face(8);
				}
				if (age == 6) {
					BossEffect.circle(boss, ground(ahead(6.4, 0)), 4.6F, 24, stronger(medium()));
					BossEffect.ring(boss, waveGround(ahead(6.4, 0)), 0.5F, 24, 24, stronger(light()));
				}
			}
			case SWIPE -> {
				if (age < 8) {
					face(8);
				}
				if (age == 6) {
					arc(level, 6.8, 62, 6, 3.3F, 18, boss.mirrored() ? 1 : -1, stronger(medium()));
				}
				if (age == 22) {
					boss.sound(ModSounds.SWIPE, 0.5F);
				}
			}
			case EMBERS -> embers(level, age);
			case STOMP -> {
				if (age == 3) {
					BossEffect.circle(boss, ground(boss.position()), 7.6F, 19, stronger(medium()));
				}
			}
			case STEAL -> steal(level, age);
			case MOTHS -> {
				if (age == 26 || age == 40 && boss.enraged()) {
					swarms.add(new Swarm(part("cage", 0, -14, -8)));
					boss.sound(SoundEvents.BAT_TAKEOFF, 0.6F);
				}
			}
			case BLACKOUT -> blackout(level, age);
			default -> { }
		}
	}

	private void snuff(ServerLevel level, int age) {
		if (age == 0) {
			// The one next to whoever it fights.
			aimed = staged() ? lit().boxed().min(Comparator.comparingDouble(i -> lantern(i).distanceToSqr(spot()))).orElse(-1) : -1;
		}
		Vec3 at = aimed < 0 ? spot() : lantern(aimed);
		if (age < 14) {
			turn(yawTo(at), 14);
		}
		if (age == 6) {
			BossEffect.circle(boss, ground(at), 4.5F, 28, stronger(medium()));
		}
		if (age > 8 && age < 34) {
			Vec3 hand = part(boss.mirrored() ? "hand_l" : "hand_r", 0, 6, 0);
			Vec3 between = hand.lerp(at, random().nextDouble());
			level.sendParticles(ParticleTypes.SQUID_INK, true, false, between.x, between.y, between.z, 3, 0.2, 0.2, 0.2, 0.01);
		}
		if (age == 34 && aimed >= 0) {
			putOut(level, aimed);
		}
	}

	private void embers(ServerLevel level, int age) {
		face(2);
		if (age < 20 || age > 56 || age % (boss.enraged() ? 6 : 9) != 0) {
			return;
		}
		boss.sound(SoundEvents.FIRECHARGE_USE, 0.7F);
		for (LivingEntity victim : victims(level)) {
			lob(ahead(1, random().nextInt(9) - 4), victim.position(), 2.3F, 28, 60, stronger(light()));
			lob(ahead(1, random().nextInt(9) - 4), around(victim.position(), 5, 12), 2.3F, 30, 60, stronger(light()));
		}
	}

	private void steal(ServerLevel level, int age) {
		Vec3 chest = part("cage", 0, -12, 0);
		if (age == 20) {
			boss.sound(ModSounds.BREATH_CHARGE, 0.5F);
			BossEffect.circle(boss, ground(boss.position()), 12, 48, stronger(heavy()), true);
		}
		if (staged() && age >= 20 && age < 68) {
			lit().forEach(i -> {
				// The light runs to it in long threads.
				Vec3 way = chest.subtract(lantern(i));
				for (int n = 0; n < 3; n++) {
					Vec3 at = lantern(i).add(way.scale(random().nextDouble()));
					level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 0, way.x * 0.02, way.y * 0.02, way.z * 0.02, 1);
				}
			});
		}
		if (age == 68) {
			if (staged()) {
				lit().boxed().toList().forEach(i -> putOut(level, i));
			}
			carries = CARRY;
			boss.roar(0.7F);
			BossEffect.ring(boss, waveGround(boss.position()), 0.5F, 38, 0, light());
		}
		if (age == 86 || age == 104) {
			BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 38, 0, light());
			boss.sound(ModSounds.SHOCKWAVE, 1.1F);
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case SLAM -> age == 30 ? 1.6F : 0;
			case STOMP -> age == 22 ? 1.2F : 0;
			case STEAL -> age > 24 && age < 68 && age % 4 == 0 ? age / 70F : 0;
			default -> 0;
		};
	}
}
