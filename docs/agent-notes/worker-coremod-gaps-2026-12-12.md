# Coremod gaps worker, 2026-12-12

Branch commits (see git log): player swap slots, entity swap generalisation (1.12.2), Galacticraft 1.12.2 places (gravity living key, rain, helmet damage),
1.7.10 item ray trace place, coremod loader (notch stubs, exit request recorded).

What was stale in the state files (checked against the code before working): the 1.7.10 travel hooks, `World.func_72856_b`, `Entity.func_70070_b`, RotaryCraft's
furnace, INpureCore's logger and the per-version scan filter were all done already; `coremod-sites-1710.md` has a "Round 6" section with what was and was not
done.

Not done and why:
- Server half of the sky-light brightness lookups (Fisk `getSkyBlockTypeBrightness`): client hook class, the modern query is an interface default method.
- CoFH `Container.mergeItemStack`: engine fix (the modern menu does it natively).
- CodeChickenCore/NEI transformers without a CCL jar: needs CCL's `asm` package (see coremod-structural-additions.md).
- Player swap: 1.7.10 `isClientWorld` (shim answers the opposite of the legacy method), 1.12.2 `clonePlayer`/`setPortal` (no local override).
- Non-player swaps: 1.7.10 (no entity type to legacy class table); mobs' hurt and ride (subclass overrides would run their remainder twice).

Design notes: `PlayerSwapRuntime.pending` hands the modern arguments of a dispatch to the shim's super call (portal); `ClassSwaps.NON_PLAYER` keeps the entity
handlers dormant unless a swap names a non-player class.
