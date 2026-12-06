package org.kylepitcock.legacyconnector.loader.transform.compat.ports;

import static org.kylepitcock.legacyconnector.loader.transform.compat.ports.Asm.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** MOD-SPECIFIC FIXES: Shadow World (jajo_11, 1.7.10). */
final class ShadowWorldFixes {
    private static final String P = "jajo_11/ShadowWorld/";
    private static final String HOOKS = "ShadowWorldHooks";

    private ShadowWorldFixes() {}

    /** An entity field read: GETFIELD before the shim linker, its accessor after. */
    private static Predicate<AbstractInsnNode> entityField(String... names) {
        return i -> {
            for (String n : names) {
                if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETFIELD && f.name.equals(n)) return true;
                if (i instanceof MethodInsnNode c && c.name.equals("mcc$get$" + n)) return true;
            }
            return false;
        };
    }

    private static MethodInsnNode floor() {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Math", "floor", "(D)D", false);
    }

    /** Puts Math.floor before each {@code (int) posX/posY/posZ}; the number of casts changed. */
    private static int floorPositions(MethodNode m) {
        List<AbstractInsnNode[]> casts = find(m, entityField("posX", "posY", "posZ"), op(Opcodes.D2I));
        for (AbstractInsnNode[] r : casts) before(m, r[1], floor());
        return casts.size();
    }

    static List<PortFix> all() {
        List<PortFix> all = new ArrayList<>();
        all.add(PortFix.of(P + "Block/Desk", "Breaking a desk drops its 18-slot drawer too (it was lost)", (c, a) -> {
            MethodNode m = a.method("breakBlock");
            AbstractInsnNode[] tile = one(m, type(Opcodes.CHECKCAST, "/TileEntityDesk"), op(Opcodes.ASTORE));
            AbstractInsnNode[] r = one(m, load(Opcodes.ALOAD, 1), load(Opcodes.ILOAD, 2), load(Opcodes.ILOAD, 3), load(Opcodes.ILOAD, 4),
                    load(Opcodes.ALOAD, 5), call("updateNeighborsAboutBlockChange"));
            if (tile == null || r == null) return false;
            before(m, r[0], aload(1), iload(2), iload(3), iload(4), aload(((VarInsnNode) tile[1]).var),
                    hook(HOOKS, "dropDrawer", "(" + a.mcDesc("net/minecraft/world/World") + "IIILjava/lang/Object;)V"));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Model/ModelGolem", "The golem's head turns with its head yaw (it read the render scale, so it barely turned)", (c, a) -> {
            MethodNode m = a.method("setRotationAngles");
            AbstractInsnNode[] r = one(m, load(Opcodes.FLOAD, 6), ldc(57.295776F), op(Opcodes.FDIV), field(Opcodes.PUTFIELD, "rotateAngleY"));
            if (r == null) return false;
            ((VarInsnNode) r[0]).var = 4;
            return true;
        }));
        all.add(PortFix.of(P + "Entity/TileEntity/TileEntityPedestal", "A pedestal craft strikes lightning with the result's instability in percent (integer division made it 0 or 100%)", (c, a) -> {
            MethodNode m = null;
            AbstractInsnNode[] r = null;
            for (MethodNode mm : c.methods) {
                AbstractInsnNode[] found = one(mm, call("getInstability"), intConst(100), op(Opcodes.IDIV), op(Opcodes.I2F));
                if (found == null) continue;
                if (r != null) return false;
                m = mm;
                r = found;
            }
            if (r == null) return false;
            remove(m, r[1]);
            replace(m, r[2], insn(Opcodes.I2F));
            replace(m, r[3], cst(100.0F), insn(Opcodes.FDIV));
            return true;
        }));
        for (String gen : new String[] {"World/WorldGenShadowTrees", "World/WorldGenCookieTrees"}) {
            all.add(PortFix.of(P + gen, "Tree vines hang down through air (they overwrote up to four solid blocks below and stopped at the first air)", (c, a) -> {
                MethodNode m = a.method("growVines");
                AbstractInsnNode[] r = one(m, call("isAir"), op(Opcodes.IFNE));
                if (r == null) return false;
                ((JumpInsnNode) r[1]).setOpcode(Opcodes.IFEQ);
                return true;
            }));
        }
        for (String slab : new String[] {"LapisLazuliStep", "ShadowCobbleStep", "ShadowPlanksStep", "ShadowStoneBricksStep", "AngelStep"}) {
            all.add(PortFix.of(P + "Block/" + slab, "Silk touch on a double slab gives what breaking it by hand gives (it gave the whole double slab block)", (c, a) -> {
                if (a.method("canSilkHarvest", "()Z") != null || a.method("createStackedBlock") == null) return false;
                MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "canSilkHarvest", "()Z", null, null);
                m.instructions.add(insn(Opcodes.ICONST_0));
                m.instructions.add(insn(Opcodes.IRETURN));
                m.maxStack = 1;
                m.maxLocals = 1;
                c.methods.add(m);
                return true;
            }));
        }
        all.add(PortFix.of(P + "Block/Jar", "Silk touch on a jar gives what breaking it by hand gives (it gave the jar plus its contents)", (c, a) -> {
            MethodNode m = a.method("canSilkHarvest", "()Z");
            AbstractInsnNode[] r = one(m, op(Opcodes.ICONST_1), op(Opcodes.IRETURN));
            if (r == null || code(m).size() != 2) return false;
            replace(m, r[0], insn(Opcodes.ICONST_0));
            return true;
        }));
        all.add(PortFix.of(P + "Block/Jar", "A Light freed from a jar gets a real skin (a jar set without an item freed a Light with the eye colour as skin)", (c, a) -> {
            MethodNode m = a.method("breakBlock");
            AbstractInsnNode[] r = one(m, call("setSkin"));
            if (r == null) return false;
            before(m, r[0], hook(HOOKS, "freedSkin", "(I)I"));
            return true;
        }));
        for (String renderer : new String[] {"Renderer/JarRenderer", "Entity/TileEntity/TileEntityJarRenderer", "Entity/TileEntity/TileEntityDeskRenderer"}) {
            all.add(PortFix.of(P + renderer, "A Light in a jar is drawn with a Light texture that exists (Light5-8 and the eye colour were missing textures)", (c, a) -> {
                int done = 0;
                for (MethodNode m : c.methods) {
                    for (AbstractInsnNode[] r : find(m, ldc("shadowworld:textures/entity/Light"))) {
                        AbstractInsnNode i = r[0];
                        while (i != null && !(i instanceof MethodInsnNode call && call.name.equals("append") && call.desc.startsWith("(I)"))) {
                            if (i instanceof MethodInsnNode call && call.name.equals("toString")) {
                                i = null;
                                break;
                            }
                            i = i.getNext();
                        }
                        if (i == null) return false;
                        before(m, i, hook(HOOKS, "lightSkin", "(I)I"));
                        done++;
                    }
                }
                return done > 0;
            }));
        }
        all.add(PortFix.of(P + "Block/GamandiumRune", "A Gamandium rune takes at most its share of the table's power (more runes than power made it negative and crashed the cost roll)", (c, a) -> {
            String world = a.mcDesc("net/minecraft/world/World");
            MethodNode m = a.method("getEnchantPowerBonus", "(" + world + "III)F");
            if (m == null || code(m).size() != 2 || one(m, ldc(-1.0F), op(Opcodes.FRETURN)) == null) return false;
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            if (m.localVariables != null) m.localVariables.clear();
            m.instructions.add(aload(1));
            m.instructions.add(iload(2));
            m.instructions.add(iload(3));
            m.instructions.add(iload(4));
            m.instructions.add(hook(HOOKS, "gamandiumBonus", "(" + world + "III)F"));
            m.instructions.add(insn(Opcodes.FRETURN));
            m.maxStack = 4;
            m.maxLocals = 5;
            return true;
        }));
        all.add(PortFix.of(P + "Block/ShadowBush", "Picking a Shadow berry adds it on the server only (the client showed a ghost berry)", (c, a) -> {
            MethodNode m = a.method("onBlockActivated");
            AbstractInsnNode[] r = one(m, call("addItemStackToInventory"));
            if (r == null) return false;
            before(m, r[0], aload(1));
            replace(m, r[0], hook(HOOKS, "serverAdd", "(" + a.mcDesc("net/minecraft/entity/player/InventoryPlayer") + a.mcDesc("net/minecraft/item/ItemStack")
                    + a.mcDesc("net/minecraft/world/World") + ")Z"));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Block/WheaterBlock", "The weather toggler's message is sent once, from the server (it printed on both sides)", (c, a) -> {
            MethodNode m = a.method("onBlockActivated");
            List<AbstractInsnNode[]> r = find(m, call("addChatMessage"));
            if (r.isEmpty()) return false;
            for (AbstractInsnNode[] chat : r) {
                replace(m, chat[0], hook(HOOKS, "serverChat", "(" + a.mcDesc("net/minecraft/entity/player/EntityPlayer") + a.mcDesc("net/minecraft/util/IChatComponent") + ")V"));
            }
            return true;
        }));
        all.add(PortFix.of(P + "Block/BlockEye", "An Eye broken in creative mode drops nothing", (c, a) -> {
            MethodNode m = a.method("onBlockHarvested");
            AbstractInsnNode[] r = one(m, call("dropBlockAsItem", "(" + a.mcDesc("net/minecraft/world/World") + "IIIII)V"));
            if (r == null) return false;
            before(m, r[0], aload(6));
            replace(m, r[0], hook(HOOKS, "eyeDrop", "(" + a.mcDesc("net/minecraft/block/Block") + a.mcDesc("net/minecraft/world/World") + "IIIII"
                    + a.mcDesc("net/minecraft/entity/player/EntityPlayer") + ")V"));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "GUI/ContainerGoldenSoulFurnace", "Shift-click in the Golden Soul furnace uses its own slot ranges (2-28 inventory, 29-37 hotbar; it skipped the first inventory slot)", (c, a) -> {
            MethodNode m = a.method("transferStackInSlot");
            AbstractInsnNode[] inv = one(m, load(Opcodes.ILOAD, 2), op(Opcodes.ICONST_3), op(Opcodes.IF_ICMPLT), load(Opcodes.ILOAD, 2), intConst(30), op(Opcodes.IF_ICMPGE));
            AbstractInsnNode[] bar = one(m, load(Opcodes.ILOAD, 2), intConst(30), op(Opcodes.IF_ICMPLT), load(Opcodes.ILOAD, 2), intConst(39), op(Opcodes.IF_ICMPGE));
            if (inv == null || bar == null) return false;
            replace(m, inv[1], insn(Opcodes.ICONST_2));
            replace(m, inv[4], new IntInsnNode(Opcodes.BIPUSH, 29));
            replace(m, bar[1], new IntInsnNode(Opcodes.BIPUSH, 29));
            replace(m, bar[4], new IntInsnNode(Opcodes.BIPUSH, 38));
            return true;
        }));
        all.add(PortFix.of(P + "Entity/TileEntity/TileEntityGoldenSoulFurnace", "Hoppers take anything from the Golden Soul furnace's output (it is slot 1: the vanilla fuel rule let only buckets out)", (c, a) -> {
            MethodNode m = a.method("canExtractItem");
            AbstractInsnNode[] r = one(m, load(Opcodes.ILOAD, 1), op(Opcodes.ICONST_1), op(Opcodes.IF_ICMPNE));
            if (r == null) return false;
            replace(m, r[1], insn(Opcodes.ICONST_M1));
            return true;
        }));
        for (String menu : new String[] {"GUI/ContainerTravellingDwarfInventory", "GUI/ContainerTravellingDwarfMerchant"}) {
            all.add(PortFix.of(P + menu, "A Travelling Dwarf's menu closes when the dwarf dies or is 8+ blocks away (items could go into a dead dwarf)", (c, a) -> {
                MethodNode m = a.method("canInteractWith");
                FieldInsnNode dwarf = null;
                for (var f : c.fields) if (f.name.equals("dwarf")) dwarf = new FieldInsnNode(Opcodes.GETFIELD, c.name, f.name, f.desc);
                if (m == null || dwarf == null || code(m).size() != 2 || one(m, op(Opcodes.ICONST_1), op(Opcodes.IRETURN)) == null) return false;
                replace(m, code(m).get(0), aload(0), dwarf, aload(1),
                        hook(HOOKS, "nearDwarf", "(Ljava/lang/Object;" + a.mcDesc("net/minecraft/entity/player/EntityPlayer") + ")Z"));
                m.maxStack = Math.max(m.maxStack, 2);
                return true;
            }));
        }
        all.add(PortFix.of(P + "GUI/ContainerTravellingDwarfInventory", "Shift-clicking a dwarf partner's bag reaches the whole hotbar (slots 14-49; it stopped at 45)", (c, a) -> {
            MethodNode m = a.method("transferStackInSlot");
            AbstractInsnNode[] r = one(m, intConst(14), intConst(46), op(Opcodes.ICONST_1), call("mergeItemStack"));
            if (r == null) return false;
            replace(m, r[1], new IntInsnNode(Opcodes.BIPUSH, 50));
            return true;
        }));
        all.add(PortFix.of(P + "Handlers/RecipesTwinDaggers", "The Twin Daggers recipe takes exactly one Soul Dagger (it took any number and ate the extras)", (c, a) -> {
            MethodNode m = a.method("matches");
            AbstractInsnNode[] r = one(m, call("isEmpty", "()Z"));
            if (r == null || !((MethodInsnNode) r[0]).owner.equals("java/util/ArrayList")) return false;
            replace(m, r[0], hook(HOOKS, "notExactlyOne", "(Ljava/util/ArrayList;)Z"));
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityFallingAngelPortal", "A falling Angel Portal crystal lands only on a replaceable block, else drops as an item (it overwrote the block)", (c, a) -> {
            MethodNode m = a.method("onUpdate");
            String block = a.mcDesc("net/minecraft/block/Block");
            AbstractInsnNode[] r = one(m, call("setBlock", "(III" + block + "II)Z"));
            if (r == null) return false;
            before(m, r[0], aload(0));
            replace(m, r[0], hook(HOOKS, "placeOrDrop", "(" + a.mcDesc("net/minecraft/world/World") + "III" + block + "IILjava/lang/Object;)Z"));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityBlazure", "The Blazure breaks only breakable blocks (it broke bedrock, end portal frames and command blocks)", (c, a) -> {
            List<AbstractInsnNode[]> r = new ArrayList<>();
            MethodNode m = null;
            for (MethodNode mm : c.methods) {
                List<AbstractInsnNode[]> found = find(mm, call("canEntityDestroy"));
                if (found.isEmpty()) continue;
                if (m != null) return false;
                m = mm;
                r = found;
            }
            if (r.size() != 1) return false;
            MethodInsnNode call = (MethodInsnNode) r.get(0)[0];
            if (call.getOpcode() != Opcodes.INVOKEVIRTUAL) return false;
            String args = call.desc.substring(1, call.desc.indexOf(')'));
            String expected = a.mcDesc("net/minecraft/world/IBlockAccess") + "III" + a.mcDesc("net/minecraft/entity/Entity");
            if (!args.equals(expected)) return false;
            replace(m, call, hook(HOOKS, "blazureDestroys", "(" + a.mcDesc("net/minecraft/block/Block") + "Ljava/lang/Object;III" + a.mcDesc("net/minecraft/entity/Entity") + ")Z"));
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityBlazure", "The Blazure leaves what did not fit when it picks up an item (the rest of the stack vanished)", (c, a) -> {
            MethodNode m = null;
            AbstractInsnNode[] r = null;
            for (MethodNode mm : c.methods) {
                AbstractInsnNode[] found = one(mm, call("onItemPickup"), op(Opcodes.ALOAD), call("setDead"));
                if (found == null) continue;
                if (r != null) return false;
                m = mm;
                r = found;
            }
            if (r == null) return false;
            MethodInsnNode dead = (MethodInsnNode) r[2];
            if (!dead.owner.endsWith("/EntityItem")) return false;
            replace(m, dead, hook(HOOKS, "pickedUp", "(" + a.mcDesc("net/minecraft/entity/item/EntityItem") + ")V"));
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityBlazure", "The Blazure's summoned skeletons target only a living creature (a non-living target threw a ClassCastException)", (c, a) -> {
            MethodNode m = null;
            AbstractInsnNode[] r = null;
            for (MethodNode mm : c.methods) {
                AbstractInsnNode[] found = one(mm, field(Opcodes.GETFIELD, "entityToAttack"), type(Opcodes.CHECKCAST, "/EntityLivingBase"));
                if (found == null) continue;
                if (r != null) return false;
                m = mm;
                r = found;
            }
            if (r == null) return false;
            replace(m, r[1], aload(0), hook(HOOKS, "livingTarget", "(" + a.mcDesc("net/minecraft/entity/Entity") + "Ljava/lang/Object;)"
                    + a.mcDesc("net/minecraft/entity/EntityLivingBase")));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityCookiePig", "A Cookie Pig's bites are saved (a reload reset it to 5)", (c, a) -> {
            String nbt = a.mcDesc("net/minecraft/nbt/NBTTagCompound");
            MethodNode write = a.method("writeEntityToNBT", "(" + nbt + ")V");
            MethodNode read = a.method("readEntityFromNBT", "(" + nbt + ")V");
            if (write == null || read == null || !a.hasField("eatstat")) return false;
            AbstractInsnNode[] wret = one(write, op(Opcodes.RETURN));
            AbstractInsnNode[] rret = one(read, op(Opcodes.RETURN));
            AbstractInsnNode[] set = one(write, call("setInteger"));
            if (wret == null || rret == null || set == null) return false;
            MethodInsnNode setInt = (MethodInsnNode) set[0];
            before(write, wret[0], aload(1), cst("EatStat"), aload(0), new FieldInsnNode(Opcodes.GETFIELD, c.name, "eatstat", "I"),
                    new MethodInsnNode(setInt.getOpcode(), setInt.owner, setInt.name, setInt.desc, setInt.itf));
            before(read, rret[0], aload(0), aload(1), cst("EatStat"), aload(0), new FieldInsnNode(Opcodes.GETFIELD, c.name, "eatstat", "I"),
                    hook(HOOKS, "intOr", "(" + nbt + "Ljava/lang/String;I)I"), new FieldInsnNode(Opcodes.PUTFIELD, c.name, "eatstat", "I"));
            write.maxStack = Math.max(write.maxStack, 3);
            read.maxStack = Math.max(read.maxStack, 4);
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityCrossBowArrow", "A crossbow bolt's hit is caused by its shooter, and a burning bolt sets its target alight", (c, a) -> {
            MethodNode m = a.method("onUpdate", "()V");
            String source = a.mcDesc("net/minecraft/util/DamageSource");
            String entity = a.mcDesc("net/minecraft/entity/Entity");
            AbstractInsnNode[] r = one(m, field(Opcodes.GETSTATIC, "generic"), op(Opcodes.ILOAD), op(Opcodes.I2F), call("attackEntityFrom"));
            FieldInsnNode shooter = null;
            for (var f : c.fields) if (f.name.equals("shootingEntity") && f.desc.equals(entity)) shooter = new FieldInsnNode(Opcodes.GETFIELD, c.name, f.name, f.desc);
            if (r == null || shooter == null) return false;
            replace(m, r[0], aload(0), aload(0), shooter, hook(HOOKS, "boltSource", "(" + entity + entity + ")" + source));
            before(m, r[3], aload(0));
            replace(m, r[3], hook(HOOKS, "boltHit", "(" + entity + source + "FLjava/lang/Object;)Z"));
            grow(m, 2, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityCookiePet", "The owner can feed their Cookie Pet a Golden Cookie (the sit toggle ran first), and a summoned pet starts at size 2 with food", (c, a) -> {
            MethodNode interact = a.method("interact");
            String nbt = a.mcDesc("net/minecraft/nbt/NBTTagCompound");
            MethodNode read = a.method("readEntityFromNBT", "(" + nbt + ")V");
            AbstractInsnNode[] owner = one(interact, call("func_152114_e"));
            AbstractInsnNode[] size = one(read, ldc("Size"), call("getInteger"));
            AbstractInsnNode[] hunger = one(read, ldc("HungerTicks"), call("getInteger"));
            FieldInsnNode golden = null;
            for (AbstractInsnNode i : code(interact)) {
                if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC && f.name.equals("GoldenCookie")) golden = f;
            }
            if (owner == null || size == null || hunger == null || golden == null) return false;
            before(interact, owner[0], new FieldInsnNode(Opcodes.GETSTATIC, golden.owner, golden.name, golden.desc));
            replace(interact, owner[0], hook(HOOKS, "ownerToggles", "(" + a.mcDesc("net/minecraft/entity/passive/EntityTameable")
                    + a.mcDesc("net/minecraft/entity/EntityLivingBase") + a.mcDesc("net/minecraft/item/Item") + ")Z"));
            grow(interact, 1, 0);
            String intOr = "(" + nbt + "Ljava/lang/String;I)I";
            before(read, size[1], insn(Opcodes.ICONST_1));
            replace(read, size[1], hook(HOOKS, "intOr", intOr));
            before(read, hunger[1], new IntInsnNode(Opcodes.SIPUSH, 1000));
            replace(read, hunger[1], hook(HOOKS, "intOr", intOr));
            grow(read, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityTravellingDwarf", "A Travelling Dwarf's name comes from the name roll (it used the weapon roll, so only 50 names appeared)", (c, a) -> {
            List<AbstractInsnNode[]> hits = new ArrayList<>();
            for (MethodNode mm : c.methods) hits.addAll(find(mm, field(Opcodes.GETFIELD, "names"), load(Opcodes.ILOAD, 2), intConst(7), op(Opcodes.IADD), op(Opcodes.AALOAD)));
            if (hits.size() != 1) return false;
            ((VarInsnNode) hits.get(0)[1]).var = 3;
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityTravellingDwarf", "A dwarf partner eats the first food in its bag and keeps its weapon (with two foods it shuffled its weapon into the bag)", (c, a) -> {
            MethodNode m = a.method("updateAITick", "()V");
            AbstractInsnNode[] r = one(m, call("setEating"), op(Opcodes.IINC));
            AbstractInsnNode[] items = one(m, op(Opcodes.ALOAD), call("getItems"), op(Opcodes.ARRAYLENGTH), op(Opcodes.IF_ICMPGE));
            if (r == null || items == null || ((IincInsnNode) r[1]).incr != 1) return false;
            MethodInsnNode getItems = (MethodInsnNode) items[1];
            after(m, r[0], aload(0), new MethodInsnNode(getItems.getOpcode(), getItems.owner, getItems.name, getItems.desc, getItems.itf),
                    insn(Opcodes.ARRAYLENGTH), new VarInsnNode(Opcodes.ISTORE, ((IincInsnNode) r[1]).var));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Entity/EntityJellyFish", "A jellyfish picks its swim heading from a full circle (half a circle made them all drift towards +z)", (c, a) -> {
            List<AbstractInsnNode[]> hits = new ArrayList<>();
            MethodNode m = null;
            for (MethodNode mm : c.methods) {
                List<AbstractInsnNode[]> found = find(mm, call("nextFloat"), ldc(3.1415927F), op(Opcodes.FMUL), op(Opcodes.FCONST_1), op(Opcodes.FMUL));
                if (found.isEmpty()) continue;
                m = mm;
                hits.addAll(found);
            }
            if (hits.size() != 1) return false;
            replace(m, hits.get(0)[3], insn(Opcodes.FCONST_2));
            return true;
        }));
        for (String stone : new String[] {"Entity/EntityFireStone", "Entity/EntityWaterStone"}) {
            all.add(PortFix.of(P + stone, "An element stone places its block in the block it hit (it cast the position, one block off below 0)", (c, a) -> {
                MethodNode m = a.method("onImpact");
                if (m == null || find(m, entityField("posX", "posY", "posZ"), op(Opcodes.D2I)).size() != 3) return false;
                floorPositions(m);
                return true;
            }));
        }
        all.add(PortFix.of(P + "Item/ShadowSeeds", "A renamed Soul sets the spawn at the block the player stands in (it cast the position, one block off below 0)", (c, a) -> {
            MethodNode m = a.method("onItemUse");
            if (m == null || one(m, call("setSpawnChunk")) == null || find(m, entityField("posX", "posY", "posZ"), op(Opcodes.D2I)).size() != 3) return false;
            floorPositions(m);
            return true;
        }));
        all.add(PortFix.of(P + "Item/ShadowBucket", "A Shadow Bucket filled with a full inventory drops the filled bucket (it dropped an empty one and lost the fluid)", (c, a) -> {
            MethodNode m = a.method("onItemRightClick");
            List<AbstractInsnNode[]> r = find(m, call("addItemStackToInventory"));
            if (r.size() != 4) return false;
            for (AbstractInsnNode[] add : r) {
                replace(m, add[0], hook(HOOKS, "giveOrDrop", "(" + a.mcDesc("net/minecraft/entity/player/InventoryPlayer") + a.mcDesc("net/minecraft/item/ItemStack") + ")Z"));
            }
            return true;
        }));
        all.add(PortFix.of(P + "Item/ShadowHoe", "Shadow hoes till vanilla dirt and grass into farmland as well", (c, a) -> {
            MethodNode m = a.method("onItemUse");
            AbstractInsnNode[] grass = one(m, op(Opcodes.ALOAD), field(Opcodes.GETSTATIC, "ShadowGrass"), op(Opcodes.IF_ACMPEQ));
            AbstractInsnNode[] field = one(m, field(Opcodes.GETSTATIC, "Shadowfield"), op(Opcodes.ASTORE));
            if (grass == null || field == null) return false;
            int found = ((VarInsnNode) grass[0]).var;
            String block = a.mcDesc("net/minecraft/block/Block");
            after(m, grass[1], aload(found), hook(HOOKS, "matchSoil", "(" + block + block + ")" + block));
            after(m, field[0], aload(found), hook(HOOKS, "tilledFor", "(" + block + block + ")" + block));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Handlers/ShadowEventClass", "The diary is kept on death without a copy staying in the drops (each death duplicated it)", (c, a) -> {
            MethodNode m = a.method("onPlayerDrop");
            AbstractInsnNode[] r = one(m, op(Opcodes.ALOAD), call("getEntityItem"), call("addItemStackToInventory"), op(Opcodes.POP));
            if (r == null) return false;
            int item = ((VarInsnNode) r[0]).var;
            before(m, r[2], aload(item));
            replace(m, r[2], hook(HOOKS, "keepDiary", "(" + a.mcDesc("net/minecraft/entity/player/InventoryPlayer") + a.mcDesc("net/minecraft/item/ItemStack")
                    + "Ljava/lang/Object;)Z"));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Handlers/ShadowEventClass", "Respawning over a quicksilver sea reaches the quicksilver, so the brick, boat and note come (the scan stopped at the first air)", (c, a) -> {
            MethodNode m = a.method("onPlayerRespawn");
            AbstractInsnNode[] air = one(m, call("getBlock"), field(Opcodes.GETSTATIC, "air"), op(Opcodes.IF_ACMPNE));
            AbstractInsnNode[] qs = one(m, call("getBlock"), field(Opcodes.GETSTATIC, "quicksilverStill"), op(Opcodes.IF_ACMPNE));
            if (air == null || qs == null) return false;
            FieldInsnNode quick = (FieldInsnNode) qs[1];
            String block = a.mcDesc("net/minecraft/block/Block");
            before(m, air[0], new FieldInsnNode(Opcodes.GETSTATIC, quick.owner, quick.name, quick.desc));
            replace(m, air[0], hook(HOOKS, "respawnScan", "(" + a.mcDesc("net/minecraft/world/World") + "III" + block + ")" + block));
            grow(m, 1, 0);
            return true;
        }));
        all.add(PortFix.of(P + "Handlers/ShadowEventClass", "Bone meal on a Shadow or Cookie sapling is used up when it grows the tree (it never was: endless instant trees)", (c, a) -> {
            MethodNode m = a.method("bonemealUsed");
            List<AbstractInsnNode[]> r = find(m, call("growTree"));
            if (r.size() != 2) return false;
            for (AbstractInsnNode[] grow : r) after(m, grow[0], aload(1), hook(HOOKS, "allow", "(Ljava/lang/Object;)V"));
            return true;
        }));
        all.add(PortFix.of(P + "Handlers/ShadowRenderClass", "Contact lenses tint the view with the level's real colour (integer division turned most levels black)", (c, a) -> {
            MethodNode m = a.method("renderFirstLensEffect");
            List<AbstractInsnNode[]> r = find(m, intConst(255), op(Opcodes.IDIV), op(Opcodes.I2F));
            if (r.size() != 3) return false;
            for (AbstractInsnNode[] div : r) {
                remove(m, div[0]);
                replace(m, div[1], insn(Opcodes.I2F));
                replace(m, div[2], cst(255.0F), insn(Opcodes.FDIV));
            }
            return true;
        }));
        all.add(PortFix.of(P + "Handlers/ShadowRenderClass", "Frozen creatures show their ice block whatever other effects they have, centred on them", (c, a) -> {
            MethodNode m = a.method("renderFreezeEffect");
            AbstractInsnNode[] color = one(m, call("getDataWatcher"), intConst(7), call("getWatchableObjectInt"), ldc(7842303));
            List<AbstractInsnNode[]> sides = find(m, entityField("width"), op(Opcodes.FNEG), op(Opcodes.F2D));
            if (color == null || sides.size() != 2) return false;
            remove(m, color[0], color[1]);
            replace(m, color[2], hook(HOOKS, "iceColor", "(Ljava/lang/Object;)I"));
            for (AbstractInsnNode[] side : sides) replace(m, side[1], hook(HOOKS, "iceHalf", "(F)F"));
            return true;
        }));
        all.add(PortFix.of(P + "World/Biome/BiomeGenShadowSwamp", "Shadow Swampland's quicksilver puddles generate (the column scan stopped at the first empty cell, the top of the world)", (c, a) -> {
            MethodNode m = a.method("genTerrainBlocks");
            AbstractInsnNode[] empty = one(m, op(Opcodes.AALOAD), op(Opcodes.IFNULL));
            AbstractInsnNode[] down = one(m, op(Opcodes.IINC), op(Opcodes.GOTO));
            if (empty == null || down == null || ((IincInsnNode) down[0]).incr != -1) return false;
            AbstractInsnNode label = down[0].getPrevious();
            while (label != null && !(label instanceof LabelNode)) {
                if (real(label)) return false;
                label = label.getPrevious();
            }
            if (label == null) return false;
            ((JumpInsnNode) empty[1]).label = (LabelNode) label;
            return true;
        }));
        return all;
    }
}
