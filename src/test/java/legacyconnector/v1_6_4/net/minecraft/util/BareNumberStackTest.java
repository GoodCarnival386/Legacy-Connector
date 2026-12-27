package legacyconnector.v1_6_4.net.minecraft.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.function.Function;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;
import org.kylebeep.legacyconnector.v1_7_10.bridge.ItemBridge;

/** A stack a mod wrote with nothing but its number: the number of a mod for 1.6.4 and older is one of its own version's. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class BareNumberStackTest {
    private static final IdRegistry.Resolver NO_OBJECTS = new IdRegistry.Resolver() {
        public Object block(String n) { return null; }
        public Object item(String n) { return null; }
        public Object biome(String f) { return null; }
        public Object potion(String f) { return null; }
        public Object enchantment(String f) { return null; }
    };

    private OpenItemRegistry items;

    @BeforeEach
    void open() throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        items = OpenItemRegistry.open();
        Ids.useForTest(IdRegistry.vanilla(NO_OBJECTS).logTo(s -> {}), new Block[IdRegistry.Kind.BLOCK.size], new Item[IdRegistry.Kind.ITEM.size]);
    }

    @AfterEach
    void close() throws Exception {
        Ids.forgetForTest();
        items.restore();
    }

    @SuppressWarnings("unchecked")
    private static Function<NBTTagCompound, ItemStack> reader(boolean old) throws Exception {
        var loader = new ClassLoader(BareNumberStackTest.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String n, boolean resolve) throws ClassNotFoundException {
                if (!n.equals("testmod1710.StackReader1710")) return super.loadClass(n, resolve);
                Class<?> known = findLoadedClass(n);
                if (known != null) return known;
                try (var in = getParent().getResourceAsStream(n.replace('.', '/') + ".class")) {
                    byte[] b = in.readAllBytes();
                    return defineClass(n, b, 0, b.length);
                } catch (java.io.IOException e) {
                    throw new ClassNotFoundException(n, e);
                }
            }
        };
        if (old) Ids.leave(Ids.enter("1.6.4", loader));
        return (Function<NBTTagCompound, ItemStack>) loader.loadClass("testmod1710.StackReader1710").getConstructor().newInstance();
    }

    private static NBTTagCompound tag(int id) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setShort("id", (short) id);
        tag.setByte("Count", (byte) 3);
        tag.setShort("Damage", (short) 2);
        return tag;
    }

    @Test
    void anOldModsNumberIsOneOfItsVersion() throws Exception {
        Item cell = ItemBridge.byId(280); // a registered one: a stack of another is empty
        Ids.claimItem(cell, 6000 - 256);
        ItemStack read = reader(true).apply(tag(6000));
        assertSame(cell, read.getItem());
        assertEquals(3, ItemStack.mcc$get$stackSize(read));
        assertEquals(2, read.getItemDamage());
        assertNull(reader(true).apply(tag(6001)), "nobody has it");
    }

    /** The recipes of a block made before the block itself: the stack has the number until then, and the item from then on. */
    @Test
    void aNumberNobodyHasYetBecomesTheItemThatTakesIt() {
        ItemStack result = new ItemStack(6100, 4, 2);
        assertNull(result.getItem());
        assertEquals(6100, legacyconnector.v1_6_4.facade.net.minecraft.item.ItemStack.mcc$get$itemID(result));
        assertEquals(4, ItemStack.mcc$get$stackSize(result));
        assertEquals(2, result.getItemDamage());
        ItemStack copy = result.copy();
        ItemStack.mcc$set$stackSize(result, 5);
        Item cell = ItemBridge.byId(280);
        Ids.claimItem(cell, 6100 - 256);
        assertSame(cell, result.getItem());
        assertEquals(5, result.mcc$modern().getCount());
        assertEquals(2, result.getItemDamage());
        assertSame(cell, copy.getItem());
        assertEquals(4, ItemStack.mcc$get$stackSize(copy));
    }

    @Test
    void anotherItemPutIntoAWaitingStackStays() {
        ItemStack stack = new ItemStack(6200, 1, 0);
        Item paper = ItemBridge.byId(339), cell = ItemBridge.byId(280);
        stack.setItem(paper);
        Ids.claimItem(cell, 6200 - 256);
        assertSame(paper, stack.getItem());
        assertNull(new ItemStack(0, 1, 0).getItem());
    }

    @Test
    void a1710ModsNumberIsStill1710s() throws Exception {
        Item cell = new Item();
        Ids.claimItem(cell, 264 - 256);
        assertSame(ItemBridge.byId(264), reader(false).apply(tag(264)).getItem());
    }

    /** Thaumcraft 3 gives magic to everything whose enchantment list is not null; a tag of another mod on the stack made it one (#721). */
    @Test
    void aTagWithoutEnchantmentsIsNoEnchantmentList() {
        ItemStack stack = new ItemStack(ItemBridge.byId(280));
        assertNull(legacyconnector.v1_6_4.facade.net.minecraft.item.ItemStack.mcc$legacy$getEnchantmentTagList(stack));
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("other", new NBTTagCompound());
        stack.setTagCompound(tag);
        assertNull(legacyconnector.v1_6_4.facade.net.minecraft.item.ItemStack.mcc$legacy$getEnchantmentTagList(stack));
        assertEquals(0, stack.getEnchantmentTagList().tagCount(), "1.7.10 answers an empty list");
    }
}
