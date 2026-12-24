package io.github.crystalbound;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import io.github.crystalbound.boss.ArenaThing;
import io.github.crystalbound.boss.Beast;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossEffect;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossPart;
import io.github.crystalbound.boss.DragonBoss;
import io.github.crystalbound.boss.DragonKind;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.boss.GulgrathBoss;
import io.github.crystalbound.cult.Cultist;
import io.github.crystalbound.entity.Habitat;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.boss.FallenKnight;
import io.github.crystalbound.boss.FleshStrand;
import io.github.crystalbound.boss.OpenGrave;
import io.github.crystalbound.boss.PaperCopy;
import io.github.crystalbound.boss.ShedSkin;
import io.github.crystalbound.boss.Sporeling;
import io.github.crystalbound.village.Townsman;
import io.github.crystalbound.village.TrainingDummy;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;

/** Entity types must exist before data packs load, so the list of species is part of the jar (see tools/pals.py). */
public final class ModEntities {
	private static final List<EntityType<PalEntity>> TYPES = new ArrayList<>();
	public static final List<EntityType<PalEntity>> PALS = Collections.unmodifiableList(TYPES);

	static {
		for (Entry entry : readEntries()) {
			TYPES.add(pal(entry));
		}
	}

	public static final EntityType<PalEntity> EMBERNEWT = byName("embernewt");
	public static final EntityType<PalEntity> MOSSBUCK = byName("mossbuck");
	public static final EntityType<PalEntity> SPARKWEASEL = byName("sparkweasel");

	/** Never in the world on its own. */
	public static final EntityType<BossPart> BOSS_PART = register("boss_part", EntityType.Builder.<BossPart>of((type, level) -> {
		throw new IllegalStateException("Only a boss has limbs");
	}, MobCategory.MISC).noSave().noSummon().sized(1, 1));

	private static final Map<BossKind, EntityType<? extends Boss>> BOSSES = new EnumMap<>(BossKind.class);
	public static final EntityType<DragonBoss> SOLARETH = dragon(DragonKind.SOLARETH, 5, 9);
	public static final EntityType<DragonBoss> NOCTYRR = dragon(DragonKind.NOCTYRR, 5, 11);
	public static final EntityType<GulgrathBoss> GULGRATH = boss(BossKind.GULGRATH, GulgrathBoss::new, 5.5F, 4.4F);
	static {
		// Around what can be hit without searching: wings, legs and tails reach further.
		beast(BossKind.VESPERGONG, 5, 7.5F);
		beast(BossKind.CINDRAK, 5.5F, 4.5F);
		beast(BossKind.MYCELIA, 5, 8.5F);
		beast(BossKind.PRISMARA, 5.5F, 5);
		beast(BossKind.OSSURON, 4.5F, 11);
		beast(BossKind.KARKATHEL, 6, 7);
		beast(BossKind.HRIMGARD, 5.5F, 9);
		beast(BossKind.NIHILEX, 5, 6.5F);
		beast(BossKind.MORROWICK, 4, 9);
		beast(BossKind.CALLIGRAVE, 5, 11);
		beast(BossKind.CERVANE, 5, 12);
		beast(BossKind.MOURNHILD, 5, 10.5F);
		beast(BossKind.TZAKURU, 5, 11);
		beast(BossKind.SKAELOR, 5, 11);
		beast(BossKind.HOROLITH, 5, 11);
		beast(BossKind.VIPRESSA, 6, 10);
		beast(BossKind.ROSMARROW, 5, 11);
		beast(BossKind.LETHEWYN, 6, 12);
		beast(BossKind.VHOOR, 5, 13);
		beast(BossKind.ORREVANE, 6, 14);
		beast(BossKind.SAINT, 0.7F, 1.95F);
		beast(BossKind.HERALD, 0.8F, 2.1F);
	}

	/** Mycelia's children. */
	public static final EntityType<Sporeling> SPORELING = register("sporeling",
			EntityType.Builder.<Sporeling>of(Sporeling::new, MobCategory.MONSTER).noLootTable().noSave().sized(0.9F, 1.3F).clientTrackingRange(10));

	/** What Calligrave cuts out of paper. */
	public static final EntityType<PaperCopy> PAPER_COPY = register("paper_copy",
			EntityType.Builder.<PaperCopy>of(PaperCopy::new, MobCategory.MONSTER).noLootTable().noSave().sized(1.8F, 3.4F).clientTrackingRange(10).updateInterval(1));

	/** What Mournhild opens in the ground, and who comes out of it. */
	public static final EntityType<OpenGrave> OPEN_GRAVE = register("open_grave",
			EntityType.Builder.<OpenGrave>of(OpenGrave::new, MobCategory.MONSTER).noLootTable().noSave().sized(1.9F, 0.9F).clientTrackingRange(10));
	public static final EntityType<FallenKnight> FALLEN_KNIGHT = register("fallen_knight",
			EntityType.Builder.<FallenKnight>of(FallenKnight::new, MobCategory.MONSTER).noLootTable().noSave().sized(0.7F, 2).clientTrackingRange(10));

	/** What Vipressa leaves behind. */
	public static final EntityType<ShedSkin> SHED_SKIN = register("shed_skin",
			EntityType.Builder.<ShedSkin>of(ShedSkin::new, MobCategory.MONSTER).noLootTable().noSave().sized(5, 9).clientTrackingRange(10).updateInterval(1));

	/** What holds the Herald in the last phase. */
	public static final EntityType<FleshStrand> FLESH_STRAND = register("flesh_strand",
			EntityType.Builder.<FleshStrand>of(FleshStrand::new, MobCategory.MONSTER).noLootTable().noSave().sized(2.2F, 3).clientTrackingRange(10));

	/** What belongs to the rules of the bosses: gongs, mirrors, stars. */
	/** Nobody can ride what cannot be saved. That it is not saved is said in the class itself. */
	public static final EntityType<ArenaThing> ARENA_THING = register("arena_thing",
			EntityType.Builder.<ArenaThing>of(ArenaThing::new, MobCategory.MISC).noLootTable().noSummon().fireImmune().sized(1, 1).clientTrackingRange(16).updateInterval(1));

	static {
		FabricDefaultAttributeRegistry.register(ARENA_THING, ArenaThing.createAttributes());
		FabricDefaultAttributeRegistry.register(FLESH_STRAND, FleshStrand.createAttributes());
		FabricDefaultAttributeRegistry.register(SHED_SKIN, ShedSkin.createAttributes());
		FabricDefaultAttributeRegistry.register(OPEN_GRAVE, OpenGrave.createAttributes());
		FabricDefaultAttributeRegistry.register(FALLEN_KNIGHT, FallenKnight.createAttributes());
		FabricDefaultAttributeRegistry.register(PAPER_COPY, PaperCopy.createAttributes());
		FabricDefaultAttributeRegistry.register(SPORELING, Sporeling.createAttributes());
	}

	public static final EntityType<BossEffect> BOSS_EFFECT = register("boss_effect",
			EntityType.Builder.<BossEffect>of(BossEffect::new, MobCategory.MISC).noLootTable().noSave().sized(1, 1).clientTrackingRange(16).updateInterval(20));

	/** The cult of the cosmos. */
	public static final EntityType<Cultist> CULTIST = cult("cultist", 0.6F, 1.95F);
	public static final EntityType<Cultist> CULT_ARCHER = cult("cult_archer", 0.6F, 1.95F);
	public static final EntityType<Cultist> CULT_BRUTE = cult("cult_brute", 1.3F, 2.65F);

	/** Flying essence of staffs and companions. */
	public static final EntityType<Bolt> BOLT = register("bolt",
			EntityType.Builder.<Bolt>of(Bolt::new, MobCategory.MISC).noLootTable().noSave().sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(2));

	/** The people in the special houses of a village. */
	public static final EntityType<Townsman> TOWNSMAN = register("townsman",
			EntityType.Builder.<Townsman>of(Townsman::new, MobCategory.MISC).noLootTable().sized(0.6F, 1.9F).eyeHeight(1.62F).clientTrackingRange(10));
	public static final EntityType<TrainingDummy> TRAINING_DUMMY = register("training_dummy",
			EntityType.Builder.<TrainingDummy>of(TrainingDummy::new, MobCategory.MISC).noLootTable().fireImmune().sized(0.7F, 1.9F).clientTrackingRange(8));

	static {
		FabricDefaultAttributeRegistry.register(TOWNSMAN, Townsman.createAttributes());
		FabricDefaultAttributeRegistry.register(TRAINING_DUMMY, TrainingDummy.createAttributes());
	}

	private record Entry(String id, float width, float height, String habitat, @SerializedName("fire_immune") boolean fireImmune, boolean alpha) {
	}

	private ModEntities() {
	}

	private static Entry[] readEntries() {
		try (Reader reader = new InputStreamReader(ModEntities.class.getResourceAsStream("/crystalbound_pals.json"), StandardCharsets.UTF_8)) {
			return new Gson().fromJson(reader, Entry[].class);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static EntityType<PalEntity> pal(Entry entry) {
		Habitat habitat = Habitat.valueOf(entry.habitat().toUpperCase(Locale.ROOT));
		EntityType.Builder<PalEntity> builder = EntityType.Builder.<PalEntity>of((type, level) -> new PalEntity(type, level, habitat), habitat.category)
				.noLootTable().sized(entry.width(), entry.height()).clientTrackingRange(10);
		EntityType<PalEntity> type = register(entry.id(), entry.fireImmune() ? builder.fireImmune() : builder);
		FabricDefaultAttributeRegistry.register(type, PalEntity.createAttributes());
		boolean water = habitat == Habitat.WATER;
		SpawnPlacements.register(type, water ? SpawnPlacementTypes.NO_RESTRICTIONS : SpawnPlacementTypes.ON_GROUND,
				water ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(t, level, reason, pos, random) -> PalEntity.canSpawn(t, habitat, level, reason, pos));
		BiomeModifications.addSpawn(BiomeSelectors.tag(TagKey.create(Registries.BIOME, Crystalbound.id("spawns_" + entry.id()))),
				habitat.category, type, entry.alpha() ? 1 : habitat.spawnWeight, 1, entry.alpha() ? 1 : 3);
		return type;
	}

	private static EntityType<Cultist> cult(String name, float width, float height) {
		EntityType<Cultist> type = register(name, EntityType.Builder.<Cultist>of(Cultist::new, MobCategory.MONSTER)
				.noLootTable().sized(width, height).eyeHeight(height * 0.87F).clientTrackingRange(10));
		FabricDefaultAttributeRegistry.register(type, Cultist.createAttributes());
		return type;
	}

	private static EntityType<DragonBoss> dragon(DragonKind kind, float width, float height) {
		return boss(kind.boss(), (t, level) -> new DragonBoss(t, level, kind), width, height);
	}

	private static void beast(BossKind kind, float width, float height) {
		ModEntities.<Beast>boss(kind, (t, level) -> new Beast(t, level, kind), width, height);
	}

	private static <T extends Boss> EntityType<T> boss(BossKind kind, EntityType.EntityFactory<T> factory, float width, float height) {
		EntityType<T> type = register(kind.id(), EntityType.Builder.of(factory, MobCategory.MONSTER)
				.fireImmune().sized(width, height).clientTrackingRange(16).updateInterval(1));
		FabricDefaultAttributeRegistry.register(type, Boss.createAttributes(kind));
		BOSSES.put(kind, type);
		return type;
	}

	public static EntityType<? extends Boss> boss(BossKind kind) {
		return BOSSES.get(kind);
	}

	public static EntityType<DragonBoss> dragon(DragonKind kind) {
		return kind == DragonKind.SOLARETH ? SOLARETH : NOCTYRR;
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static EntityType<PalEntity> byName(String name) {
		return PALS.stream().filter(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath().equals(name)).findFirst().orElseThrow();
	}

	/** Loads this class, which registers everything. */
	static void register() {
	}
}
