package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Opens graves under whoever it fights, and calls fallen knights out of them. An open grave can be closed with three blows. Before half
 * health a knight that falls takes its grave with it. After that it rises again until the grave is closed.
 */
public final class MournhildFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** The spade comes down from above. */
		SPADE(66),
		/** The spade goes around in front of it. */
		SWEEP(60),
		/** The ground opens where players stand. */
		GRAVES(80),
		/** Knocks twice, and knights rise. */
		RAISE(86),
		/** Gravestones fall from the sky. */
		STONES(88),
		/** Souls stream out of its coffin. */
		COFFIN(104),
		/** A grave closes over somebody, who has to dig their way out. */
		BURIED(86),
		/** Three tolls. While they sound, her knights strike whatever moves. */
		BELL(168),
		/** Three blows of the spade: a wave, graves everywhere, and then all of them burst. */
		FUNERAL(190),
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
			return this == SPADE || this == SWEEP;
		}
	}

	static final List<Attack> ATTACKS = List.of(close(Move.SPADE, 5, 14), close(Move.SWEEP, 5, 11), from(Move.GRAVES, 5, 0), from(Move.STONES, 4, 6), from(Move.COFFIN, 4, 5), from(Move.BURIED, 4, 0), everywhere(Move.BELL, 4));
	private static final Attack RAISE = everywhere(Move.RAISE, 6);

	private static final List<String> LIMBS = List.of("robe_foot", "robe", "torso", "head", "coffin", "arm_r", "arm_r_fore", "hand_r", "arm_l", "arm_l_fore", "hand_l", "stone3", "stone4", "stone5");

	private static final int DUG = 36;
	private static final int BELOW = 160;
	private static final int[] TOLLS = {48, 90, 132};
	/** So long a toll sounds. */
	private static final int SOUNDS = 22;
	private final java.util.Map<LivingEntity, Vec3> stood = new java.util.HashMap<>();

	private static final int MOST_KNIGHTS = 3;
	private static final int MOST_GRAVES = 6;
	private static final int[] FALLS = {24, 34, 44, 54};

	MournhildFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected BossMove big() {
		return Move.FUNERAL;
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
		return 10;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.17 : 0.13;
	}

	/** The robe grinds over the ground. */
	@Override
	protected double stride() {
		return 0;
	}

	@Override
	protected List<Attack> attacks() {
		List<Attack> attacks = new ArrayList<>(ATTACKS);
		if (knights() == 0) {
			attacks.add(RAISE);
		}
		return varied(attacks);
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.SWEEP || move == Move.SPADE;
	}

	// ---- graves and knights ----
	public List<OpenGrave> graves() {
		return boss.level().getEntitiesOfClass(OpenGrave.class, boss.getBoundingBox().inflate(80), grave -> grave.isAlive() && grave.isGraveOf(boss));
	}

	public int knights() {
		return boss.level().getEntitiesOfClass(FallenKnight.class, boss.getBoundingBox().inflate(80), knight -> knight.isAlive() && knight.serves(boss)).size();
	}

	/** Opens one here, unless there is one close by. The oldest that nobody has come out of closes if there are too many. */
	private OpenGrave open(ServerLevel level, Vec3 spot) {
		Vec3 at = ground(inside(spot, CHARGE_RADIUS));
		List<OpenGrave> graves = graves();
		for (OpenGrave grave : graves) {
			if (flat(grave.position().subtract(at)) < 3) {
				return grave;
			}
		}
		if (graves.size() >= MOST_GRAVES) {
			graves.stream().filter(OpenGrave::isFree).max(Comparator.comparingInt(grave -> grave.tickCount)).ifPresent(grave -> grave.close(level));
		}
		OpenGrave grave = ModEntities.OPEN_GRAVE.create(level, EntitySpawnReason.MOB_SUMMONED);
		grave.snapTo(at.x, at.y, at.z, random().nextInt(4) * 90 + random().nextInt(30) - 15, 0);
		grave.belongTo(boss);
		level.addFreshEntity(grave);
		level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 0.4, at.z, 12, 0.6, 0.3, 0.8, 0.04);
		boss.level().playSound(null, grave.blockPosition(), ModSounds.GRAVE_OPEN, boss.getSoundSource(), 1.4F, 1.1F);
		return grave;
	}

	/** Knights come out of the open graves, or out of new ones around whoever it fights. */
	private void raise(ServerLevel level) {
		int missing = (boss.enraged() ? MOST_KNIGHTS : 2) - knights();
		int delay = 20;
		for (OpenGrave grave : graves()) {
			if (missing > 0 && grave.isFree()) {
				grave.call(delay);
				delay += 12;
				missing--;
			}
		}
		for (; missing > 0; missing--) {
			open(level, around(spot(), 6, 11)).call(delay);
			delay += 12;
		}
	}

	// ---- she buries, you dig ----
	private void bury(ServerLevel level, int age) {
		if (age < 12) {
			face(8);
		}
		if (age == 10) {
			for (LivingEntity victim : victims(level)) {
				Vec3 at = ground(victim.position());
				BossEffect.circle(boss, at, 2.7F, DUG - 10, light()).tell(Tell.ARENA);
				after(DUG - 9, () -> {
					if (boss.canHit(victim) && flat(victim.position().subtract(at)) < 2.7 && victim instanceof ServerPlayer player) {
						close(level, player, at);
					}
				});
			}
		}
	}

	private void close(ServerLevel level, ServerPlayer player, Vec3 at) {
		hint(level, "mournhild.buried");
		ArenaThing mound = thing(ArenaThing.Look.MOUND, at, random().nextFloat() * 360, BELOW).numbered(0, boss.enraged() ? 7 : 5);
		mound.sound(ModSounds.GRAVE_OPEN, 2, 0.7F);
		player.teleportTo(at.x, at.y + 0.05, at.z);
		mound.onHit((digger, source, damage) -> {
			mound.sound(SoundEvents.GRAVEL_BREAK, 1.5F, 0.8F);
			if (--mound.hits <= 0) {
				mound.vanish(level, true);
				player.push(0, 0.5, 0);
				player.hurtMarked = true;
			}
			return true;
		});
		mound.onTick(self -> {
			if (!player.isAlive() || player.level() != level) {
				self.vanish(level, true);
				return;
			}
			if (player.position().distanceTo(at) > 0.6) {
				player.teleportTo(at.x, at.y + 0.05, at.z);
			}
			player.setDeltaMovement(Vec3.ZERO);
			player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6, 6, false, false));
			player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
			if (self.tickCount % 24 == 0) {
				boss.strike(level, player, small() * 0.4F, 0, true);
			}
		});
	}

	/** Whoever does not stand still while the bell sounds is found. */
	private void bell(ServerLevel level, int age) {
		if (age == 8) {
			hint(level, "mournhild.bell");
		}
		for (int toll : TOLLS) {
			if (age == toll - 14) {
				boss.sound(SoundEvents.CHAIN_PLACE, 0.6F);
			}
			if (age == toll) {
				boss.sound(ModSounds.GRAVE_BELL, 0.6F);
				stood.clear();
			}
			int until = toll + (boss.enraged() ? SOUNDS + 10 : SOUNDS);
			if (age >= toll + 6 && age < until && struckAt != toll) {
				if (age % 4 == 0) {
					puff(level, ParticleTypes.SCULK_SOUL, boss.position().add(0, 2, 0), 12, 5, 0.03);
				}
				for (LivingEntity victim : List.copyOf(victims(level))) {
					Vec3 before = stood.put(victim, victim.position());
					if (before != null && before.distanceTo(victim.position()) > 0.06) {
						stood.remove(victim);
						// A spade out of the ground right where it moves.
						puff(level, ParticleTypes.SOUL, victim.position().add(0, 0.8, 0), 40, 0.5, 0.1);
						level.playSound(null, victim.blockPosition(), ModSounds.SWIPE, boss.getSoundSource(), 2, 0.7F);
						boss.strike(level, victim, medium(), 0, true);
						// One blow per toll is enough.
						struckAt = toll;
					}
				}
			}
		}
		if (age == 0) {
			struckAt = -1;
		}
	}

	private int struckAt = -1;

	/** Whoever has stood on a grave does not get away so quickly. */
	@Override
	protected void afterHit(LivingEntity victim) {
		if (boss.move() == Move.GRAVES) {
			victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
		}
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case SPADE -> spade(age);
			case SWEEP -> {
				if (age < 8) {
					face(8);
				}
				if (age == 10) {
					arc(level, 8.4, 72, 7, 3.7F, 21, -1, medium());
				}
				if (age == 27) {
					boss.sound(ModSounds.SWIPE, 0.5F);
				}
			}
			case BURIED -> bury(level, age);
			case BELL -> bell(level, age);
			case GRAVES -> dig(level, age);
			case RAISE -> {
				face(3);
				if (age == 18 || age == 34) {
					boss.sound(ModSounds.GRAVE_BELL, age == 18 ? 0.9F : 0.75F);
					BossEffect.ring(boss, waveGround(boss.position()), 0.5F, boss.enraged() ? 26 : 16, 0, light());
				}
				if (age == 34) {
					raise(level);
				}
			}
			case STONES -> stones(level, age);
			case COFFIN -> coffin(age);
			case FUNERAL -> funeral(level, age);
			default -> { }
		}
	}

	private void spade(int age) {
		if (age < 10) {
			face(8);
		}
		if (age == 10) {
			BossEffect.circle(boss, ground(ahead(9.5, -1)), 5, 22, medium());
			if (boss.enraged()) {
				BossEffect.line(boss, ground(ahead(12, -1)), boss.getYRot(), 26, 4, 30, medium());
			} else {
				BossEffect.ring(boss, waveGround(ahead(9.5, -1)), 0.5F, 24, 22, light());
			}
		}
		if (age == 27) {
			boss.sound(ModSounds.SWIPE, 0.45F);
		}
	}

	private void dig(ServerLevel level, int age) {
		face(3);
		int times = boss.enraged() ? 3 : 2;
		for (int n = 0; n < times; n++) {
			int start = 14 + n * 12;
			if (age == start) {
				for (LivingEntity victim : victims(level)) {
					BossEffect.circle(boss, ground(victim.position()), 2.8F, 26, medium());
					marks.add(new Mark(ground(victim.position()), boss.tickCount + 26));
				}
			}
		}
	}

	/** Where a grave opens, and at which tick of the boss. */
	private record Mark(Vec3 spot, int tick) {
	}

	private final List<Mark> marks = new ArrayList<>();

	@Override
	protected void always(ServerLevel level) {
		if (boss.move().helpless()) {
			marks.clear();
		}
		marks.removeIf(mark -> {
			if (boss.tickCount < mark.tick) {
				return false;
			}
			open(level, mark.spot);
			return true;
		});
	}

	private void stones(ServerLevel level, int age) {
		face(3);
		for (int fall : FALLS) {
			if (age != fall) {
				continue;
			}
			boss.sound(ModSounds.SWIPE, 0.8F);
			for (LivingEntity victim : victims(level)) {
				lob(ahead(-1, random().nextInt(13) - 6), victim.position(), 2.6F, 28, 0, medium());
				for (int i = boss.enraged() ? 3 : 2; i > 0; i--) {
					lob(ahead(-1, random().nextInt(13) - 6), around(victim.position(), 5, 12), 2.6F, 30, 0, medium());
				}
			}
		}
	}

	private void coffin(int age) {
		if (age < 18) {
			face(6);
		}
		if (age == 12) {
			// A cone from its right to its left.
			BossEffect.jet(boss, ground(boss.position()), boss.getYRot(), 16, 48, light() * 0.8F);
		}
		if (age == 26) {
			boss.sound(ModSounds.SOULS, 1);
		}
	}

	private void funeral(ServerLevel level, int age) {
		if (age > 60 && age < 74 || age > 104 && age < 116) {
			face(10);
		}
		if (age == 14) {
			boss.sound(ModSounds.GRAVE_BELL, 0.7F);
			BossEffect.circle(boss, ground(ahead(8, 0)), 7, 26, heavy());
			BossEffect.ring(boss, waveGround(ahead(8, 0)), 0.55F, 42, 26, medium());
		}
		if (age == 58) {
			boss.sound(ModSounds.GRAVE_BELL, 0.6F);
			for (LivingEntity victim : victims(level)) {
				Vec3 at = victim.position();
				for (int i = 0; i < 6; i++) {
					double angle = i * Math.PI / 3;
					Vec3 spot = i == 0 ? at : at.add(Math.cos(angle) * 8, 0, Math.sin(angle) * 8);
					BossEffect.circle(boss, ground(inside(spot, CHARGE_RADIUS)), 2.8F, 26, medium());
					marks.add(new Mark(ground(inside(spot, CHARGE_RADIUS)), boss.tickCount + 26));
				}
			}
		}
		if (age == 94) {
			boss.sound(ModSounds.GRAVE_BELL, 0.5F);
			// Every open grave bursts. Whoever has closed them has room.
			graves().forEach(grave -> BossEffect.pillar(boss, grave.position(), 4.6F, 34, 24, heavy(), true));
			BossEffect.circle(boss, ground(boss.position()), 9, 34, heavy());
		}
		if (age == 128) {
			boss.roar(0.7F);
			graves().stream().filter(OpenGrave::isFree).forEach(grave -> grave.close(level));
			raise(level);
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case SPADE -> age == 32 ? 1.7F : 0;
			case RAISE -> age == 18 || age == 34 ? 1 : 0;
			case GRAVES -> age > 38 && age < 70 && age % 5 == 0 ? 0.4F : 0;
			case FUNERAL -> age == 40 || age == 84 ? 2 : age == 128 ? 2.6F : 0;
			default -> 0;
		};
	}
}
