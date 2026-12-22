package io.github.crystalbound;

import io.github.crystalbound.core.CatchMath;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.item.CaptureCrystalItem;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/** Catching, storing and calling companions. */
public final class Teams {
	/** Share of its health a resting companion regains per second. */
	private static final float REST_HEAL = 0.01F;

	private Teams() {
	}

	static void register() {
		ServerPlayerEvents.JOIN.register(Teams::storeSurplus);
		ServerPlayerEvents.LEAVE.register(Teams::recall);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				recall(player);
			}
		});
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> recall(player));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				server.getPlayerList().getPlayers().forEach(Teams::everySecond);
			}
		});
	}

	public static PalTeam get(ServerPlayer player) {
		return player.getAttachedOrElse(ModAttachments.TEAM, PalTeam.EMPTY);
	}

	private static void set(ServerPlayer player, PalTeam team) {
		if (!team.equals(get(player))) {
			player.setAttached(ModAttachments.TEAM, team);
		}
	}

	/** The companion in the world, or null. */
	public static PalEntity active(ServerPlayer player) {
		PalEntity pal = player.getAttached(ModAttachments.ACTIVE);
		return pal == null || pal.isRemoved() || !pal.isAlive() ? null : pal;
	}

	private static void everySecond(ServerPlayer player) {
		PalEntity active = active(player);
		PalTeam team = get(player);
		UUID activeId = active == null ? null : active.palId();
		for (PalData member : team.members()) {
			team = member.id().equals(activeId)
					? team.update(member.id(), m -> active.toData())
					: team.update(member.id(), m -> m.withHealth(m.health() + m.maxHealth() * REST_HEAL));
		}
		set(player, team);
	}

	/** Teams saved when there were more slots: the extra companions move into crystals. */
	private static void storeSurplus(ServerPlayer player) {
		PalTeam team = get(player);
		while (team.members().size() > PalTeam.SIZE) {
			int last = team.members().size() - 1;
			PalData data = team.members().get(last);
			team = team.remove(last);
			set(player, team);
			give(player, new ItemStack(ModItems.CATCH_CRYSTAL), data);
		}
	}

	/** Returns false if the team is full. */
	public static boolean join(ServerPlayer player, PalData data) {
		PalTeam team = get(player);
		if (team.full()) {
			return false;
		}
		set(player, team.add(data));
		return true;
	}

	public static double catchChance(ServerPlayer player, PalEntity pal, double crystalBonus) {
		double playerBonus = Progression.get(player).bonus(PlayerStat.CATCH_POWER) + (pal.isBaited() ? PalEntity.BAIT_BONUS : 0);
		return CatchMath.chance(pal.species().catchRate(), pal.getHealth(), pal.getMaxHealth(), crystalBonus, playerBonus);
	}

	/** Returns whether the crystal was used up. */
	public static boolean tryCatch(ServerPlayer player, PalEntity pal, ItemStack crystal, double crystalBonus) {
		if (!pal.isAlive() || !CatchMath.levelAllowed(Progression.get(player).level(), pal.palLevel())) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.too_strong"));
			return false;
		}
		ServerLevel level = player.level();
		double chance = catchChance(player, pal, crystalBonus);
		int percent = (int) Math.round(chance * 100);
		if (level.getRandom().nextDouble() >= chance) {
			level.sendParticles(ParticleTypes.SMOKE, pal.getX(), pal.getY(0.5), pal.getZ(), 15, 0.3, 0.3, 0.3, 0.02);
			player.sendOverlayMessage(Component.translatable("message.crystalbound.broke_free", pal.getName(), percent));
			pal.setLastHurtByMob(player);
			return true;
		}
		catchPal(player, pal, crystal);
		return true;
	}

	public static void catchPal(ServerPlayer player, PalEntity pal, ItemStack crystal) {
		ServerLevel level = player.level();
		PalData data = pal.toData();
		level.sendParticles(ParticleTypes.END_ROD, pal.getX(), pal.getY(0.5), pal.getZ(), 25, 0.3, 0.3, 0.3, 0.05);
		level.playSound(null, pal.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.5F, 1);
		pal.discard();
		if (join(player, data)) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.caught", data.displayName()));
		} else {
			give(player, crystal, data);
			player.sendOverlayMessage(Component.translatable("message.crystalbound.caught_in_crystal", data.displayName()));
		}
		PlayerProgress progress = Progression.get(player);
		boolean isNew = !progress.caughtSpecies().contains(data.species());
		Progression.set(player, progress.withCaught(data.species()));
		Progression.addExperience(player, isNew ? Progression.NEW_SPECIES_XP : Progression.CATCH_XP);
	}

	private static void give(ServerPlayer player, ItemStack crystal, PalData data) {
		ItemStack filled = crystal.copyWithCount(1);
		filled.set(ModItems.STORED_PAL, data);
		if (!player.getInventory().add(filled)) {
			player.drop(filled, false);
		}
	}

	public static void toggle(ServerPlayer player) {
		if (active(player) != null) {
			recall(player);
		} else {
			summon(player);
		}
	}

	public static void select(ServerPlayer player, int slot) {
		if (slot >= 0 && slot < get(player).members().size()) {
			set(player, get(player).select(slot));
		}
	}

	public static void selectNext(ServerPlayer player) {
		PalTeam team = get(player);
		if (!team.members().isEmpty()) {
			select(player, (team.selected() + 1) % team.members().size());
		}
	}

	private static void summon(ServerPlayer player) {
		PalTeam team = get(player);
		if (team.members().isEmpty()) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.team_empty"));
			return;
		}
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		PalData data = team.members().get(team.selected());
		if (!data.ready()) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.resting", data.displayName()));
			return;
		}
		ServerLevel level = player.level();
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Crystalbound.id(data.species()));
		Entity entity = type.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (!(entity instanceof PalEntity pal)) {
			return;
		}
		pal.loadData(data);
		pal.tame(player);
		pal.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
		level.addFreshEntity(pal);
		pal.tryToTeleportToOwner();
		level.sendParticles(ParticleTypes.END_ROD, pal.getX(), pal.getY(0.5), pal.getZ(), 15, 0.3, 0.3, 0.3, 0.03);
		player.setAttached(ModAttachments.ACTIVE, pal);
	}

	public static void recall(ServerPlayer player) {
		PalEntity pal = active(player);
		if (pal != null) {
			set(player, get(player).update(pal.palId(), m -> pal.toData()));
			pal.discard();
		}
		player.removeAttached(ModAttachments.ACTIVE);
	}

	public static void fainted(ServerPlayer player, PalEntity pal) {
		set(player, get(player).update(pal.palId(), m -> pal.toData().withHealth(0)));
	}

	/** Moves a team member into an empty crystal from the inventory. */
	public static void store(ServerPlayer player, int slot) {
		PalTeam team = get(player);
		if (slot < 0 || slot >= team.members().size()) {
			return;
		}
		PalEntity active = active(player);
		if (active != null && active.palId().equals(team.members().get(slot).id())) {
			recall(player);
			team = get(player);
		}
		for (ItemStack stack : player.getInventory()) {
			if (stack.getItem() instanceof CaptureCrystalItem && !stack.has(ModItems.STORED_PAL)) {
				ItemStack one = stack.split(1);
				PalData data = team.members().get(slot);
				set(player, team.remove(slot));
				give(player, one, data);
				return;
			}
		}
		player.sendOverlayMessage(Component.translatable("message.crystalbound.no_empty_crystal"));
	}
}
