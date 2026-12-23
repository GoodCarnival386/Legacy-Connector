package org.kylepitcock.legacyconnector.fabric.v1_20_1;

/** Fabric API's {@code ModelLoadingRegistry} of 1.20.1 (deprecated there): the extra models go through a {@code ModelLoadingPlugin}. */
public interface LegacyModelLoadingRegistry {
    LegacyModelLoadingRegistry INSTANCE = FabricModels::extraModels;

    void registerModelProvider(LegacyExtraModelProvider provider);
}
