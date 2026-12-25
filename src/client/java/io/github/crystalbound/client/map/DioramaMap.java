package io.github.crystalbound.client.map;

import io.github.crystalbound.client.ClientSettings;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

/**
 * What Crystalbound changes about the world map of the mod Diorama, if it is installed: only chunks the player has been to
 * are uncovered, and nobody but the player shows on it. Diorama itself stays as it is, the mixins beside this class ask here.
 *
 * <p>The walked map lies in a folder of its own next to Diorama's, so whatever was uncovered before stays on the disk and is
 * back as soon as the setting is turned off.
 */
public final class DioramaMap {
	public static final String MOD = "diorama";
	private static final String FOLDER = "-walked";

	private static @Nullable WalkedChunks walked;
	private static boolean reopen;

	private DioramaMap() {
	}

	public static boolean installed() {
		return FabricLoader.getInstance().isModLoaded(MOD);
	}

	/** Whether this version of Diorama lets us decide which chunks it uncovers. */
	public static boolean canWalk() {
		return DioramaPlugin.fits(DioramaPlugin.WALKED);
	}

	/** Whether this version of Diorama lets us leave out its icons. */
	public static boolean canHideIcons() {
		return DioramaPlugin.fits(DioramaPlugin.ICONS);
	}

	public static boolean walkedOnly() {
		return ClientSettings.mapWalkedOnly();
	}

	public static boolean noIcons() {
		return ClientSettings.mapNoIcons();
	}

	/** The folder a map is kept in. */
	public static Path folder(Path diorama) {
		return walkedOnly() ? diorama.resolveSibling(diorama.getFileName() + FOLDER) : diorama;
	}

	/** Diorama opens the map of a dimension, in this folder. */
	public static void open(@Nullable Path folder) {
		walked = walkedOnly() ? new WalkedChunks(folder) : null;
	}

	/** Null while Diorama uncovers whatever it likes. */
	public static @Nullable WalkedChunks walked() {
		return walkedOnly() ? walked : null;
	}

	/** The setting changed: the open map belongs to the other folder now. */
	public static void reopen() {
		reopen = true;
	}

	/** Whether the open map has to be closed. Says so once. */
	public static boolean takeReopen() {
		boolean now = reopen;
		reopen = false;
		return now;
	}
}
