package io.github.crystalbound.city.life;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CityItems;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.plan.Canvas;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/** Whoever becomes a master of the guild gets a statue in the trophy halls of all three cities. The latest one stands there. */
public final class Statues {
	private static final AttachmentType<List<ResolvableProfile>> MASTERS = AttachmentRegistry.createPersistent(Crystalbound.id("masters"), ResolvableProfile.CODEC.listOf());
	private static final String TAG = "crystalbound_statue";
	private static final Map<City, Mannequin> HERE = new EnumMap<>(City.class);

	private Statues() {
	}

	public static void add(ServerPlayer player) {
		ServerLevel level = player.level().getServer().overworld();
		List<ResolvableProfile> masters = new ArrayList<>(level.getAttachedOrElse(MASTERS, List.of()));
		masters.add(ResolvableProfile.createResolved(player.getGameProfile()));
		level.setAttached(MASTERS, List.copyOf(masters));
		forget();
	}

	static void forget() {
		HERE.values().forEach(Mannequin::discard);
		HERE.clear();
	}

	static void tick(ServerLevel level, CitySite site, Canvas plan, List<ServerPlayer> near) {
		List<ResolvableProfile> masters = level.getAttachedOrElse(MASTERS, List.of());
		BlockPos place = plan.places.get("statue");
		Mannequin here = HERE.get(site.city());
		if (masters.isEmpty() || place == null || here != null && here.isAlive() && !here.isRemoved()) {
			return;
		}
		BlockPos at = site.at(place);
		if (near.stream().noneMatch(player -> player.blockPosition().closerThan(at, 60)) || !level.isPositionEntityTicking(at)) {
			return;
		}
		// One that an older game has left behind.
		level.getEntitiesOfClass(Mannequin.class, new net.minecraft.world.phys.AABB(at).inflate(3), old -> old.entityTags().contains(TAG)).forEach(Mannequin::discard);
		Mannequin statue = EntityType.MANNEQUIN.create(level, EntitySpawnReason.TRIGGERED);
		ResolvableProfile master = masters.getLast();
		statue.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
		statue.setYHeadRot(0);
		statue.setYBodyRot(0);
		statue.setComponent(DataComponents.PROFILE, master);
		statue.addTag(TAG);
		statue.setInvulnerable(true);
		statue.setNoGravity(true);
		statue.setCustomName(Component.translatable("rank.crystalbound.master.title", master.name().orElse("")).withStyle(style -> style.withColor(0xFFD25A)));
		statue.setCustomNameVisible(true);
		statue.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
		statue.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
		statue.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
		statue.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(CityItems.HUNTERS_HORN));
		level.addFreshEntity(statue);
		HERE.put(site.city(), statue);
	}
}
