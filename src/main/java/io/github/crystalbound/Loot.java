package io.github.crystalbound;

import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.LootRules;
import io.github.crystalbound.core.PalSpecies;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.realm.Realms;
import io.github.crystalbound.skill.Skills;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What defeated companions leave behind. */
public final class Loot {
	private Loot() {
	}

	static void register() {
		ServerPlayerEvents.JOIN.register(Loot::convertFormerTeam);
	}

	/** @param killer null if the player is gone already */
	public static List<ItemStack> of(PalEntity pal, Player killer) {
		double luck = killer instanceof ServerPlayer player ? Progression.get(player).bonus(PlayerStat.LOOT_LUCK) : 0;
		List<ItemStack> loot = roll(pal.species(), pal.palLevel(), luck, pal.getRandom());
		double more = killer instanceof ServerPlayer player ? GearEffects.essence(player, pal) : 1;
		if (more > 1 && !loot.isEmpty() && loot.getFirst().is(ModItems.ESSENCE_TAG)) {
			loot.getFirst().setCount((int) Math.ceil(loot.getFirst().getCount() * more));
		}
		if (killer != null && Skills.has(killer, Skill.SKINNER) && pal.getRandom().nextDouble() < 0.25) {
			add(loot, secondary(pal.species()), 1);
		}
		return loot;
	}

	public static List<ItemStack> roll(PalSpecies species, int level, double luck, RandomSource random) {
		List<ItemStack> loot = new ArrayList<>();
		add(loot, essence(species.element(), random), LootRules.ESSENCE.roll(species.alpha(), level, luck, random::nextDouble));
		add(loot, secondary(species), LootRules.SECONDARY.roll(species.alpha(), level, luck, random::nextDouble));
		add(loot, ModItems.MEMORY_SHARD, LootRules.MEMORY_SHARD.roll(species.alpha(), level, luck, random::nextDouble));
		Realms.Realm realm = species.realm() == null ? null : Realms.byId(species.realm());
		if (realm != null) {
			add(loot, ModItems.byName(species.part()), LootRules.PART.roll(species.alpha(), level, luck, random::nextDouble));
			add(loot, ModItems.byName(realm.material()), LootRules.MATERIAL.roll(species.alpha(), level, luck, random::nextDouble));
			add(loot, ModItems.byName("pristine_" + species.part()), LootRules.PRISTINE.roll(species.alpha(), level, luck, random::nextDouble));
			add(loot, ModItems.byName(realm.id() + "_scroll"), LootRules.SCROLL.roll(species.alpha(), level, luck, random::nextDouble));
			add(loot, ModItems.byName(realm.gear().get(random.nextInt(realm.gear().size()))), LootRules.GEAR.roll(species.alpha(), level, luck, random::nextDouble));
		}
		return loot;
	}

	private static void add(List<ItemStack> loot, Item item, int count) {
		if (count > 0) {
			loot.add(new ItemStack(item, count));
		}
	}

	/** Neutral companions leave any essence. */
	private static Item essence(Element element, RandomSource random) {
		return ModItems.essence(element == Element.NEUTRAL ? Element.values()[random.nextInt(Element.NEUTRAL.ordinal())] : element);
	}

	private static Item secondary(PalSpecies species) {
		return BuiltInRegistries.ITEM.getValue(Crystalbound.id(species.secondary()));
	}

	/** Teams from before 0.9.0: every companion becomes materials of its kind. */
	private static void convertFormerTeam(ServerPlayer player) {
		List<ModAttachments.FormerCompanion> team = player.removeAttached(ModAttachments.FORMER_TEAM);
		if (team == null || team.isEmpty()) {
			return;
		}
		for (ModAttachments.FormerCompanion companion : team) {
			PalSpecies species = ModData.species(companion.species());
			player.getInventory().placeItemBackInInventory(new ItemStack(essence(species.element(), player.getRandom()), 8));
			player.getInventory().placeItemBackInInventory(new ItemStack(secondary(species), 4));
			if (companion.level() >= 15) {
				player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.MEMORY_SHARD));
			}
		}
		player.sendSystemMessage(Component.translatable("message.crystalbound.converted"));
	}
}
