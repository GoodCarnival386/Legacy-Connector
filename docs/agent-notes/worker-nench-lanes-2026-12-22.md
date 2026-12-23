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
| 842cda35ca | half see-through texels: ee1df986db and 46616e349f both ran for one block and hid its opaque texels without Sodium | 1.8.9 to 1.12.2; with Sodium also 1.7.2, 1.7.10, 1.13.2 to 1.16.5 | unit |
| 5d8789564f | a projectile's last tick on the client (bf551fd9a6) | 1.13.2 to 1.16.5 (1.13.2 by analogy) | unit, version rule only |
| 18d6310afb | `updateAllPlayersSleepingFlag`, `Chunk.addEntity` (ncopy's audit) | first: 1.7.10 and 1.12.2 families; second: 1.12.2 family | compiled only |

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
| `Chunk.addEntity` | 1.7.10 family | spawns already |
| b7065956f6 fluid tags | 1.7.10, 1.12.2 | `FluidStack.tag` is a live field |
| `cloudTickCounter` | 1.12.2 | has it |
| tab look | 1.20.1 | own builder |
| f83d70915f `renderBg` | 1.16.5 | no such row left in its table |
| 819b5ffc62 far clicks | 1.13.2 | covered by `FarClicks` on b21-n1144 and b21-n1152 (not on this branch) |

## Found, not fixed

- Beta: an entity a screen draws that was never spawned is not drawn (`ClientGuiB173.entity`; dee56b260c, bf8542d270).
- Beta: `WorldRenderer` has no `ticks`, `renderClouds`, `renderSky`; `PlayerEntity` has no `openCraftingScreen`, `openFurnaceScreen`, `openDispenserScreen`,
  `openEditSignScreen`, `spawnItem`, `dropSelectedItem`; no chat packet class (0429db044e); `TextRenderer` has no width array (abb752b532).
- Beta: the positional `getLightValue(view, x, y, z)` exists, but nothing asks a mod's override (from the note of #714, not looked at again).
- 1.7.10: `Render.shadowSize` changes (718db90247); no mod known.

## Still not checked

These were read in the messages only, or not at all. Rows marked "inherits" get the 1.14.4 rows through the chain; nobody has looked whether they match 1.13.2's shapes.

| Defect | Lanes |
|---|---|
| 941cefb66b, 75e8e57e8e, b0c97ea4b1, f7f60d842b, b1d29774f9, eef0b4cd29, d79c2402cd | 1.13.2 (inherits) |
| 03976a2513 static `getPathNodeType` | 1.11.2: a search of the 19 local jars for `func_189553_b` and `func_186330_a` found nothing; whether the method is static there is unknown |
| 87502be0a9 / 5bd3c2a502 version detection | 1.16.5 and newer / 1.13.2 |
| 916aa71d22 `Fluid.animateTick` | 1.13.2: no row with that name in its table or 1.14.4's; older lanes |
| 39eef63a12 advancements from JSON | 1.12.2 and older; 1.14.4 and 1.15.2 are open by its own message |
| ef6fec740f, 2166bab944 | 1.12.2 and older |
| 5c460a689a layers at client setup | 1.7.10, 1.12.2 |
| 2d72ad726e spawn switches | 1.14.4; Beta has `World.allowSpawning`, whether it reaches the server was not followed |
| 36e0793fc4 tier tag identity; dd54daf22f climate edits | 1.14.4, 1.15.2 |
| 0058900fb0 projectile owner null | 1.18.2 to 1.20.1 |
| 36dcedbcfb own enchanting table | 1.14.4 to 1.20.1 |
| ce0f9448be library signatures; 610ab0216d repeated methods | 1.14.4 to 1.20.1; the second also Beta |
| 4aa39a2aa3 | 1.14.4 with its own jars |
| 451915447f stubs | 1.12.2 family |
| d971d88d2b texture of a dropped file | 1.12.2, Beta |
| 9db69f9112 HUD rows; fc2cc99ffa; 6a27cfbb5b | in-place lanes other than 1.16.5 |
| eaa289c250 old hook shapes | 1.7.10, Beta, in-place |
| 0be20f662f held item | in-place |
| 64377e657f statistics; a2e5f3f570 food | Beta |
| 47db5f4f5b (offline check only) | 1.20.1 family |
| 19796dc8f8, 2708401869 | all lanes but 1.0 to 1.3.2 |
| #633 dimension change with a teleporter | 1.13.2, Beta |
| larger click boxes and outlines (nmalis) | 1.14.4 to 1.20.1 |
| item data tags; item views; states before `Blocks` (nfork) | Beta |
| armour hooks, armour offsets, sprite dependencies (nfork, n189) | 1.13.2 to 1.15.2. Read in Mojang's mappings: 1.16.5 `renderArmorPiece` has (pose, buffers, entity, slot, light, model); 1.15.2 and 1.14.4 have other shapes in `AbstractArmorLayer` |

## Shared files, for the merge

`Tabs1192` (1.13.2 to 1.19.2), `LateProjectileRemoval`, `FaintCutout`, `HalfCutOutBlocks1122`, `RenderGlobal` and `World` of 1.7.10, `World` and `Chunk` of 1.12.2.
18d6310afb and 03bb4c8ae3 change the two shims; the still-liquid rule of the shims was not touched.

## Client checks owed

- Oven door and stained glass on 1.12.2, 1.7.10 and 1.16.5, each with and without Sodium.
- A creative tab with its own search bar and image on 1.16.5. A mod's projectile with impact particles on 1.16.5.
- Sleeping through the night in a mod's own bed on 1.7.10 and 1.12.2.
- Beta: a dungeon with a pig zombie spawner, a mod's fuel in the game's furnace, a mod's armour taken off by its own callback.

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

check: lanes-1165
suite: mc1165
expect: mods_failed == 0
```
