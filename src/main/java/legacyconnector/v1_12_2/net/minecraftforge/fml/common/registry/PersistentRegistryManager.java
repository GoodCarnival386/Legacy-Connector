package legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry;

import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import legacyconnector.v1_12_2.net.minecraftforge.registries.RegistryBuilder;

/**
 * Forge 1.9 and 1.10 created a mod's own registry here ({@code RegistryBuilder} exists since 1.10). The add callback is bridged from its 1.10 shape by the
 * loader; the clear and create callbacks are not called: no jar at hand shows their old shape, the known callers pass null.
 */
public final class PersistentRegistryManager {
    private PersistentRegistryManager() {}

    public static <I extends IForgeRegistryEntry<I>> FMLControlledNamespacedRegistry<I> createRegistry(ResourceLocation registryName, Class<I> registryType,
            ResourceLocation defaultObjectKey, int minId, int maxId, boolean persist, IForgeRegistry.AddCallback<I> addCallback, IForgeRegistry.ClearCallback<I> clearCallback,
            IForgeRegistry.CreateCallback<I> createCallback) {
        RegistryBuilder<I> builder = new RegistryBuilder<I>().setName(registryName).setType(registryType).setIDRange(minId, maxId);
        if (defaultObjectKey != null) builder.setDefaultKey(defaultObjectKey);
        if (addCallback != null) builder.add(addCallback);
        return new FMLControlledNamespacedRegistry<>(builder.create());
    }
}
