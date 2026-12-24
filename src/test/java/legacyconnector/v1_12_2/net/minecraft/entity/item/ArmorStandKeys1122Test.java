package legacyconnector.v1_12_2.net.minecraft.entity.item;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.math.Rotations;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's armour stand, written into and read from a mod's own tag. */
class ArmorStandKeys1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static final class AStand extends ArmorStand implements org.kylebeep.legacyconnector.core.perf.LegacySlot {
        private Object view;

        AStand(Level level) {
            super(EntityType.ARMOR_STAND, level);
        }

        @Override
        public Object legacyconnector$slot1710() {
            return view;
        }

        @Override
        public void legacyconnector$setSlot1710(Object value) {
            view = value;
        }
    }

    @Test
    void aStandComesBack() throws ReflectiveOperationException {
        var modern = new AStand(BlocksLevel.of(Map.of()));
        modern.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
        modern.setHeadPose(new net.minecraft.core.Rotations(10, 20, 30));
        var view = new EntityArmorStand(modern) {};
        var tag = new NBTTagCompound();
        view.writeEntityToNBT(tag);
        assertEquals(4, tag.getTagList("ArmorItems", 10).tagCount());
        assertEquals(2, tag.getTagList("HandItems", 10).tagCount());
        assertFalse(tag.hasKey("Marker"), "only a marker says so");
        assertTrue(tag.getCompoundTag("Pose").hasKey("Head"));
        assertFalse(tag.getCompoundTag("Pose").hasKey("LeftArm"), "as every stand holds it");
        tag.setBoolean("Small", true);
        tag.setBoolean("ShowArms", true);
        tag.setBoolean("NoBasePlate", true);
        tag.setInteger("DisabledSlots", 5);
        var back = new AStand(BlocksLevel.of(Map.of()));
        var read = new EntityArmorStand(back) {};
        read.readEntityFromNBT(tag);
        assertTrue(back.isSmall());
        assertTrue(back.isShowArms());
        assertTrue(back.isNoBasePlate());
        assertFalse(back.isMarker());
        assertEquals(new Rotations(10, 20, 30), read.getHeadRotation());
        assertEquals(new Rotations(-10, 0, -10), read.getLeftArmRotation());
        assertEquals(net.minecraft.world.item.Items.IRON_HELMET, back.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getItem());
        var again = new NBTTagCompound();
        read.writeEntityToNBT(again);
        assertEquals(5, again.getInteger("DisabledSlots"));
    }
}
