package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A limb of a boss that can be hit, see {@link BossBody}. It is no entity of the world: the level finds it through its boss. */
public final class BossPart extends Entity {
	/** Implemented by every level. */
	public interface Holder {
		/** The bosses with limbs in this level. */
		Set<Boss> crystalbound$bosses();
	}

	public final Boss boss;
	public final String name;

	BossPart(Boss boss, String name) {
		super(ModEntities.BOSS_PART, boss.level());
		this.boss = boss;
		this.name = name;
		noPhysics = true;
	}

	/** Those in this level that are still there. */
	public static List<Boss> bosses(Level level) {
		Set<Boss> bosses = ((Holder) level).crystalbound$bosses();
		if (bosses.isEmpty()) {
			return List.of();
		}
		bosses.removeIf(boss -> boss.isRemoved() || boss.level() != level);
		return List.copyOf(bosses);
	}

	public static Set<Boss> none() {
		return new HashSet<>();
	}

	/** Whether any limb touches a box. */
	public static boolean touches(Boss boss, AABB box) {
		return boss.body().parts().stream().anyMatch(part -> part.getBoundingBox().intersects(box));
	}

	/** Square of the distance from a point to a boss or its closest limb. */
	public static double distanceToSqr(Entity entity, Vec3 point) {
		return entity instanceof Boss boss && boss.body() != null ? boss.body().parts().stream().mapToDouble(part -> part.getBoundingBox().distanceToSqr(point)).min().orElse(1e9)
				: entity.getBoundingBox().distanceToSqr(point);
	}

	/** The boss instead of its limb, everything else as it is. */
	public static Entity whole(Entity entity) {
		return entity instanceof BossPart part ? part.boss : entity;
	}

	void moveTo(AABB box) {
		Vec3 foot = box.getBottomCenter();
		setPosRaw(foot.x, foot.y, foot.z);
		setOldPosAndRot();
		setBoundingBox(box);
	}

	@Override
	public boolean isPickable() {
		return boss.isAlive();
	}

	@Override
	public ItemStack getPickResult() {
		return boss.getPickResult();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return boss.hurtServer(level, source, damage);
	}

	@Override
	public boolean is(Entity other) {
		return this == other || boss == other;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
