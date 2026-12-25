package org.kylebeep.legacyconnector.compat.kubejs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.NativeJavaMap;
import dev.latvian.mods.rhino.Scriptable;
import dev.latvian.mods.rhino.ScriptableObject;
import dev.latvian.mods.rhino.type.TypeInfo;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

/** Alien Evolution's scripts keep flags and numbers in the player's data: the view bobbing it switched off, the Omnitrix's playlist and slot. */
class LegacyScriptValuesTest {
    /** KubeJS 7's view of a compound tag, with the mixin's step behind the read. */
    private static final class TagMap extends NativeJavaMap {
        TagMap(Context cx, Scriptable scope, Map<String, Tag> tags) {
            super(cx, scope, tags, tags, TypeInfo.RAW_MAP.withParams(TypeInfo.STRING, TypeInfo.of(Tag.class)));
        }

        @Override
        public Object get(Context cx, String name, Scriptable start) {
            return LegacyScriptValues.read(cx, super.get(cx, name, start));
        }
    }

    private static String run(String script, String source) {
        Context cx = new ContextFactory().enter();
        ScriptableObject scope = cx.initStandardObjects();
        Map<String, Tag> tags = new HashMap<>();
        tags.put("saved", ByteTag.valueOf(false));
        tags.put("slot", DoubleTag.valueOf(3.0D));
        tags.put("alien", StringTag.valueOf("xlr8"));
        ScriptableObject.putProperty(scope, "data", new TagMap(cx, scope, tags), cx);
        return String.valueOf(cx.evaluateString(scope, source, script, 1, null));
    }

    private static final String READ = "(data.saved ? 'saved' : 'not saved') + ' alien_' + data.slot + ' ' + data.alien + ' ' + (data.missing === undefined)";

    @Test
    void aHostedModsScriptReadsNumbersAndStrings() {
        LegacyScriptValues.register("addonpack_test");
        assertEquals("not saved alien_3 xlr8 true", run("addonpack_test:kubejs_scripts/kineceleran.js", READ));
    }

    @Test
    void thePacksOwnScriptKeepsKubeJS7sTags() {
        LegacyScriptValues.register("addonpack_test");
        assertEquals("saved alien_3.0d \"xlr8\" true", run("client_scripts:main.js", READ));
    }
}
