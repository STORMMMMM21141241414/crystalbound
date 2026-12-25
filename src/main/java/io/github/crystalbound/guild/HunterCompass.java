package io.github.crystalbound.guild;

import io.github.crystalbound.story.Story;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** Points to the nearest temple of one boss. The needle turns until the temple is found, and once the boss is beaten the compass is used up. */
final class HunterCompass extends Item {
	HunterCompass(Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, @Nullable EquipmentSlot slot) {
		Quarry quarry = stack.get(Guild.QUARRY);
		if (quarry == null || quarry.boss() == null || !(holder instanceof ServerPlayer player) || player.tickCount % 10 != 0) {
			return;
		}
		if (player.getUUID().equals(quarry.owner()) && Story.progress(player).hasBeaten(quarry.boss())) {
			stack.shrink(1);
			player.sendOverlayMessage(Component.translatable("message.crystalbound.guild.compass_done"));
			level.playSound(null, player, SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 0.6F, 1.3F);
			return;
		}
		if (stack.has(DataComponents.LODESTONE_TRACKER) || level.dimension() != Level.OVERWORLD) {
			return;
		}
		Optional<Finder.Found> found = Guild.temple(level, quarry.boss(), player);
		if (found == null) {
			return;
		}
		if (found.isEmpty()) {
			stack.shrink(1);
			Guild.refund(player, Good.HUNTERS_COMPASS, quarry.medallions());
			player.sendOverlayMessage(Component.translatable("message.crystalbound.guild.no_temple"));
			return;
		}
		stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(Level.OVERWORLD, found.get().pos())), false));
		player.sendOverlayMessage(Component.translatable("message.crystalbound.guild.compass_found", Guild.name(quarry.boss())));
		level.playSound(null, player, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1, 1);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> text, TooltipFlag flag) {
		Quarry quarry = stack.get(Guild.QUARRY);
		if (quarry == null || quarry.boss() == null) {
			text.accept(Component.translatable("item.crystalbound.hunters_compass.empty").withStyle(ChatFormatting.GRAY));
			return;
		}
		text.accept(Guild.name(quarry.boss()).copy().withColor(quarry.boss().color & 0xFFFFFF));
		text.accept(Guild.whereabouts(quarry.boss()).copy().withStyle(ChatFormatting.GRAY));
		if (!stack.has(DataComponents.LODESTONE_TRACKER)) {
			text.accept(Component.translatable("item.crystalbound.guild.searching").withStyle(ChatFormatting.YELLOW));
		}
	}
}
