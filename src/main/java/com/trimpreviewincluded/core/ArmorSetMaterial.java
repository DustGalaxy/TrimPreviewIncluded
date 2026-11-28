package com.trimpreviewincluded.core;

/**
 * Supported base armor materials for full-set preview mode.
 */
public enum ArmorSetMaterial {
	NETHERITE("netherite", "minecraft:netherite_helmet", "minecraft:netherite_chestplate", "minecraft:netherite_leggings", "minecraft:netherite_boots"),
	DIAMOND("diamond", "minecraft:diamond_helmet", "minecraft:diamond_chestplate", "minecraft:diamond_leggings", "minecraft:diamond_boots"),
	IRON("iron", "minecraft:iron_helmet", "minecraft:iron_chestplate", "minecraft:iron_leggings", "minecraft:iron_boots"),
	GOLD("gold", "minecraft:golden_helmet", "minecraft:golden_chestplate", "minecraft:golden_leggings", "minecraft:golden_boots"),
	COPPER("copper", "minecraft:copper_helmet", "minecraft:copper_chestplate", "minecraft:copper_leggings", "minecraft:copper_boots"),
	CHAINMAIL("chainmail", "minecraft:chainmail_helmet", "minecraft:chainmail_chestplate", "minecraft:chainmail_leggings", "minecraft:chainmail_boots"),
	LEATHER("leather", "minecraft:leather_helmet", "minecraft:leather_chestplate", "minecraft:leather_leggings", "minecraft:leather_boots"),
	TURTLE("turtle", "minecraft:turtle_helmet", null, null, null);

	private final String id;
	private final String helmetItemId;
	private final String chestplateItemId;
	private final String leggingsItemId;
	private final String bootsItemId;

	ArmorSetMaterial(
		String id,
		String helmetItemId,
		String chestplateItemId,
		String leggingsItemId,
		String bootsItemId
	) {
		this.id = id;
		this.helmetItemId = helmetItemId;
		this.chestplateItemId = chestplateItemId;
		this.leggingsItemId = leggingsItemId;
		this.bootsItemId = bootsItemId;
	}

	public String id() {
		return this.id;
	}

	public String translationKey() {
		return "trim_preview_included.armor_material." + this.id;
	}

	public String helmetItemId() {
		return this.helmetItemId;
	}

	public String chestplateItemId() {
		return this.chestplateItemId;
	}

	public String leggingsItemId() {
		return this.leggingsItemId;
	}

	public String bootsItemId() {
		return this.bootsItemId;
	}

	/**
	 * Representative item id for icon rendering on compact material selectors.
	 */
	public String iconItemId() {
		return this.chestplateItemId != null ? this.chestplateItemId : this.helmetItemId;
	}

	public ArmorSetMaterial next() {
		ArmorSetMaterial[] values = values();
		return values[(this.ordinal() + 1) % values.length];
	}

	public ArmorSetMaterial previous() {
		ArmorSetMaterial[] values = values();
		return values[(this.ordinal() - 1 + values.length) % values.length];
	}
}
