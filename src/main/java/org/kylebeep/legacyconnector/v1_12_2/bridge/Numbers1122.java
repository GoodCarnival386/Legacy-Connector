package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.event.FMLModIdMappingEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import org.kylebeep.legacyconnector.core.numbers.SavedNumbers;
import org.kylebeep.legacyconnector.core.numbers.WorldNumbers;

/** The world's numbers of 1.12.2 blocks, items, potions and enchantments (Forge's {@code GameData.injectSnapshot} and {@code revertToFrozen}). */
public final class Numbers1122 implements SavedNumbers.Lane {
    /** The modern game's items and blocks while no world is open: this and their place in the modern registry. */
    static final int MODERN = 20000;
    /** GameData: blocks up to 4095, items 4096 to 31999, potions up to 255, enchantments up to 32766. The game's own keep the numbers they had. */
    private static final WorldNumbers.Space BLOCKS = new WorldNumbers.Space(256, 4096, 4096, n -> false);
    private static final WorldNumbers.Space ITEMS = new WorldNumbers.Space(4096, 4096, 32000, n -> false);
    private static final WorldNumbers.Space POTIONS = new WorldNumbers.Space(28, 28, 256, n -> false);
    private static final WorldNumbers.Space ENCHANTMENTS = new WorldNumbers.Space(72, 72, 32767, n -> false);

    private final Consumer<FMLModIdMappingEvent> toMods;

    public Numbers1122(Consumer<FMLModIdMappingEvent> toMods) {
        this.toMods = toMods;
    }

    @Override
    public String version() {
        return "1.12.2";
    }

    @Override
    public Map<String, WorldNumbers> build(Map<String, WorldNumbers.Saved> saved, boolean older) {
        // a world from before this table has nothing to keep: the numbers were the order in which things were registered or first asked for, and nothing recorded it
        Map<String, WorldNumbers> out = new LinkedHashMap<>();
        out.put("block", WorldNumbers.build(BLOCKS, blocks(), saved.getOrDefault("block", WorldNumbers.Saved.NONE), false, n -> n < 256));
        out.put("item", WorldNumbers.build(ITEMS, items(), saved.getOrDefault("item", WorldNumbers.Saved.NONE), false, n -> n < 4096));
        out.put("potion", WorldNumbers.build(POTIONS, Registries1122.POTIONS.mcc$ownNumbers(), saved.getOrDefault("potion", WorldNumbers.Saved.NONE), false, n -> n < 28));
        out.put("enchantment", WorldNumbers.build(ENCHANTMENTS, Registries1122.ENCHANTMENTS.mcc$ownNumbers(), saved.getOrDefault("enchantment", WorldNumbers.Saved.NONE), false, n -> n < 72));
        return out;
    }

    private static List<WorldNumbers.Entry> blocks() {
        List<WorldNumbers.Entry> out = Registries1122.BLOCKS.mcc$ownNumbers(), known = new ArrayList<>();
        for (var modern : BuiltInRegistries.BLOCK) {
            if (modern instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block) continue;
            var id = BuiltInRegistries.BLOCK.getKey(modern);
            int place = BuiltInRegistries.BLOCK.getId(modern);
            // what 1.12.2 had has its number through its old name and comes last
            boolean had = org.kylebeep.legacyconnector.core.flatten.VanillaFlattening.nearestLegacyKey(modern.defaultBlockState()) >= 0;
            boolean low = !had && id.getNamespace().equals("minecraft");
            (had ? known : out).add(new WorldNumbers.Entry(id.toString(), true, place, MODERN + place, low ? WorldNumbers.Place.LOW : WorldNumbers.Place.PLAIN));
        }
        out.addAll(known);
        return out;
    }

    private static List<WorldNumbers.Entry> items() {
        List<WorldNumbers.Entry> out = Registries1122.ITEMS.mcc$ownNumbers(), known = new ArrayList<>();
        var old = org.kylebeep.legacyconnector.core.flatten.VanillaFlattening.reverseItems(VanillaNumbers1122.ITEMS.keySet().stream().map(n -> "minecraft:" + n).toList());
        for (var modern : BuiltInRegistries.ITEM) {
            if (modern == net.minecraft.world.item.Items.AIR || hosts(modern)) continue;
            int place = BuiltInRegistries.ITEM.getId(modern);
            (old.containsKey(modern) ? known : out).add(new WorldNumbers.Entry(BuiltInRegistries.ITEM.getKey(modern).toString(), true, place, MODERN + place, WorldNumbers.Place.PLAIN));
        }
        out.addAll(known);
        return out;
    }

    /** Whether the modern item is a 1.12.2 mod's: that one has a number of its own. */
    static boolean hosts(net.minecraft.world.item.Item modern) {
        return modern instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item || modern instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockItem
                || modern instanceof org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BucketItem;
    }

    @Override
    public void use(Map<String, WorldNumbers> tables, boolean tell) {
        Registries1122.useNumbers(tables);
        legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer.mcc$forgetNumbers();
        legacyconnector.v1_12_2.net.minecraft.stats.StatList.mcc$renumber();
        if (!tell) return;
        Map<ResourceLocation, Map<ResourceLocation, Integer[]>> moved = new LinkedHashMap<>();
        if (tables != null) {
            // Forge names every registry a world keeps, also one in which nothing moved
            for (String kept : new String[] {"blocks", "items", "potions", "biomes", "soundevents", "potiontypes", "enchantments", "entities", "villagerprofessions"}) {
                Map<ResourceLocation, Integer[]> of = new LinkedHashMap<>();
                WorldNumbers table = tables.get(kept.substring(0, kept.length() - 1));
                if (table != null) table.moved().forEach((name, n) -> of.put(new ResourceLocation(name), new Integer[] {n[0], n[1]}));
                moved.put(new ResourceLocation("minecraft", kept), of);
            }
        }
        toMods.accept(new FMLModIdMappingEvent(moved, tables == null));
    }
}
