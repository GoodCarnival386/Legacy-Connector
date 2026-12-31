package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.serialization.Lifecycle;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** What the wrappers of hooks at the old creative mode question do, and the places {@code creative-reads.tsv} names against the game's classes. */
class CreativeReads1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static ServerPlayer player(boolean creative) throws ReflectiveOperationException {
        ServerPlayer player = Allocated.of(ServerPlayer.class);
        Abilities abilities = new Abilities();
        abilities.instabuild = creative;
        Allocated.set(player, Player.class, "abilities", abilities);
        return player;
    }

    @Test
    void theHooksAnswerDecidesWhetherTheStackShrinks() throws ReflectiveOperationException {
        ServerPlayer survival = player(false), creative = player(true);
        Operation<Void> consume = args -> {
            ((ItemStack) args[0]).consume((Integer) args[1], (LivingEntity) args[2]);
            return null;
        };
        ItemStack stack = new ItemStack(Items.SNOWBALL, 5);
        CreativeReads1201.take(true, stack, 1, survival);
        CreativeReads1201.take(true, stack, 1, survival, consume);
        assertEquals(5, stack.getCount(), "the hook makes the snowballs endless");
        CreativeReads1201.take(false, stack, 1, survival);
        CreativeReads1201.take(false, stack, 1, survival, consume);
        CreativeReads1201.take(false, stack, 1, creative, consume);
        assertEquals(2, stack.getCount());
        CreativeReads1201.take(false, stack, 1, null, consume);
        assertEquals(1, stack.getCount(), "nobody uses it: the game's own call");

        assertSame(survival.getAbilities(), CreativeReads1201.abilities((LivingEntity) survival));
        assertTrue(CreativeReads1201.creative(creative));
        assertFalse(CreativeReads1201.creative(null));
        assertTrue(CreativeReads1201.noPlayer((LivingEntity) null));
        assertTrue(CreativeReads1201.spared(creative));
        assertFalse(CreativeReads1201.spared(survival));
        assertTrue(CreativeReads1201.read(consume).call(creative.getAbilities()));
        assertFalse(CreativeReads1201.asked(args -> ((Player) args[0]).hasInfiniteMaterials(), (Player) survival).call(survival.getAbilities()));
        assertTrue(CreativeReads1201.asked(args -> false, (Player) survival).call(creative.getAbilities()), "the abilities of another player");
    }

    @Test
    void theOtherShapesKeepTheirValues() {
        CompoundTag tag = new CompoundTag();
        assertSame(tag, MixinShapes1201.loadedTag(Optional.of(tag)));
        assertEquals(null, MixinShapes1201.loadedTag(Optional.empty()));
        assertEquals(Optional.of(tag), MixinShapes1201.loadedTagOf(tag, Optional.empty()));
        assertEquals(Optional.empty(), MixinShapes1201.loadedTagOf(null, Optional.of(tag)));
        assertSame(Lifecycle.experimental(), MixinShapes1201.lifecycle(new RegistrationInfo(Optional.empty(), Lifecycle.experimental())));
    }

    /** Every place of the table exists: the method makes at least that many of the calls, on the class the row names, and reads instabuild no more than it says. */
    @Test
    void theTablesPlacesAreInTheGamesMethods() throws Exception {
        List<String> wrong = new ArrayList<>();
        int rows = 0;
        String text;
        try (InputStream in = getClass().getResourceAsStream("/legacyconnector/forward/1.20.1/creative-reads.tsv")) {
            assertNotNull(in);
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String line : text.split("\\R")) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.trim().split("\t");
            rows++;
            ClassNode node = new ClassNode();
            try (InputStream in = getClass().getResourceAsStream("/" + f[0] + ".class")) {
                new ClassReader(in).accept(node, ClassReader.SKIP_FRAMES);
            }
            int consumes = -1, asks = -1, reads = -1;
            for (MethodNode m : node.methods) {
                if (!m.name.equals(f[1]) || (m.access & org.objectweb.asm.Opcodes.ACC_SYNTHETIC) != 0) continue;
                int c = 0, a = 0, r = 0;
                for (AbstractInsnNode i : m.instructions) {
                    if (i instanceof MethodInsnNode call && call.name.equals("consume") && call.owner.equals("net/minecraft/world/item/ItemStack")
                            && call.desc.equals("(ILnet/minecraft/world/entity/LivingEntity;)V")) c++;
                    if (i instanceof MethodInsnNode call && call.name.equals("hasInfiniteMaterials") && call.owner.equals(f[4])) a++;
                    if (i instanceof FieldInsnNode read && read.name.equals("instabuild")) r++;
                }
                consumes = Math.max(consumes, c);
                asks = Math.max(asks, a);
                reads = Math.max(reads, r);
            }
            for (String place : (f[2] + "," + f[3]).split(",")) {
                if (place.equals("-")) continue;
                int n = Integer.parseInt(place.substring(1)), have = switch (place.charAt(0)) {
                    case 'C' -> consumes;
                    case 'I' -> asks;
                    default -> reads;
                };
                if (n >= have) wrong.add(f[0] + "." + f[1] + " " + place + " of " + have);
            }
        }
        assertEquals(47, rows);
        assertEquals(List.of(), wrong);
    }
}
