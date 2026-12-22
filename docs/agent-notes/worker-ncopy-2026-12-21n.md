# Worker ncopy: could the old game's own code fill the stubs? (measurement)

Question (contributor's idea): copy a stubbed Minecraft method from the player's own old jar at translation time instead of leaving an empty stub. This is a measurement only;
the loader does nothing new in the game. Tool: `tools/compat/copy_survey.py`, Gradle task `copySurvey`, rules `loader/.../tools/copysurvey/CopyRules` (wiki Development, "Copy survey").

## Partial numbers (2026-12-22; 1.6.4 and 1.7.10 not measured yet)

| Version | Mods | Stubbed members | Copyable | Mods using them | Mods without a lossy stub: now | with copies |
|---|---:|---:|---:|---:|---:|---:|
| 1.12.2 | 781 | 2854 | 25 | 19 | 538 | 542 |
| 1.5.2 | 39 | 147 | 2 | 3 | 17 | 17 |
| 1.4.7 | 28 | 94 | 1 | 1 | 10 | 10 |
| 1.2.5 | 45 | 366 | 1 | 1 | 22 | 22 |
| 1.3.2 | 24 | 429 | 0 | 0 | 8 | 8 |
| 1.1 | 31 | 52 | 0 | 0 | 17 | 17 |
| 1.0 | 29 | 371 | 1 | 1 | 13 | 13 |

1.12.2 in detail: 1946 other mods' APIs, 451 not in the old game, 94 Forge's own, 184 refused CLIENT, 101 INSTANCE_STATE, 17 GAME_OBJECT, 13 STATIC_STATE, 4 STUB, 2 CONSTRUCTOR,
2 OVERRIDDEN, 1 NO_INSTANCE, 9 ANSWERED, 3 STUB_RIGHT, 2 NO_BODY. 1.2.5, 1.3.2, 1.1 and 1.0 are judged against the 1.4.7 jar they are hosted as, not against their own, and many of
their members are not found there: weak rows.

## Hand check on 1.12.2 (old bytecode against the shim)

First random sample of 15 copyable: 2 wrong (`Advancement.copy`: the shim object is a view and its private fields are empty; `MinecraftServer.allowSpawnMonsters`: the dedicated
server overrides it). All 28 read: 4 wrong, also `Advancement$Builder.writeTo` (as the first) and `AdvancementTreeNode.layout` (it writes positions into an object the shim makes
anew on every call). Rules added for the first three; `layout` still counts as copyable and no rule sees it. 10 random refused: 1 too strict (`LanServerInfo` is plain data in
a client package). 10 more from the refusals that are not CLIENT: none wrong (one, `SPacketSetExperience.getLevel`, is a close call).

Relaxing one rule on 1.12.2 (324 refused; such copies would not be right): INSTANCE_STATE 95 more, CLIENT 45, STATIC_STATE 12, GAME_OBJECT 6, OVERRIDDEN 1, any other 0;
INSTANCE_STATE and CLIENT together 231; 46 stay refused with every rule off, because they reach a stub or are too large.

## Traps

- Forge's binary patches need commons-io and commons-compress 1.26 in front on a hand-made class path; the Pack200 unpacker closes `System.out`.
- 1.4.7 and 1.5.2 Forge ship whole replaced classes, no binary patches: overlay the universal zip's root classes on the client jar and pass that as `--client`.
