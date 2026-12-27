# KubeJS scripts of older versions

The `kubejs` folder of a pack for Minecraft 1.14 to 1.20.1 works in 1.21.1 as it is: copy it into the game folder, install KubeJS for NeoForge 1.21.1 (with
Rhino) and Legacy Connector. No old mod jar is needed. The files are read, never written.

## Which files are treated as old

Every script is judged by its text when KubeJS loads it (comments do not count):

| A script with | is | and runs |
|---|---|---|
| names or forms only older versions had: `onEvent(...)`, `JEIEvents`, `ItemEvents.tooltip`, a `#forge:` tag, NBT text in `Item.of`, `net.minecraftforge` classes, `{item: ...}` as a recipe result | old | with the old names and calls |
| names only KubeJS for 1.21.1 has: `RecipeViewerEvents`, `ItemEvents.modifyTooltips`, `ServerEvents.generateData`, `net.neoforged` classes, items with `[components]` | new | exactly as without Legacy Connector |
| neither | neutral | with the old ones when the folder has an old file, else as a new one |
| both | unclear | as a new one; one log line names the file |

So a pack written for 1.21.1 is not touched at all, and one new script added to an old folder changes nothing for the old ones. The log says once per
script type how many files of each kind there were.

To decide by hand, put `// legacyconnector: old` or `// legacyconnector: new` on the first line of a file, or set `compat.kubejs.oldScripts` in
`config/legacyconnector.properties` to `all` (every file is old) or `none` (off).

In an old script a call or value that is valid in 1.21.1 means what it means there. Only what is recognisably old is read the old way: an id or tag that
exists in the game is never renamed.

## What old scripts get

- Old and new scripts share `global`, and old scripts see each other's top-level names, as they did. `global` can be written from every script type.
- Events: `onEvent('recipes', ...)` and the other dotted names of 1.18.2 and before; the event groups of 1.19.2 and 1.20.1 that are gone or renamed.
- `JEIEvents` and `REIEvents` hide, add, group and describe items in whichever recipe viewer is installed.
- Items, ingredients and fluids in the old spelling: `Item.of('a:b', '{Damage:5}')`, `'#forge:ingots/iron'`, `{fluid: 'a:b', amount: 100}`, `.withNBT`,
  `.weakNBT()`, `.nbt`. NBT is brought to 1.21.1's components by Minecraft's own converter.
- Recipes: `event.custom({...})` in the JSON of the old version, `event.recipes.<mod>.<type>(...)` through the mod's KubeJS add-on when one is installed,
  otherwise as the plain JSON recipe of that type.
- Item, block, fluid, tool tier and armor tier builders, tooltips, loot table events, world generation events, `highPriorityData` and `lowPriorityData`.
- `kubejs/data`: files in the folders of older versions (`recipes`, `loot_tables`, `tags/items`, ...) are read in their 1.21.1 form. A file under today's name wins.
- The folders of 1.14 and 1.15: `kubejs/startup` and `kubejs/data/<name>/kubejs` (with a `scripts.json`, only the files it lists).
- `Java.loadClass` finds a renamed class under its new name.

## When something cannot be carried over

The line is named once, with file and line number, in KubeJS's log (`logs/kubejs/*.log`) and under `old_script` in `legacyconnector-report.txt`; the rest of the script and the
other scripts run. An error in a handler is also said once, not at every event. These have no counterpart in 1.21.1:

- ingredients that ask a script function (`Ingredient.custom`), recipe stages, painting on the screen, custom recipe schemas in startup scripts;
- biome filters by pattern, removing spawns by category, `removeOres` for ores other than vanilla's and `removeAllFeatures` (use `removeFeatureById`);
- `.count(n)` and `.nbt({...})` as calls on an item, which only 1.14 had (write `Item.of(id, n)` and `.withNBT({...})`);
- calls into another mod's Java classes that the mod itself changed.

With both an old KubeJS jar and KubeJS for 1.21.1 in the mods folder, the native one is used and the old jar is left out (the report says so); the same holds
for Rhino. A pack that has only the old KubeJS jar keeps running its scripts in that KubeJS, see `compat.kubejs.legacyScriptTags` in [Configuration](Configuration.md).

## For developers

`compat/kubejs/old`: `ScriptAge` (the table above), `OldScripts` (hooks), `OldScope` (the scope of the old scripts, one per script type), `OldHost` and
`resources/legacyconnector/kubejs/old-scripts.js` (the old names made of the new ones), `OldValues` (items, tags, NBT), `OldFiles` (`kubejs/data`), `OldData` (loot tables,
startup data), `RecipeForms` with `compat/kubejs/recipe-types.json`. `tools/compat/kubejs_corpus.py` counts what the scripts of public packs call. Client scenarios:
`kubejs-native-*`, their script folders in `tools/dev/verify/scenarios/kubejs`.
