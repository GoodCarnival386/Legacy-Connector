package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The music disc of 1.16.5 to 1.20.1: what its constructor and {@code useOn} were. */
class LegacyRecordItem1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static LegacyRecordItem disc(Item.Properties properties) throws ReflectiveOperationException {
        Field frozen = MappedRegistry.class.getDeclaredField("frozen");
        frozen.setAccessible(true);
        Field intrusive = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        intrusive.setAccessible(true);
        boolean wasFrozen = frozen.getBoolean(BuiltInRegistries.ITEM);
        Object before = intrusive.get(BuiltInRegistries.ITEM);
        frozen.setBoolean(BuiltInRegistries.ITEM, false);
        intrusive.set(BuiltInRegistries.ITEM, new IdentityHashMap<>());
        try {
            return new LegacyRecordItem(5, SoundEvents.ANVIL_LAND, properties, 10);
        } finally {
            intrusive.set(BuiltInRegistries.ITEM, before);
            frozen.setBoolean(BuiltInRegistries.ITEM, wasFrozen);
        }
    }

    /** 1.20.1's constructor hands the mod's properties on as they are; its own discs asked for a stack of one themselves. */
    @Test
    void theStackSizeIsTheMods() throws Exception {
        assertEquals(64, disc(new Item.Properties()).getDefaultMaxStackSize());
        assertEquals(16, disc(new Item.Properties().stacksTo(16)).getDefaultMaxStackSize());
        assertEquals(1, disc(new Item.Properties().stacksTo(1)).getDefaultMaxStackSize());
    }

    /** Mods override it and hook it: it has to be the disc's own method, with the disc in charge of the jukebox. */
    @Test
    void theDiscPutsItselfIntoTheJukebox() throws Exception {
        assertEquals(LegacyRecordItem.class, LegacyRecordItem.class.getMethod("useOn", UseOnContext.class).getDeclaringClass());
    }
}
