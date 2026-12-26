package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.entity.Entity;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerInventory;
import legacyconnector.vb1_7_3.net.minecraft.item.Item;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import legacyconnector.vb1_7_3.net.minecraft.nbt.NbtList;
import legacyconnector.vb1_7_3.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Members whose body was read beside Beta's own (tools/dev/shim_bodies.py b1.7.3) and did something else. */
class OriginalBodiesB173Test {
    private static net.minecraft.world.level.Level level;

    @BeforeAll
    static void bootstrap() throws Exception {
        NativeStackComponentsB173Test.bootstrap();
        level = org.kylebeep.legacyconnector.Allocated.of(net.minecraft.server.level.ServerLevel.class);
    }

    /** A world of one light level that notes where a sound was played. */
    static class LitWorld extends World {
        int light;
        double soundY = Double.NaN;
        int askedY;

        @Override
        public net.minecraft.world.level.Level mcc$level() {
            return level;
        }

        @Override
        public float method_1782(int x, int y, int z) {
            askedY = y;
            return dimension.lightLevelToLuminance[light];
        }

        @Override
        public void playSound(double x, double y, double z, String sound, float volume, float pitch) {
            soundY = y;
        }
    }

    static class Actor extends legacyconnector.vb1_7_3.net.minecraft.entity.passive.AnimalEntity {
        Actor(World world) {
            super(world);
        }
    }

    @Test
    void brightnessComesFromTheTableAndNotBelowTheEntitysOwn() {
        LitWorld world = new LitWorld();
        Actor actor = new Actor(world);
        actor.setBoundingBoxSpacing(1.0F, 3.0F);
        actor.setPosition(0.5, 64, 0.5);
        world.light = 8;
        assertEquals(0.2611F, actor.getBrightnessAtEyes(1.0F), 0.001F); // a straight line would say 0.53, day for a monster
        assertEquals(65, world.askedY, "two thirds up the body");
        world.light = 0;
        actor.minBrightness = 0.7F;
        assertEquals(0.7F, actor.getBrightnessAtEyes(1.0F));
    }

    @Test
    void anEntitysSoundComesFromItsFeet() {
        LitWorld world = new LitWorld();
        Actor actor = new Actor(world);
        actor.standingEyeHeight = 1.62F;
        actor.y = 65.62F;
        world.playSound(actor, "random.pop", 1.0F, 1.0F);
        assertEquals(64.0, world.soundY, 0.001);
    }

    @Test
    void aMobWithoutSoundsOfItsOwnIsHeardWhenHurt() {
        Actor actor = new Actor(new LitWorld());
        assertEquals("random.hurt", actor.mcc$hurtSound());
        assertEquals("random.hurt", actor.mcc$deathSound());
        assertNull(actor.mcc$randomSound());
    }

    @Test
    void theGamesDeathSoundIsNotHeardWithTheMobsOwn() throws Exception {
        assertNull(org.kylebeep.legacyconnector.Allocated.of(LegacyB173Animal.class).getDeathSound());
    }

    @Test
    void aMobLooksAtTheMiddleOfAThing() {
        World world = new LitWorld();
        Actor actor = new Actor(world);
        actor.setPosition(0, 64, 0);
        Entity thing = new legacyconnector.vb1_7_3.net.minecraft.entity.ItemEntity(world);
        thing.setPosition(0, 64, 4);
        double eye = actor.y + actor.getEyeHeight(), middle = (thing.boundingBox.minY + thing.boundingBox.maxY) / 2;
        actor.lookAt(thing, 360, 360);
        assertEquals(-Math.toDegrees(Math.atan2(middle - eye, 4)), actor.pitch, 0.01);
    }

    @Test
    void theLookVectorTurnsBetweenTicks() {
        Actor actor = new Actor(new LitWorld());
        actor.prevYaw = 0.0F;
        actor.yaw = 90.0F;
        assertEquals(1.0, actor.getLookVector(0.0F).z, 0.001);
        assertEquals(-1.0, actor.getLookVector(1.0F).x, 0.001);
        assertEquals(-Math.sqrt(0.5), actor.getLookVector(0.5F).x, 0.001);
    }

    @Test
    void aNegativeAmountRepairs() {
        ItemStack pick = new ItemStack(Item.ITEMS[257], 1, 100);
        pick.damage(-40, (Entity) null);
        assertEquals(60, pick.getDamage());
    }

    @Test
    void theInventoryAsBetaSavedIt() {
        PlayerInventory from = new PlayerInventory(null), to = new PlayerInventory(null);
        from.main[3] = new ItemStack(Item.ITEMS[257], 1, 7);
        from.armor[2] = new ItemStack(Item.ITEMS[307], 1, 0);
        to.main[0] = new ItemStack(Item.ITEMS[257], 1, 0);
        to.readNbt(from.writeNbt(new NbtList()));
        assertNull(to.main[0]);
        assertEquals(7, to.main[3].getDamage());
        assertEquals(307, to.armor[2].itemId);
    }

    @Test
    void aFullBlockOfGlassIsNoNormalCube() {
        class Full extends Block {
            final boolean cube;

            Full(Material material, boolean cube) {
                super(252, material);
                Block.BLOCKS[252] = null;
                this.cube = cube;
            }

            @Override
            public boolean isFullCube() {
                return cube;
            }
        }
        Block before = Block.BLOCKS[252];
        try {
            Block.BLOCKS[252] = null;
            assertTrue(LegacyB173Block.normalCube(new Full(Material.STONE, true)));
            assertFalse(LegacyB173Block.normalCube(new Full(Material.STONE, false)));
            assertFalse(LegacyB173Block.normalCube(new Full(Material.GLASS, true)));
        } finally {
            Block.BLOCKS[252] = before;
        }
    }

    @Test
    void aBlockIsNotPlacedIntoAnEntity() {
        List<Entity> inside = new ArrayList<>();
        class Occupied extends World {
            @Override
            public boolean canSpawnEntity(legacyconnector.vb1_7_3.net.minecraft.util.math.Box box) {
                return inside.isEmpty();
            }
        }
        Block before = Block.BLOCKS[252];
        try {
            Block.BLOCKS[252] = null;
            new Block(252, Material.STONE) {
                @Override
                public legacyconnector.vb1_7_3.net.minecraft.util.math.Box getCollisionShape(World world, int x, int y, int z) {
                    return getBoundingBox(world, x, y, z);
                }
            };
            World world = new Occupied();
            assertTrue(world.canPlace(252, 0, 64, 0, false, 1));
            inside.add(null);
            assertFalse(world.canPlace(252, 0, 64, 0, false, 1));
            assertTrue(world.canPlace(252, 0, 64, 0, true, 1));
        } finally {
            Block.BLOCKS[252] = before;
        }
    }
}
