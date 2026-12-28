package org.kylebeep.legacyconnector.v1_12_2.client;

import net.minecraft.client.color.block.BlockColors;
import net.neoforged.neoforge.client.model.lighting.FlatQuadLighter;

/**
 * NeoForge's light without smooth lighting, with the normals Forge 1.12.2 took as straight ({@code VertexLighterFlat.updateLightmap}: more than 0.95 along an
 * axis). NeoForge asks for exactly 1, so a face of a full cube whose packed normal lost a little got the dark inside of the cube instead of the light outside.
 */
final class FlatLight1122 extends FlatQuadLighter {
    private static final float STRAIGHT = 0.95F * 127;
    private final byte[] rounded = new byte[3];

    FlatLight1122(BlockColors colors) {
        super(colors);
    }

    @Override
    protected int calculateLightmap(float[] position, byte[] normal) {
        for (int axis = 0; axis < 3; axis++) {
            byte n = normal[axis];
            rounded[axis] = n > STRAIGHT ? 127 : n < -STRAIGHT ? -127 : n;
        }
        return super.calculateLightmap(position, rounded);
    }
}
