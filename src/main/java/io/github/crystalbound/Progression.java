package io.github.crystalbound;

import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.core.DangerMath;
import io.github.crystalbound.core.Leveling;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.core.RecipePack;
import io.github.crystalbound.cult.Cultist;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.skill.Passives;
import io.github.crystalbound.village.Quests;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.state.BlockState;

/** Player level, points and stats. */
public final class Progression {
	/** For logs and ores. Twenty logs are the second level, which has the recipes for wood. */
	public static final int BLOCK_XP = 2;
	public static final int STONE_XP = 1;
	public static final int KILL_XP = 10;

	private Progression() {
	}

	static void register() {
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (player instanceof ServerPlayer serverPlayer && !serverPlayer.isCreative() && isGathering(state)) {
				addExperience(serverPlayer, state.is(BlockTags.BASE_STONE_OVERWORLD) ? STONE_XP : BLOCK_XP);
			}
		});
		// Burn damage has no attacker, so fall back to whoever hurt the victim last.
		ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) ->
				onKill(source.getEntity() != null ? source.getEntity() : victim.getKillCredit(), victim));
		ServerPlayerEvents.JOIN.register(player -> {
			applyStats(player);
			learnFree(player);
			Network.sendPacks(player);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register(ModAttachments.RESPAWNED, (oldPlayer, newPlayer, alive) -> {
			applyStats(newPlayer);
			if (!alive) {
				newPlayer.setHealth(newPlayer.getMaxHealth());
			}
		});
	}

	private static boolean isGathering(BlockState state) {
		return state.is(BlockTags.LOGS) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(ConventionalBlockTags.ORES);
	}

	private static void onKill(Entity killer, LivingEntity victim) {
		// Bosses reward everybody in the fight on their own.
		if (victim instanceof Boss || !(victim instanceof Enemy)) {
			return;
		}
		int danger = victim instanceof PalEntity pal ? pal.palLevel() : victim.getAttachedOrElse(ModAttachments.DANGER, 0);
		int xp = (int) Math.round(KILL_XP * DangerMath.experience(danger));
		if (killer instanceof ServerPlayer player) {
			addExperience(player, xp);
			Quests.killed(player, victim);
			if (victim instanceof PalEntity pal && !(victim instanceof Cultist) && !get(player).knownSpecies().contains(pal.speciesId())) {
				set(player, get(player).withKnown(pal.speciesId()));
				addExperience(player, Leveling.newSpecies(danger));
				RecipeLock.awardDish(player, pal);
			}
		}
	}

	public static PlayerProgress get(ServerPlayer player) {
		return player.getAttachedOrElse(ModAttachments.PROGRESS, PlayerProgress.EMPTY);
	}

	public static void set(ServerPlayer player, PlayerProgress progress) {
		player.setAttached(ModAttachments.PROGRESS, progress);
	}

	public static void addExperience(ServerPlayer player, int amount) {
		PlayerProgress before = get(player);
		PlayerProgress after = before.addExperience(GearEffects.experience(player, amount));
		set(player, after);
		if (after.level() > before.level()) {
			player.sendSystemMessage(Component.translatable("message.crystalbound.level_up", after.level(),
					(after.level() - before.level()) * PlayerProgress.POINTS_PER_LEVEL));
			player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
		}
	}

	/** What costs nothing at level 1 is known from the start. */
	static void learnFree(ServerPlayer player) {
		ModData.packs().stream().filter(pack -> pack.cost() == 0 && pack.level() <= 1).forEach(pack -> learn(player, pack.id()));
	}

	/** From a Recipe Scroll, at any level and without points. Returns whether it was new. */
	public static boolean learn(ServerPlayer player, String packId) {
		for (RecipePack pack : ModData.packs()) {
			if (pack.id().equals(packId) && !get(player).packs().contains(packId)) {
				set(player, get(player).withPack(packId));
				RecipeLock.awardPack(player, pack);
				return true;
			}
		}
		return false;
	}

	public static void buy(ServerPlayer player, String packId) {
		for (RecipePack pack : ModData.packs()) {
			if (pack.id().equals(packId)) {
				PlayerProgress before = get(player);
				PlayerProgress after = before.buy(pack);
				if (after != before) {
					set(player, after);
					RecipeLock.awardPack(player, pack);
				}
				return;
			}
		}
	}

	public static void spend(ServerPlayer player, String statId) {
		for (PlayerStat stat : PlayerStat.values()) {
			if (stat.id().equals(statId)) {
				set(player, get(player).spend(stat));
				applyStats(player);
			}
		}
	}

	public static void applyStats(ServerPlayer player) {
		PlayerProgress progress = get(player);
		modify(player, Attributes.MAX_HEALTH, PlayerStat.HEALTH, progress, Operation.ADD_VALUE);
		modify(player, Attributes.ATTACK_DAMAGE, PlayerStat.ATTACK, progress, Operation.ADD_MULTIPLIED_TOTAL);
		modify(player, Attributes.MOVEMENT_SPEED, PlayerStat.SPEED, progress, Operation.ADD_MULTIPLIED_BASE);
		modify(player, Attributes.BLOCK_BREAK_SPEED, PlayerStat.WORK_SPEED, progress, Operation.ADD_MULTIPLIED_BASE);
		Passives.applyAttributes(player);
		player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
	}

	// Permanent, so a player logging in with bonus hearts keeps them filled.
	private static void modify(ServerPlayer player, Holder<Attribute> attribute, PlayerStat stat, PlayerProgress progress, Operation operation) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance != null) {
			instance.addOrReplacePermanentModifier(new AttributeModifier(Crystalbound.id("stat_" + stat.id()), progress.bonus(stat), operation));
		}
	}
}
