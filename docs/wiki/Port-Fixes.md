# Port fixes

Some 1.7.10 mods were also ported to NeoForge 1.21.1 by hand. Each of those ports logged the original mod's bugs it fixed. Legacy Connector applies the same fixes to the original jars while translating them, so a player running the original mod gets them too. This page lists every such bug and what Legacy Connector does about it.

**How it works.** `loader/.../transform/compat/PortFixes.java` runs first in the per-class pass of `LegacyJarTransformer`, for 1.7.10 jars only. Each mod's patches live in `loader/.../transform/compat/ports/<Mod>Fixes.java` (one `PortFix` per class: owner, note, bytecode edit, helpers in `Asm.java`) and are listed in `ports/Registry.java`. Logic that needs branches goes into a static runtime hook under `src/main/java/org/kylepitcock/legacyconnector/compat/mods/ports/` (`<Mod>Hooks`, shared ones in `PortHooks`), because the transformer writes classes without recomputing frames. A patch that finds no match changes nothing; each applied patch prints its note in the translation report (`./gradlew checkLegacyMod -PlegacyJar=<jar>`). A patch that throws is skipped with a note.

**Status:**

- **patched**: fixed by a patch of the mod or a Legacy Connector change.
- **handled by LC**: Legacy Connector already behaves correctly here.
- **n.a.**: the bug was in the hand port only, or in worldgen that Legacy Connector does not use.
- **skipped**: not fixed, with the reason.

Totals: 230 patched, 30 handled by LC, 43 n.a., 45 skipped. Checked offline (all jars link, 0 verifier findings); not yet tested in-game.

## Legacy Connector fixes that came out of this

- Mining tags from the block material (axe/pickaxe/sword) for 1.7.10 and 1.12.2 blocks
- Legacy `%d`/`%.2f` translation templates are formatted instead of shown raw
- Death messages fall back to a case-insensitive key, then the generic message
- Block light above 15 clamped to 15 (LegacyBlockAdapter; commit 3bb4d680a)
- Falling legacy blocks keep their tile entity data and run the mod's onStartFalling (1.7.10 BlockFalling shim; commit 8cb4c0e1b)
- Legacy sword blocking: any legacy item with EnumAction.block held up by a player takes (1 + damage) / 2 of blockable damage from every side (EventBridge1710.legacyBlock). Before, LC mapped it to UseAnim.BLOCK, a full frontal shield block. Affects AbyssalCraft, LOTR and every 1.7.10 sword.
- Legacy potions no longer tick on a dead entity removed in an earlier tick (PotionBridge). The removal tick still ticks, so death-time conversions keep working.
- Shim BlockFire gives mod fire subclasses vanilla fire behaviour (first tick when lit, collision, drops, support check). Before, such fire never went out.
- Shim BlockGrass runs 1.7.10's grass tick and bone-meal walk for mods that call Blocks.grass.updateTick/fertilize at a non-grass position, and for subclasses. Before, it did nothing there.
- Height checks hard-coded to 0..256 on a y coordinate use the world's build range, and copies of IntCache hand out new arrays for multi-threaded world generation. These are LC passes that already existed; their notes print during the checks.

## Follow-ups (not done)

- EntityItem.lifespan writes are not bridged (mods' custom item lifespans do nothing)
- Mods' own death messages never show (custom legacy damage sources map to vanilla ones)
- BlockFalling.playSoundWhenFallen is never called for legacy falling blocks
- World.getActualHeight() returns 256 in the overworld (mods treating it as the build top stop short of 320)
- LC hosting of legacy IEntityMultiPart parts as NeoForge PartEntity, for dragon-like bosses such as AbyssalCraft's (not done; the dragon patch works around it)
- ASJCore/ASJPatcher quirks (/rtp, /chunkmap, portalHook, respawnInNether/End) need their own pass on that jar
- a mod's own client particle classes (e.g. Shadow World's EffectHandler FX) spawned from server code have no LC channel, so they never show (Wolf King howl, Named Soul).
- DataWatcher slot 7 (potion colour) is registered as 0 by the shim and never updated, so any 1.7.10 mod reading it sees 0 (Shadow World got a mod-side hook; a generic fill from the entity's effects would cover other mods).

## AbyssalCraft

- **patched** — Sacthoth's immunity lines and explosion line are shown to players within 80 blocks and to the attacker
- **patched** — Blocking with Dreadium Hilt/Katana, Soul Reaper or Dev Blade halves damage (generic Legacy Connector fix, see above)
- **patched** — Dreadium Hilt/Katana repair with a Dreadium Crystal (the stacks were compared with ==)
- **handled by LC** — Soul Reaper repairs with Shadow Gems only (its own getIsRepairable runs through LC's anvil bridge; the port's note is about its own material)
- **patched** — Asorah's key checks for space on the server (an isRemote check sat inside the server branch)
- **patched** — Ritual altar drops (fortune was passed instead of metadata)
- **patched** — A player killed by Plague rises once, and Antimatter converts at the end of the death animation (generic Legacy Connector fix, see above)
- **patched** — ODB and ODB core fuse widened from byte to short (old byte saves still load)
- **patched** — Taking an item from a pedestal or altar with a full inventory drops it instead of deleting it (6 blocks)
- **patched** — Crystallizer outputs stack correctly and the second output slot works
- **patched** — Shift-click in the Crystallizer (4 machine slots) and the Materializer (20)
- **n.a.** — Engraver shift-click (its 1.7.10 transferStackInSlot is already right: 3 slots)
- **patched** — Crystal Bag stays locked while open (number-key and offhand swaps refused)
- **patched** — Anti-Cow: the last bucket gives anti-milk instead of milk
- **handled by LC** — Anti-Cow milks one bucket at a time (the 1.7.10 code already takes one)
- **patched** — Abyssal Zombie and Depths Ghoul hit once (attackEntityAsMob ran twice)
- **patched** — Coralium arrow moves once per tick (only the vanilla pass runs; plague is applied on hit)
- **patched** — Hits on the dragon boss's and minions' main hitbox count (they go to the body part, as LC's vanilla EntityDragon shim does; real part hosting is a follow-up)
- **patched** — Lesser Dreadbeast no longer swaps its AI tasks (stays melee, the 1.7.10 outcome)
- **patched** — Remnant calms down after 2400 ticks and no longer adds a target task every tick
- **patched** — Dreadguard step sounds (1.6.4-signature playStepSound bridged)
- **patched** — Anti-Ghoul death sound (ghoul.death)
- **patched** — Mimic fire goes out (generic Legacy Connector fix, see above)
- **handled by LC** — Shoggoth biomass, ooze and Dread altar collisions run once (LC maps onEntityCollidedWithBlock to entityInside only)
- **handled by LC** — Ooze on leaves (shim BlockLeaves.isOpaqueCube follows 1.7.10)

## Alfheim

- **patched** — A kudzu seed is used up only when a real player plants it (a deployer's fake player used it up and planted nothing)
- **patched** — Widening a rift with an empty shard updates clients (metadata was set with flag 0)
- **patched** — Bone meal on Bifrost grass grows a double plant only if the block above is free
- **patched** — Tinkers mana from the inventory runs at the intended 10x slower rate (ticks % delay * slowdown became ticks % (delay * slowdown))
- **patched** — A landing Lolicorn plays the step sound of the block below it (the lookup used its yaw as a height)
- **patched** — The aurora tall grass's top half takes its colour from its own position
- **patched** — Clicking an elf no longer swallows the click
- **patched** — Ragnarok summer grass spreads to blocks open to the sky (the precipitation height was compared with z instead of y)
- **n.a.** — Pestle-and-mortar recipes (the port re-implemented Botania pieces; under LC Botania 1.7.10 itself runs)
- **n.a.** — Custom roofs (same: Botania 1.7.10 runs under LC)
- **n.a.** — Dangling ids (port-side data)
- **n.a.** — Tune targets (port-side data)
- **n.a.** — Furnace name (port-side data)
- **n.a.** — Anvil limit (port-side data)
- **n.a.** — eggs=false (port-side config)
- **n.a.** — Niflheim iglus (the port's own look-alike terrain)
- **n.a.** — /killall and /diminfo dimension names (LC keeps numeric dimension ids)
- **n.a.** — /chunkmap spawn area (the gamerule exists only in 1.21)
- **n.a.** — Meteor smoke (a decompiler artifact; the bytecode loops 11-23 times as intended)
- **n.a.** — Relic poems (a decompiler artifact; the bytecode loops 4 times as intended)
- **handled by LC** — Material tags (OreDictBridge gives c: tags)
- **handled by LC** — Wood burn times (FuelBridge asks the mod's fuel handlers)
- **handled by LC** — Effect icons (LegacyEffectIcons)
- **handled by LC** — Lightning fire (ElementalDamageAdapter replaced a whole vanilla method, which LC does not replay, so vanilla lightning keeps its fire)
- **skipped** — God-ring blocks (a hook into vanilla exhaustion and fishing; fixing it means reworking the hook logic, not patching it)
- **skipped** — Aura ring mana (a hook into mana dispatch; same reason)
- **skipped** — /rtp off-thread scan (in ASJCore/ASJPatcher, a separate jar outside Group B)
- **skipped** — /chunkmap teleport permission (in ASJCore/ASJPatcher)
- **skipped** — /chunkmap slime seed (in ASJCore/ASJPatcher)
- **skipped** — portalHook Escape (in ASJCore/ASJPatcher)
- **skipped** — respawnInNether/End (in ASJCore/ASJPatcher)
Note: the Alfheim patches were verified with ASJCore and Botania in the jar set. Without them LC replaces the patched methods with stubs that throw, and only 3 of the 8 notes print.

## Artifice

- **patched** — Attuned receiver tooltip key misspelt (the lang value stays the mod's own lowercase "receiver")
- **n.a.** — Box sneak-use dupe (bug of the port's first version, not 1.7.10)
- **patched** — Paver/antipaver slabs never showed the "connected" tooltip
- **patched** — Niter block dropped sand and niter (getDrops uses the given metadata)
- **patched** — Sulfur block under Silk Touch gave the ore
- **handled by LC** — Scaffold collapse recursion (the 1.21 neighbour updater queues chained updates instead of recursing; still one tick, as in 1.7.10)

## BetterStorage

- **patched** — Christmas event only worked in 2014 (2014 presents every year)

## CoFH Core

- **patched** — `/cofh countblocks|clearblocks|replaceblocks` volume off by one per axis
- **patched** — the same commands stopped at y 255 (now the world's build top)
- **n.a.** — enchantment types (LC does not put mod enchantments on the table)

## DragonAPI

- **patched** — GRASSMEAL took two bone meal (foliage only where vanilla growth cannot run)
- **patched** — CTRLCOLLECT counted armour slots as room (main 36 slots only)
- **patched** — CTRLCOLLECT cleared the chat and floated text per stack (one action-bar line)
- **patched** — AbstractSearch.FoundPath.getPath NPE (dragonfixes)
- **patched** — ControlledConfig per-user config keys (dragonfixes)
- **patched** — getMaximumRecursiveDepth measured by StackOverflowError (fixed 1000; dragonfixes)
- **patched** — WAILA fluid plugin toggles (dragonfixes `disableWailaPlugins`): the tank lines of RotaryCraft, ReactorCraft and ChromatiCraft machine bodies are left out, as Jade already shows those tanks from the fluid capability LC exposes; `compat.reika.wailaTankLines=true` brings them back
- **n.a.** — DryingBed (HBM) and BedrockBreaker (Factorization) integrations (moot, as in BUGS.md)
- **n.a.** — BUGS.md "Cannot key a null itemstack" / ReikaNBTHelper NPE / matchStacks(null, EMPTY) (port-only ItemStack.EMPTY semantics; LC keeps legacy null stacks)
- **handled by LC** — BUGS.md #3290 PlaceBlockEvent with a null player (the event came from DragonAPI's coremod BlockPlace patch, which never runs under LC; LC posts it from NeoForge's place event, for players only)
- **patched** — BUGS.md #2996 machine hits destroyed armour that cannot take damage (ReikaEntityHelper.damageArmorItem: maximum damage 0 or the Unbreakable tag counts as undamaged)
- **patched** — BUGS.md #3277 retrogen cache files rewritten on every world save (RetroGenController.updateFile: written only when chunks were added, in one write to a temporary file that replaces the old one)
- **n.a.** — BUGS.md #3365 per-sub-ID lighting (DragonAPI's coremod SetBlockLight patch passed the block metadata as the update flags, so sub-IDs 8 and up skipped the light update; coremod transformers never run under LC, and the modern level relights every change)
- **n.a.** — BUGS.md metadata past 15, client/server split crashes, dimension id 60 (port structure; LC keeps 1.7.10 metadata and hosts dimensions by key)

## GeoChests

- **patched** — Entity type list never cleared (types and NBT drifted apart)
- **patched** — Light 50 on the geobed (generic LC fix: LegacyBlockAdapter clamps block light to 15, as the 1.7.10 engine did)
- **patched** — Swap Down exclude ranges ignored the downward shift
- **skipped** — Two-block blocks split by the cube edge (needs pair detection in the swap algorithm)
- **skipped** — Nested chest direction (chain-swap ordering inside the swap algorithm)
- **handled by LC** — Cells outside world height (the modern level ignores writes outside its build range)
- **skipped** — Hanging entities that cannot survive (not verified; LC's hanging entities may already drop through their modern survival check)
- **patched** — UUID collisions (fresh UUID when the live copy exists; the modern level drops duplicates)
- **skipped** — Creative break dropped every chest (creative-only nuisance; "holds something" means the whole stored cube)
- **skipped** — Geobed respawn ignored later normal beds (no mod code runs on normal bed use; needs a new sleep listener)
- **skipped** — Item icon off-centre (client item renderer, cosmetic)
- **n.a.** — Chest name italic (renamed items were italic in 1.7.10 too)
- **skipped** — Client sync sent all tags (bandwidth only)
- **handled by LC** — Ore replaceables (shim Block.isReplaceableOreGen covers stone/deepslate ore replaceables)

## Hardcore Ender Expansion

- **patched** — Death flower limit rolled once, and the endermen it spawns are counted
- **patched** — Shadow orchids grow on their rolled spots
- **patched** — Violet moss placement (cos/sin were cast to int)
- **patched** — Ender Eye's sleep state is saved (old saves without the key load asleep)
- **patched** — Ender Demon corpse no longer flips on the client (LC runs legacy onDeathUpdate on both sides; the mod counted on the server only)
- **patched** — Laboratory halls update the previous height
- **patched** — Blob ore clusters make 8-15 attempts
- **patched** — Laboratory first room is placed once, not over the whole island
- **patched** — Goo lakes use Math.max
- **patched** — Charms: Agility (summed speed - 1), Digestive Recover (value x bars), Life Steal (threshold subtracted, rest carried), Damage Redirection (redirected share)
- **patched** — Dragon egg never teleports outside the build height or world border (such spots count as solid)
- **skipped** — A falling dragon egg landing in a torch or slab (1.7.10's setBlock overwrites the landing block, so under LC the egg is not lost; the torch or slab is replaced without a drop, as in 1.7.10)
- **n.a.** — Temple egg tracking range and interval (the port's own registration mistake; LC registers the mod's 256/1)
- **patched** — Corrupted energy is released in its own chunk (chunk x/z times 16; only into air, never over terrain)
- **patched** — Extraction table shift-click starts at slot 3
- **patched** — Spatial Dash gem charge with Capacity (getMaxDamage(stack))
- **patched** — Scorching Pickaxe harvests every block in the modern mineable/pickaxe tag (mod rock included through LC's material tags); ravaged smooth/glow at 16x
- **patched** — A curse used on a mob uses up one curse
- **patched** — Enhanced brewing stand: decrStackSize splits stacks, and the powder slot takes only end powder, from hoppers too

## LOTR

- **n.a.** — Config options that did nothing (the port's own LOTRConfig wiring; under LC the mod's 1.7.10 config code runs)
- **n.a.** — Phantom block entities from structure beds (the port's BuildPlan.commit)
- **patched** — Vanilla leather armour keeps the Near Harad heat off (the material is read through getBaseItemForRepair, which is leather for CLOTH)
- **patched** — Allies react to a kill within 8 blocks (the squared distance was compared with 8)
- **patched** — Combat fitted to 1.21 (optional, `compat.lotr.modernCombat`, on by default): LOTR melee weapons get 1.21's attack cooldown at 1.6 × the LOTR speed factor, interaction range +3 × (reach factor − 1) and 1 less damage, as 1.9 did to swords. LOTR's own cooldown and reach (its server net handler and entity renderer) never run under LC, so without it every LOTR weapon swung with no cooldown. Knockback, NPC damage and the sword block stay as LOTR runs them; no sweep, shield-disabling or trident-style spear throw (those were port-side item rewrites)
- **patched** — A perched bird's stolen item stays at its beak
- **patched** — Gondor smithies no longer change block metadata near 0, 0 (building coordinates were passed as world coordinates)
- **patched** — Isengard wall ladders (dz was measured from centreX)
- **patched** — Only a creative player's packet can destroy an NPC respawner (data edits were already creative-only)
- **patched** — A mistyped respawner class keeps the old one
- **n.a.** — Buildings spawn all their NPCs (the port's converted building files)
- **patched** — /lotr_invasion prints its coordinates (as whole numbers)
- **n.a.** — Spawn eggs run the artificial-spawn hook (the port's egg path; 1.7.10's egg handling runs under LC)
- **patched** — Bree innkeepers (both kinds) drop a Bree drink
- **patched** — A reloaded Mallorn Ent keeps healing (the heal time was saved as Time but read as healTime)
- **n.a.** — Leaf bomb checks targets once (the port's per-tick hit search; 1.7.10's impact code runs under LC)
- **n.a.** — Banner bearers carry their flags (the port's textures)
- **patched** — Marsh wraiths die to /kill
- **patched** — Saruman's twitch alternates every 60 ticks
- **n.a.** — Ents drop their draught (the port's missing item id; 1.7.10's drop code runs under LC)
- **patched** — Structure chests keep their facing (a placed chest still faces the player)
- **patched** — Only a creative player in the same world within 8 blocks can edit a LOTR mob spawner
- **patched** — Command table item drawn at half size
- **patched** — The kebab stand leaves a fuel's container (an empty bucket from a lava bucket)
- **n.a.** — Totem body and base block entities (the port's registration)
- **patched** — Mud grass in the dark decays to mud, and bone meal walks across mud grass (plus a generic LC fix, see Generic LC fixes)

## Mariculture

- **n.a.** — FishingHat shared random (1.7.10 uses java.util.Random, thread-safe; the problem was the hand port's)
- **n.a.** — RodType equality by quality (no hashCode in 1.7.10, so keys are by identity; only the port's value key merged them)
- **patched** — Bound rod slot wrap
- **patched** — Ritual of the Blood River bonus kept forever (it now counts only while refreshed within 60 ticks)
- **patched** — Forestry aquatic backpack took only the first Aquaculture fish (wildcard meta; needs Aquaculture + Forestry, checked on the raw class)
- **patched** — Forestry squeezer (int)vol*1000 (checked on the raw class; needs Forestry at runtime)
- **patched** — TCon basin casting (cast-less basin recipes imported; checked on the raw class)
- **patched** — Oyster took the whole sand stack (takes one sand)
- **patched** — Aluminium block x/y swapped
- **patched** — xp still/flow textures swapped
- **patched** — Heat-resistant bottle returned a glass bottle
- **patched** — Pressurised water shared counter (1 in 15 per update)
- **patched** — Machine collision used stale bounds
- **patched** — Clownfish feeder discarded animals / crashed without water
- **patched** — Electric ray crashed with no RF receiver
- **patched** — Jellyfish/lungfish effect duration and amplifier swapped
- **patched** — Lure wait could go negative (clamped to >= 1)
- **n.a.** — Storage items stacked to 64 (ItemMCStorage has max stack 1 in 1.7.10)
- **handled by LC** — Thrown live fish vanished at lifespan (LC does not bridge EntityItem.lifespan writes; the expire event's extra life is added to the modern lifespan)
- **patched** — Hook burned in lava (hook made fire-immune)
- **handled by LC** — Siamese / one-ring death messages (custom legacy damage sources map to vanilla sources and messages; no raw key shows)
- **handled by LC** — Bait gave negative saturation (shim FoodStats.addStats goes to the modern FoodData.eat, which clamps)
- **patched** — Fish tank slot 3
- **patched** — FIX_FISH salinity
- **patched** — Sifter storage overflow voided (drops above)
- **patched** — Sifter extraction from the other half
- **patched** — Fish feeder GUI block id
- **n.a.** — Seabed depth / transposed noise / cave floors (LC does not post ReplaceBiomeBlocks for the vanilla overworld)
- **patched** — Gas marker at 0,0
- **handled by LC** — Gas pocket +8 offset (LegacyWorldGenFeature allows the 1.7.10 +8 decoration area)
- **skipped** — Coral/kelp support rules by meta below, reef coral on gravel (changing the support rule alone would pop 1.7.10-placed reef coral without the matching worldgen change)
- **patched** — Kelp growth top/middle and needing water
- **patched** — Breaking a kelp top left a top
- **patched** — Moss spreading
- **handled by LC** — Rockhopper spawn needed grass (legacy mobs use the modern on-ground placement)
- **handled by LC** — Rockhopper death roll 0 gave an empty stack (entityDropItem drops nothing for a size-0 stack)
- **patched** — Rockhopper heal with fish used none
- **patched** — Rockhopper egg never used up
- **patched** — Walleye/pike/stickleback icons, aquascum icon

## MineChem

- **patched** — Synthesis recipes with no ingredients (book, bookshelf, map)
- **patched** — Ghost blocks dropped themselves (quantityDropped 0)
- **patched** — Fusion chamber state in static fields (per instance now)
- **patched** — Fusion energy check `<` (runs when cost == stored)
- **patched** — Fission output 63 + 2 = 65 (stops at 62)
- **patched** — Fusion/fission proxies saved the absolute position as an offset (fixed on read, so old 1.7.10 saves load too)
- **skipped** — Synthesis ghost grid replace / craftMaximum count (container click and shift-click logic would need rewriting)
- **patched** — Synthesis arm animated while it could NOT afford the recipe
- **skipped** — Windmill / synthesis arm / GUI tab / polytool orbit / slideshow speed per frame (cosmetic; needs partial-tick interpolation in several renderers)
- **patched** — Polytool infusion slot deleted on GUI close (item returned)
- **skipped** — Decomposer "No Recipe" shown for a tank portion (status display only)
- **patched** — Decomposer buffer lost on break
- **skipped** — Decomposer fluid dump button client-only (needs a new server packet)
- **skipped** — Decomposer tank fluid untinted (GUI rendering, cosmetic)
- **skipped** — Chemical buckets never burned (needs a bucket-to-tube lookup through the chemical registry)
- **patched** — Dungeon chests held 10-80 blueprints (1 per entry)
- **patched** — Journal search was case-sensitive
- **skipped** — Delirium overlay (off in 1.7.10 too: its handler is on the FML bus, which never gets RenderGameOverlayEvent; enabling it needs re-registering on the Forge bus plus an alpha clamp)

## Natura

- **patched** — bone bag took a bag per fertilised grass block
- **patched** — nitro creeper saved its fuse under the vanilla "Fuse" key
- **patched** — topiary/blue/autumn grass dropped the first kind
- **patched** — obelisk message missed a space
- **patched** — heatscar spiders released babies on despawn too
- **patched** — kama only cut vanilla oak-family leaves fast
- **patched** — imps bred with the fusewood-bowl mushroom stew
- **patched** — "drop barley/cotton seeds" config labels swapped
- **patched** — medium dark clouds generated white
- **patched** — stew recipe asked for a red mushroom block
- **handled by LC** — heatscar drops (LC dispatches `dropItem` to the flamestring drop)
- **handled by LC** — hard-coded 0..256 heights (generic build-range rewrite)
- **n.a.** — leaves dropping void block entities, willow leaf persistence, chunk-border trees/clouds (port-only worldgen)
- **skipped** — workbench distance check (the container has no position)
- **skipped** — Nether furnace facing (same math as vanilla in 2.2.0.1; not reproduced)
- **skipped** — cows/sheep tempted by every barleyFood meta (needs meta-aware tempt AI)
- **skipped** — sapling soil, ghostwood generation, saguaro fruit, redwood grove, blaze rails (behaviour rewrites, not narrow patches)

## OpenModularTurrets

- **patched** — concealment shared one set of block bounds (per-head bounds from the tile)
- **patched** — grenade launcher never hidden
- **patched** — grenade damage amp shadowed by a private field
- **patched** — scattershot ammo (every drawn item fires)
- **patched** — rocket double hit / protected players hit
- **patched** — redstone reactor ate the block when nearly full (room check first)
- **patched** — laser dust camera-relative
- **handled by LC** — grenade dust colour-as-motion (reddust velocity is the colour, as in 1.7.10)
- **patched** — ferro slug drawn as a white box
- **patched** — teleporter burst flag (server-sent portal particles)
- **patched** — /omtchangeowner stored the name as UUID
- **patched** — camo tint
- **patched** — serial port recipe gate (computer-integration option)
- **patched** — tier 2 flavour line
- **patched** — Escape with a focused text field
- **handled by LC** — heads and bases refuse mob spawns (LegacyBlockAdapter asks canCreatureSpawn)
- **patched** — potato cannon damage (user decision)

## qCraft

- **patched** — Twin's forced side read with the block's own index (crash at -1)
- **handled by LC** — Quantum blocks/computers dropped nothing when exploded (LC's explosion drops go through getDrops: the computer drops itself with its stored area, a quantum block drops what the shown block drops)
- **handled by LC** — Falling quantum block that cannot land dropped a blank block (generic LC fix: onStartFalling now runs, so qCraft turns the drop off as in 1.7.10, and tile data is carried, so a landing block keeps what it shows)
- **patched** — Only sand impostors fell (now every falling block, gravel too)
- **patched** — Automatic Observer removed while powered left its target observed
- **patched** — notifyEdgeBlocks skipped the outer min-z edge
- **n.a.** — "Shapes settle" after area teleport (port-side)
- **patched** — tooManyPossiblePortals was static (per computer now)
- **patched** — Empty server list crashed the server picker
- **skipped** — Portal blocks broke themselves on neighbour changes (the port moved deploy/undeploy to the computer; a redesign, not a narrow patch)
- **patched** — Ore sparkle y bound (bottom face never sparkled)
- **skipped** — Signature checked before trusting a key with force-verify (reordering the verification flow is a security redesign)
- **patched** — Travelling player told the link was verified (the admin got the message twice)
- **skipped** — Packet validation: coordinates, distance, permissions, pending query (security hardening, not a 1.7.10 behaviour bug with a narrow patch)
- **skipped** — Energizing needs portal permission (permission design change)
- **patched** — Unverified luggage set compared byte[] by identity
- **patched** — Mining speed of a quantum block (uses the shown block's tool and harvest rules; blank blocks still break instantly)

## ReactorCraft

- **handled by LC** — explosion fire flag / meltdown blast (createExplosion's flag is "breaks blocks", never fire)
- **patched** — sodium boiler gave an empty bucket for a sodium can (empty can)
- **patched** — magnetic pipe arc started at the aim offset near the world origin
- **patched** — creative full tritium lamps asked for "tritium" (now "rc tritium")
- **patched** — never-lit tritium lamps aged from world time 0
- **skipped** — BUGS.md #3314 HP turbine power unusable (the hand port did not fix it either: no cause in the code, behaviour ported as in 1.7.10; the reporter's workaround of turning the core a full turn points at multiblock formation order; needs an in-game reproduction)
- **patched** — BUGS.md #3108, #1430 CPU screen showed no control rods / SCRAM and retract-all crashed (ReactorControlLayout reads rods live from the world; the client copy of the rod cache was rebuilt with server-side lookups and held nulls, the server copy kept removed rods)
- **patched** — BUGS.md #2563 heat pipes voided heat into boilers and machines (TileEntityHeatPipe.balanceHeat adds the moved heat to the target's own temperature and the pipe loses only what moved; it set the target to ambient + the moved heat)
- **patched** — BUGS.md #2559 pebble bed reactor size wrong after changes (getReactorSize counts the beds linked within 3 blocks by flood fill, at most 1024, shared for 2 s as in the hand port; the merged arrangement cache was never split when beds were removed)
- **patched** — BUGS.md #2157 radiation contact crash (contact dosing, RadiationEffects.applyEffects, runs on the server only, as in the hand port; V33a already strips buffs from a player tick, which LC runs)
- **handled by LC** — BUGS.md #1358 GUI open crash (in vanilla NetHandlerPlayServer, Forge#1354; LC opens legacy screens through its own menus, not that code)

## Redstone Armory

- **patched** — Gelid tool damage lost to field shadowing (axe, pickaxe, shovel and sickle set the Flux tool's damage)
- **patched** — Enderium flux absorb 0.5 (getProperties returns Enderium's own flux)
- **patched** — invisible-block box centred
- **patched** — Gelid pickaxe free sneak-break (pays energy unless creative)
- **patched** — lightning paid even when not called
- **patched** — Potahoe paid without tilling
- **patched** — Potahoe emptied with a full inventory lost potatoes (dropped at the feet)
- **patched** — Potahoe cast on a non-player holder (players only)
- **patched** — Redstone boots placed invisible redstone into non-air blocks
- **patched** — feet position from (int) posY (floor; Lumium and Redstone boots)
- **n.a.** — area breaks double-breaking the centre (port-only artifact of the 1.21 break order; LC runs onBlockStartBreak before the break as 1.7.10 did)

## Redstone Arsenal

- **patched** — flux fishing rod used energy in creative

## Rival Rebels

- **patched** — six blocks with no English name
- **n.a.** — held guns rotated wrong (port bug in its display transforms; LC runs the 1.7.10 item renderers)
- **patched** — B2 Spirit on its own target gave NaN (zero offset uses the heading)
- **patched** — B2 readEntityFromNBT passed ty-posY as z
- **n.a.** — "RIVAL REBELS" text colour (unchanged in the port; not a bug)

## RotaryCraft

- **skipped** — reservoir combine remainder (players get it back from ItemCraftedEvent as in 1.7.10; automated crafting would need a recipe-specific remainder)
- **patched** — /findmachines list not cleared between worlds
- **patched** — engine placer showed "Damage: 0.0%"
- **patched** — vacuum gave away fractional XP points (whole points only)
- **patched** — belt/chain stray click cleared all item data (only the stored hub)
- **handled by LC** — ALLOWBAN/FORCEPLACE placement bans (the override only matches Bukkit-hybrid "BlockPlaceEvent" classes; Forge/LC place events never match)
- **patched** — meat grinder gave nothing for sheep (mutton)
- **patched** — BUGS.md #3456 worktable crashed uncrafting a gearbox without a bearing tag (falls back to the gearbox's own type)
- **patched** — BUGS.md #3449 pulse jet furnace refused other mods' liquid oxygen (accepts "oxygen", "liquidoxygen", "liquid oxygen", "lox", as the handbook promises)
- **patched** — BUGS.md #3408 double-click in the crafting pattern screen took ghost items (ContainerCraftingPattern refuses merging from its grid; LC's menus now ask legacy containers' func_94530_a for double-click collecting, as 1.7.10 did)
- **patched** — BUGS.md #3406 autocrafter made items without all ingredients, #3407 voided intermediates (every ingredient is counted again after intermediates; intermediates are only reserved and stay in their slots when the cycle fails)
- **patched** — BUGS.md #3268 autocrafter mode button showed the old mode (incrementMode syncs the tile)
- **patched** — BUGS.md #3272 crash without ChromatiCraft (MachineRegistry tested tiles with `instanceof` ChromatiCraft's NBTTile; LC's absent-dependency stubber turned that into a NoClassDefFoundError too, and now makes an `instanceof` of a class that exists nowhere false, for every mod)
- **patched** — BUGS.md #3280 running gearboxes never heated (a gearbox that generates heat does not cool in the same tick)
- **patched** — BUGS.md #3291 shapeless blast furnace recipes (cadmium-indium-silver) accepted in no slot (any of the nine slots)
- **patched** — BUGS.md #3289 steel machine broken with a pickaxe's last durability dropped nothing (RotaryAux.canHarvestSteelMachine sees the tool as it was when the break started; LC records it in playerWillDestroy, since the game breaks the tool before removedByPlayer)
- **skipped** — BUGS.md #3318 (no hand-port fix and no cause in the report; a reply points at #733, steam spreading)
- **skipped** — BUGS.md #3089 (no hand-port fix; Reika: steam amounts cost no computation, issue left at Needs Info)
- **n.a.** — BUGS.md bedrock breaker blasted bedrock (Factorization; moot)

## Shadow World

- **patched** — desk breaking lost the 18-slot drawer
- **patched** — golem head yaw read from the render scale
- **patched** — pedestal lightning chance used integer division
- **skipped** — Cookie Pet slime jump never fired (movement redesign; user's call for the port)
- **skipped** — Flying Pig ridden always flew forward (steering redesign; user's call for the port)
- **skipped** — c: material tags (an addition, not a bug in the mod's code)
- **handled by LC** — Shadow Jungle / Jungle Hills missing (LC runs the original GenLayerBiomesShadow)
- **patched** — jungle tree vines overwrote solid blocks and stopped at air (Shadow and Cookie tree generators)
- **patched** — silk-touch dupes on Lapis, cobble, plank, brick and angel double slabs and the Jar
- **patched** — Gamandium rune made table power negative and crashed the cost roll
- **patched** — Shadow bush ghost berry on the client
- **patched** — weather toggler message printed twice
- **handled by LC** — spike traps blown up by explosions (unbreakable legacy blocks get 3,600,000 resistance)
- **patched** — Eye dropped when broken in creative
- **patched** — Golden Soul furnace shift-click ranges and hopper output rule
- **patched** — Travelling Dwarf menus stayed open at any distance and after death
- **patched** — dwarf partner shift-click stopped at slot 45
- **patched** — Twin Daggers took any number of Soul Daggers
- **patched** — Light in a Jar bound missing textures; freed Light got the eye colour as skin
- **handled by LC** — Angel Portal item and falling crystal render (the mod's own renderers run)
- **patched** — falling Angel Portal crystal overwrote the block it landed in
- **patched** — Blazure broke bedrock, end portal frames and command blocks
- **patched** — Blazure item pickup lost the part that did not fit
- **patched** — Blazure's summoned skeleton ClassCastException on a non-living target
- **patched** — Cookie Pig bites not saved
- **patched** — crossbow bolt hit with DamageSource.generic; burning bolt set nothing alight
- **patched** — Cookie Pet owner could not feed it; summoned pet starved at size 1
- **skipped** — Shadow Wolf King howl particles (mod's own client FX from server code; LC has no server channel for a mod's particle classes)
- **patched** — Travelling Dwarf name from the weapon roll
- **patched** — dwarf partner food search did not stop at the first food
- **patched** — jellyfish heading over half a circle
- **patched** — Fire and Water stones placed at (int) of the hit position
- **n.a.** — Earth stone position (it only explodes; no block placed)
- **skipped** — chair back never seats (seat logic spread over the collision box and meta; a rework, not a small patch)
- **patched** — Shadow Bucket with a full inventory dropped an empty bucket and lost the fluid
- **patched** — Shadow hoes could not till vanilla dirt or grass
- **patched** — Named Soul spawn at (int) of the player's position
- **skipped** — Named Soul Shadow particles (same as the Wolf King: mod client FX from server code)
- **patched** — diary duplicated on every death
- **patched** — respawn over a quicksilver sea never reached the quicksilver (no brick, boat or note)
- **patched** — Shadow and Cookie sapling bone meal never used up
- **patched** — contact lenses view tint used integer division
- **patched** — frozen creatures' ice showed only with freeze as the sole effect, off-centre (reads synced effects instead of DataWatcher slot 7; centred horizontally)
- **patched** — Shadow Swampland puddles never generated (an empty cell continues the column scan)
- **handled by LC** — worn backpack floating at the camera (the mod draws it from RenderPlayerEvent.Specials.Pre, which LC posts in the body's space; the port's issue came from using RenderPlayerEvent.Pre)
- **n.a.** — behaviour sweep "port divergences put back to 1.7.10 (not quirks)" (port-side; LC runs the 1.7.10 code)

## Simply Jetpacks

- **n.a.** — TE3 Flux Pack electrum recipe inverted (port bug)
- **patched** — Creative / zero fuel-per-hit packs absorbed nothing
- **patched** — Jetpack on a zombie/skeleton duplicated its gear (only the replaced chest piece drops; in LC the old chest piece was actually deleted, because dropEquipment does nothing for vanilla mobs)
- **patched** — Emergency hover fired below y -5 (now 5 below the world's floor)
- **patched** — Mob jetpack cut-off at getActualHeight()+10 (now the world's build top + 10)
- **n.a.** — Potato height (no height check in the 1.7.10 potato)
- **skipped** — Flux Pack charger charges the offhand (1.7.10 had no offhand; a new feature)
- **patched** — Every non-player counted as holding fly (armor stands sprayed exhaust; now only mobs)
- **patched** — Movement keys not resent after respawn/dimension change

## Solaris

- **n.a.** — respawn into lava (LC never applies 1.7.10 mixins, so Solaris's respawn-dimension override does not run; vanilla 1.21 respawn applies)

## Thermal Dynamics

- **patched** — item duct grids ticked twice per tick
- **patched** — "going to stuff" state written as `gts`, read as `goingToStuff`
- **patched** — fragile fluid ducts never synced their temperature tint
- **patched** — energy duct re-added to a grid gave its stored share twice (energy dupe)
- **patched** — unknown attachment id in a save broke the chunk
- **patched** — `getStuffedSide` threw when no side was stuffed
- **patched** — viaduct rider saved without a position flew to 0,0,0
- **patched** — filter saved without flags became an empty whitelist
- **handled by LC** — `step` saved as int, read as byte (`getByte` reads any number)
- **skipped** — static `toTick`, crossover loop guard, level clamp (no reproducible defect under LC)

## Thermal Foundation

- **patched** — Aerotheum pushed entities without bound (motion clamped)
- **patched** — Resonant Ender teleported to the block corner instead of its centre
- **patched** — Lexicon transmute slot lost its item when the GUI closed
- **patched** — transmute compared stacks by identity
- **patched** — elemental bolts spawned particles only on the server (now sent to clients)
- **patched** — Blizz/Blitz/Basalz light check used a shared, thread-unsafe random
