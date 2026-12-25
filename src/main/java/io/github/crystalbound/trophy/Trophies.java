package io.github.crystalbound.trophy;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.skill.Zones;
import io.github.crystalbound.waypoint.Waypoints;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** The materials of the story bosses and the third thing that can be made of each. The weapons and accessories are in {@link TrophyEffects}. */
public final class Trophies {
	private static final int WARD = 32;
	private static final int BRAZIER = 5;
	private static final int HOUR = 72000;
	private static final int UPWARD = 40;
	private static final int IMMUNE = 2400;

	/** On each level, where Warding Lanterns stand. */
	static final AttachmentType<List<BlockPos>> WARDS = AttachmentRegistry.createPersistent(Crystalbound.id("warding_lanterns"), BlockPos.CODEC.listOf());
	/** On each level, the waypoints with a Wind Charm. */
	private static final AttachmentType<List<BlockPos>> WINDS = AttachmentRegistry.createPersistent(Crystalbound.id("winds"), BlockPos.CODEC.listOf());
	/** On the Overworld: the day whose night the clock let pass last. */
	static final AttachmentType<Long> CLOCK_DAY = AttachmentRegistry.createPersistent(Crystalbound.id("clock_day"), Codec.LONG);
	private static final AttachmentType<GlobalPos> MARK = AttachmentRegistry.create(Crystalbound.id("bookmark"), b -> b.persistent(GlobalPos.CODEC).copyOnDeath());
	/** Game time from which the Bookmark turns its page again. */
	private static final AttachmentType<Long> MARK_READY = AttachmentRegistry.create(Crystalbound.id("bookmark_ready"), b -> b.persistent(Codec.LONG).copyOnDeath());
	private static final AttachmentType<List<String>> OTHER_SKILLS = AttachmentRegistry.create(Crystalbound.id("other_skills"), b -> b.persistent(Codec.STRING.listOf()).copyOnDeath());
	private static final AttachmentType<Boolean> SECOND_SET = AttachmentRegistry.create(Crystalbound.id("second_set"), b -> b.persistent(Codec.BOOL).copyOnDeath());
	/** Game time until which no poison works. */
	private static final AttachmentType<Long> CURED = AttachmentRegistry.create(Crystalbound.id("cured"), b -> b.persistent(Codec.LONG));

	private static final Set<net.minecraft.core.Holder<MobEffect>> VENOMS = Set.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.SLOWNESS, MobEffects.WEAKNESS, MobEffects.BLINDNESS);

	/** Keys that were down and what goes on. Not saved. */
	private static final class State {
		boolean jumped;
		int reading;
		int flying = -100;
	}

	private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

	private Trophies() {
	}

	private static Item.Properties things(String name, int stack) {
		return new Item.Properties().stacksTo(stack).component(DataComponents.LORE,
				new ItemLore(List.of(Component.translatable("item.crystalbound." + name + ".info").withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)))));
	}

	private static Equippable.Builder worn(EquipmentSlot slot, String asset) {
		return Equippable.builder(slot).setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Crystalbound.id(asset)));
	}

	public static void registerItems() {
		TrophyBlocks.register();
		for (StoryTrophy trophy : StoryTrophy.values()) {
			ModItems.item(trophy.material, Item::new, new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE));
		}
		for (Block block : List.of(TrophyBlocks.WARDING_LANTERN, TrophyBlocks.KEEPING_GRAVESTONE, TrophyBlocks.FIVE_MASKS, TrophyBlocks.NIGHT_CLOCK, TrophyBlocks.VICTORY_BANNER, TrophyBlocks.STARFIRE_BRAZIER)) {
			String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
			ModItems.item(name, p -> new BlockItem(block, p), things(name, 16).useBlockDescriptionPrefix());
		}
		ModItems.item("paper_glider", Item::new, things("paper_glider", 1).durability(600).component(DataComponents.GLIDER, Unit.INSTANCE)
				.component(DataComponents.EQUIPPABLE, worn(EquipmentSlot.CHEST, "paper_glider").setEquipSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModSounds.PAPER_FOLD)).setDamageOnHurt(false).build()));
		ModItems.item("ghost_saddle", Item::new, things("ghost_saddle", 1).component(DataComponents.EQUIPPABLE, worn(EquipmentSlot.SADDLE, "ghost_saddle").setEquipSound(SoundEvents.HORSE_SADDLE)
				.setAllowedEntities(BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.ENTITY_TYPE).getOrThrow(EntityTypeTags.CAN_EQUIP_SADDLE))
				.setEquipOnInteract(true).setCanBeSheared(true).setShearingSound(SoundEvents.SADDLE_UNEQUIP).build()));
		ModItems.item("wind_charm", WindCharm::new, things("wind_charm", 16));
		ModItems.item("serpent_antidote", Antidote::new, things("serpent_antidote", 16));
		ModItems.item("memory_mirror", MemoryMirror::new, things("memory_mirror", 1));
		ModItems.item("muffled_boots", Item::new, things("muffled_boots", 1).durability(500).attributes(ArmorMaterials.IRON.createAttributes(ArmorType.BOOTS))
				.component(DataComponents.EQUIPPABLE, worn(EquipmentSlot.FEET, "muffled").setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).build()));
	}

	public static void register() {
		TrophyEffects.register();
		Graves.register();
		MemoryMirror.register();
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Trophies::tick));
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!Gear.is(player.getItemInHand(hand), "ghost_saddle") || !(entity instanceof AbstractHorse horse) || horse.isTamed() || horse.isBaby() || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			if (level instanceof ServerLevel server) {
				horse.tameWithName(player);
				horse.setItemSlot(EquipmentSlot.SADDLE, player.getItemInHand(hand).copyWithCount(1));
				horse.setDropChance(EquipmentSlot.SADDLE, 2);
				player.getItemInHand(hand).consume(1, player);
				server.playSound(null, horse.blockPosition(), ModSounds.HERD, SoundSource.PLAYERS, 0.6F, 1.5F);
				server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, horse.getX(), horse.getY(0.7), horse.getZ(), 30, 0.6, 0.5, 0.6, 0.02);
			}
			return InteractionResult.SUCCESS;
		});
		// Before the waypoint opens its own screen.
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> !player.isSpectator() && Gear.is(player.getItemInHand(hand), "wind_charm")
				? player.getItemInHand(hand).useOn(new UseOnContext(player, hand, hit)) : InteractionResult.PASS);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !source.is(DamageTypeTags.IS_FALL) || !saddled(entity) && !saddled(entity.getVehicle()));
	}

	static void remember(ServerLevel level, AttachmentType<List<BlockPos>> list, BlockPos pos, boolean there) {
		Set<BlockPos> all = new HashSet<>(level.getAttachedOrElse(list, List.of()));
		if (there ? all.add(pos.immutable()) : all.remove(pos)) {
			level.setAttached(list, List.copyOf(all));
		}
	}

	private static State state(ServerPlayer player) {
		return STATES.computeIfAbsent(player, p -> new State());
	}

	private static void tell(ServerPlayer player, String key, Object... args) {
		player.sendOverlayMessage(Component.translatable("message.crystalbound.trophy." + key, args));
	}

	/** Whether a Warding Lantern keeps this from appearing here. */
	public static boolean warded(ServerLevel level, EntityType<?> type, BlockPos pos) {
		return (type.getCategory() == MobCategory.MONSTER || ModEntities.PALS.contains(type)) && level.getAttachedOrElse(WARDS, List.of()).stream().anyMatch(ward -> ward.closerThan(pos, WARD));
	}

	/** Whether a Starfire Brazier burns near this forge. */
	public static boolean starfire(Level level, BlockPos forge) {
		return BlockPos.betweenClosedStream(forge.offset(-BRAZIER, -BRAZIER, -BRAZIER), forge.offset(BRAZIER, BRAZIER, BRAZIER)).anyMatch(pos -> level.getBlockState(pos).is(TrophyBlocks.STARFIRE_BRAZIER));
	}

	/** Both sides ask: the client moves the horse of its own player. */
	public static boolean saddled(Entity entity) {
		return entity instanceof AbstractHorse horse && Gear.is(horse.getItemBySlot(EquipmentSlot.SADDLE), "ghost_saddle");
	}

	public static boolean immune(LivingEntity entity, MobEffectInstance effect) {
		return effect.is(MobEffects.POISON) && entity.getAttachedOrElse(CURED, 0L) > entity.level().getGameTime();
	}

	private static void tick(ServerPlayer player) {
		State state = state(player);
		boolean jump = player.getLastClientInput().jump();
		boolean fresh = jump && !state.jumped;
		state.jumped = jump;
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		if (fresh && !player.isShiftKeyDown() && player.tickCount - state.flying > 40) {
			lift(player, state);
		}
		if (Accessories.wears(player, "bookmark")) {
			bookmark(player, state, fresh);
		} else {
			state.reading = 0;
		}
		if (player.onGround() && state.flying > 0 && player.tickCount - state.flying > 60) {
			state.flying = -100;
			player.removeEffect(MobEffects.SLOW_FALLING);
		}
	}

	// ---- Bookmark ----
	private static void bookmark(ServerPlayer player, State state, boolean jumped) {
		ServerLevel level = player.level();
		if (player.isShiftKeyDown() && jumped) {
			if (Guild.isStoryPlace(level, player.blockPosition())) {
				tell(player, "silent");
				return;
			}
			player.setAttached(MARK, GlobalPos.of(level.dimension(), player.blockPosition()));
			tell(player, "marked");
			level.playSound(null, player, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
			level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.5, player.getZ(), 40, 0.6, 0.4, 0.6, 0.4);
			return;
		}
		if (!player.isShiftKeyDown() || player.getXRot() > -80 || !player.onGround()) {
			state.reading = 0;
			return;
		}
		if (state.reading < 0) {
			return;
		}
		if (state.reading == 10) {
			GlobalPos goal = player.getAttached(MARK);
			long left = player.getAttachedOrElse(MARK_READY, 0L) - level.getGameTime();
			boolean ready = left <= 0 || player.isCreative();
			if (goal == null) {
				tell(player, "no_mark");
			} else if (!ready) {
				tell(player, "rests", new ItemStack(ModItems.byName("bookmark")).getHoverName(), left / 1200 + 1);
			} else if (Waypoints.problem(player) != null) {
				tell(player, "silent");
			} else {
				tell(player, "returning");
			}
			if (goal == null || !ready || Waypoints.problem(player) != null) {
				// Until the head goes down again.
				state.reading = -1;
				return;
			}
		}
		if (state.reading > 10 && state.reading % 4 == 0) {
			double angle = state.reading * 0.4;
			level.sendParticles(new DustParticleOptions(0xE8D8A8, 1.2F), player.getX() + Math.cos(angle), player.getY() + state.reading / 30.0, player.getZ() + Math.sin(angle), 6, 0.1, 0.1, 0.1, 0);
			level.playSound(null, player, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.5F, 0.8F + state.reading / 80F);
		}
		if (++state.reading >= 60) {
			state.reading = -1;
			back(player, player.getAttached(MARK));
		}
	}

	private static void back(ServerPlayer player, GlobalPos goal) {
		ServerLevel level = player.level().getServer().getLevel(goal.dimension());
		if (level == null || Waypoints.problem(player) != null) {
			tell(player, "silent");
			return;
		}
		player.setAttached(MARK_READY, player.level().getGameTime() + HOUR);
		player.level().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1, player.getZ(), 80, 0.4, 0.9, 0.4, 0.6);
		BlockPos pos = goal.pos();
		// Somebody may have built there since.
		while (pos.getY() < level.getMaxY() && !level.noCollision(player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(pos)))) {
			pos = pos.above();
		}
		player.stopRiding();
		player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), player.getYRot(), 0, true);
		player.resetFallDistance();
		level.playSound(null, pos, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.3F);
		level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1, player.getZ(), 80, 0.4, 0.9, 0.4, 0.6);
		tell(player, "returned");
	}

	// ---- Memory Pearl ----
	/** Returns whether the hands stay as they are. */
	public static boolean swapHands(ServerPlayer player) {
		if (!player.isShiftKeyDown() || !Accessories.wears(player, "memory_pearl")) {
			return false;
		}
		PlayerProgress progress = Progression.get(player);
		SkillBook book = progress.skills();
		// Forgotten ones leave free keys.
		List<String> next = player.getAttachedOrElse(OTHER_SKILLS, List.<String>of()).stream().map(id -> io.github.crystalbound.core.Skill.find(id) != null && book.has(io.github.crystalbound.core.Skill.find(id)) ? id : "").toList();
		player.setAttached(OTHER_SKILLS, book.slots());
		Progression.set(player, progress.withSkills(new SkillBook(book.learned(), next, book.lastSlot(), book.extra())));
		boolean second = !player.getAttachedOrElse(SECOND_SET, false);
		player.setAttached(SECOND_SET, second);
		tell(player, "skills", Component.translatable("message.crystalbound.trophy.skills." + (second ? "second" : "first")));
		player.level().playSound(null, player, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, second ? 1.4F : 1);
		player.level().sendParticles(new DustParticleOptions(0x78FFF0, 1.2F), player.getX(), player.getY() + 1, player.getZ(), 24, 0.4, 0.6, 0.4, 0);
		return true;
	}

	// ---- Wind Charm ----
	private static boolean windy(ServerLevel level, BlockPos waypoint) {
		return level.getAttachedOrElse(WINDS, List.of()).contains(waypoint);
	}

	private static void lift(ServerPlayer player, State state) {
		ServerLevel level = player.level();
		List<BlockPos> winds = level.getAttachedOrElse(WINDS, List.of());
		if (winds.isEmpty()) {
			return;
		}
		BlockPos wind = winds.stream().filter(pos -> pos.getCenter().distanceTo(player.position().add(0, 0.5, 0)) < 3.2).findFirst().orElse(null);
		if (wind == null) {
			return;
		}
		if (!level.getBlockState(wind).is(Waypoints.BLOCK)) {
			remember(level, WINDS, wind, false);
			return;
		}
		state.flying = player.tickCount;
		double top = player.getY() + UPWARD;
		level.playSound(null, player, ModSounds.GALE, SoundSource.PLAYERS, 0.8F, 1.3F);
		Zones.add(age -> {
			if (player.isRemoved() || !player.isAlive() || player.level() != level || age > 45 || player.getY() >= top - 2 || age > 3 && player.verticalCollision) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 700, 0, false, false));
				return false;
			}
			player.setDeltaMovement(player.getDeltaMovement().x, 1.55, player.getDeltaMovement().z);
			player.hurtMarked = true;
			player.resetFallDistance();
			level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() - 0.5, player.getZ(), 6, 0.4, 0.3, 0.4, 0.02);
			level.sendParticles(ParticleTypes.SMALL_GUST, player.getX(), player.getY(), player.getZ(), 2, 0.5, 0.3, 0.5, 0);
			return true;
		});
	}

	/** Where a traveler to this waypoint arrives. {@code spot} is the place beside it. */
	public static Vec3 arrival(ServerPlayer player, ServerLevel level, BlockPos waypoint, Vec3 spot) {
		if (!windy(level, waypoint)) {
			return spot;
		}
		int height = 0;
		while (height < UPWARD && level.getBlockState(BlockPos.containing(spot).above(height + 2)).isAir()) {
			height++;
		}
		if (height < 5) {
			return spot;
		}
		state(player).flying = player.tickCount;
		player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 700, 0, false, false));
		return spot.add(0, height, 0);
	}

	private static final class WindCharm extends Item {
		WindCharm(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult useOn(UseOnContext context) {
			BlockPos pos = context.getClickedPos();
			if (!context.getLevel().getBlockState(pos).is(Waypoints.BLOCK)) {
				return InteractionResult.PASS;
			}
			if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player) {
				if (windy(level, pos)) {
					tell(player, "wind_already");
					return InteractionResult.SUCCESS;
				}
				remember(level, WINDS, pos, true);
				context.getItemInHand().consume(1, player);
				tell(player, "wind");
				level.playSound(null, pos, ModSounds.GALE, SoundSource.BLOCKS, 1, 1);
				level.sendParticles(ParticleTypes.GUST, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 4, 0.4, 0.8, 0.4, 0);
			}
			return InteractionResult.SUCCESS;
		}
	}

	// ---- Serpent Antidote ----
	private static final class Antidote extends Item {
		Antidote(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (player instanceof ServerPlayer user) {
				ServerLevel server = user.level();
				List<LivingEntity> group = server.getEntitiesOfClass(LivingEntity.class, user.getBoundingBox().inflate(10), e -> e.isAlive() && e.distanceTo(user) <= 10 && !(e instanceof PalEntity)
						&& !Combat.isBoss(e) && (e instanceof Player || e instanceof Animal || e instanceof OwnableEntity pet && pet.getOwner() == user));
				for (LivingEntity friend : group) {
					VENOMS.forEach(friend::removeEffect);
					friend.setAttached(CURED, server.getGameTime() + IMMUNE);
					server.sendParticles(ParticleTypes.HAPPY_VILLAGER, friend.getX(), friend.getY(0.6), friend.getZ(), 14, 0.4, 0.5, 0.4, 0);
					server.sendParticles(new DustParticleOptions(0x9CE04C, 1.3F), friend.getX(), friend.getY(0.6), friend.getZ(), 14, 0.4, 0.5, 0.4, 0);
				}
				server.playSound(null, user, SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 0.8F, 1.2F);
				user.getCooldowns().addCooldown(user.getItemInHand(hand), 20);
				user.getItemInHand(hand).consume(1, user);
			}
			return InteractionResult.SUCCESS;
		}
	}
}
