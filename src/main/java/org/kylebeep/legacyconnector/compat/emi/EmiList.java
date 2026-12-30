package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;
import org.kylebeep.legacyconnector.compat.nei.TechnicalItems;
import org.kylebeep.legacyconnector.core.data.CompatComponents;
import org.slf4j.LoggerFactory;

/** EMI's item list as mods set NEI's: stacks they added, stacks they hid (while playing too) and further names for the search. */
public final class EmiList {
    private static final String STACK_LIST = "dev.emi.emi.registry.EmiStackList";
    private static List<ItemStack> unnamed = List.of();

    private EmiList() {}

    static void register(EmiRegistry registry) {
        unnamed = TechnicalItems.unnamed();
        if (!filtersLive()) {
            var hidden = hidden();
            registry.removeEmiStacks(s -> hides(hidden, s.getItemStack()));
        }
        List<ItemStack> listed = NeiBridge.listedItems();
        Set<Item> relisted = NeiBridge.relistedItems();
        if (!relisted.isEmpty()) {
            // these items show the stacks their mod chose and no other; EMI asks this of the added ones too
            registry.removeEmiStacks(s -> {
                ItemStack stack = s.getItemStack();
                return relisted.contains(stack.getItem()) && listed.stream().noneMatch(l -> ItemStack.isSameItemSameComponents(l, stack));
            });
        }
        for (EmiStack s : EmiInside.missing(listed.stream().map(EmiStack::of).toList(), EmiInside.known())) registry.addEmiStack(s);
        NeiBridge.aliases().forEach((stack, names) -> {
            EmiIngredient of = EmiStack.of(stack);
            for (String name : names) registry.addAlias(of, Component.literal(name));
        });
    }

    /** The hidden stacks by item: the legacy damage of each, null for a stack without one. */
    static Map<Item, Set<Integer>> hidden() {
        Map<Item, Set<Integer>> out = new HashMap<>();
        for (List<ItemStack> stacks : List.of(NeiBridge.hiddenItems(), unnamed)) {
            for (ItemStack s : stacks) if (!s.isEmpty()) out.computeIfAbsent(s.getItem(), k -> new HashSet<>()).add(s.get(CompatComponents.legacyMeta()));
        }
        return out;
    }

    static boolean hides(Map<Item, Set<Integer>> hidden, ItemStack stack) {
        if (stack.isEmpty()) return false;
        Set<Integer> metas = hidden.get(stack.getItem());
        return metas != null && metas.contains(stack.get(CompatComponents.legacyMeta()));
    }

    /** What EMI shows of its list ({@code mixin.compat.EmiStackListMixin}), without the stacks hidden now. */
    public static List<EmiStack> shown(List<EmiStack> stacks) {
        if (stacks == null || !NeiBridge.emiNative()) return stacks;
        var hidden = hidden();
        if (hidden.isEmpty()) return stacks;
        List<EmiStack> out = new ArrayList<>(stacks.size());
        for (EmiStack s : stacks) if (!hides(hidden, s.getItemStack())) out.add(s);
        return out;
    }

    /** Whether this EMI makes the shown list in a step of its own, which can be done again while playing. */
    private static boolean filtersLive() {
        try {
            Class.forName(STACK_LIST).getMethod("bakeFiltered");
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    /** The hidden stacks changed: the shown list again, then the search and the panel over it, as when a player hides a stack in EMI. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void refresh() {
        if (!filtersLive()) return;
        try {
            Class.forName(STACK_LIST).getMethod("bakeFiltered").invoke(null);
            Class sidebar = Class.forName("dev.emi.emi.config.SidebarType");
            Class.forName("dev.emi.emi.screen.EmiScreenManager").getMethod("repopulatePanels", sidebar).invoke(null, Enum.valueOf(sidebar, "INDEX"));
            Class.forName("dev.emi.emi.search.EmiSearch").getMethod("update").invoke(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/NEI").warn("EMI's item list could not follow a hidden item: {}", e.toString());
        }
    }
}
