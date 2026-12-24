package io.github.crystalbound.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.realm.TrailItem;
import io.github.crystalbound.trophy.MemoryMirror.Memory;
import io.github.crystalbound.trophy.MemoryMirror.MirrorPayload;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.slf4j.LoggerFactory;

/** What the Memory Mirror has seen, and where that was. The pictures lie next to the screenshots. */
final class MirrorScreen extends Screen {
	private static final Identifier PICTURE = Crystalbound.id("memory_mirror_picture");
	private static final int PICTURE_WIDTH = 480;
	private static final int PICTURE_HEIGHT = 270;
	private static Memory waiting;
	private static int wait;

	private final Memory memory;
	private boolean there;

	private MirrorScreen(Memory memory) {
		super(Component.translatable("screen.crystalbound.mirror"));
		this.memory = memory;
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(MirrorPayload.TYPE, (payload, context) -> {
			if (payload.keep()) {
				waiting = payload.memory();
				wait = 3;
			} else {
				context.client().setScreen(new MirrorScreen(payload.memory()));
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (waiting != null && client.player != null && --wait <= 0) {
				keep(client, waiting);
				waiting = null;
			}
		});
	}

	private static Path file(Minecraft client, Memory memory) {
		return client.gameDirectory.toPath().resolve("crystalbound_mirror").resolve(memory.picture().replaceAll("[^a-z0-9-]", "") + ".png");
	}

	private static void keep(Minecraft client, Memory memory) {
		Path file = file(client, memory);
		Screenshot.takeScreenshot(client.getMainRenderTarget(), image -> Util.ioPool().execute(() -> {
			// The middle of the picture in the shape of the frame.
			try (image; NativeImage small = new NativeImage(PICTURE_WIDTH, PICTURE_HEIGHT, false)) {
				int width = Math.min(image.getWidth(), image.getHeight() * 16 / 9);
				int height = Math.min(image.getHeight(), image.getWidth() * 9 / 16);
				image.resizeSubRectTo((image.getWidth() - width) / 2, (image.getHeight() - height) / 2, width, height, small);
				Files.createDirectories(file.getParent());
				small.writeToFile(file);
			} catch (IOException e) {
				LoggerFactory.getLogger(MirrorScreen.class).warn("The mirror could not keep its picture", e);
			}
		}));
	}

	@Override
	protected void init() {
		if (there) {
			return;
		}
		try (var stream = Files.newInputStream(file(minecraft, memory))) {
			minecraft.getTextureManager().register(PICTURE, new DynamicTexture(() -> "memory mirror", NativeImage.read(stream)));
			there = true;
		} catch (IOException e) {
			there = false;
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		int w = Math.min(320, width - 60);
		int h = w * 9 / 16;
		int x = (width - w) / 2;
		int y = (height - h) / 2 - 8;
		int[] frame = {0xFF1E5E60, 0xFF78E8DC, 0xFF3AA8A4, 0xFF1E5E60};
		for (int i = 0; i < frame.length; i++) {
			int out = 6 - i * 2 + (i == 3 ? 1 : 0);
			graphics.fill(x - out, y - out, x + w + out, y + h + out, frame[i]);
		}
		if (there) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, PICTURE, x, y, 0, 0, w, h, PICTURE_WIDTH, PICTURE_HEIGHT, PICTURE_WIDTH, PICTURE_HEIGHT);
		} else {
			graphics.fill(x, y, x + w, y + h, 0xFF0E2C34);
			middle(graphics, Component.translatable("screen.crystalbound.mirror.lost"), y + h / 2 - 4, 0xFF78C8C0);
		}
		// A gleam runs over the glass now and then.
		int gleam = (int) (Util.getMillis() / 6 % (w * 4));
		for (int i = 0; i < h; i += 2) {
			int from = Math.max(x, x + gleam - i / 2);
			int to = Math.min(x + w, x + gleam - i / 2 + 14);
			if (from < to) {
				graphics.fill(from, y + i, to, Math.min(y + h, y + i + 2), 0x28FFFFFF);
			}
		}
		middle(graphics, title, y - 20, 0xFFBFF4EC);
		middle(graphics, way(), y + h + 13, 0xFFFFFFFF);
	}

	private void middle(GuiGraphicsExtractor graphics, Component text, int y, int color) {
		graphics.text(font, text, (width - font.width(text)) / 2, y, color, true);
	}

	private Component way() {
		if (minecraft.level.dimension() != memory.at().dimension()) {
			return Component.translatable("screen.crystalbound.mirror.other");
		}
		BlockPos goal = memory.at().pos();
		double x = goal.getX() - minecraft.player.getX();
		double z = goal.getZ() - minecraft.player.getZ();
		return Component.translatable("screen.crystalbound.mirror.away", Math.round(Math.sqrt(x * x + z * z)), TrailItem.way(minecraft.player, goal.getCenter()));
	}

	@Override
	public void onClose() {
		super.onClose();
		minecraft.getTextureManager().release(PICTURE);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
