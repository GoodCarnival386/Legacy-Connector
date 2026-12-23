# Worker nseen, 2026-12-23: players in the tracker's set of connections

- Crash: a 1.16.5 mixin on `ChunkMap$TrackedEntity.updatePlayer` (head, always cancels) replaces the tracking test for every entity and keeps the result in
  `@Shadow Set<ServerPlayer> seenBy`. Since 1.17 the set holds `ServerPlayerConnection`; the erased type is the same, so neither the link check nor the shadow
  check saw it. It showed when `ChunkMap.checkerboardDistance(pos, x, z)` was put back: until then the handler was dropped.
- Cure: `$get$seenBy` / `$set$seenBy` rows in `forward/1.16.5/mc-calls.tsv` -> `TrackedPlayers1165` (live view, `ConvertedSet1165`); shadows of
  `Mixin1201.REKEYED_FIELDS` go through their rows even though name and type still match; reflection through `FieldAccessRows1201.REKEYED`.
  The same rule now also covers `@Shadow` of the colour handler maps, whose accessors already had it.
- Not done: `PlayerMap.getPlayers(long)` as a stream (1.14.4 to 1.17.1; only the set form of 1.18+ has a row), 1.13.2's
  `EntityTrackerEntry.trackingPlayers` (`field_73134_o`, no row), and injectors at the calls inside 1.16's `broadcast` / `updatePlayer`
  (`ServerGamePacketListenerImpl.send`, `Set.add` whose argument is a connection now).

- 1.13.2 has no `TrackedEntity.seenBy`: its set is that other field, so the row above never matches a 1.13.2 jar's own name.

## Server checks owed

```checks
check: tracker-mixin-1165
jar: 1.16.5 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/release-062/run-screenshots/mods/1.16.5/portalmod-1.3.2-forge-1.16.5.jar
expect: mods_failed == 0
reject-log: cannot be cast to class net.minecraft.server.network.ServerPlayerConnection
```

The crash needs a player in the world: the client scenario `portalmod1165-light` is the real check.
