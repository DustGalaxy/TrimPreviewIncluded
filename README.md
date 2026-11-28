<p align="center">
  <img src="docs/banner.png" alt="Trim Preview Included" width="760">
</p>

# Trim Preview Included

Client-side Minecraft Fabric mod (`26.3`) that adds an interactive 3D armor trim preview and full trim browser directly inside the vanilla Smithing Table screen.

## Features

- **Collapsible Trim Browser Side Panel** — Toggleable docked panel inside the Smithing Table (`Open Trim Browser` / `Collapse Trim Browser`) with live search, pattern selector, `Only available in inventory` filter, and `Only favorites` filter.
- **Interactive 3D Model Preview** — Switch between `Armor Stand` and `Player` models, drag to rotate, scroll to zoom, double-click or click reset camera, toggle `Slot Item` vs `Full Armor Set` preview, toggle worn armor visibility, and cycle base armor materials (`Netherite`, `Diamond`, `Iron`, `Gold`, `Copper`, `Chainmail`, `Leather`, `Turtle Shell`).
- **Per-Piece Customization & Presets** — Edit `All` pieces together or individually (`Helmet`, `Chestplate`, `Leggings`, `Boots` with hide/clear actions), save favorite armor sets/pieces, and compare trims side-by-side with `Pin as A` / `Swap A/B`.
- **One-Click Slot Transfer** — Move matching smithing templates and trim materials directly from your inventory into the Smithing Table slots (`Put in Slots`), or return to the real slot preview anytime.
- **Localization** — Full English (`en_us`) and Russian (`ru_ru`) translations.

## Requirements

- Minecraft `26.3`
- Fabric Loader `>= 0.18.0`
- Fabric API
- Java `>= 25`

## Build & Test

```powershell
.\gradlew.bat test build
```

Built JARs are written to `build/libs/trim_preview_included-1.0.0.jar`.

## Credits

- Promotional icon and 3D render textures use the **[Trailers Vision](https://modrinth.com/resourcepack/trailers-vision)** resource pack by **DiamondIsntHere** & **Roxtro**, licensed under [CC-BY-4.0](https://creativecommons.org/licenses/by/4.0/).

## License

[MIT](LICENSE)
