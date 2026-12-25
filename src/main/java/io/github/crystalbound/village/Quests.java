package io.github.crystalbound.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Quest;
import io.github.crystalbound.cult.Cultist;
import io.github.crystalbound.entity.PalEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The tasks a player has for a day. All quest boards show the same ones. */
public final class Quests {
	public static final int DAY = 24000;
	private static final int REACH = 6;

	public record Page(long day, List<Quest> quests) {
	}

	private static final Codec<Quest> QUEST = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("kind").forGetter(q -> q.kind().id()), Codec.STRING.fieldOf("what").forGetter(Quest::what),
			Codec.INT.fieldOf("needed").forGetter(Quest::needed), Codec.INT.fieldOf("have").forGetter(Quest::have),
			Codec.BOOL.fieldOf("done").forGetter(Quest::done)).apply(i, (kind, what, needed, have, done) -> new Quest(Quest.Kind.parse(kind), what, needed, have, done)));
	private static final Codec<Page> PAGE = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("day").forGetter(Page::day), QUEST.listOf().fieldOf("quests").forGetter(Page::quests)).apply(i, Page::new));
	public static final AttachmentType<Page> PAGES = AttachmentRegistry.create(Crystalbound.id("quests"), b -> b.persistent(PAGE).copyOnDeath()
			.syncWith(ByteBufCodecs.fromCodec(PAGE), AttachmentSyncPredicate.targetOnly()));

	private Quests() {
	}

	public static void register() {
	}

	/** New tasks if a new day has begun. */
	public static void open(ServerPlayer player) {
		long day = player.level().getGameTime() / DAY;
		Page page = player.getAttached(PAGES);
		if (page == null || page.day != day) {
			player.setAttached(PAGES, new Page(day, Quest.roll(Progression.get(player).level(), new Random(day * 31 + player.getUUID().hashCode()))));
		}
	}

	public static void killed(ServerPlayer player, LivingEntity victim) {
		change(player, quest -> quest.kind() == (victim instanceof PalEntity && !(victim instanceof Cultist) ? Quest.Kind.HUNT : Quest.Kind.SLAY)
				&& (!(victim instanceof PalEntity pal) || victim instanceof Cultist || pal.species().element().id().equals(quest.what())) ? quest.advance(1) : quest);
	}

	private static void change(ServerPlayer player, UnaryOperator<Quest> next) {
		Page page = player.getAttached(PAGES);
		if (page == null || page.day != player.level().getGameTime() / DAY) {
			return;
		}
		List<Quest> quests = new ArrayList<>(page.quests);
		for (int i = 0; i < quests.size(); i++) {
			Quest before = quests.get(i);
			quests.set(i, next.apply(before));
			if (quests.get(i).ready() && !before.ready()) {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.quest_ready"));
			}
		}
		if (!quests.equals(page.quests)) {
			player.setAttached(PAGES, new Page(page.day, List.copyOf(quests)));
		}
	}

	/** Hands in what a task asks for and gives the reward. */
	public static void claim(ServerPlayer player, String number) {
		Page page = player.getAttached(PAGES);
		if (page == null || !number.matches("\\d") || !board(player)) {
			return;
		}
		int n = Integer.parseInt(number);
		if (n >= page.quests.size() || page.day != player.level().getGameTime() / DAY) {
			return;
		}
		Quest quest = page.quests.get(n);
		if (quest.kind() == Quest.Kind.BRING && !quest.done()) {
			Item item = ModItems.byName(quest.what());
			if (player.getInventory().countItem(item) < quest.needed()) {
				return;
			}
			take(player, item, quest.needed());
		} else if (!quest.ready()) {
			return;
		}
		List<Quest> quests = new ArrayList<>(page.quests);
		quests.set(n, quest.finish());
		player.setAttached(PAGES, new Page(page.day, List.copyOf(quests)));
		int level = Progression.get(player).level();
		player.getInventory().placeItemBackInInventory(new ItemStack(Items.EMERALD, Quest.emeralds(level)));
		Element element = quest.kind() == Quest.Kind.HUNT ? Element.parse(quest.what()) : Element.values()[player.getRandom().nextInt(Element.NEUTRAL.ordinal())];
		player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.essence(element), Quest.essences(level)));
		if (level >= 15 && quests.stream().allMatch(Quest::done)) {
			player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.MEMORY_SHARD));
		}
		Progression.addExperience(player, Quest.experience(level));
		player.level().playSound(null, player, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1, 1);
	}

	static void take(ServerPlayer player, Item item, int count) {
		player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), count, player.inventoryMenu.getCraftSlots());
	}

	private static boolean board(ServerPlayer player) {
		BlockPos at = player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-REACH, -REACH, -REACH), at.offset(REACH, REACH, REACH))) {
			if (player.level().getBlockState(pos).is(ModBlocks.QUEST_BOARD)) {
				return true;
			}
		}
		return false;
	}
}
