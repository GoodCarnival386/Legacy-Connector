package legacyconnector.v1_7_10.codechicken.nei;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.ListMultimap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.regex.Pattern;
import legacyconnector.v1_7_10.codechicken.nei.api.ItemFilter;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;

/**
 * NEI's list of every item (a stack per item and subtype) and {@code itemMap}, the same stacks grouped by item (handlers expand a wildcard
 * damage through it); both filled by the NEI bridge before the mods' NEI plugins run.
 */
public class ItemList {
    public static List<ItemStack> items = new ArrayList<>();
    public static ListMultimap<Item, ItemStack> itemMap = ArrayListMultimap.create();
    /** Whether the list is filled. */
    public static volatile boolean loadFinished;
    /** NEI filtered its panel anew with this; the recipe viewer filters its own list whenever its search text changes. */
    public static final RestartableTask updateFilter = new RestartableTask("NEI Item Filtering") {
        @Override
        public void execute() {
        }

        @Override
        public synchronized void restart() {
        }
    };

    /** Sets {@link #items} and rebuilds {@link #itemMap} from it. */
    public static void mcc$fill(List<ItemStack> all) {
        ListMultimap<Item, ItemStack> map = ArrayListMultimap.create();
        for (ItemStack s : all) if (s != null && s.getItem() != null) map.put(s.getItem(), s);
        items = all;
        itemMap = map;
        ItemPanel.items = new ArrayList<>(all);
        loadFinished = true;
    }

    /** A stack of any damage becomes each entry of the item in the list (with its own amount), or the plain item when the list has none; empty ones go. */
    public static ItemStack[] expandPermutations(ItemStack[] stacks) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : stacks) {
            if (s == null || s.getItem() == null) continue;
            if (s.getItemDamage() != Short.MAX_VALUE) {
                out.add(s.copy());
                continue;
            }
            int size = ItemStack.mcc$get$stackSize(s);
            List<ItemStack> listed = itemMap.get(s.getItem());
            for (ItemStack one : listed) {
                ItemStack copy = one.copy();
                ItemStack.mcc$set$stackSize(copy, size);
                out.add(copy);
            }
            if (!listed.isEmpty()) continue;
            ItemStack plain = new ItemStack(s.getItem(), size);
            plain.setTagCompound(s.getTagCompound());
            out.add(plain);
        }
        return out.toArray(new ItemStack[0]);
    }

    // The item filters mods build their search and subset rules from.

    public static class EverythingItemFilter implements ItemFilter {
        @Override
        public boolean matches(ItemStack item) {
            return true;
        }
    }

    public static class NothingItemFilter implements ItemFilter {
        @Override
        public boolean matches(ItemStack item) {
            return false;
        }
    }

    /** What the filter refuses; everything without one. */
    public static class NegatedItemFilter implements ItemFilter {
        public ItemFilter filter;

        public NegatedItemFilter(ItemFilter filter) {
            this.filter = filter;
        }

        @Override
        public boolean matches(ItemStack item) {
            return filter == null || !filter.matches(item);
        }
    }

    /** Stacks whose name holds the pattern: the shown name, or the item's own under an anvil's. */
    public static class PatternItemFilter implements ItemFilter {
        public Pattern pattern;

        public PatternItemFilter(Pattern pattern) {
            this.pattern = pattern;
        }

        @Override
        public boolean matches(ItemStack item) {
            return found(item.getDisplayName()) || item.hasDisplayName() && found(item.getItem().getItemStackDisplayName(item));
        }

        private boolean found(String name) {
            String plain = EnumChatFormatting.getTextWithoutFormattingCodes(name);
            return plain != null && !plain.isEmpty() && pattern.matcher(plain).find();
        }
    }

    /** Stacks every filter of the list takes. A filter that throws counts as not there. */
    public static class AllMultiItemFilter implements ItemFilter {
        public List<ItemFilter> filters;

        public AllMultiItemFilter(List<ItemFilter> filters) {
            this.filters = filters;
        }

        public AllMultiItemFilter(ItemFilter... filters) {
            this(new LinkedList<>(Arrays.asList(filters)));
        }

        public AllMultiItemFilter() {
            this(new LinkedList<>());
        }

        @Override
        public boolean matches(ItemStack item) {
            for (ItemFilter filter : filters) {
                try {
                    if (filter != null && !filter.matches(item)) return false;
                } catch (Exception e) {
                    failed(filter, item, e);
                }
            }
            return true;
        }
    }

    /** Stacks at least one filter of the list takes. A filter that throws counts as not there. */
    public static class AnyMultiItemFilter implements ItemFilter {
        public List<ItemFilter> filters;

        public AnyMultiItemFilter(List<ItemFilter> filters) {
            this.filters = filters;
        }

        public AnyMultiItemFilter() {
            this(new LinkedList<>());
        }

        @Override
        public boolean matches(ItemStack item) {
            for (ItemFilter filter : filters) {
                try {
                    if (filter != null && filter.matches(item)) return true;
                } catch (Exception e) {
                    failed(filter, item, e);
                }
            }
            return false;
        }
    }

    private static final java.util.Set<Class<?>> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Once per filter class: a search asks it for every item there is. */
    private static void failed(ItemFilter filter, ItemStack item, Exception e) {
        if (FAILED.add(filter.getClass())) NEIClientConfig.logger.error("Item filter {} failed for {}", filter.getClass().getName(), item, e);
    }
}
