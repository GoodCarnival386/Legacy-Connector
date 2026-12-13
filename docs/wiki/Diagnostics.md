# Diagnostics

Back to [Home](Home.md). What a reporter can attach, and what it tells a developer without a play test. (This page was started by the runtime-diagnostics work; the offline loader audits have their own section if that work has landed; this page holds the runtime side.)

What a reporter attaches: the bundle zip from `/legacyconnector report` (see [Troubleshooting](Troubleshooting.md), "Reporting"), and for "X looks or behaves wrong" the probe file and screenshot (below). A developer reads a bundle with

```
python tools/dev/triage_bundle.py legacyconnector-bundle-<time>.zip [--top 12]
```

which prints the legacy mods ranked by a score (swallowed failures, stub hits, dropped writes, empty renders, missing models) with the entries that made it and the first stack of each swallowed failure, then the runtime problems and the probe files.

## The ledgers

A ledger is a table keyed by (category, mod, key) with a count, the first occurrence's message and short stack, and the legacy mod it is attributed to. They are the one class `core/degraded/Degraded` (the older "Degraded behaviour" summary uses the same table): bounded (200 keys per mod and category, 1024 mods), thread safe, never throwing into game code, and cheap on the hot path: a repeated key costs two map lookups and an atomic add; the message and the stack are built on the first occurrence only. They are written to

- `logs/legacyconnector-degraded.txt` (full, with the stacks), rewritten when a server has started, at the title screen, on joining a world, on `/legacyconnector report` and at exit (a crash exits through the same hook);
- the "Runtime diagnostics ledgers" section of `logs/legacyconnector-report.txt` (the top 8 keys per heading, before the "Runtime problems" section), so the file reporters already attach carries them;
- the bundle zip (both files).

`latest.log` gets at most 3 lines per ledger heading ("[stub_hit] mod: ... [further stub_hit entries only in legacyconnector-degraded.txt]"); the swallowed-failure ledger adds no log line (the site that swallowed the failure logs its own throttled one).

Switches (config keys in `config/legacyconnector.properties`, default on): `diag.ledgers` (all), `diag.swallowed`, `diag.census`, `diag.worldgen`, `diag.render`; see [Diagnostic switches](Diagnostic-Switches.md).

### 1. Swallowed failures (`diag.swallowed`)

Heading "exception swallowed by the layer". `Ledgers.swallowed(site, legacyObjectOrClass, throwable)` is called where the layer catches, throttles and goes on: legacy tile entity ticks (1.7.10, 1.12.2, Beta 1.7.3), hosted entity ticks and Beta mob ticks, legacy event handlers (the reflective event bus, 1.12.2 event posts, client events, 1.7.10 HUD handlers), item renderers, 1.12.2 render errors (about 100 call sites through `RenderErrors1122`), world generators (1.7.10 catch-all, 1.12.2 `runOne`, the generator feature and its shifted pass), structure recording, recipe conversion (1.7.10, 1.12.2 including furnace), legacy network message handlers, shader draw failures. Key: site, legacy class, exception class and first frame; the entry keeps the exception text and the first 8 frames. To add a site: one call in the existing catch block.

### 2. Runtime stub and miss census (`diag.census`)

Headings "call reached a stub or default return of the legacy API" (every synthesized method calls `Synth.stub`), "reflection lookup by name that found nothing" (`ReflectionHelper`/`ObfuscationReflectionHelper` of 1.7.10 and 1.12.2: fields, methods), "legacy class lookup by name of an absent class" (`ReflectionHelper.getClass`, `LaunchClassLoader.findClass`), "lookup of an absent block, item, entity, sound, fluid or ore name" (`GameRegistry.findBlock/findItem`, `Block.getBlockFromName`, `EntityList.createEntityByName`, `OreDictionary.getOres` that is empty), "legacy network packet dropped" (unknown channel, no handler for a discriminator), and "legacy event with subscribers that the layer never posted" (derived at write time: handlers whose event class, or a subclass, was never posted on any legacy bus in the session; the count is the number of handlers).

These call sites can be hot, so the calling mod is not read from the stack on every call: every call is counted exactly per key, and at the 1st, 2nd, 4th, 8th ... and every 65536th call the stack is read and the calls since the last sample are charged to the calling mod. A key hit by several mods is therefore attributed approximately; the total is exact. At most 3000 keys per heading are tracked (names looked up and absent can be thousands); more are counted under one overflow key. Direct `Class.forName` calls of a mod are not seen (the loader's offline audits cover constant lookups).

### 3. World generation and spawn audit (`diag.worldgen`)

`core/worldgen/GenAudit`: each run of a legacy generator for a chunk (the generator feature, its shifted deep pass, the 1.7.10 catch-all, 1.12.2 `runOne`) counts, per generator class, dimension and outcome, in a per-thread array (one increment per write) that is added to the ledger once per run:

- "block writes applied, deferred or dropped": applied, air applied, deferred until the chunk loads (written past the region), dropped outside the region, outside the deep pass band, ore split between the normal and the deep pass, into a modern structure, write refused or block already there;
- "tile entities attached or lost": attached, deferred (stand-in past the region), lost;
- "entities spawned or rejected" during generation;
- "generators and structures registered and run": per generator "ran" per dimension, and "registered but NEVER RAN this session" for those registered in the generated pack that no chunk ran.

A generator that ran with no applied writes, or with its writes dropped, is the defect. The entity spawn audit per legacy entity type (attempts and rejections by rule) has its heading ("entity spawn attempts and rejections by rule") but no call site yet: see "What is left".

### 4. Render audit (client; `diag.render`)

`core/degraded/RenderAudit`: each legacy renderer class (entity, tile entity, item; 1.7.10 and the 1.12.2 tile entity renderer) is sampled on its first 5 calls: the quads and lines it emitted (`RenderContext.quadCount` before and after) and the texture bound. Entries: "<kind> renderer <class> sampled calls", "... drew nothing" (a call that emitted no quad: the renderer drew nothing), "... drew with texture missingno or none". Also "baked model with no quads or a missing texture" (ISBRH block handlers that bake no quads), and "legacy shader program problem" (compile and link failures, a draw failure, and uniforms the mod sets that do not exist after translation, location -1). Legacy GL calls the GL shim ignores are the older "GL call not emulated" heading (`GlNotes`). Cost after the samples: a `ClassValue` read and an atomic read per renderer call.

## The probe

`/legacyconnector probe` (same permission as the report command: the single-player owner, or an operator), or the key binding **F7** on the client (Options, Controls, Misc; it runs the command and saves a screenshot to `screenshots/legacyconnector-probe-<time>.png`). It writes `logs/legacyconnector-probe-<n>.txt` about what the player looks at (up to 16 blocks) and holds:

- block: registry id, state, modern class chain, the legacy block class chain with its mod and API version (through the adapter's `legacy()`), 1.7.10 metadata, light, hardness; tile entity: type, class chain, legacy tile class, NBT (3000 characters); on the client side (integrated server) the baked model class, the quad count per side, render types and the particle sprite, with a "THE MODEL HAS NO QUADS" line;
- entity: type, class chain, the legacy entity view (1.7.10 or 1.12.2) with its mod, position, health, attributes, AI goals and target goals with priorities and running state, navigation, NBT, non-default synched data, the entity renderer class;
- held item: registry id, class chain, legacy item class and mod, damage, components, the advanced tooltip lines;
- the ledger entries that grew in the last minute or so (a daemon thread takes a count snapshot every 30 s and the probe compares against the oldest of the last three).

The bundle command includes the newest probe text files (the screenshot is a PNG and not part of the zip: attach it to the issue by hand). Paths in the files are redacted by the bundle as for the logs; the probe itself writes no user names, absolute paths or server addresses.

## A real report (OreSpawn 1.7.10, headless server self test)

```
  OreSpawn
    exception swallowed by the layer (count, first stack): 1 distinct, 100 time(s)
      1.7.10 entity tick on the server of danger.orespawn.UltimateFishHook: java.lang.NullPointerException at danger.orespawn.UltimateFishHook.onUpdate(UltimateFishHook.java:227) x100
          java.lang.NullPointerException: Cannot invoke "...EntityPlayer.getCurrentEquippedItem()" because "this.angler" is null
            at danger.orespawn.UltimateFishHook.onUpdate(UltimateFishHook.java:227)
            at org.kylepitcock.legacyconnector.v1_7_10.entity.LegacyEntityHost.tick(LegacyEntityHost.java:105)
    world generation: block writes applied, deferred or dropped: 16 distinct, 188214 time(s)
      danger.orespawn.OreSpawnWorld [minecraft:overworld] block dropped: ore split between normal and deep pass x110118
      danger.orespawn.OreSpawnWorld [orespawn:ore_spawn] block applied x19255
      danger.orespawn.OreSpawnWorld [orespawn:ore_spawn] block deferred until its chunk loads (past the region) x462
      danger.orespawn.OreSpawnWorld [minecraft:overworld] block dropped: into a modern structure x150
    world generation: generators and structures registered and run: 8 distinct, 1319 time(s)
      danger.orespawn.OreSpawnWorld [minecraft:overworld] ran x1024
```

`python tools/dev/triage_bundle.py` on that bundle ranks OreSpawn first and lists the swallowed NullPointerException with its stack and the dropped generation writes (ore split and into-a-structure drops are counted but not scored: they are by design).

## Cost

Measured on a headless server run with OreSpawn (4 runs each with the ledgers on and off, the machine shared with other workers, so noisy): server start "Done" 8.0 s and 10.3 s with `diag.ledgers = false` against 8.1 s and 9.5 s on; mean server tick over the self test 16.1 and 14.4 ms off against 15.6 and 12.1 ms on. No difference beyond the noise. The cost is a map lookup and an atomic add per recorded event; generation counts are an array increment per block write (flushed once per generator run); renderers are sampled five times each.

## What is left

- Spawn audit call sites (attempts and rejections per legacy entity type and rule): the heading and the API (`Ledgers.count(Category.SPAWN_AUDIT, ...)`) exist; the spawn rules live in several bridges and were not instrumented.
- Render audit: vertices emitted per model part, light value, alpha and colour all zero, render type, 1.12.2 entity and item renderers, baked 1.12.2 models with 0 quads (Betweenlands-style walls), shader samplers never bound and draws with an active program that emitted nothing. The client side of this work was not run (see the notes file of the worker).
- `/legacyconnector trace <seconds>` (callback trace) is not built.
