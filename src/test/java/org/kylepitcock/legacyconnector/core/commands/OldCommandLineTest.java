package org.kylepitcock.legacyconnector.core.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The words of command lines mods up to 1.12.2 run; the names come from a stand-in for the registries. */
class OldCommandLineTest {
    private static final OldCommandLine.Names NAMES = new OldCommandLine.Names() {
        @Override
        public String entity(String name, String tag) {
            return name.equals("nobody") ? null : "minecraft:" + name.toLowerCase() + (tag.isEmpty() ? "" : " " + tag);
        }

        @Override
        public String entityType(String name) {
            return "minecraft:" + name.toLowerCase();
        }

        @Override
        public String item(String name, int damage, String tag) {
            return name + "/" + damage + tag;
        }

        @Override
        public String itemType(String name, int damage) {
            return name + "/" + damage;
        }

        @Override
        public String block(String name, String data, String tag) {
            return name + "[data=" + data + "]" + tag;
        }

        @Override
        public String effect(String name) {
            return name.equals("1") ? "minecraft:speed" : null;
        }
    };

    private static void line(String now, String old) {
        assertEquals(now, OldCommandLine.translate(old, NAMES));
    }

    @Test
    void summon() {
        line("summon minecraft:zombie ~ ~1 ~ {CustomName:\"A  B\"}", "/summon Zombie ~ ~1 ~ {CustomName:\"A  B\"}");
        line("summon minecraft:boat 1 2 3", "/summon Boat 1 2 3");
        line("summon minecraft:bat", "summon Bat");
        line("summon nobody ~ ~ ~", "summon nobody ~ ~ ~");
    }

    @Test
    void itemsAndBlocks() {
        line("give @p[distance=..5] minecraft:wool/14{a:1 } 2", "/give @p[r=5] minecraft:wool 2 14 {a:1 }");
        line("give Bob minecraft:stone/0", "give Bob minecraft:stone");
        line("give @p minecraft:stick[custom_data={a:1}] 2", "give @p minecraft:stick[custom_data={a:1}] 2");
        line("clear Bob dye/4 0", "clear Bob dye 4 0");
        line("clear Bob dye/-1", "clear Bob dye -1 -1");
        line("setblock ~-2 ~1 ~0 minecraft:wall_sign[data=2]{Text1:\"a b\"} replace", "/setblock ~-2 ~1 ~0 minecraft:wall_sign 2 replace {Text1:\"a b\"}");
        line("setblock 1 2 3 stone[data=] keep", "setblock 1 2 3 stone keep");
        line("setblock 1 2 3 oak_log[axis=x]", "setblock 1 2 3 oak_log[axis=x]");
        line("fill 0 0 0 1 1 1 wool[data=3] replace stone", "fill 0 0 0 1 1 1 wool 3 replace stone");
        line("fill 0 0 0 1 1 1 wool[data=3] replace stone[data=1]", "fill 0 0 0 1 1 1 wool 3 replace stone 1");
        line("fill 0 0 0 1 1 1 chest[data=3]{Items:[]} hollow", "fill 0 0 0 1 1 1 chest 3 hollow {Items:[]}");
    }

    @Test
    void numbersAndUnits() {
        line("effect give @a minecraft:speed 30 2 true", "effect @a 1 30 2 true");
        line("effect clear Bob minecraft:speed", "effect Bob 1 0");
        line("effect clear Bob", "effect Bob clear");
        line("effect give @s minecraft:speed 5", "effect give @s minecraft:speed 5");
        line("experience add Bob 5 levels", "xp 5L Bob");
        line("experience add @s -3 points", "/xp -3");
        line("gamemode creative @p", "/gamemode 1 @p");
        line("gamemode survival Bob", "gamemode s Bob");
        line("difficulty hard", "difficulty 3");
        line("weather thunder 20000s", "/weather thunder 20000");
        line("weather clear", "/weather clear");
        line("time set 15000", "/time set 15000");
        line("scoreboard objectives add deaths deathCount \"Death Counter\"", "/scoreboard objectives add deaths deathCount Death Counter");
        line("scoreboard objectives setdisplay list deaths", "/scoreboard objectives setdisplay list deaths");
    }

    @Test
    void execute() {
        line("execute as Bob at @s run say  hi", "/execute Bob ~ ~ ~ say  hi");
        line("execute as @a[distance=..3] at @s positioned ~ ~1 ~ if block ~ ~-1 ~ stone run gamemode creative Bob",
                "execute @a[r=3] ~ ~1 ~ detect ~ ~-1 ~ stone -1 /gamemode 1 Bob");
        line("execute as @s in minecraft:the_end run tp 1 2 3", "/execute as @s in minecraft:the_end run tp 1 2 3");
    }

    @Test
    void selectors() {
        line("kill @e[type=minecraft:zombie,limit=2,sort=nearest]", "kill @e[type=Zombie,c=2]");
        line("kill @e[type=!player,x=1,y=2,z=3,dx=4,dy=5,dz=6]", "kill @e[type=!player,x=1,y=2,z=3,dx=4,dy=5,dz=6]");
        line("say @a[distance=2..10,level=..30,x=1,y=2,z=3,gamemode=!creative,scores={kills=2..,deaths=..5}] won",
                "say @a[1,2,3,10,rm=2,l=30,m=!1,score_kills_min=2,score_deaths=5] won");
        line("tellraw @a {\"text\":\"@p[r=5]  x\"}", "tellraw @a {\"text\":\"@p[r=5]  x\"}");
        assertNull(OldCommandLine.gameMode("x"));
    }

    @Test
    void anythingElseStays() {
        for (String s : new String[] {"", "say", "say two  words", "mymod give 1 2 3", "summon"}) line(s, s);
    }
}
