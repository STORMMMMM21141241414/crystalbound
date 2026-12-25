package io.github.crystalbound.gear;

import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.skill.Abilities;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Effects of the gear from Giant's Garden, Cloudstep Peaks and Abyss Gardens. */
public final class RealmEffectsD {
	private static final int TRIUMPH = 160;
	private static final double LURE = 96;
	/** When each player last won with the Tyrant Sword. */
	private static final Map<ServerPlayer, Integer> TRIUMPHS = new WeakHashMap<>();

	private RealmEffectsD() {
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.05);
	}

	/** Twice a second. */
	static void tick(ServerPlayer player, String set) {
		GearEffects.modify(player, "giants_thimble", Accessories.wears(player, "giants_thimble") ? "giants_thimble" : "", Attributes.MAX_HEALTH, Math.round(8 * Accessories.power(player, "giants_thimble")), Operation.ADD_VALUE);
		if (set.equals("abyssal")) {
			player.setAirSupply(player.getMaxAirSupply());
		}
	}

	static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, Element element, boolean third, boolean heavy, boolean melee) {
		if (melee && !heavy && Gear.is(weapon, "needle_spear")) {
			// A heavy stab goes through all of them anyway.
			Vec3 from = victim.position();
			Vec3 way = from.subtract(player.position()).multiply(1, 0, 1).normalize();
			Vec3 at = victim.getBoundingBox().getCenter();
			for (double t = 0; t < 4; t += 0.4) {
				burst(player, at.add(way.scale(t)), ParticleTypes.CRIT, 1, 0.02);
			}
			Abilities.around(player, at, 5).stream().filter(e -> e != victim && behind(e.position().subtract(from), way, e.getBbWidth())).sorted(Comparator.comparingDouble(victim::distanceToSqr)).limit(2)
					.forEach(enemy -> Abilities.hurt(player, enemy, element, 0.7, 10));
		} else if (third && Gear.is(weapon, "coral_saber")) {
			victim.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1), player);
			burst(player, victim.getBoundingBox().getCenter(), ParticleTypes.BUBBLE_POP, 20, 0.4);
			player.level().playSound(null, victim, SoundEvents.PUFFER_FISH_STING, SoundSource.PLAYERS, 1, 1);
		}
	}

	private static boolean behind(Vec3 to, Vec3 way, double wide) {
		double along = to.dot(way);
		return along > 0 && along < 4.5 && Math.abs(to.x * way.z - to.z * way.x) < 0.7 + wide / 2 && Math.abs(to.y) < 2.5;
	}

	static void defeated(ServerPlayer player) {
		if (Gear.is(player.getMainHandItem(), "tyrant_sword")) {
			TRIUMPHS.put(player, player.tickCount);
			burst(player, player.position().add(0, 1.2, 0), ParticleTypes.WAX_ON, 24, 0.6);
			player.level().playSound(null, player, SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.4F, 1.6F);
		}
	}

	/** Damage to this enemy compared to usual. */
	static double factor(ServerPlayer player, LivingEntity victim) {
		double factor = 1;
		ItemStack weapon = player.getMainHandItem();
		Integer won = TRIUMPHS.get(player);
		if (won != null && player.tickCount >= won && player.tickCount - won < TRIUMPH && Gear.is(weapon, "tyrant_sword")) {
			factor *= 1.15;
		}
		if (Gear.is(weapon, "skybow")) {
			factor *= 1 + 0.4 * Math.clamp((player.distanceTo(victim) - 10) / 30, 0, 1);
		}
		if (player.getY() - victim.getY() >= 1) {
			factor *= 1 + 0.1 * Accessories.power(player, "summit_medal");
		}
		return factor;
	}

	static double posture(String set) {
		return set.equals("garden") ? 0.8 : 1;
	}

	/** How far the heavy stab of a spear reaches. */
	public static double lunge(ServerPlayer player, double usual) {
		return Gear.is(player.getMainHandItem(), "nimbus_pole") ? usual + 3 : usual;
	}

	/** Ticks a wall run lasts longer. Asked by the client. */
	public static int wallRun(Player player) {
		return Gear.fullSet(player).equals("cloudstep") ? 40 : 0;
	}

	/** Whether the bolts of this player circle around them first. */
	public static boolean circles(ServerPlayer player) {
		return Gear.is(player.getMainHandItem(), "bridal_staff");
	}

	/** How often an Alpha appears here compared to usual. */
	public static double alphas(ServerLevel level, BlockPos pos) {
		return level.players().stream().anyMatch(p -> !p.isSpectator() && p.blockPosition().closerThan(pos, LURE) && Accessories.wears(p, "abyss_lure")) ? 2.5 : 1;
	}
}
