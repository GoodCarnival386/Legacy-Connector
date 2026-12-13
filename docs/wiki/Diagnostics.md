# Diagnostics

What the files a reporter can attach (and the offline probe) say about a mod, without playing. This page has one section per audit; the
runtime audits (stub-hit census, swallowed exceptions, reflection misses, world-generation writes, shader/draw audit, in-game probe key) are
added by their own sections below the offline ones. Switches: [Diagnostic switches](Diagnostic-Switches.md); bug report bundle:
[Troubleshooting](Troubleshooting.md).

## Offline audits (translation time)

Everything here reads bytecode only. It says where a mod and the layer **do not meet**; it never says the mod misbehaves. Treat a line as
a lead: open the member, look at what the mod does there, decide.

### Liveness index of the shim

Generated at build time next to the shim index (`generateShimIndex` writes `legacyconnector/shim-liveness.txt` into the runtime jar;
code: `loader/.../shim/ShimLivenessGenerator.java`, data class `ShimLiveness`). It reads **every class of the runtime** (shim, bridges, adapters,
core, mixins), resolves each call and field access to the shim class that declares the member, and records:

| Entry | Meaning |
|---|---|
| method `L` | a call from layer code reaches it, directly or through the body of a method that is itself reached (fixed point), through a supertype's declaration, or because it overrides a JDK/host method the host calls by itself. A mod's override of it can run |
| method `S` | only the body of a method nothing live calls refers to it: it runs only if a mod calls that method |
| method absent | nothing calls it: **a mod override of it never runs** |
| stub `E` / `C:v` / `T` | the body is empty / returns a constant / only throws, and no shim subclass implements it for real |
| stub `G:f` / `SS:f` | a virtual-field accessor (`mcc$get$x` / `mcc$set$x`) that only reads / writes a field of its own class |
| field write `W` / `I` / `S` / absent | written by live code after construction / only by constructors / only by dead shim code / never written |
| field read `R` / `S` / absent | read by live code / only by dead shim code / never read |

Constructors and static initialisers of the shim are roots (every legacy subclass runs them). Calls of virtual-field accessors are ordinary
calls of those static methods, so a getter whose body is a constant or only reads a local storage field shows as a stub. Not covered:
reflection by the layer (a method looked up by a string), and *which receiver* a live call is made on (a method the layer calls for vanilla
entities only counts as live; this is why `Entity.getBrightnessForRender` in 1.12.2 was never flagged: shim particle code calls it).

### Translation audit

Code: `loader/.../audit/TranslationAudit.java`. It runs over each translated jar (after the rename onto the shim, so the forward layers
`v1_6_4` and older are judged on the 1.7.10 shim plus the `v1_6_4` classes), caches its result next to the translation cache entry
(`<jar>.audit.json`, tied to the digest of the liveness index) and costs well under a second per jar.

| Kind | What it found | Typical cause |
|---|---|---|
| `override-never-called` | the mod overrides a shim method nothing in the layer calls | a hook of the legacy game the layer never fires (`WorldProvider.getLightBrightnessTable`, `Entity.updateFallState`, `EntityLiving.getMaxSpawnedInChunk`) |
| `override-era-uncalled` | the mod overrides a method the layer calls that its own version's game never called (`audit-eras.tsv`) | `Item.getDamageVsEntity` on 1.7.10 |
| `field-read-never-updated` | the mod reads a legacy field nothing writes (not the layer, not the mod) | a field the shim declares but no bridge keeps current (`Entity.chunkCoordX` before it followed the position) |
| `vfield-read-never-updated` / `vfield-read-constant` | the same for fields shown through `mcc$get$` accessors: the getter reads storage nobody sets / returns a constant | |
| `vfield-write-dropped` | the mod writes a virtual field whose setter is empty or fills storage nothing reads | a write that changes nothing in the game |
| `field-write-never-read` | the mod writes a field nothing in the layer reads back | `Entity.fireResistance`, `riddenByEntity` |
| `call-to-stub` | the mod calls a shim method that does nothing and that the layer itself never calls (a live hook's default is not a stub) | `EntityTameable.playTameEffect` |
| `call-to-constant-stub` | the same for methods that return a constant; often the right default (a colour, `false`), so listed apart and last | |
| `reflection-unresolved` | a constant name given to `ObfuscationReflectionHelper`/`ReflectionHelper` or `Class.getDeclaredField/getMethod` is not a member of the shim class (SRG names are mapped first) | the `field_184764_bw` case |
| `reflection-phantom-field` | the name resolves to a field the shim only declares for reflection; the layer updates it through accessors, so reflection sees a dead copy | |
| `override-shim-only` | the override is reachable only from code the layer never runs | low value; kept for completeness |

Findings that are expected live in `loader/src/main/resources/legacyconnector/audit-allowlist.tsv` (`kind`, member pattern, **reason**; a line
without a reason is rejected) and `audit-eras.tsv`. Constructor-only fields (value classes such as `Vec3d.x`) are not reported at all: that is how
they work.

False positives to expect: constants that are right (`ColorizerFoliage`), methods that are meant to be inert on 1.21.1 (anaglyph, window calls),
hooks of the legacy game the host replaced with something else the layer already honours. Add those to the allowlist with the reason.

### Where it shows

* `logs/legacyconnector-report.txt`, under each jar: one line of counts and the five biggest entries per kind.
* `logs/legacyconnector-audit.json` (in the bug report bundle): every finding of every jar, `{jar, mc, mods, audit:{kinds:{kind:[{member, sites, examples}]}}}`.
* `./gradlew checkLegacyMod -PlegacyJar=a.jar,b.jar -PcheckJson=out.json`: the same per jar in the record (`audit`), printed with the link report.
* `python tools/compat/audit_report.py out.json [--mc 1.12.2] [--tsv w.tsv] [--md w.md]`: the ranked worklist (kind, member, number of mods, sites,
  example mods). `tools/compat/probe.py` writes `docs/data/audit-worklist-<mc>.tsv` after a run.
* Switch: `-Dlegacyconnector.audit=false` skips the audit at launch.

### Versions

1.7.10 and 1.12.2 have their own shims. 1.6.4, 1.5.2, 1.4.7 and 1.2.5 jars are renamed onto 1.7.10 names and call the `v1_6_4` forward layer
or the 1.7.10 shim: they are audited like 1.7.10 jars against the same liveness index (one index, all shims: `v1_6_4` and `vb1_7_3` classes are
indexed too). Liveness is the layer's, not per era; the era file is the place for "live for the layer, never called by that era's game".
Beta 1.7.3 mods are audited against `vb1_7_3`. The 1.20.1 lane has no shim; its audit is the next section.

### The 1.20.1 lane

A 1.20.1 jar is translated in place, so there is no shim to compare against. The audit (`transform/Audit1201`, same channels: `<cache>.audit.json`, the
report lines, `legacyconnector-audit.json`, `tools/compat/probe.py --mc 1.20.1` and `docs/data/audit-worklist-1.20.1.tsv`) reads the original jar (Forge
1.20.1 jars name Minecraft's own methods with SRG ids `m_123_`, so a declared `m_` method is an override) and the translated jar. Offline: `gap1201`
writes `<jar>.audit.json` next to every translated jar (`GAP1201_TRANSLATED_DIR`), and the probe puts it in the records.

| Kind | Meaning |
|---|---|
| `override-removed-method` | A mod class overrides a Minecraft method that 1.21.1 no longer has (or with another descriptor: the example says what 1.21.1 has instead) and no row of `mc-overrides.tsv` / `mc-bridges.tsv` forwards it: the game never calls the mod's code. Table row or bridge goes in `forward/1.20.1/`. |
| `soft-link-hot` | A soft link that throws (`SoftLink1201Runtime.fail`) in a tick/render/constructor/interaction method of an Entity, BlockEntity, Screen, renderer, menu or widget subclass. Run every tick, so the error repeats. |
| `soft-link` | Every other soft link, with its treatment: `throws`, `ignored` (fluent), `no-op`, `default`. Grouped by missing symbol. |
| `mixin-dropped` | A mixin class or injection the translation removed (target gone or reshaped), from `META-INF/legacyconnector/mixin-dropped.txt`. |
| `mixin-neutralised` | A mixin member kept but answering a default or going through a migration helper. |
| `event-never-posted` | A `@SubscribeEvent` handler or `addListener(Class)` whose event is a facade class nothing constructs (needs the `B` lines of the liveness file) or a class absent from 1.21.1. |
| `facade-stub` | A call into a `legacyconnector/v1_20_1` facade method whose body is empty, constant or throws (the liveness stub classification). |
| `reflection-unresolved` | An SRG name string (`m_123_` / `f_123_`) with no mapping or whose Mojang name no 1.21.1 class has as a method or field. |
| `data-not-converted` | Data files left in a 1.20.1 layout (plural folders `recipes`, `loot_tables`, `tags/items`...) or with `forge:` types in recipes. |

The allowlist (`audit-allowlist.tsv`) holds the reviewed benign shapes (for example VertexConsumer overrides, which `VertexConsumerBridge1201` bridges).
The ranked fix packages of the first measurement are in `docs/agent-notes/audit-worklist-1201-2026-12-13.md`.

### Adding an audit

Put translation-time code in the loader (`loader/.../audit/`), add a kind constant to `TranslationAudit.KINDS`, a row to the table above and a
unit test in `TranslationAuditTest` (small synthetic classes). Keep lookups O(1) and the pass single; the audit runs at every translation.

## Runtime audits

(Section for the runtime worker: stub-hit census, swallowed-exception ledger, reflection misses, world-generation write audit, shader/draw
audit, in-game probe key.)
