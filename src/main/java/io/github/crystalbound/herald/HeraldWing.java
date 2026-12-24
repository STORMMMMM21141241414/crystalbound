package io.github.crystalbound.herald;

import io.github.crystalbound.boss.Beast;
import io.github.crystalbound.boss.HeraldFight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Where one of his six wings can be hit. The wing itself belongs to his model, and both of a pair share their health, see {@link HeraldFight#wing}. */
public final class HeraldWing extends Monster {
	/** To the side, up and forward from his feet, for the upper, the middle and the lower pair. */
	private static final double[][] PLACES = {{2.7, 2.6, -0.3}, {3.4, 0.6, -0.4}, {2.3, -1.4, -0.2}};
	/** The lower ones when they are closed in front of him. */
	private static final double[] SHUT = {0.8, -0.3, 1.2};

	private Beast herald;
	private int pair;
	private int side;

	public HeraldWing(EntityType<? extends HeraldWing> type, Level level) {
		super(type, level);
		xpReward = 0;
		noPhysics = true;
		setNoGravity(true);
		setInvisible(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, HeraldFight.WING_HEALTH).add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	public static void grow(ServerLevel level, Beast herald) {
		for (int pair = 0; pair < PLACES.length; pair++) {
			for (int side = -1; side <= 1; side += 2) {
				HeraldWing wing = new HeraldWing(HeraldEnd.HERALD_WING, level);
				wing.herald = herald;
				wing.pair = pair;
				wing.side = side;
				wing.follow();
				level.addFreshEntity(wing);
			}
		}
	}

	public int pair() {
		return pair;
	}

	private void follow() {
		double[] place = pair == 2 && ((HeraldFight) herald.fight()).shut() ? SHUT : PLACES[pair];
		Vec3 forward = Vec3.directionFromRotation(0, herald.getYRot());
		Vec3 at = herald.position().add(forward.scale(place[2])).add(-forward.z * place[0] * side, place[1], forward.x * place[0] * side);
		setPos(at);
		setYRot(herald.getYRot());
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel) {
			if (herald == null || herald.isRemoved() || herald.isDeadOrDying() || ((HeraldFight) herald.fight()).broken(pair)) {
				discard();
			} else {
				follow();
			}
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return herald != null && !isRemoved() && ((HeraldFight) herald.fight()).wing(level, pair, source, damage);
	}

	@Override
	public void travel(Vec3 input) {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity other) {
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
