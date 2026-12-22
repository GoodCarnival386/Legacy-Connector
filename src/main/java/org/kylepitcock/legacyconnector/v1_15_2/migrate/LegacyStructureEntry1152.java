package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.kylepitcock.legacyconnector.v1_17_1.world.structure.StructureFeature1171;

/**
 * The entry of a 1.14/1.15 structure in the feature registry: a structure was a feature until 1.16, so mods register theirs with
 * {@code ForgeRegistries.FEATURES}, which on 1.21.1 holds features only (a structure is a structure type). This feature holds the structure's place
 * there and places nothing; the structure itself joins the structure type registry under the same id once the mods have registered
 * ({@link #registerStructures}), and a registry object of the entry answers the structure ({@link #unwrap}).
 */
public final class LegacyStructureEntry1152 extends Feature<NoneFeatureConfiguration> {
    private static final Map<StructureFeature1171<?>, LegacyStructureEntry1152> ENTRIES = Collections.synchronizedMap(new WeakHashMap<>());

    final StructureFeature1171<?> structure;

    private LegacyStructureEntry1152(StructureFeature1171<?> structure) {
        super(NoneFeatureConfiguration.CODEC);
        this.structure = structure;
    }

    /** What {@code registry} holds for {@code value}: this entry for a structure registered as a feature, else the value itself. */
    public static Object entry(ResourceKey<?> registry, Object value) {
        if (!(value instanceof StructureFeature1171<?> s) || !Registries.FEATURE.equals(registry)) return value;
        return ENTRIES.computeIfAbsent(s, LegacyStructureEntry1152::new);
    }

    /** The structure of an entry, any other value as it is. */
    public static Object unwrap(Object value) {
        return value instanceof LegacyStructureEntry1152 e ? e.structure : value;
    }

    /** After the mods' registry events: the structures registered as features become structure types of the same id. */
    public static void registerStructures() {
        if (ENTRIES.isEmpty()) return;
        for (var e : java.util.List.copyOf(BuiltInRegistries.FEATURE.entrySet())) {
            if (!(e.getValue() instanceof LegacyStructureEntry1152 entry) || BuiltInRegistries.STRUCTURE_TYPE.getKey(entry.structure) != null) continue;
            org.kylepitcock.legacyconnector.v1_20_1.migrate.MiscCompat.registerLate(BuiltInRegistries.STRUCTURE_TYPE, e.getKey().location(), entry.structure);
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return false;
    }
}
