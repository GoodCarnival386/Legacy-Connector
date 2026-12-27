package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBiped;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** A mob renderer moves the tool its mob holds with func_82422_c: only what it does beyond the base method's step may move the modern item. */
class HeldToolGripTest {
    /** Before anything asks which side this is: the answer is kept for every test after it. */
    @org.junit.jupiter.api.BeforeAll
    static void game(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(dir);
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        org.kylebeep.legacyconnector.GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** Where the hand's origin goes for a tool; {@code turned}: one held the other way round, as a fishing rod. */
    private static Vector3f moved(Runnable grip, boolean turned) {
        var hold = new RenderBiped(new ModelBiped(), 0.5F) {
            @Override
            public void func_82422_c() {
                if (grip == null) super.func_82422_c(); else grip.run();
            }
        };
        var tool = new Item() {
            @Override
            public boolean isFull3D() {
                return true;
            }

            @Override
            public boolean shouldRotateAroundWhenRendering() {
                return turned;
            }
        };
        PoseStack pose = new PoseStack();
        RenderContext.beginWorld(pose, type -> null, 0, 0);
        try {
            RenderBiped.mcc$ownHold(hold, new ItemStack(tool));
            return pose.last().pose().transformPosition(new Vector3f());
        } finally {
            RenderContext.end();
        }
    }

    @Test
    void onlyTheDifferenceToTheBaseMethodCounts() {
        assertEquals(0F, moved(null, false).length(), 1E-6F);
        assertEquals(0F, moved(null, true).length(), 1E-6F);
        Vector3f skeleton = moved(() -> RenderContext.translate(0.09375F, 0.1875F, 0.0F), false);
        assertEquals(0.09375F, skeleton.x, 1E-6F);
        assertEquals(0F, skeleton.y, 1E-6F);
    }
}
