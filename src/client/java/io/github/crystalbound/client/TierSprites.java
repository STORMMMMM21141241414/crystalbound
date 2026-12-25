package io.github.crystalbound.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.client.mixin.SpriteSourcesAccessor;
import io.github.crystalbound.gear.Gear;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;

/**
 * Makes white pictures from those of all gear while the game loads: the edge, the bright parts and a band of light in several places.
 * {@link TierLooks} paints them over the item in the color of its tier, so no picture has to be drawn four times.
 */
record TierSprites() implements SpriteSource {
	static final int BANDS = 8;
	private static final MapCodec<TierSprites> CODEC = MapCodec.unit(new TierSprites());
	private static final Pattern VANILLA = Pattern.compile("item/(.*_(sword|spear|axe|helmet|chestplate|leggings|boots)|bow.*|crossbow.*|mace|trident.*|elytra)(_in_hand|_overlay)?");

	static void register() {
		SpriteSourcesAccessor.crystalbound$sources().put(Crystalbound.id("tiers"), CODEC);
	}

	static Identifier id(String part, Identifier sprite) {
		return Crystalbound.id("tier/" + part + "/" + sprite.getNamespace() + "/" + sprite.getPath());
	}

	@Override
	public MapCodec<TierSprites> codec() {
		return CODEC;
	}

	@Override
	public void run(ResourceManager resources, Output output) {
		Set<String> gear = new HashSet<>();
		Gear.origins().keySet().forEach(item -> gear.add(BuiltInRegistries.ITEM.getKey(item).getPath()));
		Arrays.stream(new String[] {"fire_staff", "plant_staff", "earth_staff", "lightning_staff", "water_staff"}).forEach(gear::add);
		TEXTURE_ID_CONVERTER.listMatchingResources(resources).forEach((file, resource) -> {
			Identifier id = TEXTURE_ID_CONVERTER.fileToId(file);
			if (!id.getPath().startsWith("item/")) {
				return;
			}
			String name = id.getPath().substring(5);
			boolean own = id.getNamespace().equals(Crystalbound.MOD_ID) && (gear.contains(name) || gear.contains(name.replaceAll("_(pulling_\\d|in_hand|blocking|\\d)$", "")));
			if (own || id.getNamespace().equals("minecraft") && VANILLA.matcher(id.getPath()).matches()) {
				add(output, "edge", id, resource, TierSprites::edge);
				add(output, "glow", id, resource, TierSprites::glow);
				for (int band = 0; band < BANDS; band++) {
					double center = (band + 0.5) / BANDS;
					add(output, "band" + band, id, resource, (image, x, y, w, h) -> band(image, x, y, w, h, center));
				}
			}
		});
	}

	private interface Painter {
		int paint(NativeImage image, int x, int y, int width, int height);
	}

	private static void add(Output output, String part, Identifier from, Resource resource, Painter painter) {
		Identifier id = id(part, from);
		output.add(id, loader -> {
			SpriteContents source = loader.loadSprite(from, resource);
			if (source == null) {
				return null;
			}
			try (source; var stream = resource.open(); NativeImage image = NativeImage.read(stream)) {
				int width = source.width();
				int height = source.height();
				NativeImage picture = new NativeImage(width, height, true);
				for (int x = 0; x < width; x++) {
					for (int y = 0; y < height; y++) {
						picture.setPixel(x, y, ARGB.alpha(image.getPixel(x, y)) < 26 ? 0 : painter.paint(image, x, y, width, height));
					}
				}
				return new SpriteContents(id, new FrameSize(width, height), picture);
			} catch (java.io.IOException e) {
				return null;
			}
		});
	}

	private static double light(int color) {
		return (ARGB.red(color) * 0.3 + ARGB.green(color) * 0.59 + ARGB.blue(color) * 0.11) / 255;
	}

	private static int white(double strength, double light) {
		int value = (int) (255 * Math.clamp(light, 0, 1));
		return ARGB.color((int) (255 * Math.clamp(strength, 0, 1)), value, value, value);
	}

	private static boolean open(NativeImage image, int x, int y, int width, int height) {
		return x < 0 || y < 0 || x >= width || y >= height || ARGB.alpha(image.getPixel(x, y)) < 26;
	}

	private static int edge(NativeImage image, int x, int y, int width, int height) {
		boolean edge = open(image, x - 1, y, width, height) || open(image, x + 1, y, width, height) || open(image, x, y - 1, width, height) || open(image, x, y + 1, width, height);
		return edge ? white(0.85, 0.62 + 0.5 * light(image.getPixel(x, y))) : 0;
	}

	/** The brighter a pixel is compared to the others, the more it glows. */
	private static int glow(NativeImage image, int x, int y, int width, int height) {
		double most = 0;
		double sum = 0;
		int count = 0;
		for (int i = 0; i < width; i++) {
			for (int j = 0; j < height; j++) {
				if (!open(image, i, j, width, height)) {
					double light = light(image.getPixel(i, j));
					most = Math.max(most, light);
					sum += light;
					count++;
				}
			}
		}
		double middle = sum / Math.max(1, count);
		double share = (light(image.getPixel(x, y)) - middle) / Math.max(0.05, most - middle);
		return share <= 0.12 ? 0 : white(0.35 + share * 0.6, 0.75 + share * 0.3);
	}

	private static int band(NativeImage image, int x, int y, int width, int height, double center) {
		double at = (x + 0.5) / width * 0.5 + (y + 0.5) / height * 0.5;
		double far = Math.abs(at - center) / 0.09;
		return far >= 1 ? 0 : white(1 - far * 0.7, 1);
	}
}
