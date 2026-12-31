# ASTRA VISUALS — Realism Update

## Target Visuals
- Replaced the sparse particle-only target sparkles with eight animated 3D starbursts attached to the target's live world-space bounds.
- Starbursts orbit at different heights and radii, pulse subtly, and support Ice, Gold, Purple and animated Rainbow palettes.
- Target stars remain independently visible when the target outline is hidden.

## Sky
- Added five original 2048×1024 panoramic sky textures: Aurora, Nebula, Galaxy, Sunset and Midnight.
- Added a camera-centred textured sky sphere. Depth testing keeps terrain and structures in front of the sky.
- STYLE now selects actual texture panoramas rather than decorative sky particles.

## Notes
- All visual effects are client-side. Other players do not see them.
- The sky renderer uses Fabric's AFTER_ENTITIES world-render event and a textured sphere. Compatibility and final appearance must still be tested in-game with the target Minecraft/Fabric version.
