# Tetra material tuning

Legacy Connector turns other mods' ingots, gems, rocks, hides, scales, fibres, bones and rods into Tetra materials
(`compat/tetra`). Their stats are tuned **by hand**, row by row, in
[`tetra-material-stats.tsv`](../../src/main/resources/legacyconnector/tetra-material-stats.tsv). Formulas only fill in a
material that has no row yet. This page explains the scale the table uses, how a material's cheapest way into the game
sets its tier, and how to tune a new material. The research behind every row is at the end.

The rule: **a material's tier follows the CHEAPEST way to make or get its item, across every mod in the pack.** Read
every recipe and every source of the item (crafting, smelting, machines, alloying, rituals, trades, drops, ore
generation in each dimension). The cheapest of them sets the tier, whatever the material's own mod made of it. If a
second mod in the pack adds a cheaper route (Artifice smelts steel from an iron ingot in a plain furnace), that route
counts.

## What Tetra shows

| On screen | Data field | Meaning |
|---|---|---|
| big centre number, "ttir" (tool tier) | `toolLevel` | the harvest tier a head made of it starts with |
| red hammer (or axe, shears) number under the icon | `requiredTools` | the tier of hammer (axe, shears) the workbench needs to work it |
| durability, integrity, magic capacity, primary/secondary/tertiary, efficiency | same names | see the table below |

Tetra stores both tiers as an **index** into its tier list, `data/tetra/tiers/vanilla.json` (`se.mickelus.tetra.util.TierHelper`):

| index | 0 | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|---|
| tier | wood | gold | stone | iron | diamond | netherite | `tetra:maxed_forge_hammer` |

So "ttir 3" is iron and a hammer 4 means a diamond-tier hammer. The material page shows the number red because it
compares it with no hammer at all; in the workbench it is red only when your hammer is below it. Some schematics add
an offset to the material's requirement (`toolOffset` in `data/tetra/schematics`: bow and crossbow staves +2 or +3,
the unbound earthpiercer and stonecutter heads +3, shield bosses, spikes and straps +1), so the same material can ask
for a higher hammer there.

The index comes from Forge's tier ordering (`TierSortingRegistry.getSortedTiers()`, filtered to the tiers Tetra
lists). Forge 1.20.1 sorts gold right after wood. If the ordering is wrong, every number on screen is wrong with it,
whatever the table says.

## Tetra's own scale

Tetra's own materials (6.17.0, `data/tetra/materials`) are the anchors. The columns are the material JSON fields.

| material | prim | sec | tert | dur | int cost / gain | magic | ttir | eff | needs | effects / improvements |
|---|---|---|---|---|---|---|---|---|---|---|
| gold | 3 | 4.6 | 1 | 32 | 2 / 3 | 132 | gold | 12 | hammer wood | stabilizing 15 |
| copper | 4 | 4.2 | 2.5 | 180 | 1 / 5 | 78 | iron | 5 | hammer wood | workable 1 |
| iron | 5 | 3.8 | 3 | 250 | 2 / 5 | 84 | iron | 6 | hammer gold | |
| netherite | 7.24 | 2.9 | 3.5 | 2031 | 2 / 8 | 90 | netherite | 9 | hammer iron | |
| amethyst | 5 | 2.7 | 0 | 850 | 2 / 2 | 72 | iron | 7 | hammer stone | |
| emerald | 5.5 | 2.5 | 0 | 850 | 2 / 2 | 72 | iron | 7 | hammer stone | arrested |
| diamond | 6 | 2.9 | 0 | 1561 | 2 / 2 | 60 | diamond | 8 | hammer stone | arrested |
| stone | 4 | 3 | 0 | 131 | 1 / 4 | 90 | stone | 4 | hammer wood | |
| flint | 5 | 2.3 | 0 | 131 | 1 / 4 | 80 | stone | 5 | hammer gold | workable 1 |
| blackstone | 4.5 | 4.5 | 0 | 500 | 1 / 4 | 90 | iron | 5 | hammer stone | |
| obsidian | 6 | 5.5 | 0 | 580 | 3 / 1 | 90 | diamond | 9 | hammer diamond | arrested |
| bone | 5 | 1.9 | 4.5 | 120 | 1 / 5 | 108 | stone | 4.5 | hammer wood | |
| stick | 2 | 0.5 | 5.5 | 40 | 1 / 3 | 90 | - | - | - | |
| blaze rod | 5 | 0.4 | 1 | 111 | 2 / 7 | 108 | - | - | hammer wood | fierySelf 3/0.1 |
| end rod | 5 | 0.4 | 1 | 142 | 2 / 9 | 102 | - | - | hammer wood | enderReverb 4/0.3 |
| forged beam | 1 | 4.2 | 1 | 950 | 2 / 8 | 84 | - | - | hammer netherite | |
| leather | 3 | 2 | 4.5 | 198 | 1 / 4 | 90 | - | - | cut gold | |
| rabbit hide | 2.5 | 1.5 | 5 | 165 | 1 / 5 | 92 | - | - | cut gold | |
| turtle scute | 3.8 | 1.5 | 3 | 220 | 1 / 4 | 88 | - | - | cut gold | |
| shulker shell | 4.5 | 1.8 | 3.5 | 183 | 1 / 4 | 72 | - | - | cut stone | |
| string | 1 | 0.8 | 3 | 200 | 1 / 3 | 90 | - | - | cut wood | |
| weeping vine | 0.8 | 2.8 | 3 | 320 | 1 / 4 | 110 | - | - | cut gold | |
| phantom membrane | 1.2 | 1.4 | 3 | 1150 | 2 / 6 | 84 | - | - | cut wood | |
| dragon sinew | 1 | 1.5 | 4 | 1150 | 2 / 8 | 84 | - | - | cut stone | |

What the fields do (`se.mickelus.tetra.module.data.MaterialVariantData`): each schematic's `translation` names
attributes and effects per stat, and the material's `primary`, `secondary` and `tertiary` multiply them (a pickaxe
head turns primary into attack damage; what secondary and tertiary drive differs per module, so read the
schematic). `durability`, `magicCapacity`, `integrityGain` (for a part that adds integrity, handles and bindings) and
`integrityCost` (for a part that uses it, heads and blades) multiply the schematic's factors the same way;
`toolLevel` and `toolEfficiency` multiply its `tools` entries. `magicCapacity` is how much enchantment and honing magic
the part holds before it risks destabilising.

What Tetra pays for: hard and rare means high durability and a better tier but **less** magic capacity and integrity
gain (diamond 60 magic, 2 gain); soft and precious means the reverse (gold: 32 durability, 132 magic, `stabilizing`).
Effects are flavour with a cost or a small edge, never a stack: `fierySelf` (sets the wielder on fire now and then)
and `enderReverb` (angers endermen, can teleport the wielder) are **drawbacks** that Tetra puts on blaze and end rods;
`stabilizing` raises and `unstable` lowers the magic capacity of the major modules; `workable` (an improvement) makes
honing quicker; `arrested` (an improvement) stops a module settling, and goes on hard crystals (diamond, emerald,
obsidian).

## How Tetranomicon scales other mods' materials

Tetranomicon 1.6.1 (498 materials for other mods) follows the same shape, and its choices for comparable metals are
the second anchor:

| material | how it is got | ttir | dur | prim | eff | needs | effects |
|---|---|---|---|---|---|---|---|
| ms_tin | overworld ore | stone | 157 | 4.35 | 4.1 | hammer wood | workable |
| ms_bronze | copper + tin alloy | iron | 237 | 4.8 | 5.4 | hammer wood | workable |
| silentgear_bronze | copper + tin alloy | iron | 300 | 5.5 | 6 | hammer gold | |
| embers_lead | overworld ore | iron | 168 | 5 | 6 | hammer gold | heavy texture |
| embers_silver | overworld ore | iron | 202 | 5 | 7.6 | hammer gold | stabilizing 30 |
| ms_steel / ad_astra_steel | iron + coal | iron | 349 / 650 | 5.6 / 6 | 6.2 / 8 | hammer stone | |
| create_brass | copper + zinc, a machine | iron | 462 | 5.5 | 6.5 | hammer gold | |
| twilightforest_ironwood | Twilight Forest, crafted | iron | 512 | 5 | 6.5 | hammer gold | magic 150 |
| ms_cobalt | rarer ore | iron | 481 | 5.45 | 7 | hammer stone | |
| ms_mithril | rare ore | iron | 620 | 5 | 7.4 | hammer stone | stabilizing 20 |
| twilightforest_knightmetal | Twilight Forest, boss area | diamond | 512 | 6 | 8 | hammer stone | armorPenetration 20 |
| create_shadow_steel | late Create chain | diamond | 1365 | 6.2 | 8 | hammer iron | stabilizing 8 |
| ms_titanium | rare ore | iron | 1462 | 6.1 | 7.45 | hammer iron | |
| twilightforest_fiery_metal | Twilight Forest, boss drop | netherite | 1024 | 7 | 9 | hammer stone | fierySelf 3 |
| majruszdifficulty_enderium | End, late | netherite | 2137 | 8 | 10 | hammer iron | |
| silentgear_crimson_steel | Nether, late alloy | netherite | 2400 | 9 | 15 | hammer netherite | workable |

Its outliers (Ice and Fire's dragonsteel at 8000 uses and 24 damage, `deep_dark_regrowth_plasma` at 16384 uses and
Unbreaking 100) copy their own mod's extreme numbers. This table does not: nothing here goes past about 1.3 times
netherite.

## Ranks: cheapest route to tier

Rank every material by the cheapest way to get one unit (one ingot, gem, hide, rod) of it:

| rank | cheapest route | Tetra equivalent | ttir | hammer | durability | primary | efficiency | magic |
|---|---|---|---|---|---|---|---|---|
| R1 | overworld, common; a furnace, a crafting table or a basic alloy of common ores with no loss | copper .. iron | iron (stone for soft metals) | wood | 150-260 | 4-5 | 4.5-6 | 72-90 |
| R2 | overworld but uncommon ore, or a basic machine (smeltery, induction smelter, blast furnace), or an early-magic step (Thaumcraft crucible, Botania mana pool), or an emerald a unit | iron+ | iron | gold | 250-600 | 4.8-5.5 | 6-7 | 72-96 |
| R3 | the Nether or an early mod dimension, a rare overworld ore (diamond-like), or a mid machine/magic chain | between iron and diamond | diamond (iron for weak ones) | stone | 600-1100 | 5.5-6.2 | 7-9 | 66-96 |
| R4 | a mid-late chain (several machines and a second dimension, a boss-gated area), mid-late magic | diamond | diamond | stone | 1100-1700 | 6-6.8 | 8-9 | 60-96 |
| R5 | late game: late machine chain on top of R4 materials, late dimension | netherite | netherite | iron | 1700-2200 | 7-7.5 | 9-10 | 60-90 |
| R6 | endgame: final dimension, boss-gated, the mod's last material | netherite+ | netherite | diamond | 2200-2650 | 7.5-8.5 | 10-11 | 60-90 |

Caps: durability at most 2650 (1.3 times netherite), efficiency at most 11, primary at most 8.5, `maxed_forge_hammer`
never used for a tier or a requirement. Within a band, place the material by its own character (below).

Character adjusts **within** the band, never across it:

- **soft, precious** (gold, silver, electrum, platinum-group show-off metals): lower durability, higher magic, higher
  efficiency, `stabilizing`, `workable`, `shiny` texture.
- **hard, heavy** (lead, ardite, manyullyn, dense alloys): higher primary and secondary, lower efficiency, `heavy`
  texture.
- **crystal** (gems): no tertiary, integrity gain 2, `arrested`, `shiny,crude` textures.
- **magical** (thaumium, manasteel, elementium): magic 120-160, `stabilizing`; at most one magic trait.
- **energy tools** (a material whose own mod made unbreakable, flux-charged tools): `energized` only. No unbreaking,
  no ender or fire drawbacks, nothing stacked on it.

Effects: **at most two**, and only ones the material's own mod or its nature gives it. Levels: 1 for a
plain trait (Tetra adds the level of every part made of the material, so a three-part tool has three times it),
Tetra's own numbers for Tetra's own effects (stabilizing 10-20, criticalStrike 10-20/1.5-2, armorPenetration 15-25,
fierySelf 2-3/0.1, enderReverb 4/0.3). Allowed keys: Tetra's (`stabilizing`, `unstable`, `intuit`, `criticalStrike`,
`crushing`, `armorPenetration`, `backstab`, `stun`, `fierySelf`, `enderReverb`, `janking`, `satiating`, `unbreaking`,
`severing`, `skewering`, `bleeding`, `sculkTaint` ...; improvements `workable`, `arrested`, `hollow`) and the layer's
(`frostbite`, `irradiated`, `smiting`, `vampiric`, `jagged`, `stonebound`, `regenerating`, `prosperous`, `energized`;
`TetraTraits`, `EnergizedTools`, `SourceSpecials`).

Requirement: one tier below the material's own `toolLevel`, as Tetra does (iron needs a gold hammer, diamond a stone
hammer, netherite an iron hammer); R1 metals need only a wooden hammer (copper). Hides, scales and fibres need `cut`
(shears or a blade), bones and rods `hammer_dig`.

## Tuning a new material, step by step

1. **Find its item(s)**: the ore dictionary name or modern tag the material matches (`ingotX`, `gemX`), and every
   item that carries it in the pack.
2. **List every way to get it.** For each item: ore generation (dimension, biome, height, veins per chunk, the pick
   it needs), crafting and smelting, every machine recipe that outputs it (smeltery alloys, induction smelter,
   blast furnaces, transposers, pulverizer byproducts), magic recipes (crucible, infusion, mana pool, elven trade,
   altars, rituals), mob drops and their mobs' homes, trades, structure loot. Search **all** mods in the pack: a
   second mod's recipe often undercuts the material's own mod (Thermal's induction smelter makes steel from iron
   and coal once any mod registers `ingotSteel`; Artifice smelts it in a furnace).
3. **Price each route**: inputs per unit, the machines and power it needs first, the dimension and the progression
   gates (a boss, a portal key, a research, a better pick).
4. **Take the cheapest route** and give it a rank R1-R6 from the table above.
5. **Pick ttir, hammer and the bands** from the rank.
6. **Place it within the band** by its character (soft/precious, hard/heavy, crystal, magical, energy) and by the
   nearest Tetra or Tetranomicon material of the same kind.
7. **Effects**: zero to two, from the material's own mod (its Tinkers ability, its tool's special power) or its
   nature (silver smites, frost slows); Tetra-style levels; nothing for energy tools but `energized`.
8. **Textures**: metals `metal,default` (`heavy,metal,default` for heavy, `shiny,metal,default` for precious and
   magical); gems `shiny,crude`; stones `grainy,crude,default`; skins `skin,crude,default`; scales
   `scale,skin,crude,default`; fibres `crude,default`; bones `bone,crude`; rods `crude,default` (`metal,default` for
   metal and crystal rods, as Tetra's blaze and end rods).
9. **Check it against its neighbours**: a material of a lower rank must not beat one of a higher rank on durability,
   primary or efficiency by more than its character explains.
10. **Write the row** in `tetra-material-stats.tsv` with the cheapest route in the last column, and add its findings
    below.

## Research: every material's routes

How every material listed in `tetra-material-stats.tsv` is made or obtained in the packs it was tuned for: the pack
of `mods/1.7.10` (Tinkers' Construct GTNH, Thermal Foundation/Expansion, Redstone Arsenal, Redstone Armory,
Botania GTNH, Thaumcraft 4, RotaryCraft, ReactorCraft, ChromatiCraft, Mariculture) and a larger pack (adds
AbyssalCraft, Alfheim, Artifice, CandyCraft, Eternal Frost, LOTR, Shadow World, Thaumic Bases, Tainted Magic, Twilight Forest and
others). Read from the mods' own code (1.7.10 jars; Mana and Artifice and Magichem from their 1.20.1
recipe data). "Own stats" are the material's tool stats in its own mod, harvest / uses / speed / damage /
enchantability (for a Tinkers material: harvest / durability / speed x100 / attack / handle, its abilities). They
are recorded for context and were **not** used for the tier: the cheapest route was.

### Metals

| material | every route found (cheapest first) | gates | own stats | rank |
|---|---|---|---|---|
| bronze | Tinkers smeltery 3 copper + 1 tin -> 4 (`TinkerSmeltery` alloy 48+16 mB -> 64 mB); TE induction smelter 3 copper + 1 tin -> 4; TF shapeless 3 copper dust + 1 tin dust -> 4 bronze dust, smelted (dusts need a pulverizer) | overworld copper (y 40-75 and 48-96) and tin (y 20-55), a smeltery or an RF machine | Tinkers 2 / 550 / 8 / 2 / 1.3, reinforced I | R1 |
| steel | Artifice: smelt an iron ingot (on by default, `ArtificeRecipes.registerSteelRecipes`); TE induction smelter iron (ingot or dust) + 2 coal dust (8000 RF), enabled whenever any mod registers `ingotSteel` (Tinkers does); Tinkers melts chainmail armour (villager trades) into steel | none beyond a furnace (Artifice) or a TE machine | Tinkers 4 / 750 / 10 / 4 / 1.3, reinforced II | R1 (R2 without Artifice) |
| hsla | RotaryCraft blast furnace at 600 C: iron ingot + coal (charcoal, coke) consumed, gunpowder and sand by chance. The furnace is heated by adjacent lava (+600) or fire, no shaft power | lava | RotaryCraft's Tinkers HSLA 2 / 600 / 12 / 3 / 1.2. Not `ingotSteel` unless RotaryCraft's HSLADICT option is on (default off) | R2 |
| lead | TF lead ore (8 veins of 8 per chunk, y 10-35), furnace | iron pick | TF's Tinkers lead 1 / 250 / 9 / 2 / 1.1, Stonebound I | R1 |
| silver | TF silver ore (6 veins of 8, y 5-30), furnace | iron pick | TF's Tinkers silver 2 / 80 / 12 / 3 / 1.3 | R1-R2 |
| nickel | TF nickel ore (3 veins of 4, y 5-20), furnace; 10% byproduct of pulverizing iron ore | iron pick | TF's Tinkers nickel 2 / 750 / 11 / 2 / 1.35, reinforced I | R2 |
| invar | 2 iron + 1 nickel -> 3 (TF dust crafting, TE induction smelter, Tinkers) | nickel | TF's Tinkers invar 2 / 450 / 7 / 2 / 1.4, reinforced I | R2 |
| electrum | 1 gold + 1 silver -> 2 (TF dust crafting, induction smelter, Tinkers) | silver | TF's Tinkers electrum 1 / 90 / 17 / 2 / 1.4, reinforced I, stonebound I | R2 |
| platinum | TF platinum ore: 1 sparse vein of 3 per chunk, y 5-30 (rare as diamond); 10% byproduct of pulverizing nickel ore | iron pick | TF's Tinkers platinum 4 / 1050 / 14 / 5 / 1.5, reinforced II | R3 |
| enderium | TF: 2 tin + 1 silver + 1 platinum dust + a bucket of resonant ender (1000 mB, 4 ender pearls in a magma crucible) -> 4 enderium dust; enderium is on TE's blast list, so the dust becomes an ingot only in an induction smelter with pyrotheum (blaze powder from the Nether) | Nether, platinum, three TE machines | none of its own (the old generator gave it Redstone Armory's gelid tool material by name) | R4 |
| gelid_enderium | Redstone Armory: transposer fills an enderium ingot with 1000 mB cryotheum (blizz powder) | everything enderium needs plus cryotheum | RA_GELID_ENDERIUM 15 / unbreakable / 20 / 10 / 15: flux tools that run on energy | R5 |
| pig_iron | Tinkers smeltery: 144 mB iron + 640 mB emerald (one emerald) + 80 mB blood -> 1 ingot (`PHConstruct` default return 1) | an emerald an ingot | Tinkers 3 / 250 / 6 / 2 / 1.3, Tasty | R2 |
| alumite | Tinkers smeltery: 80 aluminium + 32 iron + 32 obsidian (mB) -> 48 mB: 5 aluminium + 2 iron + 2 obsidian ingots' worth -> 3. Aluminium ore overworld (Tinkers, density 3) or aluminium oreberries; molten obsidian from lava + water in the smeltery | smeltery | Tinkers 4 / 700 / 8 / 3 / 1.3, reinforced II | R2 |
| cobalt | Tinkers Nether ore (density 8), needs a harvest-level-4 pick (`TinkerWorld`: `oreSlag` meta 1 and 2 at level 4, i.e. an alumite or steel Tinkers pick); melts in the smeltery, or in a TE induction smelter with pyrotheum (blast list) | Nether, a level-4 Tinkers pick | Tinkers 4 / 800 / 14 / 3 / 1.75, reinforced II | R3 |
| ardite | as cobalt | as cobalt | Tinkers 4 / 500 / 8 / 3 / 2.0, Stonebound II | R3 |
| manyullyn | Tinkers smeltery 16 cobalt + 16 ardite -> 16 mB: 2 Nether ingots per ingot | as cobalt | Tinkers 5 / 1200 / 9 / 4 / 2.5 | R3-R4 |
| titanium | Mariculture crucible furnace: molten rutile + molten magnesium -> titanium (melting point 1662 C). Rutile comes from ocean-floor limestone veins (1 per 500 limestone) | ocean, crucible furnace and its heat | Mariculture's Tinkers titanium 4 / 650 / 15 / 2 / 1.5, reinforced II | R3 |
| thaumium | Thaumcraft crucible: iron ingot + 4 Praecantatio, research THAUMIUM (`ConfigRecipes`) | crucible, early research | TC thaumium tools 3 / 400 / 7 / 2 / 22; Tinkers thaumium 3 / 400 / 7 / 2 / 1.3, Thaumic | R2 |
| thauminite | Thaumic Bases crucible: 1 thaumium ingot + 1 of each primal + 8 Vitreus + 2 Fabrico -> 8 nuggets (9 nuggets make an ingot) | research TB.Thauminite, right after TB.THAUMIUM | Thaumic Bases 3 / 974 / 7 / 2.8 / 15 | R2 (top) |
| shadow (shadow metal) | Tainted Magic: Thaumcraft crucible, iron ingot + 3 Tenebrae + 7 Metallum + 2 Praecantatio | research SHADOWMETAL, child of the auto-unlocked TAINTEDMAGIC entry | Tainted Magic 3 / 2500 / 17 / 6 / 30 | R2 |
| void (void metal) | Thaumcraft crucible: void seed (seeds + 8 Tenebrae + 8 Vacuos + 2 Alienis) + 8 Metallum | research VOIDMETAL: THAUMIUM and the hidden ELDRITCHMINOR (warp) | Thaumcraft 4 / 150 / 8 / 3 / 10, tools repair themselves | R3 |
| manasteel | Botania mana pool: iron ingot + 3000 mana | a pool and a generating flower | 3 / 300 / 6.2 / 2 / 20; tools repair from mana and pay wear with mana | R2 |
| terrasteel | Botania terrestrial agglomeration plate: manasteel + mana pearl + mana diamond + 500,000 mana; Alfheim's mana infuser takes the same inputs and mana | runic altar (5 runes for the plate) | 4 / 2300 / 9 / 3 / 26, area mining, tree felling, mana beam | R4 |
| elven_elementium | Botania elven trade: 2 manasteel -> 1, through the Alfheim portal (its core needs terrasteel nuggets; 75k mana to open). Alfheim's dimension ore needs a nether star to reach Alfheim first, so it is not cheaper | terrasteel first | 3 / 720 / 6.2 / 2 / 20 plus tool abilities | R4 |
| elvorium | Alfheim mana infuser: elementium + pixie dust + dragonstone + 500k mana | the infuser multiblock | ALFHEIM_ELVORIUM 4 / 2400 / 9.5 / 3 / 30 | R5 |
| mauftrium | Alfheim mana infuser: gaia ingot + Muspelheim and Niflheim power ingots + 1M mana | Gaia Guardian, Flugel, Surtr and Thrym bosses | ALFHEIM_MAUFTRIUM 10 / 3000 / 3 / 8 / 40 | R6 |
| abyssalnite | AbyssalCraft abyssalnite ore in the **overworld** Darklands biomes (`BiomeGenDarklands*`, y 4-31, harvest 2), smelted 1:1; also in the Abyssal Wasteland | iron pick, a Darklands biome | ABYSSALNITE 4 / 1261 / 10 / 4 / 13 | R2 |
| liquified_coralium | the refined coralium ingot: liquified coralium ore smelted 1:1. The ore is Abyssal Wasteland only (8 tries per chunk, y 0-29, harvest 4); liquid coralium also turns neighbouring ores into it, only in the Wasteland | Gateway Key (two rituals, blaze rods), abyssalnite pick | CORALIUM 5 / 1800 / 12 / 5 / 14; the plague comes from an enchantment, not the material | R3 |
| dreadium | dreadshards from Dreadlands mobs and mineshaft chests, 1 shard -> 1 ingot in the Transmutator | Dreadlands: Asorah boss, an Abyssal stronghold item, 10k PE ritual | DREADIUM 6 / 2300 / 14 / 6 / 15 | R4 |
| ethaxium | Transmutator turns End stone into ethaxium, smelted to bricks, 8 bricks + a life crystal (crystallizer) -> 1 ingot; or 4 bricks + an oblivion catalyst | End, Abyssal Wasteland, Dreadlands crystallizer | ETHAXIUM 8 / 2800 / 16 / 8 / 20; its pick mines ethaxium 10x faster | R5 |
| mithril | LOTR mithril ore deep in the Misty Mountains (about 1 vein per 4 chunks, y 0-16), smelts only in a Dwarven Forge (+1 dwarf alignment, or a found forge); mithril ingots in dwarven-mine chests (weight 10). TF's mithril (mana infused) ore never generates and has no other recipe | Middle-earth (a cheap gold ring), Misty Mountains, a forge | LOTR_MITHRIL 4 / 2400 / 9 / 5 / 8 | R4 |

### Gems and stones

| material | every route found | gates | own stats | rank |
|---|---|---|---|---|
| coralium (gem) | AbyssalCraft coralium ore in overworld swamps (3 tries per chunk, veins of 2-3) and oceans below y 40, 1-3 gems per ore | iron pick | the gem has no tool material; coralium tools repair with the refined ingot | R1 |
| azurite | Shadow World ore in the Shadow dimension, drops the gem | a portal of lapis blocks lit with a gold and flint lighter | AZURITE 2 / 500 / 6 / 2.5 / 25 | R3 |
| umarite | Shadow World ore in the Shadow dimension (cave-wall generator, 50 tries per chunk) | as azurite | UMARITE 10 / 4000 / 6.5 / 2.5 / 14 | R3 |
| bloodstone | Shadow World dwarf trades (2 shadow coins) and dwarf-house loot only: its ore generator places azurite ore by mistake (`WorldGenerationHandler:45`) | Shadow dimension, trading | BLOOD 3 / 1500 / 13 / 2.5 / 16 | R3 |

### Hides, scales, fibres, bones and rods

The rank in brackets is the research's own scale for these (0 like leather, string, bone or a blaze rod; 1 the
Nether, a mod dimension or a simple machine; 2 mid; 3 late; 4 endgame).

| item | every route found | gates | rank |
|---|---|---|---|
| `natura:imp_leather` | Natura imps always drop 2-6; groups of 8-12, breedable | Nether | R2 (1) |
| `eternalfrost:pelt` | Eternal Frost mobs (Fury Boar and others); no recipe | Freezer dimension (portal: diamond + obsidian) | R2 (1) |
| `eternalfrost:stitched_fur` | rough wool + pelt + 2 string -> 2; rough wool is 4 pelts or a mammoth drop | Freezer dimension | R2 (1) |
| `abyssalcraft:skin` | 8 coralium-plagued flesh + Essence of the Abyssal Wasteland (essence only from 100 drain-staff hits on Wasteland mobs, after a 5000 PE ritual); the Dreadlands and Omothol variants cost more | Abyssal Wasteland | R3 (2) |
| `candycraftmod:cranfish_scale` | Cranfish drop 0-2; 6-8 in Kingslime dungeon chests | Candy dimension (sugar blocks + lava bucket) | R2 (1) |
| `artifice:plaited_string` | 3 string crafted diagonally -> 1 | none | R1 (0) |
| `chromaticraft:nature_fiber` | breaking Flowivy always drops one (overworld mountain biomes); the casting table only uses it | none | R1 (0) |
| `rarm:flux_string` | TE transposer: string + 200 mB destabilized redstone, 6000 RF. **Not obtainable as shipped**: Redstone Armory registers it only if `Loader.isModLoaded("Thermal Expansion")`, and Thermal Expansion's mod id is `ThermalExpansion` | (broken check) | R2 (1-2) if fixed |
| `mna:infused_silk` | Mana and Artifice manaweaving tier 1: wool + string + minor focus | MnA tier 1 | R2 (1) |
| `mna:infused_thread` | manaweaving tier 2: infused silk + vinteum dust | MnA tier 2 | R2 (1-2) |
| `mna:runic_silk` | manaweaving tier 3: infused silk + 2 metal ritual runes | MnA tier 3 | R3 (2) |
| `magichem:chromatic_silk` | MnA manaweaving tier 5: infused bolt (12 infused silk) + stardust + moonshine | MnA tier 5 and a Magichem tier-4 step | R5 (4) |
| `magichem:auroral_silk` | Magichem sublimation tier 5: all 12 dyed chromatic silks + admixtures | endgame | R6 (4+) |
| `tconstruct:necrotic_bone` | wither skeletons, 20/25/33/50% at Looting 0-III, player kills; Tinkers' Necrotic modifier is life steal | Nether fortress | R2 (1) |
| `eternalfrost:mammoth_tusk` | mammoths always drop one (80 HP, groups of 4-11) | Freezer dimension | R2 (1) |
| `thermalfoundation:blizz_rod`, `blitz_rod`, `basalz_rod` | blizzes (cold, snowy biomes), blitzes (plains, sandy), basalzes (mountain, wasteland): 0-1 per player kill, as blaze rods | overworld | R1 (0) |
| `eternalfrost:glace_rod` | an Ice Oven smelts a blaze rod into it. The Glace mob never spawns: no natural spawn, and its dungeon spawners name `eternalfrost.Glace` while it is registered as `Glace` | Nether + Freezer frozen cobble | R2 (1) |
| `redstonearsenal:obsidian_rod` | 2 obsidian dust (pulverizer: 1 obsidian -> 4, or basalz drops) + blaze powder | a TE machine or the Nether | R2 (1) |
| `hardcoreenderexpansion:obsidian_rod` | 2 obsidian fragments, from Ender Guardians (0-3) or Enchanted Island laboratory chests | HEE's End | R3 (2) |
| `redstonearsenal:flux_infused_obsidian_rod` | obsidian rod + 2 flux crystals (a diamond filled with destabilized redstone in a transposer) | TE magma crucible + transposer, 2 diamonds | R3 (2) |
| `rarm:gelid_rod` | flux-infused rod + 2 gelid gems (flux crystal + cryotheum). **Not obtainable as shipped**, same broken check as flux string | (broken check) | R4 (3) if fixed |
| `thaumcraft:reed_rod`, `blazing_rod`, `obsidian_rod`, `icy_rod`, `quartz_rod`, `bone_rod` | infusion: sugar cane, blaze rod, obsidian, ice, nether quartz or bone + 2 shards of its primal + about 24 essentia; the bone core adds 1 warp | research INFUSION (after the alchemy line) | R3 (2) |
| `thaumcraft:silverwood_rod` | infusion: silverwood log (a rare magical tree) + all 7 shards + about 63 essentia | INFUSION | R4 (3) |

Thaumcraft wand cores (`ConfigItems`): capacity 25 for a stick, 50 greatwood, 75 for every elemental core (reed,
blazing, obsidian, icy, quartz, bone), 100 silverwood. Each elemental core refills 1 vis of its own primal every 10
seconds while the wand is under a tenth of its capacity; silverwood and greatwood have no ability. So all six
elemental cores get the same stats here, and silverwood is the best.

### Found in passing (not stats)

- Redstone Armory checks `Loader.isModLoaded("Thermal Expansion")` and `"Thermal Foundation"` (with spaces), so its
  flux string, gelid rod, gelid gem and the other recipes behind those checks are never registered. The gelid
  enderium ingot's own recipe is behind the same check.
- Eternal Frost's Glace dungeon spawners name an entity that does not exist.
- Shadow World's bloodstone ore generator places azurite ore.
- TF's mithril (mana infused) ore is not in its ore generation, so TF mithril is unobtainable in survival.

Thaumic Horizons (GTNH build) names `gemExquisite` only through GregTech's ore-dictionary helper; with no GregTech in the
pack it adds no material. ElectriCraft and Solaris register only metals listed above (copper, tin, silver, nickel, mithril).

### Not generated by the current list

A friend's pack log from an older build (which picked extra materials by item name) also had TF, Forbidden Magic,
Witchery-style and Botania extras: `alpha_fur`, `arctic_fur`, `naga_scale`, `icy_fang`, `brew_of_vines`,
`fanciful_thread`, `golden_thread`, `magic_silk`, `tormented_twine`, `void_string`, `impregnated_leather`,
`nullified_leather`, `blood_rod`, `inert_blood_rod`, `infernal_rod`, `profane_rod`, `witchwood_rod`, `eldritch_rod`,
`infinity_rod`, `livingwood_rod`, `dormant_livingwood_rod`, `dreamwood_rod`, `silent_dreamwood_rod`, `rod`. They are not in
`tetra-extra-materials.tsv`, so they get no material and no row here. To add one: research it as above, add its
item to `tetra-extra-materials.tsv` and its row to `tetra-material-stats.tsv`. (Tetranomicon already has
`twilightforest_naga_scale`; it matches only the modern Twilight Forest item.)
