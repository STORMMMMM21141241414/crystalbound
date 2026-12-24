package io.github.crystalbound.nether;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** The small helpers of the bosses in the Nether. */
public final class NetherCreatures {
	public static final EntityType<NetherHelper> VAT_SLIME = helper("vat_slime", 1.3F, 1.2F);
	public static final EntityType<NetherHelper> ROOT_HOUND = helper("root_hound", 1, 1.2F);

	private NetherCreatures() {
	}

	private static EntityType<NetherHelper> helper(String name, float width, float height) {
		return NetherPlaces.entity(name, EntityType.Builder.<NetherHelper>of(NetherHelper::new, MobCategory.MONSTER).noLootTable().noSave().fireImmune().sized(width, height).clientTrackingRange(10));
	}

	static void register() {
		FabricDefaultAttributeRegistry.register(VAT_SLIME, NetherHelper.attributes(34, 0.24));
		FabricDefaultAttributeRegistry.register(ROOT_HOUND, NetherHelper.attributes(44, 0.36));
	}
}
