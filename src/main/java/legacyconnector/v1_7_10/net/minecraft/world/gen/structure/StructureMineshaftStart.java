package legacyconnector.v1_7_10.net.minecraft.world.gen.structure;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mineshaft of 1.7.10's layout, from its room on, brought to a height below the sea. The modern game lays out the overworld's mineshafts itself. */
public class StructureMineshaftStart extends StructureStart {
    public StructureMineshaftStart() {
    }

    public StructureMineshaftStart(World world, Random rand, int chunkX, int chunkZ) {
        super(chunkX, chunkZ);
        StructureMineshaftPieces.Room room = new StructureMineshaftPieces.Room(0, rand, (chunkX << 4) + 2, (chunkZ << 4) + 2);
        this.components.add(room);
        room.buildComponent(room, this.components, rand);
        this.updateBoundingBox();
        this.markAvailableHeight(world, rand, 10);
    }
}
