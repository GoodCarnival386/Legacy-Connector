package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityShulker;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's own shulker, which adds nothing but tells what it does. */
public final class Shells1122 {
    private Shells1122() {}

    public static class Shulker extends EntityShulker {
        public List<String> told = new ArrayList<>();

        public Shulker(World world) {
            super(world);
        }

        /** The game asks its server configuration, which a unit test has not. */
        @Override
        public boolean isOnLadder() {
            return false;
        }

        public boolean goElsewhere() {
            return tryTeleportToNewPosition();
        }

        @Override
        public void playSound(SoundEvent sound, float volume, float pitch) {
            told.add("sound " + volume);
        }
    }
}
