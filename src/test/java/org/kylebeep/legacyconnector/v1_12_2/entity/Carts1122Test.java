package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartFurnace;
import legacyconnector.v1_12_2.net.minecraft.util.DamageSource;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
import testmod1122.Carts1122;

/** What a mod's furnace cart, TNT cart, guardian, farmland, repeater and shield inherit from 1.12.2's own. */
class Carts1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static BlocksLevel level() throws ReflectiveOperationException {
        return BlocksLevel.of(Map.of()).withWorldData().withServer().withDamage();
    }

    @Test
    void aFurnaceCartPushesItself() throws ReflectiveOperationException {
        var cart = HostedMob1122.in(Carts1122.Stoker.class, level());
        assertEquals(0.2D, cart.getMaximumSpeed());
        Entity.mcc$set$motionX(cart, 0.5D);
        Entity.mcc$set$motionZ(cart, 0.0D);
        EntityMinecartFurnace.mcc$set$pushX(cart, 0.04D);
        cart.drag();
        assertEquals(1.0D, EntityMinecartFurnace.mcc$get$pushX(cart), 1.0E-6D, "the push has the length of one");
        assertEquals((0.5D * 0.8D + 1.0D) * 0.96D, Entity.mcc$get$motionX(cart), 1.0E-6D);
        EntityMinecartFurnace.mcc$set$pushX(cart, 0.0D);
        Entity.mcc$set$motionX(cart, 0.5D);
        cart.drag();
        assertEquals(0.5D * 0.98D * 0.96D, Entity.mcc$get$motionX(cart), 1.0E-6D);
    }

    @Test
    void aSpawnerCartKeepsItsSpawner() throws ReflectiveOperationException {
        var level = level();
        var cart = HostedMob1122.in(testmod1122.Pushers1122.Nest.class, level);
        var fresh = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
        cart.writeToNBT(fresh);
        assertEquals("minecraft:pig", fresh.getCompoundTag("SpawnData").getString("id"));
        fresh.getCompoundTag("SpawnData").setString("id", "minecraft:cow");
        fresh.setShort("Delay", (short) 77);
        var again = HostedMob1122.in(testmod1122.Pushers1122.Nest.class, level);
        again.readFromNBT(fresh);
        var kept = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
        again.writeToNBT(kept);
        assertEquals("minecraft:cow", kept.getCompoundTag("SpawnData").getString("id"));
        assertEquals(77, kept.getShort("Delay"));
    }

    @Test
    void aCollisionHandlerTakesOver() throws ReflectiveOperationException {
        var level = level();
        var cart = HostedMob1122.in(Carts1122.Stoker.class, level);
        var other = HostedMob1122.in(Carts1122.Stoker.class, level);
        var box = new legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB(0, 0, 0, 1, 1, 1);
        var met = new java.util.ArrayList<Object>();
        legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart.setCollisionHandler(new legacyconnector.v1_12_2.net.minecraftforge.common.IMinecartCollisionHandler() {
            @Override public void onEntityCollision(legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart c, Entity e) { met.add(c); met.add(e); }
            @Override public legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB getCollisionBox(legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart c, Entity e) { return box; }
            @Override public legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB getMinecartCollisionBox(legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart c) { return box; }
            @Override public legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB getBoundingBox(legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart c) { return box; }
        });
        try {
            cart.applyEntityCollision(other);
            assertEquals(java.util.List.of(cart, other), met);
            assertEquals(box, cart.getCollisionBox(other));
            assertEquals(box, cart.getCollisionBoundingBox());
        } finally {
            legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart.setCollisionHandler(null);
        }
        assertEquals(null, cart.getCollisionBoundingBox());
    }

    @Test
    void aTntCartIsLitByRailAndFireAndBlowsUp() throws ReflectiveOperationException {
        var level = level();
        var cart = HostedMob1122.in(Carts1122.Blaster.class, level);
        cart.onActivatorRailPass(0, 0, 0, false);
        assertFalse(cart.isIgnited());
        cart.onActivatorRailPass(0, 0, 0, true);
        assertEquals(80, cart.getFuseTicks());

        var burnt = HostedMob1122.in(Carts1122.Blaster.class, level);
        burnt.killMinecart(DamageSource.ON_FIRE);
        assertTrue(burnt.isIgnited());
        assertTrue(burnt.getFuseTicks() < 40, "shorter than by a rail");
        assertFalse(burnt.mcc$entity.isRemoved(), "it burns down first");

        cart.blow(1.0D);
        assertEquals(1, level.blasts().size());
        float strength = level.blasts().get(0);
        assertTrue(strength >= 4.0F && strength <= 5.5F, "strength " + strength);
        assertTrue(cart.mcc$entity.isRemoved());
    }

    @Test
    void aFullCartRollsLonger() throws ReflectiveOperationException {
        var cart = HostedMob1122.in(Carts1122.Hauler.class, level());
        Entity.mcc$set$motionX(cart, 1.0D);
        cart.drag();
        assertEquals(0.98F + 15 * 0.001F, Entity.mcc$get$motionX(cart), 1.0E-6D, "empty");
        for (int i = 0; i < cart.getSizeInventory(); i++) {
            cart.setInventorySlotContents(i, new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Blocks.STONE, 64));
        }
        Entity.mcc$set$motionX(cart, 1.0D);
        cart.drag();
        assertEquals(0.98F, Entity.mcc$get$motionX(cart), 1.0E-6D, "full");
    }

    @Test
    void anActivatorRailShakesAnEmptyCart() throws ReflectiveOperationException {
        var cart = HostedMob1122.in(Carts1122.Seat.class, level());
        cart.onActivatorRailPass(0, 0, 0, false);
        assertEquals(0, cart.getRollingAmplitude());
        cart.onActivatorRailPass(0, 0, 0, true);
        assertEquals(10, cart.getRollingAmplitude());
        assertEquals(50.0F, cart.getDamage());
    }

    @Test
    void aGuardianKeepsItsOwnRules() throws ReflectiveOperationException {
        var guardian = HostedMob1122.in(Carts1122.Warden.class, level());
        assertEquals(160, guardian.getTalkInterval());
        assertEquals(180, guardian.getVerticalFaceSpeed());
        assertTrue(guardian.anyLight());
        assertFalse(guardian.mcc$canTriggerWalking());
    }

    /** The sky is seen from the bottom of the sea, not from under a roof in it. */
    @Test
    void waterDoesNotHideTheSky() throws ReflectiveOperationException {
        var blocks = new java.util.HashMap<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>();
        for (int y = 50; y < 63; y++) blocks.put(new net.minecraft.core.BlockPos(0, y, 0), Blocks.WATER.defaultBlockState());
        var level = BlocksLevel.of(blocks).withWorldData().withServer();
        var world = new OpenSky(level);
        int sea = world.getSeaLevel();
        assertTrue(sea > 55, "sea level " + sea);
        assertTrue(world.canBlockSeeSky(new BlockPos(0, 50, 0)));
        level.put(new net.minecraft.core.BlockPos(0, 55, 0), Blocks.STONE.defaultBlockState());
        assertFalse(world.canBlockSeeSky(new BlockPos(0, 50, 0)));
        assertTrue(world.canBlockSeeSky(new BlockPos(0, 56, 0)));
    }

    /** Sees the sky from the sea level up. */
    private static class OpenSky extends World {
        OpenSky(Level level) {
            super(level);
        }

        @Override
        public boolean canSeeSky(BlockPos pos) {
            return pos.getY() >= getSeaLevel();
        }
    }

    @Test
    void fieldsHideTheirSidesFromEachOther() throws ReflectiveOperationException {
        var at = new BlockPos(0, 64, 0);
        var world = WorldBridge1122.wrap(BlocksLevel.of(Map.of(
                new net.minecraft.core.BlockPos(1, 64, 0), Blocks.FARMLAND.defaultBlockState(),
                new net.minecraft.core.BlockPos(-1, 64, 0), Blocks.DIRT_PATH.defaultBlockState(),
                new net.minecraft.core.BlockPos(0, 65, 0), Blocks.STONE.defaultBlockState(),
                new net.minecraft.core.BlockPos(0, 64, 1), Blocks.STONE.defaultBlockState())).withServer());
        var field = new Carts1122.Field();
        var state = field.getDefaultState();
        assertFalse(field.shouldSideBeRendered(state, world, at, EnumFacing.EAST));
        assertFalse(field.shouldSideBeRendered(state, world, at, EnumFacing.WEST));
        assertFalse(field.shouldSideBeRendered(state, world, at, EnumFacing.SOUTH));
        assertTrue(field.shouldSideBeRendered(state, world, at, EnumFacing.NORTH));
        assertTrue(field.shouldSideBeRendered(state, world, at, EnumFacing.UP), "below a block too: it is lower");
    }

    @Test
    void aBrokenRepeaterTellsItsNeighbours() {
        var relay = new Carts1122.Relay();
        relay.breakBlock(null, new BlockPos(0, 64, 0), relay.getDefaultState());
        assertEquals(1, relay.told);
    }

    @Test
    void aShieldIsCalledAShield() {
        var shield = new legacyconnector.v1_12_2.net.minecraft.item.ItemShield();
        shield.setTranslationKey("test.buckler");
        assertEquals(legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n.translateToLocal("item.shield.name"),
                shield.getItemStackDisplayName(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(shield)));
    }
}
