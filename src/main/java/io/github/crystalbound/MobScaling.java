package io.github.crystalbound;

import io.github.crystalbound.boss.DragonBoss;
import io.github.crystalbound.core.DangerMath;
import io.github.crystalbound.core.WorldLevel;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;

/** Sets danger-based values once, when a mob first appears, and tells players about the danger around them. */
public final class MobScaling {
	private static final Map<UUID, Network.DangerPayload> LAST_SENT = new ConcurrentHashMap<>();

	private MobScaling() {
	}

	static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob mob && mob instanceof Enemy && !(mob instanceof EnderDragon) && !(mob instanceof WitherBoss) && !(mob instanceof DragonBoss)
					&& !mob.hasAttached(ModAttachments.DANGER)) {
				scale(mob, dangerAt(level, mob.blockPosition()));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 10) {
				server.getPlayerList().getPlayers().forEach(MobScaling::announce);
			}
		});
		ServerPlayerEvents.LEAVE.register(player -> LAST_SENT.remove(player.getUUID()));
	}

	/** The level of the creatures that appear here now. At night they are stronger than their place. */
	public static int dangerAt(ServerLevelAccessor level, BlockPos pos) {
		int place = PlaceLevel.at(level, pos);
		ServerLevel world = level.getLevel();
		boolean night = world.dimensionType().hasSkyLight() && !world.dimensionType().hasFixedTime() && world.isDarkOutside();
		if (!night || PlaceLevel.isCave(level, pos)) {
			return place;
		}
		return Math.min(place + DangerMath.DARK_BONUS, PlaceLevel.isVillage(level, pos) ? PlaceLevel.VILLAGE : WorldLevel.MAX);
	}

	public static void scale(LivingEntity mob, int danger) {
		mob.setAttached(ModAttachments.DANGER, danger);
		boost(mob, Attributes.MAX_HEALTH, DangerMath.health(danger) - 1);
		boost(mob, Attributes.ATTACK_DAMAGE, DangerMath.damage(danger) - 1);
		mob.setHealth(mob.getMaxHealth());
	}

	private static void boost(LivingEntity mob, Holder<Attribute> attribute, double amount) {
		AttributeInstance instance = mob.getAttribute(attribute);
		if (instance != null) {
			instance.addOrReplacePermanentModifier(new AttributeModifier(Crystalbound.id("danger"), amount,
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	private static void announce(ServerPlayer player) {
		Holder<Biome> biome = player.level().getBiome(player.blockPosition());
		String id = biome.unwrapKey().map(k -> k.identifier().toLanguageKey("biome")).orElse("biome.unknown");
		Network.DangerPayload now = new Network.DangerPayload(id, dangerAt(player.level(), player.blockPosition()));
		if (!now.equals(LAST_SENT.put(player.getUUID(), now))) {
			Network.send(player, now);
		}
	}
}
