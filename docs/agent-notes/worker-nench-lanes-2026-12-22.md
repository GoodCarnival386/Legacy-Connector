# Lanes left "not checked" on 2026-12-21 and 2026-12-22, settled (worker nench, branch b21-lanes)

Sources: the commit messages and notes of both days on master (123c5afd97) and the branches b21-n189, b21-n1201srv, b21-n1144, b21-n1152, b21-n11, b21-ntc3,
b21-ncopy and worktree-agent-a129d13eb4a58de7c. "Not affected" is from reading our code unless a row says otherwise. Nothing here was gated, run on a server
or seen in a client. The commits were compiled with javac outside Gradle.

## Fixed

| Commit | Defect (first fix) | Lanes fixed now | Test |
|---|---|---|---|
| 1d21c01be5 | settled water and lava read as the flowing block (#717) | Beta; metadata both ways too | unit |
| 03bb4c8ae3 | burn times (b470615f33) | Beta `AddFuel` and wooden blocks; 1.7.10 and 1.12.2 families: mods' wood-material blocks and wooden tools | unit |
| b30036bcac | `RenderGlobal.cloudTickCounter` | 1.7.10 family | compiled only; new phantom field, needs the shim index |
| 9ba81dbda1 | spawner names (5e77326abc) | Beta: "PigZombie" threw in world generation | unit |
| 12c4f2f21f | `preparePlayerToSpawn` (19e16db5a5), armour changed in a callback (a070e9de37) | Beta | compiled only |
| 78312b6f3a | creative tab look (49ff5ce272, ee28c05130) | 1.13.2 to 1.19.2 | unit |
| 842cda35ca | half see-through texels: ee1df986db and 46616e349f both ran for one block and hid its opaque texels without Sodium | 1.8.9 to 1.12.2; with Sodium also 1.7.2, 1.7.10, 1.13.2 to 1.16.5. In batch 21 the contributor's `FaintCutout` is the one kept, `HalfCutOutBlocks1122` is gone | unit |
| 5d8789564f | a projectile's last tick on the client (bf551fd9a6) | 1.13.2 to 1.16.5 (1.13.2 by analogy) | unit, version rule only |
| 18d6310afb | `updateAllPlayersSleepingFlag` (ncopy's audit) | 1.7.10 family. The 1.12.2 family's sleeping count and `Chunk.addEntity` in batch 21 are ncopy's (no second join event) | compiled only |
| fce9086dbb | `Chunk.addEntity` posted a second join event; an entity added without the event missed the dimension's gravity | first: 1.7.10 family; second: 1.12.2 family | compiled only |
| eee6ab1b2d | spawn switches (2d72ad726e) | Beta `World.allowSpawning` | compiled only |
| 424cba8de2 | the second pass of an entity renderer (`renderMultipass`) was never run: water inside modded boats, missing see-through parts | 1.9.4 to 1.12.2, 1.14.4; 1.13.2 through 1.14.4's rows (same SRG ids) | unit, table rows only |

## Not affected

| Defect | Lane | Why |
|---|---|---|
| 57a831bf43 explosion | Beta | the constructor does not detonate, `doExplosionB` does, once |
| a651da30cc renderer exception | Beta | a failed capture affects that mesh only |
| 849407cd06 NBT arrays | Beta | `NbtByteArray` keeps the mod's array |
| 209f36c690 right click on a mob | Beta | hosts pass the click to `interact`; hosts of direct `LivingEntity` subclasses were not each looked at |
| bf551fd9a6 projectile | Beta | the impact runs on the server only |
| 19e16db5a5 sound manager | Beta | public writable field |
| 0909c5aa8f, 730fb244fb, 36dcedbcfb, cb25fdd8d4 | Beta | no enchanting, no zombie villagers |
| 49ff5ce272, ee28c05130 tabs; 6a27cfbb5b; 666f9cf6d7; b7065956f6 | Beta | no such API |
| 0cc495a14d half texels | Beta, 1.6.4 and older, 1.17.1 and newer | cut at 0.1 (Beta's own limit not measured) |
| ccfe96e911, baa91551c9 screens from a right click | Beta | they run on the server and write back; screens opened by a key were not checked |
| `Chunk.addEntity` | Beta | its `Chunk` has no such method |
| b7065956f6 fluid tags | 1.7.10, 1.12.2 | `FluidStack.tag` is a live field |
| `cloudTickCounter` | 1.12.2 | has it |
| tab look | 1.20.1 | own builder |
| f83d70915f `renderBg` | 1.16.5 | no such row left in its table |
| 819b5ffc62 far clicks | 1.13.2 | covered by `FarClicks` on b21-n1144 and b21-n1152 (not on this branch) |

## Found, not fixed

- Beta: an entity a screen draws that was never spawned is not drawn (`ClientGuiB173.entity`; dee56b260c, bf8542d270). No caller in the 85 local archives: only
  Aether's inventory draws an entity, and that is the player.
- Beta: `WorldRenderer` has no `ticks`, `renderClouds`, `renderSky`; `PlayerEntity` has no `openCraftingScreen`, `openFurnaceScreen`, `openDispenserScreen`,
  `openEditSignScreen`, `spawnItem`, `dropSelectedItem`; no chat packet class (0429db044e); `TextRenderer` has no width array (abb752b532).
- Beta: the positional `getLightValue(view, x, y, z)` exists, but nothing asks a mod's override. No override and no caller in the 85 archives.
- 1.7.10: `Render.shadowSize` changes (718db90247); no mod known.

- 1.14.4: Custom Player Models hooks the armour layer (`AbstractArmorLayer.render`, `renderArmorPiece`) in 1.14's shape and wants 1.14's GL drawing. One mod; open.
- 1.14.4 to 1.18.2: the outline and silent-write part of nmalis's click work.

## Second round: the rows that were "not checked"

"No caller" means none in the local jars: 420 for 1.14.4, 380 for 1.20.1, 1425 for 1.12.2, 828 for 1.7.10, 85 for Beta, 19 for 1.11.2. For 1.15.2 there are only
2 local jars and for 1.16.5 to 1.19.2 none, so "no caller" says little there.

| Defect | Lanes | Result |
|---|---|---|
| 36dcedbcfb own enchanting table | 1.14.4 to 1.20.1 | not affected: mods extend or mix into the game's own `EnchantmentMenu` (two 1.20.1 jars have mixins on it, no 1.14.4 jar) |
| ce0f9448be library signatures | 1.14.4 to 1.20.1 | no evidence, no caller found; `IOUtils.closeQuietly` and `memFree(PointerBuffer)` have rows |
| larger click boxes (nmalis) | 1.13.2 to 1.20.1 | 1.13.2 to 1.17.1 covered by 819b5ffc62 (`FarClicks`); 1.18.2 to 1.20.1 not affected, their own server refused such clicks |
| 36e0793fc4 tier tag identity | 1.14.4, 1.15.2 | no caller of `Tier.getTag` (four 1.20.1 jars have one) |
| dd54daf22f climate edits | 1.14.4, 1.15.2 | no evidence, no caller found |
| eaa289c250 old hook shapes | all | 1.7.10 and Beta not affected (the shims have their own shapes); in-place covered by 22bee22298 and `BlockOverrides1152Pass`. `dead_overrides.py` again on 1.14.4 and 1.20.1: the second pass above was the one new defect |
| 0058900fb0 projectile owner null | 1.18.2 to 1.20.1 | not affected: `setOwner` ignored null there as 1.21.1 does |
| 5c460a689a layers at client setup | 1.7.10, 1.12.2 | not affected: 1.7.10 has no layers, 1.12.2 reads the legacy renderer's layers while drawing |
| 2d72ad726e spawn switches | 1.14.4 | not affected: the same members as 1.15.2, whose rows apply |
| 39eef63a12 advancements from JSON | 1.12.2 and older | not affected: the 1.12.2 shim has `Advancement.Builder.deserialize`, older versions have no advancements. 1.14.4 and 1.15.2 stay open by its own message |
| ef6fec740f | 1.12.2, 1.7.10 | no caller of `func_77518_a` or `func_77516_a` |
| 2166bab944 | 1.12.2 and older | not affected: that pass is in-place only |
| 5bd3c2a502 / 87502be0a9 version detection | 1.13.2 / 1.16.5 | not affected: 1.13.2 is refused when a jar uses names 1.14 added; a 1.16 build with a 1.15 range is found by its 1.16-only classes. 1.17.1 and newer not checked |
| 47db5f4f5b | 1.20.1 family | not affected: one version's folder per run; offline check only |
| #633 teleporter | 1.13.2, Beta | Beta has no such API; 1.13.2 goes through the 1.15.2 row, not run |
| 64377e657f statistics; a2e5f3f570 food | Beta | not affected: the lists are filled and counted; food heals and shrinks the stack at once |
| item data tags, item views (nfork) | Beta | not affected: Beta stacks have no NBT |
| d971d88d2b texture of a dropped file | 1.12.2, Beta | not affected: 1.12.2 has no such lookup, Beta uploads a GUI texture once and keeps it |
| 03976a2513 | 1.11.2 | no evidence, no caller found |
| 941cefb66b, 75e8e57e8e, b0c97ea4b1, f7f60d842b | 1.13.2 (inherits) | of their 122 rows, 57 name a member 1.13.2 has under the same SRG id with the same parameters (12 of these differ in a renamed class only), 14 name members it does not have, 51 are Forge or library names the tables cannot answer |
| b1d29774f9, eef0b4cd29, d79c2402cd | 1.13.2 | no rows in the 1.14.4 and 1.15.2 folders to inherit |

## Still not checked

| Defect | Lanes |
|---|---|
| 610ab0216d repeated methods | in-place, Beta (no generator of that kind known) |
| 916aa71d22 `Fluid.animateTick` | 1.13.2: no row with that name; older lanes |
| 4aa39a2aa3 | 1.14.4 with its own jars |
| 451915447f stubs | 1.12.2 family |
| 9db69f9112 HUD rows; fc2cc99ffa; 6a27cfbb5b | in-place lanes other than 1.16.5 |
| 0be20f662f held item | in-place |
| 19796dc8f8, 2708401869 | all lanes but 1.0 to 1.3.2 |
| states before `Blocks` (nfork) | Beta |
| armour offsets, sprite dependencies (nfork, n189) | 1.13.2 to 1.15.2 |

## Shared files, for the merge

`Tabs1192` (1.13.2 to 1.19.2), `LateProjectileRemoval`, `FaintCutout`, `RenderGlobal`, `World`, `Chunk` and `EntityBridge` of 1.7.10, `World` of 1.12.2, `World` of Beta,
`LegacyEntityRenderer1122`, `Render1144` and the two 1.14.4 tables (`mc-calls.tsv`, `mc-bridges.tsv`). New: `client/SecondPasses`.
18d6310afb and 03bb4c8ae3 change the two shims; the still-liquid rule of the shims was not touched.

## Client checks owed

- Oven door and stained glass on 1.12.2, 1.7.10 and 1.16.5, each with and without Sodium.
- A creative tab with its own search bar and image on 1.16.5. A mod's projectile with impact particles on 1.16.5.
- Sleeping through the night in a mod's own bed on 1.7.10 and 1.12.2.
- Beta: a dungeon with a pig zombie spawner, a mod's fuel in the game's furnace, a mod's armour taken off by its own callback.

- A modded boat on water, 1.12.2 and 1.14.4 (Biomes O' Plenty): no water inside the hull, and the boat itself still drawn. Each with and without Sodium, and once with a
  shader pack. This is the riskiest of the second round: the order against Sodium's and Iris's own buffers was only reasoned.

## Server checks owed

```checks
check: lanes-b173-small
suite: b173-small
expect: mods_failed == 0

check: lanes-b173-content
suite: b173-content
expect: mods_failed == 0

check: lanes-smoke-1710
suite: smoke-small1710
expect: mods_failed == 0

check: lanes-smoke-1122
suite: smoke-small1122
expect: mods_failed == 0

check: lanes-1144
suite: mc1144
expect: mods_failed == 0

check: lanes-1165
suite: mc1165
expect: mods_failed == 0
```
