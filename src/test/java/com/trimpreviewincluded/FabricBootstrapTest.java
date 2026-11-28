package com.trimpreviewincluded;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.mojang.blaze3d.platform.InputConstants;
import com.trimpreviewincluded.core.ArmorSetMaterial;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class FabricBootstrapTest {
	@BeforeAll
	static void bootstrapMinecraftRegistries() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void allArmorSetMaterialItemIdsResolveToRegisteredItems() {
		for (ArmorSetMaterial material : ArmorSetMaterial.values()) {
			assertRegisteredItem(material.helmetItemId());
			if (material != ArmorSetMaterial.TURTLE) {
				assertRegisteredItem(material.chestplateItemId());
				assertRegisteredItem(material.leggingsItemId());
				assertRegisteredItem(material.bootsItemId());
			}
			assertEquals(material, material.next().previous());
			assertEquals(material, material.previous().next());
		}
	}

	@Test
	void trimDataComponentsAndRegistryKeysExist() {
		assertNotNull(DataComponents.TRIM);
		assertNotNull(DataComponents.PROVIDES_TRIM_MATERIAL);
		assertNotNull(Registries.TRIM_PATTERN);
		assertNotNull(Registries.TRIM_MATERIAL);
	}

	@Test
	void mouseButtonConstantsMatchMinecraft26_3OneBasedMapping() {
		assertEquals(1, InputConstants.MOUSE_BUTTON_LEFT);
		assertEquals(2, InputConstants.MOUSE_BUTTON_MIDDLE);
		assertEquals(3, InputConstants.MOUSE_BUTTON_RIGHT);
	}

	private static void assertRegisteredItem(String itemId) {
		assertNotNull(itemId);
		Identifier id = Identifier.tryParse(itemId);
		assertNotNull(id, "Invalid identifier: " + itemId);
		Item item = BuiltInRegistries.ITEM.getValue(id);
		assertNotEquals(Items.AIR, item, "Unregistered armor item: " + itemId);
	}
}
