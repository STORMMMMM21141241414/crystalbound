package io.github.crystalbound.trophy;

import com.mojang.serialization.MapCodec;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.skill.Zones;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.tier.Wins;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What can be built with the materials of the story bosses to put up at home. */
public final class TrophyBlocks {
	private static final int NEAR = 9;
	/** Ticks of the day that pass in one tick while the clock runs. */
	private static final int RUSH = 150;
	private static final int DUSK = 12542;
	private static final int DAWN = 23460;

	static final Block WARDING_LANTERN = block("warding_lantern", WardingLantern::new, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2, 6)
			.sound(SoundType.LANTERN).lightLevel(state -> 15).noOcclusion().pushReaction(PushReaction.BLOCK));
	static final Block KEEPING_GRAVESTONE = block("keeping_gravestone", Gravestone::new, BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F, 3600000)
			.sound(SoundType.STONE).noOcclusion().pushReaction(PushReaction.BLOCK));
	static final Block FIVE_MASKS = block("five_masks", FiveMasks::new, BlockBehaviour.Properties.of().mapColor(MapColor.EMERALD).strength(1.5F, 6)
			.sound(SoundType.STONE).noOcclusion().noCollision());
	static final Block NIGHT_CLOCK = block("night_clock", NightClock::new, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(2, 6)
			.sound(SoundType.METAL).noOcclusion());
	static final Block VICTORY_BANNER = block("victory_banner", VictoryBanner::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(1, 6)
			.sound(SoundType.WOOD).noOcclusion());
	static final Block STARFIRE_BRAZIER = block("starfire_brazier", Brazier::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2, 6)
			.sound(SoundType.METAL).lightLevel(state -> 14).noOcclusion());

	private TrophyBlocks() {
	}

	private static Block block(String name, java.util.function.Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	static void register() {
	}

	private static Component text(String key, Object... args) {
		return Component.translatable("message.crystalbound.trophy." + key, args);
	}

	/** Looks at whoever places it. */
	private abstract static class Facing extends HorizontalDirectionalBlock {
		private final VoxelShape along;
		private final VoxelShape across;

		/** {@code shape} is for the north, {@code turned} for the east. Both are the same from behind. */
		Facing(BlockBehaviour.Properties properties, VoxelShape shape, VoxelShape turned) {
			super(properties);
			along = shape;
			across = turned;
			registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return state.getValue(FACING).getAxis() == Direction.Axis.Z ? along : across;
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING);
		}
	}

	/** Of Morrowick. {@link Trophies#warded} asks for it when something wants to appear. */
	static final class WardingLantern extends Block {
		private static final MapCodec<WardingLantern> CODEC = simpleCodec(WardingLantern::new);
		private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 14, 13);

		WardingLantern(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected MapCodec<WardingLantern> codec() {
			return CODEC;
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return SHAPE;
		}

		@Override
		protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean moved) {
			if (level instanceof ServerLevel server) {
				Trophies.remember(server, Trophies.WARDS, pos, true);
				server.scheduleTick(pos, this, 10);
			}
		}

		@Override
		protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
			Trophies.remember(level, Trophies.WARDS, pos, false);
		}

		@Override
		protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
			level.scheduleTick(pos, this, 10);
			Vec3 center = pos.getCenter();
			for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(NEAR), mob -> (mob instanceof Enemy || mob instanceof PalEntity) && !(mob instanceof Boss) && !Combat.isBoss(mob))) {
				Vec3 away = mob.position().subtract(center).multiply(1, 0, 1);
				away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
				mob.setTarget(null);
				Vec3 goal = center.add(away.scale(NEAR + 6));
				if (!mob.getNavigation().moveTo(goal.x, mob.getY(), goal.z, 1.3)) {
					mob.push(away.x * 0.35, 0.05, away.z * 0.35);
				}
				level.sendParticles(ParticleTypes.SMALL_FLAME, mob.getX(), mob.getEyeY(), mob.getZ(), 2, 0.2, 0.2, 0.2, 0.01);
			}
		}

		@Override
		public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
			double angle = random.nextDouble() * Math.PI * 2;
			level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5 + Math.cos(angle) * 0.6, pos.getY() + 0.2 + random.nextDouble() * 0.7, pos.getZ() + 0.5 + Math.sin(angle) * 0.6, 0, 0.01, 0);
		}
	}

	/** Of Mournhild. Stands up where somebody died who carried it, see {@link Graves}. */
	static final class Gravestone extends Facing {
		private static final MapCodec<Gravestone> CODEC = simpleCodec(Gravestone::new);
		/** Whether it came by itself when somebody died. Then nobody gets the stone. */
		static final BooleanProperty GRAVE = BooleanProperty.create("grave");

		Gravestone(BlockBehaviour.Properties properties) {
			super(properties, Block.box(1, 0, 3, 15, 14, 12), Block.box(4, 0, 1, 13, 14, 15));
			registerDefaultState(defaultBlockState().setValue(GRAVE, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(GRAVE);
		}

		/** The other mouse button does the same, so that nobody has to break it. */
		@Override
		protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
			if (player instanceof ServerPlayer owner && Graves.isOwner(owner, pos)) {
				Graves.open(owner, pos);
			}
		}

		@Override
		protected MapCodec<Gravestone> codec() {
			return CODEC;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer owner) {
				Graves.open(owner, pos);
			}
			return InteractionResult.SUCCESS;
		}

		/** Only whoever it keeps something for may take it away. */
		@Override
		protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
			return player instanceof ServerPlayer server && !Graves.mayBreak(server, pos) ? 0 : super.getDestroyProgress(state, player, level, pos);
		}

		@Override
		protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
			Graves.spill(level, pos);
		}

		@Override
		public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
			if (random.nextInt(4) == 0) {
				level.addParticle(ParticleTypes.SOUL, pos.getX() + random.nextDouble(), pos.getY() + 0.3, pos.getZ() + random.nextDouble(), 0, 0.03, 0);
			}
		}
	}

	/** Of Tzakuru. */
	static final class FiveMasks extends Facing {
		private static final MapCodec<FiveMasks> CODEC = simpleCodec(FiveMasks::new);
		private static final IntegerProperty FACE = IntegerProperty.create("face", 0, 4);

		FiveMasks(BlockBehaviour.Properties properties) {
			super(properties, Block.box(2, 1, 0, 14, 16, 16), Block.box(0, 1, 2, 16, 16, 14));
			registerDefaultState(defaultBlockState().setValue(FACE, 0));
		}

		@Override
		protected MapCodec<FiveMasks> codec() {
			return CODEC;
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return switch (state.getValue(FACING)) {
				case SOUTH -> Block.box(2, 1, 0, 14, 16, 4);
				case EAST -> Block.box(0, 1, 2, 4, 16, 14);
				case WEST -> Block.box(12, 1, 2, 16, 16, 14);
				default -> Block.box(2, 1, 12, 14, 16, 16);
			};
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			Direction side = context.getClickedFace();
			return defaultBlockState().setValue(FACING, side.getAxis().isHorizontal() ? side : context.getHorizontalDirection().getOpposite());
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (level instanceof ServerLevel server) {
				int face = (state.getValue(FACE) + 1) % 5;
				server.setBlockAndUpdate(pos, state.setValue(FACE, face));
				server.playSound(null, pos, ModSounds.MASK_CHANGE, SoundSource.BLOCKS, 0.6F, 1.2F);
				server.sendParticles(io.github.crystalbound.combat.Bolt.trail(Element.values()[face]), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 24, 0.3, 0.3, 0.3, 0.03);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING, FACE);
		}
	}

	/** Of Horolith. */
	static final class NightClock extends Facing {
		private static final MapCodec<NightClock> CODEC = simpleCodec(NightClock::new);

		NightClock(BlockBehaviour.Properties properties) {
			super(properties, Block.box(2, 0, 3, 14, 16, 13), Block.box(3, 0, 2, 13, 16, 14));
		}

		@Override
		protected MapCodec<NightClock> codec() {
			return CODEC;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (level instanceof ServerLevel server && player instanceof ServerPlayer user) {
				user.sendOverlayMessage(run(server, pos));
			}
			return InteractionResult.SUCCESS;
		}

		private static Component run(ServerLevel level, BlockPos pos) {
			var clock = level.dimensionType().defaultClock().orElse(null);
			var manager = level.clockManager();
			long now = clock == null ? 0 : manager.getTotalTicks(clock);
			long time = Math.floorMod(now, 24000L);
			if (clock == null || time < DUSK || time >= DAWN) {
				return text("no_night");
			}
			ServerLevel home = level.getServer().overworld();
			long day = Math.floorDiv(now, 24000L);
			if (home.getAttachedOrElse(Trophies.CLOCK_DAY, -1L) == day) {
				return text("clock_rests");
			}
			home.setAttached(Trophies.CLOCK_DAY, day);
			long goal = day * 24000 + DAWN;
			level.playSound(null, pos, ModSounds.CLOCK_CHIME, SoundSource.BLOCKS, 1, 0.8F);
			Zones.add(age -> {
				long left = goal - manager.getTotalTicks(clock);
				if (left <= 0) {
					level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1, 1.2F);
					return false;
				}
				manager.addTicks(clock, (int) Math.min(RUSH, left));
				level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 2, 0.3, 0.4, 0.3, 0.05);
				if (age % 8 == 0) {
					level.playSound(null, pos, ModSounds.CLOCK_TICK, SoundSource.BLOCKS, 0.8F, 1.4F);
				}
				return true;
			});
			return text("night");
		}
	}

	/** Of Rosmarrow: one crest for each boss of the story that has been beaten. */
	static final class VictoryBanner extends Facing {
		private static final MapCodec<VictoryBanner> CODEC = simpleCodec(VictoryBanner::new);
		private static final IntegerProperty WINS = IntegerProperty.create("wins", 0, 12);

		VictoryBanner(BlockBehaviour.Properties properties) {
			super(properties, Block.box(0, 0, 5, 16, 24, 11), Block.box(5, 0, 0, 11, 24, 16));
			registerDefaultState(defaultBlockState().setValue(WINS, 0));
		}

		@Override
		protected MapCodec<VictoryBanner> codec() {
			return CODEC;
		}

		private static List<StoryBoss> beaten(Player player) {
			return Arrays.stream(StoryBoss.values()).filter(boss -> Wins.has(player, boss.id())).toList();
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return super.getStateForPlacement(context).setValue(WINS, context.getPlayer() == null ? 0 : beaten(context.getPlayer()).size());
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (level instanceof ServerLevel server && player instanceof ServerPlayer user) {
				List<StoryBoss> beaten = beaten(user);
				server.setBlockAndUpdate(pos, state.setValue(WINS, beaten.size()));
				if (beaten.isEmpty()) {
					user.sendSystemMessage(text("no_wins"));
				} else {
					var names = Component.empty();
					for (StoryBoss boss : beaten) {
						names.append(names.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("entity.crystalbound." + boss.id()).withStyle(style -> style.withColor(boss.color)));
					}
					user.sendSystemMessage(text("wins", names).copy().withStyle(ChatFormatting.GOLD));
				}
				server.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1, 0.9F);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FACING, WINS);
		}
	}

	/** Of Orrevane. {@link io.github.crystalbound.forge.ForgeMenu} looks for it. */
	static final class Brazier extends Block {
		private static final MapCodec<Brazier> CODEC = simpleCodec(Brazier::new);
		private static final VoxelShape SHAPE = Block.box(1.6, 0, 1.6, 14.4, 9, 14.4);

		Brazier(BlockBehaviour.Properties properties) {
			super(properties);
		}

		@Override
		protected MapCodec<Brazier> codec() {
			return CODEC;
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return SHAPE;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
			if (player instanceof ServerPlayer user) {
				user.sendOverlayMessage(text("brazier"));
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
			for (int i = 0; i < 2; i++) {
				level.addParticle(i == 0 ? ParticleTypes.FLAME : ParticleTypes.END_ROD, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 0.65, pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0, 0.03, 0);
			}
		}
	}
}
