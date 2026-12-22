# Worker nench, 2026-12-22 (#717)

- Views of modern arrows: `shootingEntity` (1.12.2 and 1.7.10) and `EntityThrowable.thrower` (1.12.2) are the modern owner, read and written; 1.12.2's
  `setKnockbackStrength` reaches the arrow too (`LegacyArrowKnockback`, shared with 1.7.10). They were plain fields, null for every arrow the game shot.

## Limits

- `EntityArrow.pickupStatus` / `canBePickedUp` of a view are still plain: read as "not allowed" on a modern arrow, and in 1.12.2 a write does not reach it.

## Server checks owed

Not run on a server, not seen in a client. The script prints OK or WRONG per value, with a bow without the mod's enchantments as the control.

```checks
check: arrow handlers of a mod (1.12.2)
command: mkdir -p run-subtest/mods/1.12.2 && cp "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/sme.jar" "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/00FermiumBooter-1.7.1.jar" run-subtest/mods/1.12.2/ && LIBS=lib bash tools/dev/run-server-script.sh mod-arrow-handlers-1122 200 100 --fresh
expect-log: Advanced Power V 7 1 0 0 OK
expect-log: Advanced Flame 2 0 4000 0 OK
expect-log: Supreme Flame 2 0 8000 0 OK
expect-log: Advanced Punch II 2 0 0 5 OK
expect-log: END arrows
reject-log: WRONG|: EXC
control-log: control 2 0 0 0 OK
```
