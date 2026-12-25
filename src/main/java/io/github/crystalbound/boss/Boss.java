package io.github.crystalbound.boss;

import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.Loot;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.Progression;
import io.github.crystalbound.core.BossBook;
import io.github.crystalbound.core.BossTrophy;
import io.github.crystalbound.core.LootRules;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.realm.Realms;
import io.github.crystalbound.tier.Wins;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * What all bosses have in common: the current move as every player sees it, hitting and being hit, boss bar and death. They ignore the
 * usual physics: a {@link BossFight} moves them and decides what they do.
 */
public abstract class Boss extends Monster {
	private static final int MOVE_BITS = 5;
	/** Set in a move that is played {@link #PACE} times as fast. Above the counter. */
	private static final int QUICK = 1 << 24;
	static final float PACE = 1.35F;
	/** Set in a move that is played {@link #CALM} times as fast, because nobody has seen it yet. */
	private static final int SLOW = 1 << 25;
	static final float CALM = 0.8F;
	/** Number of the move, then one bit for mirrored, then a counter, so that a repeated move starts again. */
	/** World time at which the move began. Has to come before {@link #MOVE}, so that it is there when the move arrives. */
	private static final EntityDataAccessor<Integer> MOVE_START = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> WAITING = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.BOOLEAN);
	/** Every awakening begins with a still pose. A boss that waits stays in it. */
	private static final float STILL = 10;

	private final BossKind bossKind;
	private final ServerBossEvent bar;
	private final BossFight fight;
	private int current;
	private int currentStart;
	private int previous;
	private int previousStart;
	private DamageSource killedBy;
	/** On the client: for so many ticks it did not even breathe. */
	private int held;

	protected Boss(EntityType<? extends Boss> type, Level level, BossKind kind) {
		super(type, level);
		bossKind = kind;
		noPhysics = true;
		setNoGravity(true);
		setPersistenceRequired();
		xpReward = 8 * kind.level;
		lookControl = new LookControl(this) {
			@Override
			public void tick() {
			}
		};
		bar = new ServerBossEvent(Mth.createInsecureUUID(random), Component.translatable("hud.crystalbound.name_level", type.getDescription(), kind.level),
				kind.bar, BossEvent.BossBarOverlay.NOTCHED_12);
		bar.setDarkenScreen(kind.darkSky);
		fight = createFight();
	}

	/** Called by the constructor, so the fight may only keep the boss for later. */
	protected abstract BossFight createFight();

	public static AttributeSupplier.Builder createAttributes(BossKind kind) {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health()).add(Attributes.ARMOR, kind.armor()).add(Attributes.ARMOR_TOUGHNESS, kind.toughness())
				.add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(MOVE_START, 0);
		data.define(MOVE, 0);
		data.define(ENRAGED, false);
		data.define(FORM, 0);
		data.define(WAITING, false);
	}

	// ---- What the client shows ----
	public BossKind bossKind() {
		return bossKind;
	}

	/** It stands in its arena like a statue until somebody comes in: no attacks, no bar, no harm. */
	public boolean waiting() {
		return entityData.get(WAITING);
	}

	/** Called before it comes into the world. The middle of the arena is {@code center} on the fighting ground. */
	void waitIn(Vec3 center) {
		fight.enterArena(center, false);
		entityData.set(WAITING, true);
		bar.setVisible(false);
		// Gulgrath sleeps below the ground and Prismara lies there in pieces, so nobody would see them wait.
		play(bossKind.move(bossKind == BossKind.GULGRATH || bossKind == BossKind.PRISMARA ? BossMove.IDLE : BossMove.AWAKEN), false);
	}

	/** Somebody has come. From here on everything is as if it had just appeared. */
	public void wake() {
		if (waiting()) {
			entityData.set(WAITING, false);
			tickCount = 0;
			play(bossKind.move(BossMove.AWAKEN), false);
			bar.setVisible(true);
		}
	}

	/** Age for everything in the model that never stops moving. */
	public float age(float partialTick) {
		return tickCount - held + (waiting() ? 0 : partialTick);
	}

	/** It is put into its arena anew with the next visit. */
	@Override
	public boolean shouldBeSaved() {
		return !waiting() && super.shouldBeSaved();
	}

	/** What it wears. Only its own fight and its model know what the number means. */
	public int form() {
		return entityData.get(FORM);
	}

	/** Form in which nobody sees it, for those that have no other ones. */
	public static final int UNSEEN = 100;

	void setForm(int form) {
		entityData.set(FORM, form);
	}

	void tint(BossEvent.BossBarColor color) {
		bar.setColor(color);
	}

	public BossMove move() {
		return moveOf(current);
	}

	public boolean mirrored() {
		return mirrored(current);
	}

	/** Ticks since the move began, or more of them if it is played faster. */
	public float moveTime(float partialTick) {
		return waiting() ? STILL : (tickCount - currentStart + partialTick) * pace();
	}

	public BossMove previousMove() {
		return moveOf(previous);
	}

	public boolean previousMirrored() {
		return mirrored(previous);
	}

	/** Keeps counting after the move has ended. */
	public float previousMoveTime(float partialTick) {
		if (previousMove().ordinal() <= BossMove.AWAKEN && move().ordinal() == BossMove.AWAKEN) {
			// It has waited until now.
			return STILL;
		}
		return (tickCount - previousStart + partialTick) * pace(previous);
	}

	public boolean enraged() {
		return entityData.get(ENRAGED);
	}

	public void setEnraged(boolean enraged) {
		entityData.set(ENRAGED, enraged);
	}

	private BossMove moveOf(int data) {
		return bossKind.move(data & (1 << MOVE_BITS) - 1);
	}

	private static boolean mirrored(int data) {
		return (data >> MOVE_BITS & 1) == 1;
	}

	private static float pace(int data) {
		return (data & QUICK) != 0 ? PACE : (data & SLOW) != 0 ? CALM : 1;
	}

	/** How much of the current move passes in a tick. */
	float pace() {
		return pace(current);
	}

	void play(BossMove move, boolean mirrored) {
		play(move, mirrored, false, false);
	}

	void play(BossMove move, boolean mirrored, boolean quick, boolean slow) {
		int counter = (entityData.get(MOVE) >> MOVE_BITS + 1) + 1 & 0xFFFF;
		entityData.set(MOVE_START, (int) level().getGameTime());
		entityData.set(MOVE, (quick ? QUICK : slow ? SLOW : 0) | counter << MOVE_BITS + 1 | (mirrored ? 1 << MOVE_BITS : 0) | move.ordinal());
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (MOVE.equals(accessor)) {
			previous = current;
			previousStart = currentStart;
			current = entityData.get(MOVE);
			// Somebody who comes later joins in the middle of the move.
			int late = (int) level().getGameTime() - entityData.get(MOVE_START);
			currentStart = tickCount - (level().isClientSide() && late > 5 ? late : 0);
		}
	}

	/** From 1. Only known on the server. */
	public int phase() {
		return fight.phase();
	}

	/** The hitboxes of its limbs, or null if it only has the one of its own. */
	public BossBody body() {
		return null;
	}

	// ---- Hitting and being hit ----
	public boolean canHit(LivingEntity target) {
		return target.isAlive() && target instanceof Player player && !player.isCreative() && !player.isSpectator();
	}

	/** A hit that can be blocked. */
	public final boolean strike(ServerLevel level, LivingEntity target, float damage, double knockback) {
		return strike(level, target, damage, knockback, false);
	}

	/** A hit by this boss or one of its effects. Without damage nothing happens, for effects that only warn. */
	public final boolean strike(ServerLevel level, LivingEntity target, float damage, double knockback, boolean unblockable) {
		damage = target instanceof Player player ? CombatMath.blow(damage, bossKind().level, player.getArmorValue(), player.getAttributeValue(Attributes.ARMOR_TOUGHNESS), player.getMaxHealth()) : damage;
		if (damage <= 0 || !canHit(target) || !target.hurtServer(level, new BossDamage(this, unblockable), damage)) {
			return false;
		}
		push(target, knockback);
		fight.afterHit(target);
		return true;
	}

	/** Away from the boss. */
	void push(LivingEntity target, double strength) {
		if (strength > 0) {
			target.knockback(strength, getX() - target.getX(), getZ() - target.getZ());
			// Heavy blows also lift off the ground.
			target.push(0, Math.min(0.4, strength * 0.22), 0);
			target.hurtMarked = true;
		}
	}

	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.isInvulnerableTo(level, source);
		}
		return move().ordinal() == BossMove.AWAKEN || fight.untouchable() || !(source.getEntity() instanceof LivingEntity) || source.getEntity() == this || super.isInvulnerableTo(level, source);
	}

	private record Hit(int tick, float damage) {
	}

	private final Map<UUID, Hit> hits = new HashMap<>();
	private float swung;

	/** No more than this share of its health is taken by one hit. */
	private static final float MOST = 0.1F;
	/** What golems, wolves and ghosts do to it. */
	private static final float HELPERS = 0.3F;

	/** How strong the hit was that lands right now, before the boss withstood some of it. */
	public float swung() {
		return swung;
	}

	/** Hits from outside the arena, blasts of things and everything nobody has done themselves. */
	private boolean refuses(DamageSource source) {
		Entity attacker = source.getEntity();
		Entity direct = source.getDirectEntity();
		if (direct instanceof net.minecraft.world.entity.item.PrimedTnt || direct instanceof net.minecraft.world.entity.vehicle.minecart.MinecartTNT || direct instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal) {
			return true;
		}
		if (attacker instanceof Player && (!fight.within(attacker.position()) || direct != null && direct.hasAttached(io.github.crystalbound.ModAttachments.SHOT_FROM)
				&& !fight.within(direct.getAttached(io.github.crystalbound.ModAttachments.SHOT_FROM)))) {
			if (attacker instanceof ServerPlayer player) {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.arena.outside"));
			}
			return true;
		}
		return false;
	}

	/** Those who fight for a player, but not the companions. */
	private static boolean helper(DamageSource source) {
		return source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof Player) && !(attacker instanceof io.github.crystalbound.entity.PalEntity)
				|| source.getEntity() instanceof ServerPlayer player && Combat.fighter(player).ghost;
	}

	/** What is left of a hit after the armor. */
	@Override
	protected float getDamageAfterMagicAbsorb(DamageSource source, float damage) {
		float left = super.getDamageAfterMagicAbsorb(source, damage);
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return left;
		}
		float most = Math.min(getMaxHealth() * MOST, getHealth() - getMaxHealth() * fight.stop(getHealth() / getMaxHealth()));
		return Math.min(left, helper(source) ? Math.min(most, getHealth() - 1) : most);
	}

	@Override
	public void remove(RemovalReason reason) {
		if (reason.shouldDestroy() && level() instanceof ServerLevel level) {
			fight.placed(level).clear();
		}
		super.remove(reason);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		swung = damage;
		if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			if (refuses(source)) {
				return false;
			}
			if (waiting()) {
				if (source.getEntity() instanceof Player) {
					wake();
				}
				return false;
			}
			damage *= helper(source) ? HELPERS : 1;
			// First what it withstands, so that a hit at the right moment is worth all the more.
			damage = CombatMath.withstood(damage, bossKind().level, getMaxHealth());
			damage *= AttackChoice.damageFactor(move().helpless(), fight.playerCount()) * fight.damageFactor(source);
		}
		if (source.is(DamageTypeTags.BYPASSES_COOLDOWN) || source.getEntity() == null) {
			return super.hurtServer(level, source, damage);
		}
		// Everybody has their own pause between two hits. Otherwise friends would only take each other's hits away.
		Hit before = hits.get(source.getEntity().getUUID());
		boolean soon = before != null && tickCount - before.tick < 10;
		invulnerableTime = soon ? 20 - (tickCount - before.tick) : 0;
		lastHurt = soon ? before.damage : 0;
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			hits.put(source.getEntity().getUUID(), new Hit(soon ? before.tick : tickCount, damage));
			if (source.getEntity() instanceof ServerPlayer player && isAlive()) {
				fight.struck(Combat.element(player, source));
				fight.hitBy(player, source);
			}
		}
		return hurt;
	}

	@Override
	public void die(DamageSource source) {
		if (level() instanceof ServerLevel && !dead && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && fight.survives()) {
			return;
		}
		if (level() instanceof ServerLevel && !dead) {
			killedBy = source;
			play(bossKind.move(BossMove.DEATH), false);
			for (ServerPlayer player : fight.participants()) {
				Progression.addExperience(player, bossKind.experience());
			}
			won(fight.participants());
			if (bossKind.rare() && fight.arena) {
				ArenaWatch.won((ServerLevel) level(), BlockPos.containing(fight.home()).above(ArenaWatch.ALTAR_HEIGHT));
			}
		}
		super.die(source);
	}

	/** Right after the last hit. */
	protected void won(List<ServerPlayer> fighters) {
	}

	/** Everything drops when the boss vanishes, not when it starts to fall. */
	@Override
	protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
	}

	/** The loot table of the boss, without anything else. */
	protected final void dropTable(ServerLevel level, DamageSource source) {
		super.dropAllDeathLoot(level, source);
	}

	/** What the boss leaves behind when it vanishes. Every player who took part gets a core, material and shards of their own, the rest is there once. */
	protected void dropLoot(ServerLevel level, DamageSource source, List<ServerPlayer> fighters) {
		super.dropAllDeathLoot(level, source);
		BossTrophy trophy = BossTrophy.valueOf(bossKind.name());
		Realms.Realm realm = Realms.ofBoss(bossKind.id());
		for (ServerPlayer player : fighters) {
			if (realm != null) {
				for (int i = 4 + random.nextInt(3); i > 0; i--) {
					give(level, player, ModItems.byName("pristine_" + realm.parts().get(random.nextInt(realm.parts().size()))), 1);
				}
			}
			give(level, player, ModItems.byName(trophy.core), 1);
			give(level, player, ModItems.byName(trophy.material), 3 + random.nextInt(3));
			give(level, player, ModItems.MEMORY_SHARD, 3 + random.nextInt(3));
			if (GearEffects.lucky(player, false, trophy.id())) {
				give(level, player, ModItems.CROWN_FRAGMENT, 1);
			}
			Wins.won(player, trophy.id());
			if (GearEffects.lucky(player, true, trophy.id())) {
				give(level, player, ModItems.byName(trophy.relic()), 1);
			}
		}
	}

	/** Only this player can pick it up. */
	protected final void give(ServerLevel level, ServerPlayer player, Item item, int count) {
		give(level, player, new ItemStack(item, count));
	}

	protected final void give(ServerLevel level, ServerPlayer player, ItemStack stack) {
		ItemEntity drop = new ItemEntity(level, getX(), getY() + 0.5, getZ(), stack,
				random.nextGaussian() * 0.12, 0.3, random.nextGaussian() * 0.12);
		drop.setTarget(player.getUUID());
		drop.setUnlimitedLifetime();
		drop.setDefaultPickUpDelay();
		level.addFreshEntity(drop);
	}

	/** Tick of the death animation at which the body hits the ground. */
	protected abstract int fallTick();

	/** The last moment, when nothing is left but the loot. */
	protected abstract void vanish(ServerLevel level);

	@Override
	protected void tickDeath() {
		deathTime++;
		if (level() instanceof ServerLevel level) {
			bar.setProgress(0);
			if (deathTime == 1) {
				fight.ended(level);
			}
			fight.fall(deathTime);
			if (move().ordinal() != BossMove.DEATH) {
				play(bossKind.move(BossMove.DEATH), false);
			}
			if (deathTime == fallTick()) {
				sound(ModSounds.SHOCKWAVE, 0.8F);
				fight.wreckage(level).crater(position(), 7, 1, 30);
			}
			if (deathTime >= bossKind.move(BossMove.DEATH).length(bossKind) && !isRemoved()) {
				vanish(level);
				dropLoot(level, killedBy != null ? killedBy : damageSources().generic(), fight.participants());
				for (ServerPlayer player : fight.participants()) {
					// Those of the story and the two dragons leave theirs with the rest of their loot.
					if (!bossKind.story() && bossKind != BossKind.SOLARETH && bossKind != BossKind.NOCTYRR) {
						give(level, player, Loot.essence(bossKind.element(), random), LootRules.bossEssences(bossKind.level, random.nextDouble()));
					}
					double luck = Progression.get(player).bonus(PlayerStat.LOOT_LUCK);
					for (BossBook book : BossBook.values()) {
						if (random.nextDouble() < book.chance(bossKind.level, luck)) {
							give(level, player, ModItems.of(book), 1);
						}
					}
				}
				level.broadcastEntityEvent(this, (byte) 60);
				remove(RemovalReason.KILLED);
			}
		}
	}

	// ---- Weight ----
	private double walked;

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			if (waiting()) {
				held++;
			} else {
				feelWeight();
			}
		} else {
			// Time stands still for it while nobody is near.
			entityData.set(MOVE_START, (int) level().getGameTime() - (tickCount - currentStart));
		}
	}

	/** On the client: steps shake the ground, and so do the great moments of the animations. */
	private void feelWeight() {
		BossMove move = move();
		double stride = stride(move);
		if (stride > 0) {
			walked += Math.min(2, Math.hypot(getX() - xo, getZ() - zo));
			if (walked > stride) {
				walked = 0;
				if (!isSilent()) {
					level().playLocalSound(getX(), getY(), getZ(), ModSounds.STEP, getSoundSource(), 4, 0.9F + random.nextFloat() * 0.2F, false);
				}
				quake(move.ordinal() == BossMove.IDLE ? 0.45F : 1.1F, 12, 0.1);
			}
		}
		for (int age = (int) (moveTime(0) - pace()) + 1; age <= (int) moveTime(0); age++) {
			feelMove(move, age);
		}
	}

	/** Distance between two footsteps, or 0 if there are none in this move. */
	protected double stride(BossMove move) {
		return move.ordinal() == BossMove.IDLE ? 5 : 0;
	}

	/** On the client, every tick: shaking and dust that belong to the animation. */
	protected abstract void feelMove(BossMove move, int age);

	protected final void quake(float strength, int dust, double speed) {
		BossEffect.clientStrike.strike(position(), strength);
		dust(dust, speed);
	}

	/** What rises together with the bits of the ground. */
	protected ParticleOptions cloud() {
		return ParticleTypes.CAMPFIRE_COSY_SMOKE;
	}

	/** Bits of the ground fly out in a ring. */
	protected final void dust(int count, double speed) {
		BlockPos below = BlockPos.containing(getX(), getY() - 0.5, getZ());
		var ground = level().getBlockState(below);
		for (int i = 0; i < count; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double x = Math.cos(angle);
			double z = Math.sin(angle);
			var particle = i % 2 == 0 && !ground.isAir() ? new BlockParticleOption(ParticleTypes.BLOCK, ground) : cloud();
			double push = particle == ParticleTypes.CAMPFIRE_COSY_SMOKE ? speed * 0.4 : speed;
			level().addAlwaysVisibleParticle(particle, true, getX() + x * 3, getY() + 0.3, getZ() + z * 3, x * push, 0.05 + speed * 0.1, z * push);
		}
	}

	@Override
	protected boolean isAlwaysExperienceDropper() {
		return true;
	}

	// ---- Fight ----
	/** Called by the altar. The middle of the arena is {@code center} on the fighting ground. */
	public void enterArena(Vec3 center, boolean paid) {
		fight.enterArena(center, paid);
	}

	public BossFight fight() {
		return fight;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		bar.setProgress(getHealth() / getMaxHealth());
		fight.tick(level);
	}

	/** All players are gone: the boss leaves and gives the sigil back. */
	void leave(ServerLevel level, Vec3 altar, boolean paid) {
		if (paid) {
			ItemEntity sigil = new ItemEntity(level, altar.x, altar.y, altar.z, new ItemStack(ModItems.sigil(bossKind)), 0, 0.1, 0);
			sigil.setUnlimitedLifetime();
			level.addFreshEntity(sigil);
		}
		discard();
	}

	/** Its great voice. */
	protected abstract void roar(float pitch);

	void sound(SoundEvent sound, float pitch) {
		if (isSilent()) {
			return;
		}
		level().playSound(null, getX(), getY(0.6), getZ(), sound, getSoundSource(), 6, pitch);
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		bar.addPlayer(player);
	}

	@Override
	public void stopSeenByPlayer(ServerPlayer player) {
		super.stopSeenByPlayer(player);
		bar.removePlayer(player);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		fight.save(output);
	}

	/** An interrupted fight does not go on: without an arena it starts again, in an arena the boss leaves. */
	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		fight.load(input);
		if (getHealth() > 0) {
			setHealth(getMaxHealth());
		}
	}

	// ---- No ordinary mob ----
	@Override
	protected BodyRotationControl createBodyControl() {
		return new BodyRotationControl(this) {
			@Override
			public void clientTick() {
				yBodyRot = getYRot();
			}
		};
	}

	@Override
	public void travel(Vec3 input) {
	}

	@Override
	public void checkDespawn() {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity entity) {
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public boolean startRiding(Entity vehicle, boolean force, boolean sendEvent) {
		return false;
	}

	@Override
	public void makeStuckInBlock(net.minecraft.world.level.block.state.BlockState state, Vec3 speed) {
	}

	@Override
	protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
	}
}
