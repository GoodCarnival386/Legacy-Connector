<!-- The biggest changes since the last stable release, as bullets. Both the nightly and the Release workflow print this file at the top of the release notes, -->
<!-- in a section "Biggest changes", above the full commit list. Add a bullet when something big lands; empty the list (keep these comments) after a stable release. -->

- **Worlds with old mods are safer:** when a mod cannot read its saved data, a copy is kept before anything replaces it, and a mod that fails while saving keeps what it saved last and no longer stops the rest (1.7.10, 1.12.2 and the versions that run on them; data on players, creatures and machines up to 1.20.1, also when the mod cannot read it).
- **Machines of 1.12.2 mods keep what is in them:** a change the mod never announced to the game was lost when you left the world (1.8.9 to 1.12.2 and Beta 1.7.3).
- **Empty machine slots of 1.13.2 to 1.20.1 mods take a whole stack again** instead of one item at a time.
- **Mobs, potions and explosions of 1.7.10 and 1.12.2 mods follow the mod's own rules more closely:** what a mob is immune to, how far away it is drawn, which blocks its explosion spares, and what a potion changes.
- **Playing on someone else's server works better for 1.7.10 and 1.12.2 mods:** smelting lookups, messages and calls for "the server" behave as they did on Forge when you are only a player there.
- **Terrain mods get their way again:** when a 1.7.10 or 1.12.2 mod switches off trees, flowers, lava lakes and similar features, the matching modern ones stay away too.
- **Wrong library version is explained:** when a 1.20.1 mod needs the old build of a library such as Mantle but the 1.21.1 build is installed, console and chat say which one to install. A broken part of a mod no longer fails again on every jump or tick.
- **Portal Gun for 1.4.7 loads**, with its crosshair.
- **SignPicture (1.12.2) places its picture signs**, and mods with a sign renderer of their own draw the game's signs.
- **Everything craftable from mods for 1.6.4 and older is in the creative tab**, also what the mod itself never listed there.
- **Player poses of mods using Render Player API** (1.8.9 to 1.11.2), such as the Skateboarding Mod, show on the player.
- **Fabric 1.20.1 mods built on Architectury start:** they no longer stop the game while it loads, and their registries, screen events and mod list work.
- **1.12.2 mods hear of more that happens in the game:** drawn tooltips (food values, for example), nether portals, arrow and fireball hits, beds and doors being placed.
- **More 1.16.5 to 1.20.1 functions work** that were missing before, used by Vampirism, The Bumblezone, Minecraft Transit Railway, Ice and Fire, Goety and others.
- **Chests moved by RedPower frames keep their contents** (1.4.7), and RedPower loads all of its parts in packs.
- **1.12.2 mobs spawn where their mod wants them:** fish in water, lava mobs in lava, instead of always on the ground.
- **Fisk's Superheroes (1.7.10):** you can walk into an open suit, sounds of hero packs load in a running game, and War Machine's shoulder gun points ahead.
- **1.7.10 and 1.12.2 machines and doors no longer show their inner sides,** and 1.7.10 machines face the right way in the inventory.
- **IC2 Classic (1.19.2) finishes its setup:** reactor planner, wiki and Curios support.
- **Crash fixes:** PortalMod's antlines on walls, Crazy Diamond in Ripples of the Past, AcademyCraft at the start, and a freeze with Madoka Magica in superflat worlds.
- **Mods for 1.3.2 and older draw their furniture and other shaped blocks properly,** with their own textures instead of full cubes.
- **Sounds that an old mod stops and starts again at once are heard,** such as the TV channels of MrCrayfish's Furniture Mod.
- **More 1.13.2 to 1.15.2 mods load,** with many functions added that those versions had and later ones dropped.
- **Dedicated servers no longer stop** over a mod's creative tab (ValkyrieLib), Biomes O' Plenty's blood (1.18.2) or Ice and Fire's items (1.17.1), and Minecraft Comes Alive's villagers work on 1.19.2.
- **Fabric mods that use Fabric-ASM load.**
