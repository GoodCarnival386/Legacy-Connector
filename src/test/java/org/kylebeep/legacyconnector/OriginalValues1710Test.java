package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagFloat;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagLong;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagShort;
import legacyconnector.v1_7_10.net.minecraft.util.EnumFacing;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.util.RegistryNamespaced;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;
import legacyconnector.v1_7_10.net.minecraft.world.ChunkCoordIntPair;
import legacyconnector.v1_7_10.net.minecraft.world.EnumDifficulty;
import org.junit.jupiter.api.Test;

/** Answers of 1.7.10 the check "original against ours" (docs/wiki/Development.md) found different in the shim. Values only. */
class OriginalValues1710Test {
    @Test
    void sideFourIsCalledEast() {
        assertEquals("EAST", EnumFacing.getFront(4).name());
        assertEquals(-1, EnumFacing.getFront(4).getFrontOffsetX());
        assertEquals("WEST", EnumFacing.getFront(5).name());
        assertEquals(1, EnumFacing.getFront(5).getFrontOffsetX());
        assertEquals(EnumFacing.getFront(5), EnumFacing.getFront(4).getOpposite());
    }

    @Test
    void lengthsAreFloats() {
        assertEquals(125531.125, Vec3.createVectorHelper(-0.5, 125531.12401057422, -0.5322685354424451).lengthVector());
        assertEquals(-0.966053002753379, Vec3.createVectorHelper(-58251.354530652985, -0.8611405072526666, 15577.70466812104).normalize().xCoord);
    }

    @Test
    void numbers() {
        assertEquals(29, MathHelper.calculateLogBaseTwo(597347320));
        assertEquals(-1, MathHelper.calculateLogBaseTwo(0));
        assertEquals(90.20400290848369, MathHelper.abs_max(Double.NaN, 90.20400290848369));
        assertEquals(EnumDifficulty.PEACEFUL, EnumDifficulty.getDifficultyEnum(-68));
        assertEquals(EnumDifficulty.HARD, EnumDifficulty.getDifficultyEnum(7));
        var middle = new ChunkCoordIntPair(59, -24).func_151349_a(64);
        assertArrayEquals(new int[] {952, 64, -376}, new int[] {middle.chunkPosX, middle.chunkPosY, middle.chunkPosZ});
    }

    @Test
    void simplexNoiseIsReadByItsOldNames() {
        var noise = new legacyconnector.v1_7_10.net.minecraft.world.gen.NoiseGeneratorSimplex(new java.util.Random(492));
        assertEquals(60.24424974838885, noise.field_151610_d);
        assertEquals(193.4572127477606, noise.field_151612_b);
        assertEquals(114.24846078583062, noise.field_151613_c);
    }

    @Test
    void domains() {
        assertEquals("minecraft:b:c", new ResourceLocation("a:b:c").toString());
        assertEquals("some mod:Big Thing", new ResourceLocation("Some Mod:Big Thing").toString());
        assertEquals("Stone:Stone", new ResourceLocation("Stone", "Stone").toString());
        assertEquals("minecraft:true", new ResourceLocation("", "true").toString());
    }

    @Test
    void tags() {
        assertEquals(-19, new NBTTagShort((short) -17).hashCode());
        assertEquals(10, new NBTTagCompound().hashCode());
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("north", new NBTTagLong(17));
        assertEquals("17L", tag.getString("north"));
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagFloat(1.5F));
        list.setTag(60, new NBTTagFloat(2));
        list.setTag(0, new NBTTagLong(2));
        assertEquals("[0:1.5f,]", list.toString());
        assertEquals(0.0, list.getDoubleAt(0));
        assertEquals(1.5F, list.getFloatAt(0));
    }

    @Test
    void aModsOwnRegistry() {
        RegistryNamespaced registry = new RegistryNamespaced();
        registry.addObject(6, "b", "second");
        registry.addObject(3, "mod:a", "first");
        assertEquals("second", registry.getObject("minecraft:b"));
        assertEquals("mod:a", registry.getNameForObject("first"));
        assertEquals(6, registry.getIDForObject("second"));
        assertEquals("first", registry.getObjectById(3));
        List<Object> all = new java.util.ArrayList<>();
        registry.iterator().forEachRemaining(all::add);
        assertEquals(List.of("first", "second"), all);
    }

    @Test
    void newWatchedEntriesAreNoChange() {
        var watcher = new legacyconnector.v1_7_10.net.minecraft.entity.DataWatcher(null);
        watcher.addObject(20, 3);
        assertEquals(null, watcher.getChanged());
        watcher.updateObject(20, 4);
        assertEquals(1, watcher.getChanged().size());
        assertEquals(null, watcher.getChanged());
    }

    @Test
    void emptyTextIsNoComponent() {
        for (String nothing : new String[] {"", " ", "[]"}) assertEquals(null, legacyconnector.v1_7_10.net.minecraft.util.IChatComponent.Serializer.jsonToComponent(nothing));
    }
}
