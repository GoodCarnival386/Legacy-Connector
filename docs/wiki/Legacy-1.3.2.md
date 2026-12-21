# Legacy 1.3.2: status and results

Minecraft 1.3.2 (ModLoader and Forge 4.x / FML) mods, **alpha, on by default (`versions.minecraft132=false` turns it off)**, started 2026-12-21. Back to [Home](Home.md). Plan and deltas: [Legacy 1.3.2 estimate](Legacy-1.3.2-Estimate.md). Model: [Legacy 1.2.5](Legacy-1.2.5.md).
Nothing here was run in a game client: results are the offline link probe and one headless server run.

## Design (as built)

- **A source version, no shim of its own.** `LegacyVersion.V1_3_2` (also the addon API's `LegacyVersion.V1_3_2`, which behaves like 1.4.7 and 1.2.5); the jar is renamed to 1.4.7's obfuscation by `transform/Notch125To147` (the class of the 1.2.5 layer, with the table of its version) and is a 1.4.7 jar from there on: `jar.version` stays `V1_4_7`, `jar.sourceVersion` is `V1_3_2`. Same forward tables as 1.2.5 (`1.6.4`, `1.5.2`, `1.4.7`).
- **Names.** `:loader:genMappings125` (the 1.2.5 task, now with a second set of inputs) joins Ornithe Calamus `1.3.2` + Feather `1.3.2+build.31` (CC0, SHA-256 pinned in `loader/build.gradle`) with 1.4.7 on Feather names, exactly like 1.2.5, and writes `legacyconnector/mappings/1.3.2/notch-to-147.tsv` next to the 1.2.5 table (build-local, never committed). 1.3.2 is ONE merged mapping (no `-client`/`-server`), so the table has client rows only and is used for client and server jars. The curated files of `mappings/1.2.5/` (reviewed pairs, aliases) apply to both. The same switches carry it: `-Pmappings125` (strict developer flag) and every `bundleJar`/`installBundle` (lenient, so the nightly and releases carry it); no new Gradle flag.
- **Join quality** (`join-report.txt`): 1256 of 1268 classes and 9078 of 9221 members joined (98%), 34 override-signature bridge rows. For comparison 1.2.5 client: 1011 of 1032 classes, 6969 of 7384 members.
- **Detection** (`Mc132Jars`, asked in `LegacyJarInspector` before the 1.2.5 and 1.4.7 paths): folder `mods/1.3.2/`; else the share of the jar's references to obfuscated members that resolve in the 1.3.2 table (the table is the fingerprint: no committed derived data) at least 60% and 15 points ahead of the 1.2.5, 1.4.7, 1.5.2 and 1.6.4 shares; for a jar with too few references or a partial fit, a declared Minecraft 1.3 / 1.3.2 (mcmod.info, `@Mod(acceptedMinecraftVersions)`) or `1.3.2` in the file name when no other release fits better. A Forge/ModLoader/ModLoaderMP distribution zip is reported and skipped like for 1.2.5. A build made without the Ornithe download has no 1.3.2 table and claims nothing (1.3.2 jars are then taken for whatever the old chooser says).
- **Toggle** `versions.minecraft132` (default true) or `-Dlegacyconnector.mc132`; off: jars are reported "support is switched off", never hosted. It is on by default like the other alphas: a 1.3.2 jar was never loadable before, a wrong guess costs one report line, and the join covers 98% of the game's members. The risk that remains is hosted-but-inert mods (the 1.2.5 note applies: "expect a mod that loads and then does little").
- **Not copied from 1.2.5 on purpose:** `SingleWorldRemote` and `Mc125Host` (1.3 merged client and server, so `isRemote` is right), `Mc125Builds` (one build, not two). 1.3.1 has its own obfuscation: not a 1.3.2 jar; a table for it is the same task with other inputs.

## Offline link probe (2026-12-21, `tools/compat/probe.py test-mods-132 --mc 1.3.2`, 43 MCArchive files)

26 link (no unresolved reference), 1 unresolved, 17 not legacy mods (libraries and distributions: Forge 1.3.2 universal/src/javadoc, ModLoader, ModLoaderMP client and server, `fmllibs`, NEI plugins, GuiAPI, MOAPI, AudioMod, SinglePlayerCommands, Tropicraft v4.0a: no mod class the layer can host, most of them jar mods that replace game classes). "Links" is weak evidence (see the 1.2.5 note): the join leaves a few game members as empty placeholders.

| Mod (file) | Result | Placeholder members |
|---|---|---|
| IndustrialCraft 2 1.106 | links | 6 |
| BuildCraft A 3.2.0pre9 | links | 3 |
| Thermal Expansion 1.0.7 | links | 1 |
| Twilight Forest 1.11.11 | links | 81 |
| Mystcraft 0.9.2.00 | links | 3 |
| Biomes O' Plenty | links | 32 |
| MineFactory Reloaded 1.5.4 | links | 0 |
| Logistics Pipes 0.5.1.pre12 | links | 14 |
| Smart Moving 9.17 (client, server) | links | 20 / 2 |
| Elemental Creepers 2.5 (forge, client sp/mp, server) | links | 1 |
| Advanced Solar Panels, Advanced Machines, Rei's Minimap, Inventory Tweaks, Portal Gun, More Pistons, Timber, TooManyItems, Friends, pfaeffs mod, glowstone seeds | link | 0-4 |
| Not Enough Items 1.4.0.5 | unresolved (8 references; a coremod) | 328 |

The 8 unresolved references of NEI 1.4.0.5 are inside its bundled, obfuscated copy of the `argo` JSON library (`ChainedFunctor`, `JsonNodeDoesNotMatchChainedJsonNodeSelectorException`: their fields and constructors carry letters the join cannot name) and `GuiOptionButton` fields; the rest of NEI is the 1.7.10 NEI shim (328 placeholder members). NEI is bridged to JEI by policy, so this is not worked on.

## Server run

SERVER_RESULTS

## Limits and next steps

- Client rendering and GUIs are untested; sprite sheets go through the 1.4.7 path.
- 1.3.1 (own obfuscation) and 1.3.0 are not covered.
- Base-class edits (jar mods) are dropped and reported, as for 1.2.5; mods that are only base-class edits cannot be hosted.
- The probe results are not yet in `docs/data/mods.json` (dry run); the weekly `probe.yml` step for 1.2.5 can take a second step for 1.3.2 with `tools/compat/fetch_mcarchive_mods.py 1.3.2`.
