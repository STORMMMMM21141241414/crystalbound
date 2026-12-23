package io.github.crystalbound.herald;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Network;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Everything that only exists for the fight against Herald of the Cosmos. */
public final class HeraldEnd {
	public static final EntityType<FloatingPiece> FLOATING_PIECE = type("floating_piece",
			EntityType.Builder.<FloatingPiece>of(FloatingPiece::new, MobCategory.MISC).noLootTable().noSave().sized(1, 1).clientTrackingRange(16).updateInterval(200));
	public static final EntityType<HeraldWing> HERALD_WING = type("herald_wing",
			EntityType.Builder.<HeraldWing>of(HeraldWing::new, MobCategory.MONSTER).noLootTable().noSave().sized(2.6F, 2.6F).clientTrackingRange(10).updateInterval(1));

	private HeraldEnd() {
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(HERALD_WING, HeraldWing.createAttributes());
		Payloads.register();
		Pieces.register();
		Scenes.register();
		Keepsakes.register();
	}

	private static <T extends Entity> EntityType<T> type(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	// ---- pieces ----
	/**
	 * The island is gone and seven pieces are left. Everybody who stands on it has one below them, and the others lie at {@code wanted} or where they will float.
	 */
	public static void breakUp(ServerLevel level, Vec3 middle, List<Vec3> wanted, List<ServerPlayer> players) {
		// Everybody first, then the places that were asked for.
		List<Vec3> homes = new ArrayList<>();
		Stream.concat(players.stream().filter(player -> player.getY() > middle.y - 6).map(Entity::position), wanted.stream()).forEach(spot -> {
			Vec3 at = spot.subtract(middle).multiply(1, 0, 1);
			double far = at.length();
			at = far > 26 ? at.scale(26 / far) : at;
			Vec3 place = at;
			if (homes.size() < FloatingPiece.COUNT && homes.stream().noneMatch(home -> home.distanceTo(place) < 4.5)) {
				homes.add(place);
			}
		});
		// The ring is turned so that nobody has a long way.
		boolean[] taken = new boolean[FloatingPiece.COUNT];
		double offset = homes.isEmpty() ? 0 : Math.atan2(homes.getFirst().z, homes.getFirst().x) - FloatingPiece.angle(0);
		for (Vec3 home : homes) {
			double angle = Math.atan2(home.z, home.x) - offset;
			int best = -1;
			for (int slot = 0; slot < taken.length; slot++) {
				if (!taken[slot] && (best < 0 || off(angle, slot) < off(angle, best))) {
					best = slot;
				}
			}
			taken[best] = true;
			FloatingPiece.floating(level, middle, best, Mth.floor(home.x + 0.5), Mth.floor(home.z + 0.5), offset);
		}
		for (int slot = 0; slot < taken.length; slot++) {
			if (!taken[slot]) {
				double angle = FloatingPiece.angle(slot) + offset;
				FloatingPiece.floating(level, middle, slot, (int) Math.round(Math.cos(angle) * 15), (int) Math.round(Math.sin(angle) * 15), offset);
			}
		}
	}

	private static double off(double angle, int slot) {
		return Math.abs(Mth.wrapDegrees(Math.toDegrees(angle - FloatingPiece.angle(slot))));
	}

	/** Four are chosen that stay, each with a rock to hide behind. The others fall in {@code ticks}. Those with somebody on them always stay, and then their neighbours. */
	public static void fewer(ServerLevel level, List<ServerPlayer> players, int ticks) {
		List<FloatingPiece> pieces = Pieces.floating(level).stream().filter(piece -> !piece.falls()).sorted(Comparator.comparingInt(piece -> {
			boolean used = players.stream().anyMatch(player -> Pieces.nearest(level, player.position()) == piece);
			boolean beside = Pieces.floating(level).stream().anyMatch(other -> other.slot() / 2 == piece.slot() / 2 && other != piece
					&& players.stream().anyMatch(player -> Pieces.nearest(level, player.position()) == other));
			return used ? 0 : beside ? 1 : 2 + piece.slot();
		})).toList();
		for (int i = 0; i < pieces.size(); i++) {
			if (i < FloatingPiece.FEW) {
				pieces.get(i).rock();
			} else {
				pieces.get(i).doom(ticks);
			}
		}
	}

	/** They go back to where they broke out. */
	public static void goBack(ServerLevel level) {
		Pieces.floating(level).forEach(FloatingPiece::goBack);
	}

	/** Splits the piece at this place. */
	public static void cut(FloatingPiece piece, float yaw) {
		piece.cut(yaw);
	}

	public static void spike(FloatingPiece piece, Vec3 spot) {
		piece.spike(spot);
	}

	public static void hurl(ServerLevel level, Vec3 middle, Vec3 from, Vec3 goal, int flight) {
		Vec3 home = from.subtract(middle);
		FloatingPiece.thrown(level, middle, Mth.floor(home.x + 0.5), Mth.floor(home.z + 0.5), goal, flight);
	}

	// ---- effects ----
	/** Blocks fly away from a place. */
	public static void debris(ServerLevel level, Vec3 at, double wide, double force, int count, int way, Vec3 to, List<BlockState> blocks) {
		if (!blocks.isEmpty()) {
			Payloads.Debris payload = new Payloads.Debris(at, to, (float) wide, (float) force, count, way, blocks);
			level.getPlayers(player -> player.distanceToSqr(at) < 120 * 120).forEach(player -> Network.send(player, payload));
		}
	}

	public static void music(List<ServerPlayer> players, int music) {
		players.forEach(player -> Network.send(player, new Payloads.Hush(music)));
	}

	/** Cracks in the ground. {@code progress} from 0 to 9, -1 takes them away again. */
	public static void crack(ServerLevel level, BlockPos pos, int progress) {
		level.destroyBlockProgress(-1000 - Math.floorMod(pos.hashCode(), 1_000_000), pos, progress);
	}

	/** Whoever has fallen stands on the nearest piece again, or on the ground of the island. */
	public static Vec3 rescue(ServerLevel level, Vec3 middle, ServerPlayer player) {
		FloatingPiece piece = Pieces.nearest(level, player.position().multiply(1, 0, 1).add(0, middle.y, 0));
		if (piece != null) {
			return piece.stand(player.position());
		}
		Vec3 way = player.position().subtract(middle).multiply(1, 0, 1);
		double far = Math.min(way.length(), 22);
		for (double radius = far; radius >= 0; radius -= 1) {
			Vec3 spot = middle.add(way.length() < 0.1 ? Vec3.ZERO : way.normalize().scale(radius));
			if (Island.ground(level, spot)) {
				return spot;
			}
		}
		return middle;
	}
}
