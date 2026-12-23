package io.github.crystalbound.combat;

import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Skill;
import java.util.EnumMap;
import java.util.Map;

/** What the server remembers about a player in a fight. */
public final class Fighter {
	/** Hits of the running combo. */
	public int combo;
	public int lastHit = -1000;
	public int lastCast = -1000;
	/** Whether the blow on its way has the full strength of the weapon. */
	public boolean full;
	/** Set while a heavy hit is dealt. */
	public boolean heavy;
	public int chargeStart = -1000;

	/** Element of an ability while it hits, else null. */
	public Element spell;
	/** Element used last, for the infusion. */
	public Element lastElement;
	/** Element the weapon has taken on, and until when. */
	public Element infused;
	public int infusedUntil;
	public int dodgedAt = -1000;
	public boolean dodgeRewarded;
	public int slidAt = -1000;
	public int secondWind = -10000;
	public int healing;
	int hiddenUntil;
	/** Damage of the last hit it took. */
	float lastTaken;
	/** Set while a blow reaches more than one enemy. */
	boolean cleaving;
	/** Whether that blow ends a combo. */
	boolean finishing;
	public double armor;
	public int sunblade;
	public int nextSlash;
	public final Map<Skill, Integer> ready = new EnumMap<>(Skill.class);
	/** The last skill that hurts enemies. */
	public Skill lastSkill;
	/** An ability the player cannot remember, and until when. */
	public Skill forgotten;
	public int forgottenUntil;
	/** Tick at which the screen is whole again. */
	public int screenUntil;

	/** Set while somebody who fights for the player hits, like the ghosts of the Ferry Staff. */
	public boolean ghost;

	/** Damage kept in the Slag Bulwark, and when the Ivory Wall and the Temple Gate were used last. */
	public double slag;
	public int ivory = -10000;
	public int temple = -10000;

	/** Hits of the Candlebrand that still burn. */
	public int candle;
	/** When the Foamlance has left its last wave. */
	public int foam = -1;
	/** Whether the Foldblade is short. */
	public boolean folded;
	/** Whom the Grasping Spear pulls as soon as the stab is over. */
	public final java.util.List<net.minecraft.world.entity.LivingEntity> pulled = new java.util.ArrayList<>();

	/** When a Terracotta Set last kept fire from the ground away, and when a lunge with the Dunebreaker began. */
	public int groundFire = -1000;
	public int ducking = -1000;

	/** Hits of the Slumber Staff since somebody fell asleep, and when the bubble of the Bubbleguard Set burst, 0 if it is there. */
	public int dreams;
	public int bubble;

	public double posture = CombatMath.MAX_POSTURE;
	public int lastBlock = -1000;
	public boolean raised;
	public int raisedAt = -1000;
	public int loweredAt = -1000;
	/** Whether raising the shield this time can be perfect. */
	public boolean fresh;

	public Skill forgotten(int now) {
		return now < forgottenUntil ? forgotten : null;
	}
}
