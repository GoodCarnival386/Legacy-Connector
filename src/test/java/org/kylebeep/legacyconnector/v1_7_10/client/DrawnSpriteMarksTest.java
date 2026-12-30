package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.AnimationFrame;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceMetadata;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What tells Sodium that an animated icon is drawn when an old mod draws it itself: it leaves out the animation of one nobody draws. */
class DrawnSpriteMarksTest {
    private final List<String> marked = new ArrayList<>();
    private Object thread, mark, checked;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    private static Field field(Class<?> of, String name) throws ReflectiveOperationException {
        Field f = of.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    /** Stands for Sodium's markSpriteActive. */
    public void note(TextureAtlasSprite sprite) {
        marked.add(sprite.contents().name().getPath());
    }

    @BeforeEach
    void sodium() throws ReflectiveOperationException {
        thread = field(RenderSystem.class, "renderThread").get(null);
        mark = field(AtlasUV.class, "sodiumMark").get(null);
        checked = field(AtlasUV.class, "sodiumChecked").get(null);
        field(RenderSystem.class, "renderThread").set(null, Thread.currentThread());
        field(AtlasUV.class, "sodiumMark").set(null, MethodHandles.lookup().bind(this, "note", MethodType.methodType(void.class, TextureAtlasSprite.class)));
        field(AtlasUV.class, "sodiumChecked").set(null, true);
        DisplayLists.setBake(false); // baking needs a graphics context
    }

    @AfterEach
    void back() throws ReflectiveOperationException {
        DisplayLists.setBake(true);
        AtlasUV.invalidate();
        field(RenderSystem.class, "renderThread").set(null, thread);
        field(AtlasUV.class, "sodiumMark").set(null, mark);
        field(AtlasUV.class, "sodiumChecked").set(null, checked);
    }

    /** A sprite of the block atlas, known to {@link AtlasUV} as one that is animated or not. */
    @SuppressWarnings("unchecked")
    private static TextureAtlasSprite sprite(String name, int frames) throws ReflectiveOperationException {
        List<AnimationFrame> all = new ArrayList<>();
        for (int i = 0; i < frames; i++) all.add(new AnimationFrame(i));
        var meta = frames == 1 ? ResourceMetadata.EMPTY : new ResourceMetadata.Builder()
                .put(AnimationMetadataSection.SERIALIZER, new AnimationMetadataSection(all, 2, 2, 1, false)).build();
        var contents = new SpriteContents(ResourceLocation.withDefaultNamespace(name), new FrameSize(2, 2), new NativeImage(2, 2 * frames, true), meta);
        var sprite = new TextureAtlasSprite(ResourceLocation.withDefaultNamespace("textures/atlas/blocks.png"), contents, 16, 16, 4, 8) {};
        ((Map<String, Object>) field(AtlasUV.class, "ANIMATED").get(null))
                .put("minecraft:" + name, frames == 1 ? field(AtlasUV.class, "NOT_ANIMATED").get(null) : sprite);
        return sprite;
    }

    private static legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite old1122(TextureAtlasSprite modern) {
        class Old extends legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite {
            Old() {
                super(modern.contents().name().toString());
            }
        }
        var old = new Old();
        old.mcc$sync(modern);
        return old;
    }

    @Test
    void anIconOf1122IsDrawnWhenItsPlaceIsAsked() throws ReflectiveOperationException {
        var pool = old1122(sprite("pool", 3));
        assertEquals(List.of(), marked, "nobody asked yet");
        assertEquals(0.25F, pool.getMinU());
        assertEquals(List.of("pool"), marked);
        marked.clear();
        pool.getInterpolatedU(8);
        assertEquals(List.of("pool"), marked);
        marked.clear();
        pool.getIconWidth();
        pool.getIconName();
        assertEquals(List.of(), marked, "its size and name draw nothing");
        old1122(sprite("stone", 1)).getMinU();
        assertEquals(List.of(), marked, "a picture that stands still needs no mark");
    }

    @Test
    void aListDrawsItsIconsAtEveryCall() throws ReflectiveOperationException {
        var pool = old1122(sprite("pool", 3));
        int list = DisplayLists.generate(1);
        DisplayLists.begin(list, DisplayLists.GL_COMPILE);
        float u = pool.getMinU();
        pool.getMaxU();
        DisplayLists.record(() -> assertEquals(0.25F, u));
        DisplayLists.end();
        for (int i = 0; i < 3; i++) {
            marked.clear();
            DisplayLists.call(list);
            assertEquals(List.of("pool"), marked, "call " + i);
        }
        DisplayLists.compile(list, () -> DisplayLists.record(() -> {}));
        marked.clear();
        DisplayLists.call(list);
        assertEquals(List.of(), marked, "made anew without the icon");
    }

    private static net.minecraft.client.renderer.block.model.BakedQuad quad(TextureAtlasSprite sprite) {
        return new net.minecraft.client.renderer.block.model.BakedQuad(new int[32], -1, net.minecraft.core.Direction.UP, sprite, true);
    }

    @Test
    void quadsTheGameWritesItselfMarkTheirIcons() throws ReflectiveOperationException {
        var quads = List.of(quad(sprite("first", 3)), quad(null), quad(sprite("last", 3)));
        AtlasUV.markDrawn(quads);
        assertEquals(List.of("first", "last"), marked);
        marked.clear();
        AtlasUV.markDrawn(List.of());
        field(RenderSystem.class, "renderThread").set(null, new Thread());
        AtlasUV.markDrawn(quads);
        assertEquals(List.of(), marked, "another thread draws nothing");
        field(RenderSystem.class, "renderThread").set(null, Thread.currentThread());
        field(AtlasUV.class, "sodiumMark").set(null, null);
        AtlasUV.markDrawn(new java.util.AbstractList<>() {
            @Override
            public net.minecraft.client.renderer.block.model.BakedQuad get(int index) {
                throw new AssertionError("without Sodium no quad is looked at");
            }

            @Override
            public int size() {
                throw new AssertionError("without Sodium the list is not looked at");
            }
        });
        assertEquals(List.of(), marked, "without Sodium");
    }

    @Test
    void aListRemembersTheIconsOfSuchQuads() throws ReflectiveOperationException {
        var quads = List.of(quad(sprite("pool", 3)), quad(sprite("stone", 1)));
        int list = DisplayLists.generate(1);
        DisplayLists.compile(list, () -> {
            AtlasUV.markDrawn(quads);
            DisplayLists.record(() -> {});
        });
        for (int i = 0; i < 2; i++) {
            marked.clear();
            DisplayLists.call(list);
            assertEquals(List.of("pool"), marked, "call " + i);
        }
    }

    private static legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad quad1122(TextureAtlasSprite sprite) {
        return new legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad(new int[28], -1, legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP,
                old1122(sprite), true, legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats.ITEM);
    }

    /** Forge's renderQuadColor and every loop like it: 1.12.2 code that writes a quad's vertices itself. */
    @Test
    void aQuadOf1122MarksItsIconWhenItsVerticesAreTaken() throws ReflectiveOperationException {
        var buffer = new legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder(256);
        buffer.begin(7, legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats.ITEM);
        var quad = quad1122(sprite("pool", 3));
        assertEquals(List.of(), marked, "only made");
        quad.getFace();
        quad.getSprite();
        assertEquals(List.of(), marked, "nothing is drawn by asking what it is");
        legacyconnector.v1_12_2.net.minecraftforge.client.model.pipeline.LightUtil.renderQuadColor(buffer, quad, -1);
        assertEquals(List.of("pool"), marked);
        marked.clear();
        quad.pipe(new legacyconnector.v1_12_2.net.minecraftforge.client.model.pipeline.VertexBufferConsumer(buffer));
        assertEquals(List.of("pool"), marked, "once for the quad, not for every vertex");
        marked.clear();
        legacyconnector.v1_12_2.net.minecraftforge.client.model.pipeline.LightUtil.renderQuadColor(buffer, quad1122(sprite("stone", 1)), -1);
        assertEquals(List.of(), marked, "a picture that stands still needs no mark");
        buffer.finishDrawing();
    }

    /** Forge's model pipeline builds quads that keep their vertices unpacked and hand them out themselves. */
    @Test
    void anUnpackedQuadMarksItsIconToo() throws ReflectiveOperationException {
        var item = legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats.ITEM;
        var quad = new legacyconnector.v1_12_2.net.minecraftforge.client.model.pipeline.UnpackedBakedQuad(new float[4][item.getElementCount()][4], -1,
                legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP, old1122(sprite("pool", 3)), true, item);
        assertEquals(List.of(), marked, "only made");
        quad.getVertexData();
        assertEquals(List.of("pool"), marked);
        marked.clear();
        var buffer = new legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder(256);
        buffer.begin(7, item);
        quad.pipe(new legacyconnector.v1_12_2.net.minecraftforge.client.model.pipeline.VertexBufferConsumer(buffer));
        assertEquals(List.of("pool"), marked);
        buffer.finishDrawing();
    }

    @Test
    void aRetexturedQuadMarksTheIconItShows() throws ReflectiveOperationException {
        var quad = new legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuadRetextured(quad1122(sprite("before", 3)), old1122(sprite("after", 3)));
        marked.clear(); // making it reads both
        quad.getVertexData();
        assertEquals(List.of("after"), marked);
    }

    /** Chunk building and model baking take vertices all the time, and draw nothing yet. */
    @Test
    void anotherThreadThatTakesTheVerticesDrawsNothing() throws Exception {
        var quad = quad1122(sprite("pool", 3));
        var worker = new Thread(quad::getVertexData);
        worker.start();
        worker.join();
        assertEquals(List.of(), marked);
        quad.getVertexData();
        assertEquals(List.of("pool"), marked, "the render thread does");
    }

    private static boolean renderThread(Thread thread) throws ReflectiveOperationException {
        field(RenderSystem.class, "renderThread").set(null, thread);
        return true;
    }

    /** RenderItem.renderModel(model, color): the shim writes the quads, into a buffer Sodium can't write to where the old light is given. */
    @Test
    void anItemModelDrawnInOneColourMarksItsIcons() throws Exception {
        var side = quad(sprite("side", 3));
        var rest = quad(sprite("rest", 3));
        var model = (net.minecraft.client.resources.model.BakedModel) java.lang.reflect.Proxy.newProxyInstance(DrawnSpriteMarksTest.class.getClassLoader(),
                new Class<?>[] {net.minecraft.client.resources.model.BakedModel.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getQuads" -> renderThread(Thread.currentThread()) && args[1] == null ? List.of(rest) : args[1] == net.minecraft.core.Direction.UP ? List.of(side) : List.of();
                    case "hashCode" -> 1;
                    case "equals" -> proxy == args[0];
                    default -> throw new AssertionError(method.toString());
                });
        int[] vertices = {0};
        var writer = new com.mojang.blaze3d.vertex.VertexConsumer[1];
        writer[0] = (com.mojang.blaze3d.vertex.VertexConsumer) java.lang.reflect.Proxy.newProxyInstance(DrawnSpriteMarksTest.class.getClassLoader(),
                new Class<?>[] {com.mojang.blaze3d.vertex.VertexConsumer.class}, (proxy, method, args) -> {
                    if (method.isDefault()) return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
                    if (method.getName().equals("addVertex")) vertices[0]++;
                    return proxy;
                });
        var draw = legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderItem.class.getDeclaredMethod("mcc$quads",
                legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel.class, net.minecraft.client.renderer.RenderType.class, int.class);
        draw.setAccessible(true);
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        var renderer = ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderItem.class);
        renderThread(null); // a scope of the render thread asks OpenGL for its state, and there is none here: the thread is the render thread from the first quad on
        RenderContext.beginWorld(new com.mojang.blaze3d.vertex.PoseStack(), type -> writer[0], 0xF000F0, 0);
        try {
            draw.invoke(renderer, org.kylebeep.legacyconnector.v1_12_2.client.Models1122.legacy(model), null, -1);
        } finally {
            renderThread(null);
            RenderContext.end();
        }
        assertEquals(8, vertices[0], "both quads are written");
        assertEquals(List.of("side", "rest"), marked);
    }

    /** A baked list runs none of its actions, so none of the lists it calls: it has to know their icons itself. */
    @Test
    void aListKnowsTheIconsOfTheListsItCalls() throws ReflectiveOperationException {
        var pool = old1122(sprite("pool", 3));
        int outer = DisplayLists.generate(2), inner = outer + 1;
        DisplayLists.compile(inner, () -> {
            pool.getMinU();
            DisplayLists.record(() -> {});
        });
        boolean[] baked = {false};
        DisplayLists.compile(outer, () -> DisplayLists.record(() -> {
            if (!baked[0]) DisplayLists.call(inner);
        }));
        marked.clear();
        DisplayLists.call(outer);
        assertEquals(List.of("pool"), marked, "the call that is baked");
        baked[0] = true;
        marked.clear();
        DisplayLists.call(outer);
        assertEquals(List.of("pool"), marked, "the inner list is not called any more");
        marked.clear();
        pool.getMinU();
        int other = DisplayLists.generate(1);
        DisplayLists.compile(other, () -> DisplayLists.record(() -> {}));
        marked.clear();
        DisplayLists.call(other);
        assertEquals(List.of(), marked, "an icon drawn outside any list belongs to none");
    }
}
