package io.github.crystalbound.village.town;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

/** What a village remembers about a player: when they last had their food, their scroll, or left something in the workshop. */
final class HamletNotes {
	private static final AttachmentType<Map<String, Long>> NOTES = AttachmentRegistry.create(Crystalbound.id("hamlet_notes"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG)).copyOnDeath());

	private HamletNotes() {
	}

	static void register() {
	}

	/** -1 if nothing was written down. */
	static long get(ServerPlayer player, String what, Hamlet hamlet) {
		return player.getAttachedOrElse(NOTES, Map.of()).getOrDefault(what + "/" + hamlet.key(), -1L);
	}

	static void put(ServerPlayer player, String what, Hamlet hamlet, long value) {
		Map<String, Long> next = new HashMap<>(player.getAttachedOrElse(NOTES, Map.of()));
		next.put(what + "/" + hamlet.key(), value);
		player.setAttached(NOTES, Map.copyOf(next));
	}
}
