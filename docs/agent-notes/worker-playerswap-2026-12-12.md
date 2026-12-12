# Player class swap (#336), worker notes 2026-12-12

Built: record class swaps at the coremod scan (`CoremodClassSwaps`, `coremod-swaps-<mc>.txt`), replay them for players on 1.7.10 and 1.12.2
(`core/swap`, `PlayerSwaps1710/1122`, seven `PlayerSwap*Mixin`), removed `GalacticraftPlayerHooks1122`.

Probe findings on Galacticraft: (1) the scan flagged 3,310 classes because the transformer rewrites every class through ASM: now compared by structure;
(2) no hooks were found because the stand-in `FMLDeobfuscatingRemapper.unmap` was the identity, so the transformer's name table held SRG names, and its
"deobfuscated" flag (vanilla class bytes visible) is false: now `unmap` returns the obfuscated names. Runtime recording had the same problem, so
Galacticraft's static hooks were never recorded or replayed before.

Not done / ideas
- Client slots (LocalPlayer, RemotePlayer mixins) are untested in a client.
- "No place" overrides: isServerWorld, getEyeHeight, getBedOrientationInDegrees, getLocationCape, getBrightnessForRender (1.12.2); clonePlayer, setInPortal (1.7.10).
- Other recorded Galacticraft hooks (camera, fog/sky colours, footprints renderer, armor damage) are listed in `tools/dev/agent-tasks/coremod-sites-1122.md`.
- Entities other than players are not swapped (same mechanism, no slots written).
- The transformer's own "did not complete injection" ERROR lines appear in the log during the scan (it checks per-class counts; the scan shows it only some classes). Harmless.
