package io.github.crystalbound.client;

import io.github.crystalbound.Network;
import io.github.crystalbound.core.Element;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.phys.Vec3;

/** The marks of companions, in the colour of their element. They look like those of the dragons. */
final class Telegraphs {
	private static final class Mark {
		final Network.MarkPayload data;
		int age;

		Mark(Network.MarkPayload data) {
			this.data = data;
		}
	}

	private static final List<Mark> MARKS = new ArrayList<>();
	private static final double EDGE = 1.6;

	private Telegraphs() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Network.MarkPayload.TYPE, (payload, context) -> MARKS.add(new Mark(payload)));
		ClientTickEvents.END_LEVEL_TICK.register(level -> {
			MARKS.forEach(Telegraphs::draw);
			MARKS.removeIf(mark -> ++mark.age >= mark.data.ticks());
		});
	}

	private static int[] colors(int element) {
		if (element == Network.MarkPayload.UNBLOCKABLE) {
			return Marks.RED;
		}
		return switch (Element.values()[Math.floorMod(element, Element.values().length)]) {
			case FIRE -> new int[] {0xFF9A30, 0xFFC04A, 0xFF7A18};
			case PLANT -> new int[] {0x7ADB4A, 0xB4F07A, 0x4FB832};
			case EARTH -> new int[] {0xD8A868, 0xF0CE9A, 0xB08048};
			case LIGHTNING -> new int[] {0xFFE54A, 0xFFF6B8, 0xFFC41A};
			case WATER -> new int[] {0x4AA8FF, 0x9AD8FF, 0x2A7AE8};
			case NEUTRAL -> new int[] {0xE8E0FF, 0xFFFFFF, 0xC0B0F0};
		};
	}

	private static void draw(Mark mark) {
		Network.MarkPayload data = mark.data;
		int left = data.ticks() - mark.age;
		int[] colors = colors(data.element());
		double density = EDGE * Marks.first(mark.age == 0);
		double t = (double) mark.age / data.ticks();
		if (data.length() <= 0) {
			Marks.ring(data.at(), data.size(), density, left, colors);
			Marks.ring(data.at(), data.size() * t, 1, Math.min(3, left), colors);
			return;
		}
		double yaw = Math.toRadians(data.yaw());
		Vec3 way = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Marks.lane(data.at(), way, data.size(), data.length(), t, density, left, colors);
	}
}
