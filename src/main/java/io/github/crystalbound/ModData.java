package io.github.crystalbound;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import io.github.crystalbound.core.DangerMath;
import io.github.crystalbound.core.PalSpecies;
import io.github.crystalbound.core.RecipePack;
import io.github.crystalbound.worldgen.BiomeLevels;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.Holder;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.biome.Biome;

/** Server-side JSON data: species, recipe packs and the levels of biomes. */
public final class ModData {
	private static final Codec<JsonElement> JSON = Codec.PASSTHROUGH.xmap(
			d -> d.convert(JsonOps.INSTANCE).getValue(), j -> new Dynamic<>(JsonOps.INSTANCE, j));

	private static volatile Map<String, PalSpecies> species = Map.of();
	private static volatile List<RecipePack> packs = List.of();
	private static volatile Map<String, Integer> danger = Map.of();

	private ModData() {
	}

	static void register() {
		listen("pal_species", files -> {
			Map<String, PalSpecies> next = new HashMap<>();
			files.forEach((id, json) -> next.put(id.getPath(), PalSpecies.parse(id.getPath(), json.getAsJsonObject())));
			species = Map.copyOf(next);
		});
		listen("recipe_packs", files -> packs = files.entrySet().stream()
				.map(e -> RecipePack.parse(e.getKey().getPath(), e.getValue().getAsJsonObject()))
				.sorted(Comparator.comparingInt(RecipePack::level).thenComparing(RecipePack::id)).toList());
		listen("biome_danger", files -> {
			Map<String, Integer> next = new HashMap<>();
			files.values().forEach(json -> json.getAsJsonObject().entrySet()
					.forEach(e -> next.put(e.getKey(), e.getValue().getAsInt())));
			danger = Map.copyOf(next);
		});
		listen("biome_level", files -> BiomeLevels.load(files.values()));
	}

	private static void listen(String folder, Consumer<Map<Identifier, JsonElement>> loaded) {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Crystalbound.id(folder),
				new SimpleJsonResourceReloadListener<>(JSON, FileToIdConverter.json(folder)) {
					@Override
					protected void apply(Map<Identifier, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
						loaded.accept(files);
					}
				});
	}

	public static PalSpecies species(String id) {
		PalSpecies found = species.get(id);
		if (found == null) {
			throw new IllegalStateException("Missing data file pal_species/" + id + ".json");
		}
		return found;
	}

	public static List<RecipePack> packs() {
		return packs;
	}

	/** The level of areas from before 0.9, when it depended on the biome. Everything else uses {@link PlaceLevel}. */
	public static int danger(Holder<Biome> biome) {
		return biome.unwrapKey().map(k -> danger.get(k.identifier().toString())).orElse(DangerMath.DEFAULT_DANGER);
	}
}
