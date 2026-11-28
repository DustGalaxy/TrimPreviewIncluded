package com.trimpreviewincluded.client;

import com.trimpreviewincluded.core.ArmorSetMaterial;
import com.trimpreviewincluded.core.TrimCatalogLogic;
import com.trimpreviewincluded.core.TrimMaterialEntry;
import com.trimpreviewincluded.core.TrimPatternEntry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import org.jspecify.annotations.Nullable;

/**
 * Loads all {@link TrimPattern} and {@link TrimMaterial} entries dynamically from the active
 * client {@link RegistryAccess}, resolves their template/material items, and creates trimmed
 * preview {@link ItemStack} instances.
 */
public final class RegistryTrimCatalog {
	private final List<TrimPatternEntry> patterns;
	private final List<TrimMaterialEntry> materials;
	private final Map<String, Holder<TrimPattern>> patternHolders;
	private final Map<String, Holder<TrimMaterial>> materialHolders;
	private final Map<String, Item> templateItemsByPatternId;
	private final Map<String, Item> materialItemsByMaterialId;
	private final Map<String, Component> patternDisplayComponents;
	private final Map<String, Component> materialDisplayComponents;

	private RegistryTrimCatalog(
		List<TrimPatternEntry> patterns,
		List<TrimMaterialEntry> materials,
		Map<String, Holder<TrimPattern>> patternHolders,
		Map<String, Holder<TrimMaterial>> materialHolders,
		Map<String, Item> templateItemsByPatternId,
		Map<String, Item> materialItemsByMaterialId,
		Map<String, Component> patternDisplayComponents,
		Map<String, Component> materialDisplayComponents
	) {
		this.patterns = patterns;
		this.materials = materials;
		this.patternHolders = patternHolders;
		this.materialHolders = materialHolders;
		this.templateItemsByPatternId = templateItemsByPatternId;
		this.materialItemsByMaterialId = materialItemsByMaterialId;
		this.patternDisplayComponents = patternDisplayComponents;
		this.materialDisplayComponents = materialDisplayComponents;
	}

	public static RegistryTrimCatalog build(Minecraft minecraft) {
		Map<String, Holder<TrimPattern>> patternHolders = new HashMap<>();
		Map<String, Holder<TrimMaterial>> materialHolders = new HashMap<>();
		Map<String, Item> templateItemsByPatternId = new HashMap<>();
		Map<String, Item> materialItemsByMaterialId = new HashMap<>();
		Map<String, Component> patternComponents = new HashMap<>();
		Map<String, Component> materialComponents = new HashMap<>();

		if (minecraft.level == null) {
			return new RegistryTrimCatalog(
				List.of(),
				List.of(),
				patternHolders,
				materialHolders,
				templateItemsByPatternId,
				materialItemsByMaterialId,
				patternComponents,
				materialComponents
			);
		}

		RegistryAccess registryAccess = minecraft.level.registryAccess();

		// Resolve template items from unlocked smithing recipes in ClientRecipeBook first.
		Map<String, Item> recipeTemplateByPattern = collectRecipeTemplates(minecraft.player);

		// Resolve material items from DataComponents.PROVIDES_TRIM_MATERIAL on registered items.
		for (Item item : BuiltInRegistries.ITEM) {
			Holder<TrimMaterial> provided = item.components().get(DataComponents.PROVIDES_TRIM_MATERIAL);
			if (provided != null) {
				provided.unwrapKey().ifPresent(key -> materialItemsByMaterialId.putIfAbsent(key.identifier().toString(), item));
			}
		}

		List<TrimPatternEntry> patternEntries = new ArrayList<>();
		Optional<Registry<TrimPattern>> patternRegistry = registryAccess.lookup(Registries.TRIM_PATTERN);
		patternRegistry.ifPresent(reg -> reg.listElements().forEach(holder -> {
			Identifier keyId = holder.key().identifier();
			String idStr = keyId.toString();
			patternHolders.put(idStr, holder);

			Component desc = holder.value().description();
			patternComponents.put(idStr, desc);

			Item templateItem = resolveTemplateItem(idStr, keyId, recipeTemplateByPattern);
			if (templateItem != null) {
				templateItemsByPatternId.put(idStr, templateItem);
			}
			String templateItemId = templateItem != null ? BuiltInRegistries.ITEM.getKey(templateItem).toString() : null;

			patternEntries.add(new TrimPatternEntry(
				idStr,
				keyId.getNamespace(),
				keyId.getPath(),
				desc.getString(),
				templateItemId
			));
		}));

		List<TrimMaterialEntry> rawMaterialEntries = new ArrayList<>();
		Optional<Registry<TrimMaterial>> materialRegistry = registryAccess.lookup(Registries.TRIM_MATERIAL);
		materialRegistry.ifPresent(reg -> reg.listElements().forEach(holder -> {
			Identifier keyId = holder.key().identifier();
			String idStr = keyId.toString();
			materialHolders.put(idStr, holder);

			Component desc = holder.value().description();
			materialComponents.put(idStr, desc);
			TextColor textColor = desc.getStyle().getColor();
			int colorRgb = textColor != null ? (0xFF000000 | textColor.getValue()) : 0xFFCCCCCC;

			Item matItem = materialItemsByMaterialId.get(idStr);
			String matItemId = matItem != null ? BuiltInRegistries.ITEM.getKey(matItem).toString() : null;

			rawMaterialEntries.add(new TrimMaterialEntry(
				idStr,
				keyId.getNamespace(),
				keyId.getPath(),
				desc.getString(),
				colorRgb,
				matItemId
			));
		}));

		return new RegistryTrimCatalog(
			List.copyOf(patternEntries),
			TrimCatalogLogic.sortMaterials(rawMaterialEntries),
			patternHolders,
			materialHolders,
			templateItemsByPatternId,
			materialItemsByMaterialId,
			patternComponents,
			materialComponents
		);
	}

	private static Map<String, Item> collectRecipeTemplates(@Nullable LocalPlayer player) {
		Map<String, Item> map = new HashMap<>();
		if (player == null) {
			return map;
		}
		for (RecipeCollection collection : player.getRecipeBook().getCollections()) {
			for (RecipeDisplayEntry entry : collection.getRecipes()) {
				if (entry.display() instanceof SmithingRecipeDisplay smithing
					&& smithing.result() instanceof SlotDisplay.SmithingTrimDemoSlotDisplay trimDemo) {
					Item template = extractFirstItem(smithing.template());
					if (template != null) {
						trimDemo.pattern().unwrapKey().ifPresent(key -> map.putIfAbsent(key.identifier().toString(), template));
					}
				}
			}
		}
		return map;
	}

	private static @Nullable Item extractFirstItem(SlotDisplay display) {
		if (display instanceof SlotDisplay.ItemSlotDisplay itemSlot) {
			return itemSlot.item().value();
		}
		if (display instanceof SlotDisplay.ItemStackSlotDisplay stackSlot) {
			return stackSlot.stack().item().value();
		}
		if (display instanceof SlotDisplay.Composite composite) {
			for (SlotDisplay child : composite.contents()) {
				Item found = extractFirstItem(child);
				if (found != null) {
					return found;
				}
			}
		}
		if (display instanceof SlotDisplay.TagSlotDisplay tagSlot && tagSlot.tag().size() > 0) {
			return tagSlot.tag().get(0).value();
		}
		return null;
	}

	private static @Nullable Item resolveTemplateItem(String patternId, Identifier keyId, Map<String, Item> recipeMap) {
		Item fromRecipe = recipeMap.get(patternId);
		if (fromRecipe != null) {
			return fromRecipe;
		}
		for (String candidate : TrimCatalogLogic.candidateTemplateItemIds(keyId.getNamespace(), keyId.getPath())) {
			Identifier candidateId = Identifier.tryParse(candidate);
			if (candidateId != null) {
				Optional<Item> item = BuiltInRegistries.ITEM.getOptional(candidateId);
				if (item.isPresent() && item.get() != Items.AIR) {
					return item.get();
				}
			}
		}
		return null;
	}

	public List<TrimPatternEntry> patterns() {
		return this.patterns;
	}

	public List<TrimMaterialEntry> materials() {
		return this.materials;
	}

	public @Nullable Holder<TrimPattern> patternHolder(String patternId) {
		return this.patternHolders.get(patternId);
	}

	public @Nullable Holder<TrimMaterial> materialHolder(String materialId) {
		return this.materialHolders.get(materialId);
	}

	public @Nullable Item templateItem(String patternId) {
		return this.templateItemsByPatternId.get(patternId);
	}

	public @Nullable Item materialItem(String materialId) {
		return this.materialItemsByMaterialId.get(materialId);
	}

	public Component patternComponent(TrimPatternEntry entry) {
		return this.patternDisplayComponents.getOrDefault(entry.id(), Component.literal(entry.displayName()));
	}

	public Component materialComponent(TrimMaterialEntry entry) {
		return this.materialDisplayComponents.getOrDefault(entry.id(), Component.literal(entry.displayName()));
	}

	public ItemStack createTemplateIconStack(TrimPatternEntry entry) {
		Item item = this.templateItemsByPatternId.get(entry.id());
		return item != null ? new ItemStack(item) : new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
	}

	public @Nullable ArmorTrim buildTrim(@Nullable String patternId, @Nullable String materialId) {
		if (patternId == null || materialId == null) {
			return null;
		}
		Holder<TrimPattern> pattern = this.patternHolders.get(patternId);
		Holder<TrimMaterial> material = this.materialHolders.get(materialId);
		if (pattern == null || material == null) {
			return null;
		}
		return new ArmorTrim(material, pattern);
	}

	public static ItemStack createArmorPiece(@Nullable String itemId, @Nullable ArmorTrim overrideTrim) {
		if (itemId == null) {
			return ItemStack.EMPTY;
		}
		Identifier id = Identifier.tryParse(itemId);
		if (id == null) {
			return ItemStack.EMPTY;
		}
		Optional<Item> itemOpt = BuiltInRegistries.ITEM.getOptional(id);
		if (itemOpt.isEmpty() || itemOpt.get() == Items.AIR) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = new ItemStack(itemOpt.get());
		if (overrideTrim != null) {
			stack.set(DataComponents.TRIM, overrideTrim);
		}
		return stack;
	}

	public static ItemStack applyPreviewTrim(ItemStack baseStack, @Nullable ArmorTrim overrideTrim) {
		if (baseStack.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack copy = baseStack.copy();
		if (overrideTrim != null && copy.is(ItemTags.TRIMMABLE_ARMOR)) {
			copy.set(DataComponents.TRIM, overrideTrim);
		}
		return copy;
	}

	public static ItemStack representativeArmorIcon(ArmorSetMaterial material) {
		return createArmorPiece(material.iconItemId(), null);
	}
}
