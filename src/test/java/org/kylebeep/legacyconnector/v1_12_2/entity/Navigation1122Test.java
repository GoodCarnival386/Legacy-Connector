package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.12.2 mobs look for a path through as many places as 1.12.2's own search did. */
class Navigation1122Test {
    private static sun.misc.Unsafe unsafe;

    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        unsafe = (sun.misc.Unsafe) field.get(null);
    }

    /** The limit of the search a navigation builds when the game offers it this many places. */
    private static int places(Class<? extends PathNavigation> kind, int offered) throws ReflectiveOperationException {
        var navigation = unsafe.allocateInstance(kind); // the search is built without a level
        var mob = PathNavigation.class.getDeclaredField("mob");
        mob.setAccessible(true);
        mob.set(navigation, unsafe.allocateInstance(MobHost1122.class));
        var create = kind.getDeclaredMethod("createPathFinder", int.class);
        create.setAccessible(true);
        var limit = PathFinder.class.getDeclaredField("maxVisitedNodes");
        limit.setAccessible(true);
        return limit.getInt(create.invoke(navigation, offered));
    }

    @Test
    void aSearchEndsAfterTwoHundredPlacesWhateverTheMobsRange() throws ReflectiveOperationException {
        for (var kind : List.of(Navigation1122.Ground.class, Navigation1122.Flying.class, Navigation1122.Water.class)) {
            assertEquals(200, places(kind, 448), kind.getSimpleName() + ", range 28");
            assertEquals(200, places(kind, 96), kind.getSimpleName() + ", range 6");
        }
    }
}
