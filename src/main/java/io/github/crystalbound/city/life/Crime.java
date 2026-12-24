package io.github.crystalbound.city.life;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.story.StoryText;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/**
 * Whoever hits somebody in a city is wanted there: the horn sounds, guards come and shops close. After a kill all guards hunt them, and no caravan takes them anywhere.
 * It ends with a fine at the gate or with death, and after a mere blow also with twenty minutes away from the city.
 */
public record Crime(boolean killed, int away) {
	public static final int HIT_FINE = 10;
	public static final int KILL_FINE = 40;
	/** Ticks outside the walls until a blow is forgotten. */
	public static final int FORGOTTEN = 20 * 60 * 20;
	/** Nobody attacks somebody who has come to the captain at the gate to pay. */
	private static final double TRUCE = 9;

	private static final Codec<Crime> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.BOOL.fieldOf("killed").forGetter(Crime::killed),
			Codec.INT.fieldOf("away").forGetter(Crime::away)).apply(i, Crime::new));
	private static final Codec<Map<City, Crime>> ALL = Codec.unboundedMap(City.CODEC, CODEC);
	/** Not kept after death, that settles it. */
	public static final AttachmentType<Map<City, Crime>> CRIMES = AttachmentRegistry.create(Crystalbound.id("crimes"), b -> b.persistent(ALL)
			.syncWith(ByteBufCodecs.fromCodec(ALL), AttachmentSyncPredicate.targetOnly()));

	private record Blow(int victim, long time) {
	}

	/** Whom every player swung at last. */
	private static final Map<UUID, Blow> BLOWS = new HashMap<>();

	public static void register() {
		AttackEntityCallback.EVENT.register((player, level, hand, victim, hit) -> {
			if (player instanceof ServerPlayer && victim instanceof CityPerson) {
				BLOWS.put(player.getUUID(), new Blow(victim.getId(), level.getGameTime()));
			}
			return InteractionResult.PASS;
		});
	}

	static void forget() {
		BLOWS.clear();
	}

	/** Whether this very player just swung at this very victim. */
	static boolean aimed(ServerPlayer player, Entity victim) {
		Blow blow = BLOWS.get(player.getUUID());
		return blow != null && blow.victim == victim.getId() && player.level().getGameTime() - blow.time <= 1;
	}

	/** What this player has done in this city, or null. */
	public static Crime of(ServerPlayer player, City city) {
		return player.getAttachedOrElse(CRIMES, Map.of()).get(city);
	}

	/** Whether the caravans of all cities refuse this player. */
	public static boolean isMurderer(ServerPlayer player) {
		return player.getAttachedOrElse(CRIMES, Map.of()).values().stream().anyMatch(Crime::killed);
	}

	private static void set(ServerPlayer player, City city, Crime crime) {
		Map<City, Crime> all = new HashMap<>(player.getAttachedOrElse(CRIMES, Map.of()));
		if (crime == null) {
			all.remove(city);
		} else {
			all.put(city, crime);
		}
		player.setAttached(CRIMES, Map.copyOf(all));
	}

	public int fine() {
		return killed ? KILL_FINE : HIT_FINE;
	}

	/** Whether this guard goes after this player now. Archers only shoot at those who have killed. */
	static boolean hunts(ServerPlayer player, CityGuard guard) {
		Crime crime = of(player, guard.city());
		if (crime == null || guard.job() == Job.ARCHER && !crime.killed) {
			return false;
		}
		CitySite site = Cities.site(guard.city());
		if (site == null || site.distance(player.getX(), player.getZ()) > CitySite.WALLS + 24) {
			return false;
		}
		BlockPos gate = CityLife.captain(guard.city());
		return gate == null || gate.distToCenterSqr(player.position()) > TRUCE * TRUCE;
	}

	static void hit(ServerPlayer player, CityPerson victim) {
		commit(player, victim, false);
	}

	static void killed(ServerPlayer player, CityPerson victim) {
		commit(player, victim, true);
	}

	private static void commit(ServerPlayer player, CityPerson victim, boolean kill) {
		if (player.isCreative()) {
			return;
		}
		City city = victim.city();
		Crime before = of(player, city);
		boolean worse = before == null || kill && !before.killed;
		set(player, city, new Crime(kill || before != null && before.killed, 0));
		ServerLevel level = player.level();
		if (worse) {
			level.playSound(null, victim.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 40, kill ? 0.8F : 1);
			StoryText.show(List.of(player), StoryText.Kind.PLACE, 0xE0503C, Component.translatable("screen.crystalbound.wanted", Component.translatable("city.crystalbound." + city.id)),
					Component.translatable("screen.crystalbound.wanted." + (kill ? "kill" : "hit")));
			CityLife.alarm(level, city, player);
		}
		level.getEntitiesOfClass(CityPerson.class, AABB.ofSize(victim.position(), 32, 16, 32)).forEach(CityPerson::frighten);
	}

	/** The captain at the gate has taken the fine. */
	public static void settle(ServerPlayer player, City city) {
		set(player, city, null);
		player.sendSystemMessage(Component.translatable("message.crystalbound.city.settled", Component.translatable("city.crystalbound." + city.id)));
		player.level().getEntitiesOfClass(CityGuard.class, player.getBoundingBox().inflate(120), guard -> guard.getTarget() == player).forEach(guard -> guard.setTarget(null));
	}

	/** Once a second: counts the time away from the city. */
	static void tick(ServerPlayer player) {
		Map<City, Crime> all = player.getAttachedOrElse(CRIMES, Map.of());
		for (Map.Entry<City, Crime> entry : all.entrySet()) {
			Crime crime = entry.getValue();
			CitySite site = Cities.site(entry.getKey());
			boolean inside = site != null && Cities.near(player.level(), player.getX(), player.getZ(), 0) == site;
			if (crime.killed || inside && crime.away == 0) {
				continue;
			}
			int away = inside ? 0 : crime.away + 20;
			set(player, entry.getKey(), away >= FORGOTTEN ? null : new Crime(false, away));
			if (away >= FORGOTTEN) {
				player.sendSystemMessage(Component.translatable("message.crystalbound.city.forgotten", Component.translatable("city.crystalbound." + entry.getKey().id)));
			}
		}
	}
}
