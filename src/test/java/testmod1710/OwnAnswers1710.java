package testmod1710;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockEnderChest;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProviderSurface;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.IChunkProvider;

/** Classes of a mod that answer 1.7.10's questions themselves. */
public final class OwnAnswers1710 {
    private OwnAnswers1710() {}

    /** A light nobody sees: a tree grows through it. */
    public static class Glow extends Block {
        public Glow() {
            super(Material.rock);
        }

        @Override
        public boolean isAir(IBlockAccess world, int x, int y, int z) {
            return y > 64;
        }
    }

    /** Leaves may take its place where x is even. */
    public static class Moss extends Block {
        public Moss() {
            super(Material.rock);
        }

        @Override
        public boolean canBeReplacedByLeaves(IBlockAccess world, int x, int y, int z) {
            return (x & 1) == 0;
        }
    }

    public static class Plain extends Block {
        public Plain() {
            super(Material.rock);
        }
    }

    public static class Chest extends BlockEnderChest {}

    /** A sky of its own only. */
    public static class Sky extends WorldProviderSurface {}

    /** Terrain of its own. */
    public static class Terrain extends WorldProviderSurface {
        @Override
        public IChunkProvider createChunkGenerator() {
            return null;
        }
    }

    /** An icon that redraws itself; the pictures it would send to the atlas are kept. */
    public static class Turning extends TextureAtlasSprite {
        public final List<int[]> sent = new ArrayList<>();
        public int ticks;
        public boolean broken;

        public Turning(String name) {
            super(name);
        }

        @Override
        public void updateAnimation() {
            ticks++;
            if (broken) throw new IllegalStateException("no compass");
            super.updateAnimation();
        }

        @Override
        public void mcc$upload(int[][] levels) {
            sent.add(levels[0].clone());
        }
    }

    public static class Still extends TextureAtlasSprite {
        public Still(String name) {
            super(name);
        }
    }
}
