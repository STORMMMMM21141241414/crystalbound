package io.github.crystalbound.place;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** The structures between the big places. The rarest come first: where two of them want the same ground, the first one gets it. */
public enum PlaceKind implements StringRepresentable {
	GIANTS_TABLE(Ground.FLAT, 21, 22, 2, 38, 11, 0xE8C27A),
	SMUGGLERS_DEN(Ground.HIDDEN, 11, 5, 15, 7, 7, 0x9C8CC8),
	STAR_OBSERVATORY(Ground.FLAT, 12, 12, 3, 20, 16, 0x9CC4FF),
	TOLL_BRIDGE(Ground.RIVER, 24, 0, 3, 14, 0, 0xD8A06C),
	OLD_BATTLEFIELD(Ground.FLAT, 18, 17, 2, 12, 7, 0xC87868),
	SUNKEN_CARAVAN(Ground.WATER, 13, 0, 3, 11, 0, 0x6CC4D0),
	WINDMILL_FARM(Ground.FLAT, 20, 19, 2, 25, 7, 0xF0D878),
	HUNTERS_REST(Ground.FLAT, 13, 12, 2, 9, 7, 0xA8D07C),
	FORGOTTEN_MINE(Ground.FLAT, 21, 6, 36, 11, 7, 0xB8A898),
	FALLEN_WATCHTOWER(Ground.FLAT, 10, 9, 4, 28, 9, 0xC8C8D8);

	/** Where a place looks for its spot. */
	public enum Ground {
		FLAT, RIVER, WATER,
		/** Near a village or at the beach. */
		HIDDEN
	}

	public static final Codec<PlaceKind> CODEC = StringRepresentable.fromEnum(PlaceKind::values);

	public final Ground ground;
	/** From the middle to the edge of everything that is built. */
	public final int reach;
	/** Radius of the leveled ground, less than {@link #reach} if a part lies below it. */
	public final int pad;
	/** Blocks below the ground. */
	public final int depth;
	public final int height;
	/** The highest step in the ground that is still leveled. */
	final int steepest;
	public final int color;

	PlaceKind(Ground ground, int reach, int pad, int depth, int height, int steepest, int color) {
		this.ground = ground;
		this.reach = reach;
		this.pad = pad;
		this.depth = depth;
		this.height = height;
		this.steepest = steepest;
		this.color = color;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	@Override
	public String getSerializedName() {
		return id();
	}
}
