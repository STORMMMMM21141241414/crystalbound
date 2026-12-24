package io.github.crystalbound.trophy;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.skill.Abilities;
import io.github.crystalbound.skill.Zones;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What the weapons, shields and accessories of the story bosses do. Called by {@link GearEffects}. */
public final class TrophyEffects {
	private static final double ONE_FIGHT = 10;
	private static final double HERD = 12;
	private static final double DUST = 24;
	private static final int SPARE = 2400;
	private static final int SKIN = 3600;

	/** What is remembered about one player. Not saved. */
	private static final class State {
		int arrows;
		/** Until when the Duelist's Rose blooms with the next hit. */
		int rose;
		int star = -100;
		int bell;
	}

	private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

	private TrophyEffects() {
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(TrophyEffects::tick));
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof AbstractArrow arrow && arrow.tickCount == 0 && arrow.getOwner() instanceof ServerPlayer player && Gear.is(arrow.getWeaponItem(), "ghost_antler_bow")
					&& ++state(player).arrows % 5 == 0) {
				// It is not in the world yet, so it can only go after this tick.
				Vec3 from = arrow.position();
				Vec3 way = player.getLookAngle();
				Zones.later(0, () -> {
					arrow.discard();
					stag(player, from, way);
				});
			}
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayer player)
				|| !(source.is(DamageTypes.WITHER) || source.is(DamageTypes.MAGIC) && player.hasEffect(MobEffects.POISON)) || !sheds(player));
		UseItemCallback.EVENT.register((player, level, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!player.isShiftKeyDown() || !Gear.is(stack, "five_faced_staff")) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer user) {
				turn(user, stack);
			}
			return InteractionResult.SUCCESS;
		});
	}

	// ---- tools ----
	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread, double speed) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	private static void sound(ServerPlayer player, Vec3 at, SoundEvent sound, float volume, float pitch) {
		player.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	private static void modify(ServerPlayer player, String id, Holder<Attribute> attribute, double amount) {
		var instance = player.getAttribute(attribute);
		if (amount != 0) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(Crystalbound.id(id), amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		} else if (instance.hasModifier(Crystalbound.id(id))) {
			instance.removeModifier(Crystalbound.id(id));
		}
	}

	private static List<LivingEntity> enemies(ServerPlayer player, double radius) {
		return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), e -> e != player && e.isAlive() && e.distanceTo(player) < radius
				&& (Combat.isBoss(e) || e instanceof Mob mob && (mob instanceof Enemy || mob.getTarget() == player)));
	}

	// ---- damage ----
	/** Damage of any hit compared to usual. */
	public static double factor(ServerPlayer player, LivingEntity victim) {
		double factor = 1;
		ItemStack weapon = player.getMainHandItem();
		if (Gear.is(weapon, "lampkeepers_pike")) {
			factor *= 1 + 0.4 * (1 - player.level().getMaxLocalRawBrightness(player.blockPosition()) / 15.0);
		} else if (Gear.is(weapon, "silent_bow") && victim instanceof Mob mob && !Combat.isBoss(mob) && mob.getTarget() != player) {
			factor *= 1.4;
		}
		if (player.level().getBrightness(LightLayer.BLOCK, player.blockPosition()) >= 8) {
			factor *= 1 + 0.15 * Accessories.power(player, "keepers_light");
		}
		double oath = Accessories.power(player, "knights_oath");
		return oath > 0 && enemies(player, ONE_FIGHT).size() == 1 ? factor * (1 + 0.15 * oath) : factor;
	}

	/** After a full hit with a weapon. */
	public static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, Element element, boolean third, boolean heavy, boolean melee) {
		ServerLevel level = player.level();
		Vec3 at = victim.getBoundingBox().getCenter();
		double bead = Accessories.power(player, "verdict_bead");
		if (bead > 0 && element != Element.NEUTRAL && (victim instanceof Boss boss ? boss.fight().elementFactor(element, Element.STRONG) > 1 : victim instanceof PalEntity pal && element.beats(pal.species().element()))) {
			Combat.addFocus(player, (int) Math.round(8 * bead));
			burst(player, at, ParticleTypes.WAX_ON, 8, 0.4, 0);
		}
		if (melee && third && Gear.is(weapon, "quill_blade")) {
			mark(player, victim);
		} else if (melee && Gear.is(weapon, "minute_hand")) {
			Zones.later(20, () -> {
				if (victim.isAlive() && victim.level() == player.level() && player.isAlive()) {
					Vec3 now = victim.getBoundingBox().getCenter();
					Abilities.hurt(player, victim, Combat.element(player), 0.5, 8);
					burst(player, now, ParticleTypes.CRIT, 16, 0.3, 0.2);
					burst(player, now, new DustParticleOptions(0xFFE28C, 1.2F), 12, 0.35, 0);
					sound(player, now, ModSounds.CLOCK_TICK, 0.8F, 1.2F);
				}
			});
		} else if (!melee && Gear.is(weapon, "gale_staff")) {
			victim.knockback(heavy ? 2.4 : 1.3, player.getX() - victim.getX(), player.getZ() - victim.getZ());
			victim.needsSync = true;
			burst(player, at, ParticleTypes.GUST, 1, 0, 0);
			burst(player, at, ParticleTypes.CLOUD, 14, 0.4, 0.1);
		} else if (melee && Gear.is(weapon, "twin_fang")) {
			victim.addEffect(new MobEffectInstance(MobEffects.POISON, 100, third ? 2 : 0), player);
			burst(player, at, ParticleTypes.ITEM_SLIME, third ? 24 : 8, 0.3, 0.1);
			if (third) {
				Abilities.hurt(player, victim, Element.PLANT, 0.6, 6);
				sound(player, at, SoundEvents.SPIDER_HURT, 0.8F, 1.5F);
			}
		} else if (melee && Gear.is(weapon, "duelists_rose") && player.tickCount < state(player).rose) {
			state(player).rose = 0;
			Abilities.hurt(player, victim, Combat.element(player), 1, 20);
			burst(player, at, new DustParticleOptions(0xFF2C48, 1.6F), 50, 0.6, 0);
			burst(player, at, ParticleTypes.CHERRY_LEAVES, 30, 0.6, 0.1);
			sound(player, at, ModSounds.ROSE_STRIKE, 0.8F, 1.2F);
		} else if (melee && heavy && Gear.is(weapon, "falling_star") && player.tickCount - state(player).star > 10) {
			state(player).star = player.tickCount;
			star(player, victim);
		} else if (!melee && Gear.is(weapon, "silent_bow") && victim instanceof Mob mob && mob.getTarget() != player && !Combat.isBoss(mob)) {
			// It does not know where this came from.
			Zones.later(0, () -> {
				mob.setTarget(null);
				mob.setLastHurtByMob(null);
				mob.setLastHurtByPlayer((Player) null, 0);
			});
		}
	}

	/** Quill Blade: ink that bursts. */
	private static void mark(ServerPlayer player, LivingEntity victim) {
		sound(player, victim.position(), SoundEvents.BOOK_PAGE_TURN, 1.2F, 0.7F);
		Zones.add(age -> {
			if (victim.level() != player.level() || !player.isAlive()) {
				return false;
			}
			Vec3 at = victim.getBoundingBox().getCenter();
			if (age < 20) {
				// A sign that writes itself above the enemy
				double t = age * 0.5;
				Vec3 pen = new Vec3(at.x + Math.sin(t) * 0.5, victim.getBoundingBox().maxY + 0.5 + Math.sin(t * 2) * 0.25, at.z + Math.cos(t) * 0.5);
				burst(player, pen, new DustParticleOptions(0x6A3CC0, 1.2F), 3, 0.04, 0);
				burst(player, pen, ParticleTypes.SQUID_INK, 1, 0.02, 0);
				return true;
			}
			burst(player, at, ParticleTypes.SQUID_INK, 40, 0.5, 0.15);
			burst(player, at, ParticleTypes.ENCHANT, 60, 0.8, 0.6);
			sound(player, at, ModSounds.PAPER_STRIKE, 0.9F, 1.2F);
			for (LivingEntity enemy : Abilities.around(player, at, 3.2)) {
				Abilities.hurt(player, enemy, Element.PLANT, 0.8, 12);
			}
			return false;
		});
	}

	/** Falling Star: it comes from high up behind the player. */
	private static void star(ServerPlayer player, LivingEntity victim) {
		Vec3 goal = victim.position().add(0, 0.3, 0);
		Vec3 from = goal.add(player.position().subtract(goal).multiply(1, 0, 1).normalize().scale(4)).add(0, 11, 0);
		sound(player, goal, ModSounds.COMET, 0.6F, 1.6F);
		Zones.add(age -> {
			Vec3 at = from.lerp(goal, Math.min(1, age / 9.0));
			burst(player, at, ParticleTypes.FLAME, 14, 0.25, 0.02);
			burst(player, at, ParticleTypes.END_ROD, 8, 0.2, 0.03);
			burst(player, at, new DustParticleOptions(0xFFA850, 2.2F), 8, 0.25, 0);
			if (age < 9) {
				return player.isAlive();
			}
			burst(player, goal, ParticleTypes.EXPLOSION, 2, 0.5, 0);
			burst(player, goal, ParticleTypes.LAVA, 24, 0.5, 0);
			burst(player, goal, ParticleTypes.END_ROD, 60, 0.4, 0.3);
			sound(player, goal, ModSounds.STAR_BURST, 0.6F, 1.5F);
			for (LivingEntity enemy : Abilities.around(player, goal.add(0, 0.7, 0), 3.5)) {
				Abilities.hurt(player, enemy, Element.FIRE, 1, 18);
				enemy.igniteForSeconds(3);
			}
			return false;
		});
	}

	/** Ghost Antler Bow: a stag of light that runs where the player looks. */
	private static void stag(ServerPlayer player, Vec3 from, Vec3 look) {
		Vec3 way = look.multiply(1, 0.35, 1).normalize();
		Vec3 side = new Vec3(-way.z, 0, way.x).normalize();
		Vec3 ahead = new Vec3(way.x, 0, way.z).normalize();
		Set<Integer> hit = new HashSet<>();
		ParticleOptions pale = new DustParticleOptions(0x8FD8FF, 1.1F);
		sound(player, from, ModSounds.HERD, 0.7F, 1.4F);
		Zones.add(age -> {
			Vec3 middle = from.add(way.scale(age * 1.1)).add(0, -0.2 + Math.abs(Math.sin(age * 0.6)) * 0.35, 0);
			for (double l = -0.8; l <= 0.8; l += 0.2) {
				burst(player, middle.add(ahead.scale(l)), pale, 2, 0.12, 0);
			}
			for (int leg = 0; leg < 4; leg++) {
				double swing = Math.sin(age * 0.9 + leg * 1.7) * 0.35;
				for (double y = 0.2; y <= 0.9; y += 0.25) {
					burst(player, middle.add(ahead.scale((leg < 2 ? 0.65 : -0.65) + swing * y)).add(side.scale(leg % 2 == 0 ? 0.2 : -0.2)).add(0, -y, 0), pale, 1, 0.02, 0);
				}
			}
			for (double up = 0; up <= 0.7; up += 0.2) {
				burst(player, middle.add(ahead.scale(0.85 + up * 0.4)).add(0, 0.2 + up, 0), pale, 1, 0.04, 0);
			}
			for (int s = -1; s <= 1; s += 2) {
				for (double up = 0; up <= 0.8; up += 0.2) {
					burst(player, middle.add(ahead.scale(1.05 - up * 0.3)).add(side.scale(s * (0.12 + up * 0.55))).add(0, 1 + up, 0), ParticleTypes.END_ROD, 1, 0, 0);
				}
			}
			for (LivingEntity enemy : Abilities.around(player, middle, 1.6)) {
				if (hit.add(enemy.getId())) {
					Abilities.hurt(player, enemy, Element.PLANT, 1.3, 15);
					enemy.knockback(1, -way.x, -way.z);
				}
			}
			return age < 22 && player.isAlive();
		});
	}

	// ---- shields ----
	/** After a shield has stopped damage in the usual way. */
	public static void blocked(ServerPlayer player, DamageSource source) {
		if (Gear.is(player.getUseItem(), "coffin_lid") && source.getEntity() instanceof LivingEntity enemy && !Combat.isBoss(enemy)) {
			enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3), player);
			burst(player, enemy.position().add(0, 0.2, 0), ParticleTypes.SOUL, 12, 0.4, 0.03);
			sound(player, enemy.position(), SoundEvents.SOUL_ESCAPE.value(), 0.9F, 0.7F);
		}
	}

	/** After a perfect block. */
	public static void parried(ServerPlayer player, DamageSource source) {
		blocked(player, source);
		if (Gear.is(player.getMainHandItem(), "duelists_rose")) {
			state(player).rose = player.tickCount + 60;
			burst(player, player.getEyePosition().add(player.getLookAngle()), new DustParticleOptions(0xFF6078, 1.2F), 16, 0.4, 0);
			sound(player, player.position(), ModSounds.STEEL, 0.6F, 1.5F);
		}
		if (Gear.is(player.getUseItem(), "willow_veil")) {
			Vec3 at = player.position().add(0, 1, 0);
			burst(player, at, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LEAVES.defaultBlockState()), 60, 1.6, 0.1);
			burst(player, at, new DustParticleOptions(0x78FFF0, 1.3F), 40, 1.6, 0);
			sound(player, at, SoundEvents.CHERRY_LEAVES_BREAK, 1, 0.8F);
			for (LivingEntity enemy : Abilities.around(player, at, 4.5)) {
				if (enemy instanceof Mob mob && !Combat.isBoss(mob)) {
					Combat.blind(mob, 60);
				}
			}
		}
	}

	// ---- weapons and accessories used in other ways ----
	/** Five-Faced Staff: the next element. */
	private static void turn(ServerPlayer player, ItemStack staff) {
		ModComponents.Weapon weapon = staff.get(ModComponents.WEAPON);
		Element next = Element.values()[(weapon.element().ordinal() + 1) % Element.NEUTRAL.ordinal()];
		staff.set(ModComponents.WEAPON, new ModComponents.Weapon(weapon.kind(), weapon.level(), next));
		player.sendOverlayMessage(Component.translatable("message.crystalbound.trophy.element", staff.getHoverName(), new ItemStack(ModItems.essence(next)).getHoverName()));
		burst(player, player.getEyePosition().add(player.getLookAngle()), io.github.crystalbound.combat.Bolt.trail(next), 20, 0.25, 0.05);
		sound(player, player.position(), ModSounds.MASK_CHANGE, 0.6F, 1.3F);
	}

	/** Spare Minute: whether the skill just used needs no rest. */
	public static boolean spareMinute(ServerPlayer player) {
		if (!GearEffects.ready(player, "spare_minute", SPARE)) {
			return false;
		}
		burst(player, player.position().add(0, 1, 0), new DustParticleOptions(0xFFE28C, 1.3F), 30, 0.5, 0);
		sound(player, player.position(), ModSounds.CLOCK_CHIME, 0.5F, 1.6F);
		return true;
	}

	/** Second Skin, as soon as the poison has almost won. Comes before other things that heal the weak, otherwise the poison would stay. */
	public static void skin(ServerPlayer player) {
		if ((player.hasEffect(MobEffects.POISON) || player.hasEffect(MobEffects.WITHER)) && player.getHealth() <= 3 && Accessories.wears(player, "second_skin")) {
			sheds(player);
		}
	}

	/** Second Skin: the poison goes and leaves some health. */
	private static boolean sheds(ServerPlayer player) {
		if (!GearEffects.ready(player, "second_skin", SKIN)) {
			return false;
		}
		player.removeEffect(MobEffects.POISON);
		player.removeEffect(MobEffects.WITHER);
		player.setHealth(Math.max(player.getHealth(), 6));
		burst(player, player.position().add(0, 1, 0), ParticleTypes.ITEM_SLIME, 40, 0.5, 0.1);
		sound(player, player.position(), ModSounds.SKIN_BREAK, 0.8F, 1.3F);
		return true;
	}

	/** How near an enemy has to be to notice somebody. */
	public static double visibility(ServerPlayer player) {
		return muffled(player) ? 0.5 : 1;
	}

	public static boolean muffled(LivingEntity wearer) {
		return Gear.is(wearer.getItemBySlot(EquipmentSlot.FEET), "muffled_boots");
	}

	private static void tick(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		skin(player);
		if (player.tickCount % 10 == 0) {
			double herd = Accessories.power(player, "herd_charm");
			boolean company = herd > 0 && !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(HERD), e -> e != player && e.isAlive()
					&& (e instanceof Player other && !other.isSpectator() || e instanceof Animal || e instanceof OwnableEntity pet && pet.getOwner() == player)).isEmpty();
			modify(player, "herd_charm", Attributes.MOVEMENT_SPEED, company ? 0.15 * herd : 0);
			sun(player);
		}
		if (player.tickCount % 20 == 0 && Accessories.wears(player, "dust_ring")) {
			for (LivingEntity enemy : enemies(player, DUST)) {
				if (enemy.isInvisible() || !player.hasLineOfSight(enemy)) {
					enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
				}
			}
		}
		if (player.tickCount % 5 == 0 && player.tickCount >= state(player).bell && Accessories.wears(player, "grave_bell")) {
			bell(player);
		}
	}

	private static void sun(ServerPlayer player) {
		double sun = Accessories.power(player, "small_sun");
		if (sun <= 0) {
			return;
		}
		ServerLevel level = player.level();
		BlockPos pos = BlockPos.containing(player.getEyePosition());
		if (level.getBlockState(pos).isAir() && !level.getBlockState(pos).is(ModBlocks.GLOW)) {
			level.setBlockAndUpdate(pos, ModBlocks.GLOW.defaultBlockState());
		}
		player.setTicksFrozen(0);
		double angle = player.tickCount * 0.12;
		Vec3 at = player.position().add(Math.cos(angle) * 0.8, 2.1, Math.sin(angle) * 0.8);
		burst(player, at, ParticleTypes.SMALL_FLAME, 2, 0.05, 0.005);
		if (player.tickCount % 40 == 0) {
			for (LivingEntity enemy : enemies(player, 3.5)) {
				enemy.igniteForSeconds(2);
				Abilities.hurt(player, enemy, Element.FIRE, 0.12 * sun, 1);
			}
		}
	}

	/** Grave Bell: somebody who wants something from the player and is not in sight. */
	private static void bell(ServerPlayer player) {
		Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
		enemies(player, 9).stream().filter(e -> e.position().subtract(player.position()).multiply(1, 0, 1).normalize().dot(look) < -0.3 && (!(e instanceof Mob mob) || mob.getTarget() == player || e instanceof Enemy))
				.min(Comparator.comparingDouble(player::distanceToSqr)).ifPresent(enemy -> {
					state(player).bell = player.tickCount + 60;
					Vec3 way = enemy.position().subtract(player.position()).normalize();
					player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.GRAVE_BELL),
							SoundSource.PLAYERS, player.getX() + way.x * 3, player.getY() + 1, player.getZ() + way.z * 3, 0.6F, 1.6F, player.getRandom().nextLong()));
					player.sendOverlayMessage(Component.translatable("message.crystalbound.trophy.behind", enemy.getDisplayName()));
					enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
				});
	}
}
