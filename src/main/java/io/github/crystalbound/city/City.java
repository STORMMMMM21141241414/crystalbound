package io.github.crystalbound.city;

import io.github.crystalbound.Crystalbound;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** The three cities of the world. */
public enum City implements StringRepresentable {
	CAIRNHOLD(60, 20, 0x7FA6D6, Biomes.PLAINS),
	THORNWALL(45, 28, 0xD6574A, ResourceKey.create(Registries.BIOME, Crystalbound.id("thornwall"))),
	BELLMERE(70, 20, 0xE8B45A, Biomes.MEADOW);

	public static final StringRepresentable.EnumCodec<City> CODEC = StringRepresentable.fromEnum(City::values);

	public final String id = name().toLowerCase(Locale.ROOT);
	public final int citizens;
	public final int guards;
	public final int color;
	/** The land inside the walls. */
	public final ResourceKey<Biome> biome;

	City(int citizens, int guards, int color, ResourceKey<Biome> biome) {
		this.citizens = citizens;
		this.guards = guards;
		this.color = color;
		this.biome = biome;
	}

	@Override
	public String getSerializedName() {
		return id;
	}
}
