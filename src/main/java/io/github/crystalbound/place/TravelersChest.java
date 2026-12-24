package io.github.crystalbound.place;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.tier.ChestLoot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The last chest of a place. Everybody finds loot of their own in it, so nobody comes too late. */
public final class TravelersChest extends BlockEntity {
	private static final BlockEntityType<TravelersChest> TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Crystalbound.id("travelers_chest"),
			FabricBlockEntityTypeBuilder.create(TravelersChest::new, PlaceBlocks.CHEST).build());
	private static final int SLOTS = 27;
	private static final Codec<Map<UUID, List<ItemStack>>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, ItemStack.OPTIONAL_CODEC.listOf());

	private final Map<UUID, List<ItemStack>> loot = new HashMap<>();

	public TravelersChest(BlockPos pos, BlockState state) {
		super(TYPE, pos, state);
	}

	/** Loading this class registers it. */
	static void register() {
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		loot.clear();
		input.read("loot", CODEC).ifPresent(loot::putAll);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("loot", CODEC, loot);
	}

	/** Rolled when this player opens it for the first time, then only what is left. */
	List<ItemStack> of(ServerPlayer player) {
		return loot.computeIfAbsent(player.getUUID(), id -> {
			setChanged();
			List<ItemStack> all = new ArrayList<>(ChestLoot.chest(ChestLoot.danger(player.level(), worldPosition), ChestLoot.luck(player), player.getRandom()));
			PlacePiece place = Places.at(player.level(), worldPosition);
			if (place != null) {
				all.add(1, new ItemStack(PlaceBlocks.treasure(place.kind())));
			}
			// Spread over the chest, as anywhere else
			List<ItemStack> spread = new ArrayList<>(java.util.Collections.nCopies(SLOTS, ItemStack.EMPTY));
			for (int i = 0; i < all.size(); i++) {
				spread.set((i * 10 + 4) % SLOTS, all.get(i));
			}
			return spread;
		});
	}

	void open(ServerPlayer player) {
		SimpleContainer container = new SimpleContainer(SLOTS) {
			@Override
			public void setChanged() {
				super.setChanged();
				List<ItemStack> left = new ArrayList<>();
				for (int i = 0; i < SLOTS; i++) {
					left.add(getItem(i));
				}
				loot.put(player.getUUID(), left);
				TravelersChest.this.setChanged();
			}

			@Override
			public boolean stillValid(Player user) {
				return !isRemoved() && user.isWithinBlockInteractionRange(worldPosition, 4);
			}

			@Override
			public void stopOpen(net.minecraft.world.entity.ContainerUser user) {
				level.playSound(null, worldPosition, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, 0.9F);
			}
		};
		// A copy, because filling the container writes back into the loot.
		List<ItemStack> mine = List.copyOf(of(player));
		for (int i = 0; i < SLOTS && i < mine.size(); i++) {
			container.setItem(i, mine.get(i));
		}
		level.playSound(null, worldPosition, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, 0.9F);
		player.openMenu(new SimpleMenuProvider((id, inventory, user) -> ChestMenu.threeRows(id, inventory, container), Component.translatable("block.crystalbound.travelers_chest")));
	}
}
