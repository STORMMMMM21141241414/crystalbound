package io.github.crystalbound.worldgen;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

/** Draws the biomes and the levels of a world side by side, with all arenas. */
final class MapPicture {
	private static final int SIZE = 1200;
	private static final int BLOCKS = 20;
	private static final int LEGEND = 300;
	/** Every climate has one colour, which gets darker from its easy to its hard version. */
	private static final Map<String, String> COLORS = new LinkedHashMap<>();

	static {
		put("temperate, easy", "9ccc65", "plains sunflower_plains forest flower_forest birch_forest");
		put("temperate, medium", "4c8c2b", "dark_forest old_growth_birch_forest old_growth_pine_taiga old_growth_spruce_taiga");
		put("temperate, hard", "1f4d1a", "pale_garden windswept_forest");
		put("cold, easy", "f4f8fb", "snowy_plains");
		put("cold, medium", "b9d3e3", "taiga snowy_taiga");
		put("cold, medium to hard", "86b4d0", "ice_spikes");
		put("cold, hard", "5f8fb4", "frozen_peaks");
		put("warm, easy", "f0d264", "savanna savanna_plateau");
		put("warm, medium", "e09a3a", "desert windswept_savanna");
		put("warm, hard", "b4552a", "badlands wooded_badlands eroded_badlands");
		put("wet, easy", "8fb59a", "swamp");
		put("wet, medium", "2fa57e", "jungle sparse_jungle");
		put("wet, hard", "0f6b5c", "mangrove_swamp bamboo_jungle");
		put("mountain, easy", "d3c8b8", "meadow cherry_grove windswept_hills windswept_gravelly_hills");
		put("mountain, medium", "9d9186", "grove snowy_slopes stony_peaks");
		put("mountain, hard", "655c57", "jagged_peaks");
		put("sea, easy", "4f7fd6", "warm_ocean lukewarm_ocean ocean cold_ocean frozen_ocean");
		put("sea, hard", "26458f", "deep_lukewarm_ocean deep_ocean deep_cold_ocean deep_frozen_ocean");
		put("river", "7aa7e8", "river frozen_river");
		put("coast", "e9e0b0", "beach snowy_beach stony_shore mushroom_fields");
		put("biome with an arena", "d0307a", "");
	}

	private MapPicture() {
	}

	private static void put(String name, String color, String biomes) {
		COLORS.put(name, color);
		for (String biome : biomes.split(" ")) {
			COLORS.put("minecraft:" + biome, color);
		}
	}

	private static int color(String biome) {
		String color = biome.startsWith("crystalbound:") ? "d0307a" : COLORS.get(biome);
		return color == null ? 0 : Integer.parseInt(color, 16);
	}

	/** From light yellow over red to nearly black. */
	private static int levelColor(int level) {
		int[] stops = {0xfff7c4, 0xfdcf6b, 0xf58b45, 0xcf3f4c, 0x7d1f6e, 0x2a0f45};
		double t = (level - 1) / 49.0 * (stops.length - 1);
		int i = Math.min((int) t, stops.length - 2);
		double f = t - i;
		int result = 0;
		for (int shift = 16; shift >= 0; shift -= 8) {
			result |= (int) Math.round((stops[i] >> shift & 255) * (1 - f) + (stops[i + 1] >> shift & 255) * f) << shift;
		}
		return result;
	}

	static void draw(LevelMapTest.World world, long seed, Path folder) throws IOException {
		BufferedImage image = new BufferedImage(SIZE * 2 + LEGEND + 20, SIZE, BufferedImage.TYPE_INT_RGB);
		IntStream.range(0, SIZE).parallel().forEach(py -> {
			for (int px = 0; px < SIZE; px++) {
				int x = (px - SIZE / 2) * BLOCKS;
				int z = (py - SIZE / 2) * BLOCKS;
				int level = world.biomes().level.surface(x, z);
				image.setRGB(px, py, color(world.biome(x, z)));
				// A line at every tenth level.
				boolean line = level / 10 != world.biomes().level.surface(x + BLOCKS, z) / 10 || level / 10 != world.biomes().level.surface(x, z + BLOCKS) / 10;
				image.setRGB(SIZE + 20 + px, py, line ? 0x202020 : levelColor(level));
			}
		});
		Graphics2D g = image.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
		int cells = SIZE * BLOCKS / 2 / 1024 + 1;
		for (int cx = -cells; cx <= cells; cx++) {
			for (int cz = -cells; cz <= cells; cz++) {
				RareBiomeMap.Site site = world.site(cx, cz);
				if (site.biome() != null) {
					int px = site.x() / BLOCKS + SIZE / 2;
					int py = site.z() / BLOCKS + SIZE / 2;
					String text = Integer.toString(site.biome().bossLevel());
					int half = g.getFontMetrics().stringWidth(text) / 2;
					g.setColor(Color.WHITE);
					if (px > 0 && px < SIZE) {
						g.drawString(text, px - half, py + 5);
						g.setColor(Color.BLACK);
						g.fillOval(px + SIZE + 20 - 10, py - 10, 20, 20);
						g.setColor(Color.WHITE);
						g.drawString(text, px + SIZE + 20 - half, py + 5);
					}
				}
			}
		}
		g.setStroke(new BasicStroke(3));
		for (int left : new int[] {0, SIZE + 20}) {
			g.setColor(Color.BLACK);
			g.drawLine(left + SIZE / 2 - 12, SIZE / 2, left + SIZE / 2 + 12, SIZE / 2);
			g.drawLine(left + SIZE / 2, SIZE / 2 - 12, left + SIZE / 2, SIZE / 2 + 12);
		}
		g.setColor(Color.BLACK);
		g.fillRect(SIZE, 0, 20, SIZE);
		g.fillRect(SIZE * 2 + 20, 0, LEGEND, SIZE);
		int y = 30;
		g.setColor(Color.WHITE);
		g.drawString("Seed " + seed + ", " + SIZE * BLOCKS + " x " + SIZE * BLOCKS + " blocks", SIZE * 2 + 35, y);
		g.drawString("Cross: origin. Numbers: boss level", SIZE * 2 + 35, y += 22);
		for (var entry : COLORS.entrySet()) {
			if (!entry.getKey().startsWith("minecraft:")) {
				g.setColor(new Color(Integer.parseInt(entry.getValue(), 16)));
				g.fillRect(SIZE * 2 + 35, y += 26, 18, 18);
				g.setColor(Color.WHITE);
				g.drawString(entry.getKey(), SIZE * 2 + 62, y + 14);
			}
		}
		y += 20;
		for (int level = 1; level <= 50; level += level == 1 ? 9 : 10) {
			g.setColor(new Color(levelColor(level)));
			g.fillRect(SIZE * 2 + 35, y += 26, 18, 18);
			g.setColor(Color.WHITE);
			g.drawString("level " + level, SIZE * 2 + 62, y + 14);
		}
		g.dispose();
		ImageIO.write(image, "png", folder.resolve("map_" + seed + ".png").toFile());
	}
}
