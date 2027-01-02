package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_18_2.migrate.ArgumentSerializer1182;
import org.kylebeep.legacyconnector.v1_18_2.migrate.Arguments1182;

/** Members of 1.13.2 that a later version gave another shape and the layer's classes answer under their 1.13.2 names. */
class OldRegistrations1132Test {
    private static final class Word implements ArgumentType<String> {
        @Override
        public String parse(StringReader reader) {
            return reader.readUnquotedString();
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void anArgumentTypeRegisteredByItsLocation() {
        Arguments1182.func_197487_a(ResourceLocation.fromNamespaceAndPath("x", "word"), Word.class, new ArgumentSerializer1182<Word>() {
            @Override
            public void serializeToNetwork(Word argument, FriendlyByteBuf buf) {}

            @Override
            public Word deserializeFromNetwork(FriendlyByteBuf buf) {
                return new Word();
            }

            @Override
            public void serializeToJson(Word argument, JsonObject json) {}
        });
        assertEquals(ResourceLocation.fromNamespaceAndPath("x", "word"), Arguments1182.getId(new Word()));
    }
}
