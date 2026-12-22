package io.github.crystalbound;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.combat.EnemyState;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.core.PlayerProgress;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ModAttachments {
	private static final Codec<Set<String>> STRINGS = Codec.STRING.listOf().xmap(LinkedHashSet::new, List::copyOf);

	private static final Codec<PlayerProgress> PROGRESS_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("version", 0).forGetter(p -> PlayerProgress.VERSION),
			Codec.INT.fieldOf("level").forGetter(PlayerProgress::level),
			Codec.INT.fieldOf("experience").forGetter(PlayerProgress::experience),
			Codec.INT.fieldOf("recipe_points").forGetter(PlayerProgress::recipePoints),
			Codec.INT.fieldOf("stat_points").forGetter(PlayerProgress::statPoints),
			Codec.INT.listOf().fieldOf("stats").forGetter(PlayerProgress::stats),
			STRINGS.fieldOf("packs").forGetter(PlayerProgress::packs),
			STRINGS.fieldOf("caught_species").forGetter(PlayerProgress::knownSpecies)).apply(i, ModAttachments::progress));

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

	private ModAttachments() {
	}

	private static PlayerProgress progress(int version, int level, int experience, int recipePoints, int statPoints, List<Integer> stats, Set<String> packs, Set<String> known) {
		PlayerProgress progress = new PlayerProgress(level, experience, recipePoints, statPoints, stats, packs, known);
		return version < PlayerProgress.VERSION ? progress.migrated() : progress;
	}

	static void register() {
	}
}
