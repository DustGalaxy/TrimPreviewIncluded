# Changelog

## 1.0.1 — 2026-11-28

- **Unified 7-Theme INCLUDED UI**: Migrated the docked Smithing Table toolbar and Trim Browser panel from legacy vanilla widgets to the unified `SlateTheme` + `UiTheme` system (`Dark Slate` default, `Obsidian`, `Light Paper`, `Vanilla MC`, `Classic MC`, `Forest Emerald`, `Amethyst Dusk`) persisted in `config/trim_preview_included.json`.
- **Header Theme Switcher & Swatches**: Added a theme picker button in the panel header (`LMB` opens theme menu with live color swatches; `RMB` quick-cycles themes) and a themed search bar with focus/hover borders.
- **Custom `10×10` Pixel-Art Icon Atlas (`ui_icons.png`)**: Replaced procedural fill-rect icons with crisp 1:1 tinted pixel-art icons across toolbar buttons, filters, favorites, saved armor trash/plus actions, and footer buttons (`Put in Slots`, `Pin as A` / `Swap A/B`).
- **Footer Hover Fix & GameTest Coverage**: Fixed a duplicate `savedBar` check in `renderFooter` that hid footer buttons when hovering the Saved Armor bar, and extended `TrimPreviewClientGameTest` + `UiThemeTest` for theme switching.

## 1.0.0 — 2026-11-28

Initial public release of **Trim Preview Included** (`trim_preview_included`) for Minecraft `26.3` (Fabric).

### Highlights
- **Collapsible Trim Browser**: Toggleable side panel inside the Smithing Table with live search, pattern dropdown, `Only available in inventory` filter, and `Only favorites` filter.
- **Interactive 3D Preview**: Switch between `Armor Stand` and `Player` models, drag to rotate, scroll to zoom, toggle `Slot Item` vs `Full Armor Set`, toggle worn armor visibility, and cycle base armor materials (`Netherite`, `Diamond`, `Iron`, `Gold`, `Copper`, `Chainmail`, `Leather`, `Turtle Shell`).
- **Per-Piece & A/B Comparison**: Edit `All` or individual pieces (`Helmet`, `Chestplate`, `Leggings`, `Boots`), save favorite armor presets, and compare trims side-by-side (`Pin as A` / `Swap A/B`).
- **One-Click Slot Transfer**: Automatically move matching templates and materials from inventory into Smithing Table slots (`Put in Slots`) or return to real slot preview.
- **Branding & Localization**: Custom `512×512` 3D icon, transparent 3D title banner, and full English (`en_us`) & Russian (`ru_ru`) translations persisted in `config/trim_preview_included.json`.
