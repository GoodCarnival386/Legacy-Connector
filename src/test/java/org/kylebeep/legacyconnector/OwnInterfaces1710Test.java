package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import legacyconnector.v1_7_10.net.minecraft.client.audio.ISoundEventAccessor;
import legacyconnector.v1_7_10.net.minecraft.client.audio.SoundCategory;
import legacyconnector.v1_7_10.net.minecraft.client.audio.SoundEventAccessorComposite;
import legacyconnector.v1_7_10.net.minecraft.client.audio.SoundPoolEntry;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.attributes.AttributeModifier;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.attributes.IAttribute;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.attributes.IAttributeInstance;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentText;
import legacyconnector.v1_7_10.net.minecraft.util.ChatStyle;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's own class of a 1.7.10 interface has the methods 1.7.10's interface had, and no others: the layer must not need more of it. */
class OwnInterfaces1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** What 1.7.10's interface asks for. */
    private static class Instance implements IAttributeInstance {
        final List<AttributeModifier> modifiers = new ArrayList<>();

        @Override public IAttribute getAttribute() { return null; }
        @Override public double getBaseValue() { return 1; }
        @Override public void setBaseValue(double value) { }
        @Override public Collection<AttributeModifier> func_111122_c() { return modifiers; }
        @Override public AttributeModifier getModifier(UUID id) { return null; }
        @Override public void applyModifier(AttributeModifier modifier) { modifiers.add(modifier); }
        @Override public void removeModifier(AttributeModifier modifier) { }
        @Override public void removeAllModifiers() { }
        @Override public double getAttributeValue() { return 1; }
    }

    @Test
    void anAttributeInstanceIsReadThroughItsList() {
        var own = new Instance();
        var add = new AttributeModifier("add", 2, 0);
        var times = new AttributeModifier("times", 2, 2);
        own.applyModifier(add);
        own.applyModifier(times);
        assertEquals(List.of(add), List.copyOf(own.getModifiersByOperation(0)));
        assertEquals(List.of(), List.copyOf(own.func_111130_a(1)));
        assertEquals(List.of(times), List.copyOf(own.func_111130_a(2)));
    }

    @Test
    void aSoundOfAPoolIsAskedByTheOriginalsName() {
        var entry = new SoundPoolEntry(new ResourceLocation("own", "sounds/a.ogg"), 1, 1, false);
        ISoundEventAccessor own = new ISoundEventAccessor() {
            @Override public int func_148721_a() { return 3; }
            @Override public Object func_148720_g() { return entry; }
        };
        var pool = new SoundEventAccessorComposite(new ResourceLocation("own", "a"), 1, 1, SoundCategory.PLAYERS);
        pool.addSoundToEventPool(own);
        assertEquals(3, pool.func_148721_a());
        assertSame(entry.getSoundPoolEntryLocation(), pool.func_148720_g().getSoundPoolEntryLocation());
    }

    private static class Text implements IChatComponent {
        final List<IChatComponent> siblings = new ArrayList<>();
        ChatStyle style = new ChatStyle();

        @Override public IChatComponent setChatStyle(ChatStyle style) { this.style = style; return this; }
        @Override public ChatStyle getChatStyle() { return style; }
        @Override public IChatComponent appendText(String text) { return appendSibling(new ChatComponentText(text)); }
        @Override public IChatComponent appendSibling(IChatComponent component) { siblings.add(component); return this; }
        @Override public String getUnformattedTextForChat() { return "own"; }
        @Override public String getUnformattedText() { return "own"; }
        @Override public String getFormattedText() { return "own"; }
        @Override public List<IChatComponent> getSiblings() { return siblings; }
        @Override public IChatComponent createCopy() { return this; }
        @Override public Iterator<IChatComponent> iterator() { return List.<IChatComponent>of(this).iterator(); }
    }

    @Test
    void aTextOfItsOwnKindIsShown() {
        var modern = new Text().setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)).appendText(" text").mcc$toModern();
        assertEquals("own text", modern.getString());
        assertEquals("red", String.valueOf(modern.getStyle().getColor()));
    }
}
