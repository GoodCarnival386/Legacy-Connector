# nfork: review and merge of maxgamer134's all-lanes up to 521ff4f1ff (2026-12-22)

35 commits since ea8a589c72 and his merge of master, read whole. Nothing unsafe (no process start, network, build script, workflow or binary). Not run on a server or client here.

Double solutions looked for:
- 1.12.2 enchantment getters: the same commit (0909c5aa8f, #717) on both sides, one copy.
- Item data: his `core/itemdata` replaces `FireworkTags`, `Brewing1710.syncCustomEffects`, the written book sync and the 1.12.2 display, book and
  potion copies; none of the old calls is left. Attribute modifiers apply once: the item's own are only asked for while the stack has none.
- 1.16.5 features and biome sources: act only when a mod writes through the 1.16 accessor or its mixin reached the stand-in.
- `KnownPackEntries1201` extends our containment; `DeferredGenWrites` is one queue, now also read by 1.7.10.

Changed in the merge:
- `CoremodScanNotes.missing`: with Forge's jar there and Minecraft's missing, every offline start translated the whole set again (the scan notes both
  as missing without looking for Forge's, the retry found Forge's). Now nothing is repeated until Minecraft's jar is there.
- The loading warning about missing coremod changes is shown only while `coremods.downloadVanilla` is on (off is the user's choice; the log still says it).
- `NativeSuccessorApis1122`: a jar without content runs beside its native build only when another 1.12.2 mod requires it. Without that rule a map,
  key binding or tooltip mod whose port is installed ran twice.

Left as they are (small):
- An offline start looks for the missing original jars again: up to a connect timeout of 10 s per file where packets are dropped.
- `BlockFaceCoremodHookMixin`, `SodiumOcclusionSideMixin`: `@WrapMethod` costs an argument array per face test even when no coremod listed a hook.
- `SoftLink1201Runtime.initFailed`/`hookFailed` warn in the game log but add no line to the compatibility report.
- `NativeOverwrites1201`: a mixin of several classes that loses a hook entirely also loses the report notes of its other dropped hooks on that class.
- `RecipeCompat.parsingRecipeFile` also skips (and logs) a modern mod's recipe that fails with a LinkageError, where the data load failed before.

Same defect in other versions, not checked or open:
- Item data tags: done for 1.4.7 to 1.12.2; Beta not checked.
- 1.12.2 code that looks at a 1.7.10 tile without a capability (the reverse of `TileEntityBridge.otherVersionView`): not checked.
- 1.12.2 side-rendered coremod hooks with a culling mod that decides the face itself: not checked.
- End biome source of 1.14.4/1.15.2 mixins (another shape than 1.16's): not checked.
- `TagAppender` constructor invoker of 1.19.2 mods: not checked.

## Server checks owed

Client scenarios, need a window (lead): `tools/dev/verify-client.sh thermal1122-fam` (never run in its corrected form), `endergetic1165-end`,
`byg1165-generators` (Oh The Biomes You'll Go 1.3.5 for 1.16.5) and
`aether1122-waiting-chest` (`SEARCH_EXTRA=<checkout>/test-mods-audit/1.12.2`). `mod-enchantment-levels-1122.js` is owed in
`worker-nench-2026-12-22.md` already. The command below replaces `run-subtest/world`.

```checks
check: item-data-round
command: rm -rf run-subtest/world; export LIBS=lib; tools/dev/run-server-script.sh item-data-round 200 100 && tools/dev/run-server-script.sh item-data-round 200 100
expect-log: PHASE 2 \(loaded\)
reject-log: \bBAD\b
control-log: PHASE 1 \(round\)
```
