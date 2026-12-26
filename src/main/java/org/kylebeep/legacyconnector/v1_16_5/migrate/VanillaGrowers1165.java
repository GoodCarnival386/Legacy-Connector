package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import javax.annotation.Nullable;
import net.minecraft.world.level.block.grower.TreeGrower;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyTreeGrower;

/**
 * Mods up to 1.20.1 change how the game's saplings grow with a mixin on a grower class ({@code OakTreeGrower}, {@code DarkOakTreeGrower},
 * {@code AbstractTreeGrower} ...), which translates onto the stand-in of that class. 1.21.1's saplings use the {@code TreeGrower} constants and never
 * call the stand-ins, so a sapling asks the stand-in only when a mixin has changed it; vanilla and modern mods are otherwise left alone.
 */
public final class VanillaGrowers1165 {
    private VanillaGrowers1165() {}

    private static final ClassValue<Boolean> CHANGED = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                try {
                    for (Method m : c.getDeclaredMethods()) {
                        for (Annotation a : m.getDeclaredAnnotations()) {
                            if (a.annotationType().getName().endsWith(".MixinMerged")) return true;
                        }
                    }
                } catch (RuntimeException | LinkageError e) {
                    org.slf4j.LoggerFactory.getLogger("LegacyConnector/Trees").warn("cannot tell whether a mixin changed {}", c.getName(), e);
                }
            }
            return false;
        }
    };

    static boolean changed(Class<?> grower) {
        return CHANGED.get(grower);
    }

    /** The stand-in of a grower constant of the game as a 1.20.1 mod saw it, or a plain view for any other grower. */
    static LegacyTreeGrower view(TreeGrower host) {
        if (host == TreeGrower.OAK) return new OakTreeGrower1165();
        if (host == TreeGrower.BIRCH) return new BirchTreeGrower1165();
        if (host == TreeGrower.SPRUCE) return new SpruceTreeGrower1165();
        if (host == TreeGrower.JUNGLE) return new JungleTreeGrower1165();
        if (host == TreeGrower.ACACIA) return new AcaciaTreeGrower1165();
        if (host == TreeGrower.DARK_OAK) return new DarkOakTreeGrower1165();
        return new VanillaTreeGrower1165(host);
    }

    /** The stand-in that grows instead of the game's grower, or null when no mixin changed it. Called by {@code TreeGrowerLegacyMixin}. */
    @Nullable
    public static LegacyTreeGrower changedStandIn(TreeGrower host) {
        if (host != TreeGrower.OAK && host != TreeGrower.BIRCH && host != TreeGrower.SPRUCE && host != TreeGrower.JUNGLE && host != TreeGrower.ACACIA
                && host != TreeGrower.DARK_OAK) return null;
        LegacyTreeGrower standIn = view(host);
        return changed(standIn.getClass()) ? standIn : null;
    }
}
