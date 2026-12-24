package io.github.crystalbound.nether;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.tier.ChestLoot;
import io.github.crystalbound.tier.Tier;
import io.github.crystalbound.tier.Tiers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

/** The ghost of a merchant whose caravan was buried in ash. He has one Epic part left. */
public final class AshMerchant extends AbstractVillager {
	private static final int PRICE = 48;
	/** Of the places in the Nether. */
	private static final int DANGER = 41;

	public AshMerchant(EntityType<? extends AshMerchant> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.4).add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
		goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
		goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 10));
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level && tickCount % 12 == 0) {
			level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1, getZ(), 6, 0.4, 0.7, 0.4, 0.01);
			level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.3, getZ(), 1, 0.3, 0.1, 0.3, 0.01);
		}
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!isAlive() || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer server && !isTrading()) {
			if (getOffers().stream().allMatch(MerchantOffer::isOutOfStock)) {
				Halls.say(server, "merchant_done");
			}
			setTradingPlayer(server);
			openTradingScreen(server, getDisplayName(), 1);
		}
		return InteractionResult.SUCCESS;
	}

	/** One Epic piece, and what a traveller of the Nether needs. */
	@Override
	protected void updateTrades(ServerLevel level) {
		// Epic gear of a biome. What bosses leave has to be won.
		ItemStack part;
		do {
			part = ChestLoot.of(Tier.EPIC, DANGER, getRandom());
		} while (!Tiers.isGear(part));
		getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, PRICE), part, 1, 0, 0));
		getOffers().add(new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 6), new ItemStack(Items.FIRE_CHARGE, 4), 8, 0, 0));
		getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 5), new ItemStack(Items.GOLDEN_CARROT, 6), 6, 0, 0));
		getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD, 12), new ItemStack(ModItems.MEMORY_SHARD), 2, 0, 0));
	}

	@Override
	protected void rewardTradeXp(MerchantOffer offer) {
	}

	@Override
	public boolean showProgressBar() {
		return false;
	}

	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return null;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.SOUL_ESCAPE.value();
	}

	@Override
	public SoundEvent getNotifyTradeSound() {
		return SoundEvents.VEX_AMBIENT;
	}
}
