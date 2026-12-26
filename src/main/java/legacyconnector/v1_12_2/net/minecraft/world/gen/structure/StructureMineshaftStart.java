package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** One mineshaft: laid out from its room on; an ordinary one is put below the sea, one of the mesa about the height of the sea. */
public class StructureMineshaftStart extends StructureStart {
    private MapGenMineshaft.Type mineShaftType = MapGenMineshaft.Type.NORMAL;

    public StructureMineshaftStart() {
    }

    public StructureMineshaftStart(World worldIn, Random rand, int chunkX, int chunkZ, MapGenMineshaft.Type type) {
        super(chunkX, chunkZ);
        if (type != null) this.mineShaftType = type;
        StructureMineshaftPieces.Room room = new StructureMineshaftPieces.Room(0, rand, (chunkX << 4) + 2, (chunkZ << 4) + 2, this.mineShaftType);
        this.components.add(room);
        room.buildComponent(room, this.components, rand);
        this.updateBoundingBox();
        if (this.mineShaftType == MapGenMineshaft.Type.MESA) {
            int up = worldIn.getSeaLevel() - this.boundingBox.maxY + this.boundingBox.getYSize() / 2 + 5;
            this.boundingBox.offset(0, up, 0);
            for (StructureComponent piece : this.components) piece.offset(0, up, 0);
        } else {
            this.markAvailableHeight(worldIn, rand, 10);
        }
    }

    public MapGenMineshaft.Type getType() {
        return mineShaftType;
    }
}
