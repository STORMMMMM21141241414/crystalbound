package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.nether.Halls;
import io.github.crystalbound.nether.NetherCreatures;
import io.github.crystalbound.nether.NetherHelper;
import io.github.crystalbound.nether.Shows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Slime out of a broken vat. At every quarter of her health she falls apart into small ones, and only the one with the skull inside is her.
 * Whoever pulls a drain lever washes the small ones close to it away. The rest runs back into her through everybody, and heals her.
 */
public final class VatmotherFight extends NetherFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Rises and falls onto the ground in front of her. */
		SLAM(66),
		/** An arm of slime goes around. */
		LASH(64),
		/** Throws slime that stays on the floor. */
		SPEW(80),
		/** Breathes in, eats what players have built, and spits it back. */
		SWALLOW(116),
		/** One half of the hall fills up. */
		FLOOD(96),
		/** Falls apart, hides between her parts, and calls them back. */
		SPLIT(300),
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
			return this == SLAM || this == LASH;
		}
	}

	private static final List<Attack> ATTACKS = List.of(close(Move.SLAM, 5, 12), close(Move.LASH, 5, 11), from(Move.SPEW, 4, 0), everywhere(Move.SWALLOW, 3), everywhere(Move.FLOOD, 3));
	private static final List<String> LIMBS = List.of("base", "belly", "dome", "skull", "arm_r", "arm_r_fore", "arm_l", "arm_l_fore");
	private static final int PARTS = 7;
	/** Between these ticks of {@link Move#SPLIT} she is as small as her parts. */
	private static final int APART = 34;
	private static final int CALL = 226;
	private static final int WHOLE = 262;
	private static final int DRAIN_REST = 160;

	/** How often she has fallen apart. */
	private int splits;
	private final Set<BlockPos> built = new HashSet<>();
	private final List<BlockState> eaten = new ArrayList<>();
	private double course;
	/** How many parts were still there when she called them. */
	private int back;

	/** The half of the hall that is under slime, as a direction, and until when. */
	private Vec3 flooded;
	private int floodStart;
	private int floodEnd;

	VatmotherFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected BossMove big() {
		return Move.SPLIT;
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
		return 6;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.17 : 0.13;
	}

	@Override
	protected double stride() {
		return 0;
	}

	@Override
	protected List<Attack> attacks() {
		// Half and a quarter are the big attack anyway. The first time is at three quarters.
		return splits == 0 && boss.getHealth() <= boss.getMaxHealth() * 0.75 ? List.of(everywhere(Move.SPLIT, 1)) : ATTACKS;
	}

	public boolean apart() {
		int age = (int) boss.moveTime(0);
		return boss.move() == Move.SPLIT && age >= APART && age < WHOLE;
	}

	/** The skull is close to the outside only while she is small. */
	@Override
	protected double damageFactor(DamageSource source) {
		return apart() ? 1.6 : 1;
	}

	@Override
	protected void afterHit(LivingEntity victim) {
		victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
	}

	// ---- in every tick ----
	@Override
	protected void always(ServerLevel level) {
		if (boss.tickCount == 2) {
			forEachPlace(pos -> {
				if (!level.getBlockState(pos).isAir()) {
					built.add(pos.immutable());
				}
			});
		}
		if (flooded != null) {
			flood(level);
		}
		if (boss.tickCount % 4 == 0) {
			drains(level);
		}
	}

	private void forEachPlace(java.util.function.Consumer<BlockPos> what) {
		int reach = (int) HALL + 2;
		BlockPos middle = middle();
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, 0, -reach), middle.offset(reach, 7, reach))) {
			what.accept(pos);
		}
	}

	private void flood(ServerLevel level) {
		if (boss.tickCount > floodEnd) {
			flooded = null;
			return;
		}
		if (boss.tickCount < floodStart) {
			return;
		}
		for (LivingEntity victim : victims(level)) {
			if (victim.getY() < home.y + 0.6 && inFlood(victim.position())) {
				victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 2));
				if (boss.tickCount % 20 == 0) {
					boss.strike(level, victim, light() * 0.6F, 0);
				}
			}
		}
	}

	private boolean inFlood(Vec3 at) {
		return at.subtract(home).dot(flooded) > 0 && flat(at.subtract(home)) < 24;
	}

	/** Every lever that is down opens the drain before it. It closes again on its own. */
	private void drains(ServerLevel level) {
		for (BlockPos lever : Halls.blocks(level, middle(), 24, state -> state.is(Blocks.LEVER) && state.getValue(BlockStateProperties.POWERED))) {
			if (level.getGameTime() - opened.getOrDefault(lever, -9999L) < DRAIN_REST) {
				if (level.getGameTime() - opened.get(lever) > DRAIN_REST - 8) {
					level.setBlockAndUpdate(lever, level.getBlockState(lever).setValue(BlockStateProperties.POWERED, false));
				}
				continue;
			}
			opened.put(lever, level.getGameTime());
			drain(level, lever);
		}
	}

	private final java.util.Map<BlockPos, Long> opened = new java.util.HashMap<>();

	private void drain(ServerLevel level, BlockPos lever) {
		Vec3 at = ground(Vec3.atCenterOf(lever).add(home.subtract(Vec3.atCenterOf(lever)).multiply(1, 0, 1).normalize().scale(2)));
		level.playSound(null, lever, ModSounds.DRAIN, boss.getSoundSource(), 2, 1);
		level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.3, at.z, 200, 3, 0.2, 3, 0.4);
		level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.3, at.z, 30, 2.5, 0.2, 2.5, 0.05);
		for (NetherHelper slime : helpers(NetherCreatures.VAT_SLIME)) {
			if (flat(slime.position().subtract(at)) < 15) {
				level.sendParticles(ParticleTypes.ITEM_SLIME, slime.getX(), slime.getY() + 0.5, slime.getZ(), 30, 0.4, 0.4, 0.4, 0.1);
				slime.discard();
			}
		}
		if (flooded != null && inFlood(at)) {
			flooded = null;
			Shows.end(level);
		}
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case SLAM -> {
				if (age < 12) {
					face(9);
				}
				if (age == 12) {
					BossEffect.circle(boss, ground(ahead(5.5, 0)), 6, 20, medium());
					BossEffect.wave(boss, waveGround(ahead(5.5, 0)), 0.5F, 20, 20, light());
				}
			}
			case LASH -> {
				if (age < 8) {
					face(9);
				}
				if (age == 10) {
					arc(7.4, 80, 7, 3.6F, 18, 2, medium());
				}
				if (age == 26) {
					boss.sound(ModSounds.SWIPE, 0.5F);
				}
			}
			case SPEW -> {
				face(4);
				if (age >= 22 && age <= 46 && age % 8 == 6) {
					boss.sound(ModSounds.VAT_STRIKE, 1.4F);
					for (LivingEntity victim : victims(level)) {
						lob(ahead(1, 0), victim.position(), 2.8F, 26, 120, light());
						lob(ahead(1, 0), around(victim.position(), 5, 9), 2.8F, 28, 120, light());
					}
				}
			}
			case SWALLOW -> swallow(level, age);
			case FLOOD -> {
				face(3);
				if (age == 14) {
					// Always the half in which most of them are.
					Vec3 way = spot().subtract(home).multiply(1, 0, 1);
					boolean alongX = Math.abs(way.x) > Math.abs(way.z);
					Vec3 side = alongX ? new Vec3(way.x < 0 ? -1 : 1, 0, 0) : new Vec3(0, 0, way.z < 0 ? -1 : 1);
					Vec3 start = home.add(side.scale(10)).add(alongX ? new Vec3(0, 0, -21) : new Vec3(-21, 0, 0));
					BossEffect.line(boss, ground(start), alongX ? 0 : -90, 42, 20, 44, light());
					flooded = side;
					floodStart = boss.tickCount + 44;
					floodEnd = floodStart + 170;
				}
				if (age == 46 && flooded != null) {
					Vec3 corner = home.add(flooded.x < 0 || flooded.z != 0 ? -20 : 0, 0.02, flooded.z < 0 || flooded.x != 0 ? -20 : 0);
					Shows.flood(level, corner, flooded.x != 0 ? 20 : 40, flooded.x != 0 ? 40 : 20, 158);
					boss.sound(ModSounds.VAT_STRIKE, 0.5F);
				}
			}
			case SPLIT -> split(level, age);
			default -> { }
		}
	}

	private void swallow(ServerLevel level, int age) {
		face(4);
		Vec3 mouth = boss.position().add(0, 4, 0);
		if (age > 16 && age < 60) {
			for (LivingEntity victim : victims(level)) {
				Vec3 way = boss.position().subtract(victim.position()).multiply(1, 0, 1);
				if (way.length() > 4) {
					Vec3 pull = way.normalize().scale(0.075);
					victim.push(pull.x, 0, pull.z);
					victim.hurtMarked = true;
				}
			}
			if (age % 4 == 0) {
				level.sendParticles(ParticleTypes.POOF, mouth.x, mouth.y, mouth.z, 12, 6, 2, 6, 0.01);
			}
		}
		if (age == 40) {
			eaten.clear();
			forEachPlace(pos -> {
				BlockState state = level.getBlockState(pos);
				if (eaten.size() < 40 && !state.isAir() && state.getFluidState().isEmpty() && !built.contains(pos) && state.getDestroySpeed(level, pos) >= 0) {
					eaten.add(state);
					level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.1);
					level.removeBlock(pos.immutable(), false);
				}
			});
			boss.sound(ModSounds.VAT_WARNING, 0.6F);
		}
		if (age == 58) {
			BossEffect.circle(boss, ground(boss.position()), 7, 14, medium());
		}
		// What she has eaten makes the hail thicker.
		if (age >= 74 && age <= 98 && age % 6 == 2) {
			boss.sound(ModSounds.VAT_STRIKE, 1.1F);
			int more = Math.min(6, eaten.size() / 4 + 1);
			for (LivingEntity victim : victims(level)) {
				lob(ahead(2, 0), victim.position(), 2.4F, 24, 0, light() * 1.25F);
				for (int i = 0; i < more; i++) {
					lob(ahead(2, random().nextInt(5) - 2), around(victim.position(), 3, 11), 2.2F, 26, 0, light());
				}
			}
			for (int i = 0; i < 4 && !eaten.isEmpty(); i++) {
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, eaten.removeLast()), mouth.x, mouth.y + 2, mouth.z, 30, 1, 1, 1, 0.4);
			}
		}
	}

	private void split(ServerLevel level, int age) {
		if (age == 0) {
			splits++;
			course = Math.toRadians(random().nextInt(360));
		}
		if (age == 20) {
			boss.sound(ModSounds.VAT_WARNING, 0.7F);
		}
		if (age == APART) {
			boss.sound(ModSounds.VAT_STRIKE, 0.6F);
			shove(level, 7, 1.3);
			for (int i = 0; i < PARTS; i++) {
				double angle = i * Math.PI * 2 / PARTS;
				NetherHelper.of(NetherCreatures.VAT_SLIME, boss, ground(inside(boss.position().add(Math.cos(angle) * 4, 0, Math.sin(angle) * 4), HALL))).push(Math.cos(angle) * 0.6, 0.4, Math.sin(angle) * 0.6);
			}
		}
		if (age >= APART && age < CALL) {
			// She runs in a large bow between them and away from whoever is close.
			if (age % 40 == 0) {
				course += (random().nextDouble() - 0.5) * 2;
			}
			Vec3 way = new Vec3(Math.cos(course), 0, Math.sin(course));
			Vec3 next = boss.position().add(way.scale(0.24));
			if (flat(next.subtract(home)) > HALL - 3) {
				course = Math.atan2(home.z - next.z, home.x - next.x) + (random().nextDouble() - 0.5);
			} else {
				boss.setPos(next.x, boss.getY(), next.z);
				turn(yaw(way), 12);
			}
			if (age % 14 == 0) {
				level.playSound(null, boss.blockPosition(), net.minecraft.sounds.SoundEvents.SLIME_SQUISH, boss.getSoundSource(), 1, 0.7F);
			}
		}
		if (age == CALL) {
			boss.sound(ModSounds.VAT_WARNING, 0.5F);
			back = helpers(NetherCreatures.VAT_SLIME).size();
			helpers(NetherCreatures.VAT_SLIME).forEach(slime -> slime.gather(boss.position(), medium()));
		}
		if (age == WHOLE) {
			helpers(NetherCreatures.VAT_SLIME).forEach(NetherHelper::discard);
			boss.heal(boss.getMaxHealth() * 0.01F * back);
			BossEffect.circle(boss, ground(boss.position()), 6.5F, 18, heavy());
			BossEffect.wave(boss, waveGround(boss.position()), 0.5F, 22, 18, medium());
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case SLAM -> age == 32 ? 1.8F : 0;
			case SPLIT -> age == APART ? 1.6F : age == WHOLE + 18 ? 2.4F : 0;
			case FLOOD -> age > 40 && age < 70 && age % 5 == 0 ? 0.5F : 0;
			default -> 0;
		};
	}
}
