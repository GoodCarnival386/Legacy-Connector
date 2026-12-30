package org.kylebeep.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import org.kylebeep.legacyconnector.util.OwnMethods;

/** Whether a vein in stone can take the place of an ore: a mod's ore that says so ({@code isReplaceableOreGen}), or one a data pack lists with the rock. */
public final class OresGivingWay1710 {
    private OresGivingWay1710() {}

    private static volatile Boolean known;

    private static final ClassValue<Boolean> DECIDES = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != Block.class; c = c.getSuperclass()) {
                if (OwnMethods.declaresAny(c, m -> m.name().equals("isReplaceableOreGen") || m.name().equals("isGenMineableReplaceable"))) return true;
            }
            return false;
        }
    };

    public static boolean any() {
        Boolean k = known;
        if (k == null) known = k = find();
        return k;
    }

    /** The tags were loaded again. */
    public static void forget() {
        known = null;
    }

    private static boolean find() {
        for (var modern : BuiltInRegistries.BLOCK) {
            BlockState state = modern.defaultBlockState();
            if (!state.is(Tags.Blocks.ORES)) continue;
            if (state.is(BlockTags.STONE_ORE_REPLACEABLES) || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)) return true;
            Block legacy = BlockBridge.legacyBlock(state);
            if (legacy != null && DECIDES.get(legacy.getClass())) return true;
        }
        return false;
    }
}
