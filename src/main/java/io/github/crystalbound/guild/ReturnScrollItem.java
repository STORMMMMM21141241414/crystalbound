package io.github.crystalbound.guild;

import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.end.Reveal;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Reading it for three seconds without being hit leads back to the last town. */
final class ReturnScrollItem extends Item {
	private static final int READING = 60;

	ReturnScrollItem(Properties properties) {
		super(properties);
	}

	/** Why it does not work now, or null. */
	private static String problem(ServerPlayer player) {
		return Cosmos.is(player.level()) || Reveal.isRunning(player) ? "scroll_silent" : player.getAttached(Guild.TOWN) == null ? "no_town" : Guild.inFight(player) ? "in_fight" : null;
	}

	/** Only the server decides, and tells the client that the player is reading. */
	@Override
	public InteractionResult use(Level level, Player user, InteractionHand hand) {
		if (user instanceof ServerPlayer player) {
			String problem = problem(player);
			if (problem != null) {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.guild." + problem));
				return InteractionResult.FAIL;
			}
			player.startUsingItem(hand);
			level.playSound(null, player, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.8F);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return READING;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.BLOCK;
	}

	@Override
	public void onUseTick(Level world, LivingEntity user, ItemStack stack, int left) {
		if (!(user instanceof ServerPlayer player) || !(world instanceof ServerLevel level)) {
			return;
		}
		if (player.hurtTime > 0) {
			player.stopUsingItem();
			player.sendOverlayMessage(Component.translatable("message.crystalbound.guild.in_fight"));
			return;
		}
		double angle = left * 0.35;
		double height = (READING - left) * 2.0 / READING;
		for (int i = 0; i < 2; i++) {
			level.sendParticles(ParticleTypes.END_ROD, player.getX() + Math.cos(angle + i * Math.PI), player.getY() + height, player.getZ() + Math.sin(angle + i * Math.PI), 1, 0, 0, 0, 0.01);
		}
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level world, LivingEntity user) {
		if (!(user instanceof ServerPlayer player)) {
			return stack;
		}
		String problem = problem(player);
		GlobalPos town = player.getAttached(Guild.TOWN);
		ServerLevel goal = town == null ? null : player.level().getServer().getLevel(town.dimension());
		if (problem != null || goal == null) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.guild." + (problem == null ? "no_town" : problem)));
			return stack;
		}
		player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 1);
		Vec3 spot = Vec3.atBottomCenterOf(free(goal, player, town.pos()));
		player.stopRiding();
		player.teleportTo(goal, spot.x, spot.y, spot.z, Set.of(), player.getYRot(), player.getXRot(), true);
		player.fallDistance = 0;
		goal.playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1, 1.2F);
		goal.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + 1, spot.z, 30, 0.4, 0.8, 0.4, 0.05);
		stack.consume(1, player);
		return stack;
	}

	/** Somebody may have built there since. */
	private static BlockPos free(ServerLevel level, ServerPlayer player, BlockPos wanted) {
		BlockPos pos = wanted;
		while (pos.getY() < level.getMaxY() - 2 && !level.noCollision(player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(pos)))) {
			pos = pos.above();
		}
		return pos;
	}
}
