package legacyconnector.v1_7_10.net.minecraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityCreeper;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraftforge.common.util.FakePlayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;

/** Answers of 1.7.10's classes that a constant stood for, as read from the bytecode of the game with Forge's patches. */
class Answers1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** A block access on a level that has a random source and nothing else. */
    private static IBlockAccess access() {
        var random = net.minecraft.util.RandomSource.create(5L);
        var loader = Answers1710Test.class.getClassLoader();
        var level = (LevelAccessor) java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> {
            if (method.getName().equals("getRandom")) return random;
            throw new UnsupportedOperationException(method.getName());
        });
        return (IBlockAccess) java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[] {IBlockAccess.class}, (proxy, method, args) -> {
            if (method.getName().equals("mcc$blockGetter")) return level;
            throw new UnsupportedOperationException(method.getName());
        });
    }

    @Test
    void aBlockWithoutAnOldClassGivesTheGamesExperience() {
        Block sculk = BlockBridge.legacyBlock(Blocks.SCULK.defaultBlockState());
        assertEquals(1, sculk.getExpDrop(access(), 0, 0));
        assertEquals(0, sculk.getExpDrop(null, 0, 0));
        assertEquals(0, legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone.getExpDrop(access(), 0, 0));
    }

    @Test
    void aSpawnerGivesFifteenToFortyThree() {
        for (int i = 0; i < 200; i++) {
            int exp = legacyconnector.v1_7_10.net.minecraft.init.Blocks.mob_spawner.getExpDrop(null, 0, 0);
            assertTrue(exp >= 15 && exp <= 43, "" + exp);
        }
    }

    public static class ByStack extends Item {
        @Override
        public String getPotionEffect(ItemStack stack) {
            return "+0-1";
        }
    }

    @Test
    void anItemWhoseStackNamesAnEffectIsAnIngredient() throws ReflectiveOperationException {
        assertTrue(Allocated.of(ByStack.class).isPotionIngredient(null));
        assertFalse(Allocated.of(Item.class).isPotionIngredient(null));
    }

    public static class Hunter extends EntityLiving {
        private Hunter() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public EntityLivingBase getAttackTarget() {
            return this;
        }

        @Override
        public float getHealth() {
            return 20.0F;
        }
    }

    public static class Creeper extends EntityCreeper {
        private Creeper() {
            super((legacyconnector.v1_7_10.net.minecraft.world.World) null);
        }

        @Override
        public EntityLivingBase getAttackTarget() {
            return this;
        }

        @Override
        public float getHealth() {
            return 20.0F;
        }
    }

    @Test
    void aMobAfterItsTargetTakesADeeperDrop() throws ReflectiveOperationException {
        assertEquals(12, Allocated.of(Hunter.class).getMaxSafePointTries()); // 20 - 6.6, less 4 on normal difficulty, and 3
        assertEquals(22, Allocated.of(Creeper.class).getMaxSafePointTries());
    }

    @Test
    void aMobLooksAtTheMiddleOfAThingThatIsNotLiving() throws ReflectiveOperationException {
        Hunter mob = Allocated.of(Hunter.class);
        var thing = Allocated.of(legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem.class);
        legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$set$posZ(thing, 4.0);
        var box = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$boundingBox(thing);
        mob.faceEntity(thing, 360.0F, 360.0F);
        double up = (box.minY + box.maxY) / 2 - mob.getEyeHeight();
        assertEquals(-Math.toDegrees(Math.atan2(up, 4)), legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$rotationPitch(mob), 0.01);
        assertTrue(box.maxY > box.minY);
    }

    @Test
    void aFakePlayerMayUseNoCommand() throws ReflectiveOperationException {
        assertFalse(Allocated.of(FakePlayer.class).canCommandSenderUseCommand(0, "help"));
    }

    @Test
    void someCommandsAreEveryones() {
        for (String name : new String[] {"tell", "help", "me"}) assertTrue(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP.mcc$everyonesCommand(name, true), name);
        assertTrue(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP.mcc$everyonesCommand("seed", false));
        assertFalse(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP.mcc$everyonesCommand("seed", true));
        assertFalse(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP.mcc$everyonesCommand("trigger", false), "1.8's");
        assertFalse(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP.mcc$everyonesCommand(null, false));
    }

    /** 1.7.10's FML wrote over the flag before it read it. */
    @Test
    void theRegistrationOfAClassAboveIsFoundWhateverTheFlagSays() throws ReflectiveOperationException {
        var registry = legacyconnector.v1_7_10.cpw.mods.fml.common.registry.EntityRegistry.instance();
        var table = legacyconnector.v1_7_10.cpw.mods.fml.common.registry.EntityRegistry.mcc$get$entityClassRegistrations(registry);
        var made = Allocated.of(legacyconnector.v1_7_10.cpw.mods.fml.common.registry.EntityRegistry.EntityRegistration.class);
        table.put(Hunter.class, made);
        try {
            class Young extends Hunter {
                Young() {
                    super();
                }
            }
            org.junit.jupiter.api.Assertions.assertSame(made, registry.lookupModSpawn(Young.class, false));
            org.junit.jupiter.api.Assertions.assertSame(made, registry.lookupModSpawn(Hunter.class, true));
            org.junit.jupiter.api.Assertions.assertNull(registry.lookupModSpawn(EntityLiving.class, true));
        } finally {
            table.remove(Hunter.class);
        }
    }

    @Test
    void aWorldListenerHearsTheWorld() throws ReflectiveOperationException {
        var world = Allocated.of(testmod1710.GridWorld1710.class);
        Allocated.set(world, legacyconnector.v1_7_10.net.minecraft.world.World.class, "worldAccesses", new java.util.concurrent.CopyOnWriteArrayList<>());
        var heard = new java.util.ArrayList<String>();
        var listener = new legacyconnector.v1_7_10.net.minecraft.world.IWorldAccess() {
            @Override
            public void onEntityCreate(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
                heard.add("created");
            }

            @Override
            public void onEntityDestroy(legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
                heard.add("destroyed");
                throw new IllegalStateException("a listener that fails");
            }

            @Override
            public void markBlockForRenderUpdate(int x, int y, int z) {
                heard.add("light " + x + " " + y + " " + z);
            }

            @Override
            public void onStaticEntitiesChanged() {
                heard.add("still " + legacyconnector.v1_7_10.net.minecraft.world.World.mcc$telling());
            }
        };
        world.addWorldAccess(listener);
        world.onEntityAdded(null);
        world.onEntityRemoved(null);
        world.func_147450_X();
        world.mcc$lightSet(new long[] {net.minecraft.core.BlockPos.asLong(-3, 70, 5)});
        assertFalse(legacyconnector.v1_7_10.net.minecraft.world.World.mcc$telling());
        world.removeWorldAccess(listener);
        world.onEntityAdded(null);
        assertEquals(java.util.List.of("created", "destroyed", "still true", "light -3 70 5"), heard);
    }

    @Test
    void aTreeTurnsTheGrassUnderItToDirt() throws ReflectiveOperationException {
        var world = Allocated.of(testmod1710.GridWorld1710.class).reset();
        var grass = legacyconnector.v1_7_10.net.minecraft.init.Blocks.grass;
        var stone = legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone;
        world.setBlock(0, 0, 0, grass);
        world.setBlock(1, 0, 0, stone);
        grass.onPlantGrow(world, 0, 0, 0, 0, 1, 0);
        stone.onPlantGrow(world, 1, 0, 0, 1, 1, 0);
        org.junit.jupiter.api.Assertions.assertSame(legacyconnector.v1_7_10.net.minecraft.init.Blocks.dirt, world.getBlock(0, 0, 0));
        org.junit.jupiter.api.Assertions.assertSame(stone, world.getBlock(1, 0, 0));
    }

    public static class Kept extends legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity {}

    /** Forge asked by class name whether the tile entity is the game's. */
    @Test
    void theGamesTileEntityOutlivesAChangeOfMetadata() throws ReflectiveOperationException {
        var stone = legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone;
        var dirt = legacyconnector.v1_7_10.net.minecraft.init.Blocks.dirt;
        var chest = Allocated.of(legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityChest.class);
        assertFalse(chest.shouldRefresh(stone, stone, 0, 1, null, 0, 0, 0));
        assertTrue(chest.shouldRefresh(stone, dirt, 0, 0, null, 0, 0, 0));
        assertTrue(Allocated.of(Kept.class).shouldRefresh(stone, stone, 0, 1, null, 0, 0, 0));
    }

    public static class Reusable extends Item {
        @Override
        public boolean hasContainerItem(ItemStack stack) {
            return stack != null;
        }

        @Override
        public Item getContainerItem() {
            return legacyconnector.v1_7_10.net.minecraft.init.Items.bucket;
        }
    }

    /** The question with the stack decides, not the one without. */
    @Test
    void theStackSaysWhetherSomethingStaysInTheGrid() throws ReflectiveOperationException {
        var item = Allocated.of(Reusable.class);
        org.junit.jupiter.api.Assertions.assertNull(item.getContainerItem((ItemStack) null));
        assertEquals(legacyconnector.v1_7_10.net.minecraft.init.Items.bucket, item.getContainerItem(new ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Items.apple)).getItem());
    }
}
