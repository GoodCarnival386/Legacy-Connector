package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.authlib.GameProfile;
import java.lang.reflect.Proxy;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The tile entity of a placed head decides what stands there, as it did up to 1.12.2, where all heads were one block. */
class PlacedHeadTest {
    private static final BlockPos AT = new BlockPos(3, 70, -5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** One place that holds a head. */
    private static final class Place {
        BlockState state;
        BlockEntity tile;
        int sets;
        final boolean keepsTile;
        final LevelAccessor level = (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (p, m, a) -> {
            switch (m.getName()) {
                case "getBlockState": return AT.equals(a[0]) ? state : Blocks.AIR.defaultBlockState();
                case "getBlockEntity": return AT.equals(a[0]) ? tile : null;
                case "setBlock":
                    set((BlockState) a[1]);
                    return true;
                case "hashCode": return System.identityHashCode(p);
                case "equals": return p == a[0];
                case "toString": return "place";
                default: return m.getReturnType() == boolean.class ? (Object) false : m.getReturnType() == int.class ? (Object) 0 : null;
            }
        });

        Place(BlockState first, boolean keepsTile) {
            this.keepsTile = keepsTile;
            state = first;
            tile = new SkullBlockEntity(AT, first);
        }

        private void set(BlockState now) {
            sets++;
            // a level gives another block another block entity; the turn is the same block
            if (!keepsTile && now.getBlock() != state.getBlock()) tile = new SkullBlockEntity(AT, now);
            else if (!keepsTile) tile.setBlockState(now);
            state = now;
        }
    }

    private static BlockState standing(int turn) {
        return Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, turn);
    }

    @Test
    void aStandingHeadKeepsItsTurnAndAHangingOneItsWall() {
        assertEquals(Blocks.CREEPER_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, 9), PlacedHead.ofKind(standing(9), 4));
        var hanging = Blocks.ZOMBIE_WALL_HEAD.defaultBlockState().setValue(WallSkullBlock.FACING, Direction.WEST);
        assertEquals(Blocks.WITHER_SKELETON_WALL_SKULL.defaultBlockState().setValue(WallSkullBlock.FACING, Direction.WEST), PlacedHead.ofKind(hanging, 1));
        assertSame(hanging, PlacedHead.turned(hanging, 7));
        assertSame(hanging, PlacedHead.ofKind(hanging, 6), "no such kind");
        assertEquals(Blocks.STONE.defaultBlockState(), PlacedHead.ofKind(Blocks.STONE.defaultBlockState(), 4));
    }

    @Test
    void a1710ModSetsTheKind() {
        var place = new Place(standing(5), false);
        var world = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(place.level);
        var head = (legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntitySkull) world.getTileEntity(3, 70, -5);
        head.func_152107_a(4);
        assertEquals(Blocks.CREEPER_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, 5), place.state);
        assertSame(head, world.getTileEntity(3, 70, -5), "still the mod's tile entity");
        head.func_145903_a(12);
        assertEquals(12, place.state.getValue(SkullBlock.ROTATION));
        assertEquals(4, head.getSkullType());
        head.func_152106_a(new GameProfile(new UUID(1, 2), "Someone"));
        assertEquals(Blocks.PLAYER_HEAD, place.state.getBlock());
        assertEquals("Someone", ((SkullBlockEntity) place.tile).getOwnerProfile().name().orElseThrow());
        var tag = new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound();
        tag.setByte("SkullType", (byte) 1);
        tag.setByte("Rot", (byte) 2);
        head.readFromNBT(tag);
        assertEquals(Blocks.WITHER_SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, 2), place.state);
    }

    @Test
    void a1122ModSetsTheKind() {
        var place = new Place(standing(5), false);
        var world = new legacyconnector.v1_12_2.net.minecraft.world.World(place.level) {};
        var at = new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(3, 70, -5);
        var head = (legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySkull) world.getTileEntity(at);
        head.setType(5);
        assertEquals(Blocks.DRAGON_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, 5), place.state);
        assertSame(head, world.getTileEntity(at), "still the mod's tile entity");
        assertEquals(5, head.getSkullType(), "after the tile entity was asked for again");
        head.setSkullRotation(3);
        world.getTileEntity(at);
        assertEquals(3, head.getSkullRotation());
        assertEquals(3, place.state.getValue(SkullBlock.ROTATION));
        head.setType(3);
        assertNull(((SkullBlockEntity) place.tile).getOwnerProfile());
    }

    @Test
    void aTurnedHeadOfALaterVersionStaysOne() {
        var place = new Place(Blocks.PIGLIN_HEAD.defaultBlockState(), false);
        var world = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(place.level);
        ((legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntitySkull) world.getTileEntity(3, 70, -5)).func_145903_a(6);
        assertEquals(Blocks.PIGLIN_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, 6), place.state);
    }

    @Test
    void aChunkBeingGeneratedKeepsItsBlockEntity() {
        var place = new Place(standing(0), true);
        var before = (SkullBlockEntity) place.tile;
        assertSame(before, PlacedHead.put(place.level, before, PlacedHead.ofKind(place.state, 2)));
        assertEquals(Blocks.ZOMBIE_HEAD, before.getBlockState().getBlock());
        PlacedHead.put(place.level, before, before.getBlockState());
        assertEquals(1, place.sets, "nothing to change");
    }

    @Test
    void aHeadThatIsGoneIsLeftAlone() {
        var place = new Place(standing(0), false);
        var gone = new SkullBlockEntity(AT, standing(0));
        assertSame(gone, PlacedHead.put(place.level, gone, PlacedHead.ofKind(standing(0), 4)));
        assertEquals(0, place.sets);
    }

    @Test
    void anOwnerKnownByNameIsLookedUpByIt() {
        var head = new SkullBlockEntity(AT, Blocks.PLAYER_HEAD.defaultBlockState());
        PlacedHead.owner(head, new GameProfile(net.minecraft.Util.NIL_UUID, "Someone"));
        assertEquals("Someone", head.getOwnerProfile().name().orElseThrow());
        assertEquals(java.util.Optional.empty(), head.getOwnerProfile().id());
        PlacedHead.owner(head, null);
        assertNull(head.getOwnerProfile());
    }
}
