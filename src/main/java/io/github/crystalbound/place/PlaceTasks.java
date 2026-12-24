package io.github.crystalbound.place;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Role;
import io.github.crystalbound.core.WorldLevel;
import io.github.crystalbound.entity.CompanionSpawner;
import io.github.crystalbound.entity.Habitat;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.mixin.MobAccessor;
import io.github.crystalbound.tier.ChestLoot;
import io.github.crystalbound.tier.Tier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What happens at each kind of place, and when its last chest opens. */
final class PlaceTasks {
	/** From a wreck, for a merchant. */
	static final Item CARGO = ModItems.item("merchant_cargo", Item::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).component(DataComponents.LORE,
			new ItemLore(List.of(Component.translatable("item.crystalbound.merchant_cargo.info").withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))))));
	private static final int TOLL = 5;
	private static final int WAVES = 3;
	/** Stages of a bridge. */
	private static final int CALM = 1;
	private static final int PAID = 2;
	private static final int FIGHT = 3;
	private static final int ROCKS = 90;
	private static final int WARNING = 25;
	/** Never sold out. */
	private static final int ENDLESS = 9999;

	private PlaceTasks() {
	}

	/** Whether the last chest opens. */
	static boolean open(Site site) {
		return switch (site.piece.kind()) {
			// The way up is the task.
			case FALLEN_WATCHTOWER, GIANTS_TABLE -> true;
			default -> site.state().done();
		};
	}

	private static Component text(String name, Object... values) {
		return Component.translatable("message.crystalbound.place." + name, values);
	}

	static void tick(Site site) {
		PlaceState state = site.state();
		if (!state.done()) {
			for (ServerPlayer player : site.players) {
				if (site.piece.distance(player.blockPosition()) < 3 && site.greeted.add(player.getUUID())) {
					player.sendSystemMessage(text("hint_" + site.piece.kind().id()).copy().withStyle(ChatFormatting.GRAY));
				}
			}
		}
		if (site.players.isEmpty()) {
			return;
		}
		switch (site.piece.kind()) {
			case FALLEN_WATCHTOWER -> watchtower(site, state);
			case HUNTERS_REST -> rest(site, state);
			case SUNKEN_CARAVAN -> caravan(site, state);
			case TOLL_BRIDGE -> bridge(site, state);
			case OLD_BATTLEFIELD -> battlefield(site, state);
			case WINDMILL_FARM -> farm(site, state);
			case FORGOTTEN_MINE -> mine(site, state);
			case SMUGGLERS_DEN -> den(site, state);
			case STAR_OBSERVATORY, GIANTS_TABLE -> {
			}
		}
	}

	/** Nobody is here any more. Fights begin anew the next time. */
	static void leave(Site site) {
		site.noBar();
		PlaceState state = site.state();
		if (!state.done() && (site.piece.kind() == PlaceKind.OLD_BATTLEFIELD || site.piece.kind() == PlaceKind.FORGOTTEN_MINE)) {
			state.mobs().stream().map(site.level::getEntity).filter(java.util.Objects::nonNull).forEach(Entity::discard);
			site.save(state.with(List.of()).at(0));
		}
	}

	private static void solved(Site site) {
		site.noBar();
		site.save(site.state().solved());
		sound(site, site.piece.middle(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.7F, 1);
		site.players.forEach(player -> player.sendSystemMessage(text("done_" + site.piece.kind().id()).copy().withStyle(ChatFormatting.GOLD)));
		for (BlockPos chest : site.piece.marks("chest")) {
			site.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, chest.getX() + 0.5, chest.getY() + 0.8, chest.getZ() + 0.5, 24, 0.5, 0.4, 0.5, 0);
		}
	}

	private static void sound(Site site, BlockPos pos, SoundEvent sound, float volume, float pitch) {
		if (site.piece.marks("chest").isEmpty()) {
			site.level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
			return;
		}
		site.players.forEach(player -> site.level.playSound(null, player.blockPosition(), sound, SoundSource.BLOCKS, volume, pitch));
	}

	private static void give(ServerPlayer player, ItemStack stack) {
		player.getInventory().placeItemBackInInventory(stack);
	}

	private static int danger(Site site) {
		return ChestLoot.danger(site.level, site.piece.middle());
	}

	private static void more(LivingEntity mob, net.minecraft.core.Holder<Attribute> attribute, String name, double amount) {
		mob.getAttribute(attribute).addOrReplacePermanentModifier(new AttributeModifier(Crystalbound.id("place_" + name), amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	}

	// ---- Fallen Watchtower ----

	private static void watchtower(Site site, PlaceState state) {
		BlockPos top = site.piece.mark("top");
		for (ServerPlayer player : site.within(top, 4.5)) {
			if (state.players().contains(player.getUUID()) || site.searching || Math.abs(player.getY() - top.getY()) > 2) {
				continue;
			}
			site.searching = true;
			player.sendOverlayMessage(text("looking"));
			PlaceMaps.around(site.level, site.piece.middle()).thenAcceptAsync(marks -> {
				site.searching = false;
				if (player.isRemoved()) {
					return;
				}
				site.save(site.state().got(player.getUUID()).solved());
				if (marks.isEmpty()) {
					player.sendSystemMessage(text("nothing_far"));
					return;
				}
				give(player, PlaceMaps.draw(site.level, site.piece.middle(), marks, "watchtower_map"));
				site.level.playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 1, 1);
				player.sendSystemMessage(text("marked").copy().withStyle(ChatFormatting.GOLD));
				marks.forEach(mark -> player.sendSystemMessage(PlaceMaps.describe(site.piece.middle(), mark)));
			}, site.level.getServer());
			return;
		}
	}

	// ---- Hunter's Rest ----

	/** The contract: an old and strong creature of the biome. // LINK: Contracts (a camp could offer the daily contracts of the guild as well) */
	private static void contract(Site site, ServerPlayer player) {
		PlaceState state = site.state();
		if (state.done()) {
			player.sendOverlayMessage(text("contract_done"));
			return;
		}
		if (state.stage() == 1) {
			player.sendOverlayMessage(text("contract_open"));
			return;
		}
		RandomSource random = site.level.getRandom();
		BlockPos at = null;
		for (int i = 0; i < 40 && at == null; i++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double far = site.piece.kind().reach + 12 + random.nextInt(14);
			int x = site.piece.middle().getX() + (int) (Math.cos(angle) * far);
			int z = site.piece.middle().getZ() + (int) (Math.sin(angle) * far);
			if (site.level.isLoaded(new BlockPos(x, 0, z))) {
				BlockPos ground = new BlockPos(x, site.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
				at = site.level.getFluidState(ground.below()).isEmpty() ? ground : null;
			}
		}
		if (at == null) {
			player.sendOverlayMessage(text("contract_none"));
			return;
		}
		EntityType<PalEntity> type = prey(site.level, at);
		PalEntity prey = site.appear(type, at, null);
		prey.setCustomName(text("old", type.getDescription()));
		prey.setPalLevel(Math.clamp(danger(site) + 2, 1, WorldLevel.MAX));
		more(prey, Attributes.SCALE, "size", 0.45);
		more(prey, Attributes.MAX_HEALTH, "health", 1.2);
		prey.setHealth(prey.getMaxHealth());
		prey.setHomeTo(at, 24);
		site.save(state.with(List.of(prey.getUUID())).at(1));
		site.level.addFreshEntity(prey);
		site.level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, 1);
		player.sendSystemMessage(text("contract", prey.getCustomName(), prey.palLevel(), way(site.piece.middle(), at)));
	}

	private static Component way(BlockPos from, BlockPos to) {
		return text("way_" + PlaceMaps.way(to.getX() - from.getX(), to.getZ() - from.getZ()));
	}

	/** One that lives here on land and comes alone. */
	private static EntityType<PalEntity> prey(ServerLevel level, BlockPos pos) {
		List<EntityType<PalEntity>> kinds = ModEntities.PALS.stream().filter(type -> level.getBiome(pos).value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream()
				.anyMatch(entry -> entry.value().type() == type)).filter(type -> {
					PalEntity one = type.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
					return one.habitat() != Habitat.WATER && one.species().role() != Role.ALPHA && one.species().role() != Role.SWARM;
				}).toList();
		return kinds.isEmpty() ? ModEntities.MOSSBUCK : kinds.get(level.getRandom().nextInt(kinds.size()));
	}

	private static void rest(Site site, PlaceState state) {
		if (state.done() || state.stage() == 0) {
			return;
		}
		List<Mob> prey = site.mobs(Places.INTERVAL);
		if (!prey.isEmpty()) {
			Mob mob = prey.getFirst();
			site.bar(mob.getCustomName(), BossEvent.BossBarColor.GREEN, mob.getHealth() / mob.getMaxHealth());
			if (site.level.getGameTime() % 20 == 0) {
				for (ServerPlayer player : site.players) {
					if (!mob.closerThan(player, 12)) {
						player.sendOverlayMessage(text("prey", (int) mob.distanceTo(player), way(player.blockPosition(), mob.blockPosition())));
					}
				}
			}
		} else if (site.state().mobs().isEmpty()) {
			solved(site);
		}
	}

	// ---- Sunken Caravan ----

	private static void caravan(Site site, PlaceState state) {
		if (state.stage() == 0 && !site.within(site.piece.middle(), 26).isEmpty() && site.level.getDifficulty() != Difficulty.PEACEFUL) {
			site.save(state.at(1));
			for (BlockPos at : site.piece.marks("drowned")) {
				Mob drowned = site.appear(EntityType.DROWNED, at, null);
				// They float beside the wreck, no floor needed.
				drowned.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
				drowned.setHomeTo(site.piece.middle(), 14);
				site.level.addFreshEntity(drowned);
			}
		}
	}

	private static void cargo(Site site, ServerPlayer player) {
		PlaceState state = site.state();
		if (state.players().contains(player.getUUID())) {
			player.sendOverlayMessage(text("cargo_again"));
			return;
		}
		ItemStack cargo = new ItemStack(CARGO);
		CompoundTag tag = new CompoundTag();
		tag.putInt("danger", danger(site));
		cargo.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		give(player, cargo);
		site.save(state.got(player.getUUID()).solved());
		site.level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.BLOCKS, 1, 0.8F);
		player.sendSystemMessage(text("cargo").copy().withStyle(ChatFormatting.GOLD));
	}

	/** Any villager or townsman takes the cargo and pays for it. */
	static void deliver(ServerPlayer player, LivingEntity merchant) {
		ItemStack cargo = player.getMainHandItem();
		int danger = Math.max(1, cargo.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr("danger", 1));
		cargo.shrink(1);
		give(player, new ItemStack(Items.EMERALD, 8 + danger / 3));
		give(player, new ItemStack(PlaceBlocks.treasure(PlaceKind.SUNKEN_CARAVAN)));
		ChestLoot.chest(danger, ChestLoot.luck(player), player.getRandom()).stream().filter(stack -> !stack.is(Items.EMERALD)).forEach(stack -> give(player, stack));
		player.level().playSound(null, merchant.blockPosition(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1, 1);
		player.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, merchant.getX(), merchant.getY() + 1.4, merchant.getZ(), 20, 0.4, 0.5, 0.4, 0);
		player.sendSystemMessage(text("cargo_paid").copy().withStyle(ChatFormatting.GOLD));
	}

	// ---- Toll Bridge ----

	private static void bridge(Site site, PlaceState state) {
		if (state.done()) {
			return;
		}
		if (state.stage() == 0) {
			if (site.level.getDifficulty() == Difficulty.PEACEFUL) {
				return;
			}
			List<Mob> bandits = new ArrayList<>();
			site.piece.marks("bandit").forEach(at -> bandits.add(site.appear(EntityType.VINDICATOR, at, text("bandit"))));
			site.piece.marks("archer").forEach(at -> bandits.add(site.appear(EntityType.PILLAGER, at, text("bandit"))));
			Mob captain = site.appear(EntityType.VINDICATOR, site.piece.mark("captain"), text("captain"));
			more(captain, Attributes.MAX_HEALTH, "health", 1);
			more(captain, Attributes.SCALE, "size", 0.15);
			captain.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			bandits.add(captain);
			for (Mob bandit : bandits) {
				bandit.setHomeTo(bandit.blockPosition(), 3);
				calm(bandit);
			}
			site.save(state.with(bandits.stream().map(Entity::getUUID).toList()).at(CALM));
			bandits.forEach(site.level::addFreshEntity);
			return;
		}
		List<Mob> bandits = site.mobs(Places.INTERVAL);
		if (state.stage() != FIGHT) {
			// The game gives them their goals back whenever the chunk is loaded.
			bandits.forEach(PlaceTasks::calm);
			return;
		}
		site.total = Math.max(site.total, bandits.size());
		if (bandits.isEmpty() && site.state().mobs().isEmpty()) {
			gate(site);
			solved(site);
		} else {
			site.bar(text("bandits"), BossEvent.BossBarColor.RED, bandits.size() / (double) site.total);
			bandits.forEach(bandit -> attack(site, bandit));
		}
	}

	private static void calm(Mob mob) {
		((MobAccessor) mob).crystalbound$targets().removeAllGoals(goal -> true);
		mob.setTarget(null);
	}

	/** On the nearest player who can be fought. */
	private static void attack(Site site, Mob mob) {
		mob.clearHome();
		if (((MobAccessor) mob).crystalbound$targets().getAvailableGoals().isEmpty()) {
			((MobAccessor) mob).crystalbound$targets().addGoal(1, new NearestAttackableTargetGoal<>(mob, Player.class, false));
		}
		if (mob.getTarget() == null) {
			site.players.stream().filter(mob::canAttack).min(Comparator.comparingDouble(mob::distanceToSqr)).ifPresent(mob::setTarget);
		}
	}

	private static void gate(Site site) {
		for (BlockPos bar : site.piece.marks("gate")) {
			if (site.level.getBlockState(bar).is(Blocks.IRON_BARS)) {
				site.level.setBlockAndUpdate(bar, Blocks.AIR.defaultBlockState());
			}
		}
		site.level.playSound(null, site.piece.mark("gate"), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.4F, 0.6F);
	}

	/** A player has hit somebody of the place or broken its gate. */
	static void hurt(Site site) {
		PlaceState state = site.state();
		if (site.piece.kind() == PlaceKind.TOLL_BRIDGE && !state.done() && (state.stage() == CALM || state.stage() == PAID)) {
			site.save(state.at(FIGHT));
			site.players.forEach(player -> player.sendSystemMessage(text("bandits_angry").copy().withStyle(ChatFormatting.RED)));
			site.level.playSound(null, site.piece.mark("captain"), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8, 1);
		}
	}

	/** Returns whether the click meant something. */
	static boolean talk(Site site, ServerPlayer player, LivingEntity who) {
		PlaceState state = site.state();
		if (site.piece.kind() != PlaceKind.TOLL_BRIDGE || state.stage() != CALM && state.stage() != PAID || state.done()) {
			return false;
		}
		if (state.stage() == PAID) {
			player.sendOverlayMessage(text("toll_paid"));
		} else if (!player.isShiftKeyDown() && site.goal == null) {
			// The first click only asks.
			site.goal = new PlaceMaps.Mark(site.piece.middle(), Component.empty(), null);
			player.sendSystemMessage(text("toll", TOLL));
			site.level.playSound(null, who.blockPosition(), SoundEvents.VINDICATOR_AMBIENT, SoundSource.HOSTILE, 1, 0.8F);
		} else if (player.getInventory().countItem(Items.EMERALD) < TOLL && !player.hasInfiniteMaterials()) {
			player.sendOverlayMessage(text("toll_poor", TOLL));
		} else {
			player.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.EMERALD), player.hasInfiniteMaterials() ? 0 : TOLL, player.inventoryMenu.getCraftSlots());
			site.save(state.at(PAID));
			gate(site);
			player.sendSystemMessage(text("toll_thanks"));
		}
		return true;
	}

	/** Somebody wants the last chest too early. */
	static void touched(Site site, ServerPlayer player) {
		player.sendOverlayMessage(text("locked_" + site.piece.kind().id()));
		player.level().playSound(null, player.blockPosition(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.8F, 1);
		hurt(site);
	}

	// ---- Old Battlefield ----

	private static void battlefield(Site site, PlaceState state) {
		if (state.done()) {
			return;
		}
		BlockPos middle = site.piece.mark("middle");
		boolean night = site.level.isDarkOutside();
		if (state.stage() == 0) {
			if (night && site.level.getDifficulty() != Difficulty.PEACEFUL && !site.within(middle, 14).isEmpty()) {
				wave(site, 1);
			}
			return;
		}
		List<Mob> soldiers = site.mobs(Places.INTERVAL);
		site.total = Math.max(site.total, soldiers.size());
		if (!site.state().mobs().isEmpty()) {
			site.bar(text("wave", state.stage(), WAVES), BossEvent.BossBarColor.PURPLE, soldiers.size() / (double) Math.max(1, site.total));
			soldiers.forEach(soldier -> attack(site, soldier));
			site.wait = 60;
		} else if (state.stage() == WAVES) {
			solved(site);
		} else {
			site.bar(text("wave", state.stage() + 1, WAVES), BossEvent.BossBarColor.PURPLE, 1 - site.wait / 60.0);
			site.wait -= Places.INTERVAL;
			if (site.wait <= 0) {
				wave(site, state.stage() + 1);
			}
		}
	}

	private static void wave(Site site, int number) {
		List<Mob> soldiers = new ArrayList<>();
		List<BlockPos> places = site.piece.marks("wave");
		int count = 3 + number * 2 + 2 * (site.players.size() - 1);
		for (int i = 0; i < count; i++) {
			boolean archer = i % 3 == 2;
			soldiers.add(soldier(site, archer ? EntityType.SKELETON : EntityType.ZOMBIE, places.get((i + number) % places.size()), text("soldier"),
					archer ? Items.BOW : i % 2 == 0 ? Items.IRON_SWORD : Items.STONE_SWORD, i % 3 == 0 ? Items.IRON_HELMET : Items.CHAINMAIL_HELMET));
		}
		if (number == WAVES) {
			Mob captain = soldier(site, EntityType.ZOMBIE, places.getFirst(), text("fallen_captain"), Items.IRON_AXE, Items.IRON_HELMET);
			captain.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
			more(captain, Attributes.MAX_HEALTH, "health", 2.5);
			more(captain, Attributes.SCALE, "size", 0.35);
			soldiers.add(captain);
		}
		site.total = soldiers.size();
		site.save(site.state().with(soldiers.stream().map(Entity::getUUID).toList()).at(number));
		for (Mob soldier : soldiers) {
			site.level.addFreshEntity(soldier);
			soldier.setHealth(soldier.getMaxHealth());
			site.level.sendParticles(ParticleTypes.SOUL, soldier.getX(), soldier.getY() + 0.3, soldier.getZ(), 14, 0.4, 0.3, 0.4, 0.03);
			site.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState()), soldier.getX(), soldier.getY() + 0.2, soldier.getZ(), 20, 0.4, 0.2, 0.4, 0);
		}
		site.level.playSound(null, site.piece.middle(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(), SoundSource.HOSTILE, 3, 0.7F);
		site.say("wave_comes", number, WAVES);
	}

	/** Helmets, so that the sun does not end the fight. */
	private static Mob soldier(Site site, EntityType<? extends Mob> type, BlockPos at, Component name, Item weapon, Item helmet) {
		Mob soldier = site.appear(type, at, name);
		if (soldier instanceof net.minecraft.world.entity.monster.zombie.Zombie zombie) {
			zombie.setBaby(false);
		}
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			soldier.setItemSlot(slot, ItemStack.EMPTY);
			soldier.setDropChance(slot, 0);
		}
		soldier.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
		ItemStack hat = new ItemStack(helmet);
		hat.set(DataComponents.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
		soldier.setItemSlot(EquipmentSlot.HEAD, hat);
		return soldier;
	}

	/** A weapon of this place, almost broken. Materials or a repair kit bring it back. */
	private static void weapon(Site site, ServerPlayer player, BlockPos pos) {
		ItemStack weapon = new ItemStack(Items.IRON_SWORD);
		for (int i = 0; i < 60; i++) {
			ItemStack found = ChestLoot.of(i < 40 && danger(site) > 10 ? Tier.RARE : Tier.COMMON, danger(site), site.level.getRandom());
			if (found.isDamageableItem() && !found.has(DataComponents.EQUIPPABLE)) {
				weapon = found;
				break;
			}
		}
		weapon.setDamageValue(weapon.getMaxDamage() - 3);
		site.level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		site.level.playSound(null, pos, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.BLOCKS, 1, 0.8F);
		give(player, weapon);
		player.sendOverlayMessage(text("weapon"));
	}

	// ---- Windmill Farm ----

	private static void farm(Site site, PlaceState state) {
		if (state.done()) {
			home(site, 16);
			return;
		}
		if (state.stage() == 0) {
			if (site.players.stream().noneMatch(player -> site.piece.distance(player.blockPosition()) < 20)) {
				return;
			}
			List<Mob> monsters = new ArrayList<>();
			if (site.level.getDifficulty() != Difficulty.PEACEFUL) {
				List<BlockPos> places = site.piece.marks("monster");
				for (int i = 0; i < places.size(); i++) {
					EntityType<? extends Mob> type = i % 3 == 2 ? EntityType.SPIDER : EntityType.HUSK;
					Mob monster = site.appear(type, places.get(i), null);
					monster.setHomeTo(site.piece.middle(), site.piece.kind().reach);
					monsters.add(monster);
				}
			}
			site.save(state.with(monsters.stream().map(Entity::getUUID).toList()).at(1));
			monsters.forEach(site.level::addFreshEntity);
			return;
		}
		List<Mob> monsters = site.mobs(Places.INTERVAL);
		if (site.state().mobs().isEmpty()) {
			solved(site);
			// LINK: Cities.near (the farmer could be known in the nearest city)
			MerchantOffers food = new MerchantOffers();
			food.add(offer(Items.EMERALD, 1, new ItemStack(Items.BREAD, 12)));
			food.add(offer(Items.EMERALD, 1, new ItemStack(Items.BAKED_POTATO, 14)));
			food.add(offer(Items.EMERALD, 1, new ItemStack(Items.PUMPKIN_PIE, 8)));
			food.add(offer(Items.EMERALD, 1, new ItemStack(Items.COOKED_BEEF, 8)));
			food.add(offer(Items.EMERALD, 2, new ItemStack(Items.GOLDEN_CARROT, 10)));
			food.add(offer(Items.EMERALD, 1, new ItemStack(Items.HAY_BLOCK, 4)));
			merchant(site, site.piece.mark("farmer"), text("farmer"), VillagerType.PLAINS, VillagerProfession.FARMER, food);
			return;
		}
		if (site.players.stream().anyMatch(player -> site.piece.distance(player.blockPosition()) < 8)) {
			site.total = Math.max(site.total, monsters.size());
			site.bar(text("monsters"), BossEvent.BossBarColor.YELLOW, monsters.size() / (double) Math.max(1, site.total));
			// The last ones are easy to overlook.
			if (monsters.size() <= 2) {
				monsters.forEach(monster -> monster.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, 40, 0, false, false)));
			}
		}
	}

	private static MerchantOffer offer(ItemLike money, int price, ItemStack goods) {
		return new MerchantOffer(new ItemCost(money, price), goods, ENDLESS, 0, 0);
	}

	private static void merchant(Site site, BlockPos at, Component name, ResourceKey<VillagerType> type, ResourceKey<VillagerProfession> profession, MerchantOffers offers) {
		Villager merchant = site.appear(EntityType.VILLAGER, at, name);
		// At level 2 nobody loses the job for want of a workplace.
		merchant.setVillagerData(merchant.getVillagerData().withType(site.level.registryAccess(), type).withProfession(site.level.registryAccess(), profession).withLevel(2));
		merchant.getOffers().clear();
		merchant.getOffers().addAll(offers);
		merchant.setInvulnerable(true);
		merchant.setAge(0);
		site.save(site.state().with(List.of(merchant.getUUID())));
		site.level.addFreshEntity(merchant);
	}

	/** Merchants who have walked away come back. */
	private static void home(Site site, double distance) {
		String at = site.piece.kind() == PlaceKind.SMUGGLERS_DEN ? "smuggler" : "farmer";
		for (Mob merchant : site.mobs(0)) {
			BlockPos home = site.piece.mark(at);
			if (!merchant.position().closerThan(Vec3.atBottomCenterOf(home), distance)) {
				merchant.snapTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, merchant.getYRot(), 0);
				merchant.getNavigation().stop();
			}
		}
	}

	// ---- Star Observatory ----

	private static void telescope(Site site, ServerPlayer player, BlockPos pos, BlockState state) {
		if (site.goal == null) {
			if (!site.searching) {
				site.searching = true;
				PlaceMaps.temple(site.level, site.piece.middle()).thenAcceptAsync(found -> {
					site.searching = false;
					site.goal = found.orElse(null);
					player.sendOverlayMessage(text(site.goal == null ? "stars_none" : "stars_ready"));
				}, site.level.getServer());
			}
			player.sendOverlayMessage(text("stars_search"));
			return;
		}
		boolean known = site.state().players().contains(player.getUUID());
		int wanted = PlaceMaps.way(site.goal.pos().getX() - pos.getX(), site.goal.pos().getZ() - pos.getZ());
		int now = state.getValue(PlaceBlocks.Telescope.WAY);
		if (now == wanted && known) {
			player.sendOverlayMessage(PlaceMaps.describe(pos, site.goal));
			return;
		}
		if (now != wanted) {
			now = (now + 1) % 8;
			site.level.setBlockAndUpdate(pos, state.setValue(PlaceBlocks.Telescope.WAY, now));
			site.level.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 1, 0.7F + now * 0.08F);
		}
		if (now != wanted) {
			int away = Math.min(Math.floorMod(wanted - now, 8), Math.floorMod(now - wanted, 8));
			player.sendOverlayMessage(text(away == 1 ? "stars_near" : "stars_far"));
			return;
		}
		// A beam of stars towards the temple
		Vec3 from = Vec3.atCenterOf(pos).add(0, 0.8, 0);
		Vec3 way = Vec3.atCenterOf(site.goal.pos()).subtract(from).multiply(1, 0, 1).normalize().add(0, 0.35, 0);
		for (double d = 1; d < 60; d += 0.4) {
			Vec3 at = from.add(way.scale(d));
			for (ServerPlayer near : site.players) {
				site.level.sendParticles(near, ParticleTypes.END_ROD, true, false, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0.002);
			}
		}
		site.level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2, 0.8F);
		give(player, PlaceMaps.draw(site.level, new BlockPos((pos.getX() + site.goal.pos().getX()) / 2, 64, (pos.getZ() + site.goal.pos().getZ()) / 2), List.of(site.goal), "star_map"));
		player.sendSystemMessage(PlaceMaps.describe(pos, site.goal));
		site.save(site.state().got(player.getUUID()));
		if (!site.state().done()) {
			solved(site);
		}
	}

	// ---- Forgotten Mine ----

	private static void mine(Site site, PlaceState state) {
		if (state.done()) {
			return;
		}
		BlockPos cave = site.piece.mark("cave");
		if (state.stage() == 0) {
			if (!site.within(cave, 11).isEmpty()) {
				PalEntity boss = site.appear(ModEntities.byName("drillmole"), site.piece.mark("boss"), text("mine_boss"));
				boss.setPalLevel(Math.clamp(danger(site) + 3, 1, WorldLevel.MAX));
				more(boss, Attributes.SCALE, "size", 1.4);
				more(boss, Attributes.MAX_HEALTH, "health", 3);
				boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.8);
				boss.setHealth(boss.getMaxHealth());
				site.save(state.with(List.of(boss.getUUID())).at(1));
				site.level.addFreshEntity(boss);
				site.wait = ROCKS;
				site.level.playSound(null, cave, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2, 0.6F);
			}
			return;
		}
		List<Mob> boss = site.mobs(Places.INTERVAL);
		if (boss.isEmpty()) {
			if (site.state().mobs().isEmpty()) {
				solved(site);
			}
			return;
		}
		Mob mole = boss.getFirst();
		site.bar(mole.getCustomName(), BossEvent.BossBarColor.YELLOW, mole.getHealth() / mole.getMaxHealth());
		if (!mole.position().closerThan(Vec3.atBottomCenterOf(cave), 17)) {
			BlockPos home = site.piece.mark("boss");
			mole.snapTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, mole.getYRot(), 0);
		}
		rocks(site, mole, cave);
	}

	/** Now and then its digging brings the ceiling down on somebody. Dust shows the place first. */
	private static void rocks(Site site, Mob mole, BlockPos cave) {
		site.wait -= Places.INTERVAL;
		if (site.falling == null && site.wait <= WARNING) {
			List<ServerPlayer> near = site.within(cave, 13);
			if (near.isEmpty()) {
				site.wait = ROCKS;
				return;
			}
			BlockPos.MutableBlockPos up = near.get(site.level.getRandom().nextInt(near.size())).blockPosition().mutable();
			for (int i = 0; i < 12 && site.level.getBlockState(up.above()).isAir(); i++) {
				up.move(0, 1, 0);
			}
			site.falling = up.immutable();
			site.level.playSound(null, site.falling, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 2, 0.5F);
		}
		if (site.falling == null) {
			return;
		}
		site.level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.GRAVEL.defaultBlockState()), site.falling.getX() + 0.5, site.falling.getY(), site.falling.getZ() + 0.5, 12, 1, 0.1, 1, 0);
		if (site.wait <= 0) {
			for (BlockPos at : BlockPos.betweenClosed(site.falling.offset(-1, 0, -1), site.falling.offset(1, 0, 1))) {
				if (site.level.getBlockState(at).isAir() && site.level.getRandom().nextInt(4) > 0) {
					FallingBlockEntity rock = FallingBlockEntity.fall(site.level, at.immutable(), Blocks.COBBLED_DEEPSLATE.defaultBlockState());
					// They break when they land and hurt more in dangerous places.
					rock.disableDrop();
					rock.setHurtsEntities(0.6F + danger(site) / 25F, 24);
				}
			}
			site.falling = null;
			site.wait = mole.getHealth() < mole.getMaxHealth() / 2 ? ROCKS / 2 + WARNING : ROCKS;
		}
	}

	// ---- Smuggler's Den ----

	private static void den(Site site, PlaceState state) {
		if (state.stage() == 0) {
			if (!site.level.isLoaded(site.piece.mark("smuggler"))) {
				return;
			}
			int danger = danger(site);
			RandomSource random = site.level.getRandom();
			MerchantOffers goods = new MerchantOffers();
			goods.add(offer(ModItems.CULT_MEDALLION, 1, new ItemStack(ModItems.essence(Element.values()[random.nextInt(Element.NEUTRAL.ordinal())]), 8 + danger / 6)));
			goods.add(offer(ModItems.CULT_MEDALLION, 1, new ItemStack(Items.ENDER_PEARL, 4)));
			goods.add(offer(ModItems.CULT_MEDALLION, 2, new ItemStack(Items.GOLDEN_APPLE, 2)));
			goods.add(offer(ModItems.CULT_MEDALLION, 3, ChestLoot.pristine(danger, random)));
			goods.add(once(ModItems.CULT_MEDALLION, 5, ChestLoot.of(Tier.RARE, danger, random)));
			goods.add(once(ModItems.CULT_MEDALLION, 10, ChestLoot.of(Tier.EPIC, danger, random)));
			site.save(state.at(1));
			merchant(site, site.piece.mark("smuggler"), text("smuggler"), VillagerType.SWAMP, VillagerProfession.WEAPONSMITH, goods);
			return;
		}
		home(site, 2.5);
		if (!state.done() && site.mobs(0).stream().anyMatch(mob -> mob instanceof Villager smuggler && smuggler.getOffers().stream().anyMatch(offer -> offer.getUses() > 0))) {
			solved(site);
		}
	}

	private static MerchantOffer once(ItemLike money, int price, ItemStack goods) {
		return new MerchantOffer(new ItemCost(money, price), goods, 1, 0, 0);
	}

	// ---- clicks ----

	static void use(Site site, ServerPlayer player, BlockPos pos, BlockState state) {
		if (state.is(PlaceBlocks.NOTICE)) {
			contract(site, player);
		} else if (state.is(PlaceBlocks.CARGO)) {
			cargo(site, player);
		} else if (state.is(PlaceBlocks.WEAPON)) {
			weapon(site, player, pos);
		} else if (state.is(PlaceBlocks.TELESCOPE)) {
			telescope(site, player, pos, state);
		}
	}
}
