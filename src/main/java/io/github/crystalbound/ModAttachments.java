package io.github.crystalbound;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.entity.PalEntity;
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
			Codec.INT.fieldOf("level").forGetter(PlayerProgress::level),
			Codec.INT.fieldOf("experience").forGetter(PlayerProgress::experience),
			Codec.INT.fieldOf("recipe_points").forGetter(PlayerProgress::recipePoints),
			Codec.INT.fieldOf("stat_points").forGetter(PlayerProgress::statPoints),
			Codec.INT.listOf().fieldOf("stats").forGetter(PlayerProgress::stats),
			STRINGS.fieldOf("packs").forGetter(PlayerProgress::packs),
			STRINGS.fieldOf("caught_species").forGetter(PlayerProgress::caughtSpecies)).apply(i, PlayerProgress::new));

	public static final AttachmentType<PlayerProgress> PROGRESS = AttachmentRegistry.create(Crystalbound.id("progress"), b -> b
			.initializer(() -> PlayerProgress.EMPTY).persistent(PROGRESS_CODEC).copyOnDeath()
			.syncWith(ByteBufCodecs.fromCodec(PROGRESS_CODEC), AttachmentSyncPredicate.targetOnly()));

	public static final AttachmentType<PalTeam> TEAM = AttachmentRegistry.create(Crystalbound.id("team"), b -> b
			.initializer(() -> PalTeam.EMPTY).persistent(PalTeam.CODEC).copyOnDeath()
			.syncWith(ByteBufCodecs.fromCodec(PalTeam.CODEC), AttachmentSyncPredicate.targetOnly()));

	/** The companion currently in the world. Never saved: the team entry is the saved copy. */
	public static final AttachmentType<PalEntity> ACTIVE = AttachmentRegistry.create(Crystalbound.id("active"));

	/** Danger level a mob was scaled to when it first appeared. */
	public static final AttachmentType<Integer> DANGER = AttachmentRegistry.create(Crystalbound.id("danger"), b -> b
			.persistent(Codec.INT).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

	/** Recipe packs known to the players who opened this furnace or crafter. */
	public static final AttachmentType<Set<String>> OPERATOR_PACKS =
			AttachmentRegistry.createPersistent(Crystalbound.id("operator_packs"), STRINGS);

	/** On chunks whose biomes were chosen by the level of the place. Older ones keep the level of their biome. */
	public static final AttachmentType<Boolean> LEVEL_MAP = AttachmentRegistry.createPersistent(Crystalbound.id("level_map"), Codec.BOOL);

	private ModAttachments() {
	}

	static void register() {
	}
}
