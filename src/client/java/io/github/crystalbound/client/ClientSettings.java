package io.github.crystalbound.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What somebody can change about the picture on their own computer, see {@link SettingsScreen}. */
public final class ClientSettings {
	private static final Logger LOGGER = LoggerFactory.getLogger("crystalbound");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("crystalbound-client.json");

	/** In the order of the screen. */
	public enum Setting {
		EYES, SHAKE, EFFECTS, CAMERA;

		public String key() {
			return "screen.crystalbound.settings." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private static final class Values {
		private boolean fewerEyes;
		private boolean lessShaking;
		private boolean fewerEffects;
		private boolean calmCamera;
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

	public static boolean get(Setting setting) {
		return switch (setting) {
			case EYES -> fewerEyes();
			case SHAKE -> lessShaking();
			case EFFECTS -> fewerEffects();
			case CAMERA -> calmCamera();
		};
	}

	public static void set(Setting setting, boolean on) {
		Values now = values();
		switch (setting) {
			case EYES -> now.fewerEyes = on;
			case SHAKE -> now.lessShaking = on;
			case EFFECTS -> now.fewerEffects = on;
			case CAMERA -> now.calmCamera = on;
		}
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(now));
		} catch (IOException e) {
			LOGGER.warn("Cannot write {}", FILE, e);
		}
	}
}
