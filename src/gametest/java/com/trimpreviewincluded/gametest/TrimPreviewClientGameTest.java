package com.trimpreviewincluded.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.trimpreviewincluded.TrimPreviewClientMod;
import com.trimpreviewincluded.config.UiTheme;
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
 * inventory slot transfer, and unified 7-theme switching while capturing HD 1280x720 screenshots.
 */
@SuppressWarnings("UnstableApiUsage")
public final class TrimPreviewClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();

			// Resize test window to 1280x720 @ GUI scale 3 (426x240 logical) for crisp HD UI capture
			context.runOnClient(mc -> {
				mc.getWindow().setWindowed(1280, 720);
				mc.options.guiScale().set(3);
				mc.resizeGui();
				TrimPreviewClientMod.applyAndSaveTheme(UiTheme.DARK_SLATE);
			});
			context.waitTicks(4);

			BlockPos tablePos = singleplayer.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
				player.level().setBlockAndUpdate(pos, Blocks.SMITHING_TABLE.defaultBlockState());

				player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
				player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
				player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
				player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
				player.getInventory().add(new ItemStack(Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE));
				player.getInventory().add(new ItemStack(Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE));
				player.getInventory().add(new ItemStack(Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE));
				player.getInventory().add(new ItemStack(Items.GOLD_INGOT, 16));
				player.getInventory().add(new ItemStack(Items.DIAMOND, 16));
				player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 16));
				player.getInventory().add(new ItemStack(Items.EMERALD, 16));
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
			TestInput input = context.getInput();

			// 1. Open unfiltered Pattern dropdown so 8 distinct trim patterns with icons are visible
			clickGui(input, guiScale, layout.panelX() + 60, layout.panelY() + 63);
			captureClean(context, input, guiScale, "02-smithing-pattern-dropdown");

			// Close Pattern dropdown, enable "Only in inventory" filter, then select Silence + Gold
			input.pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(1);
			int invFilterX = layout.panelX() + layout.panelWidth() - 20 - 15 + 7;
			int invFilterY = layout.panelY() + 4 + 7;
			clickGui(input, guiScale, invFilterX, invFilterY);
			context.waitTicks(1);
			clickGui(input, guiScale, layout.panelX() + 60, layout.panelY() + 63);
			context.waitTicks(2);
			clickGui(input, guiScale, layout.panelX() + 60, layout.panelY() + 82);
			context.waitTicks(2);
			clickGui(input, guiScale, layout.panelX() + 6 + 3 + 4 * 17 + 8, layout.panelY() + 74 + 3 + 8);
			context.waitTicks(2);

			// 2. Toggle Player model button (2nd button on vertical toolbar) & rotate/zoom 3D preview
			clickGui(input, guiScale, layout.toolbarX() + 11, layout.toolbarY() + 4 + 16 + 7);
			context.waitTicks(2);
			input.setCursorPos((layout.smithingLeftPos() + 141) * guiScale, (layout.smithingTopPos() + 50) * guiScale);
			input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
			input.moveCursor(20.0 * guiScale, -8.0 * guiScale);
			input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
			input.scroll(0.0, 2.0);
			captureClean(context, input, guiScale, "01-smithing-dark-slate-trim");

			// 3. Save armor preset to favorites ([+] button) and open Saved Armor dropdown
			int saveBtnX = layout.panelX() + layout.panelWidth() - 6 - 9;
			int saveBtnY = layout.panelY() + layout.panelHeight() - 46 + 9;
			clickGui(input, guiScale, saveBtnX, saveBtnY);
			context.waitTicks(2);
			clickGui(input, guiScale, layout.panelX() + 45, saveBtnY);
			captureClean(context, input, guiScale, "03-smithing-saved-favorites");

			// Close Saved dropdown with Escape
			input.pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(2);

			// 4. Place Netherite Chestplate in slot 1, click "Put in Slots", verify template & material populate
			singleplayer.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				if (player.containerMenu instanceof SmithingMenu menu) {
					menu.getSlot(1).set(new ItemStack(Items.NETHERITE_CHESTPLATE));
					menu.broadcastChanges();
				}
			});
			context.waitTicks(2);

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
			captureClean(context, input, guiScale, "04-smithing-put-in-slots");

			// Theme dropdown geometry
			int themeBtnX = layout.panelX() + layout.panelWidth() - 20 - 15 - 15 - 15 + 7;
			int themeBtnY = layout.panelY() + 4 + 7;
			int popupW = Math.min(Math.max(92, layout.panelWidth() - 12), 130);
			int popupX = layout.panelX() + layout.panelWidth() - 6 - popupW;
			int popupY = layout.panelY() + 20;

			// 5. Select CLASSIC_MC (row 4)
			clickGui(input, guiScale, themeBtnX, themeBtnY);
			context.waitTicks(2);
			clickGui(input, guiScale, popupX + popupW / 2.0, popupY + 2 + 4 * 16 + 8);
			captureClean(context, input, guiScale, "05-smithing-classic-mc");

			// 6. Select LIGHT_PAPER (row 2)
			clickGui(input, guiScale, themeBtnX, themeBtnY);
			context.waitTicks(2);
			clickGui(input, guiScale, popupX + popupW / 2.0, popupY + 2 + 2 * 16 + 8);
			captureClean(context, input, guiScale, "06-smithing-light-paper");

			// 7. Switch back to DARK_SLATE (row 0), then reopen Theme dropdown to showcase all 7 swatches
			clickGui(input, guiScale, themeBtnX, themeBtnY);
			context.waitTicks(2);
			clickGui(input, guiScale, popupX + popupW / 2.0, popupY + 2 + 8);
			context.waitTicks(2);
			clickGui(input, guiScale, themeBtnX, themeBtnY);
			captureClean(context, input, guiScale, "07-smithing-themes-dropdown");

			// Restore default DARK_SLATE and close dropdown + SmithingScreen cleanly
			context.runOnClient(mc -> TrimPreviewClientMod.applyAndSaveTheme(UiTheme.DARK_SLATE));
			input.pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(2);
			input.pressKey(InputConstants.KEY_ESCAPE);
			context.waitTicks(2);
		}
	}

	private static void captureClean(ClientGameTestContext context, TestInput input, int guiScale, String name) {
		neutralCursor(input, guiScale);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.waitTicks(2);
		context.runOnClient(mc -> mc.gui.toastManager().clear());
		context.takeScreenshot(name);
	}

	private static void neutralCursor(TestInput input, int guiScale) {
		input.setCursorPos(10.0 * guiScale, 10.0 * guiScale);
	}

	private static void clickGui(TestInput input, int guiScale, double guiX, double guiY) {
		input.setCursorPos(guiX * guiScale, guiY * guiScale);
		input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
	}
}
