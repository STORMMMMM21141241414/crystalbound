package io.github.crystalbound.skill;

import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.combat.Fighter;
import io.github.crystalbound.core.Element;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** While it burns, every blow sends a slash of fire ahead. */
public final class Sunblade {
	static final int TICKS = 240;
	/** Between two slashes, however fast the player clicks. */
	private static final int PAUSE = 9;

	private Sunblade() {
	}

	public static void swing(ServerPlayer player) {
		Fighter fighter = Combat.fighter(player);
		if (fighter.sunblade <= player.tickCount || player.tickCount < fighter.nextSlash) {
			return;
		}
		fighter.nextSlash = player.tickCount + PAUSE;
		Vec3 start = player.getEyePosition().add(0, -0.4, 0);
		Vec3 way = player.getLookAngle();
		Vec3 side = Abilities.forward(player).yRot((float) Math.PI / 2);
		List<LivingEntity> struck = new ArrayList<>();
		Zones.add(age -> {
			Vec3 at = start.add(way.scale(1.5 + age * 1.3));
			for (double s = -1.5; s <= 1.5; s += 0.25) {
				// Bent like a sickle.
				Vec3 p = at.add(side.scale(s)).subtract(way.scale(s * s * 0.35));
				player.level().sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.005);
			}
			for (LivingEntity e : Abilities.around(player, at, 1.6)) {
				if (!struck.contains(e)) {
					struck.add(e);
					if (Abilities.hurt(player, e, Element.FIRE, 0.8, 10)) {
						e.igniteForSeconds(4);
					}
				}
			}
			return age < 9;
		});
		Abilities.sound(player, SoundEvents.FIRECHARGE_USE, 0.6, 1.5);
	}
}
