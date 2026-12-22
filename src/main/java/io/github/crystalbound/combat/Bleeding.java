package io.github.crystalbound.combat;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.gear.RealmEffectsE;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** The wound of the node Bleed: half a hit more, over four seconds. */
final class Bleeding {
	private static final int TICKS = 80;
	private static final int STEP = 20;

	private Bleeding() {
	}

	static void start(ServerPlayer player, LivingEntity victim) {
		if (victim instanceof Mob mob && mob.isAlive()) {
			EnemyState state = Combat.enemy(mob);
			state.bleeding = TICKS * RealmEffectsE.bleeding(player);
			state.wound = player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.5 * STEP / TICKS;
			state.woundedBy = player;
		}
	}

	static void tick(Mob mob, EnemyState state) {
		if (state.bleeding <= 0 || --state.bleeding % STEP != 0) {
			return;
		}
		ServerLevel level = (ServerLevel) mob.level();
		level.sendParticles(new DustParticleOptions(0xA01818, 1), mob.getX(), mob.getY(0.6), mob.getZ(), 8, 0.2, 0.2, 0.2, 0);
		// Straight to its health, so that it does not protect from the next hit.
		if (mob.getHealth() > state.wound) {
			mob.setHealth((float) (mob.getHealth() - state.wound));
		} else {
			state.bleeding = 0;
			mob.invulnerableTime = 0;
			Fighter fighter = Combat.fighter(state.woundedBy);
			fighter.spell = io.github.crystalbound.core.Element.NEUTRAL;
			try {
				mob.hurtServer(level, mob.damageSources().indirectMagic(state.woundedBy, state.woundedBy), mob.getMaxHealth());
			} finally {
				fighter.spell = null;
			}
		}
		if (mob.isAlive()) {
			mob.setAttached(ModAttachments.POSTURE, state.shown());
		}
	}
}
