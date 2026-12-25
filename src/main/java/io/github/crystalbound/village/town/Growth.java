package io.github.crystalbound.village.town;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.city.plan.Canvas;
import io.github.crystalbound.city.plan.VillagePlans;
import io.github.crystalbound.village.Townsman;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Every new day a village gets the buildings it has earned, as long as somebody is near enough to see them. */
final class Growth {
	/** Players this near let a village grow. */
	private static final int NEAR = 160;
	static final String WALL = "wall";
	/** Blocks are set without telling their neighbors: fences and stairs are joined already. */
	static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
	/** Small pieces of work, one for each tick. */
	private static final Deque<Runnable> WORK = new ArrayDeque<>();

	private Growth() {
	}

	/** Mornings since the world began. */
	static long day(ServerLevel level) {
		return level.getServer().overworld().getOverworldClockTime() / 24000;
	}

	static void forget() {
		WORK.clear();
	}

	static boolean isWorking() {
		return !WORK.isEmpty();
	}

	static void tick(ServerLevel level) {
		Runnable next = WORK.poll();
		if (next != null) {
			next.run();
			return;
		}
		if (level.getServer().getTickCount() % 20 != 9) {
			return;
		}
		long today = day(level);
		for (Hamlet hamlet : Hamlets.all(level)) {
			if (hamlet.state().grown() != today && level.players().stream().anyMatch(player -> player.blockPosition().closerThan(hamlet.center(), NEAR)) && !Raids.isRunning(hamlet)) {
				grow(level, hamlet, today);
				return;
			}
		}
	}

	private static void grow(ServerLevel level, Hamlet hamlet, long today) {
		for (Hamlet.Post post : hamlet.state().posts()) {
			if (post.what().equals("fallen")) {
				guard(level, post.pos(), 0);
			}
		}
		Hamlets.save(level, hamlet.mark("fallen", null, 0).grown(today));
		for (Building building : Building.values()) {
			if (building.stage.needs <= hamlet.done() && building.stage != Stage.VILLAGE && !hamlet.has(building)) {
				WORK.add(() -> build(level, hamlet.key(), building));
			}
		}
		if (hamlet.stage() == Stage.TOWN && !hamlet.state().built().contains(WALL)) {
			WORK.add(() -> {
				Hamlet now = Hamlets.byKey(level, hamlet.key());
				TownWall.plan(level, now, WORK);
			});
		}
	}

	private static void build(ServerLevel level, long key, Building building) {
		Hamlet hamlet = Hamlets.byKey(level, key);
		if (hamlet == null || hamlet.has(building)) {
			return;
		}
		Lots.Lot lot = Lots.find(level, hamlet, building);
		if (lot == null) {
			return;
		}
		hamlet = hamlet.mark("lot_" + building.id(), lot.corner(), lot.front().toYRot());
		if (!Lots.isClear(level, lot) && !Lots.isHill(level, lot)) {
			ask(level, lot, building);
			Hamlets.save(level, hamlet);
			return;
		}
		BlockPos asked = lot.sign();
		if (level.getBlockState(asked).getBlock() instanceof StandingSignBlock) {
			level.setBlock(asked, Blocks.AIR.defaultBlockState(), SILENT);
		}
		Canvas plan = VillagePlans.draw(building, hamlet.city(), lot.front(), key);
		place(level, plan, lot);
		List<Hamlet.Post> posts = new ArrayList<>();
		plan.spots.forEach(spot -> posts.add(new Hamlet.Post(spot.what(), lot.corner().offset(spot.pos()), spot.yaw())));
		plan.places.forEach((what, pos) -> posts.add(new Hamlet.Post(what, lot.corner().offset(pos), 0)));
		Hamlets.save(level, hamlet.built(building.id(), posts));
		if (building == Building.SHOP || building == Building.GUARD_HOUSE) {
			// Two more guards.
			for (int i = 0; i < 2; i++) {
				guard(level, lot.at(3 + i * 4, 0).above(), lot.front().toYRot());
			}
		}
		Component news = Component.translatable("message.crystalbound.village.built", hamlet.name(), Component.translatable("village.crystalbound." + building.id()));
		Hamlet there = hamlet;
		level.players().stream().filter(player -> player.blockPosition().closerThan(there.center(), NEAR)).forEach(player -> player.sendSystemMessage(news));
	}

	private static void guard(ServerLevel level, BlockPos at, float yaw) {
		Townsman guard = ModEntities.TOWNSMAN.create(level, EntitySpawnReason.STRUCTURE);
		guard.setRole(Townsman.Role.GUARD);
		guard.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
		level.addFreshEntity(guard);
	}

	/** Somebody has built here. The village does not touch it and asks. */
	private static void ask(ServerLevel level, Lots.Lot lot, Building building) {
		BlockPos pos = lot.sign();
		BlockState there = level.getBlockState(pos);
		if (there.getBlock() instanceof StandingSignBlock || !there.isAir() && !Lots.isPlant(level, pos) || !level.getBlockState(pos.below()).isSolid()) {
			return;
		}
		level.setBlockAndUpdate(pos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, Math.floorMod(Math.round(lot.front().toYRot() / 22.5F), 16)));
		words(level, pos, Component.translatable("sign.crystalbound.lot.1"), Component.translatable("sign.crystalbound.lot.2"), Component.translatable("village.crystalbound." + building.id()), Component.translatable("sign.crystalbound.lot.3"));
	}

	static void words(ServerLevel level, BlockPos pos, Component... lines) {
		if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
			SignText text = new SignText();
			for (int i = 0; i < lines.length; i++) {
				text = text.setMessage(i, lines[i]);
			}
			sign.setText(text, true);
			sign.setWaxed(true);
			sign.setChanged();
			level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), Block.UPDATE_ALL);
		}
	}

	private static void place(ServerLevel level, Canvas plan, Lots.Lot lot) {
		BlockPos corner = lot.corner();
		int reach = VillagePlans.LOT + 1;
		// Nobody is walled in.
		AABB box = new AABB(corner.getX() - reach, corner.getY(), corner.getZ() - reach, corner.getX() + reach, corner.getY() + 14, corner.getZ() + reach);
		BlockPos street = lot.at(5, -2).above();
		for (LivingEntity someone : level.getEntitiesOfClass(LivingEntity.class, box)) {
			BlockPos feet = someone.blockPosition().subtract(corner);
			if (plan.get(feet.getX(), feet.getY(), feet.getZ()) != null || plan.get(feet.getX(), feet.getY() + 1, feet.getZ()) != null) {
				someone.teleportTo(street.getX() + 0.5, Lots.ground(level, street.getX(), street.getZ()) + 1, street.getZ() + 0.5);
			}
		}
		// Trees and flowers go, holes are filled.
		for (int u = 0; u < VillagePlans.LOT; u++) {
			for (int w = 0; w < VillagePlans.LOT; w++) {
				BlockPos ground = lot.at(u, w);
				for (int y = 24; y > 0; y--) {
					BlockPos pos = ground.above(y);
					if (!level.getBlockState(pos).isAir()) {
						level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT);
					}
				}
				if (!level.getBlockState(ground).isSolid()) {
					level.setBlock(ground, Blocks.GRASS_BLOCK.defaultBlockState(), SILENT);
				}
				for (int y = 1; y < 12 && !level.getBlockState(ground.below(y)).isSolid(); y++) {
					level.setBlock(ground.below(y), Blocks.DIRT.defaultBlockState(), SILENT);
				}
			}
		}
		for (int y = -2; y <= 30; y++) {
			for (int x = -reach; x <= reach; x++) {
				for (int z = -reach; z <= reach; z++) {
					BlockPos drawn = new BlockPos(x, y, z);
					Canvas.Thing thing = plan.things.get(drawn);
					BlockState state = thing != null ? ModBlocks.QUEST_BOARD.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, thing.front()) : plan.get(x, y, z);
					if (state == null) {
						continue;
					}
					BlockPos pos = corner.offset(drawn);
					// The edge of a roof hangs over the lot, but never into something else.
					if (y > 0 && !inside(lot, pos) && !level.getBlockState(pos).isAir() && !Lots.isPlant(level, pos)) {
						continue;
					}
					level.setBlock(pos, state, SILENT);
					String[] words = plan.signs.get(drawn);
					if (words != null) {
						Component[] lines = new Component[words.length];
						for (int i = 0; i < words.length; i++) {
							lines[i] = Component.literal(words[i]);
						}
						words(level, pos, lines);
					}
				}
			}
		}
	}

	private static boolean inside(Lots.Lot lot, BlockPos pos) {
		BlockPos far = pos.subtract(lot.corner());
		Direction right = lot.front().getClockWise();
		int u = far.getX() * right.getStepX() + far.getZ() * right.getStepZ();
		int w = -far.getX() * lot.front().getStepX() - far.getZ() * lot.front().getStepZ();
		return u >= 0 && u < VillagePlans.LOT && w >= 0 && w < VillagePlans.LOT;
	}
}
