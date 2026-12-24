package io.github.crystalbound.guild.contract;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;

/**
 * A task of the guild. It is the same for everybody who shares it, only {@code have} is counted by each player.
 *
 * @param what the species, item, biome, element of the camp or boss, whatever the kind needs
 * @param extra the name of an Alpha or the condition of a fight
 * @param goal where to go, if that is known
 * @param hamlet the village it helps, or 0
 */
public record Contract(String id, Kind kind, int level, String what, String extra, int needed, int have, Optional<BlockPos> goal, long hamlet, boolean bounty) {
	public enum Kind {
		HUNT(6, 5, Rank.NOVICE), SUPPLY(8, 5, Rank.NOVICE), SURVEY(10, 8, Rank.NOVICE), ESCORT(14, 12, Rank.TRACKER), CULT(16, 14, Rank.TRACKER), ALPHA(20, 18, Rank.HUNTER), BOSS(30, 30, Rank.VETERAN);

		public final int emeralds;
		public final int renown;
		public final Rank from;

		Kind(int emeralds, int renown, Rank from) {
			this.emeralds = emeralds;
			this.renown = renown;
			this.from = from;
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final int HUNTED = 12;
	public static final int PARTS = 16;

	public static final Codec<Contract> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("id").forGetter(Contract::id),
			Codec.STRING.xmap(id -> Kind.valueOf(id.toUpperCase(Locale.ROOT)), Kind::id).fieldOf("kind").forGetter(Contract::kind), Codec.INT.fieldOf("level").forGetter(Contract::level),
			Codec.STRING.fieldOf("what").forGetter(Contract::what), Codec.STRING.optionalFieldOf("extra", "").forGetter(Contract::extra), Codec.INT.fieldOf("needed").forGetter(Contract::needed),
			Codec.INT.optionalFieldOf("have", 0).forGetter(Contract::have), BlockPos.CODEC.optionalFieldOf("goal").forGetter(Contract::goal), Codec.LONG.optionalFieldOf("hamlet", 0L).forGetter(Contract::hamlet),
			Codec.BOOL.optionalFieldOf("bounty", false).forGetter(Contract::bounty)).apply(i, Contract::new));

	public int renown() {
		return bounty ? kind.renown * 2 : kind.renown;
	}

	public boolean isDone() {
		return have >= needed;
	}

	public Contract with(int count) {
		return new Contract(id, kind, level, what, extra, needed, Math.min(needed, count), goal, hamlet, bounty);
	}

	public Contract at(BlockPos place) {
		return new Contract(id, kind, level, what, extra, needed, have, Optional.of(place), hamlet, bounty);
	}
}
