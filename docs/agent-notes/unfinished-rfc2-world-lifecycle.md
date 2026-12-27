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

## Static follow-up on `1cc18007c5`

- The generated TSV now includes instance candidates of named or constructed static roots and directly constructed children. Exact field decisions in the hand-reviewed TSV distinguish virtual fields, process registrations, weak indexes, scoped scratch, and world-bound views. `--check` deliberately reports instance candidates that still lack a decision; do not count a lexical hit for `clear` as proof of release.
- Beta's shared client/server-side camera overrides follow the same stop/logout boundaries as the corresponding world slots. The 1.12.2 tile renderer dispatcher keeps its class-to-renderer registrations but drops the frame world, camera entity and local hit result at logout.
- The 1.12.2 modern recipe facades keep their registration identities but drop their last matched world and output at server stop and client logout.
- The 1.7.10 shears and shared break experience retain short event handoffs, not process state. They now use `WorldLocal` for release if a follow-up event never arrives. A cancelled or throwing shears callback also clears its handoff immediately.
- `WorldLocal` still empties every tracked box on stop. A supplier that overlaps the reset may finish its current call but cannot publish into the next generation's box. This does not authorize ended-world work to call `set` later; the stop event still assumes game workers have finished that work.
- That pass was partial: 1,032 candidates, including 165 instance candidates; `--check` reported 128 instance rows without an explicit decision. Candidate counts are not defect counts. Scanner coverage and phase-one unit tests are not evidence from a real client or dedicated server.

## Second static pass on `rfc2-static-lifecycle-audit`

- The scan still reports 1,032 candidates. Field-specific decisions reduced the unresolved list from 128 to 55; `static_state_audit.py --check` returns 1. Review the remaining rows, especially the two replaceable client task queues, the replaceable 1.12 server player list, creative inventory, render-owned views and nested loot/recipe caches. A `clear` hit during ordinary use is not a logout or shutdown guarantee.
- `WorldLocal`'s logout option now empties slots across workers, while guarded writes protect the 1.7.10 and 1.12.2 recipe caches and Beta's read-only entity scope from publishing across reset. An unguarded `set`, or a queued task that only captures a token after waking, is still not protected. The full ThreadLocal and callback inventory remains open.
- Manual inspection outside the report found the 1.16.5 resource facade root and pack-list handoff. Server stop drops the facade; only `serverDataPacks` records the altered packs, and its `finally` clears them. The 1.12.2 asynchronous stop-wait marker now observes the active server weakly.
- The seven requested server suites could not start: local JAR resolution skipped all seven (`ic2classic1710`, `smoke-small1122-modrinth`, `samegen-return1710`, `samegen-return1122`, `owed-seasons-both`, `b173-ee355`, `kubejs1165`). Rerun with the exact test jars. The actual event order (including disconnect vs. integrated server stop and 1.16.5 server reload), client scenarios, dedicated server behavior and retained heap are not yet verified.

## Third static pass on `rfc2-static-lifecycle-audit`

- The two client facades keep their replacement `scheduledTasks` queues installed. The ordinary tick/frame drain still uses the mod's `isEmpty` hook; logout polls and cancels pending futures without running the tasks or calling that hook. This does not revoke work already handed to the host executor, prevent a mod from publishing later, or inspect private fields in a replacement queue.
- The 1.12.2 server facade restores its original `PlayerList` on stop even when no legacy tickables were registered. 1.7.10 logout drops the held-stack pair, particle layers and bound world, and the TESR dispatcher's viewer/world. Registered TESRs receive the world-change callback rather than being unregistered.
- `--check` still returns 1: 1,033 candidates (one added for the default player-list facade), with 34 unresolved, down from 55. The 1.12.2 dispatcher has a `RenderGlobal` singleton path and may have an inactive priority queue and deferred uploads in addition to `mcc$otherQueue`; `stopChunkUpdates` has no shim logout call site. Review cancellation and finish callbacks rather than running uploads as part of a logout fix. `CompiledChunk` tile entities and Beta camera/particle fields also remain open.
- Seven focused JUnit tests and nine Python scanner tests passed. The 1.7.10 IC2Classic and 1.12.2 small smoke suites were skipped again because required jars were missing. No client, dedicated-server event ordering or heap retention verification was performed.

## Fourth static pass on `rfc2-static-lifecycle-audit`

- The two shared creative grids now empty their fixed slots on logout without replacing the inventories. The 1.12.2 `CompiledChunk.DUMMY` sentinel cannot retain tile entities through its list or add method; real compile results stay mutable. The 1.12.2 capability key and creator handle are weak edges; neither disposition makes a claim about the separately retained capability provider or the strong live stack backing.
- `--check` reports 1,033 candidates and 29 unresolved (exit 1). Keep the render dispatcher queues, dynamically retained biome colour cache, loot manager cache, and live stack callback/release paths open pending stronger evidence; do not infer release from a lexical clear.
- The fork's [world-a-then-b run](https://github.com/GoodCarnival386/Legacy-Connector/actions/runs/52138907253) was dispatched against `14ee37808b`, the prior client/stop cleanup. It does not test this pass's creative grid or compiled chunk changes directly, and is not evidence of dedicated server event order.

## Fifth static pass on `rfc2-static-lifecycle-audit`

- The subsequent [world-a-then-b run](https://github.com/GoodCarnival386/Legacy-Connector/actions/runs/52139424662) for `39b7a08ecf` passed: `HELD servers=1 levels=4 of 4 clientLevels=1 legacy1710=7 legacy1122=11`. The final two counts are informational, not assertions that every legacy wrapper was collected. This is an integrated-client scenario, not a dedicated-server ordering test.
- `static_state_audit.py --check` now returns 0 for 1,033 candidates. The final 29 dispositions distinguish registration data and staging queues from caches of a live world. They do not attest to arbitrary fields held by mods or callbacks that violate their completion contract.
- Logout now drops legacy render and UI work, including pending chunk work and uploads, and clears the Beta dispatchers' camera and world. Server stop releases the 1.12.2 loot facade and server-side live inventory slots; client logout releases the client slots. Use a fresh Actions run to validate this revision, not the passing histogram from `39b7a08ecf`.
- Dedicated server stop/restart event order, reload order, Beta rendering, and retention paths not covered by the histogram still need runtime evidence. Local regression suites for the four touched families were attempted but skipped for missing test jars.