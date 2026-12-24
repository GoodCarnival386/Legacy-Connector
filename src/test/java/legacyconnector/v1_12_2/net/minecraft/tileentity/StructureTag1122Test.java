package legacyconnector.v1_12_2.net.minecraft.tileentity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.properties.StructureMode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A tag read into the view of the game's own structure block reaches that block whole. */
class StructureTag1122Test {
    @BeforeAll static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static final class Placed extends StructureBlockEntity {
        StructureMode mode = StructureMode.LOAD;

        Placed() {
            super(BlockPos.ZERO, Blocks.STRUCTURE_BLOCK.defaultBlockState());
        }

        @Override public boolean hasLevel() { return true; }
        @Override public void setMode(StructureMode value) { mode = value; }
        @Override public StructureMode getMode() { return mode; }
    }

    private static NBTTagCompound tag() {
        var tag = new NBTTagCompound();
        tag.setString("name", "lctest:hut");
        tag.setString("mode", "SAVE");
        tag.setBoolean("powered", true);
        tag.setInteger("sizeX", 48);
        tag.setInteger("posY", -48);
        return tag;
    }

    @Test void theGamesBlockTakesAllOfIt() {
        var block = new Placed();
        new TileEntityStructure(block).readFromNBT(tag());
        assertEquals("lctest:hut", block.getStructureName());
        assertEquals(StructureMode.SAVE, block.mode);
        assertTrue(block.isPowered());
        assertEquals(48, block.getStructureSize().getX());
        assertEquals(-48, block.getStructurePos().getY());
        new TileEntityStructure(block).readFromNBT(new NBTTagCompound());
        assertEquals(StructureMode.DATA, block.mode, "no mode in the tag");
    }

    @Test void aModsOwnTileHasTheOldLimits() {
        var tile = new TileEntityStructure();
        tile.readFromNBT(tag());
        assertEquals(32, tile.getStructureSize().getX());
        assertEquals(-32, tile.getPosition().getY());
        assertEquals("lctest:hut", tile.getName());
    }
}
