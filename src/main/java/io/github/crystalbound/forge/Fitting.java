package io.github.crystalbound.forge;

import java.util.Locale;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** Fittings for tools, so that every block can still be had without enchanting. */
public enum Fitting {
	GENTLE(Enchantments.SILK_TOUCH, 1, 15),
	PROSPECTOR(Enchantments.FORTUNE, 3, 20);

	public final ResourceKey<Enchantment> effect;
	public final int strength;
	/** Player level it takes to mount it. */
	public final int level;

	Fitting(ResourceKey<Enchantment> effect, int strength, int level) {
		this.effect = effect;
		this.strength = strength;
		this.level = level;
	}

	public String item() {
		return name().toLowerCase(Locale.ROOT) + "_fitting";
	}
}
