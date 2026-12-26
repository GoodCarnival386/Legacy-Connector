# Worker xold, 2026-12-25

Took over `nlanes2` (its note, `worker-nlanes2-2026-12-23.md`, still holds its own owed checks) and worked on #721, #312, #310, #293, #665, #725,
#742 and #747. Offline compile, unit tests and `quick_check.py` only: nothing here ran in a game.

## Left open

- #293: why a click on a fluid in a legacy JEI page does nothing is not found; the log now says what became of the key or click. Needed: a
  bundle with that line, or the result of `thermal1710-jei-tank`.
- #747: the jar is not obtainable. The log has no error of the mod; 123 items, 45 blocks but only 3 entities are registered and `/locate` finds
  none of five structures. Needed: the jar, or the list of missing mobs and a screenshot of the names.
- #742, 1 to 3 (respawn, villagers, potions): the attachments hold nothing about them; `latest.log` is needed. The same attachments show
  a gap nobody has taken: 1.12.2 `FMLCommonHandler.getClientToServerNetworkManager()` is missing from the shim, so Mo' Creatures' packets fail.
- #310, Portal Gun 1.4.7: the stop in init is solved (it asked GL for a sheet's size on the loader thread, `BoundTextureSize`). Firing, portals and
  grabbing were followed in the translated code only. Its sounds came from a server that answers 404 now, so it is silent unless
  `resources/portalgun` of an old instance is copied. It draws no picture through a portal: the 1.4.7 mod itself fills it with the fog colour.
- On 1.12.2 a coremod container's `registerBus` is never called; Beta's `ModLoader.addOverride` takes a new tile per call.

## Server checks owed

```checks
check: xold-old147a
suite: old147a
control-log: Loading \d+ legacy mod

check: xold-old147b
suite: old147b
control-log: Loading \d+ legacy mod

check: xold-redpower147
suite: redpower147
control-log: Loading \d+ legacy mod

check: xold-forestry147
suite: fam147forestry
control-log: Loading \d+ legacy mod

check: xold-mc1112
suite: mc1112
control-log: Loading \d+ legacy mod

check: xold-mekanism1122
suite: mekanism1122
control-log: Loading \d+ legacy mod
```

On a client: `redpower147-frame-chest` (new), `draw310-redpower-frame`, `rp125-covers`, `forestry147-jei`, `draw66-152-234-thaumcraft`,
`draw75-84-thaumcraft`, `draw348-thaumonomicon`, `sync1122-client`, `thermal1710-jei-tank` (extended).
