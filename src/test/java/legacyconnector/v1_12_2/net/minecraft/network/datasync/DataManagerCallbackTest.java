package legacyconnector.v1_12_2.net.minecraft.network.datasync;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.ToldEntity;

class DataManagerCallbackTest {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void anEntityIsToldOfAValueItChanges() throws Exception {
        Field unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        // without its constructor, which wants a world
        ToldEntity entity = (ToldEntity) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(ToldEntity.class);
        entity.told = new ArrayList<>();
        EntityDataManager data = entity.data = new EntityDataManager(entity);
        DataParameter<Integer> key = DataSerializers.VARINT.createKey(40);
        data.register(key, 1);
        data.setClean();
        data.set(key, 1);
        assertEquals(List.of(), entity.told);
        data.set(key, 2);
        assertEquals(List.of(2), entity.told);
        assertEquals(true, data.isDirty());
    }
}
