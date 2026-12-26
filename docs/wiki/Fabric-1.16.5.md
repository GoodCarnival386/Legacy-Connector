# Fabric mods of Minecraft 1.16.5: design and state

[Home](Home.md) | [Fabric 1.20.1](Fabric-1.20.1.md) | [Fabric 1.19.2](Fabric-1.19.2-Estimate.md) | [Fabric 1.18.2](Fabric-1.18.2.md) | [Forge 1.16.5](Legacy-1.16.5.md)

State (2026-12-25): **experimental, on by default (`versions.fabric1165=false` turns it off).** A first set of six mods is run by GitHub on a headless server
and client (`fabric1165-a`); nobody has played with them. On by default, the lane only moves jars that admit 1.16 and not 1.21.1, leaves Forge, NeoForge and
Connector's own jars alone, and without Sinytra Connector or Forgified Fabric API says in one line what to install. A 1.16 jar with an open range
(`>=1.16.2`) stays Connector's: move it into `mods/fabric-1.16.5/` yourself. A config file that already says `versions.fabric1165 = false` (written by a nightly of 2026-12-25 before the default
changed) stays off: set it to `true` or delete the line. The way of a jar, the names and the install are those of
[Fabric 1.20.1](Fabric-1.20.1.md); this page has only what differs.

## What it is worth

Modrinth lists 3,245 Fabric mods with a 1.16.5 file. Of the 2,000 most downloaded, 168 content mods and libraries exist only for Fabric and have no build for 1.21.1:
98 have a 1.20.1 build, 26 a 1.19.2 and 27 a 1.18.2 build, which are the better source. **17 need 1.16.5 itself**; their 1.16.5 files have about 85,700
downloads together, the largest (Erroring Entity Remover) 18,804. This is the smallest of the four lanes.

## Which jars

- `fabric.mod.json`, `depends.minecraft`: a range that admits 1.16.5, 1.16.4, 1.16.3 or 1.16.2 and not 1.21.1. An open range (`>=1.16.2`) is left to Sinytra
  Connector unless the player puts the jar into `mods/fabric-1.16.5/`; so is a jar that names no Minecraft version, which was common then.
- 1.16 and 1.16.1 are not taken by themselves (their biomes and dimensions differ).

## Names and stages

- Intermediary 1.16.5 -> Mojang 1.16.5 by `:loader:genFabricNames1165` at build time, never committed: 5,430 classes, 46,256 members.
- Stages `fabric-1.16.5 -> 1.16.5 -> 1.17.1 -> fabric-1.18.2 -> 1.18.2 -> fabric-1.19.2 -> 1.19.2 -> fabric-1.20.1 -> 1.20.1`; 1.17.1 has no Fabric stage of its own.
  Rendering, block entities, tags and tools of 1.16.5 come from the Forge 1.16.5 tables.
- Those tables are written in Mojang's 1.16.5 names, which a Fabric jar has already, so the MCP name step of the Forge lane leaves Fabric jars out. Compared over the
  43,879 members both sides name: no difference, so there is no `mc-members.tsv`.

## Fabric API

Fabric API 0.42.0+1.16 against the one of 1.21.1 (`tools/compat/fabric_api_delta.py --mc 1.16.5`): 270 classes and members are gone or changed, 122 have a row (112 of
them were there from the newer versions), 148 have none. Rows were written only for what two or more of the 35 test mods use:

| 1.16.5 | Now | Test mods |
|---|---|---|
| `FabricToolTags`, `FabricBlockSettings.breakByTool` | vanilla's item tags of the same name; the block gets the mining and tier tags as a Forge mod's `harvestTool` does | 7 |
| `EntityRendererRegistry.register` with a factory over the dispatcher | the way of a Forge 1.16.5 renderer | 4 |
| `BlockEntityRendererRegistry.register` with a function over the dispatcher | the same | 3 |
| `BlockEntityClientSerializable` | the loader adds the four methods 1.21.1 asks (`mc-defaults.tsv`) | 3 |
| `TagRegistry` | tags by name, common tags under their 1.21.1 names | 3 |
| `PlayerStream` | `PlayerLookup` | 2 |
| a configured feature added to biomes by its id | the layer writes the placed feature of the same id (`FabricBiomes1165`) | 1 |
| Mod Menu's old package (`io.github.prospector.modmenu.api`) | its present one, so the config button stays | 5 |

The tag files `data/fabric/tags/items/{axes,hoes,pickaxes,shovels,swords,shears}.json` go to the tags of 1.21.1 in all Fabric versions (four of the 1.18.2 and
1.16.5 test mods ship them for their tools). Swords and shears as a block's tool set nothing. Two or more `breakByTool` calls on one block keep the last tool.

The rows are in `forward/fabric-1.16.5/`, the helpers in `org.kylebeep.legacyconnector.fabric.v1_16_5`.

## Offline measure

35 mods from Modrinth (at most 2.5 MB each; `test-mods-fabric1165*/`, never committed): 16 of the 17 that need 1.16.5 itself (Fabric Discord Link is too large) and 19 more whose newest build is
for 1.16.5. All 35 are translated; 21 have no missing reference to Minecraft, NeoForge or Fabric API, the other 14 miss 35 symbols. Mixins are not counted: an injection
without a place is taken out with a note, 64 notes in Redstone Tweaks alone.

In a game: `tools/dev/verify.sh fabric1165-a` (six mods, pinned; Survival Additions is not among them: it uses Fabric Shield Lib without bringing it and is left out with that sentence) and the client scenario `fabric1165-blocks-a`.
A second set, `fabric1165-b` with the scenario `fabric1165-blocks-b`, holds eleven of the most downloaded Fabric-only content mods (Flame Sweeping,
Limitless Structure Block, Pipe Blocker, Just Enough Speed, Stairdoors, Why Am I On Fire, Erroring Entity Remover, NoElytra, Campanion, Teeny Coal, Bring
Decay); it was not checked offline and has not run yet.

## Left out: one or two mods each

| Missing | Mods |
|---|---|
| Satin's accessors of render type parts (bundled library, shaders) | 2 (Origins Plus, Phantom Blood) |
| `FabricRegistry.build`, the old registry constructor | 2 (Mesh and Basic Materials, which bundles it) |
| `DynamicAttributeTool` | 1 (Supernatural Crops) |
| one to three other members, a different one each | 8 mods |

GeckoLib 3, Cardinal Components 2 and Satin as separate mods were not compared (2 mods each). Mods that bundle `autoconfig1u` (5) bring its code along; its config screens
ask Cloth Config, whose 1.21.1 build was compared only for the 1.18.2 and 1.19.2 mods.

## Mixin hooks that do not apply

From Connector's transformer and Mixin run offline over 77 jars (`tools/dev/connector_check.py`). The mod loads; the hook does nothing.

| Mod or library | Hook | Place in 1.21.1 |
|---|---|---|
| Carpet | fake players: the redirect of `new ServerGamePacketListenerImpl` | yes, the constructor takes a `CommonListenerCookie` more; the fake player's own subclass would need it too |
| Carpet | `/reload` hook that reads the command context | no, the method gets no context |
| Carpet | shadow of `ChunkGenerator.generateStrongholds` | no |
| redstonetweaks | shadow of the static `Level.isOutsideBuildHeight` | no, it is an instance method now |
| redstonetweaks | `ServerTickList.addTickData` | no, the tick list is a stand-in without it |
| FibLib (in two mods) | shadow of `send(Packet, GenericFutureListener)` | yes as `send(Packet, PacketSendListener)`; needs a row and a helper in the layer |
| Lattice | `ChunkMap.updateChunkTracking`, `checkerboardDistance` | no, chunk tracking was rewritten |
| arrp | injection into the folder pack source | no, the class is a stand-in here |
| full_slabs | model loading with the `ModelGroupKey` local | no, the code moved to `BlockStateModelLoader` |
| immersive-cursedness | overwrite of `Player.getPortalWaitTime` | no, portals ask their block |
| biome-makeover | `setSelectedTab` of the creative screen | yes, but the handler takes the layer's creative tab stand-in |

## Fabric API calls with nothing behind them

References of 431 jars (the most downloaded 1.16.5 Fabric mods of Modrinth) against Forgified Fabric API and the layer's rows, counted by jar.
Only missing classes and members show this way.

| Missing | Jars | What it needs |
|---|---|---|
| `FabricStructureBuilder`, structures in `BiomeModifications` | 9 and 6 | 1.16 structure registration and generation settings |
| `OverworldBiomes`, `OverworldClimate` | 3 | adding biomes to the overworld's climate list |
| `DynamicAttributeTool`, `FabricMaterialBuilder`, `CommandRegistry`, `BlockSettingsInternals`, `FabricBlockInternals` | 1-2 | stand-ins |
| `TagDelegate`, `ModelLoadingRegistryImpl`, `CreativeGuiExtensions` (Fabric's internals) | 1-2 | stand-ins |

Covered since (not yet seen in a game):

- `FabricStructureBuilder`: the structure feature is registered as a structure type and entered where the Forge 1.16.5 lane keeps a mod's structures
  (name, step, grid, superflat form, terrain adaption), so its structure sets come from the same data pack path. A grid needs
  `defaultConfig`, as in Fabric.
- Structures in `BiomeModifications` (`addStructure`, `addBuiltInStructure`): the biome joins the structure's biomes. Removing a structure from a
  biome is only logged. A vanilla structure constant added this way is too late for its biome tag (the tag is in the data pack already).
- `OverworldBiomes` and `OverworldClimate`: continental biomes are placed like every legacy overworld biome (TerraBlender, or the layer's own
  placement; Fabric's weight 1 is one entry of the climate's vanilla list), hills, shores, edges, rivers and variants as biome variants.
  A variant's climate filter is not asked.

Events: every Fabric API 1.16.5 event field the 431 jars read is either one of the layer's stand-ins, which fire it, or has a call of its
invoker in Forgified Fabric API (a static check: whether the hook behind that call applies in this game is not seen by it). The events whose
class is gone (the old `ServerTickCallback`, `WorldTickCallback`, `ItemTooltipCallback`, the packet type callbacks, ...) are used by none of them.

A client scenario, `fabric1165-armor` (`tools/dev/verify/scenarios`), covers a GeckoLib 3 armour set and the config screen of a mod with a
bundled old Cloth Config beside NeoForge's. Its first run (before the change below) loaded all four mods, wore the set and opened the config screen, and found the
armour drawn as plain armour.

GeckoLib 3 for Fabric draws armour from its own mixin into the armour layer. In 1.21.1 that mixin asks a Fabric API 1.16 item interface that no
longer exists about every piece of armour anybody wears, vanilla armour included, and the texture method it hooks is gone. The loader takes its
injections off (`FabricGeckoArmorMixin`) and the runtime gives each of GeckoLib's armour items a Fabric API armour renderer that asks the item for its
model and texture (`compat/fabric/GeckoArmor`). Read from the code and unit tested; the drawing is not seen in a game yet. The Forge 1.16.5 build of GeckoLib 3
has no such mixin: its items override Forge's armour methods, which the layer bridges. The Fabric builds for 1.18.2 and 1.19.2 (3.0.80, 3.1.40) have
the same mixin but their armour renderers are Fabric API `ArmorRenderer`s, which draw without it.

## Next

The first start in a game. After it only what a second mod needs: every gap known today belongs to one or two mods.
