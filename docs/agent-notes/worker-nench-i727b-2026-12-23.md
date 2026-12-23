# Worker nench, PortalMod 1.3.2 (1.16.5), second report of #727 (2026-12-23)

Branch `b21-i727b`. Coding only: no Gradle, server or client was run.

## Chunk build failed (AntlineBlock.getShape casts the getter to Level)

- 1.16.5 did not avoid the cast by its cache: the antline does not occlude (`noCollission`), so its shapes are not cached and vanilla would ask with the
  render region too. The game's renderer (1.16.5 and 1.21.1) calls `Block.shouldRenderFace` only for a side whose model has quads that may be culled.
  Sodium's `BlockOcclusionCache.shouldDrawSide` is asked for all six sides of every block before the quads are read (stack of the report).
- Fix: `ShapeGuard1201.fallback` (every in-place version, 1.13.2 to 1.20.1). A shape method that throws when asked with a renderer's view
  (`BlockAndTintGetter` that is no `LevelReader`) answers the empty shape: no side is culled. In a level or a generation region the exception goes on.
- Outline: `getShape` with the client level and the player's context has no fault in the code; the mod has no highlight handler. Not seen in a client.

## Multi-blocks cannot be placed

- All of them ask `ModUtil.canPlaceAt`: `... pos.getY() < level.getMaxBuildHeight() && pos.getY() >= 0`. The reporter's world is flat (surface y -60).
- Fix: loader `PosHeightChecks` (1.13.2 to 1.17.1 with `v1_16_5/migrate/BuildHeight1165`, 1.8.9 to 1.12.2 with `v1_12_2/bridge/BuildHeight1122`).
  Rules in the class comment and in `docs/wiki/World-Generation.md`. 1.7.10 has had `BuildHeightRewriter` for its `(world, x, y, z)` methods.
- Survey of the pass over local jars: 1.16.5 (45 files) 8 checks and 3 in the structure mods, 1.17.1 2, 1.12.2 (233 files) 198, mostly falling blocks,
  grass spread, path finding and generators. None looked like an offset by its method name; the methods were not read one by one.
- Not covered: a height copied to a local first (`int y = pos.getY(); if (y < 0)`).

## To run

Scenario `portalmod1165-place` (group `new`; Sodium, Iris, ImmediatelyFast).
