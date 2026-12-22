package org.kylepitcock.legacyconnector.v1_12_2.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;
import org.kylepitcock.legacyconnector.util.LegacyCallers;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122BlockItem;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122Item;

/**
 * 1.8 to 1.14.4 drew every item model blended ({@code RenderItem.renderItemModel}: alpha test at 0.1, then blend), whatever layer its block is drawn
 * in; the block's layer only counted in the world. Since 1.15 a block item takes the sheet of its block's layer, so half transparent texels of an item
 * model of its own (a stained pane with an inventory model) came out opaque. The cut-out sheets become the blended one for items of those versions;
 * on an opaque texture both draw the same.
 */
public final class ItemBlend1122 {
    private ItemBlend1122() {}

    /** The render types to draw the stack's model with, given the ones the modern game chose. */
    public static List<RenderType> types(ItemStack stack, boolean cull, List<RenderType> chosen) {
        if (!blended(stack.getItem())) return chosen;
        return swap(chosen, ItemBlend1122::isCutout, cull ? Sheets.translucentCullBlockSheet() : Sheets.translucentItemSheet());
    }

    static boolean blended(Item item) {
        if (item instanceof Legacy1122BlockItem || item instanceof Legacy1122Item) return true;
        if (!(item instanceof BlockItem block)) return false;
        String source = LegacyCallers.sourceVersion(block.getBlock().getClass());
        return source.startsWith("1.14") || source.startsWith("1.13");
    }

    private static boolean isCutout(RenderType type) {
        return type == Sheets.cutoutBlockSheet() || type == NeoForgeRenderTypes.ITEM_LAYERED_CUTOUT.get() || type == NeoForgeRenderTypes.ITEM_LAYERED_CUTOUT_MIPPED.get();
    }

    /** {@code chosen} with every matching entry replaced, each result once; the same list when nothing matches. */
    static <T> List<T> swap(List<T> chosen, java.util.function.Predicate<T> match, T by) {
        boolean any = false;
        for (T t : chosen) any |= match.test(t);
        if (!any) return chosen;
        List<T> out = new ArrayList<>(chosen.size());
        for (T t : chosen) {
            T u = match.test(t) ? by : t;
            if (!out.contains(u)) out.add(u);
        }
        return out;
    }
}
