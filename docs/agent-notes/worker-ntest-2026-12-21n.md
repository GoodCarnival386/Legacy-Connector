# ntest: regression suite false alarms (2026-12-21/22)

Done and gated: gone blocks split by why (`blocks_lost` compared), test spawns shielded, picker prefers a match at the start of
the name, NEW/FAIL name what failed, `out_of_memory` and unnamed jars fail, API-only archives are a note and get a loader line.
Server: dep164e 76 fell, 1 flowed, 0 lost; smoke-small1122 twice 20 entities alive with identical outcomes (block count 1350/1348:
a Quark rope and pressure plate are "without support" in one run only, inside the tolerance, not looked into).

Left, after 0.6.1:
- Re-record. Run first without `--update`, read `blkLost` and the notes, then:
  `bash tools/dev/verify.sh --update dep164e dep164b old164c old152c ie1122 botania-on-1710 smoke-small1122 tc4`
  (botania-on-1710 and infinity also pick another jar now). The other suites with blocks or entities only gain the new
  metrics by `bash tools/dev/verify.sh --update`; until then `blocks_lost`, `stand_ins` and the entity shield are not compared.
- `worldtypes1122-quark` counted 0 blocks in the 0.6.1 pre-flight (baseline 882): look at it, do not record it.
- Drop `SUITE_SLACK` in verify.py once smoke-small1122 is re-recorded (it already stops applying to such a baseline).
- `core/PlacementBudget` (worker ngvc) could cap what a block builds in BlockSelfTest; not wired.
