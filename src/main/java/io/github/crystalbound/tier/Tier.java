package io.github.crystalbound.tier;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** How good a piece of gear is. Which one something is made in is decided by tools/tiers.py. */
public enum Tier {
	COMMON(0xFFFFFF, 0, 1),
	RARE(0x5CA8FF, 0.1, 17),
	EPIC(0xC46CFF, 0.2, 31),
	LEGENDARY(0xFFC440, 0.35, 33);

	public static final Codec<Tier> CODEC = Codec.STRING.xmap(Tier::parse, Tier::id);

	/** Of the name. */
	public final int color;
	/** How much stronger it is than a Common piece, 0.1 for 10 %. */
	public final double bonus;
	/** From this level on a player can raise something to this tier. */
	public final int minLevel;

	Tier(int color, double bonus, int minLevel) {
		this.color = color;
		this.bonus = bonus;
		this.minLevel = minLevel;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Tier parse(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}

	/** Common for everything that has no tier at all. */
	public static Tier of(ItemStack stack) {
		return stack == null ? COMMON : stack.getOrDefault(Tiers.TIER, COMMON);
	}

	/** The tier in which this item is made. */
	public static Tier usual(ItemStack stack) {
		return stack.getItem().components().getOrDefault(Tiers.TIER, COMMON);
	}

	/** Null after the last one. */
	public Tier next() {
		return this == LEGENDARY ? null : values()[ordinal() + 1];
	}

	public boolean atLeast(Tier other) {
		return compareTo(other) >= 0;
	}

	public Component title() {
		return paint(Component.translatable("tier.crystalbound." + id()));
	}

	/** Text in the color of the tier. */
	public Component paint(Component text) {
		return text.copy().withStyle(style -> style.withColor(color));
	}
}
