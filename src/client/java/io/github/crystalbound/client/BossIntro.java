package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.SigilItem;
import io.github.crystalbound.boss.StoryFight;
import io.github.crystalbound.nether.NetherGear;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryProgress;
import java.util.Comparator;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The name of a boss between two lines while it awakens, in its own colours and with something of its own drifting around. */
public final class BossIntro implements HudElement {
	private static final double SIGHT = 80;
	/** Ticks of the awakening; the shortest one takes 100. */
	private static final int LINES = 8;
	private static final int TITLE = 14;
	private static final int WORDS = 26;
	private static final int END = 86;
	public static final int GONE = 98;
	private static final int BAR = 22;
	static final int TOP = 45;
	static final int BETWEEN = 30;
	private static final int MOTES = 34;

	/** Whose name was shown last, until it has said its line. */
	private static Boss last;

	/** {@code main} for the lines and the sentence, {@code light} for what shines, {@code dark} behind it. The motes fly by {@code x} and {@code y} pixels per tick. */
	private record Style(int main, int light, int dark, float x, float y, int size, boolean flicker) {
	}

	private static Style style(BossKind kind) {
		return switch (kind) {
			case SOLARETH -> new Style(0xFFA028, 0xFFF0B0, 0x301404, 0.2F, -0.7F, 2, false);
			case NOCTYRR -> new Style(0x5C8CFF, 0xFFDC50, 0x060A24, 1.6F, 2.2F, 1, true);
			case GULGRATH -> new Style(0x9CC454, 0xE0F0A0, 0x101C08, 0.1F, -0.3F, 2, false);
			case VESPERGONG -> new Style(0xF0A050, 0xFFE8C0, 0x2C140C, 1.4F, 0, 1, false);
			case CINDRAK -> new Style(0xFF5A28, 0xFFC850, 0x200806, 0.4F, -1.1F, 1, true);
			case MYCELIA -> new Style(0x46D8B8, 0xD0A0FF, 0x140E28, 0.3F, 0.2F, 2, false);
			case PRISMARA -> new Style(0xE874F4, 0xFFE0FF, 0x200C30, -0.2F, 0.1F, 1, true);
			case OSSURON -> new Style(0xE8DCB8, 0xFFFFFF, 0x1C140E, -0.5F, 0.5F, 2, false);
			case KARKATHEL -> new Style(0x40C4D8, 0xFFA078, 0x04182A, 0, -0.5F, 2, false);
			case HRIMGARD -> new Style(0x9CD4FF, 0xFFFFFF, 0x0A1830, 0.6F, 0.8F, 1, false);
			case NIHILEX -> new Style(0xA050F0, 0xF0D0FF, 0x0A0418, -0.3F, -0.2F, 1, true);
			case MORROWICK -> new Style(0xFFB040, 0xFFF0C0, 0x1C0E06, 0.15F, -0.45F, 1, true);
			case CALLIGRAVE -> new Style(0xE8E2D0, 0xFFFFFF, 0x14131A, -0.5F, 0.35F, 3, false);
			case CERVANE -> new Style(0x6FC8FF, 0xE8FBFF, 0x06140F, 0.25F, -0.2F, 2, true);
			case MOURNHILD -> new Style(0x9FC8C0, 0xE8FBFF, 0x0C1414, -0.3F, 0.4F, 3, false);
			case TZAKURU -> new Style(0x3FE08C, 0xF6D878, 0x06180E, 0.2F, 0.3F, 2, true);
			case SKAELOR -> new Style(0xD8ECFF, 0xF0C860, 0x0C1826, 0.35F, 0.6F, 1, true);
			case HOROLITH -> new Style(0xFFD070, 0xE8FBFF, 0x0A0A20, 0.6F, 0, 2, true);
			case VIPRESSA -> new Style(0x9CE04C, 0xF0E8B0, 0x0A1A0A, -0.25F, 0.45F, 3, false);
			case ROSMARROW -> new Style(0xFF4058, 0xFFD080, 0x1C060A, 0.3F, 0, 2, true);
			case LETHEWYN -> new Style(0x40E0D8, 0xD0FFF8, 0x04161C, -0.2F, 0.5F, 3, false);
			case VHOOR -> new Style(0xB8B4D0, 0xFFFFFF, 0x08080E, 0, 0, 1, true);
			case ORREVANE -> new Style(0xFFA850, 0xFFF4D0, 0x1C0C06, 0.3F, 1.2F, 4, false);
			case SAINT -> new Style(0x9FD4FF, 0xFFE8A8, 0x0A1026, 0.2F, -0.4F, 1, true);
			case HERALD -> new Style(0xF0D890, 0xFFFFFF, 0x141008, 0, -0.35F, 1, false);
			case VATMOTHER -> new Style(0x7CE048, 0xE8FFB0, 0x0A1C0A, 0.1F, -0.6F, 3, false);
			case ACHROMA -> new Style(0xEFE8DC, 0xA8E8FF, 0x14181E, 0, -0.8F, 1, true);
			case MORTHANE -> new Style(0xB8A890, 0xFFE8C0, 0x12100C, -0.5F, 0.35F, 2, false);
			case PYRRHEX -> new Style(0xFF7028, 0xFFD860, 0x1C0804, 0.2F, -1.2F, 1, true);
			case NADIRRA -> new Style(0xF04058, 0xFFC0B0, 0x1C060C, 0.15F, 0.7F, 2, false);
		};
	}

	static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.HOTBAR, Crystalbound.id("boss_intro"), new BossIntro());
		// The bar of the boss would be in the way. It comes when the name goes.
		HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, vanilla -> (graphics, delta) -> {
			if (current() == null && !StoryHud.covers()) {
				vanilla.extractRenderState(graphics, delta);
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			Boss boss = current();
			if (boss == null && last != null && last.isAlive() && last.level() == client.level) {
				StoryBoss story = StoryBoss.of(last.bossKind());
				if (story != null && story.hint) {
					StoryHud.say(story.color, Component.translatable("boss.crystalbound." + story.id() + (again(client.player) ? ".hint.again" : ".hint")));
				} else if (last.bossKind() == BossKind.SAINT) {
					StoryHud.say(style(BossKind.SAINT).main, Component.translatable("boss.crystalbound.saint.warning"));
				}
			}
			last = boss;
		});
	}

	/** From the second cycle on they know for sure. */
	private static boolean again(net.minecraft.client.player.LocalPlayer player) {
		return player != null && player.getAttachedOrElse(ModAttachments.STORY, StoryProgress.EMPTY).loops() > 0;
	}

	/** Those of the story stand in the dark for a while before they awaken. */
	private static float time(Boss boss, float partialTick) {
		return boss.moveTime(partialTick) - (boss.bossKind().story() ? StoryFight.STILL : 0);
	}

	/** The boss that awakens close by, or null. */
	public static Boss current() {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null || client.options.hideGui) {
			return null;
		}
		return client.level.getEntitiesOfClass(Boss.class, client.player.getBoundingBox().inflate(SIGHT), boss -> !boss.waiting() && boss.move().ordinal() == BossMove.AWAKEN && time(boss, 0) >= 0 && time(boss, 0) < GONE)
				.stream().min(Comparator.comparingDouble(client.player::distanceToSqr)).orElse(null);
	}

	static float during(float time, float from, float length) {
		float share = Math.clamp((time - from) / length, 0, 1);
		return share * share * (3 - 2 * share);
	}

	static int color(int rgb, float alpha) {
		return Math.round(Math.clamp(alpha, 0, 1) * 255) << 24 | rgb;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Boss boss = current();
		if (boss == null) {
			return;
		}
		float time = time(boss, delta.getGameTimeDeltaPartialTick(false));
		Style style = style(boss.bossKind());
		Font font = Minecraft.getInstance().font;
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int middle = width / 2;
		float left = 1 - during(time, END, GONE - END);

		float open = during(time, 0, 10) * left;
		int bar = Math.round(BAR * open);
		graphics.fillGradient(0, 0, width, TOP + BETWEEN + 50, color(style.dark, 0.85F * open), color(style.dark, 0));
		motes(graphics, style, time, open, width);
		graphics.fill(0, 0, width, bar, 0xFF000000);
		graphics.fill(0, height - bar, width, height, 0xFF000000);

		Component title = Component.translatable("boss.crystalbound." + boss.bossKind().id() + ".title");
		Component words = Component.translatable("boss.crystalbound." + boss.bossKind().id() + ".words");
		int half = Math.min(width / 2 - 12, 190);
		float scale = Math.min(2.4F, (half * 2 - 16) / (float) font.width(title));
		lines(graphics, middle, half, time - LINES, left, style.main, style.light);
		if (time > LINES) {
			emblem(graphics, boss.bossKind(), middle, during(time, LINES, 10) * left);
		}

		float seen = during(time, TITLE, 10) * left;
		if (seen > 0.05F) {
			graphics.pose().pushMatrix();
			graphics.pose().translate(middle, TOP + 1 + BETWEEN / 2F);
			// Falls into its place.
			float size = scale * (1 + 0.25F * (1 - during(time, TITLE, 10)));
			graphics.pose().scale(size, size);
			graphics.text(font, title, -font.width(title) / 2, -4, color(0xFFFFFF, seen));
			graphics.pose().popMatrix();
		}
		String sentence = words.getString();
		int letters = Math.clamp(Math.round((time - WORDS) * 1.6F), 0, sentence.length());
		if (letters > 0 && left > 0.05F) {
			float small = Math.min(1.25F, half * 2 / (float) font.width(sentence));
			graphics.pose().pushMatrix();
			graphics.pose().translate(middle, TOP + BETWEEN + 7);
			graphics.pose().scale(small, small);
			graphics.text(font, sentence.substring(0, letters), -font.width(sentence) / 2, 0, color(style.main, left));
			graphics.pose().popMatrix();
		}
	}

	/** Two lines that grow from the middle. */
	static void lines(GuiGraphicsExtractor graphics, int middle, int half, float time, float left, int main, int light) {
		int reach = Math.round(half * during(time, 0, 16));
		if (reach <= 0) {
			return;
		}
		for (int y : new int[] {TOP, TOP + BETWEEN}) {
			graphics.fill(middle - reach, y, middle + reach, y + 1, color(main, left));
			graphics.fill(middle - reach, y + 1, middle + reach, y + 2, color(main, 0.35F * left));
			// Something shines along the line, above to the right and below to the left.
			int shine = Math.round((time * 5) % (half * 2 + 60)) - 30 - half;
			int at = y == TOP ? shine : -shine;
			int from = Math.max(-reach, at - 14);
			int to = Math.min(reach, at + 14);
			if (from < to) {
				graphics.fill(middle + from, y, middle + to, y + 1, color(light, left));
			}
		}
	}

	/** Its sigil or its Keystone rises out of the upper line. */
	private static void emblem(GuiGraphicsExtractor graphics, BossKind kind, int middle, float risen) {
		int y = Math.round(TOP - 17 * risen);
		Item item = kind.story() ? ModItems.byName(StoryBoss.of(kind).keystone()) : kind == BossKind.SAINT ? ModItems.CULT_MEDALLION : kind == BossKind.HERALD ? ModItems.HEART : kind.nether() ? NetherGear.material(kind)
				: BuiltInRegistries.ITEM.stream().filter(i -> i instanceof SigilItem sigil && sigil.kind == kind).findFirst().orElse(Items.AIR);
		graphics.enableScissor(middle - 10, 0, middle + 10, TOP);
		graphics.item(new ItemStack(item), middle - 8, y);
		graphics.disableScissor();
	}

	private static void motes(GuiGraphicsExtractor graphics, Style style, float time, float open, int width) {
		int high = TOP + BETWEEN + 40;
		for (int i = 0; i < MOTES; i++) {
			// Always the same places, spread by the golden ratio.
			float speed = 0.6F + i % 5 * 0.2F;
			int x = Math.floorMod(Math.round(i * 0.618034F * width + time * style.x * speed + Mth.sin(time * 0.08F + i) * 5), width);
			int y = Math.floorMod(Math.round(i * 37.7F + time * style.y * speed), high);
			float shown = open * (1 - y / (float) high) * (style.flicker ? 0.3F + 0.7F * Math.abs(Mth.sin(time * 0.5F + i * 2)) : 0.8F);
			int size = style.size + i % 2;
			graphics.fill(x, y, x + size, y + size, color(i % 3 == 0 ? style.light : style.main, shown));
		}
	}
}
