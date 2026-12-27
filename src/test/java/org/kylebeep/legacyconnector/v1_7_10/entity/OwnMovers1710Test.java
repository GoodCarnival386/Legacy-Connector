package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityDragonPart;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;
import testmod1710.Eater1710;
import testmod1710.Endings1710;
import testmod1710.Movers1710;

/** What 1.7.10's own TNT, carts, boat, Ender eye and dragon part did for a mod's subclass (read from their bytecode). */
class OwnMovers1710Test {
    private Movers1710.Land land;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @BeforeEach
    void empty() throws ReflectiveOperationException {
        land = Allocated.of(Movers1710.Land.class);
        land.reset();
        land.rand = new Random(5);
    }

    /** The mixin that gives entities their view slot is not applied in a unit test. */
    private static final class Host extends LegacyEntityHost implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view;

        @SuppressWarnings({"unchecked", "rawtypes"})
        Host(Level level) {
            super((EntityType) EntityType.TNT, level, null);
        }

        @Override public void mcc$setSize(float width, float height) {}
        @Override public void mcc$superBaseTick() {}
        @Override public Object legacyconnector$slot1710() { return view; }
        @Override public void legacyconnector$setSlot1710(Object value) { view = value; }
    }

    private static <T extends Entity> T hosted(Class<T> type) throws ReflectiveOperationException {
        var host = new Host(BlocksLevel.of(Map.of()));
        var legacy = LegacyHosts.construct(type, host, host.level());
        assertNotNull(legacy, "constructed");
        Allocated.set(host, LegacyEntityHost.class, "legacy", legacy);
        EntityBridge.bind(legacy, host);
        assertTrue(legacy.mcc$hosted());
        return type.cast(legacy);
    }

    @Test
    void tntFallsAndBlowsUp() throws ReflectiveOperationException {
        var bomb = hosted(Movers1710.Bomb.class);
        bomb.land = land;
        legacyconnector.v1_7_10.net.minecraft.entity.item.EntityTNTPrimed.mcc$set$fuse(bomb, 2);
        assertEquals(0.49F, bomb.yOffset);
        assertEquals(0.0F, bomb.getShadowSize());
        assertTrue(bomb.canBeCollidedWith());
        bomb.onUpdate();
        assertEquals(0.03999999910593033, bomb.fallen, 1.0E-9);
        assertEquals(-0.03999999910593033 * 0.9800000190734863, Entity.mcc$get$motionY(bomb), 1.0E-9);
        bomb.onUpdate();
        assertTrue(bomb.fallen > 0.11, "faster on the second tick: " + bomb.fallen);
        assertEquals(0, bomb.gone);
        assertEquals(2, land.log.stream().filter(l -> l.startsWith("smoke")).count());
        bomb.onUpdate();
        assertEquals(1, bomb.gone);
        assertEquals("explosion 4.0 true", land.log.get(land.log.size() - 1));
    }

    @Test
    void spawnerCartCountsDownAndIsSaved() throws ReflectiveOperationException {
        var cart = hosted(Movers1710.SpawnerCart.class);
        Allocated.set(land, World.class, "isRemote", true);
        cart.land = land;
        cart.onUpdate();
        assertTrue(land.log.isEmpty(), "nobody near");
        land.near = Eater1710.make();
        cart.onUpdate();
        assertEquals(1, land.log.stream().filter(l -> l.startsWith("flame")).count());
        var tag = new NBTTagCompound(new CompoundTag());
        cart.mcc$writeEntityToNBT(tag);
        assertEquals("Pig", tag.getString("EntityId"));
        assertEquals(19, tag.getShort("Delay"));
        cart.handleHealthUpdate((byte) 1);
        tag.setString("EntityId", "Zombie");
        tag.setShort("Delay", (short) 7);
        var back = hosted(Movers1710.SpawnerCart.class);
        back.mcc$readEntityFromNBT(tag);
        assertEquals("Zombie", back.func_98039_d().getEntityNameToSpawn());
        back.func_98039_d().writeToNBT(tag);
        assertEquals(7, tag.getShort("Delay"));
        back.mcc$readEntityFromNBT(new NBTTagCompound(new CompoundTag()));
        assertEquals("Zombie", back.func_98039_d().getEntityNameToSpawn(), "an old save without a mob");
    }

    @Test
    void commandCartTellsItsClients() throws ReflectiveOperationException {
        var cart = hosted(Movers1710.CommandCart.class);
        var tag = new NBTTagCompound(new CompoundTag());
        tag.setString("Command", "say hello");
        cart.mcc$readEntityFromNBT(tag);
        assertEquals("say hello", cart.getDataWatcher().getWatchableObjectString(23));
        cart.func_145822_e().setCommand("");
        cart.func_145781_i(24);
        assertNull(cart.func_145822_e().getLastOutput());
        cart.func_145781_i(23);
        assertEquals("say hello", cart.func_145822_e().getCustomName());
    }

    @Test
    void boatKeepsTheSpeedItWasTold() throws ReflectiveOperationException {
        var raft = hosted(Movers1710.Raft.class);
        raft.mcc$entity.lerpMotion(0.1, 0.0, 0.2);
        Entity.mcc$set$motionX(raft, 0.0);
        raft.setPositionAndRotation2(3, 64, 3, 0, 0, 3);
        assertEquals(0.1, Entity.mcc$get$motionX(raft), 1.0E-9);
        assertEquals(0.0F, raft.getShadowSize());
        raft.setForwardDirection(1);
        raft.setDamageTaken(2.0F);
        raft.performHurtAnimation();
        assertEquals(-1, raft.getForwardDirection());
        assertEquals(10, raft.getTimeSinceHit());
        assertEquals(22.0F, raft.getDamageTaken());
    }

    @Test
    void eyeTurnsTheWayItFlies() throws ReflectiveOperationException {
        var eye = hosted(Movers1710.Eye.class);
        eye.mcc$entity.lerpMotion(1.0, 1.0, 0.0);
        assertEquals(90.0F, Entity.mcc$get$rotationYaw(eye), 1.0E-3F);
        assertEquals(45.0F, Entity.mcc$get$rotationPitch(eye), 1.0E-3F);
        eye.mcc$entity.lerpMotion(0.0, 0.0, 1.0);
        assertEquals(90.0F, Entity.mcc$get$rotationYaw(eye), 1.0E-3F, "only the first time");
    }

    @Test
    void aPartIsItsOwner() throws ReflectiveOperationException {
        var dragon = HostedMob1710.of(Endings1710.Dragon.class);
        var part = new EntityDragonPart(dragon, "head", 6.0F, 6.0F);
        assertTrue(part.isEntityEqual(dragon));
        assertTrue(part.isEntityEqual(part));
        assertFalse(dragon.isEntityEqual(part));
    }
}
