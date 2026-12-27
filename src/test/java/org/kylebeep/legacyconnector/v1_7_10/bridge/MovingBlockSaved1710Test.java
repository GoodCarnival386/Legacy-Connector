package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.HostedMovingPiston;

/** 1.7.10 saved the tile entity of a moving block with its chunk: a world left in the middle of a move goes on with the mod's own. */
class MovingBlockSaved1710Test {
    /** A mod's tile entity at the moving block that is no moving piston of the game: the block it carries is in fields of its own. */
    public static class Carrier extends TileEntity {
        public String carried = "";

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            carried = tag.getString("carried");
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setString("carried", carried);
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void itComesBackWithTheChunk() {
        var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        cpw(Carrier.class, "testmod.carrier");
        var at = new BlockPos(1, 64, 2);
        var there = Blocks.MOVING_PISTON.defaultBlockState();
        var tile = new Carrier();
        tile.carried = "sand";
        var tag = new LegacyMovingPiston1710(at, there, tile).saveWithFullMetadata(registries);
        var back = assertInstanceOf(LegacyMovingPiston1710.class, HostedMovingPiston.load(at, there, tag, registries));
        assertEquals("sand", assertInstanceOf(Carrier.class, back.legacy()).carried);
        assertNull(HostedMovingPiston.load(at, Blocks.STONE.defaultBlockState(), tag, registries), "another block is there now");
    }

    private static void cpw(Class<? extends TileEntity> type, String id) {
        legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameRegistry.registerTileEntity(type, id);
    }
}
