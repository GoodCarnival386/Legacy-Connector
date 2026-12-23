# Worker ncopy, 2026-12-22: 1.12.2 shim gaps (branch b21-ncopy, on batch20)

Worklists `shim-gaps-1122-missing.md` and `shim-gaps-1122-stubs.md` (2026-11-03) checked against the shim and the newest probe data. The
"missing" list has nothing left for the layer (what is open belongs to other mods). The top of the stub list was already done.

Verified: changed files compile with plain javac; `ShimGaps1122Test` (CraftTweaker liquids, border listeners, a WorldInfo without a level) passes.
No Gradle gate, no server, no game client: everything below is untested in a game.

| Fix | Lanes |
| --- | --- |
| A script's liquid reaches 1.12.2 `mods.*` handlers (`ShimArgs` refused it); `CraftTweakerMC` liquid, ingredient, block and match conversions | 1.7.10: `getLiquidStack` and the script side exist |
| `RightClickEmpty` / `LeftClickEmpty` were never posted; `ForgeHooks.onEmptyClick`, `onEmptyLeftClick` | 1.7.10 has right click, and no left event existed; 1.8.9: `Action.OTHER` for what it did not report |
| World border: listeners, `World.worldBorder`, `WorldInfo` setters and level.dat keys | 1.7.10 and older: no border |
| `GuiContainer.updateDragSplitting`, drag kind and remnant | 1.7.10: open |
| `VanillaInventoryCodeHooks.extractHook`, `FMLEventChannel.sendToAllTracking` | not in 1.7.10 |
| `LivingPackSizeEvent` | 1.7.10: open |
| `MinecraftServer` difficulty, monsters, game mode, world name, profiles; `WorldSummary` game type and version | 1.7.10: partly open |
| Chat hooks of `ForgeEventFactory`, `getDamageModel`, `GameSettings` skin layers, `ModelHumanoidHead` | 1.7.10: `onClientChat` open |

1.11.2 to 1.8.9 run on this shim and get all of it. The in-place lanes (1.13.2 to 1.20.1) and Beta were not checked.

## For the 1.7.10 agent

Absent by name in the 1.7.10 shim: `GuiContainer` drag remnant (`updateDragSplitting`, `field_146996_I`), `LivingPackSizeEvent`,
`ForgeEventFactory.onClientChat`, `MinecraftServer.allowSpawnMonsters`, `getOnlinePlayerProfiles`, `func_147135_j` (difficulty) and
`func_147139_a` (set difficulty). Only searched, not checked against what mods use.

## For the 1.8.9 agent

`Redirects189.interactAction` and `PlayerInteractEvent.Action` changed here (`OTHER`): possible merge conflict with b21-n189.

## Server and client checks owed

- Client: swing at air with a mod weapon that acts on it; drag a stack over slots in a mod container; toggle a skin layer from a mod.
- Server: a CraftTweaker script giving a liquid to a mod's machine; a mod's border listener.

## Still open (2 mods or fewer unless noted)

`ModelDragonHead`, `RenderGlobal.cloudTickCounter` (3) and entity counters, `CPacketUseEntity` and other packets, `ItemEgg`, `B3DLoader`,
`IClip`/`IJointClip`, `KeyBindingMap.map`, `FMLConfigGuiFactory`, `GuiOldSaveLoadConfirm`, `ModContainer.getSigningCertificate`,
`NetworkDispatcher.get`, `AccessTransformer` (5, coremods), `RenderArmEvent`, LAN server list classes.
