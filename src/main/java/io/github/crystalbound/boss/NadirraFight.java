package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.nether.Shows;
import io.github.crystalbound.nether.Upside;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Hangs from the ceiling and turns gravity. Dust falls before floor and ceiling change places. Whoever is in the air at that moment, because they
 * have jumped, lands softly. On the ceiling they stand between the branches of her dress, where her crystal is open.
 */
public final class NadirraFight extends NetherFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Two swings of her long arms. */
		RAKE(76),
		/** Roots grow out of the floor and out of the ceiling. */
		ROOTS(92),
		/** Lets whole trees fall. */
		TREES(110),
		/** Floor and ceiling change places. */
		TURN(96),
		/** For a moment everybody has a down of their own. */
		TWIST(118),
		/** Gravity turns three times, and roots close in from the edge. */
		OVERTHROW(230),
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
			return this == RAKE;
		}
	}

	/** From the floor to the ceiling of her hall. */
	public static final int HIGH = 17;
	private static final List<Attack> ATTACKS = List.of(close(Move.RAKE, 5, 11), everywhere(Move.ROOTS, 4), everywhere(Move.TREES, 3), everywhere(Move.TURN, 5), everywhere(Move.TWIST, 3));
	private static final List<String> LIMBS = List.of("dress", "waist", "chest", "head", "arm_r", "arm_r_fore", "arm_l", "arm_l_fore");
	/** So long before gravity turns the dust falls. */
	private static final int DUST = 48;
	/** A jump counts if it began at most so many ticks before. */
	private static final int JUMP = 12;

	/** When each player has jumped the last time. */
	private final Map<UUID, Integer> jumped = new HashMap<>();
	private final Set<UUID> grounded = new HashSet<>();
	/** Who falls hard, and since when. */
	private final Map<UUID, Integer> falling = new HashMap<>();

	NadirraFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected List<Attack> attacks() {
		return ATTACKS;
	}

	@Override
	protected BossMove big() {
		return Move.OVERTHROW;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 6;
	}

	@Override
	protected double headHeight() {
		return 4;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.14 : 0.1;
	}

	@Override
	protected double stride() {
		return 0;
	}

	/** She holds on to the ceiling, so nothing throws her down. */
	@Override
	void fall(int ticks) {
	}

	/** Her crystal is only open to those who stand where she hangs from. */
	@Override
	protected double damageFactor(DamageSource source) {
		return source.getEntity() instanceof LivingEntity attacker && attacker.getY() > boss.getY() + HIGH / 2.0 ? 1.7 : 0.85;
	}

	// ---- gravity ----
	@Override
	protected void always(ServerLevel level) {
		for (ServerPlayer player : level.getPlayers(p -> boss.canHit(p) && near(p))) {
			UUID id = player.getUUID();
			if (player.onGround()) {
				grounded.add(id);
				Integer since = falling.get(id);
				if (since != null && boss.tickCount - since > 5) {
					falling.remove(id);
					boss.strike(level, player, light(), 0, true);
				}
			} else if (grounded.remove(id)) {
				jumped.put(id, boss.tickCount);
			}
		}
		falling.values().removeIf(since -> boss.tickCount - since > 80);
	}

	/** Bits of the ceiling come down, and off the floor for those above. */
	private void dust(ServerLevel level, int age) {
		if (age == 0) {
			boss.sound(ModSounds.ROOT_WARNING, 0.7F);
		}
		if (age % 2 == 0) {
			var bits = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.RED_SAND.defaultBlockState());
			level.sendParticles(bits, true, true, home.x, home.y + HIGH - 0.3, home.z, 20 + age, 9, 0.1, 9, 0);
			level.sendParticles(ParticleTypes.CRIMSON_SPORE, true, true, home.x, home.y + 5, home.z, 30, 9, 4, 9, 0);
		}
	}

	/** Turns everybody, or with {@code own} each of them in a way of their own. */
	private void turnOver(ServerLevel level, int ticks, boolean own) {
		boss.sound(ModSounds.GRAVITY, 1);
		boolean up = random().nextBoolean();
		for (ServerPlayer player : level.getPlayers(p -> !p.isSpectator() && !p.isCreative() && near(p))) {
			boolean above = Upside.is(player);
			if (own && up == above && level.getPlayers(p -> !p.isSpectator() && !p.isCreative() && near(p)).size() > 1) {
				// This one keeps the old down for now.
				up = !up;
				continue;
			}
			up = !up;
			boolean soft = !player.onGround() && boss.tickCount - jumped.getOrDefault(player.getUUID(), -99) <= JUMP;
			if (above) {
				Upside.end(player);
			} else {
				Upside.turn(player, ticks);
			}
			if (soft) {
				level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1, player.getZ(), 16, 0.4, 0.4, 0.4, 0.03);
				level.playSound(null, player, ModSounds.QUARTZ_CHIME, boss.getSoundSource(), 1, 1.5F);
			} else {
				falling.put(player.getUUID(), boss.tickCount);
			}
		}
	}

	/** Where a mark has to lie so that somebody sees it: on their own ground. */
	private Vec3 footing(Vec3 spot, boolean above) {
		Vec3 low = ground(inside(spot, HALL));
		return above ? low.add(0, HIGH - 0.12, 0) : low;
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case RAKE -> {
				if (age < 10 || age > 32 && age < 40) {
					face(8);
				}
				if (age == 12 || age == 40) {
					arc(6.5, 70, 6, 3.4F, 16, age == 12 ? 2 : -2, medium());
					if (target != null && Upside.is(target)) {
						BossEffect.circle(boss, footing(target.position(), true), 3.2F, 20, medium());
					}
				}
				if (age == 26 || age == 54) {
					boss.sound(ModSounds.SWIPE, 0.6F);
				}
			}
			case ROOTS -> {
				face(3);
				if (age >= 14 && age <= 50 && (age - 14) % 12 == 0) {
					for (LivingEntity victim : victims(level)) {
						roots(level, victim.position(), 2.6F, medium() * 0.55F);
						roots(level, around(victim.position(), 4, 8), 2.6F, medium() * 0.55F);
					}
				}
			}
			case TREES -> {
				face(3);
				if (age >= 16 && age <= 64 && (age - 16) % 16 == 0) {
					for (LivingEntity victim : victims(level)) {
						tree(level, victim.position(), Upside.is(victim));
						if (boss.enraged()) {
							tree(level, around(victim.position(), 6, 10), Upside.is(victim));
						}
					}
				}
			}
			case TURN -> {
				if (age >= 6 && age < 6 + DUST) {
					dust(level, age - 6);
				}
				if (age == 6 + DUST) {
					turnOver(level, 260, false);
				}
			}
			case TWIST -> {
				if (age >= 6 && age < 6 + DUST) {
					dust(level, age - 6);
				}
				if (age == 6 + DUST || age == 94) {
					turnOver(level, 90, true);
				}
			}
			case OVERTHROW -> {
				int part = age % 64;
				if (age < 192) {
					if (part < DUST) {
						dust(level, part);
					}
					if (part == DUST) {
						turnOver(level, 120, false);
						// The edge closes, above and below.
						int size = 17 - age / 64 * 3;
						BossEffect.donut(boss, footing(home, false), size, 30, 40, heavy(), false);
						BossEffect.donut(boss, footing(home, true), size, 30, 40, heavy(), false);
					}
					if (part == 20) {
						victims(level).forEach(victim -> roots(level, victim.position(), 3, medium()));
					}
				}
			}
			default -> { }
		}
	}

	/** Out of the floor and out of the ceiling at the same place. */
	private void roots(ServerLevel level, Vec3 spot, float radius, float damage) {
		BossEffect.pillar(boss, footing(spot, false), radius, 30, 26, damage, false);
		BossEffect.pillar(boss, footing(spot, true).subtract(0, 3, 0), radius, 30, 26, damage, false);
	}

	private void tree(ServerLevel level, Vec3 spot, boolean above) {
		Vec3 goal = footing(spot, above);
		BossEffect.circle(boss, goal, 4, 34, medium() * 0.65F);
		Vec3 top = ground(inside(spot, HALL)).add(0, HIGH - 8, 0);
		Shows.tree(level, above ? goal.subtract(0, HIGH - 1, 0) : top, above ? goal.subtract(0, 8, 0) : goal, 34, 14);
		level.playSound(null, BlockPos.containing(goal), ModSounds.ROOT_STRIKE, boss.getSoundSource(), 1, 0.6F);
	}

	@Override
	protected void ended(ServerLevel level) {
		super.ended(level);
		level.getPlayers(this::near).forEach(Upside::end);
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case TREES -> age >= 50 && age <= 98 && (age - 50) % 16 == 0 ? 1.4F : 0;
			case TURN -> age == 6 + DUST ? 2 : 0;
			case OVERTHROW -> age < 192 && age % 64 == DUST ? 2 : 0;
			default -> 0;
		};
	}
}
