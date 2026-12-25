package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Calligrave, cut out of a sheet. Glides at players along a marked line again and again, until one hit tears it. */
public final class PaperCopy extends Monster {
	/** Ticks from one line to the next. */
	private static final int EVERY = 70;
	private static final int WARNING = 26;
	/** So long it glides. The line strikes in the middle of it. */
	private static final int GLIDE = 6;
	private static final int LIFE = 420;
	private static final float WIDTH = 2.4F;

	private Boss king;
	private int first;
	private BossEffect line;
	private Vec3 from = Vec3.ZERO;
	private Vec3 to = Vec3.ZERO;

	public PaperCopy(EntityType<? extends PaperCopy> type, Level level) {
		super(type, level);
		xpReward = 0;
		setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, 1).add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	/** @param first ticks until it marks its first line */
	void belongTo(Boss king, int first) {
		this.king = king;
		this.first = first;
	}

	boolean isCopyOf(Boss boss) {
		return king == boss;
	}

	/** Moves only along its lines. */
	@Override
	protected void registerGoals() {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level) || isRemoved()) {
			return;
		}
		if (king == null || king.isRemoved() || king.isDeadOrDying() || king.move().helpless() || tickCount > LIFE) {
			tear(level);
			return;
		}
		int age = tickCount - first;
		if (age < 0) {
			look();
			return;
		}
		int step = age % EVERY;
		if (step == 0) {
			look();
			aim();
		} else if (line != null && step > WARNING - GLIDE / 2 && step <= WARNING + GLIDE / 2) {
			Vec3 at = from.lerp(to, (step - WARNING + GLIDE / 2) / (double) GLIDE);
			setPos(at.x, getY(), at.z);
		} else if (step > WARNING + 10) {
			look();
		}
	}

	private void look() {
		LivingEntity victim = king.fight().target;
		if (victim != null) {
			turn(BossFight.yaw(victim.position().subtract(position())));
		}
	}

	private void turn(float yaw) {
		setYRot(yaw);
		setYBodyRot(yaw);
		setYHeadRot(yaw);
	}

	private void aim() {
		LivingEntity victim = king.fight().target;
		if (victim == null) {
			line = null;
			return;
		}
		CalligraveFight fight = (CalligraveFight) king.fight();
		from = position();
		to = fight.beyond(from, victim.position());
		Vec3 way = to.subtract(from);
		turn(BossFight.yaw(way));
		line = BossEffect.line(king, from, BossFight.yaw(way), (float) BossFight.flat(way) + 1, WIDTH, WARNING, fight.copyDamage());
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() == king || source.getEntity() == null) {
			return false;
		}
		tear(level);
		return true;
	}

	/** What it has announced does not come any more. */
	private void tear(ServerLevel level) {
		if (line != null && line.tickCount < line.delay()) {
			line.discard();
		}
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WHITE_WOOL.defaultBlockState()), getX(), getY() + 1.8, getZ(), 50, 0.6, 1, 0.6, 0.1);
		level.sendParticles(ParticleTypes.POOF, getX(), getY() + 1.8, getZ(), 12, 0.5, 0.9, 0.5, 0.03);
		level.playSound(null, blockPosition(), ModSounds.PAPER_STRIKE, getSoundSource(), 1.6F, 1.5F);
		discard();
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
