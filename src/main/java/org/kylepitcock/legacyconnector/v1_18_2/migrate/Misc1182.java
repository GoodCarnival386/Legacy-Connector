package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.mojang.serialization.Codec;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.util.StringRepresentable;
import net.neoforged.bus.api.BusBuilder;

/** Small Forge 1.18.2 / Minecraft 1.18.2 members whose shape changed by 1.21.1 (forward stage B call rows). */
public final class Misc1182 {
    private Misc1182() {}

    /** 1.18.2's {@code StringRepresentable.fromEnum(values, byName)}: 1.19 finds the constant by its serialized name itself. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Codec<?> fromEnum(Supplier values, Function byName) {
        return StringRepresentable.fromEnum(values);
    }

    /**
     * Forge 1.18.2's {@code ConfigValue.get()}: before the config file was loaded it gave the default (mods read common values in their constructor);
     * Forge 41 and NeoForge throw. Once loaded, the value as read.
     */
    @SuppressWarnings({"rawtypes"})
    public static Object configGet(net.neoforged.neoforge.common.ModConfigSpec.ConfigValue value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return value.getDefault();
        }
    }

    /** {@link #configGet} typed as the call's owner (a method reference {@code value::get} captures that type). */
    public static Object configGet(net.neoforged.neoforge.common.ModConfigSpec.BooleanValue value) {
        return configGet((net.neoforged.neoforge.common.ModConfigSpec.ConfigValue) value);
    }

    public static Object configGet(net.neoforged.neoforge.common.ModConfigSpec.IntValue value) {
        return configGet((net.neoforged.neoforge.common.ModConfigSpec.ConfigValue) value);
    }

    public static Object configGet(net.neoforged.neoforge.common.ModConfigSpec.LongValue value) {
        return configGet((net.neoforged.neoforge.common.ModConfigSpec.ConfigValue) value);
    }

    public static Object configGet(net.neoforged.neoforge.common.ModConfigSpec.DoubleValue value) {
        return configGet((net.neoforged.neoforge.common.ModConfigSpec.ConfigValue) value);
    }

    @SuppressWarnings({"rawtypes"})
    public static Object configGet(net.neoforged.neoforge.common.ModConfigSpec.EnumValue value) {
        return configGet((net.neoforged.neoforge.common.ModConfigSpec.ConfigValue) value);
    }

    /** Forge 1.18.2's {@code new EventBus(builder)}. */
    public static net.neoforged.bus.EventBus newBus(BusBuilder builder) {
        return (net.neoforged.bus.EventBus) builder.build();
    }

    /** Forge 1.18.2's {@code new BusBuilder()} (an interface with a factory since). */
    public static BusBuilder busBuilder() {
        return BusBuilder.builder();
    }

    private static final java.util.Map<Class<?>, net.minecraft.core.Registry<?>> REGISTRY_OF = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Forge 1.18.2's {@code FriendlyByteBuf.writeRegistryId(entry)}: the entry knew its registry. Writes the registry's name, then the id, the form
     * {@code readRegistryId()} reads back. The registry is the built-in one that holds the entry (cached per class).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void writeRegistryId(net.minecraft.network.FriendlyByteBuf buf, Object entry) {
        net.minecraft.core.Registry registry = REGISTRY_OF.get(entry.getClass());
        if (registry == null || registry.getKey(entry) == null) {
            registry = null;
            for (net.minecraft.core.Registry<?> r : net.minecraft.core.registries.BuiltInRegistries.REGISTRY) {
                if (((net.minecraft.core.Registry) r).getKey(entry) != null) {
                    registry = r;
                    break;
                }
            }
            if (registry == null) throw new io.netty.handler.codec.EncoderException("Not in any registry: " + entry);
            REGISTRY_OF.put(entry.getClass(), registry);
        }
        buf.writeResourceLocation(registry.key().location());
        buf.writeVarInt(registry.getId(entry));
    }

    /** FML's {@code FileUtils.getOrCreateDirectory(Path, String)} (gone from NeoForge's loader): creates the folder when missing; the name only labelled the log line. */
    public static java.nio.file.Path getOrCreateDirectory(java.nio.file.Path dir, String name) {
        try {
            java.nio.file.Files.createDirectories(dir);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException("Could not create " + name + " directory " + dir, e);
        }
        return dir;
    }

    /**
     * Minecraft 1.18.2's {@code new PoiType(name, states, maxTickets, predicate, validRange)}: a record of the states, tickets and range since 1.19.
     * The name comes from the registry entry, and the predicate (which point types the type accepts) moved to the villager profession.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.world.entity.ai.village.poi.PoiType poiType(String name, java.util.Set states, int maxTickets, java.util.function.Predicate predicate, int validRange) {
        return new net.minecraft.world.entity.ai.village.poi.PoiType(states, maxTickets, validRange);
    }

    /** {@link #writeRegistryId(net.minecraft.network.FriendlyByteBuf, Object)} called through Forge's buffer extension interface. */
    public static void writeRegistryId(net.neoforged.neoforge.common.extensions.IFriendlyByteBufExtension buf, Object entry) {
        writeRegistryId((net.minecraft.network.FriendlyByteBuf) buf, entry);
    }

    /**
     * Forge 1.18.2's {@code ResourcePackLoader.getPackFor(modId)}: the mod's own resources as a pack (NeoForge answers a resources supplier). The pack
     * is Forge's path pack type over the mod file's root, the one {@code createPackForMod} gives.
     */
    public static java.util.Optional<legacyconnector.v1_20_1.net.minecraftforge.resource.PathPackResources> getPackFor(String modId) {
        var file = net.neoforged.fml.ModList.get().getModFileById(modId);
        return file == null ? java.util.Optional.empty() : java.util.Optional.of(legacyconnector.v1_20_1.ForgeApi1201.createPackForMod(file));
    }

    /** Forge 1.18.2's {@code CraftingHelper.getIngredient(json)}: an array was a compound ingredient (1.20.1's {@code getIngredient(json, true)}). */
    /**
     * Forge 1.18.2's public {@code RegistryObject.updateReference(IForgeRegistry)} (Registrate and CoFH call it after registering): Forge pushed the value
     * into the object; a {@code DeferredHolder} looks its value up when first read, so there is nothing to push.
     */
    public static void updateReference(net.neoforged.neoforge.registries.DeferredHolder<?, ?> holder,
            legacyconnector.v1_20_1.net.minecraftforge.registries.IForgeRegistry<?> registry) {
        org.kylepitcock.legacyconnector.v1_20_1.migrate.ReflectiveAdapters1201.updateReference(holder, registry);
    }

    public static net.minecraft.world.item.crafting.Ingredient getIngredient(com.google.gson.JsonElement json) {
        return legacyconnector.v1_20_1.net.minecraftforge.common.crafting.CraftingHelper.getIngredient(json, true);
    }

    /** Forge 1.18.2's {@code CraftingHelper.processConditions(json, member)}: conditions had no context then (tag conditions read the loaded tags). */
    public static boolean processConditions(com.google.gson.JsonObject json, String member) {
        return legacyconnector.v1_20_1.net.minecraftforge.common.crafting.CraftingHelper.processConditions(json, member,
                net.neoforged.neoforge.common.conditions.ICondition.IContext.TAGS_INVALID);
    }

    private static volatile java.lang.reflect.Field poolTemplates;

    /**
     * {@code StructureTemplatePool.templates} read as the {@code List} it was declared as in 1.18.2 (an {@code ObjectArrayList} since 1.19; mods open it
     * with their access transformer and add elements to it): the pool's own list, so what a mod adds is in the pool.
     */
    public static java.util.List<net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement> poolTemplates(
            net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool pool) {
        try {
            java.lang.reflect.Field f = poolTemplates;
            if (f == null) {
                f = net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.class.getDeclaredField("templates");
                f.setAccessible(true);
                poolTemplates = f;
            }
            @SuppressWarnings("unchecked")
            java.util.List<net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement> list =
                    (java.util.List<net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement>) f.get(pool);
            return list;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("StructureTemplatePool.templates", e);
        }
    }
}
