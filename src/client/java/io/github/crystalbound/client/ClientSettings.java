package io.github.crystalbound.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.crystalbound.client.map.DioramaMap;
import io.github.crystalbound.client.map.DioramaMinimap;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What somebody can change about the picture on their own computer, see {@link SettingsScreen}. */
public final class ClientSettings {
	public static final int MAX_RADIUS = 8;
	private static final Logger LOGGER = LoggerFactory.getLogger("crystalbound");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("crystalbound-client.json");

	/** In the order of the screen. */
	public enum Setting {
		EYES, SHAKE, EFFECTS, CAMERA, MAP_WALKED, MAP_ICONS, MAP_MINIMAP;

		/** Those of the world map, on a page of their own. */
		public boolean isMap() {
			return this == MAP_WALKED || this == MAP_ICONS || this == MAP_MINIMAP;
		}

		public String key() {
			return "screen.crystalbound.settings." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private static final class Values {
		private boolean fewerEyes;
		private boolean lessShaking;
		private boolean fewerEffects;
		private boolean calmCamera;
		// On until somebody turns them off, also with a file from before they existed.
		private boolean mapWalkedOnly = true;
		private boolean mapNoIcons = true;
		private boolean mapNoMinimap = true;
		private int mapRadius;
	}

	private static Values values;

	private ClientSettings() {
	}

	private static Values values() {
		if (values == null) {
			values = new Values();
			if (Files.exists(FILE)) {
				try {
					Values read = GSON.fromJson(Files.readString(FILE), Values.class);
					values = read == null ? values : read;
				} catch (IOException | JsonParseException e) {
					LOGGER.warn("Cannot read {}", FILE, e);
				}
			}
		}
		return values;
	}

	public static boolean fewerEyes() {
		return values().fewerEyes;
	}

	public static boolean lessShaking() {
		return values().lessShaking;
	}

	public static boolean fewerEffects() {
		return values().fewerEffects;
	}

	/** The picture is not rolled when gravity turns. */
	public static boolean calmCamera() {
		return values().calmCamera;
	}

	/** With the mod Diorama: only chunks the player has been to are on the map, see {@link DioramaMap}. */
	public static boolean mapWalkedOnly() {
		return values().mapWalkedOnly;
	}

	/** With the mod Diorama: no players, mobs or items on the map. */
	public static boolean mapNoIcons() {
		return values().mapNoIcons;
	}

	/** With the mod Diorama: only its world map, not its minimap, see {@link DioramaMinimap}. */
	public static boolean mapNoMinimap() {
		return values().mapNoMinimap;
	}

	/** How many chunks around the player are uncovered as well. */
	public static int mapRadius() {
		return Math.clamp(values().mapRadius, 0, MAX_RADIUS);
	}

	public static void setMapRadius(int radius) {
		values().mapRadius = Math.clamp(radius, 0, MAX_RADIUS);
		save();
	}

	public static boolean get(Setting setting) {
		return switch (setting) {
			case EYES -> fewerEyes();
			case SHAKE -> lessShaking();
			case EFFECTS -> fewerEffects();
			case CAMERA -> calmCamera();
			case MAP_WALKED -> mapWalkedOnly();
			case MAP_ICONS -> mapNoIcons();
			case MAP_MINIMAP -> mapNoMinimap();
		};
	}

	public static void set(Setting setting, boolean on) {
		Values now = values();
		switch (setting) {
			case EYES -> now.fewerEyes = on;
			case SHAKE -> now.lessShaking = on;
			case EFFECTS -> now.fewerEffects = on;
			case CAMERA -> now.calmCamera = on;
			case MAP_WALKED -> {
				if (now.mapWalkedOnly != on) {
					now.mapWalkedOnly = on;
					DioramaMap.reopen();
				}
			}
			case MAP_ICONS -> now.mapNoIcons = on;
			case MAP_MINIMAP -> {
				now.mapNoMinimap = on;
				DioramaMinimap.update();
			}
		}
		save();
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(values()));
		} catch (IOException e) {
			LOGGER.warn("Cannot write {}", FILE, e);
		}
	}
}
