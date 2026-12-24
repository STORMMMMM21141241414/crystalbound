package io.github.crystalbound.city.life;

import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.shop.Shops;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.village.town.HamletShops;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Somebody who lives in a city. They are never saved: {@link CityLife} knows who lives where and lets those appear who are near a player.
 * By day citizens walk through the streets, at night they go home to bed.
 */
public class CityPerson extends PathfinderMob {
	private static final EntityDataAccessor<Integer> JOB = SynchedEntityData.defineId(CityPerson.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(CityPerson.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CITY = SynchedEntityData.defineId(CityPerson.class, EntityDataSerializers.INT);
	/** What somebody is saying right now, above the head. */
	private static final EntityDataAccessor<Component> SPEECH = SynchedEntityData.defineId(CityPerson.class, EntityDataSerializers.COMPONENT);
	/** The number in the list of {@link CityLife}. */
	int number = -1;
	BlockPos bed;
	BlockPos door;
	BlockPos post;
	/** The key of the village somebody belongs to, or 0 in a city. There is no watch in a village that would punish a crime, so nobody can hurt them. */
	long hamlet;
	float yaw;
	/** With whom somebody is talking. */
	private CityPerson partner;
	private boolean begins;
	private int nextChat = 60;
	private int nextHello;
	private int speechEnds;
	private int note = -40;
	/** What somebody looks at after a walk. */
	private CityLife.Errand errand;
	/** Until when somebody runs away. */
	private int scared;

	public CityPerson(EntityType<? extends CityPerson> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		getNavigation().setCanOpenDoors(true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(JOB, 0);
		data.define(SKIN, 0);
		data.define(CITY, 0);
		data.define(SPEECH, Component.empty());
	}

	public Job job() {
		return Job.values()[Math.floorMod(entityData.get(JOB), Job.values().length)];
	}

	public City city() {
		return City.values()[Math.floorMod(entityData.get(CITY), City.values().length)];
	}

	/** One of several faces. */
	public int skin() {
		return entityData.get(SKIN);
	}

	/** The words above the head, or an empty text. */
	public Component speech() {
		return entityData.get(SPEECH);
	}

	void speak(String text, int ticks) {
		entityData.set(SPEECH, Component.translatable("message.crystalbound.city." + text));
		speechEnds = tickCount + ticks;
	}

	private void speak(String text, int choices, int ticks) {
		speak(text + "." + random.nextInt(choices), ticks);
	}

	/** What somebody carries through the streets. */
	private static final Item[] BASKET = {Items.BREAD, Items.APPLE, Items.BOOK, Items.POPPY, Items.CARROT, Items.BUCKET, Items.WHEAT, Items.EGG, Items.PAPER, Items.PUMPKIN_PIE};

	/** Before somebody appears. */
	void dress() {
		if (job() == Job.CHILD) {
			getAttribute(Attributes.SCALE).setBaseValue(0.58 + number % 4 * 0.05);
		} else if (job() == Job.BARD) {
			setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BAMBOO));
		} else if (job() == Job.CITIZEN && random.nextInt(5) < 2) {
			setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BASKET[random.nextInt(BASKET.length)]));
		}
	}

	/** Whether somebody has something else in mind than walking on. */
	private boolean isBusy() {
		return partner != null || errand != null;
	}

	/** Whether somebody is chatting, for tests. */
	public boolean isChatting() {
		return partner != null;
	}

	public long hamlet() {
		return hamlet;
	}

	/** Which of the stalls on the market this one has. */
	public int stall() {
		return CityLife.among(this);
	}

	public void set(City city, Job job, int skin) {
		entityData.set(CITY, city.ordinal());
		entityData.set(JOB, job.ordinal());
		entityData.set(SKIN, skin);
	}

	@Override
	protected Component getTypeName() {
		return Component.translatable("entity.crystalbound.city_person." + job().id());
	}

	// ---- life ----
	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new OpenDoorGoal(this, true));
		goalSelector.addGoal(2, new Chat());
		goalSelector.addGoal(2, new Browse());
		goalSelector.addGoal(2, new Walk());
		goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	boolean isNight() {
		long time = level().getOverworldClockTime();
		return number >= 0 && bed != null ? CityLife.asleep(job(), number, time) : time % 24000 > 12800 && time % 24000 < 23200;
	}

	/** From here on they run for a while. */
	void frighten() {
		scared = tickCount + 160;
		getNavigation().stop();
		if (isSleeping()) {
			stopSleeping();
		}
	}

	boolean isScared() {
		return tickCount < scared;
	}

	/** Through the streets, to the post or home, whatever the hour asks for. */
	private final class Walk extends Goal {
		private int pause;
		private Vec3 goal;
		private CityLife.Errand to;

		private Walk() {
			setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		private Vec3 next() {
			if (isScared()) {
				return Vec3.atBottomCenterOf(door != null ? door : blockPosition().offset(random.nextInt(20) - 10, 0, random.nextInt(20) - 10));
			}
			if (job().stays()) {
				return post != null && post.distToCenterSqr(position()) > 2 ? Vec3.atBottomCenterOf(post) : null;
			}
			if (isNight() && bed != null) {
				return Vec3.atBottomCenterOf(bed.distToCenterSqr(position()) > 200 && door != null ? door : bed);
			}
			if (job() == Job.CITIZEN && random.nextInt(5) < (level().getOverworldClockTime() % 24000 > 10500 ? 4 : 2)) {
				to = CityLife.errand(CityPerson.this, 44);
				if (to != null) {
					// Not all of them on the same stone.
					return Vec3.atBottomCenterOf(to.front()).add(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
				}
			}
			BlockPos walk = CityLife.walk(CityPerson.this, job() == Job.CHILD ? 16 : 30);
			return walk == null ? null : Vec3.atBottomCenterOf(walk);
		}

		@Override
		public boolean canUse() {
			if (isSleeping() || !isScared() && (isBusy() || pause-- > 0)) {
				return false;
			}
			if (isNight() && !job().stays() && bed != null && bed.distToCenterSqr(position()) < 5 && !isScared()) {
				if (level().getBlockState(bed).getBlock() instanceof BedBlock && !level().getBlockState(bed).getValue(BedBlock.OCCUPIED)) {
					startSleeping(bed);
				}
				pause = 200;
				return false;
			}
			to = null;
			goal = next();
			pause = 20 + random.nextInt(60);
			return goal != null && getNavigation().moveTo(goal.x, goal.y, goal.z, isScared() ? 1.3 : job() == Job.CHILD ? 0.95 : 0.62);
		}

		@Override
		public boolean canContinueToUse() {
			return !getNavigation().isDone() && !isSleeping() && partner == null;
		}

		@Override
		public void stop() {
			getNavigation().stop();
			pause = isNight() ? 10 : job() == Job.CHILD ? random.nextInt(25) : job() == Job.GUARD ? 20 + random.nextInt(50) : 20 + random.nextInt(110);
			if (to != null && !isScared() && to.front().closerToCenterThan(position(), 3.5)) {
				errand = to;
			}
			if (job() == Job.CHILD && random.nextInt(4) == 0 && !isNight()) {
				speak("child", 6, 50);
			}
		}
	}

	/** Two people meet, turn to each other and take turns in talking. */
	private final class Chat extends Goal {
		private static final int TURN = 56;
		private int age;
		private int topic;

		private Chat() {
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (partner != null) {
				return true;
			}
			if (!mayChat() || random.nextInt(12) != 0) {
				return false;
			}
			CityPerson other = level().getEntitiesOfClass(CityPerson.class, getBoundingBox().inflate(9, 3, 9), who -> who != CityPerson.this && who.mayChat()).stream()
					.min(java.util.Comparator.comparingDouble(CityPerson.this::distanceToSqr)).orElse(null);
			if (other == null) {
				return false;
			}
			partner = other;
			other.partner = CityPerson.this;
			begins = true;
			other.begins = false;
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			return partner != null && partner.isAlive() && !partner.isRemoved() && partner.partner == CityPerson.this && !isScared() && !partner.isNoAi() && age < TURN * 6 && (age < 120 || distanceTo(partner) < 5);
		}

		@Override
		public void start() {
			age = 0;
			topic = random.nextInt(TOPICS);
			getNavigation().stop();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (partner == null) {
				// The other one has gone in this very tick.
				return;
			}
			getLookControl().setLookAt(partner, 30, 30);
			if (distanceTo(partner) > 2.3) {
				if (begins && age % 10 == 0) {
					getNavigation().moveTo(partner, 0.62);
				}
				age++;
				return;
			}
			getNavigation().stop();
			// The one who begins has the first word of every pair.
			if (begins && age % (TURN * 2) == TURN / 2) {
				tell(CityPerson.this, "chat." + topic + ".a");
			} else if (begins && age % (TURN * 2) == TURN * 3 / 2) {
				tell(partner, "chat." + topic + ".b");
				topic = (topic + 1 + random.nextInt(TOPICS - 1)) % TOPICS;
			}
			age++;
		}

		private void tell(CityPerson who, String text) {
			who.speak(text, TURN - 6);
			who.swing(InteractionHand.MAIN_HAND);
			who.playSound(SoundEvents.VILLAGER_AMBIENT, 0.25F, 0.85F + who.skin() * 0.05F);
		}

		@Override
		public void stop() {
			if (partner != null && partner.partner == CityPerson.this) {
				partner.partner = null;
				partner.nextChat = partner.tickCount + 400 + random.nextInt(500);
			}
			partner = null;
			nextChat = tickCount + 400 + random.nextInt(500);
		}
	}

	private static final int TOPICS = 12;

	private boolean mayChat() {
		return job() == Job.CITIZEN && hamlet == 0 && partner == null && errand == null && tickCount > nextChat && isAlive() && !isNoAi() && !isSleeping() && !isScared() && !isNight();
	}

	/** Stands in front of a shop, a stall or the bard for a while and looks. */
	private final class Browse extends Goal {
		private int left;

		private Browse() {
			setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return errand != null && partner == null;
		}

		@Override
		public boolean canContinueToUse() {
			return left > 0 && !isScared();
		}

		@Override
		public void start() {
			left = 90 + random.nextInt(110) + (errand.job() == Job.BARD ? 200 : 0);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (errand == null) {
				return;
			}
			getLookControl().setLookAt(errand.look().getX() + 0.5, errand.look().getY() + 1.6, errand.look().getZ() + 0.5);
			if (left-- == 40) {
				swing(InteractionHand.MAIN_HAND);
				if (errand.job() == Job.BARD) {
					speak("listen", 3, 60);
				} else if (errand.job() == Job.STALL || errand.job() == Job.BAKERY) {
					setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BASKET[random.nextInt(BASKET.length)]));
					speak("buy", 4, 60);
				}
			}
		}

		@Override
		public void stop() {
			errand = null;
		}
	}

	/** A few words for a player who comes by. */
	private void hello(ServerLevel level) {
		if (tickCount < nextHello || partner != null || isSleeping() || isScared() || getTarget() != null || job() == Job.BARD) {
			return;
		}
		if (!(level.getNearestPlayer(this, 4.5) instanceof ServerPlayer player) || player.isSpectator() || !getSensing().hasLineOfSight(player)) {
			return;
		}
		nextHello = tickCount + 1200 + random.nextInt(1200);
		if (Crime.of(player, city()) != null || random.nextInt(3) == 0) {
			return;
		}
		long hour = level.getOverworldClockTime() % 24000;
		getLookControl().setLookAt(player);
		speak(job().fights() || job() == Job.CAPTAIN ? "hello.guard" : hour > 23000 || hour < 5000 ? "hello.morning" : hour < 11500 ? "hello.day" : "hello.evening", 4, 70);
		if (!job().fights()) {
			swing(InteractionHand.MAIN_HAND);
		}
	}

	/** Hammers in the forge, calls on the market, music in the street. Only while somebody can hear it. */
	private void work(ServerLevel level) {
		boolean day = !(level.getOverworldClockTime() % 24000 > 13000 && level.getOverworldClockTime() % 24000 < 23200);
		switch (job()) {
			case SMITH, GUILD_SMITH -> {
				if (day && tickCount % 24 == 0 && tickCount / 24 % 8 < 4 && level.getNearestPlayer(this, 28) != null) {
					swing(InteractionHand.MAIN_HAND);
					playSound(SoundEvents.ANVIL_PLACE, 0.16F, 1.5F + random.nextFloat() * 0.2F);
					Vec3 way = Vec3.directionFromRotation(0, getYRot()).scale(0.8);
					level.sendParticles(ParticleTypes.LAVA, getX() + way.x, getY() + 1, getZ() + way.z, 2, 0.1, 0.05, 0.1, 0);
				}
			}
			case STALL, BAKERY -> {
				if (day && speechEnds < tickCount && random.nextInt(500) == 0 && level.getNearestPlayer(this, 20) != null) {
					speak("call", 6, 70);
					swing(InteractionHand.MAIN_HAND);
					playSound(SoundEvents.VILLAGER_YES, 0.4F, 0.9F + random.nextFloat() * 0.2F);
				}
			}
			case BARD -> play(level);
			default -> {
			}
		}
	}

	private void play(ServerLevel level) {
		long hour = level.getOverworldClockTime() % 24000;
		Melody melody = Melody.of(city());
		if (hour > 17500 && hour < 23500 || isScared() || tickCount % melody.beat != 0) {
			return;
		}
		// Every tune twice, and then a rest.
		note = note >= melody.length() * 2 ? -60 : note + 1;
		if (note < 0 || note >= melody.length() * 2 || level.getNearestPlayer(this, 36) == null) {
			return;
		}
		float high = melody.high(note % melody.length());
		float low = melody.low(note % melody.length());
		if (high > 0) {
			level.playSound(null, getX(), getY() + 1.5, getZ(), melody.sound, SoundSource.RECORDS, 0.7F, high);
			level.sendParticles(ParticleTypes.NOTE, getX() + random.nextDouble() - 0.5, getY() + 2.3, getZ() + random.nextDouble() - 0.5, 0, high / 2, 0, 0, 1);
		}
		if (low > 0) {
			level.playSound(null, getX(), getY() + 1.5, getZ(), SoundEvents.NOTE_BLOCK_HARP, SoundSource.RECORDS, 0.45F, low);
			swing(InteractionHand.MAIN_HAND);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (hamlet == 0) {
			if (tickCount == speechEnds) {
				entityData.set(SPEECH, Component.empty());
			}
			work(level);
			if (tickCount % 20 == getId() % 20) {
				hello(level);
			}
		}
		if (isSleeping() && !isNight()) {
			stopSleeping();
		}
		if (tickCount % 40 == 0 && getHealth() < getMaxHealth() && !job().fights()) {
			heal(1);
		}
		if (job().stays() && post != null && getNavigation().isDone() && getTarget() == null && post.distToCenterSqr(position()) < 2 && tickCount % 60 == 0 && level.getNearestPlayer(this, 7) == null) {
			setYRot(CityLife.yaw(this));
			setYHeadRot(getYRot());
			setYBodyRot(getYRot());
		}
	}

	// ---- in danger ----
	/** Only a blow or a shot that was meant for them counts. Whoever swings a wide blade or calls a storm beside them hurts nobody here. */
	static boolean isMeant(DamageSource source, Entity victim) {
		Entity direct = source.getDirectEntity();
		return direct instanceof ServerPlayer player ? Crime.aimed(player, victim) : direct instanceof AbstractArrow || direct instanceof Bolt bolt && bolt.isPlainShot();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() instanceof Player player) {
			if (hamlet != 0 || job() == Job.CHILD) {
				return false;
			}
			if (!isMeant(source, this) || !(player instanceof ServerPlayer attacker)) {
				return false;
			}
			boolean hurt = super.hurtServer(level, source, damage);
			if (hurt && isAlive()) {
				Crime.hit(attacker, this);
			}
			return hurt;
		}
		return (isHarmful(source) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurtServer(level, source, damage);
	}

	/** Whether something that is not a player can hurt them. They do not fall off a wall or drown while nobody looks. */
	protected boolean isHarmful(DamageSource source) {
		return false;
	}

	@Override
	public void die(DamageSource source) {
		super.die(source);
		if (level() instanceof ServerLevel level) {
			CityLife.died(level, this);
			if (source.getEntity() instanceof ServerPlayer player) {
				Crime.killed(player, this);
			}
		}
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected boolean shouldDropLoot(ServerLevel level) {
		return false;
	}

	@Override
	public boolean shouldDropExperience() {
		return false;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return job().fights() && super.canBeSeenAsEnemy();
	}

	/** People make way instead of pushing whoever stands in the door. */
	@Override
	public boolean isPushable() {
		return !job().stays() && !isSleeping() && super.isPushable();
	}

	// ---- talk ----
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!isAlive() || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer server) {
			if (isSleeping()) {
				say(server, "sleeps");
				return InteractionResult.SUCCESS;
			}
			getLookControl().setLookAt(player);
			if (hamlet != 0) {
				HamletShops.open(server, this);
				return InteractionResult.SUCCESS;
			}
			CitySite site = Cities.site(city());
			if (job() != Job.CAPTAIN && site != null && Crime.of(server, city()) != null) {
				say(server, job().fights() ? "wanted_guard" : "wanted");
			} else {
				Shops.open(server, this);
			}
		}
		return InteractionResult.SUCCESS;
	}

	public void say(ServerPlayer player, String text, Object... with) {
		player.sendSystemMessage(Component.translatable("message.crystalbound.townsman", getDisplayName(), Component.translatable("message.crystalbound.city." + text, with)));
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.VILLAGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.VILLAGER_DEATH;
	}
}
