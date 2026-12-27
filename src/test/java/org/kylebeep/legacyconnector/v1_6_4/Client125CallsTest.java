package org.kylebeep.legacyconnector.v1_6_4;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_6_4.bridge.Client125Calls;

/** 1.2.5's RenderBlocks drew what the block's own size was at each call; a cable's renderer changes that size between the calls. */
class Client125CallsTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    private static final class Drawn extends RenderBlocks {
        final List<String> faces = new ArrayList<>();

        @Override
        public void renderFaceYNeg(Block block, double x, double y, double z, IIcon icon) {
            faces.add("down " + renderMinX + " to " + renderMaxX);
        }

        @Override
        public void renderFaceXPos(Block block, double x, double y, double z, IIcon icon) {
            faces.add("east " + renderMinX + " to " + renderMaxX);
        }
    }

    private static final class Cable extends Block {
        Cable() {
            super(Material.iron);
        }
    }

    @Test
    void eachFaceTakesTheSizeTheBlockHasAtThatMoment() {
        Drawn renderer = new Drawn();
        Block cable = new Cable();
        cable.setBlockBounds(0.25F, 0.25F, 0.25F, 0.75F, 0.75F, 0.75F);
        Client125Calls.renderBottomFace(renderer, cable, 0, 0, 0, 0);
        cable.setBlockBounds(0.75F, 0.25F, 0.25F, 1.0F, 0.75F, 0.75F);
        Client125Calls.renderSouthFace(renderer, cable, 0, 0, 0, 0);
        assertEquals(List.of("down 0.25 to 0.75", "east 0.75 to 1.0"), renderer.faces);
    }
}
