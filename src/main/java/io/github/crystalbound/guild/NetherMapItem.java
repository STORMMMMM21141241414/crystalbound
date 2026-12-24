package io.github.crystalbound.guild;

import io.github.crystalbound.nether.NetherStructure;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

/** Turns into a map with the nearest building of the Nether on it. The search begins when its owner is there. */
final class NetherMapItem extends Item {
	NetherMapItem(Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, @Nullable EquipmentSlot slot) {
		if (!(holder instanceof ServerPlayer player) || player.tickCount % 10 != 0 || level.dimension() != Level.NETHER) {
			return;
		}
		Optional<Finder.Found> found = Guild.nether(level, player);
		if (found == null) {
			return;
		}
		if (found.isEmpty()) {
			stack.shrink(1);
			Guild.refund(player, Good.NETHER_MAP, false);
			player.sendOverlayMessage(Component.translatable("message.crystalbound.guild.no_building"));
			return;
		}
		ItemStack map = draw(level, found.get());
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			if (player.getInventory().getItem(i) == stack) {
				player.getInventory().setItem(i, map);
				level.playSound(null, player, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 1, 1);
				return;
			}
		}
	}

	private static ItemStack draw(ServerLevel level, Finder.Found found) {
		BlockPos place = found.pos();
		ItemStack map = MapItem.create(level, place.getX(), place.getZ(), (byte) 2, true, true);
		MapItem.renderBiomePreviewMap(level, map);
		MapItemSavedData.addTargetDecoration(map, place, "+", MapDecorationTypes.RED_X);
		map.set(DataComponents.ITEM_NAME, Component.translatable("item.crystalbound.nether_map"));
		if (found.structure() instanceof NetherStructure structure) {
			map.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable(structure.title()).withColor(structure.titleColor()))));
		}
		return map;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> text, TooltipFlag flag) {
		text.accept(Component.translatable("item.crystalbound.nether_map.info").withStyle(ChatFormatting.YELLOW));
	}
}
