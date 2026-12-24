package io.github.crystalbound.nether;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Large things in a fight that are only to be seen: slime that rises in a hall, and trees that fall. They never stay in a world. */
public final class Shows {
	private static final String TAG = "crystalbound_show";

	/** Falls from its place down to {@code floor} until {@code lands}, and stays until {@code ends}. */
	private static final class Show {
		private final ServerLevel level;
		private final List<Display.BlockDisplay> parts;
		private final List<Vec3> places;
		private final Vec3 from;
		private final Vec3 to;
		private final long start;
		private final long lands;
		private final long ends;

		private Show(ServerLevel level, List<Display.BlockDisplay> parts, Vec3 from, Vec3 to, int flight, int stay) {
			this.level = level;
			this.parts = parts;
			this.from = from;
			this.to = to;
			places = parts.stream().map(part -> part.position().subtract(from)).toList();
			start = level.getGameTime();
			lands = start + flight;
			ends = lands + stay;
		}
	}

	private static final List<Show> SHOWS = new ArrayList<>();

	private Shows() {
	}

	static void register() {
		// Left over from a world that was closed in the middle of a fight.
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Display && entity.entityTags().contains(TAG) && entity.tickCount > 0) {
				entity.discard();
			}
		});
	}

	private static Display.BlockDisplay box(ServerLevel level, BlockState state, Vec3 corner, Vec3 size) {
		CompoundTag tag = new CompoundTag();
		tag.put("block_state", NbtUtils.writeBlockState(state));
		CompoundTag shape = new CompoundTag();
		shape.put("translation", numbers(0, 0, 0));
		shape.put("scale", numbers((float) size.x, (float) size.y, (float) size.z));
		shape.put("left_rotation", numbers(0, 0, 0, 1));
		shape.put("right_rotation", numbers(0, 0, 0, 1));
		tag.put("transformation", shape);
		tag.putInt("teleport_duration", 2);
		tag.putFloat("view_range", 3);
		Display.BlockDisplay box = new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);
		box.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
		box.setPos(corner);
		box.addTag(TAG);
		level.addFreshEntity(box);
		return box;
	}

	private static ListTag numbers(float... values) {
		ListTag list = new ListTag();
		for (float value : values) {
			list.add(FloatTag.valueOf(value));
		}
		return list;
	}

	/** A sheet of slime over a part of the floor. It comes up out of the ground. */
	public static void flood(ServerLevel level, Vec3 corner, double width, double depth, int stay) {
		Vec3 low = corner.add(0, -0.6, 0);
		List<Display.BlockDisplay> parts = new ArrayList<>();
		// In pieces, so that the light on it is right everywhere.
		for (double x = 0; x < width; x += 4) {
			for (double z = 0; z < depth; z += 4) {
				parts.add(box(level, Blocks.SLIME_BLOCK.defaultBlockState(), low.add(x, 0, z), new Vec3(4, 0.55, 4)));
			}
		}
		SHOWS.add(new Show(level, parts, low, corner, 24, stay));
	}

	/** A whole tree that falls with its crown first. */
	public static void tree(ServerLevel level, Vec3 from, Vec3 to, int flight, int stay) {
		List<Display.BlockDisplay> parts = new ArrayList<>();
		BlockState stem = Blocks.CRIMSON_STEM.defaultBlockState();
		BlockState leaves = Blocks.NETHER_WART_BLOCK.defaultBlockState();
		parts.add(box(level, stem, from.add(-0.5, 1, -0.5), new Vec3(1, 7, 1)));
		parts.add(box(level, leaves, from.add(-2.5, 0.6, -2.5), new Vec3(5, 1.4, 5)));
		parts.add(box(level, leaves, from.add(-1.7, 0, -1.7), new Vec3(3.4, 3, 3.4)));
		parts.add(box(level, Blocks.SHROOMLIGHT.defaultBlockState(), from.add(1.6, 0.2, 0.4), new Vec3(1, 1, 1)));
		parts.add(box(level, Blocks.SHROOMLIGHT.defaultBlockState(), from.add(-2.3, 0.2, -1.4), new Vec3(1, 1, 1)));
		SHOWS.add(new Show(level, parts, from, to, flight, stay));
	}

	/** Glowing metal that lies on an anvil until it is taken up again. */
	public static void metal(ServerLevel level, Vec3 anvil, int stay) {
		List<Display.BlockDisplay> parts = List.of(box(level, Blocks.SHROOMLIGHT.defaultBlockState(), anvil.add(-0.2, 0, -1.6), new Vec3(0.4, 0.25, 3.2)),
				box(level, Blocks.MAGMA_BLOCK.defaultBlockState(), anvil.add(-0.6, 0, 0.7), new Vec3(1.2, 0.6, 1.1)));
		SHOWS.add(new Show(level, parts, anvil, anvil, 1, stay));
	}

	static void tick(ServerLevel level) {
		for (Iterator<Show> it = SHOWS.iterator(); it.hasNext(); ) {
			Show show = it.next();
			if (show.level != level) {
				continue;
			}
			long now = level.getGameTime();
			if (now > show.ends) {
				show.parts.forEach(Display::discard);
				it.remove();
			} else if (now <= show.lands) {
				double t = (now - show.start) / (double) Math.max(1, show.lands - show.start);
				Vec3 at = show.from.lerp(show.to, show.to.y < show.from.y ? t * t : t);
				for (int i = 0; i < show.parts.size(); i++) {
					show.parts.get(i).setPos(at.add(show.places.get(i)));
				}
			}
		}
	}

	/** Takes away everything at once. */
	public static void end(ServerLevel level) {
		SHOWS.removeIf(show -> {
			if (show.level == level) {
				show.parts.forEach(Display::discard);
			}
			return show.level == level;
		});
	}

	static void clear() {
		SHOWS.clear();
	}
}
