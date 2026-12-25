package io.github.crystalbound.boss;

import io.github.crystalbound.nether.NetherHelper;
import io.github.crystalbound.nether.Shows;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** What the five bosses of the Nether share. They fight in the halls of their structures, which are smaller than an arena and flat. */
abstract class NetherFight extends BeastFight {
	/** From the middle to where nobody bumps into a wall. */
	static final double HALL = 18;

	NetherFight(Beast boss) {
		super(boss);
	}

	@Override
	protected Vec3 inside(Vec3 spot, double radius) {
		return super.inside(spot, arena ? Math.min(radius, HALL) : radius);
	}

	@Override
	protected double steps(double radius) {
		return 0;
	}

	@Override
	protected abstract List<String> limbs();

	/** The middle of the hall as a block. */
	protected final BlockPos middle() {
		return BlockPos.containing(home);
	}

	protected final List<NetherHelper> helpers(EntityType<NetherHelper> type) {
		return boss.level().getEntities(type, boss.getBoundingBox().inflate(70), helper -> helper.isAlive() && helper.serves(boss));
	}

	/** Where a part of its body is right now. */
	protected final Vec3 part(String name, float x, float y, float z) {
		return boss.body().locate(name, x, y, z);
	}

	/** Ticks of the world until this tick of the animation, for a move that may be played faster. */
	protected final int until(int age, int then) {
		return Math.max(1, Math.round((then - age) / boss.pace()));
	}

	/** Marks one after the other on an arc in front of it. */
	protected final void arc(double distance, double half, int count, float radius, int delay, int step, float damage) {
		for (int i = 0; i < count; i++) {
			double angle = Math.toRadians(boss.getYRot() + (i / (count - 1.0) * 2 - 1) * half);
			Vec3 at = boss.position().add(-Math.sin(angle) * distance, 0, Math.cos(angle) * distance);
			BossEffect.circle(boss, ground(at), radius, delay + (step < 0 ? (count - 1 - i) * -step : i * step), damage);
		}
	}

	@Override
	protected void ended(ServerLevel level) {
		Shows.end(level);
	}
}
