package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.BlockAnvil;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityBoat;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityFallingBlock;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityFireworkRocket;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItemFrame;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's boat, item frame, rocket and anvil that add nothing of their own. */
public final class Carried1122 {
    private Carried1122() {}

    public static class Raft extends EntityBoat {
        public Raft(World world) {
            super(world);
        }
    }

    public static class Frame extends EntityItemFrame {
        public Frame(World world) {
            super(world);
        }
    }

    public static class Rocket extends EntityFireworkRocket {
        public Rocket(World world) {
            super(world);
        }
    }

    public static class Weight extends BlockAnvil {
        public void falls(EntityFallingBlock falling) {
            onStartFalling(falling);
        }
    }
}
