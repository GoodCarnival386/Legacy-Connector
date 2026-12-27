package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Marker;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which entities stay in their section while their chunk is in memory: those a mod up to 1.16.5 does not let the game save. */
class UnsavedEntities1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static class Refusing extends Marker {
        Refusing() {
            super(net.minecraft.world.entity.EntityType.MARKER, null);
        }

        @Override
        public boolean save(CompoundTag tag) {
            return false;
        }
    }

    private static class Plain extends Marker {
        Plain() {
            super(net.minecraft.world.entity.EntityType.MARKER, null);
        }
    }

    private static <T> T allocate(Class<T> type) throws ReflectiveOperationException {
        Field u = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        u.setAccessible(true);
        return type.cast(((sun.misc.Unsafe) u.get(null)).allocateInstance(type));
    }

    @Test
    void onlyVersionsWhoseEntitiesLivedInTheChunk() {
        assertTrue(UnsavedEntities1165.livedInChunk("1.16.5"));
        assertTrue(UnsavedEntities1165.livedInChunk("1.13.2"));
        assertFalse(UnsavedEntities1165.livedInChunk("1.17.1"));
        assertFalse(UnsavedEntities1165.livedInChunk("1.20.1"));
        assertFalse(UnsavedEntities1165.livedInChunk("1.12.2")); // its host answers shouldBeSaved
        assertFalse(UnsavedEntities1165.livedInChunk("b1.7.3"));
        assertFalse(UnsavedEntities1165.livedInChunk(""));
    }

    @Test
    void aSaveOfItsOwnThatSaysNo() throws Exception {
        assertTrue(UnsavedEntities1165.ownSave(Refusing.class));
        assertTrue(UnsavedEntities1165.refuses(allocate(Refusing.class)));
        assertFalse(UnsavedEntities1165.ownSave(Plain.class));
        assertFalse(UnsavedEntities1165.ownSave(Marker.class));
    }

    @Test
    void otherModsEntitiesAreWrittenAsBefore() throws Exception {
        List<Object> list = List.of("a", "b");
        assertSame(list, UnsavedEntities1165.written(list));
    }
}
