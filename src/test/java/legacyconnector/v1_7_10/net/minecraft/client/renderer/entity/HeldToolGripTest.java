package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** A mob renderer moves the tool its mob holds with func_82422_c: only what it does beyond the base method's step may move the modern item. */
class HeldToolGripTest {
    /** Before anything asks which side this is: the answer is kept for every test after it. */
    @org.junit.jupiter.api.BeforeAll
    static void side() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
    }

    private static Vector3f moved(Runnable grip) {
        PoseStack pose = new PoseStack();
        RenderContext.beginWorld(pose, type -> null, 0, 0);
        try {
            RenderBiped.mcc$grip(grip);
            return pose.last().pose().transformPosition(new Vector3f());
        } finally {
            RenderContext.end();
        }
    }

    @Test
    void onlyTheDifferenceToTheBaseMethodCounts() {
        assertEquals(0F, moved(() -> RenderContext.translate(0.0F, 0.1875F, 0.0F)).length(), 1E-6F);
        Vector3f skeleton = moved(() -> RenderContext.translate(0.09375F, 0.1875F, 0.0F));
        assertEquals(0.09375F, skeleton.x, 1E-6F);
        assertEquals(0F, skeleton.y, 1E-6F);
    }
}
