# Worker notes #519 Alex's Caves 2.0.2 + Citadel, 2026-12-13

Retest by the reporter (nightly 0.5.7-nightly.421): "impossible to enter the world", crash `NoSuchMethodError ... EventPosePlayerHand.getResult()` in
`ClientEvents.onPoseHand`. Attachments in `test-mods-issues/519/retest-2026-12-13/` (main checkout, untrusted).

- The reporter had BOTH `citadel-2.6.3-1.20.1.jar` and native `citadel-2.7.1-1.21.1.jar` installed. The log also has 300+ `NoSuchMethodError:
  BlockItemWithSupplier.<init>(DeferredHolder, Item$Properties)` at registration (items fell back to stand-ins).
- Cause 1: `StandIns.declaredModIds`/`dependencyIds` compared the table header `[[mods]] #mandatory` (the template mods.toml, which Citadel 2.7.1 ships as is)
  to `[[mods]]` and found no mod id. `LibraryBridges.installedModernIds()` was therefore empty, so `SideBySidePlanner` and the native-library logic
  saw no native Citadel: the 1.20.1 Citadel became a "fallback library" (`Mc1201Tables.fallbackRoots`), which switches the `lib-calls.tsv` rows off for the
  callers (they link "their own API"), while the old modern-clash relocation moved that copy away. Net: Alex's Caves called the native classes with 1.20.1
  descriptors (BlockItemWithSupplier, EventPosePlayerHand.getResult). Fix: `StandIns.tableHeader` strips comments (test `StandInsTest`).
- Cause 2 (found by the repro after fix 1): with the id seen, the planner ran Citadel side by side (`libraries.tsv` flag `sideBySide`). Both copies mix into
  `LivingEntity` and define the same synched-data ids: the server crashed on creating a player (`Duplicate id value for 20!`,
  `citadel_registerData_l1201` -> `MiscCompat.define`). Citadel has mixins and entity data, so a second copy is not possible. Fix: Citadel is bridged
  to the native build (flag removed); the `lib-calls.tsv` rows then apply (BlockItemWithSupplier, EventPosePlayerHand/EventGetOutlineColor TriState).
  The legacy 1.20.1 Citadel jar is then not loaded at all (native build serves it). Tests that used Citadel as the sideBySide example now use the include switch.
- The reporter's theory (Alex's Caves needs Citadel for 1.20.1) is wrong for this layer: native 2.7.1 alone works (earlier worker runs, 1500 ticks); the
  1.20.1 copy is not needed and is ignored while the native one is installed.
- Not tested: any client (the crash itself is client-only, `onPoseHand` runs when a hand is rendered). Offline the call is now rewritten to
  `CitadelCompat.getResult`, which reads the TriState reflectively.
