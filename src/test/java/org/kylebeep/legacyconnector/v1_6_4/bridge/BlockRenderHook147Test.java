package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_6_4.facade.net.minecraftforge.client.ForgeHooksClient;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge 1.4.7's {@code beforeBlockRender} binds the file a block names, not the vanilla one, and nothing while one tile overrides every face. */
class BlockRenderHook147Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Block drawnFrom(String file) {
        return new Block(Material.rock) {
            @Override
            public String getTextureFile() {
                return file;
            }
        };
    }

    @Test
    void theFileOfTheBlockIsBound() {
        var renderer = new RenderBlocks();
        assertEquals("/amod/world.png", ForgeHooksClient.mcc$ownFile(drawnFrom("/amod/world.png"), renderer));
        assertNull(ForgeHooksClient.mcc$ownFile(drawnFrom("/terrain.png"), renderer));
        assertNull(ForgeHooksClient.mcc$ownFile(null, renderer));
        Redirects147.setOverrideBlockTexture(renderer, 240);
        assertNull(ForgeHooksClient.mcc$ownFile(drawnFrom("/amod/world.png"), renderer));
    }
}
