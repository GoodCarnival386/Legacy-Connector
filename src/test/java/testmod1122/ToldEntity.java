package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.DataParameter;
import legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's entity that notes what it is told of its data. */
public class ToldEntity extends Entity {
    public EntityDataManager data;
    public List<Object> told;

    public ToldEntity(World world) {
        super(world);
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        told.add(data.get(key));
    }
}
