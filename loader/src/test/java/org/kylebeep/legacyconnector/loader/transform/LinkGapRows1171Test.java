package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Members a 1.17.1 jar (and the later versions that still had them) named without a row: each row must reach every version whose original has the member. */
class LinkGapRows1171Test {
    private static final String W = "org/kylebeep/legacyconnector/";

    private static void call(String key, String helper, String... versions) {
        for (String v : versions) {
            Mc1201Tables.Call c = Mc1201Tables.forSource(v).calls.get(key);
            assertNotNull(c, v + " lacks " + key);
            assertEquals(helper, c.helper().startsWith("=") ? c.helper() : c.helper() + "." + c.helperName(), v);
        }
    }

    private static void field(String key, String post, String... versions) {
        for (String v : versions) {
            Mc1201Tables.Field f = Mc1201Tables.forSource(v).fields.get(key);
            assertNotNull(f, v + " lacks " + key);
            assertEquals(post, f.post(), v);
        }
    }

    private static void member(String key, String name, String... versions) {
        for (String v : versions) assertEquals(name, Mc1201Tables.forSource(v).members.get(key), v + " " + key);
    }

    /** The versions were read in Forge's patches and classes for each version and in the authlib each version shipped. */
    @Test
    void whatForgeAndAuthlibKept() {
        String state = "com/mojang/blaze3d/platform/GlStateManager.";
        call("net/minecraft/server/level/ServerLevel.initCapabilities()V", W + "v1_15_2/migrate/Wrappers1152.initCapabilities", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1");
        call("com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.<init>(Ljava/net/Proxy;Ljava/lang/String;)V", W + "v1_16_5/migrate/OtherMc1165.newAuthenticationService",
                "1.16.5", "1.17.1", "1.18.2", "1.19.2");
        for (String xy : List.of("X", "Y")) {
            field(state + "lastBrightness" + xy + ":F", W + "v1_16_5/migrate/GlFixed1165.lastBrightness" + xy, "1.16.5");   // 1.16 sent light through the call Forge watched
            field(state + "lastBrightness" + xy + ":F", W + "v1_20_1/migrate/ForgeMembers1201.lastBrightness" + xy, "1.17.1", "1.18.2", "1.19.2", "1.20.1");
            call(state + "$put$lastBrightness" + xy + "(F)V", W + "v1_20_1/migrate/ForgeMembers1201.lastBrightness" + xy, "1.17.1", "1.18.2", "1.19.2", "1.20.1");
        }
        member("net/minecraft/client/KeyMapping.getKeyModifierDefault()Lnet/neoforged/neoforge/client/settings/KeyModifier;", "getDefaultKeyModifier", "1.16.5", "1.17.1");
        member("net/minecraft/client/KeyMapping.hasKeyCodeModifierConflict(Lnet/minecraft/client/KeyMapping;)Z", "hasKeyModifierConflict", "1.16.5", "1.17.1");
        member("net/minecraft/client/renderer/entity/ItemRenderer.ENCHANT_GLINT_LOCATION:Lnet/minecraft/resources/ResourceLocation;", "ENCHANTED_GLINT_ITEM",
                "1.16.5", "1.17.1", "1.18.2", "1.19.2");
    }

    /** Read with Mojang's names in each version's client. */
    @Test
    void whatTheGameKept() {
        String[] to1192 = {"1.17.1", "1.18.2", "1.19.2"}, to1201 = {"1.17.1", "1.18.2", "1.19.2", "1.20.1"};
        String game = W + "v1_20_1/migrate/GameMembers1201.", structure = "net/minecraft/world/level/levelgen/structure/";
        call("net/minecraft/world/item/trading/MerchantOffer.<init>(Lnet/minecraft/nbt/CompoundTag;)V", "=args", to1201);
        call("net/minecraft/world/entity/npc/VillagerTrades$ItemsAndEmeraldsToItems.<init>(Lnet/minecraft/world/level/ItemLike;ILnet/minecraft/world/item/Item;III)V",
                game + "itemsAndEmeraldsToItems", to1201);
        call("net/minecraft/stats/StatType.getTranslationKey()Ljava/lang/String;", game + "statTypeKey", to1201);
        call("net/minecraft/network/chat/Component$Serializer.fromJson(Lcom/mojang/brigadier/StringReader;)Lnet/minecraft/network/chat/MutableComponent;", game + "componentFromJson",
                to1201);
        call("net/minecraft/client/gui/components/SubtitleOverlay$Subtitle.<init>(Lnet/minecraft/network/chat/Component;Lnet/minecraft/world/phys/Vec3;)V", "=args", to1201);
        call("net/minecraft/world/item/DiggerItem.$get$blocks()Lnet/minecraft/tags/TagKey;", game + "diggerBlocks", "1.18.2", "1.19.2", "1.20.1");
        call("net/minecraft/world/item/DiggerItem.$get$blocks()L" + W + "v1_17_1/migrate/Tag1171;", W + "v1_17_1/migrate/Tags1171.diggerBlocks", "1.17.1");
        call("net/minecraft/world/entity/AreaEffectCloud.$get$potion()Lnet/minecraft/world/item/alchemy/Potion;", W + "v1_20_1/migrate/GapCompat.cloudGetPotion", to1201);
        for (String gift : List.of("ARMORER", "BUTCHER", "CARTOGRAPHER", "CLERIC", "FARMER", "FISHERMAN", "FLETCHER", "LEATHERWORKER", "LIBRARIAN", "MASON", "SHEPHERD", "TOOLSMITH",
                "WEAPONSMITH")) {
            field("net/minecraft/world/level/storage/loot/BuiltInLootTables." + gift + "_GIFT:Lnet/minecraft/resources/ResourceLocation;", "location", to1201);
        }
        call("net/minecraft/client/resources/language/LanguageInfo.<init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Z)V", W + "v1_19_2/migrate/ClientMisc1192.newLanguage",
                to1192);
        member("net/minecraft/world/level/biome/Biome.isColdEnoughToSnow(Lnet/minecraft/core/BlockPos;)Z", "coldEnoughToSnow", "1.17.1");
        call("net/minecraft/server/level/ServerLevel.isPositionEntityTicking(Lnet/minecraft/world/level/ChunkPos;)Z", W + "v1_17_1/migrate/Levels1171.entityTicking", "1.17.1");
        for (String piece : List.of("TemplateStructurePiece", "PoolElementStructurePiece", "ScatteredFeaturePiece")) {
            call(structure + piece + ".addAdditionalSaveData(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/nbt/CompoundTag;)V", "=args", "1.17.1");
        }
        call("net/minecraft/world/level/levelgen/synth/PerlinSimplexNoise.<init>(Lnet/minecraft/util/RandomSource;Ljava/util/stream/IntStream;)V", "=args", "1.17.1");
    }

    /** A mod's horse with its own canWearArmor() that also asks the game's: the game's canUseSlot(slot) reaches the first, and the second asks the game's canUseSlot(BODY). */
    @Test
    void aHorsesArmourGoesInTheBodySlot() {
        String horse = "net/minecraft/world/entity/animal/horse/AbstractHorse", slot = "Lnet/minecraft/world/entity/EquipmentSlot;";
        assertEquals("isBodyArmorItem", Mc1201Tables.forSource("1.20.1").members.get(horse + ".isArmor(Lnet/minecraft/world/item/ItemStack;)Z"));
        ClassNode mod = new ClassNode();
        mod.version = Opcodes.V17;
        mod.access = Opcodes.ACC_PUBLIC;
        mod.name = "test/Zebra";
        mod.superName = horse;
        MethodNode old = new MethodNode(Opcodes.ACC_PUBLIC, "canWearArmor", "()Z", null, null);
        old.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        old.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, horse, "canWearArmor", "()Z", false));
        old.instructions.add(new InsnNode(Opcodes.IRETURN));
        old.maxLocals = old.maxStack = 1;
        mod.methods.add(old);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(mod);
        Mc1201Migration.apply(mod, h, Mc1201Tables.forSource("1.17.1"));
        assertTrue(mod.interfaces.contains(W + "v1_20_1/migrate/LegacyHorseArmor1201"), mod.interfaces.toString());
        assertEquals(1, mod.methods.stream().filter(m -> m.name.equals("canUseSlot") && m.desc.equals("(" + slot + ")Z")).count());
        MethodInsnNode up = null;
        for (var in : old.instructions) if (in instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKESPECIAL) up = c;
        assertNotNull(up);
        assertEquals("canUseSlot(" + slot + ")Z", up.name + up.desc);
    }
}
