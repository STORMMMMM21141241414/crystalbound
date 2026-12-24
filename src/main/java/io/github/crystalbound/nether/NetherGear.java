package io.github.crystalbound.nether;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.skill.Abilities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** What the five bosses of the Nether leave behind, and what it does. The pictures and texts are in tools/nether_gear.py. */
public final class NetherGear {
	/** Of the Set of the White Choir, in ticks of the world. A hit counts up to {@link #NEAR} ticks before and after it. */
	public static final int BEAT = 20;
	private static final int NEAR = 3;
	private static final int LADLE = 100;

	/** What somebody's gear remembers. */
	private static final class State {
		private int taken;
		private int foughtAt = -999;
		private int notes;
		private int noteAt = -999;
		private int heat;
		private int heatAt = -999;
		private int stillSince;
		private Vec3 stood = Vec3.ZERO;
		private boolean ground;
		private boolean drawn;
		private int warned = -1;
	}

	/** Of the Vat Ladle. */
	private record Puddle(ServerPlayer owner, Vec3 at, int until) {
	}

	private static final Map<UUID, State> STATES = new HashMap<>();
	private static final List<Puddle> PUDDLES = new ArrayList<>();

	private NetherGear() {
	}

	static void register() {
		for (Drop drop : Drop.values()) {
			ModItems.item(drop.material, Item::new, new Item.Properties().rarity(Rarity.EPIC).fireResistant());
		}
	}

	private enum Drop {
		VATMOTHER("living_slurry", "drain_valve"), ACHROMA("singing_quartz", "metronome"), MORTHANE("thornwood", "hound_whistle"),
		PYRRHEX("chain_iron", "furnace_heart"), NADIRRA("root_crystal", "upside_crown");

		private final String material;
		private final String relic;

		Drop(String material, String relic) {
			this.material = material;
			this.relic = relic;
		}
	}

	public static Item material(BossKind kind) {
		return ModItems.byName(Drop.valueOf(kind.name()).material);
	}

	/** For one player after a victory. */
	public static List<ItemStack> drops(ServerPlayer player, BossKind kind, RandomSource random) {
		List<ItemStack> drops = new ArrayList<>();
		String id = kind.id();
		drops.add(new ItemStack(material(kind), 4 + random.nextInt(3)));
		drops.add(new ItemStack(ModItems.MEMORY_SHARD, 4 + random.nextInt(3)));
		if (GearEffects.lucky(player, false, id)) {
			drops.add(new ItemStack(ModItems.CROWN_FRAGMENT));
		}
		if (GearEffects.lucky(player, true, id)) {
			drops.add(new ItemStack(ModItems.byName(Drop.valueOf(kind.name()).relic)));
		}
		return drops;
	}

	static void clear() {
		STATES.clear();
		PUDDLES.clear();
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new State());
	}

	private static void burst(ServerPlayer player, Vec3 at, ParticleOptions particle, int count, double spread) {
		player.level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.05);
	}

	private static void play(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
		player.level().playSound(null, player, sound, SoundSource.PLAYERS, volume, pitch);
	}

	// ---- in every tick ----
	public static void tick(ServerPlayer player) {
		State state = state(player);
		int now = player.tickCount;
		String set = Gear.fullSet(player);
		if (state.foughtAt > now) {
			// Counts from the beginning after a death.
			STATES.remove(player.getUUID());
			return;
		}
		if (set.equals("choir") && now - state.foughtAt < 120 && player.level().getGameTime() % BEAT == 0) {
			player.level().sendParticles(player, ParticleTypes.NOTE, true, true, player.getX(), player.getY() + 2.3, player.getZ(), 0, 0.5, 0, 0, 1);
			player.level().playSound(null, player, ModSounds.BEAT, SoundSource.PLAYERS, 0.35F, 1.2F);
		}
		still(player, state, set);
		if (now % 10 == 0 && Accessories.wears(player, "drain_valve")) {
			player.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).findFirst().ifPresent(effect -> {
				if (GearEffects.ready(player, "drain_valve", 400)) {
					player.removeEffect(effect.getEffect());
					burst(player, player.position().add(0, 1, 0), ParticleTypes.SPLASH, 40, 0.4);
					play(player, ModSounds.DRAIN, 0.4F, 1.5F);
				}
			});
		}
		if (Accessories.wears(player, "metronome")) {
			foretell(player, state);
		}
		if (Gear.is(player.getUseItem(), "huntsmans_bow") && player.getTicksUsingItem() >= 20) {
			if (!state.drawn) {
				state.drawn = true;
				Vec3 at = player.getEyePosition().add(player.getLookAngle());
				player.level().sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 6, 0.05, 0.05, 0.05, 0.04);
				play(player, ModSounds.GLINT, 0.6F, 1.2F);
			}
		} else {
			state.drawn = false;
		}
		boolean ground = player.onGround();
		if (state.ground && !ground && player.isShiftKeyDown() && !player.isInWater() && !Upside.is(player) && player.getKnownMovement().y > 0.1 && GearEffects.ready(player, "upside_crown", 600)) {
			Upside.turn(player, 100);
		}
		state.ground = ground;
		if (now - state.heatAt > 160) {
			state.heat = 0;
		} else if (state.heat > 0 && now % 6 == 0) {
			burst(player, player.position().add(player.getLookAngle().scale(0.6)).add(0, 1, 0), ParticleTypes.SMALL_FLAME, state.heat, 0.2);
		}
		puddles(player);
	}

	/** Whoever stands still in leaves of thornwood is a tree. */
	private static void still(ServerPlayer player, State state, String set) {
		if (!set.equals("huntsman") || player.position().distanceToSqr(state.stood) > 0.01) {
			state.stood = player.position();
			state.stillSince = player.tickCount;
		} else if (hides(player) && player.tickCount % 10 == 0) {
			player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 15, 0, true, false, false));
			burst(player, player.position().add(0, 1, 0), ParticleTypes.PALE_OAK_LEAVES, 2, 0.5);
		}
	}

	private static boolean hides(ServerPlayer player) {
		return Gear.fullSet(player).equals("huntsman") && player.tickCount - state(player).stillSince >= 60;
	}

	/** How near an enemy has to be to notice somebody. */
	public static double visibility(ServerPlayer player) {
		return hides(player) ? 0.15 : 1;
	}

	/** The name of the next attack, the moment a boss makes up its mind. The mark on the ground comes later. */
	private static void foretell(ServerPlayer player, State state) {
		Boss boss = Halls.boss(player.level(), player.blockPosition());
		if (boss == null) {
			return;
		}
		int move = boss.move().ordinal() + (int) (boss.tickCount - boss.moveTime(0)) * 64;
		if (move == state.warned) {
			return;
		}
		state.warned = move;
		if (boss.move().ordinal() > BossMove.DEATH && !boss.move().helpless()) {
			String name = Arrays.stream(boss.move().id().split("_")).map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1)).collect(Collectors.joining(" "));
			player.sendOverlayMessage(Component.translatable("message.crystalbound.nether.metronome", name));
			player.level().playSound(null, player, ModSounds.BEAT, SoundSource.PLAYERS, 0.8F, 0.8F);
		}
	}

	private static void puddles(ServerPlayer player) {
		for (Iterator<Puddle> it = PUDDLES.iterator(); it.hasNext(); ) {
			Puddle puddle = it.next();
			if (puddle.owner != player) {
				if (puddle.owner.isRemoved()) {
					it.remove();
				}
				continue;
			}
			if (player.tickCount > puddle.until) {
				it.remove();
				continue;
			}
			if (player.tickCount % 3 == 0) {
				player.level().sendParticles(ParticleTypes.ITEM_SLIME, puddle.at.x, puddle.at.y + 0.1, puddle.at.z, 10, 1.1, 0.02, 1.1, 0);
			}
			if (player.tickCount % 20 == 0) {
				for (LivingEntity enemy : Abilities.around(player, puddle.at.add(0, 0.5, 0), 2.4)) {
					if (enemy instanceof Enemy) {
						Abilities.hurt(player, enemy, Element.PLANT, 0.25, 0);
						if (!Combat.isBoss(enemy)) {
							enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2));
						}
					}
				}
			}
		}
	}

	// ---- being hurt ----
	/** Whether a hit does nothing. */
	public static boolean ignores(ServerPlayer player, DamageSource source) {
		if (!source.is(DamageTypeTags.IS_FIRE) || source.getEntity() != null) {
			return false;
		}
		ItemStack heart = new ItemStack(ModItems.byName("furnace_heart"));
		if (player.isInLava() && GearEffects.ready(player, "furnace_heart", 1200)) {
			player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false, true));
			play(player, ModSounds.HEARTBEAT, 1, 1.3F);
			player.getCooldowns().addCooldown(heart, 1200);
			return true;
		}
		return false;
	}

	/** After somebody was hurt by an enemy. */
	public static void hurt(ServerPlayer player, DamageSource source) {
		State state = state(player);
		if (source.getEntity() instanceof Enemy) {
			state.foughtAt = player.tickCount;
			if (Gear.fullSet(player).equals("brood") && ++state.taken >= 5) {
				state.taken = 0;
				Vec3 at = player.position().add(player.getLookAngle().multiply(-1, 0, -1).normalize().scale(1.3));
				NetherHelper.of(NetherCreatures.VAT_SLIME, player, new Vec3(at.x, player.getY(), at.z), 400);
				play(player, SoundEvents.SLIME_SQUISH, 1, 1);
			}
		}
	}

	// ---- hitting ----
	public static boolean onBeat(long tick) {
		long off = tick % BEAT;
		return off <= NEAR || off >= BEAT - NEAR;
	}

	/** Damage of any hit compared to one without this gear. */
	public static double factor(ServerPlayer player) {
		State state = state(player);
		String set = Gear.fullSet(player);
		double factor = 1;
		if (set.equals("choir") && onBeat(player.level().getGameTime())) {
			factor *= 1.15;
		}
		if (set.equals("forge") && player.tickCount - state.heatAt <= 160) {
			factor *= 1 + 0.05 * state.heat;
		}
		if (Gear.is(player.getMainHandItem(), "tuning_blade") && player.tickCount - state.noteAt <= 60) {
			factor *= 1 + 0.03 * state.notes;
		}
		return factor;
	}

	/** After a full hit with a weapon. */
	public static void afterHit(ServerPlayer player, LivingEntity victim, ItemStack weapon, Element element, boolean third, boolean heavy, boolean melee) {
		State state = state(player);
		state.foughtAt = player.tickCount;
		Vec3 at = victim.getBoundingBox().getCenter();
		String set = Gear.fullSet(player);
		if (set.equals("choir") && onBeat(player.level().getGameTime())) {
			burst(player, at, ParticleTypes.ELECTRIC_SPARK, 14, 0.4);
			play(player, ModSounds.QUARTZ_CHIME, 0.5F, Songs.pitch(player.getRandom().nextInt(4)));
		}
		if (set.equals("forge") && heavy) {
			state.heat = Math.min(4, state.heat + 1);
			state.heatAt = player.tickCount;
			play(player, ModSounds.ANVIL, 0.4F, 0.9F + 0.15F * state.heat);
		}
		if (Gear.is(weapon, "tuning_blade")) {
			state.notes = player.tickCount - state.noteAt > 60 ? 1 : Math.min(7, state.notes + 1);
			state.noteAt = player.tickCount;
			// A scale upwards.
			play(player, ModSounds.QUARTZ_CHIME, 0.8F, new float[] {0.75F, 0.84F, 0.94F, 1, 1.12F, 1.26F, 1.41F, 1.5F}[state.notes]);
			burst(player, at, ParticleTypes.ELECTRIC_SPARK, 4 + state.notes * 2, 0.3);
		}
		if (Gear.is(weapon, "vat_ladle") && PUDDLES.stream().noneMatch(p -> p.owner == player && p.at.distanceToSqr(victim.position()) < 6)) {
			PUDDLES.add(new Puddle(player, victim.position(), player.tickCount + LADLE));
			play(player, SoundEvents.SLIME_BLOCK_PLACE, 1, 0.8F);
		}
		if (heavy && Gear.is(weapon, "huntsmans_bow")) {
			burst(player, at, ParticleTypes.CRIT, 40, 0.4);
			play(player, ModSounds.THORN_STRIKE, 1, 0.8F);
			Abilities.hurt(player, victim, element, 0.9, 20);
		}
		if (third && Gear.is(weapon, "four_link_spear")) {
			play(player, ModSounds.WHIP, 0.8F, 1.2F);
			for (LivingEntity enemy : Abilities.around(player, at, 7)) {
				Vec3 way = player.position().subtract(enemy.position()).multiply(1, 0, 1);
				if (enemy instanceof Enemy && !Combat.isBoss(enemy) && way.length() > 2.4) {
					enemy.setDeltaMovement(way.normalize().scale(Math.min(1.1, (way.length() - 1.8) * 0.2)).add(0, 0.25, 0));
					enemy.needsSync = true;
					burst(player, enemy.getBoundingBox().getCenter(), ParticleTypes.CRIT, 10, 0.3);
				}
			}
		}
		if (heavy && Gear.is(weapon, "ceiling_staff")) {
			play(player, ModSounds.GRAVITY, 0.6F, 1.4F);
			for (LivingEntity enemy : Abilities.around(player, at, 3)) {
				burst(player, enemy.position(), ParticleTypes.CRIMSON_SPORE, 30, 0.4);
				if (!Combat.isBoss(enemy)) {
					enemy.setDeltaMovement(enemy.getDeltaMovement().x, 1.15, enemy.getDeltaMovement().z);
					enemy.needsSync = true;
				}
			}
		}
		if (heavy && victim.isAlive() && GearEffects.ready(player, "hound_whistle", 900)) {
			Vec3 side = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().yRot(1.6F).scale(1.5));
			NetherHelper.of(NetherCreatures.ROOT_HOUND, player, new Vec3(side.x, player.getY(), side.z), 300).setTarget(victim);
			play(player, ModSounds.WHISTLE, 0.8F, 1.1F);
		}
	}
}
