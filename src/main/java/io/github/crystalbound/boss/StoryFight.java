package io.github.crystalbound.boss;

import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.StoryBoss;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * What the twelve bosses of the story share. They are far taller than all others, so they have hitboxes on their limbs, turn slowly and
 * stand in the dark for a while before they awaken. Their arenas lie in {@link Cosmos} and have no altar in the middle.
 */
public abstract class StoryFight extends BeastFight {
	/** So long the boss only stands there, dark and still. */
	public static final int STILL = 60;

	protected StoryFight(Beast boss) {
		super(boss);
	}

	@Override
	protected int rise() {
		return STILL + RISE;
	}

	/** All its attackers can reach. Without names of parts, nobody could hit it at all. */
	@Override
	protected abstract List<String> limbs();

	/** The arenas of the story are flat. */
	@Override
	protected double steps(double radius) {
		return 0;
	}

	/** Whether this is the fight in its own arena, with everything that belongs to it. */
	protected final boolean staged() {
		return arena && Cosmos.is(boss.level()) && Cosmos.arena(home.x) == StoryBoss.of(boss.bossKind());
	}

	/** Where a part of its body is right now. */
	protected final Vec3 part(String name, float x, float y, float z) {
		return boss.body().locate(name, x, y, z);
	}

	/** Marks one after the other on an arc in front of it. {@code step}: ticks between two of them, negative from its left to its right. */
	protected final void arc(ServerLevel level, double distance, double half, int count, float radius, int delay, int step, float damage) {
		for (int i = 0; i < count; i++) {
			double angle = Math.toRadians(boss.getYRot() + (i / (count - 1.0) * 2 - 1) * half);
			Vec3 at = boss.position().add(-Math.sin(angle) * distance, 0, Math.cos(angle) * distance);
			BossEffect.circle(boss, ground(at), radius, delay + (step < 0 ? (count - 1 - i) * -step : i * step), damage);
		}
	}
}
