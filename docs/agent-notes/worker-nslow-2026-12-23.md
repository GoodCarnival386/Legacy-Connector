# Worker nslow, 2026-12-23: a single-player server that gets slower (#659)

Done: `ServerLagLog` names mods, layer code and what grew (`ServerLoad`); 1.12.2 `World.weatherEffects` forgets the dead. No cause of the slowdown proved.

Measured from the log (nightly 712; the warnings are 300 ticks apart at 20 ticks a second, and milliseconds per tick behind is 50 in each of them):
73 to 85 ms per tick until 23:02, 118 to 223 ms from 23:03 to 23:08, 85 ms after the view distance went from 12 to 4 at 23:09:02.

Read and not a cause by themselves: despawning and mob caps of hosted 1.7.10 and 1.12.2 mobs. The mod's `despawnEntity`/`canDespawn` decide, then the
game's own rule; a host has the category of its spawn entry (or of its class) and counts against that cap, and a persistent mob is left out of the count
as in the old game.

## Server checks owed

```checks
check: nslow-tf2-fisk
jar: 1.12.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-issues/184/jars/TF2-Stuff-Reloaded-1.12.2-1.7.3a.jar
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/FiskHeroes-1.7.10-2.4.0.jar
expect: mods_failed == 0
reject-log: (VerifyError|NoClassDefFoundError|NoSuchMethodError)
control-log: Loading \d+ legacy mod
```

The report itself needs a player and a slow server: in a world started with `-Dlegacyconnector.serverLagMs=200`, wait 30 s, summon a few hundred mobs. Expected in
`latest.log` and under "Slow server" in `logs/legacyconnector-report.txt`: "by mod", "in the layer", and per level "N (M) entities".

## Second round: measurements (branch nslow2)

Scenarios for GitHub's runners (Fisk and Ripples are pinned; TF2 Stuff 1.12.2 is not on Modrinth): `slow659-fisk-rotp slow659-fisk slow659-rotp slow659-nospawn`.
On a machine with the TF2 jar also `slow659-all slow659-tf2`. Each takes ten minutes of game time; "grew" fails the run and is a measurement, not a defect of the
scenario. Read `ms per tick` beside `entities` and `types`: growth with entities and not in `slow659-nospawn` is spawning; growth at equal entities is not.

TF2's `natural` flag: a mercenary despawns only when it is natural, and the mod sets that only on a mob that was GIVEN pack data, so the first of each pack stays for good. The original
order (SpecialSpawn, onInitialSpawn, data handed on in the pack) gives the same, so that is the mod's own rule and not the layer's. The layer's packs were 1 to 3 (the spawn
entry) where 1.12.2 made 1 to 4 tries, so a larger share of the mercenaries was a first one: with every try a success 50% instead of 40%. Fixed for all hosted mobs (`core/SpawnPacks`).

`perf.weakStackViews1122`: to try it, set the default to true on a test branch and run the 1.12.2 suites and `slow659-tf2`; "item stack views" should then stop growing.
