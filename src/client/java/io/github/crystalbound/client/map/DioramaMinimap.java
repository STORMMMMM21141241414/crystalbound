package io.github.crystalbound.client.map;

import io.github.crystalbound.client.ClientSettings;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hides Diorama's minimap, so that only the world map is left. Its public API has a call for that ({@code dev.diorama.api.Hud}).
 * It is called by name, so that Crystalbound can be built without Diorama. Diorama's own settings stay as they are.
 */
public final class DioramaMinimap {
	private static final Logger LOGGER = LoggerFactory.getLogger("crystalbound");

	/** Diorama's parts of the screen, once it is ready. */
	private static @Nullable Object hud;
	/** Keeps the minimap hidden until it is closed. */
	private static @Nullable AutoCloseable hidden;

	private DioramaMinimap() {
	}

	/** Diorama calls this once, see the entrypoint {@code diorama} in fabric.mod.json. Without Diorama nobody does. */
	public static void ready(Object api) {
		try {
			hud = Class.forName("dev.diorama.api.DioramaApi").getMethod("hud").invoke(api);
		} catch (ReflectiveOperationException | LinkageError e) {
			LOGGER.warn("Hiding Diorama's minimap is turned off: this version of Diorama has another API", e);
		}
		update();
		DioramaWaypoints.ready(api);
	}

	/** Whether this version of Diorama lets us hide its minimap. */
	public static boolean works() {
		return hud != null;
	}

	/** Does what the setting says. */
	public static void update() {
		if (hud == null || ClientSettings.mapNoMinimap() == (hidden != null)) {
			return;
		}
		try {
			if (hidden != null) {
				hidden.close();
				hidden = null;
				return;
			}
			Object part = Arrays.stream(Class.forName("dev.diorama.api.Hud$Part").getEnumConstants()).filter(each -> each.toString().equals("MINIMAP")).findFirst().orElseThrow();
			Method hide = Class.forName("dev.diorama.api.Hud").getMethod("hide", Set.class);
			hidden = (AutoCloseable) hide.invoke(hud, Set.of(part));
		} catch (Exception | LinkageError e) {
			LOGGER.warn("Hiding Diorama's minimap is turned off: this version of Diorama has another API", e);
			hud = null;
		}
	}
}
