package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.ImmutableList;
import java.lang.reflect.Proxy;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityList;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.world.entity.EntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10 saved an entity by its old name; the game's own whose old class makes nothing here come back too. */
class SavedByOldName1710Test {
    private static Map<String, EntityType<?>> old() {
        return Map.of("Boat", EntityType.BOAT, "EnderDragon", EntityType.ENDER_DRAGON, "PrimedTnt", EntityType.TNT,
            "ThrownPotion", EntityType.POTION, "WitherSkull", EntityType.WITHER_SKULL, "SmallFireball", EntityType.SMALL_FIREBALL);
    }

    @BeforeAll
    static void game() {
        GameForTests.living();
    }

    @Test
    void theGamesOwnComeBackByTheirOldNames() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData();
        for (var e : old().entrySet()) {
            var tag = new NBTTagCompound();
            tag.setString("id", e.getKey());
            Entity back = EntityList.createEntityFromNBT(tag, World.mcc$wrap(level));
            assertNotNull(back, e.getKey());
            assertEquals(e.getValue(), back.mcc$entity.getType());
            Entity made = EntityList.createEntityByName(e.getKey(), World.mcc$wrap(level));
            assertNotNull(made, e.getKey());
            assertEquals(e.getValue(), made.mcc$entity.getType());
        }
    }

    /** A mod's entity that has a word in whether it is saved. */
    public static class Raft extends Entity {
        boolean wanted;

        public Raft(World world) {
            super(world);
        }

        @Override
        public boolean writeToNBTOptional(NBTTagCompound tag) {
            return wanted && super.writeToNBTOptional(tag);
        }

        @Override
        public boolean writeMountToNBT(NBTTagCompound tag) {
            return true;
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}
    }

    @Test
    void oneThatIsRiddenIsSavedWithItsRider() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of()).withWorldData();
        var carrier = EntityType.COW.create(level);
        Allocated.set(carrier, net.minecraft.world.entity.Entity.class, "passengers", ImmutableList.of(EntityType.PIG.create(level)));
        Raft raft = Allocated.of(Raft.class);
        Allocated.set(raft, Entity.class, "mcc$entity", carrier);
        var host = (LegacyHost) Proxy.newProxyInstance(LegacyHost.class.getClassLoader(), new Class<?>[] {LegacyHost.class},
                (proxy, method, args) -> method.getName().equals("mcc$legacy") ? raft : null);
        assertFalse(LegacyHosts.legacyKeeps(host), "the mod does not want it saved");
        raft.wanted = true;
        assertTrue(LegacyHosts.legacyKeeps(host));
        assertFalse(raft.writeToNBTOptional(new NBTTagCompound()), "a mod that asks itself gets 1.7.10's answer");
    }
}
