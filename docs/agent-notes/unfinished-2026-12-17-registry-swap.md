# Resolved: a mod block replaced by a subclass instance through the registry tables (1.7.10)

**Status (2026-12-17): done.** `ObjectIntIdentityMap` has live `field_148749_a` / `field_148748_b`, `RegistryNamespaced` a live `field_148758_b`; a write that
puts a new object at an occupied id or name goes to `RegistryNamespaced.recordSwap`, then `VanillaReplacement.adopt`, which for two mod blocks calls
`BlockBridge.adoptModBlock`. When the replacement is an unregistered instance of the original's class, every core running the original is rebound
(`LegacyBlockCore.rebind`: `legacy` and the class flags, cached shapes dropped) and the bridge tables point at it. Any other swap stays a name/id alias
and logs a warning. Server-tested: the original block's slot runs the replacement, and a placed block gets the replacement's tile entity. Not tested in a
game client. Kept below: the analysis that led to it.

Found 2026-12-17 on a server run with Thaumcraft 4, an add-on that extends its aura nodes, TC4 Tweaks and Thaumic Tinkerer (issues 654 and 655).

## What the add-on does

In preInit it replaces another mod's registered block with an instance of a subclass, by editing the 1.7.10 registry internals:

- `ObjectIntIdentityMap.field_148749_a` (`IdentityHashMap`, object to id): put the new block under the old id, then remove the old block;
- `ObjectIntIdentityMap.field_148748_b` (`List`, id to object): set the old id to the new block;
- `RegistryNamespaced.field_148758_b` (the inverse view of `registryObjects`, object to name, a `BiMap`): `forcePut(newBlock, oldName)`;
- the item block's block field and the other mod's static field (`ConfigBlocks.blockAiry`) now point at the new block.

## What happens now

The shim has neither `ObjectIntIdentityMap` field nor `field_148758_b`: the synthesized getter answers null, and the add-on's own try/catch prints the NullPointerException
and moves on. The swap is skipped, so the other mod's original block stays in charge. Everything else loads. The add-on's extra node types are lost.

## Why it is not fixed yet

Adding the three tables is easy (live views like `RegistryNamespaced.LiveMap`, with writes going to `REPLACED_BY`). It is not enough on its own, and doing only that makes
things worse: the static field then holds a block with no modern block of its own, so the other mod's world generation places a block the layer cannot map.

A correct fix has to make the modern block run the replacement:

1. `LegacyBlockCore.legacy` is final, and about 30 final flags (`customHarvest`, `ownRaycast`, `dynamicBounds`, ...) are computed from the legacy class in the constructor.
   They would need recomputing from the replacement's class (or the swap is allowed only when the replacement overrides nothing the original does not).
2. Every core holding the original has to switch: the base, flattened members and deepslate twins (keep a registry of cores per legacy block).
3. `BlockBridge`: `NAMES`, `BY_NAME`, `IDS`, `BY_ID`, `MODERN_WRAPPERS`, `PER_STATE_BLOCKS`, the perf slot cache (as `adoptVanilla` does), plus `replacement.mcc$modern`.
4. The item block keeps its modern item and points at the replacement.

Only for a replacement that is an instance of the original's class; any other swap stays as it is now.

Not tested in a game client: everything above comes from the server log and the add-on's bytecode.
