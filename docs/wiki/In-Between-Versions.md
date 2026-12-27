# Versions in between

Legacy Connector has its own support for one release of each Minecraft line, usually the last one (1.12.2, 1.16.5, 1.19.2, ...).
This page says what happens with mods made for the other releases of a line, such as 1.12.1 or 1.19.4.

**If a mod also has a build for a supported release, take that one.** It is always the safer choice.

## How to read the table

- **Fits** counts mods that find everything they use after translation (the offline link check, see [Development](Development.md)). It is not a
  test in the game: a mod that fits can still have faults.
- **Server test** means that a small set of mods made only for the releases in between also starts on a dedicated server and registers its content.
  So far this has been done for 1.12.x: 10 mods, none failed, 294 blocks, 1083 items and 11 creatures. For 1.15.x, eight mods loaded and all 2045 blocks passed the check. For 1.20, eight mods loaded and all 495 blocks passed the check.
  For 1.2.x, 1.4.x, 1.5.x and 1.6.x, builds made only for releases in between passed as well, each in the folder of its release: the suites
  `between12` (1.2.3, 1.2.4), `between14` (1.4.4 to 1.4.6), `between15` (1.5, 1.5.1) and `between16` (1.6.1, 1.6.2) in `tools/dev/verify/suites/`.
  The other lines follow.
- The samples are up to about 60 of the most downloaded Forge builds on Modrinth that do **not** also name the supported release.
- A line gets an **x** (1.12.x) when mods for its releases fit about as well as those for the supported one. 1.3 stays 1.3.2.

## State on 26 December 2026

| Line | Release | Taken as | Fits | Supported release, for comparison | Verdict |
|---|---|---|---|---|---|
| **1.12.x** | 1.12 | 1.12.2 | 58 of 59 | 52 of 53 | works like 1.12.2 (server test passed) |
| | 1.12.1 | 1.12.2 | 34 of 35 | 52 of 53 | works like 1.12.2 |
| **1.20** | 1.20 | 1.20.1 | 47 of 48 | 27 of 29 | works like 1.20.1 (server test passed) |
| **1.19** | 1.19 | 1.19.2 | 38 of 47 | 27 of 28 | a bit behind 1.19.2, fixes in work |
| | 1.19.1 | 1.19.2 | 51 of 56 | 27 of 28 | nearly like 1.19.2 |
| | 1.19.3 | refused, or 1.20.1 when the mod allows it | 11 of 35 | 27 of 29 (1.20.1) | needs a translation step of its own, in work |
| | 1.19.4 | refused, or 1.20.1 when the mod allows it | 13 of 58 | 27 of 29 (1.20.1) | needs a translation step of its own, in work |
| **1.18** | 1.18 | 1.18.2 | 32 of 51 | 27 of 30 | partly: 1.18.2 changed tags and world generation; a step is in work |
| | 1.18.1 | 1.18.2 | 28 of 46 | 27 of 30 | partly, same reason |
| **1.17.x** | 1.17 | 1.17.1 | 5 of 5 | 36 of 37 | works like 1.17.1 (Forge was never made for 1.17 itself, so there are hardly any such mods) |
| **1.16** | 1.16.4 | 1.16.5 | 60 of 60 | 36 of 37 | works like 1.16.5 |
| | 1.16.3 | 1.16.5 | 56 of 58 | 36 of 37 | works like 1.16.5 |
| | 1.16.2 | 1.16.5 | 53 of 54 | 36 of 37 | works like 1.16.5 |
| | 1.16.1 | 1.16.5 | 28 of 51 | 36 of 37 | partly: 1.16.2 changed biomes, registries and screens; a step is in work |
| | 1.16 | 1.16.5 | 37 of 45 | 36 of 37 | partly: misses the same things as 1.16.1 |
| **1.15.x** | 1.15 | 1.15.2 | 29 of 31 | 37 of 41 | works like 1.15.2 (server test passed) |
| | 1.15.1 | 1.15.2 | 45 of 51 | 37 of 41 | works like 1.15.2 |
| **1.14** | 1.14.3 | 1.14.4 | 22 of 32 | 30 of 43 | like 1.14.4, which itself still misses a lot |
| | 1.14.2 | 1.14.4 | 17 of 32 | 30 of 43 | behind 1.14.4: some names were changed in 1.14.4 |
| | 1.14, 1.14.1 | 1.14.4 | too few mods to tell | 30 of 43 | taken |
| **1.13** | 1.13, 1.13.1 | 1.13.2 | 0 of 4 | 23 of 41 | does not work yet; 1.13.2 itself still misses a lot |
| **1.11.x** | 1.11 | 1.11.2 | 29 of 30 | 49 of 54 | works like 1.11.2 |
| | 1.11.1 | 1.11.2 | 3 of 3 | 49 of 54 | works like 1.11.2 |
| **1.10.x** | 1.10 | 1.10.2 | 26 of 26 | 48 of 54 | works like 1.10.2 |
| | 1.10.1 | 1.10.2 | 3 of 3 | 48 of 54 | works like 1.10.2 |
| **1.9.x** | 1.9 | 1.9.4 | 54 of 57 | 48 of 49 | works like 1.9.4 |
| | 1.9.1 to 1.9.3 | 1.9.4 | hardly any mods exist | 48 of 49 | taken |
| **1.8.x** | 1.8 | 1.8.9 | 39 of 42 | 44 of 46 | works like 1.8.9 |
| | 1.8.8 | 1.8.9 | 16 of 18 | 44 of 46 | works like 1.8.9 |
| | 1.8.1, 1.8.2 | 1.8.9 | 3 of 3 | 44 of 46 | works like 1.8.9 |
| | 1.8.3 to 1.8.7 | 1.8.9 | no mods made only for these exist | 44 of 46 | such a mod would be read as 1.8.9 |
| **1.7.x** | 1.7.2 | 1.7.10 | 39 of 40 | 50 of 51 | works like 1.7.10 |
| | 1.7.3 to 1.7.9 | 1.7.10 | no mods made only for these exist | 50 of 51 | such a mod would be read as 1.7.10 |
| **1.6.x** | 1.6.1 | 1.6.4, with a name table of its own | 4 of 4 | 41 of 42 | works like 1.6.4 (server test passed) |
| | 1.6.2 | 1.6.4, with a name table of its own | 18 of 20 | 41 of 42 | works like 1.6.4 (server test passed) |
| | 1.6.3 | 1.6.4, with a name table of its own | not measured (its names are nearly those of 1.6.4) | 41 of 42 | taken |
| **1.5.x** | 1.5 | 1.5.2, with a name table of its own | 13 of 13 | 41 of 44 | works like 1.5.2 (server test passed) |
| | 1.5.1 | 1.5.2, with a name table of its own | 19 of 19 | 41 of 44 | works like 1.5.2 (server test passed) |
| **1.4.x** | 1.4.2 | 1.4.7, with a name table of its own | 13 of 15 | 43 of 44 | works like 1.4.7 |
| | 1.4.4 | 1.4.7, with a name table of its own | 8 of 8 | 43 of 44 | works like 1.4.7 (server test passed) |
| | 1.4.5 | 1.4.7, with a name table of its own | 18 of 19 | 43 of 44 | works like 1.4.7 (server test passed) |
| | 1.4.6 | 1.4.7, with a name table of its own | 6 of 8 | 43 of 44 | a bit behind 1.4.7 in a small sample (server test passed) |
| | 1.4, 1.4.1, 1.4.3 | 1.4.7, with a name table of their own | not measured | 43 of 44 | taken |
| **1.3** | 1.3.1 | 1.3.2, with a name table of its own | not measured | 28 of 32 | taken; the five Modrinth builds made only for it patch the game's own classes and are refused. Of six builds from the mod archive (suite `between13`) one, Inventory Tweaks, loads only partly, so that server test has not passed yet |
| **1.2.x** | 1.2.1, 1.2.2 | 1.2.5 layer, with the name table of 1.2.3 | no mod to measure | | the one jar found (also made for 1.2.3) is an engine patch and is not taken |
| | 1.2.3 | 1.2.5 layer, with a name table of its own | 14 of 14 | not measured | server test passed; 13 of 18 jars are taken, the others are not mods the layer can run (engine patches and the like) |
| | 1.2.4 | 1.2.5 | 3 of 3 | not measured | server test passed; only 2 of 6 jars are taken, for the same reason |

Minecraft 1.20.2 and later releases before 1.21.1 are not covered.

## Where to put the jar

Use the folder of the supported release of the line: a mod for 1.12.1 goes into `mods/1.12.2/`, one for 1.16.4 into `mods/1.16.5/`.
A folder named after a release in between, such as `mods/1.12.1/`, is read as well.

## Why a release in between can fail

- **1.6 and older:** the game's internal names were scrambled anew in each release, so a mod for 1.5.1 names other classes than one for 1.5.2. A
  name table per release solves this.
- **1.13 and newer:** the names are stable, but some small releases changed the game's code a lot (1.16.2, 1.18.2, 1.19.3, 1.19.4). Such a mod also
  fails on the original Forge of the later release. It needs a translation step of its own.
