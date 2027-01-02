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
| One hand; now an off hand, and a click is tried with both | every block or item with a right click | handled (old mods' block clicks run for the main hand only; a shield in the off hand wins over a sword's "block") | `v1_7_10/adapter/LegacyBlockCore.java:1201`, `v1_7_10/adapter/ItemCallbacks.java:49` |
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
| An empty slot is null; 1.11 has an empty stack | every 1.10.2-and-older mod | handled | `loader` `transform/Forward1102`, `v1_10_2/bridge/Redirects1102.java` |
| Entities named `SavedName`; 1.11 uses `namespace:id` | mods that spawn or save by name | handled | `core/LegacyEntitySizes.java:38`, `v1_12_2` `GameNamed1122` |
| Entity cramming limit 24 | mob farm mods | native | none |

### 1.12 ([source](https://minecraft.wiki/w/Java_Edition_1.12)), old side 1.11.2

| Change (old, new) | Who depends | Mark | Where |
|---|---|---|---|
| Achievements, then advancements | mods with achievement trees | handled | [Bridges](Bridges.md) |
| Custom game rules can be added by mods (removed in 1.13) | many 1.7.10 and 1.12.2 mods | handled | `shim 1710/net/minecraft/world/GameRules.java:162` |
| Recipe book; recipes unlock | recipe mods | native | none |
