package io.github.crystalbound.trophy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.DeathSpot;
import io.github.crystalbound.boss.PlacedBlocks;
import io.github.crystalbound.herald.Keepsakes;
import io.github.crystalbound.pack.Backpacks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** The graves of players and what they keep. The things lie in the level, by the place of the stone. */
public final class Graves {
	/** Slot of the backpack somebody wears. */
	private static final int BACKPACK = -1;

	/** {@code stone}: whether it took a Keeping Gravestone, as before version 1.0.8. {@code levels} and {@code points}: experience of the game. */
	private record Grave(UUID owner, String name, List<ItemStack> things, List<Integer> slots, boolean stone, int levels, int points) {
		private static final Codec<Grave> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("owner").forGetter(Grave::owner), Codec.STRING.fieldOf("name").forGetter(Grave::name),
				ItemStack.CODEC.listOf().fieldOf("things").forGetter(Grave::things), Codec.INT.listOf().fieldOf("slots").forGetter(Grave::slots), Codec.BOOL.optionalFieldOf("stone", true).forGetter(Grave::stone),
				Codec.INT.optionalFieldOf("levels", 0).forGetter(Grave::levels), Codec.INT.optionalFieldOf("points", 0).forGetter(Grave::points)).apply(i, Grave::new));
	}

	private static final AttachmentType<Map<BlockPos, Grave>> GRAVES = AttachmentRegistry.createPersistent(Crystalbound.id("graves"),
			Codec.unboundedMap(Codec.STRING.xmap(text -> BlockPos.of(Long.parseLong(text)), pos -> Long.toString(pos.asLong())), Grave.CODEC));

	private Graves() {
	}

	/** Before all other rules for clicks: neither a city nor a thing in the hand keeps somebody from the own grave. */
	static void register() {
		Identifier first = Crystalbound.id("graves");
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % 20 == 0) {
				watch(level);
			}
		});
		UseBlockCallback.EVENT.addPhaseOrdering(first, Event.DEFAULT_PHASE);
		UseBlockCallback.EVENT.register(first, (player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer owner) || player.isSpectator() || !isOwner(owner, hit.getBlockPos())) {
				return InteractionResult.PASS;
			}
			open(owner, hit.getBlockPos());
			// The client may have placed the block in its hand already.
			owner.inventoryMenu.sendAllDataToRemote();
			return InteractionResult.SUCCESS;
		});
	}

	private static Grave at(ServerLevel level, BlockPos pos) {
		return level.getAttachedOrElse(GRAVES, Map.of()).get(pos);
	}

	private static Grave take(ServerLevel level, BlockPos pos) {
		Map<BlockPos, Grave> all = new HashMap<>(level.getAttachedOrElse(GRAVES, Map.of()));
		Grave grave = all.remove(pos);
		if (grave != null) {
			level.setAttached(GRAVES, Map.copyOf(all));
		}
		return grave;
	}

	/** Before the things of a dead player fall down. Afterwards there is nothing left that could. */
	public static void died(ServerPlayer player) {
		ServerLevel level = player.level();
		Inventory inventory = player.getInventory();
		// What hangs at the mouse or lies in a crafting grid goes back to the inventory.
		player.closeContainer();
		ItemStack worn = Backpacks.worn(player);
		if (level.getGameRules().get(GameRules.KEEP_INVENTORY) || inventory.isEmpty() && worn.isEmpty() || Keepsakes.keeps(player)) {
			return;
		}
		// In an arena the place is chosen already.
		Vec3 arena = DeathSpot.of(player);
		BlockPos pos = arena != null && level.getBlockState(BlockPos.containing(arena)).canBeReplaced() ? BlockPos.containing(arena) : place(level, arena != null ? BlockPos.containing(arena) : player.blockPosition());
		if (pos == null) {
			return;
		}
		List<ItemStack> things = new ArrayList<>();
		List<Integer> slots = new ArrayList<>();
		boolean keeper = false;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.removeItemNoUpdate(i);
			if (!stack.isEmpty()) {
				keeper |= stack.is(TrophyBlocks.KEEPING_GRAVESTONE.asItem());
				things.add(stack);
				slots.add(i);
			}
		}
		if (!worn.isEmpty()) {
			things.add(worn.copy());
			slots.add(BACKPACK);
			Backpacks.wear(player, ItemStack.EMPTY);
		}
		int levels = 0;
		int points = 0;
		if (keeper) {
			levels = player.experienceLevel;
			points = Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
			player.setExperienceLevels(0);
			player.setExperiencePoints(0);
		}
		Map<BlockPos, Grave> all = new HashMap<>(level.getAttachedOrElse(GRAVES, Map.of()));
		all.put(pos, new Grave(player.getUUID(), player.getGameProfile().name(), List.copyOf(things), List.copyOf(slots), false, levels, points));
		level.setBlockAndUpdate(pos, TrophyBlocks.KEEPING_GRAVESTONE.defaultBlockState().setValue(TrophyBlocks.Gravestone.FACING, player.getDirection().getOpposite()).setValue(TrophyBlocks.Gravestone.GRAVE, true));
		level.setAttached(GRAVES, Map.copyOf(all));
		level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1, 0.7F);
		level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 30, 0.4, 0.5, 0.4, 0.03);
		DeathSpot.leads(player, pos);
		player.sendSystemMessage(Component.translatable("message.crystalbound.trophy.grave", pos.getX(), pos.getY(), pos.getZ()));
	}

	/** Somebody fell out of the world: the nearest ground, in the End at the latest the place where everybody arrives. */
	private static BlockPos ground(ServerLevel level, BlockPos from) {
		for (int far = 0; far <= 64; far += 2) {
			for (int i = 0; i < Math.max(1, far * 4); i++) {
				double angle = i * Math.PI * 2 / Math.max(1, far * 4);
				BlockPos column = from.offset((int) Math.round(Math.sin(angle) * far), 0, (int) Math.round(Math.cos(angle) * far));
				if (level.isLoaded(column.atY(0))) {
					int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
					if (y > level.getMinY() + 1) {
						return column.atY(y);
					}
				}
			}
		}
		return level.dimension() == Level.END ? BlockPos.containing(DeathSpot.END) : from.atY(level.getMinY() + 1);
	}

	/** The nearest free block, never in lava or below water. Null if there is none. */
	private static BlockPos place(ServerLevel level, BlockPos from) {
		BlockPos start = from.getY() <= level.getMinY() ? ground(level, from) : from.atY(Math.min(from.getY(), level.getMaxY() - 1));
		while (!level.getFluidState(start).isEmpty() && start.getY() < level.getMaxY() - 1) {
			start = start.above();
		}
		BlockPos best = null;
		for (BlockPos pos : BlockPos.withinManhattan(start, 6, 6, 6)) {
			BlockState state = level.getBlockState(pos);
			if (!state.canBeReplaced() || level.isOutsideBuildHeight(pos)) {
				continue;
			}
			if (state.getFluidState().isEmpty() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
				return pos.immutable();
			}
			best = best == null ? pos.immutable() : best;
		}
		return best;
	}

	/** Whether it keeps something for this player. */
	public static boolean isOwner(ServerPlayer player, BlockPos pos) {
		Grave grave = at(player.level(), pos);
		return grave != null && grave.owner.equals(player.getUUID());
	}

	static boolean mayBreak(ServerPlayer player, BlockPos pos) {
		Grave grave = at(player.level(), pos);
		return grave == null || grave.owner.equals(player.getUUID());
	}

	/** Every thing goes back to its own place, and what the player has picked up since then makes room for it. */
	static void open(ServerPlayer player, BlockPos pos) {
		ServerLevel level = player.level();
		Grave grave = at(level, pos);
		if (grave == null) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.trophy.grave_empty"));
			return;
		}
		if (!grave.owner.equals(player.getUUID())) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.trophy.grave_other", grave.name));
			return;
		}
		take(level, pos);
		Inventory inventory = player.getInventory();
		List<ItemStack> homeless = new ArrayList<>();
		for (int i = 0; i < grave.things.size(); i++) {
			int slot = grave.slots.get(i);
			ItemStack thing = grave.things.get(i).copy();
			if (slot == BACKPACK) {
				homeless.add(Backpacks.worn(player));
				Backpacks.wear(player, thing);
			} else {
				homeless.add(inventory.getItem(slot));
				inventory.setItem(slot, thing);
			}
		}
		level.removeBlock(pos, false);
		if (grave.stone) {
			homeless.add(new ItemStack(ModItems.byName("keeping_gravestone")));
		}
		homeless.stream().filter(stack -> !stack.isEmpty()).forEach(inventory::placeItemBackInInventory);
		player.giveExperienceLevels(grave.levels);
		player.giveExperiencePoints(grave.points);
		level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 0.8F);
		level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 30, 0.4, 0.5, 0.4, 0.06);
		player.sendOverlayMessage(Component.translatable("message.crystalbound.trophy.grave_back"));
	}

	/** Whether there is a grave with something in it. */
	public static boolean keeps(ServerLevel level, BlockPos pos) {
		return at(level, pos) != null;
	}

	/** Whatever happens to the stone, nothing is lost: a boss may break it and an arena may put itself back together, but it stands up again. */
	private static void watch(ServerLevel level) {
		for (BlockPos pos : level.getAttachedOrElse(GRAVES, Map.<BlockPos, Grave>of()).keySet()) {
			if (!level.isLoaded(pos)) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			boolean stands = state.is(TrophyBlocks.KEEPING_GRAVESTONE);
			if (!stands && state.canBeReplaced()) {
				level.setBlockAndUpdate(pos, TrophyBlocks.KEEPING_GRAVESTONE.defaultBlockState().setValue(TrophyBlocks.Gravestone.GRAVE, true));
				stands = true;
			}
			// During a fight the ground comes and goes.
			boolean floats = stands && level.getBlockState(pos.below()).isAir();
			if ((!stands || floats) && PlacedBlocks.builtAgainst(level, pos) == null) {
				BlockPos next = stands ? below(level, pos) : above(level, pos);
				if (next != null) {
					move(level, pos, next);
				}
			}
		}
	}

	private static BlockPos below(ServerLevel level, BlockPos pos) {
		for (BlockPos next = pos.below(); next.getY() > Math.max(level.getMinY(), pos.getY() - 40); next = next.below()) {
			if (!level.getBlockState(next).canBeReplaced() || level.getFluidState(next).is(net.minecraft.tags.FluidTags.LAVA)) {
				return null;
			}
			if (level.getBlockState(next.below()).isFaceSturdy(level, next.below(), net.minecraft.core.Direction.UP)) {
				return next;
			}
		}
		return null;
	}

	/** The ground has closed over it. */
	private static BlockPos above(ServerLevel level, BlockPos pos) {
		for (int up = 1; up <= 8; up++) {
			if (level.getBlockState(pos.above(up)).canBeReplaced() && level.getFluidState(pos.above(up)).isEmpty()) {
				return pos.above(up);
			}
		}
		return place(level, pos);
	}

	private static void move(ServerLevel level, BlockPos from, BlockPos to) {
		Map<BlockPos, Grave> all = new HashMap<>(level.getAttachedOrElse(GRAVES, Map.of()));
		if (all.containsKey(to)) {
			return;
		}
		all.put(to, all.remove(from));
		level.setAttached(GRAVES, Map.copyOf(all));
		if (level.getBlockState(from).is(TrophyBlocks.KEEPING_GRAVESTONE)) {
			level.removeBlock(from, false);
		}
		level.setBlockAndUpdate(to, TrophyBlocks.KEEPING_GRAVESTONE.defaultBlockState().setValue(TrophyBlocks.Gravestone.GRAVE, true));
	}
}
