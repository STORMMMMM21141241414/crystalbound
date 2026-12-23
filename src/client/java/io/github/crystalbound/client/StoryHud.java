package io.github.crystalbound.client;

import io.github.crystalbound.story.StoryText;
import io.github.crystalbound.story.StoryText.Kind;
import io.github.crystalbound.story.StoryTravel;
import io.github.crystalbound.story.last.BlackoutPayload;
import io.github.crystalbound.story.last.EyesPayload;
import io.github.crystalbound.story.last.HeartPayload;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** The texts of the story, one after the other and never together with the name of a boss, the stars that fill the screen on the way to an arena, and the dark. */
public final class StoryHud {
	private static final int IN = 14;
	private static final int OUT = 14;
	/** The big line of the ending stands alone for so long, then the small one takes its time. */
	private static final int ALONE = 60;
	private static final int SLOW = 40;
	private static final int DARK = 0x080814;
	private static final int STARS = 320;
	private static final int EMPTYING = 30;
	/** Ticks until it is black, and until everything can be seen again. */
	private static final int DARKENING = 10;
	private static final int DAWN = 30;
	/** The hand and the bars do not come back between two lines, nor before the ending. */
	private static final int PAUSE = 110;
	private static final int LAST_PAUSE = 20;

	private static final Deque<StoryText.Payload> WAITING = new ArrayDeque<>();
	private static StoryText.Payload shown;
	private static int age;
	private static int end;
	/** Ticks until the screen is full of stars, or 0 without them. */
	private static int filling;
	private static int filled;
	/** Counts down while they go. */
	private static int emptying;
	private static int alone;
	/** Told to stop: then everything comes back at once. */
	private static boolean stopped;
	private static int night;
	private static int nightEnd;

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(StoryText.Payload.TYPE, (payload, context) -> add(payload));
		ClientPlayNetworking.registerGlobalReceiver(StoryText.Clear.TYPE, (payload, context) -> {
			clear();
			stopped = true;
		});
		ClientPlayNetworking.registerGlobalReceiver(StoryTravel.Payload.TYPE, (payload, context) -> travel(payload.ticks()));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
			clear();
			shown = null;
			filling = emptying = alone = night = nightEnd = 0;
			EndSky.reset();
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level != null && !client.isPaused()) {
				tick();
				EndSky.tick(client);
			}
		});
	}

	/** What only happens in the End and with the Heart. */
	static void registerEnd() {
		ClientPlayNetworking.registerGlobalReceiver(BlackoutPayload.TYPE, (payload, context) -> blackout(context.client(), payload.ticks()));
		ClientPlayNetworking.registerGlobalReceiver(EyesPayload.TYPE, (payload, context) -> EndSky.set(payload));
		ClientPlayNetworking.registerGlobalReceiver(HeartPayload.TYPE, (payload, context) -> HeartScreen.receive(context.client(), payload));
	}

	private static void add(StoryText.Payload text) {
		stopped = false;
		if (text.kind() == Kind.CALL) {
			// Belongs to what happens right now.
			clear();
		}
		WAITING.add(text);
	}

	/** What a boss says comes in the place of its name, before everything else. */
	static void say(int color, Component line) {
		WAITING.addFirst(new StoryText.Payload(Kind.LINE, color, line, Component.empty()));
	}

	private static void clear() {
		WAITING.clear();
		leave();
	}

	private static void leave() {
		end = Math.min(end, age + OUT);
	}

	private static void travel(int ticks) {
		if (ticks > 0) {
			filling = ticks;
			filled = 0;
			emptying = 0;
		} else if (filling > 0) {
			emptying = EMPTYING;
		}
	}

	private static void blackout(Minecraft client, int ticks) {
		HeartScreen.close(client);
		if (ticks > 0) {
			// Already black: it only lasts longer.
			night = night > DARKENING && night < nightEnd ? DARKENING : 0;
			nightEnd = Math.max(ticks, DARKENING);
		} else {
			nightEnd = Math.min(nightEnd, night);
		}
	}

	private static void tick() {
		if (nightEnd > 0 && ++night > nightEnd + DAWN) {
			night = nightEnd = 0;
		}
		if (stopped) {
			alone = narrated(shown) ? 1 : 0;
		} else if (narrated(shown) || WAITING.stream().anyMatch(StoryHud::narrated)) {
			alone = shown != null && shown.kind() == Kind.ENDING ? LAST_PAUSE : PAUSE;
		} else {
			// While all eyes look at the player the first words are about to come.
			alone = Math.max(EndSky.stares() ? LAST_PAUSE : 0, alone - 1);
		}
		if (filling > 0) {
			filled++;
			// Whoever stays behind must not be blind for ever.
			if (emptying == 0 && filled > filling + 60) {
				emptying = EMPTYING;
			}
			if (emptying > 0 && --emptying == 0) {
				filling = 0;
			}
		}
		boolean boss = BossIntro.current() != null;
		if (shown != null) {
			if (boss) {
				leave();
			}
			if (++age >= end) {
				shown = null;
			}
		}
		if (shown == null && !boss && !WAITING.isEmpty()) {
			shown = WAITING.poll();
			age = 0;
			end = length(shown);
		}
	}

	private static int length(StoryText.Payload text) {
		int big = text.big().getString().length();
		int small = text.small().getString().length();
		if (text.kind() == Kind.CALL) {
			return IN + StoryTravel.TICKS + OUT;
		}
		return text.kind() == Kind.ENDING && small > 0 ? IN + ALONE + SLOW + StoryText.ticks(small) + OUT : IN + StoryText.ticks(big + small) + OUT;
	}

	/** Whether there is a text where the bar of a boss would be. */
	static boolean covers() {
		return shown != null && shown.kind() != Kind.CALL;
	}

	/** Whether the place at the top belongs to a text, now or in a moment, or is dark. */
	public static boolean busy() {
		return covers() || !WAITING.isEmpty() || alone() || nightEnd > 0;
	}

	private static boolean narrated(StoryText.Payload text) {
		return text != null && (text.kind() == Kind.NARRATOR || text.kind() == Kind.ENDING);
	}

	/** Whether nothing else may be on the screen, not even the hand. */
	public static boolean alone() {
		return alone > 0;
	}

	/** What is on the screen now, or null. */
	public static StoryText.Payload shown() {
		return shown;
	}

	/** With the HUD, behind an open screen. */
	public static void below(GuiGraphicsExtractor graphics) {
		if (!isFree()) {
			stars(graphics);
			text(graphics);
		}
	}

	/** After everything else. The dark also covers screens, and the stars the one that is shown on the way to another world. */
	public static void above(GuiGraphicsExtractor graphics) {
		graphics.nextStratum();
		if (isFree()) {
			stars(graphics);
			night(graphics);
			text(graphics);
		} else {
			night(graphics);
		}
	}

	private static boolean isFree() {
		return Minecraft.getInstance().screen == null || Minecraft.getInstance().screen instanceof LevelLoadingScreen;
	}

	private static float partial() {
		return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
	}

	private static void stars(GuiGraphicsExtractor graphics) {
		if (filling > 0) {
			stars(graphics, filled + partial(), emptying == 0 ? 1 : Math.max(0, emptying - partial()) / EMPTYING);
		}
	}

	private static void text(GuiGraphicsExtractor graphics) {
		// Who hides everything else wants to see the world, but the end of the story is for everybody.
		if (shown != null && (alone() || !Minecraft.getInstance().options.hideGui)) {
			text(graphics, shown, age + partial());
		}
	}

	private static void night(GuiGraphicsExtractor graphics) {
		if (nightEnd > 0) {
			float time = night + partial();
			graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), BossIntro.color(0, BossIntro.during(time, 0, DARKENING) * (1 - BossIntro.during(time, nightEnd, DAWN))));
		}
	}

	private static void text(GuiGraphicsExtractor graphics, StoryText.Payload text, float time) {
		Font font = Minecraft.getInstance().font;
		int middle = graphics.guiWidth() / 2;
		int half = Math.min(middle - 12, 190);
		float left = 1 - BossIntro.during(time, end - OUT, OUT);
		float in = BossIntro.during(time, 0, IN) * left;
		int light = ARGB.srgbLerp(0.6F, 0xFF000000 | text.color(), -1) & 0xFFFFFF;
		FormattedCharSequence big = text.big().getVisualOrderText();
		FormattedCharSequence small = text.small().getVisualOrderText();
		if (text.kind() == Kind.CALL) {
			// Low on the screen, above the stars.
			int y = Math.round(graphics.guiHeight() * 0.7F);
			graphics.fillGradient(0, y - 40, graphics.guiWidth(), y, BossIntro.color(DARK, 0), BossIntro.color(DARK, 0.7F * in));
			graphics.fillGradient(0, y, graphics.guiWidth(), y + 40, BossIntro.color(DARK, 0.7F * in), BossIntro.color(DARK, 0));
			line(graphics, font, big, middle, y, fit(font, big, half, 2.6F) * (1.1F - 0.1F * BossIntro.during(time, 0, 30)), light, in);
			return;
		}
		graphics.fillGradient(0, 0, graphics.guiWidth(), BossIntro.TOP + BossIntro.BETWEEN + 50, BossIntro.color(DARK, 0.8F * in), BossIntro.color(DARK, 0));
		float center = BossIntro.TOP + 1 + BossIntro.BETWEEN / 2F;
		float below = BossIntro.TOP + BossIntro.BETWEEN + 12;
		switch (text.kind()) {
			case PLACE, NAME -> {
				BossIntro.lines(graphics, middle, half, time, left, text.color(), light);
				float fallen = BossIntro.during(time, 6, 10);
				line(graphics, font, big, middle, center, fit(font, big, half - 8, 2.4F) * (1.25F - 0.25F * fallen), 0xFFFFFF, fallen * left);
				line(graphics, font, small, middle, below, fit(font, small, half, 1.25F), text.color(), BossIntro.during(time, 18, 12) * left);
			}
			case NARRATOR -> {
				float scale = 1.4F;
				List<FormattedCharSequence> rows = balanced(font, text.big(), Math.round(half * 2 / scale));
				while (rows.size() > 2 && scale > 0.6F) {
					scale -= 0.1F;
					rows = balanced(font, text.big(), Math.round(half * 2 / scale));
				}
				for (int i = 0; i < rows.size(); i++) {
					line(graphics, font, rows.get(i), middle, center + (i - (rows.size() - 1) / 2F) * 12 * scale, scale, light, in);
				}
			}
			case ENDING -> {
				line(graphics, font, big, middle, center, fit(font, big, half, 2.6F), 0xFFFFFF, in);
				line(graphics, font, small, middle, below, fit(font, small, half, 1.4F), text.color(), BossIntro.during(time, IN + ALONE, SLOW) * left);
			}
			default -> line(graphics, font, big, middle, center, fit(font, big, half, 2.2F), light, in);
		}
	}

	private static float fit(Font font, FormattedCharSequence text, int half, float most) {
		return Math.min(most, half * 2 / (float) Math.max(1, font.width(text)));
	}

	/** On as few rows as possible, all of them about the same length. */
	private static List<FormattedCharSequence> balanced(Font font, Component text, int most) {
		int rows = Math.max(1, font.split(text, most).size());
		int width = Math.min(most, font.width(text) / rows + 1);
		while (width < most && font.split(text, width).size() > rows) {
			width += 4;
		}
		return font.split(text, Math.min(width, most));
	}

	/** Around its middle. */
	private static void line(GuiGraphicsExtractor graphics, Font font, FormattedCharSequence text, float x, float y, float scale, int color, float alpha) {
		if (alpha < 0.05F) {
			return;
		}
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.text(font, text, -font.width(text) / 2, -4, BossIntro.color(color, alpha));
		graphics.pose().popMatrix();
	}

	/** They fly past from the middle, more and more of them, and at last there is nothing else. */
	private static void stars(GuiGraphicsExtractor graphics, float time, float left) {
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		float share = Math.min(1, time / filling);
		graphics.fill(0, 0, width, height, BossIntro.color(DARK, (0.35F * BossIntro.during(share, 0, 0.4F) + 0.65F * BossIntro.during(share, 0.55F, 0.4F)) * left));
		float reach = Mth.sqrt(width * width + height * height) / 2;
		// Faster and faster.
		float way = 0.004F * time + 0.007F * time * time / filling;
		int count = Math.round(STARS * share);
		for (int i = 0; i < count; i++) {
			float far = Mth.frac(i * 0.7548777F + way * (0.6F + i % 7 * 0.13F));
			float angle = i * 2.399963F + time * 0.004F;
			float distance = (0.05F + far * far) * reach;
			int x = Math.round(width / 2F + Mth.cos(angle) * distance);
			int y = Math.round(height / 2F + Mth.sin(angle) * distance);
			float shine = Math.min(1, far * 5) * (0.65F + 0.35F * Mth.sin(time * 0.3F + i)) * left * Math.min(1, (count - i) / 20F);
			int color = i % 9 == 0 ? 0xFFE6A8 : i % 3 == 0 ? 0xA8D8FF : 0xFFFFFF;
			int size = far < 0.45F ? 1 : 2;
			graphics.fill(x, y, x + size, y + size, BossIntro.color(color, shine));
			if (far > 0.6F && i % 4 == 0) {
				int arm = 1 + Math.round(far * 3);
				graphics.fill(x - arm, y, x + size + arm, y + size, BossIntro.color(color, shine * 0.4F));
				graphics.fill(x, y - arm, x + size, y + size + arm, BossIntro.color(color, shine * 0.4F));
			}
		}
	}
}
