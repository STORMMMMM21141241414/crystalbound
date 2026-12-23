package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** The root of one of the strands that hold the Herald inside himself. Three blows cut it. */
public final class FleshStrand extends Monster {
	private static final int BLOWS = 3;
	/** Ticks between two blows that count. */
	private static final int PAUSE = 6;

	private Boss herald;
	private int index;
	private int blows;
	private int lastBlow;

	public FleshStrand(EntityType<? extends FleshStrand> type, Level level) {
		super(type, level);
		xpReward = 0;
		setNoGravity(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, BLOWS).add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	void belongTo(Boss herald, int index) {
		this.herald = herald;
		this.index = index;
	}

	int index() {
		return index;
	}

	boolean holds(Boss boss) {
		return herald == boss;
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity other) {
	}

	@Override
	public void tick() {
		super.tick();
		setYBodyRot(getYRot());
		setYHeadRot(getYRot());
		if (level() instanceof ServerLevel && (herald == null || herald.isRemoved() || herald.isDeadOrDying())) {
			discard();
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (!(source.getEntity() instanceof Player) || isRemoved() || herald == null || tickCount - lastBlow < PAUSE) {
			return false;
		}
		lastBlow = tickCount;
		blows++;
		hurtTime = 10;
		level.broadcastEntityEvent(this, (byte) 2);
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.NETHER_WART_BLOCK.defaultBlockState()), getX(), getY() + 1.4, getZ(), 40, 0.5, 0.7, 0.5, 0.1);
		level.playSound(null, blockPosition(), ModSounds.STRAND_CUT, getSoundSource(), 1.4F, 0.9F + blows * 0.15F);
		if (blows >= BLOWS) {
			((HeraldFight) herald.fight()).cut(level, this);
			discard();
		}
		return true;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
