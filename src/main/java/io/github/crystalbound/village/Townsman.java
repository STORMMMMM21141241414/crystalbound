package io.github.crystalbound.village;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.guild.contract.Standing;
import io.github.crystalbound.skill.Skills;
import io.github.crystalbound.worldgen.RareBiome;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Whoever works in the special houses of a village. */
public class Townsman extends AbstractVillager {
	public enum Role {
		/** The master of the Hunter Guild. */
		HUNTER(false), ESSENCE_TRADER(false), TRAINER(false), HEALER(false), MAP_KEEPER(false), GUARD(true);

		final boolean fights;

		Role(boolean fights) {
			this.fights = fights;
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		static Role parse(String id) {
			for (Role role : values()) {
				if (role.id().equals(id)) {
					return role;
				}
			}
			return HUNTER;
		}
	}

	private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(Townsman.class, EntityDataSerializers.INT);
	private static final int DAY = 24000;
	/** Until the healer helps the same player again. */
	public static final int HEALING_PAUSE = 6000;
	public static final int MAP_PRICE = 8;
	public static final int RESET_PRICE = 20;
	/** How long a second click still means yes. */
	private static final int CONFIRM = 200;
	private static final int SEARCH = 100;

	private final Map<UUID, Long> healed = new HashMap<>();
	private final Map<UUID, Long> asked = new HashMap<>();
	private long stocked = -1;
	private boolean ready;

	public Townsman(EntityType<? extends Townsman> type, Level level) {
		super(type, level);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.ATTACK_DAMAGE, 9)
				.add(Attributes.ARMOR, 10).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(ROLE, 0);
	}

	public Role role() {
		return Role.values()[Math.floorMod(entityData.get(ROLE), Role.values().length)];
	}

	public void setRole(Role role) {
		entityData.set(ROLE, role.ordinal());
		offers = null;
		ready = false;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putString("role", role().id());
		output.putLong("stocked", stocked);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		var kept = offers;
		setRole(Role.parse(input.getStringOr("role", "hunter")));
		offers = kept;
		stocked = input.getLongOr("stocked", -1);
	}

	@Override
	protected Component getTypeName() {
		return Component.translatable("entity.crystalbound.townsman." + role().id());
	}

	// ---- life ----

	/** The role is only known after loading. */
	private void settle() {
		ready = true;
		boolean guard = role().fights;
		if (!hasHome()) {
			setHomeTo(blockPosition(), guard ? 24 : 5);
		}
		goalSelector.removeAllGoals(goal -> true);
		targetSelector.removeAllGoals(goal -> true);
		goalSelector.addGoal(0, new FloatGoal(this));
		if (guard) {
			setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SPEAR));
			goalSelector.addGoal(2, new MeleeAttackGoal(this, 0.9, true));
			targetSelector.addGoal(1, new HurtByTargetGoal(this, Player.class, AbstractVillager.class));
			targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, (enemy, level) -> threatens(enemy) && isWithinHome(enemy.blockPosition())));
		} else {
			goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
			goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
		}
		goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.55));
		goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 7));
		goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.45, guard ? 0.004F : 0.001F));
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	/** Peaceful companions may live near a village. */
	private static boolean threatens(LivingEntity enemy) {
		return enemy instanceof Enemy && !(enemy instanceof Creeper) && (!(enemy instanceof PalEntity pal) || pal.getTarget() != null);
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		if (!ready) {
			settle();
		}
		super.customServerAiStep(level);
		if (tickCount % 20 == 0 && getHealth() < getMaxHealth()) {
			heal(1);
		}
	}

	/** Only guards are in danger, and not from the people they protect. */
	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (!role().fights || source.getEntity() instanceof Player) || super.isInvulnerableTo(level, source);
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return role().fights && super.canBeSeenAsEnemy();
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return null;
	}

	// ---- work ----

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!isAlive() || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer server) {
			switch (role()) {
				case HUNTER -> Guild.open(server, this);
				case ESSENCE_TRADER -> trade(server);
				case HEALER -> heal(server);
				case TRAINER -> train(server);
				case MAP_KEEPER -> sellMap(server);
				case GUARD -> say(server, "guard");
			}
		}
		return InteractionResult.SUCCESS;
	}

	private void say(ServerPlayer player, String text, Object... with) {
		player.sendSystemMessage(Component.translatable("message.crystalbound.townsman", getDisplayName(), Component.translatable("message.crystalbound.townsman." + text, with)));
	}

	/** True for the second click within ten seconds. */
	private boolean confirmed(ServerPlayer player) {
		Long before = asked.remove(player.getUUID());
		if (before != null && level().getGameTime() - before <= CONFIRM) {
			return true;
		}
		asked.put(player.getUUID(), level().getGameTime());
		return false;
	}

	private void trade(ServerPlayer player) {
		if (isTrading()) {
			return;
		}
		long today = level().getGameTime() / DAY;
		if (today != stocked) {
			stocked = today;
			getOffers().forEach(MerchantOffer::resetUses);
		}
		// One essence less while the village is thankful.
		int less = player.getAttachedOrElse(Standing.SALE, 0) > 0 ? -1 : 0;
		getOffers().forEach(offer -> offer.setSpecialPriceDiff(less));
		setTradingPlayer(player);
		openTradingScreen(player, getDisplayName(), 1);
	}

	@Override
	protected void updateTrades(ServerLevel level) {
		if (role() == Role.ESSENCE_TRADER) {
			for (Element given : Element.values()) {
				for (Element wanted : Element.values()) {
					if (given != wanted && given != Element.NEUTRAL && wanted != Element.NEUTRAL) {
						getOffers().add(new MerchantOffer(new ItemCost(ModItems.essence(given), 3), new ItemStack(ModItems.essence(wanted)), 64, 0, 0));
					}
				}
			}
		}
	}

	@Override
	protected void rewardTradeXp(MerchantOffer offer) {
	}

	@Override
	public boolean showProgressBar() {
		return false;
	}

	private void heal(ServerPlayer player) {
		long now = level().getGameTime();
		Long before = healed.get(player.getUUID());
		boolean sick = player.getActiveEffects().stream().anyMatch(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL);
		if (player.getHealth() >= player.getMaxHealth() && !sick) {
			say(player, "healthy");
		} else if (before != null && now - before < HEALING_PAUSE) {
			say(player, "resting", (HEALING_PAUSE - (now - before)) / 1200 + 1);
		} else {
			healed.put(player.getUUID(), now);
			player.setHealth(player.getMaxHealth());
			List.copyOf(player.getActiveEffects()).stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).forEach(e -> player.removeEffect(e.getEffect()));
			player.clearFire();
			player.level().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 10, 0.4, 0.5, 0.4, 0);
			player.level().playSound(null, player, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.5F, 1.7F);
			say(player, "healed");
		}
	}

	private void train(ServerPlayer player) {
		if (Progression.get(player).skills().learned().isEmpty()) {
			say(player, "nothing_learned");
		} else if (player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ModItems.ESSENCE_TAG), 0, player.inventoryMenu.getCraftSlots()) < RESET_PRICE) {
			say(player, "needs_essence", RESET_PRICE);
		} else if (confirmed(player)) {
			player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ModItems.ESSENCE_TAG), RESET_PRICE, player.inventoryMenu.getCraftSlots());
			Skills.reset(player);
			say(player, "reset");
		} else {
			say(player, "reset_offer", RESET_PRICE);
		}
	}

	/** The strongest boss that the player can hope to defeat. */
	public static RareBiome goal(int level) {
		return List.of(RareBiome.values()).stream().filter(biome -> biome.bossLevel() <= Math.max(5, level + 2)).max(Comparator.comparingInt(RareBiome::bossLevel)).orElse(RareBiome.MIST_MARSH);
	}

	private void sellMap(ServerPlayer player) {
		int price = MAP_PRICE * (100 - player.getAttachedOrElse(Standing.SALE, 0)) / 100;
		RareBiome goal = goal(Progression.get(player).level());
		Component place = Component.translatable("biome.crystalbound." + goal.id());
		if (player.getInventory().countItem(Items.EMERALD) < price) {
			say(player, "needs_emeralds", place, goal.bossLevel(), price);
		} else if (confirmed(player)) {
			ItemStack map = map(player.level(), blockPosition(), goal);
			if (map.isEmpty()) {
				say(player, "no_map", place);
				return;
			}
			Quests.take(player, Items.EMERALD, price);
			player.getInventory().placeItemBackInInventory(map);
			player.level().playSound(null, this, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.NEUTRAL, 1, 1);
			say(player, "map", place);
		} else {
			say(player, "map_offer", place, goal.bossLevel(), price);
		}
	}

	private static ItemStack map(ServerLevel level, BlockPos from, RareBiome goal) {
		var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		HolderSet<Structure> arenas = HolderSet.direct(List.of(RareBiome.values()).stream().filter(biome -> biome.bossLevel() == goal.bossLevel())
				.map(biome -> structures.getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(biome.id() + "_arena")))).toList());
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, arenas, from, SEARCH, false);
		if (found == null) {
			return ItemStack.EMPTY;
		}
		BlockPos arena = found.getFirst();
		ItemStack map = MapItem.create(level, arena.getX(), arena.getZ(), (byte) 2, true, true);
		MapItem.renderBiomePreviewMap(level, map);
		MapItemSavedData.addTargetDecoration(map, arena, "+", MapDecorationTypes.RED_X);
		map.set(DataComponents.ITEM_NAME, Component.translatable("item.crystalbound.arena_map", Component.translatable("biome.crystalbound." + goal.id())));
		return map;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return role().fights ? null : SoundEvents.VILLAGER_AMBIENT;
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
