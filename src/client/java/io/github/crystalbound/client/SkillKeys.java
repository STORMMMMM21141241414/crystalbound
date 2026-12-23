package io.github.crystalbound.client;

import com.google.common.collect.Maps;
import io.github.crystalbound.Network.Action;
import io.github.crystalbound.Network.CooldownPayload;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** The four keys abilities can lie on, and how long each ability still needs. */
public final class SkillKeys {
	public static final List<KeyMapping> KEYS = List.of(CrystalboundClient.key("ability_1", GLFW.GLFW_KEY_R), CrystalboundClient.key("ability_2", GLFW.GLFW_KEY_V),
			CrystalboundClient.key("ability_3", GLFW.GLFW_KEY_G), CrystalboundClient.key("ability_4", GLFW.GLFW_KEY_X));

	private static final class Pause {
		final int total;
		int left;

		Pause(int total) {
			this.total = total;
			this.left = total;
		}
	}

	private static final Map<Skill, Pause> PAUSES = Maps.newEnumMap(Skill.class);
	private static final Map<Skill, Pause> FORGOTTEN = Maps.newEnumMap(Skill.class);

	private SkillKeys() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(SkillKeys::tick);
	}

	static void start(CooldownPayload payload) {
		if (payload.skill() >= 0 && payload.skill() < Skill.values().length) {
			(payload.forgotten() ? FORGOTTEN : PAUSES).put(Skill.values()[payload.skill()], new Pause(payload.ticks()));
		}
	}

	/** 1 right after it was forgotten, 0 when the player remembers it. */
	static float forgotten(Skill skill) {
		return left(FORGOTTEN.get(skill));
	}

	/** 1 right after its use, 0 when it is ready. */
	static float pause(Skill skill) {
		return left(PAUSES.get(skill));
	}

	private static float left(Pause pause) {
		return pause == null ? 0 : (float) pause.left / pause.total;
	}

	static Component name(int slot) {
		return KEYS.get(slot).getTranslatedKeyMessage();
	}

	private static void tick(Minecraft client) {
		if (client.player == null) {
			PAUSES.clear();
			FORGOTTEN.clear();
		} else if (!client.isPaused()) {
			PAUSES.values().removeIf(pause -> --pause.left <= 0);
			FORGOTTEN.values().removeIf(pause -> --pause.left <= 0);
		}
		for (int i = 0; i < SkillBook.SLOTS; i++) {
			while (KEYS.get(i).consumeClick()) {
				if (client.player != null) {
					CrystalboundClient.send(Action.USE, String.valueOf(i));
				}
			}
		}
	}
}
