package legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.org.lwjgl.util.vector.Vector3f;
import org.junit.jupiter.api.Test;

/** A rotation a mod makes in code turns about its origin in blocks: IC2 Classic's sapling about (0.5, 0.5, 0.5), the middle, not a corner (#233). */
class ElementRotation1122Test {
    @Test
    void codeCountsInBlocks() {
        var rotation = new BlockPartRotation(new Vector3f(0.5F, 0.5F, 0.5F), EnumFacing.Axis.Y, 45.0F, true);
        assertEquals(new org.joml.Vector3f(0.5F, 0.5F, 0.5F), rotation.mcc$modern().origin());
    }

    @Test
    void theFileCountsInSixteenths() {
        var model = ModelBlock.deserialize("{\"elements\":[{\"from\":[0,0,8],\"to\":[16,16,8],"
                + "\"rotation\":{\"origin\":[8,8,8],\"axis\":\"y\",\"angle\":45,\"rescale\":true},\"faces\":{\"north\":{\"texture\":\"#a\"}}}]}");
        var origin = model.getElements().get(0).partRotation.origin;
        assertEquals(0.5F, origin.x);
        assertEquals(new org.joml.Vector3f(0.5F, 0.5F, 0.5F), model.getElements().get(0).partRotation.mcc$modern().origin());
    }
}
