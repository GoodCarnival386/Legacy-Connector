package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.multiplayer.WorldClient;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BlockRendererDispatcher;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderGlobal;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureManager;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.server.level.BlockDestructionProgress;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod that draws a view of its own calls {@code drawBlockDamageTexture} for the cracks of the blocks being broken there. */
class BlockDamageTexture1122Test {
    @BeforeAll
    static void boot(@TempDir java.nio.file.Path gameDir) {
        GameForTests.boot();
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    /** The blocks of the world drawn: stone everywhere, one place already broken away. */
    public static class Stone extends WorldClient {
        static final BlockPos GONE = new BlockPos(3, 64, 0);

        public Stone() {
            super((net.minecraft.world.level.Level) null);
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            Material material = pos.equals(GONE) ? Material.AIR : Material.ROCK;
            return (IBlockState) java.lang.reflect.Proxy.newProxyInstance(Stone.class.getClassLoader(), new Class<?>[] {IBlockState.class},
                    (proxy, method, args) -> method.getName().equals("getMaterial") ? material : null);
        }

        @Override
        public TileEntity getTileEntity(BlockPos pos) {
            return null;
        }
    }

    public static class Cracked extends BlockRendererDispatcher {
        List<BlockPos> drawn;

        public Cracked() {
            super(null, null);
        }

        @Override
        public void renderBlockDamage(IBlockState state, BlockPos pos, TextureAtlasSprite texture, IBlockAccess blockAccess) {
            drawn.add(pos);
        }
    }

    public static class Drawn extends Tessellator {
        int draws;

        public Drawn() {
            super(2048);
        }

        @Override
        public void draw() {
            draws++;
            getBuffer().finishDrawing();
        }
    }

    public static class Atlas extends TextureManager {
        public Atlas() {
            super(null);
        }

        @Override
        public void bindTexture(ResourceLocation resource) {
        }
    }

    private static Object swap(Object target, Class<?> owner, String name, Object value) throws ReflectiveOperationException {
        var field = owner.getDeclaredField(name);
        field.setAccessible(true);
        Object before = field.get(target);
        Allocated.set(target, owner, name, value);
        return before;
    }

    @Test
    void theCracksOfTheBlocksNearTheViewerAreDrawn() throws Exception {
        var game = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.class;
        var shimField = game.getDeclaredField("INSTANCE");
        shimField.setAccessible(true);
        Object shim = shimField.get(null);
        var modernField = Minecraft.class.getDeclaredField("instance");
        modernField.setAccessible(true);
        Object modernBefore = modernField.get(null);

        var progress = new Int2ObjectOpenHashMap<BlockDestructionProgress>();
        int id = 0;
        for (var at : List.of(new net.minecraft.core.BlockPos(1, 64, 0), new net.minecraft.core.BlockPos(40, 64, 0),
                new net.minecraft.core.BlockPos(Stone.GONE.getX(), Stone.GONE.getY(), Stone.GONE.getZ()))) {
            var one = new BlockDestructionProgress(++id, at);
            one.setProgress(4);
            progress.put(id, one);
        }
        LevelRenderer level = Allocated.of(LevelRenderer.class);
        Allocated.set(level, LevelRenderer.class, "destroyingBlocks", progress);
        Minecraft modern = Allocated.of(Minecraft.class);
        Allocated.set(modern, Minecraft.class, "levelRenderer", level);

        Cracked cracked = Allocated.of(Cracked.class);
        cracked.drawn = new ArrayList<>();
        var renderer = new RenderGlobal(null);
        renderer.renderEngine = Allocated.of(Atlas.class);
        Allocated.set(renderer, RenderGlobal.class, "mc", shim);
        RenderGlobal.mcc$set$world(renderer, Allocated.of(Stone.class));
        var sprites = new TextureAtlasSprite[10];
        for (int i = 0; i < sprites.length; i++) sprites[i] = Allocated.of(TextureAtlasSprite.class);
        RenderGlobal.mcc$set$destroyBlockIcons(renderer, sprites);
        Entity viewer = Allocated.of(legacyconnector.v1_12_2.net.minecraft.entity.item.EntityItem.class);
        double[] at = {0.5D, 64.0D, 0.5D};
        String[] axes = {"X", "Y", "Z"};
        for (int i = 0; i < 3; i++) {
            Entity.class.getMethod("mcc$set$lastTickPos" + axes[i], Entity.class, double.class).invoke(null, viewer, at[i]);
            Entity.class.getMethod("mcc$set$pos" + axes[i], Entity.class, double.class).invoke(null, viewer, at[i]);
        }

        Drawn tessellator = new Drawn();
        Object dispatcherBefore = swap(shim, game, "blockRenderDispatcher", cracked);
        try {
            modernField.set(null, modern);
            renderer.drawBlockDamageTexture(tessellator, tessellator.getBuffer(), viewer, 1.0F);
        } finally {
            modernField.set(null, modernBefore);
            Allocated.set(shim, game, "blockRenderDispatcher", dispatcherBefore);
        }
        assertEquals(List.of(new BlockPos(1, 64, 0)), cracked.drawn, "cracks of the near block, not the far one or the one already gone");
        assertEquals(1, tessellator.draws);
    }
}
