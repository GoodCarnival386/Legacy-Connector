# RFC 2 lifecycle audit follow-up (#744)

## Ownership decisions

- Process registrations survive the world: built-in attributes and effects, biome placement keys and weights, and the empty-hand bootstrap callback. The callback does not capture a player or level. See `tools/dev/agent-tasks/static-state-reviewed.tsv` for the individual decisions.
- Dynamic biome registries and the identity index are cleared on both shutdown and client logout. Biome colour listeners remain registered.
- Both legacy structure bridges keep their registration keys and generator identities. On server stop they release the world, structure data and starts owned by the shim, including state left by the legacy placement path. They do not mutate custom fields on a mod's subclass. The registration lock is released before taking a generator's monitor.
- Client-only caches that previously waited for another render, tick or tooltip now clear explicitly on logout. In particular, Beta network epochs/session numbers are not reset to their previous values on logout.
- Worker-thread world values already managed by `WorldLocal` are dropped from every thread's box; generation counters alone would not unroot objects from idle threads. Scoped scratch locals remain allowed to survive as empty slots and must restore/remove their value in `finally`.

## Evidence and limits

The earlier same-commit baseline (`2c6068f968`) passed the [gate and smoke tests](https://github.com/KyleBeep/Legacy-Connector/actions/runs/51964811158), [five core regression suites](https://github.com/KyleBeep/Legacy-Connector/actions/runs/51966155406) and [four client scenarios](https://github.com/KyleBeep/Legacy-Connector/actions/runs/51967633854), including `HELD servers=1 levels=4 of 4 clientLevels=1`. Those runs are not evidence for the code in this follow-up.

For the follow-up revision, rerun `world-a-then-b`, `save-reload-1710`, `save-reload-1122` and `unidict1122-villager-trades` and record the new `HELD` line. Also retest the Beta client: enter a world, exercise the portal overlay, HUD and player inventory/presentation, disconnect and rejoin in the same JVM. The core server suites are `ic2classic1710`, `smoke-small1122-modrinth`, `samegen-return1710`, `samegen-return1122`, `owed-seasons-both`; `b173-ee355` covers an additional Beta server regression but not the Beta UI.

The static scanner is heuristic: it does not prove the lifetime of all instance fields behind singletons, and a row marked `cleared` can still need manual inspection of its lifecycle. The audit does not cover arbitrary mod-owned references, all client/resource-pack combinations, long-running leak checks, or a full histogram/heap dump. Do not infer these from a passing `HELD` assertion or close #744 as a whole on the strength of this follow-up alone.