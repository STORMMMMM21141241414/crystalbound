package io.github.crystalbound.tier;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.core.BossTrophy;
import io.github.crystalbound.gear.BossLuck;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.trophy.StoryTrophy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Which bosses a player has ever beaten. Unlike the progress of the story it never begins again. The first win opens the recipes of the boss. */
public final class Wins {
	private static final AttachmentType<Set<String>> WINS = AttachmentRegistry.create(Crystalbound.id("boss_wins"), b -> b
			.persistent(Codec.STRING.listOf().xmap(Set::copyOf, List::copyOf)).copyOnDeath()
			.syncWith(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(Set::copyOf, List::copyOf).cast(), AttachmentSyncPredicate.targetOnly()));

	private Wins() {
	}

	static void register() {
		ServerPlayerEvents.JOIN.register(Wins::remember);
	}

	public static Set<String> of(Player player) {
		return player.getAttachedOrElse(WINS, Set.of());
	}

	public static boolean has(Player player, String boss) {
		return of(player).contains(boss);
	}

	private static boolean add(ServerPlayer player, String boss) {
		Set<String> next = new HashSet<>(of(player));
		if (!next.add(boss)) {
			return false;
		}
		player.setAttached(WINS, Set.copyOf(next));
		return true;
	}

	/** Called with every win, by the name of the boss in small letters. */
	public static void won(ServerPlayer player, String boss) {
		if (!add(player, boss)) {
			return;
		}
		List<GearRecipe> recipes = player.level().getServer().getRecipeManager().getRecipes().stream().map(holder -> holder.value())
				.filter(recipe -> recipe instanceof GearRecipe gear && gear.boss().equals(boss)).map(recipe -> (GearRecipe) recipe).toList();
		if (!recipes.isEmpty()) {
			boolean smith = recipes.stream().allMatch(recipe -> recipe.tier() == Tier.LEGENDARY);
			player.sendSystemMessage(Component.translatable("message.crystalbound.tier.boss_recipes" + (smith ? ".smith" : ""), Component.translatable("entity.crystalbound." + boss))
					.withStyle(style -> style.withColor(Tier.LEGENDARY.color)));
		}
	}

	/** Worlds from before this list: whoever has something of a boss has beaten it. */
	private static void remember(ServerPlayer player) {
		player.getAttachedOrElse(ModAttachments.BOSS_LUCK, BossLuck.NONE).noRelic().keySet().forEach(boss -> add(player, boss));
		for (BossTrophy trophy : BossTrophy.values()) {
			if (player.getInventory().contains(new ItemStack(ModItems.byName(trophy.core)))) {
				add(player, trophy.id());
			}
		}
		for (StoryBoss boss : StoryBoss.values()) {
			if (Story.progress(player).hasBeaten(boss) || player.getInventory().contains(new ItemStack(ModItems.byName(StoryTrophy.of(boss).material)))) {
				add(player, boss.id());
			}
		}
	}
}
