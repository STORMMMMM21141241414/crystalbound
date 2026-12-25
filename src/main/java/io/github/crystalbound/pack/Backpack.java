package io.github.crystalbound.pack;

/** The five backpacks from small to big. Names, looks and recipes come from tools/packs.py. */
public enum Backpack {
	SATCHEL(1), WANDERERS_PACK(2), EXPLORERS_PACK(3), EXPEDITION_PACK(4), BEHEMOTH_PACK(6);

	private final int rows;

	Backpack(int rows) {
		this.rows = rows;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public int rows() {
		return rows;
	}

	public int slots() {
		return rows * 9;
	}
}
