package io.github.crystalbound;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.cult.CampKey;
import io.github.crystalbound.cult.CampState;
import io.github.crystalbound.combat.EnemyState;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.StoryProgress;
import io.github.crystalbound.story.StoryWorld;
import io.github.crystalbound.gear.BossLuck;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class ModAttachments {
	/** For listeners of a respawn: Fabric hands the attachments over in the same event, so everything that reads them has to come later. */
	public static final net.minecraft.resources.Identifier RESPAWNED = Crystalbound.id("respawned");
	static {
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, RESPAWNED);
	}

	private static final Codec<Set<String>> STRINGS = Codec.STRING.listOf().xmap(LinkedHashSet::new, List::copyOf);

	private static final Codec<SkillBook> SKILLS = RecordCodecBuilder.create(i -> i.group(
			STRINGS.fieldOf("learned").forGetter(book -> book.learned().stream().map(Skill::id).collect(Collectors.toCollection(LinkedHashSet::new))),
			Codec.STRING.listOf().fieldOf("slots").forGetter(SkillBook::slots),
			Codec.BOOL.fieldOf("last_slot").forGetter(SkillBook::lastSlot),
			Codec.INT.optionalFieldOf("extra", 0).forGetter(SkillBook::extra)).apply(i, (learned, slots, last, extra) ->
					new SkillBook(learned.stream().map(Skill::find).filter(Objects::nonNull).collect(Collectors.toSet()), slots, last, extra)));

	private static final Codec<PlayerProgress> PROGRESS_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("version", 0).forGetter(p -> PlayerProgress.VERSION),
			Codec.INT.fieldOf("level").forGetter(PlayerProgress::level),
			Codec.INT.fieldOf("experience").forGetter(PlayerProgress::experience),
			Codec.INT.fieldOf("recipe_points").forGetter(PlayerProgress::recipePoints),
			Codec.INT.fieldOf("stat_points").forGetter(PlayerProgress::statPoints),
			Codec.INT.listOf().fieldOf("stats").forGetter(PlayerProgress::stats),
			STRINGS.fieldOf("packs").forGetter(PlayerProgress::packs),
			STRINGS.fieldOf("caught_species").forGetter(PlayerProgress::knownSpecies),
			SKILLS.optionalFieldOf("skills", SkillBook.EMPTY).forGetter(PlayerProgress::skills)).apply(i, ModAttachments::progress));

	public static final AttachmentType<PlayerProgress> PROGRESS = AttachmentRegistry.create(Crystalbound.id("progress"), b -> b
			.initializer(() -> PlayerProgress.EMPTY).persistent(PROGRESS_CODEC).copyOnDeath()
			.syncWith(ByteBufCodecs.fromCodec(PROGRESS_CODEC), AttachmentSyncPredicate.targetOnly()));

	/** A companion of a team from before 0.9.0, when companions could be caught. */
	public record FormerCompanion(String species, int level) {
		private static final Codec<FormerCompanion> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("species").forGetter(FormerCompanion::species),
				Codec.INT.fieldOf("level").forGetter(FormerCompanion::level)).apply(i, FormerCompanion::new));
	}

	/** Turned into materials when the player joins. */
	public static final AttachmentType<List<FormerCompanion>> FORMER_TEAM = AttachmentRegistry.create(Crystalbound.id("team"),
			b -> b.persistent(FormerCompanion.CODEC.listOf().fieldOf("members").codec()));

	/** Danger level a mob was scaled to when it first appeared. */
	public static final AttachmentType<Integer> DANGER = AttachmentRegistry.create(Crystalbound.id("danger"), b -> b
			.persistent(Codec.INT).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

	/** Recipe packs known to the players who opened this furnace or crafter. */
	public static final AttachmentType<Set<String>> OPERATOR_PACKS =
			AttachmentRegistry.createPersistent(Crystalbound.id("operator_packs"), STRINGS);

	/** Pays for abilities, 0 to 100. */
	public static final AttachmentType<Integer> FOCUS = AttachmentRegistry.create(Crystalbound.id("focus"), b -> b
			.persistent(Codec.INT).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	/** What is left of a player's posture for blocking, 0 to 100. */
	public static final AttachmentType<Integer> GUARD = AttachmentRegistry.create(Crystalbound.id("guard"), b -> b
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	/** Posture of an enemy in percent, or below 0 how many ticks it is staggered. */
	public static final AttachmentType<Integer> POSTURE = AttachmentRegistry.create(Crystalbound.id("posture"), b -> b
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

	/** Only on the server, while the player or enemy is loaded. */
	public static final AttachmentType<Fighter> FIGHTER = AttachmentRegistry.create(Crystalbound.id("fighter"));
	public static final AttachmentType<EnemyState> ENEMY = AttachmentRegistry.create(Crystalbound.id("enemy"));
	public static final AttachmentType<Boolean> HEAVY_ARROW = AttachmentRegistry.create(Crystalbound.id("heavy_arrow"));

	/** The player slides on the ground and is as low as a swimmer. */
	public static final AttachmentType<Boolean> SLIDING = AttachmentRegistry.create(Crystalbound.id("sliding"), b -> b
			.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	/** Pulled down by a boss: cannot glide until it has touched the ground. */
	public static final AttachmentType<Boolean> GROUNDED = AttachmentRegistry.create(Crystalbound.id("grounded"), b -> b
			.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));

	/** What Lethewyn has taken from the screen of a player: 1 the health, 2 the skills. */
	public static final AttachmentType<Integer> LOST_SCREEN = AttachmentRegistry.create(Crystalbound.id("lost_screen"), b -> b
			.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	/** Where an arrow or another shot began its way. */
	public static final AttachmentType<net.minecraft.world.phys.Vec3> SHOT_FROM = AttachmentRegistry.create(Crystalbound.id("shot_from"));

	/** Game time from which Last Tide saves the player again. */
	public static final AttachmentType<Long> LAST_TIDE = AttachmentRegistry.create(Crystalbound.id("last_tide"), b -> b.persistent(Codec.LONG).copyOnDeath());

	/** On chunks whose biomes were chosen by the level of the place. Older ones keep the level of their biome. */
	public static final AttachmentType<Boolean> LEVEL_MAP = AttachmentRegistry.createPersistent(Crystalbound.id("level_map"), Codec.BOOL);

	/** What the player wears besides armour. The server sends it with the slots of the inventory. */
	public static final AttachmentType<List<ItemStack>> ACCESSORIES = AttachmentRegistry.create(Crystalbound.id("accessories"), b -> b
			.persistent(ItemStack.OPTIONAL_CODEC.listOf()).copyOnDeath());

	public static final AttachmentType<BossLuck> BOSS_LUCK = AttachmentRegistry.create(Crystalbound.id("boss_luck"), b -> b
			.persistent(BossLuck.CODEC).copyOnDeath());

	/** How far the player is in the story. */
	public static final AttachmentType<StoryProgress> STORY = AttachmentRegistry.create(Crystalbound.id("story"), b -> b
			.persistent(StoryProgress.CODEC).copyOnDeath().syncWith(ByteBufCodecs.fromCodec(StoryProgress.CODEC), AttachmentSyncPredicate.targetOnly()));

	/** On the Overworld. */
	public static final AttachmentType<StoryWorld> STORY_WORLD = AttachmentRegistry.createPersistent(Crystalbound.id("story_world"), StoryWorld.CODEC);

	/** On the Overworld: who is left in the camps of the cult. */
	public static final AttachmentType<Map<CampKey, CampState>> CAMPS = AttachmentRegistry.createPersistent(Crystalbound.id("camps"), CampState.CODEC);

	/** On all chunks with a part of an arena of the story. */
	public static final AttachmentType<ArenaSite> ARENA = AttachmentRegistry.create(Crystalbound.id("arena"), b -> b
			.persistent(ArenaSite.CODEC).syncWith(ByteBufCodecs.fromCodec(ArenaSite.CODEC), AttachmentSyncPredicate.all()));

	/** On all chunks with a part of a temple of the story or of a building in the Nether: its space, where nothing else is placed after it. */
	public static final AttachmentType<BoundingBox> TEMPLE = AttachmentRegistry.createPersistent(Crystalbound.id("temple"), BoundingBox.CODEC);

	/** On the Overworld: the arenas of beaten bosses. */
	public static final AttachmentType<Map<BlockPos, Cosmos.Rest>> ARENAS = AttachmentRegistry.createPersistent(Crystalbound.id("arenas"), Cosmos.Rest.CODEC);

	private ModAttachments() {
	}

	private static PlayerProgress progress(int version, int level, int experience, int recipePoints, int statPoints, List<Integer> stats, Set<String> packs, Set<String> known, SkillBook skills) {
		PlayerProgress progress = new PlayerProgress(level, experience, recipePoints, statPoints, stats, packs, known, skills);
		return version < PlayerProgress.VERSION ? progress.migrated(version) : progress;
	}

	/**
	 * Classes with attachments of their own. A world drops what it does not know while it is opened, so all of them have to be there
	 * before, and not only once somebody needs them.
	 */
	private static final List<String> OTHERS = List.of(
			"city.CityAttachments",
			"city.CityItems",
			"city.life.CityLife",
			"city.life.Crime",
			"city.life.NetProjectile",
			"city.life.Statues",
			"city.shop.Bank",
			"guild.Campsite",
			"guild.Guild",
			"guild.contract.Contracts",
			"guild.contract.Exams",
			"guild.contract.Quirks",
			"guild.contract.Sightings",
			"guild.contract.Standing",
			"guild.contract.Trials",
			"herald.Scenes",
			"nether.NetherPlaces",
			"nether.Upside",
			"pack.Backpacks",
			"place.PlaceState",
			"storage.Storage",
			"tier.Wins",
			"trophy.Graves",
			"trophy.Trophies",
			"village.Quests",
			"village.town.HamletNotes",
			"village.town.Hamlets",
			"village.town.Rumors",
			"waypoint.Waypoints");

	static void register() {
	}

	/** At the very end, because some of these classes need items. */
	static void registerOthers() {
		for (String name : OTHERS) {
			try {
				Class.forName("io.github.crystalbound." + name);
			} catch (ClassNotFoundException e) {
				throw new IllegalStateException(e);
			}
		}
	}
}
