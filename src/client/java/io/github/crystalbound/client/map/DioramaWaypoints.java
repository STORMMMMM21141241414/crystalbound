package io.github.crystalbound.client.map;

import io.github.crystalbound.client.WaypointHud;
import io.github.crystalbound.waypoint.Waypoint;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shows our waypoints on Diorama's map, as a layer of its public API ({@code dev.diorama.api.MapLayer}): a crystal in the
 * colour of the waypoint and its name. Nothing is written into Diorama's own waypoints. Called by name, see {@link DioramaMinimap}.
 */
public final class DioramaWaypoints {
	private static final Logger LOGGER = LoggerFactory.getLogger("crystalbound");
	private static final String API = "dev.diorama.api.";
	private static final String LAYER = "waypoints";
	/** What a layer can show at most. */
	private static final int MOST = 1024;

	/** Gives the open layer something else to show. */
	private static @Nullable MethodHandle replace;
	private static @Nullable List<Waypoint> shown;
	private static @Nullable Object content;

	private DioramaWaypoints() {
	}

	/** @param api what Diorama gives its addons */
	static void ready(Object api) {
		try {
			Object layer = Class.forName(API + "DioramaApi").getMethod("openLayer", String.class).invoke(api, LAYER);
			replace = MethodHandles.publicLookup().unreflect(Class.forName(API + "MapLayer").getMethod("replace", Class.forName(API + "LayerContent"))).bindTo(layer);
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			off(e);
			return;
		}
		ClientTickEvents.END_CLIENT_TICK.register(client -> update());
	}

	/** Diorama empties the layer when another world opens, maybe after we have heard of its waypoints. The same content again costs nothing. */
	private static void update() {
		if (replace == null) {
			return;
		}
		try {
			if (shown != WaypointHud.all()) {
				content = content(WaypointHud.all());
				shown = WaypointHud.all();
			}
			replace.invoke(content);
		} catch (Throwable e) {
			off(e);
		}
	}

	private static Object content(List<Waypoint> waypoints) throws ReflectiveOperationException {
		Class<?> dimensions = Class.forName(API + "DimensionId");
		Class<?> icons = Class.forName(API + "ResourceId");
		Class<?> markers = Class.forName(API + "Marker");
		Class<?> marker = Class.forName(API + "Marker$Builder");
		Class<?> contents = Class.forName(API + "LayerContent$Builder");
		Method start = markers.getMethod("builder", dimensions, double.class, double.class, double.class);
		Object all = Class.forName(API + "LayerContent").getMethod("builder").invoke(null);
		for (Waypoint waypoint : waypoints.subList(0, Math.min(MOST, waypoints.size()))) {
			var pos = waypoint.at().pos();
			Object one = start.invoke(null, dimensions.getMethod("of", String.class).invoke(null, waypoint.at().dimension().identifier().toString()), pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
			marker.getMethod("rgb", int.class).invoke(one, waypoint.color().rgb);
			marker.getMethod("icon", icons).invoke(one, icons.getMethod("of", String.class, String.class).invoke(null, "crystalbound", "waypoint_" + waypoint.color().getSerializedName()));
			marker.getMethod("label", String.class).invoke(one, waypoint.name());
			contents.getMethod("add", markers).invoke(all, marker.getMethod("build").invoke(one));
		}
		return contents.getMethod("build").invoke(all);
	}

	private static void off(Throwable e) {
		LOGGER.warn("Waypoints on Diorama's map are turned off: this version of Diorama has another API", e);
		replace = null;
	}
}
