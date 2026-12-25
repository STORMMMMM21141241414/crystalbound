package io.github.crystalbound.client;

import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillTree;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Items that stand for the abilities. */
final class SkillIcons {
	private static final Map<Skill, ItemStack> ICONS = new EnumMap<>(Skill.class);

	private SkillIcons() {
	}

	static ItemStack of(Skill skill) {
		return ICONS.computeIfAbsent(skill, s -> new ItemStack(item(s)));
	}

	static ItemStack of(SkillTree tree) {
		return new ItemStack(switch (tree) {
			case MOBILITY -> Items.FEATHER;
			case BLADE -> Items.IRON_SWORD;
			case ELEMENTS -> Items.BLAZE_POWDER;
			case GUARDIAN -> Items.SHIELD;
			case HUNTER -> Items.BOW;
		});
	}

	private static Item item(Skill skill) {
		return switch (skill) {
			case DASH -> Items.SUGAR;
			case LIGHT_FEET -> Items.LEATHER_BOOTS;
			case DOUBLE_JUMP -> Items.RABBIT_FOOT;
			case SLIDE -> Items.ICE;
			case WALL_RUN -> Items.LADDER;
			case GRAPPLE -> Items.LEAD;
			case AIR_DASH -> Items.WIND_CHARGE;
			case MOMENTUM -> Items.CLOCK;
			case GLIDE -> Items.ELYTRA;
			case BLINK -> Items.ENDER_PEARL;
			case LONG_COMBO -> Items.IRON_SWORD;
			case CLEAVE -> Items.IRON_AXE;
			case RISING_CUT -> Items.GOLDEN_SWORD;
			case BLEED -> Items.REDSTONE;
			case WHIRLWIND -> Items.HEART_OF_THE_SEA;
			case BREAKER -> Items.ANVIL;
			case EXECUTION -> Items.SKELETON_SKULL;
			case BLOOD_FOCUS -> Items.GHAST_TEAR;
			case GIANT_STRIKE -> Items.NETHERITE_SWORD;
			case SUNBLADE -> Items.BLAZE_ROD;
			case FIRE_BOLT -> Items.FIRE_CHARGE;
			case FROST_RING -> Items.SNOWBALL;
			case STONE_SPIKES -> Items.POINTED_DRIPSTONE;
			case VINE_SNARE -> Items.VINE;
			case CHAIN_LIGHTNING -> Items.LIGHTNING_ROD;
			case TIDAL_WAVE -> Items.WATER_BUCKET;
			case INFUSION -> Items.BREWING_STAND;
			case OVERFLOW -> Items.EXPERIENCE_BOTTLE;
			case METEOR -> Items.MAGMA_BLOCK;
			case TEMPEST -> Items.TRIDENT;
			case TOUGH_SKIN -> Items.LEATHER_CHESTPLATE;
			case PARRY -> Items.SHIELD;
			case SECOND_WIND -> Items.GOLDEN_APPLE;
			case SHIELD_BASH -> Items.IRON_DOOR;
			case STONE_ARMOR -> Items.STONE_BRICKS;
			case TAUNT -> Items.GOAT_HORN;
			case THORNS -> Items.CACTUS;
			case STEADFAST -> Items.IRON_BOOTS;
			case ICE_BASTION -> Items.BLUE_ICE;
			case LAST_TIDE -> Items.TOTEM_OF_UNDYING;
			case MARK -> Items.TARGET;
			case TRACKER -> Items.COMPASS;
			case QUICK_DRAW -> Items.BOW;
			case SNARE_TRAP -> Items.TRIPWIRE_HOOK;
			case TRIPLE_SHOT -> Items.ARROW;
			case WEAK_SPOT -> Items.SPYGLASS;
			case SKINNER -> Items.SHEARS;
			case SMOKE_BOMB -> Items.GUNPOWDER;
			case SPORE_FIELD -> Items.SPORE_BLOSSOM;
			case CRYSTAL_VOLLEY -> Items.AMETHYST_SHARD;
		};
	}
}
