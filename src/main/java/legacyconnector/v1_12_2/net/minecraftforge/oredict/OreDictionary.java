package legacyconnector.v1_12_2.net.minecraftforge.oredict;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;

/** The 1.12.2 ore dictionary: names to stacks (metadata {@link #WILDCARD_VALUE} matches any). */
public class OreDictionary {
    public static final int WILDCARD_VALUE = Short.MAX_VALUE;
    /** The list returned for names nobody registered (shared; mods compare against it). */
    public static final NonNullList<ItemStack> EMPTY_LIST = NonNullList.create();

    private static final List<String> ID_TO_NAME = new ArrayList<>();
    private static final Map<String, Integer> NAME_TO_ID = new HashMap<>();
    /** Index = ore id, like Forge's field of the same name (mods remove an ore by reflection: RebornCore's OreUtil.remove replaces the list at the id). */
    private static final List<NonNullList<ItemStack>> idToStack = new ArrayList<>();
    /** Forge's read-only copies of the same lists, and its other names of the two maps (CraftTweaker reads them by reflection, #393). */
    @SuppressWarnings("unused")
    private static final List<NonNullList<ItemStack>> idToStackUn = idToStack;
    @SuppressWarnings("unused")
    private static final List<String> idToName = ID_TO_NAME;
    @SuppressWarnings("unused")
    private static final Map<String, Integer> nameToId = NAME_TO_ID;

    static {
        VanillaOres.register();
        // modern ore blocks join the dictionary once tags are bound, as in the 1.7.10 one
        org.kylepitcock.legacyconnector.v1_12_2.bridge.ModernOres1122.init();
    }

    public static synchronized int getOreID(String name) {
        Integer id = NAME_TO_ID.get(name);
        if (id == null) {
            id = ID_TO_NAME.size();
            ID_TO_NAME.add(name);
            NAME_TO_ID.put(name, id);
            idToStack.add(NonNullList.create());
        }
        return id;
    }

    /** Forge rebuilt its stack-to-ids cache after registry changes; ids here are looked up from the live lists, so there is nothing to rebuild. */
    public static void rebakeMap() {
    }

    public static synchronized String getOreName(int id) {
        return id >= 0 && id < ID_TO_NAME.size() ? ID_TO_NAME.get(id) : "Unknown";
    }

    public static String[] getOreNames() {
        // names other legacy versions registered (CrossOreDict) get ids here too; looked up outside the lock, as the other versions lock theirs
        for (String name : org.kylepitcock.legacyconnector.v1_12_2.bridge.CrossVersion1122.foreignOreNames()) getOreID(name);
        synchronized (OreDictionary.class) {
            return ID_TO_NAME.toArray(new String[0]);
        }
    }

    public static boolean doesOreNameExist(String name) {
        synchronized (OreDictionary.class) {
            if (NAME_TO_ID.containsKey(name)) return true;
        }
        return org.kylepitcock.legacyconnector.v1_12_2.bridge.CrossVersion1122.foreignOreNames().contains(name);
    }

    public static int[] getOreIDs(ItemStack stack) {
        int[] own = ownOreIDs(stack);
        if (stack == null || stack.isEmpty()) return own;
        java.util.Set<String> foreign = new java.util.LinkedHashSet<>(org.kylepitcock.legacyconnector.v1_12_2.bridge.CrossVersion1122.foreignOreNames(stack));
        // the names of the item's modern tags (a modern mod's copper ingot in c:ingots/copper is ingotCopper), as the 1.7.10 dictionary has it
        foreign.addAll(org.kylepitcock.legacyconnector.v1_12_2.bridge.ModernOres1122.namesOf(stack));
        if (foreign.isEmpty()) return own;
        java.util.LinkedHashSet<Integer> ids = new java.util.LinkedHashSet<>();
        for (int id : own) ids.add(id);
        for (String name : foreign) ids.add(getOreID(name));
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }

    private static synchronized int[] ownOreIDs(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new int[0];
        List<Integer> ids = new ArrayList<>();
        for (int oreId = 0; oreId < idToStack.size(); oreId++) {
            for (ItemStack ore : idToStack.get(oreId)) {
                if (!ore.isEmpty() && itemMatches(ore, stack, false)) {
                    ids.add(oreId);
                    break;
                }
            }
        }
        int[] out = new int[ids.size()];
        for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
        return out;
    }

    public static NonNullList<ItemStack> getOres(String name) {
        return getOres(name, true);
    }

    public static NonNullList<ItemStack> getOres(String name, boolean alwaysCreateEntry) {
        NonNullList<ItemStack> out = NonNullList.create();
        synchronized (OreDictionary.class) {
            Integer id = alwaysCreateEntry ? Integer.valueOf(getOreID(name)) : NAME_TO_ID.get(name);
            if (id != null) for (ItemStack s : idToStack.get(id)) if (!s.isEmpty()) out.add(s);
        }
        // what other legacy versions registered under the name (CrossOreDict), as 1.12.2 stacks; outside the lock (the other versions lock theirs)
        org.kylepitcock.legacyconnector.v1_12_2.bridge.CrossVersion1122.addForeignOres(name, out);
        // modern items carrying the name's tag (any modern mod's copper ingot for ingotCopper), once tags are bound
        org.kylepitcock.legacyconnector.v1_12_2.bridge.ModernOres1122.addTagged(name, out);
        return out;
    }

    /** The ore id's stacks, with what other versions and modern tags have under its name, as {@link #getOres(String)} (the 1.7.10 dictionary answers both alike). */
    public static NonNullList<ItemStack> getOres(Integer id) {
        String name;
        synchronized (OreDictionary.class) {
            if (id == null || id < 0 || id >= idToStack.size()) return NonNullList.create();
            name = ID_TO_NAME.get(id);
        }
        return getOres(name, false);
    }

    public static boolean itemMatches(ItemStack target, ItemStack input, boolean strict) {
        if (input.isEmpty() && !target.isEmpty() || !input.isEmpty() && target.isEmpty()) return false;
        return target.getItem() == input.getItem()
                && (target.getMetadata() == WILDCARD_VALUE || target.getMetadata() == input.getMetadata() || (input.getMetadata() == WILDCARD_VALUE && !strict));
    }

    public static boolean containsMatch(boolean strict, List<ItemStack> inputs, ItemStack... targets) {
        for (ItemStack input : inputs) for (ItemStack target : targets) if (itemMatches(target, input, strict)) return true;
        return false;
    }

    public static void registerOre(String name, Item ore) {
        registerOre(name, new ItemStack(ore));
    }

    public static void registerOre(String name, Block ore) {
        registerOre(name, new ItemStack(ore));
    }

    public static void registerOre(String name, ItemStack ore) {
        if (ore == null || ore.isEmpty()) return;
        int id = getOreID(name);
        synchronized (OreDictionary.class) {
            for (ItemStack have : idToStack.get(id)) if (ItemStack.areItemsEqual(have, ore)) return;
            idToStack.get(id).add(ore.copy());
        }
        org.kylepitcock.legacyconnector.core.crossversion.CrossOreDict.changed("1.12.2");
        MinecraftForge.EVENT_BUS.post(new OreRegisterEvent(name, ore));
    }

    public static synchronized Map<String, List<ItemStack>> mcc$registrations() {
        Map<String, List<ItemStack>> out = new LinkedHashMap<>();
        for (int i = 0; i < idToStack.size(); i++) {
            List<ItemStack> live = new ArrayList<>();
            for (ItemStack s : idToStack.get(i)) if (!s.isEmpty()) live.add(s);
            out.put(ID_TO_NAME.get(i), live);
        }
        return out;
    }

    public static class OreRegisterEvent extends Event {
        private final String name;
        private final ItemStack ore;

        public OreRegisterEvent(String name, ItemStack ore) {
            this.name = name;
            this.ore = ore;
        }

        public String getName() {
            return name;
        }

        public ItemStack getOre() {
            return ore;
        }
    }

    /** Forge's NonNullList form of {@link #containsMatch(boolean, List, ItemStack...)}. */
    public static boolean containsMatch(boolean strict, legacyconnector.v1_12_2.net.minecraft.util.NonNullList<ItemStack> inputs, ItemStack... targets) {
        return containsMatch(strict, (List<ItemStack>) inputs, targets);
    }
}
