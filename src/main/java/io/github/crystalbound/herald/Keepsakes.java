package io.github.crystalbound.herald;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.story.end.Ending;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The things of everybody who died in the last fight. Nothing falls out of the world: all of it is back when its owner awakens. */
public final class Keepsakes extends SavedData {
	private record Entry(UUID owner, List<ItemStack> items) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("owner").forGetter(Entry::owner), ItemStack.CODEC.listOf().fieldOf("items").forGetter(Entry::items)).apply(i, Entry::new));
	}

	private static final Codec<Keepsakes> CODEC = Entry.CODEC.listOf().xmap(Keepsakes::new, all -> all.kept.entrySet().stream().map(e -> new Entry(e.getKey(), List.copyOf(e.getValue()))).toList());
	private static final SavedDataType<Keepsakes> TYPE = new SavedDataType<>(Crystalbound.id("herald_keepsakes"), Keepsakes::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

	private final Map<UUID, List<ItemStack>> kept = new HashMap<>();

	private Keepsakes() {
	}

	private Keepsakes(List<Entry> entries) {
		entries.forEach(entry -> kept.put(entry.owner, new ArrayList<>(entry.items)));
	}

	private static Keepsakes of(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	static void register() {
		ServerPlayerEvents.AFTER_RESPAWN.register(ModAttachments.RESPAWNED, (before, player, alive) -> {
			if (!alive) {
				give(player);
			}
		});
	}

	/** Whether this is a death in the last fight. */
	public static boolean keeps(ServerPlayer player) {
		ServerLevel level = player.level();
		return player.isDeadOrDying() && level.dimension() == Level.END && Island.inside(player.getX(), player.getZ()) && !(Ending.herald(level) == null && Island.of(level).whole());
	}

	/** Called instead of dropping something at a death. True if it is kept. */
	public static boolean keep(ServerPlayer player, ItemStack stack) {
		if (stack.isEmpty() || !keeps(player)) {
			return false;
		}
		Keepsakes all = of(player.level().getServer());
		all.kept.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).add(stack.copy());
		all.setDirty();
		return true;
	}

	private static void give(ServerPlayer player) {
		Keepsakes all = of(player.level().getServer());
		List<ItemStack> items = all.kept.remove(player.getUUID());
		if (items == null) {
			return;
		}
		all.setDirty();
		for (ItemStack stack : items) {
			// Only what has no room lies at the feet, where it could roll away.
			player.getInventory().add(stack);
			if (stack.isEmpty()) {
				continue;
			}
			ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 0.4, player.getZ(), stack, player.getRandom().nextGaussian() * 0.06, 0.15, player.getRandom().nextGaussian() * 0.06);
			item.setTarget(player.getUUID());
			item.setUnlimitedLifetime();
			item.setInvulnerable(true);
			item.setPickUpDelay(20);
			player.level().addFreshEntity(item);
		}
		player.sendSystemMessage(Component.translatable("message.crystalbound.items_kept"));
	}
}
