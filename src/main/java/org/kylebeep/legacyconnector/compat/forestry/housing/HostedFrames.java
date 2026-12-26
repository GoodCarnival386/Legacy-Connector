package org.kylebeep.legacyconnector.compat.forestry.housing;

import forestry.api.apiculture.IBeeHousing;
import forestry.api.apiculture.IBeeModifier;
import forestry.api.apiculture.genetics.IBee;
import forestry.api.apiculture.hives.IHiveFrame;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.compat.forestry.ForestryBridge;
import org.kylebeep.legacyconnector.compat.forestry.genetics.AlleleRegistry;
import org.kylebeep.legacyconnector.compat.forestry.genetics.ModernGenomes;
import org.kylebeep.legacyconnector.v1_7_10.bridge.ItemBridge;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyItemHolder;

/** Hive frames of legacy mods as Forestry CE's: its apiary takes only items whose modern class is a frame ({@code ApiaryHostedFramesMixin} asks here). */
public final class HostedFrames {
    private static final Map<Item, IHiveFrame> FRAMES = new ConcurrentHashMap<>();

    private HostedFrames() {}

    /** The frame a legacy mod's item is, or null. */
    public static IHiveFrame of(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof LegacyItemHolder) || !ForestryBridge.active()) return null;
        return ItemBridge.legacyItemOf(stack) instanceof legacyconnector.v1_7_10.forestry.api.apiculture.IHiveFrame frame
                ? FRAMES.computeIfAbsent((Item) frame, k -> new Hosted(frame)) : null;
    }

    private static final class Hosted implements IHiveFrame {
        private final legacyconnector.v1_7_10.forestry.api.apiculture.IHiveFrame frame;
        private boolean failed;

        Hosted(legacyconnector.v1_7_10.forestry.api.apiculture.IHiveFrame frame) {
            this.frame = frame;
        }

        @Override
        public ItemStack frameUsed(IBeeHousing housing, ItemStack stack, IBee queen, int wear) {
            try {
                return Housings.modern(frame.frameUsed(Housings.legacy(housing), Housings.legacy(stack), ModernGenomes.toLegacy(queen), wear));
            } catch (RuntimeException | LinkageError e) {
                failed("frameUsed", e);
                // what Forestry's own frames do
                if (!stack.isDamageableItem()) return stack;
                stack.setDamageValue(stack.getDamageValue() + wear);
                return stack.getDamageValue() >= stack.getMaxDamage() ? ItemStack.EMPTY : stack;
            }
        }

        @Override
        public IBeeModifier getBeeModifier(ItemStack stack) {
            try {
                var modifier = frame.getBeeModifier();
                if (modifier != null) return Housings.modernModifier(modifier);
            } catch (RuntimeException | LinkageError e) {
                failed("getBeeModifier", e);
            }
            return new IBeeModifier() {};
        }

        private void failed(String what, Throwable e) {
            if (!failed) AlleleRegistry.LOG.warn("{} of the hive frame {} failed", what, frame, e);
            failed = true;
        }
    }
}
