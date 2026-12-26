package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.TileEntityBridge;

/** The client's tile entity of a 1.2.5 mod is made from the server's data as a loaded chunk's is: read first, then in the world. */
class OneWorldTileData1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    /** BuildCraft 3.1.5's pipe tile: a read makes its pipe anew, and only validate() gives the pipe its place. */
    public static class PipeTile extends TileEntity {
        final List<String> done = new ArrayList<>();

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            done.add("read " + tag.getInteger("pipeId"));
        }

        @Override
        public void validate() {
            super.validate();
            done.add("validate");
        }
    }

    public static class Pipes extends Block {
        public Pipes() {
            super(Material.rock);
        }

        @Override
        public boolean hasTileEntity(int meta) {
            return true;
        }

        @Override
        public TileEntity createTileEntity(World world, int meta) {
            return new PipeTile();
        }
    }

    @Test
    void theDataAreReadBeforeTheTileIsInTheWorld() throws ReflectiveOperationException {
        var modern = (net.minecraft.world.level.block.Block) LegacyBlockCore.create(new Pipes());
        var type = TileEntityBridge.class.getDeclaredField("type");
        type.setAccessible(true);
        Object before = type.get(null);
        type.set(null, net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(LegacyBlockEntity::new, modern).build(null));
        try {
            var host = new LegacyBlockEntity(new BlockPos(3, 64, -5), modern.defaultBlockState());
            TileEntity first = new PipeTile();
            host.replaceLegacy(first);
            CompoundTag data = new CompoundTag(), tag = new CompoundTag();
            data.putInt("pipeId", 7);
            tag.put("mcc$oneWorld", data);
            tag.putString("mcc$tileId", TileEntityBridge.idOrFallback(PipeTile.class));
            host.handleUpdateTag(tag, null);
            PipeTile tile = (PipeTile) host.legacy();
            assertNotSame(first, tile);
            assertEquals(List.of("read 7", "validate"), tile.done);
            assertEquals(-5, tile.zCoord);
            // it does not tick: these data were all it needs, and later ones only bring the server's values
            host.handleUpdateTag(tag, null);
            assertSame(tile, host.legacy());
            assertEquals(2, tile.done.size());
        } finally {
            type.set(null, before);
        }
    }
}
