package io.github.crystalbound;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.ShieldKind;
import io.github.crystalbound.core.WeaponKind;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.UseEffects;

/** What makes an item a weapon or a shield of the combat system. */
public final class ModComponents {
	/** The damage follows from the level. */
	public record Weapon(WeaponKind kind, int level, Element element) {
		static final Codec<Weapon> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.xmap(WeaponKind::parse, WeaponKind::id).fieldOf("kind").forGetter(Weapon::kind),
				Codec.INT.fieldOf("level").forGetter(Weapon::level),
				Codec.STRING.xmap(Element::parse, Element::id).optionalFieldOf("element", Element.NEUTRAL).forGetter(Weapon::element)).apply(i, Weapon::new));

		public double damage() {
			return CombatMath.weaponDamage(level);
		}
	}

	private static final Codec<ShieldKind> SHIELD_CODEC = Codec.STRING.xmap(ShieldKind::parse, ShieldKind::id);

	public static final DataComponentType<Weapon> WEAPON = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Crystalbound.id("weapon"),
			DataComponentType.<Weapon>builder().persistent(Weapon.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Weapon.CODEC)).build());
	public static final DataComponentType<ShieldKind> SHIELD = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Crystalbound.id("shield"),
			DataComponentType.<ShieldKind>builder().persistent(SHIELD_CODEC).networkSynchronized(ByteBufCodecs.fromCodec(SHIELD_CODEC)).build());

	/** How often the item was reinforced. */
	public static final DataComponentType<Integer> STEPS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Crystalbound.id("steps"),
			DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

	/** The cycle of the story in which a Keystone was won. */
	public static final DataComponentType<Integer> CYCLE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Crystalbound.id("cycle"),
			DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

	private static final Map<Item, Integer> SWORDS = Map.of(Items.WOODEN_SWORD, 1, Items.GOLDEN_SWORD, 4, Items.STONE_SWORD, 5, Items.COPPER_SWORD, 8,
			Items.IRON_SWORD, 15, Items.DIAMOND_SWORD, 30, Items.NETHERITE_SWORD, 45);
	private static final Map<Item, Integer> SPEARS = Map.of(Items.WOODEN_SPEAR, 1, Items.GOLDEN_SPEAR, 4, Items.STONE_SPEAR, 5, Items.COPPER_SPEAR, 8,
			Items.IRON_SPEAR, 15, Items.DIAMOND_SPEAR, 30, Items.NETHERITE_SPEAR, 45);

	/** Enemies right in front can be hit, too. */
	public static final AttackRange SPEAR_RANGE = new AttackRange(0, 4.5F, 0, 6.5F, 0.125F, 0.5F);

	/** Attacks per second. */
	private static final double SWORD_SPEED = 1.8;
	private static final double SPEAR_SPEED = 1.3;
	private static final double STAFF_SPEED = 1.5;

	private ModComponents() {
	}

	public static ItemAttributeModifiers attributes(Weapon weapon) {
		return attributes(weapon, 0);
	}

	/** {@code bonus} is that of the tier. */
	public static ItemAttributeModifiers attributes(Weapon weapon, double bonus) {
		double speed = switch (weapon.kind()) {
			case SWORD -> SWORD_SPEED;
			case SPEAR -> SPEAR_SPEED;
			case STAFF, BOW -> STAFF_SPEED;
		};
		// Everybody has 1 damage and 4 attacks per second on their own.
		return ItemAttributeModifiers.builder()
				.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, bonus == 0 ? weapon.damage() - 1 : Math.round((weapon.damage() * (1 + bonus) - 1) * 100) / 100.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
				.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed - 4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
				.build();
	}

	/** Combat takes care of posture and perfect blocks, this only stops the damage. */
	public static BlocksAttacks blocking(ShieldKind kind) {
		// What a buckler stops is decided by the moment, in Combat.
		float blocked = kind == ShieldKind.BUCKLER ? 1 : (float) kind.blocked;
		return new BlocksAttacks(0, 0, List.of(new BlocksAttacks.DamageReduction(90, Optional.empty(), 0, blocked)),
				new BlocksAttacks.ItemDamageFunction(3, 1, 1), Optional.empty(), Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK));
	}

	public static UseEffects slowdown(ShieldKind kind) {
		return new UseEffects(false, true, (float) kind.speed);
	}

	static void register() {
		DefaultItemComponentEvents.MODIFY.register(context -> {
			SWORDS.forEach((item, level) -> {
				Weapon weapon = new Weapon(WeaponKind.SWORD, level, Element.NEUTRAL);
				context.modify(item, builder -> builder.set(WEAPON, weapon).set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(weapon)));
			});
			SPEARS.forEach((item, level) -> {
				Weapon weapon = new Weapon(WeaponKind.SPEAR, level, Element.NEUTRAL);
				// The right mouse button belongs to the shield.
				context.modify(item, builder -> builder.set(WEAPON, weapon).set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(weapon))
						.set(DataComponents.KINETIC_WEAPON, null).set(DataComponents.ATTACK_RANGE, SPEAR_RANGE));
			});
			context.modify(Items.BOW, builder -> builder.set(WEAPON, new Weapon(WeaponKind.BOW, 10, Element.NEUTRAL)));
			context.modify(Items.CROSSBOW, builder -> builder.set(WEAPON, new Weapon(WeaponKind.BOW, 20, Element.NEUTRAL)));
			context.modify(Items.SHIELD, builder -> builder.set(SHIELD, ShieldKind.KITE)
					.set(DataComponents.USE_EFFECTS, slowdown(ShieldKind.KITE)).set(DataComponents.BLOCKS_ATTACKS, blocking(ShieldKind.KITE)));
		});
	}
}
