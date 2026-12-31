# Save format

Legacy Connector keeps data of its own in a world: number tables, names and notes in `level.dat`, some files in `data/`. The form of that data has a number,
the save number. This build writes number 1. It has nothing to do with Minecraft's `DataVersion` or with a mod's version, and what a mod saves is never
changed because of it.

Proven by unit tests only so far; not yet watched in a running game.

## The mark

`legacyconnector_save` in the root of `level.dat`:

| Key | Type | Meaning |
|---|---|---|
| `Number` | int | the highest number that wrote the world |
| `WrittenBy` | int array | lower numbers that wrote it afterwards; left out when there are none |
| `Path` | list of `{Step, From, To}` | the steps that were taken, the last 64 |

- **No mark** is a world from before the number (0.6.3 and older), or one Legacy Connector never had open. It counts as 0 and never as a newer one.
- **A mark that cannot be read** is asked about like a newer world. It stays in the file as `legacyconnector_save_unreadable`.
- A **new world** gets the number when it is made. An older one that needs no change gets it with the first save of its running server.
- A world that is **written without being opened** ("Optimize World", a rename) keeps the mark it has, also none.
- A new `level.dat` in a folder that already has `region` or `data` files gets number 0, because those files can be of any age.

Chunks have no number of their own yet, and no step can reach them. `data/legacyconnector_units.dat` and the chunks' `legacyconnector_era` go on counting for themselves
(see `core/UnitWorlds`).

## Opening an older world

The steps from the world's number to today's run one after another on a copy, while `level.dat` is read.

- **Nothing changes:** nobody is asked and no backup is made.
- **Something changes:** a client asks, a dedicated server goes on by itself. Both make a backup of the whole world first, also with `-Dfml.doNotBackup=true`; without the backup
  the world stays closed. Questions about missing mods come after this one, and nothing is written before the last yes.
- **A step fails:** the world stays closed and is as it was.

The new data is first written into the folder `legacyconnector_save_change` in the world and read back, together with a plan. Then file after file is moved into
place, `level.dat` last. If the game stops in between, the next start finishes the plan before anything else reads the world. When something else changed the
files in the meantime, the world stays closed and the message points to the backup.

The number of the world, today's number, each step with its time, and data that did not come over are in `latest.log` and in
`logs/legacyconnector-report.txt`, without folder names. `-Dlegacyconnector.saveVerbose=true` adds stacks to failures.

## Opening a newer world

What a newer version saved in another form can be read wrongly by an older one and be lost.

- **Client:** asks before anything is written; yes makes a backup and opens the world.
- **Dedicated server:** does not open it and says so. It never waits for an answer. Started with `-Dlegacyconnector.openNewerWorld=true` it makes a backup and opens the world.

The number of the world stays, and today's goes into `WrittenBy`: the same version does not ask again, and the newer one runs its steps again from the lowest
number that wrote the world. Parts of `level.dat` that only the newer version knows are kept.

## Damaged files

A file of Legacy Connector's own that cannot be read is copied before anything is written there: `<name>.damaged-1`, then `-2` and so on for a file with other
content. No copy is replaced. If the copy cannot be made (a full disk), the file is left as it is, and new data of that kind is not saved until the next start.
This holds for the weather of mod dimensions, the list of old structures, chunk tickets, waiting generation, the dimension data of 1.13.2 to 1.15.2 mods,
`data/legacyconnector_units.dat`, and `config/legacyconnector/learned-names.txt`, of which every whole line is still used.

- `data/legacyconnector_units.dat` (which version of a mod owned a name, and when) is also in `level.dat` in full, and is read from there when it is damaged or gone.
  `level.dat` of 0.6.3 and older had it only when the file could not be written. Without it, names both versions have are read as the newer version's; what is saved then is
  marked, so that it stays right when the file is put back from a backup.
- Parts of `legacyconnector_world` in `level.dat` that cannot be read stay there as `legacyconnector_world_unreadable`.
- A file that is damaged but can still be read as a whole (wrong values) is not noticed.

The backup before a change holds the whole world folder. `config/legacyconnector/learned-names.txt` is outside of it: keep it together with the world.

## Changing the format (for developers)

1. Raise `SaveVersion.CURRENT` by one and add a `SaveStep` from the old number to the new one to `SaveVersion.STEPS`. `SaveChainTest` fails on a gap, a double or a conflict.
2. A step changes its `SaveDraft`: the `legacyconnector...` parts of `level.dat` and the `legacyconnector_*.dat` files in a `data` folder. Everything else is refused.
3. It must find its way in data that is partly new already (see `SaveStep`), and make nothing in a world that never had the data.
4. Data it cannot bring over is told with `skip`: the kind of data, no names of players and no folders.
