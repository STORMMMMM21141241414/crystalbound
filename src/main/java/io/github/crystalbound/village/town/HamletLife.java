package io.github.crystalbound.village.town;

import io.github.crystalbound.city.life.CityLife;
import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.city.life.Job;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Those who work in the new buildings of the villages. As in the cities they are only there while a player is near. */
final class HamletLife {
	private static final double SEEN = 72;
	private static final double GONE = 88;
	private static final Map<String, CityPerson> HERE = new HashMap<>();

	private HamletLife() {
	}

	static void forget() {
		HERE.clear();
	}

	static void tick(ServerLevel level) {
		if (level.getServer().getTickCount() % 20 != 13) {
			return;
		}
		HERE.values().removeIf(person -> {
			ServerPlayer near = level.getNearestPlayer(person, GONE) instanceof ServerPlayer player ? player : null;
			if (near == null) {
				person.discard();
			}
			return person.isRemoved();
		});
		for (Hamlet hamlet : Hamlets.all(level)) {
			if (hamlet.state().built().isEmpty() || level.players().stream().noneMatch(player -> player.blockPosition().closerThan(hamlet.center(), 240))) {
				continue;
			}
			for (Hamlet.Post post : hamlet.state().posts()) {
				Job job = Job.parse(post.what());
				String key = hamlet.key() + "/" + post.what();
				if (job != null && !HERE.containsKey(key) && level.players().stream().anyMatch(player -> player.blockPosition().closerThan(post.pos(), SEEN)) && level.isPositionEntityTicking(post.pos())) {
					HERE.put(key, CityLife.appear(level, hamlet.city(), hamlet.key(), job, post.pos(), post.yaw()));
				}
			}
		}
	}
}
