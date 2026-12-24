package io.github.crystalbound.place;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.cult.CampStructure;
import io.github.crystalbound.guild.Finder;
import io.github.crystalbound.story.StoryPlace;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Finds places far away and draws them on maps. */
final class PlaceMaps {
	/** Biomes where a den can hide without a village. */
	static final TagKey<Biome> BEACHES = TagKey.create(Registries.BIOME, Crystalbound.id("den_beaches"));
	/** A map at the largest scale reaches 1024 blocks to each side. */
	private static final int REACH = 990;
	private static final int TEMPLES_REACH = 60000;
	private static final int MARKS = 3;
	private static final Map<PlaceKind, Holder<MapDecorationType>> FLAGS = Map.of(PlaceKind.GIANTS_TABLE, MapDecorationTypes.YELLOW_BANNER, PlaceKind.SMUGGLERS_DEN, MapDecorationTypes.PURPLE_BANNER,
			PlaceKind.STAR_OBSERVATORY, MapDecorationTypes.BLUE_BANNER, PlaceKind.TOLL_BRIDGE, MapDecorationTypes.BLACK_BANNER, PlaceKind.OLD_BATTLEFIELD, MapDecorationTypes.RED_BANNER,
			PlaceKind.SUNKEN_CARAVAN, MapDecorationTypes.CYAN_BANNER, PlaceKind.WINDMILL_FARM, MapDecorationTypes.WHITE_BANNER, PlaceKind.HUNTERS_REST, MapDecorationTypes.GREEN_BANNER,
			PlaceKind.FORGOTTEN_MINE, MapDecorationTypes.BROWN_BANNER, PlaceKind.FALLEN_WATCHTOWER, MapDecorationTypes.LIGHT_BLUE_BANNER);

	/** Something that was found, with the name of its kind. */
	record Mark(BlockPos pos, Component name, Holder<MapDecorationType> flag) {
	}

	private PlaceMaps() {
	}

	private static Mark mark(Finder.Found found) {
		Component name = found.structure() instanceof StoryPlace.Titled titled ? Component.translatable(titled.title()) : Component.empty();
		return new Mark(found.pos(), name, found.structure() instanceof PlaceStructure place ? FLAGS.get(place.kind()) : MapDecorationTypes.RED_X);
	}

	/** The nearest three places that are not all of the same kind. */
	static CompletableFuture<List<Mark>> around(ServerLevel level, BlockPos from) {
		List<Finder.Goal> goals = new ArrayList<>(Arrays.stream(PlaceKind.values()).filter(kind -> kind != PlaceKind.FALLEN_WATCHTOWER)
				.map(kind -> new Finder.Goal("place_" + kind.id(), structure -> structure instanceof PlaceStructure)).toList());
		goals.add(new Finder.Goal("camp_small", structure -> structure instanceof CampStructure));
		return more(level, from, goals, new ArrayList<>());
	}

	private static CompletableFuture<List<Mark>> more(ServerLevel level, BlockPos from, List<Finder.Goal> goals, List<Mark> marks) {
		if (marks.size() == MARKS) {
			return CompletableFuture.completedFuture(marks);
		}
		return Finder.nearest(level, goals, from, REACH, found -> true).thenCompose(found -> {
			if (found.isEmpty()) {
				return CompletableFuture.completedFuture(marks);
			}
			marks.add(mark(found.get()));
			return more(level, from, goals.stream().filter(goal -> !goal.set().equals(found.get().set())).toList(), marks);
		});
	}

	static CompletableFuture<Optional<Mark>> temple(ServerLevel level, BlockPos from) {
		return Finder.nearest(level, List.of(new Finder.Goal("temples", structure -> structure instanceof StoryTempleStructure),
				new Finder.Goal("temples_below", structure -> structure instanceof StoryTempleStructure)), from, TEMPLES_REACH, found -> true).thenApply(found -> found.map(PlaceMaps::mark));
	}

	/** Around {@code middle}, unlike the maps of the game, which keep to a grid. So every mark fits on it. */
	static ItemStack draw(ServerLevel level, BlockPos middle, List<Mark> marks, String name) {
		double far = marks.stream().mapToDouble(mark -> Math.max(Math.abs(mark.pos.getX() - middle.getX()), Math.abs(mark.pos.getZ() - middle.getZ()))).max().orElse(0);
		byte scale = 1;
		while (scale < 4 && far > (64 << scale) * 0.95) {
			scale++;
		}
		CompoundTag data = (CompoundTag) MapItemSavedData.CODEC.encodeStart(level.registryAccess().createSerializationContext(NbtOps.INSTANCE),
				MapItemSavedData.createFresh(middle.getX(), middle.getZ(), scale, true, true, level.dimension())).getOrThrow();
		data.putInt("xCenter", middle.getX());
		data.putInt("zCenter", middle.getZ());
		MapId id = level.getFreeMapId();
		level.setMapData(id, MapItemSavedData.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), data).getOrThrow());
		ItemStack map = new ItemStack(Items.FILLED_MAP);
		map.set(DataComponents.MAP_ID, id);
		MapItem.renderBiomePreviewMap(level, map);
		for (int i = 0; i < marks.size(); i++) {
			MapItemSavedData.addTargetDecoration(map, marks.get(i).pos, "place" + i, marks.get(i).flag);
		}
		map.set(DataComponents.ITEM_NAME, Component.translatable("item.crystalbound." + name));
		return map;
	}

	/** Its name, how far it is and in which direction. */
	static Component describe(BlockPos from, Mark mark) {
		int dx = mark.pos.getX() - from.getX();
		int dz = mark.pos.getZ() - from.getZ();
		return Component.translatable("message.crystalbound.place.far", mark.name, (int) Math.hypot(dx, dz) / 10 * 10,
				Component.translatable("message.crystalbound.place.way_" + way(dx, dz)));
	}

	/** The nearest of eight directions, clockwise from the north. */
	static int way(int dx, int dz) {
		return Math.floorMod((int) Math.rint(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8);
	}
}
