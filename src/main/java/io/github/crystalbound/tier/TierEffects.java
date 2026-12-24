package io.github.crystalbound.tier;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.WeaponKind;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.skill.Abilities;
import io.github.crystalbound.skill.Zones;
import io.github.crystalbound.trophy.TrophyEffects;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a tier does besides the numbers: particles of a strike, and the new move of everything Legendary. */
public final class TierEffects {
	static final SoundEvent CHIME = ModSounds.LEGEND_DROP;
	private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
	private static final int BURST_REST = 60;
	private static final int HEAL_REST = 1800;
	/** Below this share of its health a Legendary accessory helps. */
	private static final float WEAK = 0.3F;
	private static final float HEALED = 6;

	/** When each thing has happened last, in ticks of the player. */
	private static final class State {
		int move = -100;
		int strike = -100;
		int burst = -BURST_REST;
		int healed = -HEAL_REST;
	}

	private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

	private TierEffects() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(player -> {
			if (player.tickCount % 10 == 0) {
				health(player);
			}
		}));
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (entity instanceof ServerPlayer player) {
				rescue(player);
			}
		});
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			// One that comes back with its chunk is older.
			if (entity instanceof ItemEntity item && item.getAge() == 0 && Tier.of(item.getItem()) == Tier.LEGENDARY) {
				level.playSound(null, item, ModSounds.LEGEND_DROP, SoundSource.PLAYERS, 1, 1);
			}
		});
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	static ParticleOptions dust(Tier tier, float size) {
		return new DustParticleOptions(tier.color, size);
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread, double speed) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	private static void sound(ServerPlayer player, Vec3 at, SoundEvent sound, float volume, float pitch) {
		player.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	// ---- numbers of accessories ----
	/** Health points an accessory gives at this tier, if its effect cannot grow. */
	public static int health(ItemStack accessory) {
		return Accessories.grows(accessory) ? 0 : switch (Tier.of(accessory)) {
			case COMMON -> 0;
			case RARE -> 1;
			case EPIC -> 2;
			case LEGENDARY -> 4;
		};
	}

	private static void health(ServerPlayer player) {
		int more = 0;
		for (int i = 0; i < Accessories.SLOTS; i++) {
			more += health(Accessories.get(player, i));
		}
		var attribute = player.getAttribute(Attributes.MAX_HEALTH);
		var id = Crystalbound.id("tier_health");
		if (more > 0) {
			attribute.addOrUpdateTransientModifier(new AttributeModifier(id, more, AttributeModifier.Operation.ADD_VALUE));
		} else if (attribute.hasModifier(id)) {
			attribute.removeModifier(id);
			player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
		}
	}

	// ---- strikes ----
	/** After a full hit with a weapon. */
	public static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, boolean heavy, boolean melee) {
		Tier tier = Tier.of(weapon);
		Vec3 at = victim.getBoundingBox().getCenter();
		if (tier.atLeast(Tier.EPIC)) {
			burst(player, at, dust(tier, 1.1F), 14, 0.3, 0);
			burst(player, at, tier == Tier.EPIC ? ParticleTypes.WITCH : ParticleTypes.END_ROD, 8, 0.25, 0.08);
		}
		if (tier != Tier.LEGENDARY) {
			return;
		}
		State state = state(player);
		if (state.strike != player.tickCount) {
			// Once for a sweep, however many it hits.
			state.strike = player.tickCount;
			sound(player, at, ModSounds.LEGEND_STRIKE, 0.5F, 1);
		}
		var kind = weapon.get(io.github.crystalbound.ModComponents.WEAPON);
		if (heavy && !melee && kind != null && player.tickCount - state.move > 10) {
			state.move = player.tickCount;
			if (kind.kind() == WeaponKind.BOW) {
				rain(player, at);
			} else if (kind.kind() == WeaponKind.STAFF) {
				sparks(player, at, victim);
			}
		}
	}

	/** After a heavy hit with a sword or spear, whether it has hit somebody or not. */
	public static void released(ServerPlayer player, WeaponKind kind) {
		if (Tier.of(player.getMainHandItem()) == Tier.LEGENDARY) {
			if (kind == WeaponKind.SWORD) {
				crescent(player);
			} else if (kind == WeaponKind.SPEAR) {
				pillars(player);
			}
		}
	}

	/** Sword: a crescent of light flies ahead through everybody. */
	private static void crescent(ServerPlayer player) {
		// Looking down a little must not send it into the ground.
		Vec3 way = Vec3.directionFromRotation(player.getXRot() > 0 && player.onGround() ? Math.max(0, player.getXRot() - 35) : player.getXRot(), player.getYRot());
		Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90);
		Vec3 start = player.position().add(0, player.getEyeHeight() * 0.65, 0);
		Element element = Combat.element(player);
		Set<Integer> hit = new HashSet<>();
		sound(player, start, ModSounds.LEGEND_MOVE, 0.8F, 1.3F);
		Zones.add(age -> {
			Vec3 middle = start.add(way.scale(1.5 + age * 0.9));
			for (double a = -1; a <= 1; a += 0.1) {
				Vec3 at = middle.add(side.scale(a * 2)).add(way.scale(-a * a * 1.1));
				burst(player, at, dust(Tier.LEGENDARY, 1.4F), 1, 0.03, 0);
				if (Math.abs(a) < 0.75) {
					burst(player, at.add(way.scale(-0.3)), ParticleTypes.END_ROD, 1, 0.02, 0);
				}
			}
			for (LivingEntity enemy : Abilities.around(player, middle, 2)) {
				if (hit.add(enemy.getId())) {
					Abilities.hurt(player, enemy, element, 0.8, 12);
				}
			}
			return age < 12 && player.isAlive() && player.level().noBlockCollision(null, AABB.ofSize(middle, 0.6, 0.6, 0.6));
		});
	}

	/** Spear: pillars of light run along the ground. */
	private static void pillars(ServerPlayer player) {
		Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
		Vec3 start = player.position();
		Element element = Combat.element(player);
		Set<Integer> hit = new HashSet<>();
		sound(player, start, ModSounds.LEGEND_MOVE, 0.8F, 0.9F);
		Zones.add(age -> {
			if (age % 2 == 0) {
				Vec3 foot = start.add(way.scale(2.5 + age * 0.9));
				for (double y = 0; y < 3; y += 0.25) {
					burst(player, foot.add(0, y, 0), dust(Tier.LEGENDARY, 1.6F), 2, 0.18, 0);
				}
				burst(player, foot.add(0, 0.2, 0), ParticleTypes.END_ROD, 8, 0.2, 0.12);
				for (LivingEntity enemy : Abilities.around(player, foot.add(0, 1, 0), 1.7)) {
					if (hit.add(enemy.getId())) {
						Abilities.hurt(player, enemy, element, 0.8, 15);
						if (!Combat.isBoss(enemy)) {
							enemy.setDeltaMovement(enemy.getDeltaMovement().multiply(0.4, 0, 0.4).add(0, 0.5, 0));
							enemy.needsSync = true;
						}
					}
				}
			}
			return age < 10 && player.isAlive();
		});
	}

	/** Bow: arrows of light fall around the target. */
	private static void rain(ServerPlayer player, Vec3 at) {
		Element element = Combat.element(player);
		sound(player, at, ModSounds.LEGEND_MOVE, 0.8F, 1.5F);
		Zones.add(age -> {
			double angle = age * 2.4;
			Vec3 foot = at.add(Math.cos(angle) * (age % 4) * 0.8, -0.8, Math.sin(angle) * (age % 4) * 0.8);
			for (double y = 0; y < 5; y += 0.4) {
				burst(player, foot.add(0, y, 0), dust(Tier.LEGENDARY, 0.8F), 1, 0.02, 0);
			}
			burst(player, foot, ParticleTypes.END_ROD, 3, 0.1, 0.06);
			if (age % 6 == 5) {
				for (LivingEntity enemy : Abilities.around(player, at, 3.2)) {
					Abilities.hurt(player, enemy, element, 0.3, 5);
				}
			}
			return age < 17 && player.isAlive();
		});
	}

	/** Staff: sparks that look for the enemies around. */
	private static void sparks(ServerPlayer player, Vec3 at, LivingEntity first) {
		Element element = Combat.element(player);
		sound(player, at, ModSounds.LEGEND_MOVE, 0.8F, 1.7F);
		burst(player, at, ParticleTypes.END_ROD, 40, 0.2, 0.25);
		List<LivingEntity> near = Abilities.around(player, at, 9);
		for (int i = 0; i < 5; i++) {
			// With few enemies around, several look for the same one.
			LivingEntity goal = near.isEmpty() ? first : near.get(i % near.size());
			double angle = i * Math.PI * 2 / 5;
			Vec3 bow = at.add(Math.cos(angle) * 2, 1.6, Math.sin(angle) * 2);
			int start = i * 2;
			Zones.add(age -> {
				double t = Math.clamp((age - start) / 9.0, 0, 1);
				Vec3 end = goal.getBoundingBox().getCenter();
				Vec3 here = at.scale((1 - t) * (1 - t)).add(bow.scale(2 * t * (1 - t))).add(end.scale(t * t));
				burst(player, here, dust(Tier.LEGENDARY, 1.2F), 2, 0.04, 0);
				burst(player, here, ParticleTypes.END_ROD, 1, 0, 0);
				if (t < 1) {
					return player.isAlive();
				}
				if (goal.isAlive() && goal.level() == player.level()) {
					Abilities.hurt(player, goal, element, 0.25, 4);
				}
				return false;
			});
		}
	}

	/** Shield: after a perfect block. */
	public static void parried(ServerPlayer player) {
		if (Tier.of(player.getUseItem()) != Tier.LEGENDARY) {
			return;
		}
		light(player, 4, 0.4);
		for (LivingEntity enemy : Abilities.around(player, player.position().add(0, 1, 0), 4)) {
			if (enemy instanceof Mob mob && !Combat.isBoss(mob)) {
				Combat.stagger(mob, 30);
			}
		}
	}

	/** Armor: when a dodge starts. */
	public static void dodged(ServerPlayer player) {
		State state = state(player);
		if (player.tickCount - state.burst >= BURST_REST && ARMOR.stream().allMatch(slot -> Tier.of(player.getItemBySlot(slot)) == Tier.LEGENDARY)) {
			state.burst = player.tickCount;
			light(player, 3.5, 0.6);
		}
	}

	private static void light(ServerPlayer player, double radius, double factor) {
		Vec3 middle = player.position().add(0, 1, 0);
		for (int i = 0; i < 40; i++) {
			double angle = i * Math.PI / 20;
			for (double r = 1; r <= radius; r += 0.8) {
				burst(player, player.position().add(Math.cos(angle) * r, 0.3, Math.sin(angle) * r), dust(Tier.LEGENDARY, 1.3F), 1, 0.05, 0);
			}
		}
		burst(player, middle, ParticleTypes.END_ROD, 50, 0.4, 0.25);
		sound(player, middle, ModSounds.LEGEND_MOVE, 0.7F, 1.6F);
		for (LivingEntity enemy : Abilities.around(player, middle, radius)) {
			Abilities.hurt(player, enemy, Element.NEUTRAL, factor, 12);
			enemy.knockback(0.6, player.getX() - enemy.getX(), player.getZ() - enemy.getZ());
		}
	}

	/** Accessory: when somebody is almost beaten. */
	private static void rescue(ServerPlayer player) {
		TrophyEffects.skin(player);
		State state = state(player);
		if (!player.isAlive() || player.getHealth() > player.getMaxHealth() * WEAK || player.tickCount - state.healed < HEAL_REST) {
			return;
		}
		for (int i = 0; i < Accessories.SLOTS; i++) {
			if (Tier.of(Accessories.get(player, i)) == Tier.LEGENDARY) {
				state.healed = player.tickCount;
				player.heal(HEALED);
				Vec3 at = player.position().add(0, 1, 0);
				burst(player, at, dust(Tier.LEGENDARY, 1.4F), 40, 0.5, 0);
				burst(player, at, ParticleTypes.HEART, 6, 0.4, 0);
				sound(player, at, ModSounds.LEGEND_DROP, 0.7F, 1.3F);
				return;
			}
		}
	}
}
