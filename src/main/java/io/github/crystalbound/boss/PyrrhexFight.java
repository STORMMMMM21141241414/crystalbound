package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.nether.Halls;
import io.github.crystalbound.nether.NetherPlaces;
import io.github.crystalbound.nether.Shows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A smith in four chains. He forges one weapon after the other on the two anvils of his hall. While it glows there, anybody can strike it, and it
 * breaks. A chain breaks with it: he gets faster, but his chest with the furnace stands open.
 */
public final class PyrrhexFight extends NetherFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Jumps to an anvil, strikes three times, and leaves the weapon there to cool. */
		FORGE(156),
		/** The hammer from above. */
		HAMMER(74),
		/** The whip goes around far out, and then straight ahead. */
		WHIP(84),
		/** Three glowing arrows, and three more. */
		BOW(92),
		/** Tears a piece out of the floor, melts it and throws it. */
		TEAR(96),
		/** The furnace in his chest breathes out. */
		BREATH(104),
		/** Everything in the middle of the hall. */
		CASTING(190),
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
			return this == HAMMER;
		}

		/** Because of the jump. */
		@Override
		public boolean airborne() {
			return this == FORGE || this == CASTING;
		}
	}

	/** Bits of {@link Boss#form()}: what he holds. Above them is the number of broken chains. */
	public static final int HAMMER = 1;
	public static final int WHIP = 2;
	public static final int BOW = 4;
	public static final int CHAINS = 3;

	private static final List<String> LIMBS = List.of("leg_r", "leg_r_shin", "leg_l", "leg_l_shin", "waist", "chest", "furnace", "head", "arm_r", "arm_r_fore", "arm_l", "arm_l_fore");
	/** Between these ticks of {@link Move#FORGE} the weapon lies on the anvil. */
	private static final int LAID = 78;
	private static final int COOL = 138;

	private int forged;
	/** What will be ready when it has cooled. */
	private int next;
	private int sinceForge;
	private BlockPos anvil;

	PyrrhexFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	public int weapons() {
		return boss.form() & 7;
	}

	public int broken() {
		return boss.form() >> CHAINS;
	}

	@Override
	protected List<Attack> attacks() {
		boolean all = boss.enraged() && weapons() != 7;
		if (weapons() == 0 || all && sinceForge > 1 || sinceForge > 4) {
			return List.of(everywhere(Move.FORGE, 1));
		}
		List<Attack> attacks = new ArrayList<>(List.of(everywhere(Move.TEAR, 2), from(Move.BREATH, 2, 0)));
		if ((weapons() & HAMMER) != 0) {
			attacks.add(close(Move.HAMMER, 7, 13));
		}
		if ((weapons() & WHIP) != 0) {
			attacks.add(close(Move.WHIP, 6, 18));
		}
		if ((weapons() & BOW) != 0) {
			attacks.add(from(Move.BOW, 6, 5));
		}
		return attacks;
	}

	@Override
	protected void prepare() {
		super.prepare();
		sinceForge++;
	}

	@Override
	protected BossMove big() {
		return Move.CASTING;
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
		return 11;
	}

	@Override
	protected double walkSpeed() {
		return 0.12 + 0.035 * broken();
	}

	@Override
	protected double stride() {
		return 4.6;
	}

	@Override
	protected boolean quick(BossMove move) {
		return broken() >= 2 && move.ordinal() > BossMove.DEATH && !move.helpless() && move != Move.FORGE && move != Move.CASTING;
	}

	/** Every chain that is gone opens his chest a little more. */
	@Override
	protected double damageFactor(DamageSource source) {
		return 0.75 + 0.2 * broken();
	}

	@Override
	protected void afterHit(LivingEntity victim) {
		victim.igniteForSeconds(2);
	}

	// ---- the anvil ----
	private BlockPos nearestAnvil(ServerLevel level) {
		return Halls.blocks(level, middle(), 24, state -> state.is(NetherPlaces.GREAT_ANVIL)).stream()
				.min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(boss.position()))).orElse(BlockPos.containing(ahead(7, 0)));
	}

	/** Whether a glowing weapon can be broken right now. */
	public boolean glowing() {
		return boss.move() == Move.FORGE && boss.moveTime(0) >= LAID && boss.moveTime(0) < COOL;
	}

	/** Somebody has struck an anvil. */
	public void anvil(ServerLevel level, BlockPos pos, Player player) {
		if (!glowing() || anvil == null || !pos.equals(anvil)) {
			level.playSound(null, pos, SoundEvents.ANVIL_LAND, boss.getSoundSource(), 0.6F, 1.2F);
			return;
		}
		Shows.end(level);
		int chains = Math.min(4, broken() + 1);
		boss.setForm(chains << CHAINS);
		sinceForge = 0;
		level.playSound(null, pos, SoundEvents.ANVIL_DESTROY, boss.getSoundSource(), 2, 0.7F);
		level.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 40, 0.6, 0.3, 0.6, 0);
		boss.sound(ModSounds.CHAIN_BREAK, 0.9F);
		level.sendParticles(ParticleTypes.CRIT, true, true, boss.getX(), boss.getY() + 8, boss.getZ(), 120, 2, 2, 2, 0.5);
		start(Move.DAZED);
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case FORGE -> forge(level, age);
			case HAMMER -> {
				if (age < 14) {
					face(8);
				}
				if (age == 14) {
					BossEffect.circle(boss, ground(ahead(7.5, 0)), 5.2F, until(age, 36), medium());
					BossEffect.wave(boss, waveGround(ahead(7.5, 0)), 0.55F, 24, until(age, 36), light());
				}
			}
			case WHIP -> {
				if (age < 14 || age > 40 && age < 46) {
					face(8);
				}
				if (age == 14) {
					arc(13, 80, 9, 3.4F, until(age, 32), 1, medium());
					arc(7, 80, 5, 3.4F, until(age, 32), 2, medium());
				}
				if (age == 46) {
					BossEffect.line(boss, ground(boss.position()), boss.getYRot(), 24, 3, until(age, 62), medium());
				}
				if (age == 30 || age == 60) {
					boss.sound(ModSounds.WHIP, 1);
				}
			}
			case BOW -> {
				face(4);
				if (age == 14 || age == 48) {
					lanes(boss.position().add(0, 6, 0), boss.enraged() ? 5 : 3, 13, 18);
				}
				if (age == 32 || age == 66) {
					boss.sound(ModSounds.FORGE_STRIKE, 1.5F);
					shoot(1.5F, medium());
				}
			}
			case TEAR -> {
				face(4);
				if (age == 26) {
					wreckage(level).crater(ground(ahead(5, 0)), 3.4, 2, 40);
					boss.sound(ModSounds.COLLAPSE, 1.3F);
				}
				if (age == 52) {
					for (LivingEntity victim : victims(level)) {
						lob(ahead(2, 0), victim.position(), 4.4F, 30, 90, medium());
						for (int i = 0; i < 3; i++) {
							lob(ahead(2, 0), around(victim.position(), 6, 11), 2.4F, 32, 60, light());
						}
					}
				}
			}
			case BREATH -> {
				if (age < 16) {
					face(7);
				}
				if (age == 10) {
					BossEffect.jet(boss, ground(boss.position()), boss.getYRot(), 18, 50, light() * 0.8F);
				}
				if (age == 28) {
					boss.sound(ModSounds.BREATH, 0.7F);
				}
			}
			case CASTING -> casting(level, age);
			default -> { }
		}
	}

	private void forge(ServerLevel level, int age) {
		if (age == 0) {
			anvil = nearestAnvil(level);
			Vec3 at = Vec3.atBottomCenterOf(anvil);
			from = boss.position();
			// Between the anvil and the wall there is no room, so he stands on the side of the middle.
			Vec3 in = home.subtract(at).multiply(1, 0, 1);
			to = ground(at.add((in.lengthSqr() < 1 ? new Vec3(0, 0, 1) : in.normalize()).scale(5.6)));
			next = boss.enraged() ? 7 : 1 << forged % 3;
			forged++;
			sinceForge = 0;
			boss.setForm(broken() << CHAINS | HAMMER);
		}
		if (age < 36) {
			jumping(age, 14, 34, 5);
		}
		Vec3 iron = Vec3.atBottomCenterOf(anvil).add(0, 1, 0);
		if (age >= 20 && age < COOL) {
			turn(yawTo(iron), 14);
		}
		if (age == 34) {
			BossEffect.circle(boss, ground(boss.position()), 4.5F, 1, medium());
		}
		if (age == 46 || age == 60 || age == 74) {
			boss.sound(ModSounds.ANVIL, 0.8F + (age - 46) / 100F);
			level.sendParticles(ParticleTypes.LAVA, iron.x, iron.y, iron.z, 24, 0.5, 0.2, 0.5, 0);
			for (LivingEntity victim : victims(level)) {
				// Sparks for everybody, wherever they are.
				spark(iron, victim.position());
				spark(iron, around(victim.position(), 3, 6));
			}
		}
		if (age == LAID) {
			boss.setForm(broken() << CHAINS);
			Shows.metal(level, iron, COOL - LAID);
		}
		if (age > LAID && age < COOL && age % 4 == 0) {
			level.sendParticles(ParticleTypes.FLAME, iron.x, iron.y + 0.3, iron.z, 6, 0.3, 0.1, 0.9, 0.02);
			level.sendParticles(ParticleTypes.END_ROD, true, true, iron.x, iron.y + 2.5, iron.z, 2, 0.05, 1.2, 0.05, 0);
		}
		if (age == COOL) {
			level.playSound(null, anvil, SoundEvents.FIRE_EXTINGUISH, boss.getSoundSource(), 2, 0.7F);
			boss.setForm(broken() << CHAINS | next);
		}
	}

	private void spark(Vec3 iron, Vec3 goal) {
		BossEffect.spit(boss, iron, ground(inside(goal, HALL)), 2.2F, 26, 30, light());
	}

	private void casting(ServerLevel level, int age) {
		if (age == 0) {
			from = boss.position();
			to = home;
		}
		if (age < 34) {
			jumping(age, 14, 32, 6);
		}
		if (age == 32) {
			BossEffect.blow(boss, ground(home), 7, 1, medium());
		}
		// Molten metal in four arms that turn a little with each beat.
		if (age >= 44 && age <= 124 && (age - 44) % 20 == 0) {
			boss.sound(ModSounds.ANVIL, 0.6F);
			for (int arm = 0; arm < 4; arm++) {
				BossEffect.line(boss, ground(home), arm * 90 + (age - 44) * 1.3F, 21, 4.2F, 24, heavy() * 0.65F);
			}
			// With every beat they would be more than one can take together with the arms.
			if ((age - 44) % 40 == 0) {
				for (LivingEntity victim : victims(level)) {
					spark(home.add(0, 6, 0), victim.position());
				}
			}
		}
		if (age == 130) {
			BossEffect.donut(boss, ground(home), 9, 26, 34, heavy(), false);
			boss.sound(ModSounds.PYRRHEX_ROAR, 0.7F);
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case HAMMER -> age == 36 ? 2 : 0;
			case FORGE -> age == 34 ? 1.6F : age == 46 || age == 60 || age == 74 ? 1.2F : 0;
			case TEAR -> age == 26 ? 1.6F : 0;
			case CASTING -> age == 32 || age == 164 ? 2.4F : 0;
			default -> 0;
		};
	}
}
