package legacyconnector.v1_12_2.net.minecraft.inventory;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** What a broken chest spills lands where the world is being written: the running level, or the region while a chunk generates. */
class SpilledInventory1122Test {
    /** The part of a generation region that takes entities. */
    private static class Region extends net.minecraft.server.level.WorldGenRegion {
        List<Entity> added;
        ServerLevel level;

        Region() { super(null, null, null, null); }

        @Override public ServerLevel getLevel() { return level; }
        @Override public boolean addFreshEntity(Entity entity) { return added.add(entity); }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static int count(List<Entity> entities) {
        return entities.stream().mapToInt(e -> ((ItemEntity) e).getItem().getCount()).sum();
    }

    @Test
    void theRegionGetsTheItemsWhileAChunkGenerates() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData().withServer();
        var world = org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap(level);
        var region = Allocated.of(Region.class);
        region.added = new ArrayList<>();
        region.level = level;
        var stack = new ItemStack(Items.DIAMOND, 40);
        var before = World.mcc$enterRegion(region);
        try {
            InventoryHelper.spawnItemStack(world, 1, 70, 1, stack);
        } finally {
            World.mcc$leaveRegion(before);
        }
        assertEquals(40, count(region.added));
        assertTrue(level.entities.isEmpty(), "nothing in the running level");
        assertTrue(stack.isEmpty());

        InventoryHelper.spawnItemStack(world, 1, 70, 1, new ItemStack(Items.DIAMOND, 40));
        assertEquals(40, count(level.entities));
        assertEquals(40, count(region.added));
    }
}
