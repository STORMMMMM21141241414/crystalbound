package io.github.crystalbound.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleSupplier;

/** How often a player has won against bosses without a Crown Fragment, and against each of them without its relic. */
public record BossLuck(int noCrown, Map<String, Integer> noRelic) {
	public static final BossLuck NONE = new BossLuck(0, Map.of());
	public static final Codec<BossLuck> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("no_crown").forGetter(BossLuck::noCrown),
			Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("no_relic").forGetter(BossLuck::noRelic)).apply(i, BossLuck::new));
	private static final double CROWN = 0.4;
	private static final double RELIC = 0.15;
	/** So many times without luck, then it is certain. */
	private static final int CROWN_WAIT = 3;
	private static final int RELIC_WAIT = 7;

	boolean crown(DoubleSupplier random) {
		return noCrown >= CROWN_WAIT || random.getAsDouble() < CROWN;
	}

	boolean relic(String boss, DoubleSupplier random) {
		return noRelic.getOrDefault(boss, 0) >= RELIC_WAIT || random.getAsDouble() < RELIC;
	}

	BossLuck afterCrown(boolean lucky) {
		return new BossLuck(lucky ? 0 : noCrown + 1, noRelic);
	}

	BossLuck afterRelic(String boss, boolean lucky) {
		Map<String, Integer> next = new HashMap<>(noRelic);
		next.merge(boss, 1, Integer::sum);
		if (lucky) {
			next.remove(boss);
		}
		return new BossLuck(noCrown, Map.copyOf(next));
	}
}
