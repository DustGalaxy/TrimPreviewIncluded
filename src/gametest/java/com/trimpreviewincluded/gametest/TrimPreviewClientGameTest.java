package com.trimpreviewincluded.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.trimpreviewincluded.core.PanelLayoutCalculator;
import com.trimpreviewincluded.core.PanelLayoutCalculator.Layout;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Automated in-game Fabric Client GameTest that verifies the SmithingScreen UI,
 * worn armor preview, 3D orbit/zoom, pattern dropdown, saved armor favorites,
 * and inventory slot transfer while capturing screenshots.
 */
@SuppressWarnings("UnstableApiUsage")
public final class TrimPreviewClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();

			BlockPos tablePos = singleplayer.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
				player.level().setBlockAndUpdate(pos, Blocks.SMITHING_TABLE.defaultBlockState());

				player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
				player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
				player.getInventory().add(new ItemStack(Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE));
				player.getInventory().add(new ItemStack(Items.GOLD_INGOT, 16));
				player.getInventory().add(new ItemStack(Items.NETHERITE_LEGGINGS));
				return pos;
			});

			// Wait 2 ticks so equipment packets sync to the client player before opening SmithingScreen.
			context.waitTicks(2);

			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.openMenu(new SimpleMenuProvider(
					(syncId, inv, p) -> new SmithingMenu(syncId, inv, ContainerLevelAccess.create(player.level(), tablePos)),
					Component.translatable("container.upgrade")
				));
			});

			context.waitForScreen(SmithingScreen.class);
			context.waitTicks(4);

			Layout layout = context.computeOnClient(mc -> {
				SmithingScreen screen = (SmithingScreen) mc.gui.screen();
				return PanelLayoutCalculator.calculate(screen.width, screen.height, 176, 166, true);
			});
			int guiScale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());

			context.takeScreenshot("01-smithing-worn-armor");

			TestInput input = context.getInput();

			// 1. Toggle Player model button (2nd button on vertical toolbar) & rotate/zoom 3D preview
			clickGui(input, guiScale, layout.toolbarX() + 11, layout.toolbarY() + 4 + 16 + 7);
			context.waitTicks(2);
			input.setCursorPos((layout.smithingLeftPos() + 141) * guiScale, (layout.smithingTopPos() + 50) * guiScale);
			input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			input.moveCursor(20.0 * guiScale, -8.0 * guiScale);
			input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			input.scroll(0.0, 2.0);
			context.waitTicks(2);
			context.takeScreenshot("02-smithing-player-rotated");

			// 2. Enable "Only in inventory" filter so Silence Armor Trim is row 0, then open Pattern Dropdown
			int invFilterX = layout.panelX() + layout.panelWidth() - 20 - 15 + 7;
			int invFilterY = layout.panelY() + 4 + 7;
			clickGui(input, guiScale, invFilterX, invFilterY);
			context.waitTicks(1);
			clickGui(input, guiScale, layout.panelX() + 60, layout.panelY() + 63);
			context.waitTicks(2);
			context.takeScreenshot("03-smithing-pattern-dropdown");

			// 3. Select Silence pattern (row 0 in dropdown), then select Gold material (col 4, row 0)
			clickGui(input, guiScale, layout.panelX() + 60, layout.panelY() + 82);
			context.waitTicks(2);
			clickGui(input, guiScale, layout.panelX() + 6 + 3 + 4 * 17 + 8, layout.panelY() + 74 + 3 + 8);
			context.waitTicks(2);

			// 4. Save armor preset to favorites ([+] button) and open Saved Armor dropdown
			int saveBtnX = layout.panelX() + layout.panelWidth() - 6 - 9;
			int saveBtnY = layout.panelY() + layout.panelHeight() - 46 + 9;
			clickGui(input, guiScale, saveBtnX, saveBtnY);
			context.waitTicks(2);
			clickGui(input, guiScale, layout.panelX() + 45, saveBtnY);
			context.waitTicks(2);
			// Move cursor to neutral space so no stray tooltip covers the dropdown
			input.setCursorPos(20.0 * guiScale, 20.0 * guiScale);
			context.waitTicks(2);
			context.takeScreenshot("04-smithing-saved-favorites");

			// Close Saved dropdown with Escape
			input.pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(2);

			// 5. Click "Put in Slots" and verify template & gold ingot moved into slots 0 and 2
			int putX = layout.panelX() + 45;
			int putY = layout.panelY() + layout.panelHeight() - 24 + 8;
			clickGui(input, guiScale, putX, putY);
			context.waitTicks(4);

			boolean slotsPopulated = context.computeOnClient(mc -> {
				SmithingScreen screen = (SmithingScreen) mc.gui.screen();
				return !screen.getMenu().getSlot(0).getItem().isEmpty()
					&& !screen.getMenu().getSlot(2).getItem().isEmpty();
			});
			if (!slotsPopulated) {
				throw new AssertionError("Expected 'Put in Slots' to move template and material into smithing slots 0 and 2");
			}
			context.takeScreenshot("05-smithing-put-in-slots");

			// Close SmithingScreen cleanly
			input.pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(2);
		}
	}

	private static void clickGui(TestInput input, int guiScale, double guiX, double guiY) {
		input.setCursorPos(guiX * guiScale, guiY * guiScale);
		input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
	}
}
