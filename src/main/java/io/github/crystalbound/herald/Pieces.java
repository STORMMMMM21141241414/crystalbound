package io.github.crystalbound.herald;

import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** All {@link FloatingPiece}s of a level as solid ground: whoever stands on one moves with it. */
public final class Pieces {
	/** Implemented by every level. */
	public interface Holder {
		List<FloatingPiece> crystalbound$pieces();

		void crystalbound$add(FloatingPiece piece);
	}

	/** Feet this far above or below the top still belong to it. */
	private static final double STANDS = 0.3;
	/** Who is this deep in a piece was pushed into it from below or from the side. */
	private static final double STEP = 0.7;

	private Pieces() {
	}

	static void register() {
		ServerTickEvents.START_LEVEL_TICK.register(level -> {
			List<FloatingPiece> pieces = in(level);
			step(level, level.getGameTime());
			// The last one may just have gone.
			if (!pieces.isEmpty()) {
				Vec3 middle = pieces.getFirst().position();
				// Players move on their own computer.
				level.getEntitiesOfClass(Entity.class, AABB.ofSize(middle, 60, 24, 60), entity -> !(entity instanceof ServerPlayer) && !entity.isNoGravity()).forEach(Pieces::carry);
			}
		});
	}

	/** Those that are there right now. */
	public static List<FloatingPiece> in(Level level) {
		return ((Holder) level).crystalbound$pieces();
	}

	public static List<FloatingPiece> floating(Level level) {
		return in(level).stream().filter(piece -> !piece.isThrown() && !piece.isRemoved()).toList();
	}

	/** Moves all of them. {@code time}: in ticks. */
	public static void step(Level level, double time) {
		List<FloatingPiece> pieces = in(level);
		if (pieces.isEmpty()) {
			return;
		}
		pieces.removeIf(piece -> piece.isRemoved() || piece.level() != level);
		pieces.forEach(piece -> piece.move(time));
	}

	/** Their boxes among the entities of a level, so that everything collides with them. */
	public static void find(Level level, AABB box, Predicate<? super Entity> selector, List<Entity> found) {
		for (FloatingPiece piece : in(level)) {
			for (PiecePart part : piece.parts()) {
				if (part.getBoundingBox().intersects(box) && selector.test(part)) {
					found.add(part);
				}
			}
		}
	}

	/** Takes along whoever stands on one, and pushes out whoever one of them has run into. */
	public static void carry(Entity entity) {
		if (entity.noPhysics || entity.isPassenger()) {
			return;
		}
		for (FloatingPiece piece : in(entity.level())) {
			if (piece.moved().horizontalDistanceSqr() > 4) {
				continue;
			}
			List<PiecePart> parts = piece.parts();
			for (int i = 0; i < parts.size(); i++) {
				Vec3 moved = piece.moved(i);
				AABB box = parts.get(i).getBoundingBox();
				AABB old = box.move(moved.scale(-1));
				AABB body = entity.getBoundingBox();
				boolean above = body.maxX > old.minX && body.minX < old.maxX && body.maxZ > old.minZ && body.minZ < old.maxZ;
				if (above && Math.abs(body.minY - old.maxY) < STANDS && entity.getDeltaMovement().y <= 0.01) {
					entity.setPos(entity.getX() + moved.x, box.maxY + Math.max(0, body.minY - old.maxY), entity.getZ() + moved.z);
					return;
				}
			}
			for (PiecePart part : parts) {
				push(entity, part.getBoundingBox());
			}
		}
	}

	private static void push(Entity entity, AABB box) {
		AABB body = entity.getBoundingBox();
		if (!body.deflate(1.0E-4).intersects(box)) {
			return;
		}
		if (body.minY > box.maxY - STEP) {
			entity.setPos(entity.getX(), box.maxY, entity.getZ());
			return;
		}
		double west = body.maxX - box.minX;
		double east = box.maxX - body.minX;
		double north = body.maxZ - box.minZ;
		double south = box.maxZ - body.minZ;
		double least = Math.min(Math.min(west, east), Math.min(north, south));
		double x = least == west ? -west : least == east ? east : 0;
		double z = x != 0 ? 0 : least == north ? -north : south;
		entity.setPos(entity.getX() + x, entity.getY(), entity.getZ() + z);
	}

	/** The one below these feet, or null. */
	public static FloatingPiece under(Level level, Vec3 feet) {
		for (FloatingPiece piece : floating(level)) {
			double top = piece.top(feet, 0.3);
			if (top > feet.y - 3 && top <= feet.y + STANDS) {
				return piece;
			}
		}
		return null;
	}

	/** The one whose top is next to a place, without those that are about to fall, or null. */
	public static FloatingPiece nearest(Level level, Vec3 spot) {
		return floating(level).stream().filter(piece -> !piece.falls()).min((a, b) -> Double.compare(a.place(1).distanceToSqr(spot), b.place(1).distanceToSqr(spot))).orElse(null);
	}

	/** Where a line first meets one of them, or null. */
	public static Vec3 clip(Level level, Vec3 from, Vec3 to) {
		Vec3 best = null;
		for (FloatingPiece piece : in(level)) {
			for (PiecePart part : piece.parts()) {
				Vec3 hit = part.getBoundingBox().clip(from, to).orElse(null);
				if (hit != null && (best == null || hit.distanceToSqr(from) < best.distanceToSqr(from))) {
					best = hit;
				}
			}
		}
		return best;
	}

	/** Whether something solid is between two places, a block or a piece. */
	public static boolean covered(Entity who, Vec3 from, Vec3 to) {
		return who.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getType() != HitResult.Type.MISS || clip(who.level(), from, to) != null;
	}

	static void discard(ServerLevel level) {
		in(level).forEach(Entity::discard);
	}
}
