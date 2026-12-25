package io.github.crystalbound.city.shop;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.realm.Realms;
import io.github.crystalbound.tier.ChestLoot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The guild buys what only one kind of monster or one biome leaves. The more dangerous the biome, the more it pays. */
public final class MonsterLoot {
	/** So many pieces are sold at once. */
	private static final int PARTS = 5;
	private static final int MATERIALS = 3;

	private MonsterLoot() {
	}

	/** The guild master of a village. */
	public static void open(ServerPlayer player, Entity master) {
		Counter.open(player, master.position(), MonsterLoot::page);
	}

	static Counter.Page page(ServerPlayer player) {
		Counter.Page page = new Counter.Page(Component.translatable("screen.crystalbound.guild"), Component.translatable("screen.crystalbound.guild.loot.info", Guild.SALES), false);
		for (Realms.Realm realm : Realms.ALL) {
			int worth = worth(realm);
			for (String part : realm.parts()) {
				add(page, player, realm, part, PARTS, worth);
				add(page, player, realm, "pristine_" + part, 1, worth * 2);
			}
			add(page, player, realm, realm.material(), MATERIALS, worth);
		}
		return page;
	}

	/** From 1 for the biomes near the spawn to 3 for the most dangerous ones. */
	private static int worth(Realms.Realm realm) {
		return Math.min(3, 1 + ChestLoot.tier(realm).ordinal());
	}

	/** Only what the player carries or has sold today: so nothing moves up below the mouse when a kind is used up. */
	private static void add(Counter.Page page, ServerPlayer player, Realms.Realm realm, String id, int count, int worth) {
		Item item = ModItems.byName(id);
		int have = player.getInventory().countItem(item);
		int sold = player.getAttachedOrCreate(Guild.LEDGER).count(id, Guild.today(player));
		if (have == 0 && sold == 0) {
			return;
		}
		ItemStack pile = new ItemStack(item, count);
		page.add(new Counter.Offer(new ItemStack(Items.EMERALD, worth), pile.getHoverName(),
				Component.translatable("screen.crystalbound.guild.loot.today", Component.translatable("biome.crystalbound." + realm.id()), sold, Guild.SALES),
				Component.translatable("screen.crystalbound.guild.have", have), pile, sold < Guild.SALES), who -> {
					Guild.note(who, id, 1);
					who.getInventory().placeItemBackInInventory(new ItemStack(Items.EMERALD, worth));
					return true;
				});
	}
}
