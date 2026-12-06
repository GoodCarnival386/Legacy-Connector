package org.kylepitcock.legacyconnector.loader.transform.compat.ports;

import static org.kylepitcock.legacyconnector.loader.transform.compat.ports.Asm.*;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** MOD-SPECIFIC FIXES: RotaryCraft (Reika, 1.7.10). */
final class RotaryCraftFixes {
    private static final String P = "Reika/RotaryCraft/";
    private static final String HOOKS = "RotaryCraftHooks";
    /** LC's interface for a legacy recipe's extra remaining items ({@code v1_7_10/adapter/LegacyRecipeRemainder}). */
    private static final String REMAINDER = "org/kylepitcock/legacyconnector/v1_7_10/adapter/LegacyRecipeRemainder";
    private static final String REMAINDER_METHOD = "mcc$remainingItems";

    private RotaryCraftFixes() {}

    static List<PortFix> all() {
        List<PortFix> all = new ArrayList<>();
        all.add(PortFix.of(P + "Auxiliary/FindMachinesCommand", "/findmachines counts each world's own machines (the list was never cleared between worlds)", (c, a) -> {
            MethodNode m = a.method("processCommand");
            AbstractInsnNode[] list = one(m, type(Opcodes.NEW, "java/util/ArrayList"), op(Opcodes.DUP), call("<init>", "()V"), op(Opcodes.ASTORE));
            AbstractInsnNode[] world = one(m, call("next"), type(Opcodes.CHECKCAST, "net/minecraft/world/World"), op(Opcodes.ASTORE));
            if (list == null || world == null) return false;
            after(m, world[2], aload(((VarInsnNode) list[3]).var), new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/Collection", "clear", "()V", true));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Items/Placers/ItemEnginePlacer", "Engine placers show \"Damage\" only when damaged (any data showed \"Damage: 0.0%\")", (c, a) -> {
            MethodNode m = a.method("addInformation");
            AbstractInsnNode[] dmg = one(m, ldc("damage"), call("getInteger"), op(Opcodes.ISTORE));
            AbstractInsnNode[] line = one(m, ldc("Damage: %.1f%s"));
            if (dmg == null || line == null) return false;
            AbstractInsnNode add = line[0];
            while (add != null && !(add instanceof MethodInsnNode c2 && c2.name.equals("add") && c2.owner.equals("java/util/List"))) add = add.getNext();
            if (add == null) return false;
            before(m, add, iload(((VarInsnNode) dmg[2]).var));
            replace(m, add, hook(HOOKS, "damageLine", "(Ljava/util/List;Ljava/lang/Object;I)Z"));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "TileEntities/TileEntityVacuum", "The vacuum pumps out liquid XP in whole points only (the fraction of a point was given away)", (c, a) -> {
            String fluidStack = a.mcDesc("net/minecraftforge/fluids/FluidStack");
            MethodNode m = a.method("drain", "(" + a.mcDesc("net/minecraftforge/common/util/ForgeDirection") + "IZ)" + fluidStack);
            if (m == null) return false;
            List<AbstractInsnNode[]> r = find(m, load(Opcodes.ALOAD, 4), field(Opcodes.GETFIELD, "amount"), call("getXPForAmount"), op(Opcodes.IFGT));
            if (r.size() != 1) return false;
            FieldInsnNode amount = (FieldInsnNode) r.get(0)[1];
            MethodInsnNode toXp = (MethodInsnNode) r.get(0)[2];
            before(m, r.get(0)[0], aload(4), aload(4), new FieldInsnNode(Opcodes.GETFIELD, amount.owner, amount.name, amount.desc),
                    new MethodInsnNode(Opcodes.INVOKESTATIC, toXp.owner, toXp.name, toXp.desc, false),
                    new MethodInsnNode(Opcodes.INVOKESTATIC, toXp.owner, "getFluid", "(I)" + fluidStack, false),
                    new FieldInsnNode(Opcodes.GETFIELD, amount.owner, amount.name, amount.desc),
                    new FieldInsnNode(Opcodes.PUTFIELD, amount.owner, amount.name, amount.desc));
            grow(m, 2, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Base/ItemMulti", "A belt or chain used on no hub clears only the stored hub (it cleared all of the item's data)", (c, a) -> {
            MethodNode m = a.method("onItemUse");
            AbstractInsnNode[] r = one(m, load(Opcodes.ALOAD, 1), op(Opcodes.ACONST_NULL), field(Opcodes.PUTFIELD, "stackTagCompound"));
            if (r == null) return false;
            remove(m, r[1]);
            replace(m, r[2], hook(HOOKS, "clearHub", "(" + a.mcDesc("net/minecraft/item/ItemStack") + ")V"));
            return true;
        }));
        all.add(PortFix.of(P + "RotaryEventManager", "A meat grinder grinds sheep into mutton (1.7.10 had no mutton: sheep gave nothing)", (c, a) -> {
            MethodNode m = a.method("meatGrinding");
            AbstractInsnNode[] r = one(m, load(Opcodes.ALOAD, 1), field(Opcodes.GETFIELD, "entityLiving"), call("getFoodItem"));
            if (r == null) return false;
            FieldInsnNode living = (FieldInsnNode) r[1];
            after(m, r[2], aload(1), new FieldInsnNode(Opcodes.GETFIELD, living.owner, living.name, living.desc),
                    hook(HOOKS, "foodItem", "(" + a.mcDesc("net/minecraft/item/ItemStack") + "Ljava/lang/Object;)" + a.mcDesc("net/minecraft/item/ItemStack")));
            grow(m, 2, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Auxiliary/ReservoirComboRecipe", "Combining two reservoirs leaves the second one, empty, in the grid as the recipe's remainder, also in automated crafting (it was tagged on the result and handed back from ItemCraftedEvent)", (c, a) -> {
            String grid = a.mcDesc("net/minecraft/inventory/InventoryCrafting");
            String stack = a.mcDesc("net/minecraft/item/ItemStack");
            MethodNode result = a.method("getCraftingResult", "(" + grid + ")" + stack);
            AbstractInsnNode[] tag = one(result, ldc("reservoir_combine"), op(Opcodes.ICONST_1), call("setBoolean", "(Ljava/lang/String;Z)V"));
            boolean basic = c.fields.stream().anyMatch(f -> f.name.equals("basicItem") && f.desc.equals(stack));
            if (tag == null || !basic || a.method(REMAINDER_METHOD) != null || c.interfaces.contains(REMAINDER)) return false;
            // no tag on the result, so the ItemCraftedEvent handler no longer gives a second reservoir back or leaves the tag behind
            remove(result, tag[0], tag[1]);
            replace(result, tag[2], insn(Opcodes.POP));
            c.interfaces.add(REMAINDER);
            MethodNode left = new MethodNode(Opcodes.ACC_PUBLIC, REMAINDER_METHOD, "(" + grid + ")[" + stack, null, null);
            left.instructions.add(aload(0));
            left.instructions.add(aload(1));
            left.instructions.add(hook(HOOKS, "reservoirRemainder", "(Ljava/lang/Object;" + grid + ")[" + stack));
            left.instructions.add(insn(Opcodes.ARETURN));
            left.maxStack = 2;
            left.maxLocals = 2;
            c.methods.add(left);
            return true;
        }));
        return all;
    }
}
