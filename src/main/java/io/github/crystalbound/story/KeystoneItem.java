package io.github.crystalbound.story;

import io.github.crystalbound.ModComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Belongs into the frame of its boss in the last temple. It only lasts for the cycle in which it was won. */
public final class KeystoneItem extends Item {
	public final StoryBoss boss;

	public KeystoneItem(Properties properties, StoryBoss boss) {
		super(properties);
		this.boss = boss;
	}

	static ItemStack stamped(ItemStack stack, int cycle) {
		stack.set(ModComponents.CYCLE, cycle);
		return stack;
	}

	/** Whether it can still light the portal. */
	public static boolean fits(ItemStack stack, ServerLevel level) {
		Integer cycle = stack.get(ModComponents.CYCLE);
		return cycle == null || cycle == Story.world(level.getServer()).cycle();
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
		if (owner.tickCount % 20 != 0) {
			return;
		}
		if (!stack.has(ModComponents.CYCLE)) {
			stamped(stack, Story.world(level.getServer()).cycle());
		} else if (!fits(stack, level)) {
			stack.setCount(0);
			level.sendParticles(ParticleTypes.ASH, owner.getX(), owner.getY(0.6), owner.getZ(), 40, 0.4, 0.4, 0.4, 0);
			level.playSound(null, owner, SoundEvents.DECORATED_POT_SHATTER, SoundSource.PLAYERS, 0.7F, 0.6F);
		}
	}
}
