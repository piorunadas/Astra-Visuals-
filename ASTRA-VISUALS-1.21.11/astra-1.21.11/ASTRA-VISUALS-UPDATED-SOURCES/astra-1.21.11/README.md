# ASTRA VISUALS — Minecraft 1.21.11

Client-side Fabric visual mod. Target runtime: Java 21, Minecraft 1.21.11, Fabric Loader 0.18.6, Fabric API 0.141.7+1.21.11.

## Current features in this source
- `J` opens the ClickGUI.
- HUD modules: CPS, FPS, Ping, Armor HUD, Effect Timer, Facing, XYZ, Nether Coords, Biome.
- HUD editor with drag positioning.
- Target HUD marker with target name and health bar, plus selectable marker styles.
- Kill-effect particle presets and HUD callouts.
- Hit particles when the currently focused living target's health decreases; four selectable particle styles.
- Theme colors, opacity, local config persistence, profile export/import.

## Important implementation limits
This is an early client-side visual prototype, not a feature-complete recreation of Soup Visuals. The current target marker is HUD-anchored near the crosshair; it is not a true 3D outline around the entity model. Kill effects currently use Minecraft particles and simple 2D HUD animations; they do not yet render the victim's actual player skin as a 3D animated model. Hit particles are client-side and depend on observing a health decrease while the entity remains targeted.

## Build
Open the repository in GitHub and push to `main`/`master`, or run the existing GitHub Actions workflow manually. It uses Gradle 9.2.1 and Java 21. The workflow uploads `ASTRA-VISUALS-MC-1.21.11` as an artifact.

To install, place the built JAR in `.minecraft/mods` and launch Fabric for Minecraft 1.21.11.


## ASTRA VISUALS 0.2 update

- Redesigned ClickGUI with a left navigation rail, section descriptions, animated opening, and theme-aware buttons, highlights, toggles, and HUD editor accents.
- Eight accent presets: Purple, Cyan, Pink, Mint, Amber, Coral, Ice, and Blue.
- Added HUD widgets: Speed, Light Level, Dimension, World Day, Item Counter (Totems and Ender Pearls), and Server.
- Existing HUD widgets remain individually toggleable and draggable in the HUD editor.
- Target display and hit/kill visual settings remain configurable.

The kill-effect presets are still stylized client-side particles/UI effects; Dino Chomp and Wing Launch are not full animated player-skin model rigs. The target outline is a rotating entity bounding-box outline, not a per-pixel skin shader.


## Target Visuals & Fonts update

- Eight target frame presets: Classic, Double, Corner, Orbit, Pulse, Glow, Health and Minimal. World-space frames follow the target's actual bounding box; Orbit and Pulse animate around those bounds.
- Target HUD card shows the real cached player skin head, name, live health, distance, health bar and four armor slots with durability bars.
- Ten bundled typefaces selectable in the FONTS page: Lato, Comfortaa, DejaVu Sans, DejaVu Mono, Andika, Clear Sans, Arimo, Cousine, Tinos and Gentium.
- Font files are bundled locally; no in-game download is required.

## Custom Style tab (latest update)
- Eight custom enchanted-item glint palettes: Aqua Light, Gold, Purple, Rainbow, Blue, Black, Emerald and Ruby.
- Custom glint toggle and animated sheen overlay for enchanted item icons in ASTRA Armor HUD and Target HUD.
- Target hitbox color presets: Aqua, Purple, Gold, Blue, Pink, Green, Red, White and animated Rainbow.
- The 10 bundled fonts are now selectable in the same Style tab as glint and hitbox colors.

Note: the custom glint currently affects ASTRA's HUD item icons only; it does not replace Minecraft's global in-world item glint shader.
