package io.github.crystalbound.herald;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One of the boxes a {@link FloatingPiece} is made of. It is no entity of the world: the level finds it through its piece. */
final class PiecePart extends Entity {
	/** Seen from the place of the piece. */
	final AABB box;

	PiecePart(FloatingPiece piece, AABB box) {
		super(HeraldEnd.FLOATING_PIECE, piece.level());
		this.box = box;
		noPhysics = true;
	}

	void follow(Vec3 place) {
		AABB now = box.move(place);
		Vec3 foot = now.getBottomCenter();
		setPosRaw(foot.x, foot.y, foot.z);
		setOldPosAndRot();
		setBoundingBox(now);
	}

	/** Players move on their own computer. Asking twice would only throw them back whenever the two are not at exactly the same time. */
	@Override
	public boolean canBeCollidedWith(Entity other) {
		return !(other instanceof ServerPlayer);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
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
