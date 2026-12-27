package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mob with a landing of its own that counts how often it came back with its chunk. */
public class Remembering1710 extends EntityCreature {
    public int read;

    public Remembering1710(World world) {
        super(world);
    }

    @Override
    public void onChunkLoad() {
        read++;
    }

    @Override
    public String func_146067_o(int damage) {
        return damage > 4 ? "random.explode" : null;
    }
}
