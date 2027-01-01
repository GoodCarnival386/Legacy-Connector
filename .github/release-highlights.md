<!-- The biggest changes since the last stable release, as bullets. Both the nightly and the Release workflow print this file at the top of the release notes, -->
<!-- in a section "Biggest changes", above the full commit list. Add a bullet when something big lands; empty the list (keep these comments) after a stable release. -->

- **Worlds from 0.6.3 keep their items and blocks. If you skipped 0.6.4, update straight to this version, after a backup.** 0.6.4 turned some items and blocks of 1.12.2 mods into other variants of the same mod, and some 1.7.10 mods' deepslate ores were lost; both are fixed (by maxgamer134).
  One limit: a 0.6.3 world that 0.6.4 or a nightly build before 898 has already opened and saved cannot be repaired. Use your backup from before that for it.
- **Old Fabric mods of 1.20.1, 1.19.2, 1.18.2 and 1.16.5 are all on by default** (experimental, together with Sinytra Connector). If 1.19.2 or 1.18.2 stood on `false` in your settings file, it is switched on once; set it to `false` again if you do not want it. Several features these mods use were added too.
- **Mods made only for Minecraft 1.20.2 to 1.20.6 (Forge and NeoForge) load** (alpha): put them into `mods/` or `mods/1.20.4/` and so on. Many mods with their own networking do not fit yet.
- **An old mod's smithing table picture no longer replaces the game's own,** in any supported version, old Fabric mods included.
- **Magic Crusade (1.7.10) has its dungeons:** worlds that a mod ships with itself are read into the mod's dimension.
- **Moving RedPower contraptions (1.2.5) stay visible,** with the machines they carry. A button on the ground still turns into a full block while it moves.
- **Legends mod (1.7.10):** the camera is at the eyes again, suits cover the whole player in the inventory, and the head is straight again after a flight. Other armor with a shape of its own is right in the inventory too.
- **A sound that is stopped while it still loads stays silent:** the TV of MrCrayfish's Furniture Mod (1.8.9) played several channels at once.
- **1.12.2 mods treat newer blocks and items as the game does today:** the tool an ore needs, redstone power, names, stacking, wear and enchanting.
- **Wolf Armor and Storage (1.12.2):** the storage of a wolf opens, its armor wears down, and a dead wolf drops both.
- **What old mods write about errors is in `latest.log` now:** messages and error reports that a mod for an older version printed itself went to the console only, so logs attached to reports lacked them.
- **Game folders with a plus sign in their name** no longer cost old mods their biomes and advancements.
