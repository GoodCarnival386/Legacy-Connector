# Issue #751 reconciliation after upstream sync (2026-12-27)

## Baseline

The issue branch is at upstream `34c404abec8fa65e1ff7094b3ceab9ea4852aade`, which contains 119 commits after the previous review baseline `5c4c503b32`. The GitHub checklist body is still dated 2026-12-27 and all boxes remain unchecked. This note records what the newer code and Actions actually establish; it does not edit or check boxes on GitHub.

## Evidence newly found in Actions

- **Latest tip, commit `34c404abec`:** Check run [52075749149](https://github.com/KyleBeep/Legacy-Connector/actions/runs/52075749149) passed, including check, NeoForge server smoke test, and packaged jar smoke test. Regression run [52074310311](https://github.com/KyleBeep/Legacy-Connector/actions/runs/52074310311) passed `mc1181`, `smoke-small1201`, `mc1161`, and `mc119`. These are broad health results, not the checklist's specific gameplay acceptance.
- **Real client, commit `165001ceb0`:** [52075057970](https://github.com/KyleBeep/Legacy-Connector/actions/runs/52075057970) passed `create-world1122-buttons`, `journeymap1710-buttons`, and `journeymap1122-buttons`. The retained reports and screenshots show screen/button registration, zoom and click callbacks. This gives targeted evidence for JourneyMap's map controls in both versions and Create New World button interactions; it does not cover map exploration/data display, the other listed client mods, or gameplay with the whole 1.7.10 set.
- **Regression run, commit `5ab4d5d282`:** [52074405775](https://github.com/KyleBeep/Legacy-Connector/actions/runs/52074405775) passed `worldtypes1710-bop`, `mc194`, `mc189`, `smoke-small1122-modrinth`, and `owed-samegen1710`. This supports server world-generation/version behavior only; it is not the #751 village appearance client scenario.
- **`forestry1122-doors`:** [52074572043](https://github.com/KyleBeep/Legacy-Connector/actions/runs/52074572043) passed. It covers Forestry village doors, not the strict whole-village two-launch acceptance by itself.
- **`twoversions1122-plain-names`:** [52073743218](https://github.com/KyleBeep/Legacy-Connector/actions/runs/52073743218) passed. This is a two-version naming/load scenario, not a client rendering or gameplay result for #751.

The latest successful client run did not include Betweenlands, Thermal, the 1.12.2 custom-model target set, ATM9 `targets1201-play`, `village1710-looks`, or the Tinkers' Construct #673 scenarios. A successful job for a different scenario does not close those boxes.

## Relevant new work in the 119 commits

- `3e1b16f39a` / `3ac9127296` added `twoversions1710-world` and the two-version Tinkers' world scenario. It exercises adding the 1.12.2 Tinkers family to an existing 1.7.10 world, saving/reopening it, and removing the newer copy. This is a useful dedicated-server regression definition, but no matching passing run was found in the queried recent Actions. Do not count it as the #673 item-frame or placed Tool Forge client retest.
- `71ac22f76c` added a 1.12.2 registry join-order regression against saved 0.6.2 numbers. The test helps protect old-world identifiers and does not complete a real-world migration gameplay scenario.
- `3e1b16f39a` also fixes 1.12.2 item transforms for named Forge variants and adds a unit test. The change and unit test are not the client evidence requested for custom model rendering; the #673 GUI/item scenarios still need their own passing run.
- The current fixed-seed village evidence remains the issue comment for `samegen-village1122`: three available fixture mods, 373 village buildings/streets and four starts matching. `village1710-looks` is still unrun in the evidence reviewed here.

## Local validation

- `python tools/dev/quick_check.py`: passed on this pass (`quick_check: ok`, 0 changed Java files and 0 tests read against `34c404abec`). The previous pass on this same base reported 156 changed Java files and read 1,695 tests before this documentation-only note was added.
- `git diff --check`: passed.
- `tools/dev/gate.sh`: failed on this Windows checkout. `genNeighbourMappings143`, `genNeighbourMappings146`, and `genNeighbourMappings161` attempted to write missing generated parent directories; then `compileJava` reported missing `build/classes/java/main/.../HandshakeHandler.class`. The gate's `test_tools` stage passed 58 files / 540 tests. This is recorded as a failed gate, not a pass.
- No dedicated server or local client was run in this pass. No local legacy mod jars were available for the checklist's client sets.

## Current disposition of checklist groups

1. **Completed by the newer run evidence:** narrow JourneyMap button/zoom callbacks (1.7.10 and 1.12.2), Create New World button interactions, Forestry 1.12.2 village doors, and the named regression suites above. Keep these claims scoped to their scenario and exact build.
2. **Code or test exists, but acceptance run is missing:** two-version Tinkers world; Tinkers' #673 Tool Forge/item-frame client checks; model reload scenarios; `targets1201-play`; `village1710-looks`.
3. **Still requires target mods and specific client/gameplay checks:** Betweenlands in both versions, Thermal item/duct visuals, AE2/EnderIO/Industrial Foregoing/Extra Utilities 2 model baking and generated sprites, ATM9 pinned client rendering/resource reload, configured machines and portals, Inventory Tweaks sorting, Custom Main Menu buttons, Decocraft models, and performance-stack comparisons.
4. **Historical paperwork:** the December 20 audit is a 115-issue reporter-comment inventory and cannot be globally marked reconciled by later code merges. December 22's owed checks are a list of concrete commands and expectations; each needs a recorded run result. The Tinkers' notes still call out the affected EMI recipe page after `ticfix9`. Keep each evidence tier separate.

## Gap-list follow-up

The old 1.7.10 and 1.12.2 link-gap lists remain snapshots from November. `shim-stubs-reached.md` is the later December 25 source/log comparison: it reports 344/43/156 (1.7.10 members present/empty/not present) and 455/32/52 (1.12.2), with “present” based on source inspection. A newly available 345-log ranking says 12 of the prior 18 reached entries were fixed and identifies several remaining candidates. This is a useful prioritization refresh, not a current full probe against new test-mod corpora.

Side stripping has a documented 1.12.2 fix and is not evidence of a blanket remaining failure. Client-only calls reported by dedicated-server sweeps must be separated from real client failures. Vanilla resource-gap reports also need a fresh probe and a target client check before a missing path is called visibly broken.

The requested corpus probes cannot be refreshed in this checkout: `test-mods*` directories are absent. Do not replace the stale measured counts with guessed values.
