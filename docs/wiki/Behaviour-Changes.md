# Behaviour changes between game versions

What Minecraft changed in behaviour and data between the versions old mods were written for and 1.21.1, where a mod's code still links and then does something
else. Renamed classes and methods are not here (the link probe finds those). Open entries, ranked and with a proposed fix, are in
`tools/dev/agent-tasks/behaviour-changes-open.tsv`.

Marks: **handled** (the layer gives mod content the old behaviour, or translates it), **native** (the running game's behaviour is wanted: vanilla content,
world generation, or a rule of this project), **open**. "Old side" is the last version with the old rule: every hosted version up to it relied on that rule.
Vanilla's own rules are never turned back for the whole game.

Code paths: `core/` and `v1_*/` are under `src/main/java/org/kylebeep/legacyconnector/`, `shim 1710/` and `shim 1122/` are `src/main/java/legacyconnector/v1_7_10/` and `v1_12_2/`.

Read for 1.8 to 1.21.1: the "Changes" sections of the release pages on minecraft.wiki (named in each heading). Not read: their "Additions" and "Fixes" lists
and most point releases. Rows that come from general knowledge of a release's additions say so by having no source page beyond the release's. Beta 1.8 to
1.7.10 has not been gone through.

## 1.8 to 1.12.2

### 1.8 ([source](https://minecraft.wiki/w/Java_Edition_1.8)), old side 1.7.10

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Torch written with metadata 0 chose a face; now it is a standing torch | structure generators | handled | `core/LegacyTorchSupport.java:16` |
| Villager trades: random list per profession, then careers with tiers | village and trade mods | handled (mods' trade handlers and old trading window) | `core/OldTradingWindow.java:7`, `core/OldTradeCosts.java:20` |
| Anvil and enchanting costs; enchanting takes lapis | mods that automate or replace the anvil | handled (anvil start cost); vanilla tables native | `core/AnvilCosts.java:8` |
| Block metadata and item models moved to block states and JSON | every 1.7.10 mod | handled | `core/flatten/VanillaFlattening.java:320` |

### 1.9 ([source](https://minecraft.wiki/w/Java_Edition_1.9)), old side 1.8.9

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Hit at any rate; now attack cooldown, and swords lose blocking | every weapon mod up to 1.8.9 | handled (`items.modernCombat` picks; old combat is the opt-in) | `core/LegacyConfig.java:185` |
| One hand; now an off hand, and a click is tried with both | every block or item with a right click | handled for block clicks (main hand only) and for a shield beside a sword; **open**: a 1.7.10 item's right-click code also runs from the off hand and then reads the main hand | `v1_7_10/adapter/LegacyBlockCore.java:1201`, `v1_7_10/adapter/ItemCallbacks.java:49` |
| Explosion damage (impact² + impact) x 8 x size + 1; now x 7 | mod explosives and exploding mobs up to 1.8.9 | handled for explosions an old mod makes | `core/OldExplosions.java` |
| 10 ticks of hurt cooldown, knockback numbers | PvP and mob mods | handled for mod content | `core/HurtCooldown.java:7`, `core/LegacyKnockback.java:15` |
| Armour reduced 4% per point (cap 25); now the toughness formula (cap 30 points) | armour mods up to 1.8.9 | handled for 1.7.10 (`combat.legacyArmor`); **open** for 1.8.9 | `core/LegacyConfig.java:178` |
| Sharpness +1.25 per level, Protection by random roll; now new formulas | mod weapons and armour | native for vanilla items and enchantments; mod enchantments keep their own numbers | `mixin/EnchantmentHelperLegacyDamageMixin.java` |
| Potions told apart by damage value; now an item tag | mods reading or making potions by damage value | handled for reading and making through the shim's potion item | `shim 1710/net/minecraft/item/ItemPotion.java:169` |
| Brewing stands need blaze powder as fuel | machines that fill a vanilla brewing stand | **open** | none |
| Projectiles take over the shooter's motion | ranged weapon mods | native | none |
| Pack size of biome spawn entries counts in the ticking spawner | mod mobs | handled | `core/SpawnPacks.java:16` |
| Sound names renamed | every mod playing vanilla sounds | handled | `core/NewerSounds.java:9`, `v1_7_10/bridge/SoundBridge.java` |
| Loot tables replace chest content lists | structure mods | handled (native extension point) | [World generation](World-Generation.md) |
| Damaged boots/tools: shears and others lose durability on more blocks | none known | native | none |

### 1.10 and 1.11 ([1.10](https://minecraft.wiki/w/Java_Edition_1.10), [1.11](https://minecraft.wiki/w/Java_Edition_1.11)), old side 1.9.4 and 1.10.2

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| An empty slot is null; 1.11 has an empty stack | every 1.10.2-and-older mod | handled | `loader/.../transform/Forward1102.java`, `v1_10_2/bridge/Redirects1102.java` |
| Entities named `SavedName`; 1.11 uses `namespace:id` | mods that spawn or save by name | handled | `core/LegacyEntitySizes.java:38`, `v1_12_2/bridge/GameNamed1122.java` |
| Entity cramming limit 24 | mob farm mods | native | none |

### 1.12 ([source](https://minecraft.wiki/w/Java_Edition_1.12)), old side 1.11.2

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Achievements, then advancements | mods with achievement trees | handled | [Bridges](Bridges.md) |
| Custom game rules can be added by mods (removed in 1.13) | many 1.7.10 and 1.12.2 mods | handled | `shim 1710/net/minecraft/world/GameRules.java:162` |
| Recipe book; recipes unlock | recipe mods | native | none |

## 1.13 to 1.16

### 1.13 ([source](https://minecraft.wiki/w/Java_Edition_1.13)), old side 1.12.2

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Numeric ids and metadata; now flattened ids and states | every mod up to 1.12.2 | handled | `core/flatten/VanillaFlattening.java:320` |
| Water is a block of its own; now blocks can be waterlogged | legacy stairs, slabs, fences and the like | handled | [Bridges](Bridges.md), "Waterlogging of legacy blocks" |
| Liquids wash a block away by its material; now by shape and per-block answers | small mod blocks | handled | `core/WaterKinds.java:28`, `core/LavaOnOldWater.java:19` |
| Leaves decay away from `log` blocks (distance 4); now the `logs` tag, distance 6 | mod trees and vanilla leaves beside mod logs | handled (mod logs join `minecraft:logs`) | `v1_7_10/bridge/BlockTagMirror.java:30` |
| Neighbour updates and tick order differ | redstone and transport mods | handled for the cases found | `core/NeighbourUpdates.java:22`, `core/LegacyTickTurns.java:14` |
| Breath filled up at once on land; now bit by bit | mods that store their own air value | handled | `core/LandBreath.java` |
| Items sink in water; now they float | item transport built of water | native | none |
| Undead mobs float; now sink, and zombies turn into drowned | mod mobs | native | none |
| Command syntax rewritten | mods that run commands from code or command blocks | handled | `core/CommandAnswers.java:21`, [Bridges](Bridges.md), "Commands old mods run from code" |
| Unknown game rules are refused | mods with own rules | handled | `shim 1122/net/minecraft/world/GameRules.java` |
| Wither and dragon asked a block's class and `canEntityDestroy`; now block tags | mod blocks the bosses must not break | handled | `v1_7_10/adapter/LegacyBlockCore.java:2908` |
| Potion ids and spawn egg damage; now separate items | mods and saves with numbers | handled | `core/flatten/VanillaFlattening.java:538` |
| Tool class decides mining speed by tags; legacy materials | tools on mod blocks and mod tools on vanilla blocks | handled | `v1_12_2/bridge/ToolTags1122.java:203`, [Bridges](Bridges.md), "Mining tags" |

### 1.14 ([source](https://minecraft.wiki/w/Java_Edition_1.14)), old side 1.13.2

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Villages are doors; now beds and job blocks. Professions changed | village mods | handled (`villagers.jobSites`, `villages.legacyBuildings`); mods that ask for door villages get them | `core/LegacyConfig.java`, `shim 1122/net/minecraft/village/VillageCollection.java` |
| Block drops are code; now loot tables | mods changing vanilla drops | handled (harvest events) | `core/OldOreDrops.java:15` |
| Light engine rewritten, light updates are late | mods that read light right after writing a block | handled for the cases found | `core/LightViews.java` |
| Vanilla recipes list items, not ore dictionary names | modpacks relying on mod ores in vanilla recipes | handled (1.7.10); 1.12.2 mods register tags | [Recipes](Recipes.md), "Vanilla recipes take legacy ore items" |
| Sneaking height 1.65; now 1.5 | none known | native | none |

### 1.15 ([source](https://minecraft.wiki/w/Java_Edition_1.15)), old side 1.14.4

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Biomes per column (one byte); now per 4x4x4 cell | biome changing tools and worldgen | handled (legacy arrays are mapped) | `shim 1710/net/minecraft/world/chunk/Chunk.java:744` |
| TNT always drops its blocks; now optional | none known | native | none |

### 1.16 ([source](https://minecraft.wiki/w/Java_Edition_1.16), [1.16.2](https://minecraft.wiki/w/Java_Edition_1.16.2)), old side 1.15.2

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| UUIDs as two longs (`UUIDMost`/`UUIDLeast`); now four ints | mods reading entity NBT | handled for the entity's own id; **open** for owner keys read from vanilla mobs' tags | `shim 1122/net/minecraft/entity/Entity.java:1429`, `core/OldKeys.java:16` |
| Attribute ids renamed | mods naming attributes in NBT or by string | handled | `core/OldModifierIds.java:18` |
| Attribute modifiers are saved by a flag; now permanent or transient | 1.14.4 and 1.15.2 mods | handled | `v1_15_2/migrate/Modifiers1152.java` |
| Damage tags (`setDamageBypassesArmor`, ...) | mods with own damage sources | handled | `shim 1122/net/minecraft/util/DamageSource.java:253` |
| Tool needed to drop is decided by material; now per block tag | mod tools and blocks | handled | `v1_12_2/bridge/ToolTags1122.java:203` |
| Beds set spawn only at night; now any time | mod beds | handled | `core/HostedBeds.java:24` |
| Fishing treasure needs open water | fish farm mods | native | none |
| Chat and translation components are objects in JSON | mods building chat JSON | handled | `core/OldText.java:12` |
| Lava is slower to enter, pushes entities | mods with lava | native | `core/LavaHop.java` |

## 1.17 to 1.21.1

### 1.17 ([source](https://minecraft.wiki/w/Java_Edition_1.17)), old side 1.16.5

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Experience orbs merge only as entities; now one orb stands for a `count` of equal orbs | magnets and XP collectors that read an orb's value and remove it | fixed (1.7.10 and 1.12.2 families, and 1.13.2 to 1.16.5 in place) | `core/MergedOrbs.java` |
| Iron and gold ore drop themselves; now raw metal | tools that change ore drops | handled | `core/OldOreDrops.java:15` |
| Water cauldron is one block with a level; now `water_cauldron` | machines filling or draining cauldrons | handled | `core/flatten/VanillaFlattening.java`, `shim 1122/net/minecraft/block/BlockCauldron.java` |
| Rails wash away in water; now waterloggable | legacy tracks | handled | [Bridges](Bridges.md), "Mods' tracks" |
| OpenGL fixed function removed (core profile) | every rendering mod | handled | [Rendering](Rendering.md) |

### 1.18 ([source](https://minecraft.wiki/w/Java_Edition_1.18)), old side 1.17.1

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| World from 0 to 255; now -64 to 319, ores spread over it | ore generating mods | handled (`deepLayer.mode`) | [World generation](World-Generation.md), "The deep layer" |
| Monsters spawn up to block light 7; now at 0 in the overworld | mod mobs with their own light check | native (follows the running game, as does the vanilla light test mods call) | `shim 1710/net/minecraft/entity/monster/EntityMob.java:128` |
| Monster cap per loaded area; now per player | mob farms | native | none |
| Water and lava lakes differ | world generators | native | [World generation](World-Generation.md) |

### 1.19 to 1.19.4 ([1.19](https://minecraft.wiki/w/Java_Edition_1.19), [1.19.3](https://minecraft.wiki/w/Java_Edition_1.19.3), [1.19.4](https://minecraft.wiki/w/Java_Edition_1.19.4))

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| A new spawner holds a pig; now it is empty | structure generators that place spawners | handled | `core/PlacedSpawner.java` |
| Creative tabs are fields on items; now registry entries (1.19.3) | every item mod | handled | [Bridges](Bridges.md), "Creative listing" |
| Only listed texture folders are stitched (1.19.3) | mods with textures in own folders | handled | [Rendering](Rendering.md) |
| Damage source flags; now data-driven damage types (1.19.4) | mods asking `isUnblockable`, `isDamageAbsolute` and the like about vanilla damage | handled | `shim 1710/net/minecraft/util/DamageSource.java`, `shim 1122/net/minecraft/util/DamageSource.java:253` |
| Effects that never end now last `-1` ticks (1.19.4) | mods that renew their effect when little is left | fixed (1.7.10 and 1.12.2 families, and 1.13.2 to 1.19.2 in place) | `core/EndlessEffects.java` |

### 1.20 to 1.20.4 ([1.20](https://minecraft.wiki/w/Java_Edition_1.20), [1.20.2](https://minecraft.wiki/w/Java_Edition_1.20.2), [1.20.3](https://minecraft.wiki/w/Java_Edition_1.20.3))

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Signs have one side; now two | mods reading sign text | native (old code sees the front) | `shim 1710`, `TileEntitySign` |
| GUI sheets split into sprites, some pictures gone (1.20.2) | every mod GUI drawing from vanilla sheets | handled | [Rendering](Rendering.md), "Vanilla GUI pictures 1.20.2 removed" |
| Effect ids are numbers in NBT; now names (1.20.2) | mods writing effect NBT | handled for old formats the shims write | `shim 1122/net/minecraft/entity/EntityLivingBase.java` |
| `minecraft:grass` is now `short_grass` (1.20.3) | mods naming it by string | handled | `core/flatten/VanillaFlattening.java` |

1.20.4 has no "Changes" section.

### 1.20.5 to 1.21.1 ([1.20.5](https://minecraft.wiki/w/Java_Edition_1.20.5), [1.21](https://minecraft.wiki/w/Java_Edition_1.21), [1.21.1](https://minecraft.wiki/w/Java_Edition_1.21.1))

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Item NBT; now data components | every mod with item data | handled | `core/OldStackTags.java:21`, [Bridges](Bridges.md), "Other item data in a stack's NBT" |
| An item could have durability and stack; now one of the two | few mod items | **open** (the game refuses; the layer makes them stack to 1) | `v1_7_10/bridge/ItemBridge.java:1522` |
| Stack limit up to 64 assumed; now a component up to 99 | mods asking for bigger stacks | handled (cut to 99) | [Bridges](Bridges.md), "Stack sizes" |
| Spawn chunks radius 10; now 2 | machines that relied on spawn chunks | native (a game rule now) | none |
| Map marker sheet removed | mods drawing map icons | handled | `v1_12_2/client/MapIcons1122.java:17`, `v1_20_1/client/MapIcons1201.java:22` |
| Menu dirt background removed | old screens | handled | [Rendering](Rendering.md), "Backgrounds of old screens and lists" |
| Enchantments are code; now data (1.21) | every mod with enchantments | handled | [Entities](Entities.md), "Mod enchantments in a fight" |
| Data pack folders are singular (1.21) | every mod with data files | handled | `core/pack/OldModPacks.java:21` |
| Attribute modifiers by UUID; now by name (1.21) | mods with equipment modifiers | handled | `core/OldModifierIds.java:18` |
| Explosion damage was a whole number (to 1.20.6) | mods with explosives | handled | `core/OldExplosions.java:12` |
