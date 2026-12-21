# Legacy 1.9.4 (Forge 12.17.x): status, translation and results

Minecraft 1.9.4 support, started on 2026-12-21 as the third step of the 1.8-1.10 pipeline the maintainer pulled forward (order 1.11.2, 1.10.2, 1.9.4, 1.8.9; see [Version Roadmap](Version-Roadmap.md)). Back to [Home](Home.md).
Design: the same as [Legacy 1.11.2](Legacy-1.11.2.md); the estimate is [Legacy 1.11.2 estimate](Legacy-1.11.2-Estimate.md).
Status: **alpha, on by default (`versions.minecraft194=false` turns it off)**. Offline link checks only; nothing on this page was played in a game client, and no server run
has been done yet (it waits for the 1.10.2 stage, see below).

## What it is

Not a new shim. A 1.9.4 jar is a **source version** (`LegacyVersion.V1_9_4`, `LegacyJar.sourceVersion`): it is translated and hosted as a 1.12.2 jar (`LegacyJar.version`
stays `V1_12_2`, same shim, same platform, `LegacyMods.family("1.9.4")` is 1.12.2), with the 1.9.4 names, signatures and calls rewritten first. 1.9 and 1.9.2 jars are the
same layer (the code shape is the same; the layer is named after 1.9.4).

Recognition (`Mc194Jars`): the folder `mods/1.9.4/` (it beats a declared newer version: many 1.9.4 builds also list 1.10.2), or a declared version
(`mcmod.info` `mcversion`, `@Mod(acceptedMinecraftVersions)`) that names 1.9 and nothing newer. A jar that names 1.10 or later is left to the newer version's
recogniser (1.10.2: the 1.10.2 layer, 1.11: `Mc1112Jars`; the newest declared version wins, it needs the fewest stages). There is deliberately no class
evidence: 1.9, 1.10 and 1.11 jars share almost all of their code shape, a heuristic would claim the wrong ones.

## The stage chain

A 1.9.4 jar passes the stages 1.9.4 -> 1.10.2 -> 1.11.2 -> 1.12.2:

| Stage | Where | Owner |
|---|---|---|
| 1.9.4 -> 1.10.2 | `forward/1.9.4/` tables, `transform/Forward194`, runtime `v1_9_4/bridge/Redirects194` | this layer |
| 1.10.2 -> 1.11.2 | `forward/1.10.2/` tables and the 1.10.2 passes (`ItemStack` null as empty, ...) | the 1.10.2 layer (a separate branch; **until it is merged, a 1.9.4 jar runs without it**) |
| 1.11.2 -> 1.12.2 | `forward/1.11.2/`, `Forward1112`, `Redirects1112` | [Legacy 1.11.2](Legacy-1.11.2.md) |

`LegacyVersion.forwardTableIds()` lists the table folders oldest stage last (`1.11.2`, `1.10.2`, `1.9.4`; a missing folder is skipped, so the chain works before the
1.10.2 tables exist). `McpMappings.forVersion(V1_9_4)` chains `mcp_stable:26-1.9.4` (`mcp_1_9_4` in `gradle.properties`, extracted at build time, never committed) under
the 1.10.2, 1.11.2 and 1.12.2 names: SRG ids are shared, the 1.12.2 name wins, the ids only 1.9.4 has keep their 1.9.4 name.

## What the 1.9.4 stage translates

(filled in with the results below)

## Results

(filled in)

## Testing

Jars in `run-subtest/mods/1.9.4/` (test jars: `test-mods-194/1.9.4/`, gitignored; `python tools/compat/fetch_probe_mods.py 1.9.4 test-mods-194/1.9.4`), suite
`tools/dev/verify.sh mc194`, offline probe `python tools/compat/probe.py test-mods-194/1.9.4 --mc 1.9.4 --dry-run` (keep the jars in a folder named `1.9.4`, or the probe
only takes the ones that declare 1.9). The weekly `probe.yml` run includes 1.9.4 with the other alpha versions.
