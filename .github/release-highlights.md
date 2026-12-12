<!-- The biggest changes since the last stable release, as bullets. Both the nightly and the Release workflow print this file at the top of the release notes, -->
<!-- in a section "Biggest changes", above the full commit list. Add a bullet when something big lands; empty the list (keep these comments) after a stable release. -->
- **Legacy shader programs (1.7.10, 1.12.2):** mods' own shaders (Botania, The Betweenlands, HBM's NTM, Fisk's Superheroes, Thaumcraft and others) are translated to the modern renderer instead of being ignored. New and not yet confirmed in a game client; `render.legacyShaders=false` turns it off.
- **Coremods that swap the player class:** a coremod that makes the game build its own player class (Galacticraft) now has that class's behaviour run on the modern player, on 1.7.10 and 1.12.2. Galacticraft's coremod hooks are also found now; before, none were.
- **Chisel connected textures (1.12.2):** the CTM mod's `ctm` texture type is converted for Continuity.
- **OreSpawn (1.7.10):** the Villages dimension builds villages again, Mining dimension terrain matches 1.7.10, Utopia no longer gets overworld monsters.
- **1.20.1:** many more mods start (Botania, Prehistoric Fauna, Alex's Caves, Roundabout, Wither Storm, Mana and Artifice, Vanimals) after fixes to mixin and data translation.
