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
