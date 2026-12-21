package legacyconnector.v1_20_1.net.minecraftforge.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** Forge 1.20.1's registry manager: {@code ACTIVE} answers registries by name. */
public final class RegistryManager {
    public static final RegistryManager ACTIVE = new RegistryManager("active");
    public static final RegistryManager VANILLA = new RegistryManager("vanilla");
    public static final RegistryManager FROZEN = new RegistryManager("frozen");
    private final String name;

    private RegistryManager(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <V> ForgeRegistry<V> getRegistry(ResourceLocation key) {
        var reg = net.minecraft.core.registries.BuiltInRegistries.REGISTRY.get(key);
        if (reg == null && key != null && ENCHANTMENT.equals(key.toString())) {
            // a registry Forge kept static and 1.21.1 made data-driven (enchantments): the legacy registry that ForgeRegistries.ENCHANTMENTS reads, whose
            // lookups also answer the world's entries (and stand-ins before a world exists)
            return (ForgeRegistry<V>) (Object) ForgeRegistries.ENCHANTMENTS;
        }
        if (reg == null && key != null && BIOME.equals(key.toString())) {
            // biomes: a Forge registry up to 1.20.1 (ForgeRegistries.BIOMES), data-driven in 1.21.1: the legacy registry ForgeRegistries.BIOMES reads, which
            // answers the world's biomes and, before a world exists, the game's and mods' own (a mod's config reload resolving biome names at server start)
            return (ForgeRegistry<V>) (Object) ForgeRegistries.BIOMES;
        }
        // a registry a legacy mod made in the running NewRegistryEvent: NeoForge adds it to the registry of registries after the event
        if (reg == null) reg = org.kylepitcock.legacyconnector.v1_16_5.migrate.Registry1165.made(key);
        return reg == null ? null : ForgeRegistryWrapper.of((net.minecraft.core.Registry) reg);
    }

    private static final String ENCHANTMENT = "minecraft:enchantment";
    private static final String BIOME = "minecraft:worldgen/biome";

    public <V> ForgeRegistry<V> getRegistry(ResourceKey<? extends net.minecraft.core.Registry<V>> key) {
        return getRegistry(key.location());
    }

    public <V> ResourceLocation getName(IForgeRegistry<V> registry) {
        return registry.getRegistryName();
    }
}
