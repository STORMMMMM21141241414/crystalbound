package io.github.crystalbound.skill;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** Abilities that go on for a while. They are not saved. */
public final class Zones {
	private static final class Zone {
		final IntPredicate tick;
		int age;

		Zone(IntPredicate tick) {
			this.tick = tick;
		}
	}

	private static final List<Zone> ZONES = new ArrayList<>();

	private Zones() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			// New ones may be added on the way.
			for (Zone zone : List.copyOf(ZONES)) {
				if (!zone.tick.test(zone.age++)) {
					ZONES.remove(zone);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ZONES.clear());
	}

	/** Called every tick with the age from 0 on, until it returns false. */
	public static void add(IntPredicate tick) {
		double strength = Abilities.strength;
		ZONES.add(new Zone(strength == 1 ? tick : age -> {
			Abilities.strength = strength;
			try {
				return tick.test(age);
			} finally {
				Abilities.strength = 1;
			}
		}));
	}

	public static void later(int ticks, Runnable action) {
		add(age -> {
			if (age < ticks) {
				return true;
			}
			action.run();
			return false;
		});
	}
}
