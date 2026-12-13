# Client verification pass, 2026-12-13 (worker: client)

Screenshots (copies): `docs/agent-notes/shots-client-verify-2026-12-13/`; originals `run-screenshots/control/out/` of the worktree (gitignored).
Client from a worktree, jars in `run-screenshots/mods`, driven by js + command files (helpers were scratch scripts).

OreSpawn 1.7.10-20.3 (#516)
- 15 crops: SEEN (os15: radish, lettuce, tomato, corn planted on farmland).
- 16 Ultimate Sword: SEEN solid tip (os16f, dropped item next to a diamond sword). Faint-pixel rule only checked on OreSpawn items.
- 17 glint on Enchanted Golden Apple Cow: SEEN BROKEN, not fixed. `shouldRenderPass` returns 31 (pass 3) and `renderPassGlint` runs, but nothing is visible
  (two frames identical). Changing the depth func EQUAL to LEQUAL did not help (reverted). Next: log what RenderContext emits for the glint draws.
- 18 tooltips: Rose 11, Ruby/Amethyst/Ultimate swords 21/16/41, axes 20/15/40 match; pickaxes were one low: fixed (1.7.10 `ItemPickaxe(ToolMaterial)` used 1.0F, 1.7.10 is 2.0F), commit 8b03432df, now 19/14/39.
- 19 Firefly tail: SEEN blinking yellow tail on a dark body at night (os19e, m19).
- 20 giant ore tree: out-of-region writes are deferred (hundreds of thousands pending for chunks beyond the generated area, applied when a chunk loads), so trees are not cut at 3x3.
  An isolated tree measured right after generation looked cut at 3x3, but that was before the deferred writes were applied; not re-measured on a single tree. (Test used a copy of OS.jar with the tree odds raised: addHugeTree nextInt(50) -> 1, branch roll -> 0.)
- 21 King/Queen GuardMode: SEEN 40 kings and 44 queens generated, all GuardMode 1 (same patched jar).
- 13 villagers: 11 villagers in the Villages dimension after 121 chunks; village is a sky village (os13).

The Erebus 1.0.32 (#526), all SEEN: spawns around (2000,2000) after killing all (156 entities after 90 s; test world was peaceful with doMobSpawning false, both had to be changed),
portal from the overworld at y=100 arrives at y=100.0, antlion maze corridors at y=16 (er3c), water striders on stone keep y constant, ambient light 0.1 like the Nether (er0 vs ne0).
Portal test needs two adjacent `erebus:portal` blocks between full blocks (the block removes itself otherwise).

Monster Expansion (#527): SEEN skrythe summoned in survival walked to the player and killed it ("Dev was slain by Skrythe"), no Ticking entity, no "its tick needs".

Botania r1.10 1.12.2 (#470 cosmetics): Lexica held (first/third person) looks plausible, no defect identified (bo_lex1, bo_lex3, opening animation not tested).
Mana spreader placed by command: the block outline shows but NOTHING is drawn (pools and pylons beside it render): TESR `RenderTileSpreader` returns early or draws nothing;
suspects: `world.isBlockLoaded` or `getBlockState().getBlock() == ModBlocks.spreader` in the TESR. Laputa shard used on grass: 40+ `botania:mana_burst` entities, no visible blocks. Not diagnosed.

Not tested: Stygian End (#525), ShinColle (#486), Botania 1.20.1 (#513).
