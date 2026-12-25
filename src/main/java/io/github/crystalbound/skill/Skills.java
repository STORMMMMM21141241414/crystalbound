package io.github.crystalbound.skill;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.trophy.TrophyEffects;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import io.github.crystalbound.gear.RealmEffectsF;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Learning and using the abilities of the trees. */
public final class Skills {
	/** Everything companions leave besides essences. */
	public static final TagKey<Item> PARTS = TagKey.create(Registries.ITEM, Crystalbound.id("parts"));

	/** Material a node costs. {@code example} is shown in the menu. */
	public record Price(Item example, int count, Predicate<ItemStack> fits, boolean anyPart) {
	}

	private Skills() {
	}

	/** What the Tome Staff can repeat. */
	private static final Set<Skill> ECHOES = EnumSet.of(Skill.WHIRLWIND, Skill.FIRE_BOLT, Skill.FROST_RING, Skill.STONE_SPIKES, Skill.VINE_SNARE, Skill.CHAIN_LIGHTNING, Skill.TIDAL_WAVE, Skill.METEOR,
			Skill.TEMPEST, Skill.SPORE_FIELD, Skill.CRYSTAL_VOLLEY);

	public static List<Price> prices(Skill skill) {
		List<Price> prices = new ArrayList<>();
		prices.add(price(ModItems.essence(skill.tree.essence), skill.essence()));
		if (skill.parts() > 0) {
			prices.add(new Price(ModItems.byName("hide"), skill.parts(), stack -> stack.is(PARTS), true));
		}
		if (skill.shards() > 0) {
			prices.add(price(ModItems.MEMORY_SHARD, skill.shards()));
		}
		if (skill.core != null) {
			prices.add(price(ModItems.byName(skill.core), 1));
			prices.add(price(ModItems.byName(skill.material), skill.bossMaterial()));
		}
		return prices;
	}

	private static Price price(Item item, int count) {
		return new Price(item, count, stack -> stack.is(item), false);
	}

	public static int owned(Player player, Price price) {
		Inventory inventory = player.getInventory();
		int count = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			count += price.fits().test(stack) ? stack.getCount() : 0;
		}
		return count;
	}

	public static boolean affordable(Player player, Skill skill) {
		return player.hasInfiniteMaterials() || prices(skill).stream().allMatch(price -> owned(player, price) >= price.count());
	}

	public static boolean has(Player player, Skill skill) {
		return player instanceof ServerPlayer server && Progression.get(server).skills().has(skill);
	}

	public static void learn(ServerPlayer player, String id) {
		Skill skill = Skill.find(id);
		PlayerProgress progress = Progression.get(player);
		if (skill == null || !progress.skills().canLearn(skill, progress.level()) || !affordable(player, skill)) {
			return;
		}
		if (!player.hasInfiniteMaterials()) {
			for (Price price : prices(skill)) {
				int left = price.count();
				Inventory inventory = player.getInventory();
				for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
					ItemStack stack = inventory.getItem(i);
					if (price.fits().test(stack)) {
						int taken = Math.min(left, stack.getCount());
						stack.shrink(taken);
						left -= taken;
					}
				}
				inventory.setChanged();
			}
		}
		Progression.set(player, progress.withSkills(progress.skills().learn(skill)));
		Progression.applyStats(player);
		player.level().playSound(null, player, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
	}

	/** {@code argument} is the number of the key and the ability, as in "2 fire_bolt". */
	public static void assign(ServerPlayer player, String argument) {
		String[] parts = argument.split(" ");
		Skill skill = parts.length == 2 ? Skill.find(parts[1]) : null;
		if (skill != null && parts[0].matches("\\d")) {
			PlayerProgress progress = Progression.get(player);
			Progression.set(player, progress.withSkills(progress.skills().assign(Integer.parseInt(parts[0]), skill)));
		}
	}

	public static void reset(ServerPlayer player) {
		PlayerProgress progress = Progression.get(player);
		Progression.set(player, progress.withSkills(progress.skills().reset()));
		Progression.applyStats(player);
	}

	/** Uses the last skill that hurts enemies once more, for nothing. Returns whether there was one. */
	public static boolean echo(ServerPlayer player, double strength) {
		Skill skill = Combat.fighter(player).lastSkill;
		if (skill == null || !has(player, skill)) {
			return false;
		}
		Abilities.strength = strength;
		try {
			return Abilities.use(player, skill);
		} finally {
			Abilities.strength = 1;
		}
	}

	/** For a while the player does not know one of the abilities on the keys any more. Returns which one, or null if there is none or one is already forgotten. */
	public static Skill forget(ServerPlayer player, int ticks) {
		Fighter fighter = Combat.fighter(player);
		SkillBook book = Progression.get(player).skills();
		List<Skill> known = new ArrayList<>();
		for (int i = 0; i < SkillBook.SLOTS; i++) {
			if (book.open(i) && book.at(i) != null && book.has(book.at(i))) {
				known.add(book.at(i));
			}
		}
		if (known.isEmpty() || fighter.forgotten(player.tickCount) != null) {
			return null;
		}
		// Something that could be used right now, if there is such a thing.
		List<Skill> able = known.stream().filter(skill -> fighter.ready.getOrDefault(skill, 0) <= player.tickCount).toList();
		List<Skill> from = able.isEmpty() ? known : able;
		Skill skill = from.get(player.getRandom().nextInt(from.size()));
		fighter.forgotten = skill;
		fighter.forgottenUntil = player.tickCount + ticks;
		Network.send(player, new Network.CooldownPayload(skill.ordinal(), ticks, true));
		return skill;
	}

	/** Gives back whatever {@link #forget} has taken. */
	public static void remember(ServerPlayer player) {
		Fighter fighter = Combat.fighter(player);
		Skill skill = fighter.forgotten(player.tickCount);
		if (skill != null) {
			fighter.forgottenUntil = 0;
			Network.send(player, new Network.CooldownPayload(skill.ordinal(), 1, true));
		}
		player.removeAttached(io.github.crystalbound.ModAttachments.LOST_SCREEN);
	}

	/** Makes the skill ready that would have to rest longest. */
	public static void refresh(ServerPlayer player) {
		Map<Skill, Integer> ready = Combat.fighter(player).ready;
		ready.entrySet().stream().filter(e -> e.getValue() > player.tickCount).max(Map.Entry.comparingByValue()).ifPresent(e -> {
			e.setValue(player.tickCount);
			Network.send(player, new Network.CooldownPayload(e.getKey().ordinal(), 1, false));
		});
	}

	public static void use(ServerPlayer player, String slot) {
		SkillBook book = Progression.get(player).skills();
		int number = slot.matches("\\d") ? Integer.parseInt(slot) : -1;
		if (!book.open(number) || !player.isAlive() || player.isSpectator()) {
			return;
		}
		Skill skill = book.at(number);
		if (skill == null || !book.has(skill)) {
			return;
		}
		Fighter fighter = Combat.fighter(player);
		if (player.tickCount < fighter.ready.getOrDefault(skill, 0)) {
			return;
		}
		if (skill == fighter.forgotten(player.tickCount)) {
			player.level().playSound(null, player, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.8F, 0.7F);
			return;
		}
		if (!player.hasInfiniteMaterials() && Combat.focus(player) < RealmEffectsF.cost(player, skill)) {
			player.level().playSound(null, player, SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.5F, 1.4F);
			return;
		}
		if (skill == Skill.BLINK && io.github.crystalbound.city.life.NetProjectile.isCaught(player) || !Abilities.use(player, skill)) {
			return;
		}
		io.github.crystalbound.guild.contract.Fights.usedAbility(player);
		if (ECHOES.contains(skill)) {
			fighter.lastSkill = skill;
		}
		if (!player.hasInfiniteMaterials()) {
			Combat.addFocus(player, -RealmEffectsF.cost(player, skill));
		}
		RealmEffectsF.used(player, skill);
		int rest = TrophyEffects.spareMinute(player) ? 1 : GearEffects.cooldown(player, skill.cooldown);
		fighter.ready.put(skill, player.tickCount + rest);
		Network.send(player, new Network.CooldownPayload(skill.ordinal(), rest, false));
	}
}
