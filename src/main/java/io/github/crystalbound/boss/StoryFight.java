package io.github.crystalbound.boss;

import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.StoryBoss;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * What the twelve bosses of the story share. They are far taller than all others, so they have hitboxes on their limbs, turn slowly and
 * stand in the dark for a while before they awaken. Their arenas lie below their temples, see {@link Cosmos}, and have no altar in the middle.
 */
public abstract class StoryFight extends BeastFight {
	/** So long the boss only stands there, dark and still. */
	public static final int STILL = 60;

	/** Ticks after which an attack is due again. */
	private static final int RARE = 700;

	/** When each move was played the last time. */
	private final Map<BossMove, Integer> used = new HashMap<>();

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

	/** What it has not done yet or not for a while becomes much more likely, so that a fight shows everything. Call it from {@link #attacks}. */
	protected final List<AttackChoice.Attack> varied(List<AttackChoice.Attack> attacks) {
		used.put(boss.previousMove(), boss.tickCount);
		return attacks.stream().map(attack -> new AttackChoice.Attack(attack.move(), attack.weight() * due(attack.move()), attack.min(), attack.max(), attack.close())).toList();
	}

	private int due(BossMove move) {
		Integer last = used.get(move);
		return last == null ? 12 : boss.tickCount - last < RARE ? 1 : 4;
	}

	/** The element that beats its own hurts it more. */
	@Override
	public double elementFactor(io.github.crystalbound.core.Element element, double strong) {
		StoryBoss story = StoryBoss.of(boss.bossKind());
		return story != null && element.beats(story.element) ? strong : 1;
	}

	/** The arenas of the story are flat. */
	@Override
	protected double steps(double radius) {
		return 0;
	}

	/** Whether this is the fight in its own arena, with everything that belongs to it. */
	protected final boolean staged() {
		return arena && Cosmos.at(boss.level(), home) instanceof ArenaSite site && site.boss() == StoryBoss.of(boss.bossKind());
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
