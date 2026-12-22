package io.github.crystalbound.boss;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.worldgen.RareBiome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Summons a dragon at the altar in the middle of its arena. */
public final class SigilItem extends Item {
	/** From the block of the altar down to the fighting ground. */
	private static final int ALTAR_HEIGHT = 3;

	private final DragonKind kind;
	private final RareBiome home;

	public SigilItem(Properties properties, DragonKind kind, RareBiome home) {
		super(properties);
		this.kind = kind;
		this.home = home;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		Player player = context.getPlayer();
		BlockPos pos = context.getClickedPos();
		String problem = !isAltar(level, pos) ? "wrong_place" : level.getDifficulty() == Difficulty.PEACEFUL ? "peaceful"
				: !level.getEntitiesOfClass(DragonBoss.class, new AABB(pos).inflate(100)).isEmpty() ? "already_here" : null;
		if (problem != null) {
			if (player != null) {
				player.sendSystemMessage(Component.translatable("message.crystalbound.sigil." + problem, Component.translatable("biome.crystalbound." + home.id())));
			}
			return InteractionResult.FAIL;
		}
		boolean paid = player == null || !player.isCreative();
		summon(level, pos, paid);
		ItemStack stack = context.getItemInHand();
		if (paid) {
			stack.shrink(1);
		}
		return InteractionResult.SUCCESS_SERVER;
	}

	private boolean isAltar(ServerLevel level, BlockPos pos) {
		if (!level.getBlockState(pos).is(home.arena.trim())) {
			return false;
		}
		var key = ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(home.id() + "_arena"));
		StructureStart start = level.structureManager().getStructureWithPieceAt(pos, structure -> structure.is(key));
		return start.isValid() && start.getPieces().getFirst().getLocatorPosition().equals(pos);
	}

	private void summon(ServerLevel level, BlockPos altar, boolean paid) {
		DragonBoss dragon = ModEntities.dragon(kind).create(level, EntitySpawnReason.TRIGGERED);
		Vec3 center = Vec3.atBottomCenterOf(altar.below(ALTAR_HEIGHT));
		dragon.snapTo(center.x, center.y + ALTAR_HEIGHT, center.z, 0, 0);
		dragon.enterArena(center, paid);
		level.addFreshEntity(dragon);
	}
}
