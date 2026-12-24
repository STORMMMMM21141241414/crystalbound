package io.github.crystalbound.client.map;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Decides whether the mixins into Diorama are used. They are written for one version of another author's mod, so each part is
 * only turned on if everything it needs is still there, and a part is never used by half.
 */
public final class DioramaPlugin implements IMixinConfigPlugin {
	private static final Logger LOGGER = LoggerFactory.getLogger("crystalbound");
	/** The version this was written for and tested with. */
	private static final String TESTED = "0.15.1";

	static final String WALKED = "Uncovering only walked chunks";
	static final String ICONS = "Hiding players, mobs and items";

	private static final String SESSION = "dev/diorama/MapSession";
	private static final String CLIENT = "(Lnet/minecraft/client/Minecraft;)V";

	/** Class, then name and type of each method or field that has to be there. */
	private static final Map<String, Map<String, List<String>>> NEEDED = Map.of(
			WALKED, Map.of(
					SESSION, List.of("schedule(IIJ[I)V", "tick" + CLIENT, "tickSession" + CLIENT, "close(Z)V", "switchTraceNanos()J",
							"mapFolder(Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/lang/String;)Ljava/nio/file/Path;", "level:Lnet/minecraft/client/multiplayer/ClientLevel;"),
					"dev/diorama/render/MapViewport", List.of("maskPixels:[I", "softBytes:[B", "roundOff(I)V", "writeSoft(DZZ)V"),
					"dev/diorama/Settings", List.of("mapSavedChunks:Z"),
					"dev/diorama/Maps", List.of("tileFolder(Ljava/lang/String;Ljava/lang/String;)Ljava/nio/file/Path;"),
					"dev/diorama/render/SavedChunkImport", List.of(
							"start(Ldev/diorama/render/MapLevel;Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/util/function/Consumer;)Ldev/diorama/render/SavedChunkImport;",
							"startShared(Ldev/diorama/render/MapLevel;Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/util/function/Consumer;)Ldev/diorama/render/SavedChunkImport;")),
			ICONS, Map.of("dev/diorama/render/Radar", List.of("collect(Ldev/diorama/render/MapViewport$View;FZ)Ljava/util/List;")));

	private static final Map<String, Boolean> FITS = new HashMap<>();

	/** Whether Diorama is installed and has all that a part needs. Warns once if it is another Diorama than expected. */
	static synchronized boolean fits(String part) {
		return FITS.computeIfAbsent(part, DioramaPlugin::look);
	}

	private static boolean look(String part) {
		Optional<ModContainer> diorama = FabricLoader.getInstance().getModContainer(DioramaMap.MOD);
		if (diorama.isEmpty()) {
			return false;
		}
		String version = diorama.get().getMetadata().getVersion().getFriendlyString();
		for (Map.Entry<String, List<String>> each : NEEDED.get(part).entrySet()) {
			String missing = missing(diorama.get(), each.getKey(), each.getValue());
			if (missing != null) {
				LOGGER.warn("{} on Diorama's map is turned off: Diorama {} has no {} (Crystalbound was made for Diorama {})", part, version, missing, TESTED);
				return false;
			}
		}
		LOGGER.info("{} on Diorama's map is ready (Diorama {})", part, version);
		return true;
	}

	private static String missing(ModContainer mod, String type, List<String> members) {
		String name = type.replace('/', '.');
		Optional<Path> file = mod.findPath(type + ".class");
		if (file.isEmpty()) {
			return name;
		}
		ClassNode node = new ClassNode();
		try (InputStream in = Files.newInputStream(file.get())) {
			new ClassReader(in).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
		} catch (IOException | RuntimeException e) {
			return "readable " + name;
		}
		for (String member : members) {
			if (node.methods.stream().noneMatch(m -> (m.name + m.desc).equals(member)) && node.fields.stream().noneMatch(f -> (f.name + ":" + f.desc).equals(member))) {
				return name + "." + member;
			}
		}
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String target, String mixin) {
		return fits(mixin.endsWith("RadarMixin") ? ICONS : WALKED);
	}

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public void acceptTargets(Set<String> mine, Set<String> others) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
	}

	@Override
	public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
	}
}
