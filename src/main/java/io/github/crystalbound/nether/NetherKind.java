package io.github.crystalbound.nether;

import com.mojang.serialization.Codec;
import io.github.crystalbound.boss.BossKind;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The eight structures of the Nether: how large they are and who can be called there. */
public enum NetherKind implements StringRepresentable {
	/** Pipes, vats and levers in the Toxic Heap. */
	REFINERY(32, 26, 4, 22, BossKind.VATMOTHER),
	/** A concert hall of quartz in the Quartz Flats. */
	CONSERVATORY(32, 27, 4, 22, BossKind.ACHROMA),
	/** The house of a hunter and his piece of forest in the Withered Forest. */
	LODGE(32, 24, 4, 23, BossKind.MORTHANE),
	/** Forges above lava in the Volcanic Deltas. */
	CHAINWORKS(32, 25, 6, 22, BossKind.PYRRHEX),
	/** Built upside down in the Inverted Forest. */
	PALACE(30, 23, 4, 21, BossKind.NADIRRA),
	/** Buried wagons in the Ash Barrens. */
	CARAVAN(17, 11, 3, 0, null),
	/** Crosses the Infernal Dunes. */
	BRIDGE(34, 13, 24, 0, null),
	/** A quiet place in the Weeping Valley. */
	SHRINE(16, 14, 3, 0, null);

	public static final Codec<NetherKind> CODEC = StringRepresentable.fromEnum(NetherKind::values);

	/** From the middle to the last block of the plan, to every side. */
	public final int reach;
	/** Highest and lowest block of the plan. 0 is the floor. */
	public final int up;
	public final int down;
	/** The free floor around the middle on which a boss fights, 0 without one. */
	public final int hall;
	public final BossKind boss;

	NetherKind(int reach, int up, int down, int hall, BossKind boss) {
		this.reach = reach;
		this.up = up;
		this.down = down;
		this.hall = hall;
		this.boss = boss;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return id();
	}
}
