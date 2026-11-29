# Modrinth Page Data — Trim Preview Included

## 1. Project Settings & Version Metadata

- **Mod Name**: `Trim Preview Included`
- **Environments**: Client: `Required` | Server: `Unsupported`
- **Categories**: `Utility`, `Equipment` *(optional: `Decoration`)*
- **License**: `MIT`
- **External Links**:
  - **Source**: `https://github.com/DustGalaxy/TrimPreviewIncluded`
  - **Issues**: `https://github.com/DustGalaxy/TrimPreviewIncluded/issues`

### Version Upload (`1.0.1`)

- **Primary File**: `build/libs/trim_preview_included-1.0.1.jar` *(never `-sources.jar`)*
- **Channel**: `Release`
- **Version Number**: `1.0.1`
- **Mod Loaders**: `Fabric`
- **Game Versions**: `26.3`
- **Dependencies**:
  - `Fabric API` -> **Required** *(do NOT add `minecraft`, `fabricloader`, or `java`)*

---

## 2. Summary (104 chars)

```text
Preview, search, compare, and apply every Minecraft armor trim in 3D directly inside the Smithing Table.
```

---

## 3. Project Description (Copy-Paste to Modrinth)

````markdown
<p align="center">
  <img src="https://raw.githubusercontent.com/DustGalaxy/TrimPreviewIncluded/main/docs/banner.png" alt="Trim Preview Included" width="760">
</p>

**Trim Preview Included** is a client-side Fabric mod that turns the vanilla Smithing Table into an interactive 3D armor trim studio—letting you browse, search, customize, compare, and apply every armor trim without guessing how it will look.

---

## Features

### Collapsible Trim Browser
- **Docked Side Panel** — Toggle the Trim Browser right beside the Smithing Table (`Open Trim Browser` / `Collapse Trim Browser`).
- **Instant Search & Filters** — Search trim patterns by name, filter with **Only available in inventory** (marked with check badges), or show **Only favorites**.

### Interactive 3D Preview
- **Armor Stand & Player Models** — Switch between the vanilla **Armor Stand** and your **Player** model at any time.
- **Full Camera Control** — Drag to rotate, scroll to zoom, and double-click (or click Reset) to snap back to the default view.
- **Flexible Armor Preview** — Toggle **Preview: Slot Item** vs **Preview: Full Armor Set**, show or hide worn armor, and cycle base armor materials (**Netherite**, **Diamond**, **Iron**, **Gold**, **Copper**, **Chainmail**, **Leather**, **Turtle Shell**).

### Per-Piece Customization, Presets & A/B Comparison
- **All or Per-Piece Editing** — Apply trims to **All** pieces at once or customize **Helmet**, **Chestplate**, **Leggings**, and **Boots** individually (change base armor per slot, hide pieces, or clear trims).
- **Saved Armor Presets** — Save your favorite trimmed armor combinations (`+`) and re-apply them from the **Saved armor** menu in one click.
- **A/B Comparison** — Pin any trim setup with **Pin as A**, tweak another trim, and click **Swap A/B** to compare both designs instantly.

### One-Click Slot Transfer
- **Put in Slots** — Automatically move matching smithing templates and trim materials from your inventory straight into the Smithing Table slots, or return to the real slot preview anytime.

### Customization & Localization
- **7 Built-In UI Themes** — Switch anytime from the panel header between **Dark Slate**, **Obsidian**, **Light Paper**, **Vanilla MC**, **Classic MC**, **Forest Emerald**, and **Amethyst Dusk** (`LMB` opens the theme menu with live color swatches; `RMB` quick-cycles themes).
- **Languages** — Full **English** and **Russian** translations included.

---

## Compatibility & Requirements
- **100% Client-Side** — Works in Singleplayer and on Vanilla / Multiplayer servers without installing anything on the server.
- **Minecraft `26.3`** • **Fabric Loader `0.18.0+`** • **Fabric API** (required).

---

## Credits
- Promotional icon and 3D render textures use the **[Trailers Vision](https://modrinth.com/resourcepack/trailers-vision)** resource pack by **DiamondIsntHere** & **Roxtro**, licensed under **[CC-BY-4.0](https://creativecommons.org/licenses/by/4.0/)**.
````

---

## 4. Latest Release Changelog (`1.0.1`)

```markdown
### What's New
- Added **7 built-in UI themes** (**Dark Slate**, **Obsidian**, **Light Paper**, **Vanilla MC**, **Classic MC**, **Forest Emerald**, and **Amethyst Dusk**) with automatic saving between sessions.
- Added a theme switcher button directly in the Trim Browser header (`LMB` opens the menu with live color preview swatches; `RMB` quick-cycles themes).

### Improvements & Fixes
- Replaced procedural icon blocks with crisp custom pixel-art icons across the preview toolbar, filters, favorites, saved armor controls, and footer action buttons (**Put in Slots**, **Pin as A** / **Swap A/B**).
- Upgraded the search bar with theme-matched hover and focus highlights.
- Fixed an issue where hovering over the Saved Armor bar could hide the footer action buttons.

### Compatibility
- Built for **Fabric** on **Minecraft 26.3** (requires **Fabric API**).
- Full **English** and **Russian** translations included.
```

---

## 5. Gallery Screenshots & Captions (`docs/screenshots/`)

1. **`docs/screenshots/01-smithing-dark-slate-trim.png`** *(Featured)*
   - **Title**: `3D Player Trim Preview in the Smithing Table`
   - **Caption**: `Preview full trimmed armor sets on your rotated & zoomed 3D Player model right inside the Smithing Table (Dark Slate theme).`

2. **`docs/screenshots/02-smithing-pattern-dropdown.png`**
   - **Title**: `Browse & Favorite All Armor Trim Patterns`
   - **Caption**: `Search every armor trim pattern with template icons, favorite your go-to styles, or filter down to trims in your inventory.`

3. **`docs/screenshots/03-smithing-saved-favorites.png`**
   - **Title**: `Saved Armor Presets & Per-Piece Controls`
   - **Caption**: `Customize Helmet, Chestplate, Leggings, and Boots individually and save complete trimmed armor loadouts for one-click reuse.`

4. **`docs/screenshots/04-smithing-put-in-slots.png`**
   - **Title**: `One-Click Put in Slots`
   - **Caption**: `Automatically move your selected smithing template and trim material from your inventory into the Smithing Table slots.`

5. **`docs/screenshots/05-smithing-classic-mc.png`**
   - **Title**: `Classic MC Light Theme`
   - **Caption**: `Match the classic Minecraft container look with the Classic MC light grey-and-amber theme.`

6. **`docs/screenshots/06-smithing-light-paper.png`**
   - **Title**: `Light Paper Theme`
   - **Caption**: `Clean high-contrast Light Paper theme for bright setups alongside dark and emerald presets.`

7. **`docs/screenshots/07-smithing-themes-dropdown.png`**
   - **Title**: `7 Built-In UI Themes`
   - **Caption**: `Switch anytime from the panel header between Dark Slate, Obsidian, Light Paper, Vanilla MC, Classic MC, Forest Emerald, and Amethyst Dusk.`
