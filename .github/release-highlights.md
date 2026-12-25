<!-- The biggest changes since the last stable release, as bullets. Both the nightly and the Release workflow print this file at the top of the release notes, -->
<!-- in a section "Biggest changes", above the full commit list. Add a bullet when something big lands; empty the list (keep these comments) after a stable release. -->

- **Mods that open their own jar to read their data load again** (broken since 0.6.1). Lycanites Mobs stopped while loading; other mods of Beta 1.7.3 to 1.16.5 could be affected too. Checked on a test server, not yet in a game client.
- **Item data goes both ways** (1.7.10, 1.12.2 and 1.20.1 mods): names, lore, books, enchantments, potions, banners, maps, spawn eggs and more that an old mod writes are real to the game and to new mods, and the other way round. Checked on a test server, only partly seen in a game client.
- **1.20.1 add-ons of Iron's Spells 'n Spellbooks run on its 1.21.1 version.** Learning and casting spells, staffs, swords and a summon were tried in a game client with some of the add-ons.
- **1.12.2 add-ons of Tinkers' Construct work with the original 1.7.10 Tinkers' Construct:** their materials, traits and modifiers (tried in a game client with PlusTiC and Tinkers' Addons). Their traits now count on arrows, bolts and thrown weapons too; that part is not checked by us in a game yet.
- **Items and blocks of old mods in the inventory should no longer look too dark** (1.7.10, 1.12.2 and the versions that run on them, Beta 1.7.3, 1.14.4). Not yet compared side by side in the game.
- **Enchantments of old mods do more:** their protection, their effects after a hit, the levels they add to vanilla enchantments (1.12.2) and a mod's own enchanting table (1.12.2). Not yet tried in the game.
- **PortalMod (1.16.5) works better:** opening the inventory no longer crashes and the portal gun has its model (seen in a game client). The all-black world and many of the mod's smaller hooks have fixes that are not checked in the game yet.
- **Mods that change a player's or mob's size no longer need Pehkui** (1.7.10, 1.12.2 and older): the size goes through attributes of the game's own kind, for width, height and eye height. Tried in a game client with Fisk's Superheroes, Lucraft Core and Pym Tech.
- **Worn armour of 1.7.10 and 1.12.2 mods sits where the mod put it,** for example Construct's Armory's boots and leggings. Not yet checked in the game.
- **1.14.4 and 1.15.2 (early alpha):** much more of the drawing and custom models works, and the structures of these mods generate. In a server test all 12 structures of a 1.14.4 mod were built.
- **1.16.5 to 1.20.1:** many more of the changes mods make to the game's own code apply again, also with Sodium 0.8 installed.
- **1.8.9:** world types, chunk generators and dimensions of 1.8 mods run, and blocks and items that name themselves are registered under the right name.
- **Worlds start again with mods that replace vanilla biomes with files in an old format** (1.14.4 to 1.20.1).
- **1.12.2 camera monitors show places far away**, and their picture is lit right under a shader pack. Tried in a game client with SecurityCraft and Complementary Reimagined.
- **New land in dimensions of 1.7.10 and 1.12.2 mods is closer to the original:** the ground of 1.7.10 dimensions has the original's thickness again, clay no longer lies in dry ground (1.12.2), and dungeons no longer move what is placed after them. Compared with the original servers in Twilight Forest worlds of one seed. Land that is already there stays as it is, so a small step can show where new land begins.
