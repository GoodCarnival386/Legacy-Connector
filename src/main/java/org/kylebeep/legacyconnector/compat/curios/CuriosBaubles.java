package org.kylebeep.legacyconnector.compat.curios;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.baubles.api.BaubleType;
import legacyconnector.v1_7_10.baubles.api.IBauble;
import legacyconnector.v1_7_10.baubles.api.expanded.IBaubleExpanded;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.ItemBridge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

/**
 * Baubles -> Curios bridge. Legacy items implementing {@link IBauble} become curios for the slot matching their
 * bauble type, players get the slots Baubles had (amulet, two rings, belt), and {@code BaublesApi.getBaubles} is a
 * view over those Curios slots. Callers must check {@code ModList.isLoaded("curios")} before touching this class:
 * loading it links against the Curios API.
 */
public final class CuriosBaubles {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Curios");
    /** By BaubleType ordinal. */
    private static final String[] SLOT = {"ring", "necklace", "belt", "curio", "head", "body", "charm"};
    /** Legacy Baubles inventory slot -> Curios slot id and index (Baubles' four slots, then Baubles Expanded's head, body, charm, trinket). */
    private static final String[] INV_ID = {"necklace", "ring", "ring", "belt", "head", "body", "charm", "curio"};
    private static final int[] INV_INDEX = {0, 0, 1, 0, 0, 0, 0, 0};

    /** The Curios slot ids an item may be worn in: its Baubles Expanded type names when it has them, else its {@link BaubleType}; {@code UNIVERSAL} takes any. */
    static Set<String> slotsOf(IBauble bauble, ItemStack stack) {
        Set<String> out = new LinkedHashSet<>();
        if (bauble instanceof IBaubleExpanded expanded) {
            String[] names = expanded.getBaubleTypes(stack);
            if (names != null) for (String n : names) addName(out, n);
        }
        if (out.isEmpty()) {
            BaubleType type = bauble.getBaubleType(stack);
            if (type == BaubleType.UNIVERSAL) out.addAll(java.util.List.of(SLOT));
            else if (type != null && type.ordinal() < SLOT.length) out.add(SLOT[type.ordinal()]);
        }
        return out;
    }

    private static void addName(Set<String> out, String name) {
        if (name == null) return;
        switch (name) {
            case "amulet" -> out.add("necklace");
            case "universal" -> out.addAll(java.util.List.of(SLOT));
            case "ring", "belt", "head", "body", "charm" -> out.add(name);
            case "trinket" -> out.add("curio");
            default -> { }
        }
    }

    /** Server side: whom Curios' calls still have to reach. */
    private static final WornTold TOLD = new WornTold();

    private CuriosBaubles() {}

    /** After legacy postInit: every IBauble item (all metadata variants) becomes a curio. */
    public static void registerItems() {
        int n = 0;
        for (Item legacy : ItemBridge.modItems()) {
            if (!(legacy instanceof IBauble bauble)) continue;
            for (net.minecraft.world.item.Item modern : legacy.mcc$variants.values()) {
                CuriosApi.registerCurio(modern, new BaubleCurio(bauble));
                n++;
            }
        }
        if (n > 0) LOG.info("Registered {} legacy bauble item(s) with Curios", n);
    }

    /** Slot definitions and slot tags for the generated data pack. */
    public static void data(Map<String, Supplier<byte[]>> out) {
        Map<String, Set<String>> tags = new LinkedHashMap<>();
        for (Item legacy : ItemBridge.modItems()) {
            if (!(legacy instanceof IBauble bauble)) continue;
            for (var e : legacy.mcc$variants.entrySet()) {
                Set<String> slots;
                try {
                    slots = slotsOf(bauble, new ItemStack(legacy, 1, e.getKey()));
                } catch (RuntimeException ex) {
                    continue;
                }
                for (String slot : slots) tags.computeIfAbsent(slot, k -> new LinkedHashSet<>()).add(BuiltInRegistries.ITEM.getKey(e.getValue()).toString());
            }
        }
        if (tags.isEmpty()) return;
        for (var e : tags.entrySet()) {
            JsonObject tag = new JsonObject();
            tag.addProperty("replace", false);
            JsonArray values = new JsonArray();
            e.getValue().forEach(values::add);
            tag.add("values", values);
            put(out, "data/curios/tags/item/" + e.getKey() + ".json", tag);
        }
        JsonObject ring = new JsonObject();
        ring.addProperty("size", 2); // Baubles had two ring slots
        put(out, "data/legacyconnector/curios/slots/ring.json", ring);
        JsonObject entities = new JsonObject();
        JsonArray ents = new JsonArray();
        ents.add("player");
        entities.add("entities", ents);
        JsonArray slots = new JsonArray();
        for (String s : SLOT) slots.add(s);
        entities.add("slots", slots);
        put(out, "data/legacyconnector/curios/entities/legacy_baubles.json", entities);
    }

    private static void put(Map<String, Supplier<byte[]>> out, String path, JsonObject json) {
        byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
        out.put(path, () -> bytes);
    }

    /** The player's slots themselves: reading gives the worn stack, writing calls no bauble ({@code InventoryBaubles} does that, as in Baubles). */
    public static IInventory inventory(EntityPlayer player) {
        return new BaublesInventory(player);
    }

    /** Puts a stack into the Curios slot that stands for Baubles slot {@code slot}, if the player has it and it is empty. */
    public static boolean wear(LivingEntity player, int slot, net.minecraft.world.item.ItemStack stack) {
        if (slot < 0 || slot >= INV_ID.length) return false;
        var handler = CuriosApi.getCuriosInventory(player).flatMap(h -> h.getStacksHandler(INV_ID[slot])).orElse(null);
        if (handler == null || INV_INDEX[slot] >= handler.getStacks().getSlots() || !handler.getStacks().getStackInSlot(INV_INDEX[slot]).isEmpty()) return false;
        handler.getStacks().setStackInSlot(INV_INDEX[slot], stack);
        return true;
    }

    private static EntityLivingBase legacy(LivingEntity entity) {
        return EntityBridge.wrap(entity) instanceof EntityLivingBase l ? l : null;
    }

    /** What {@link #TOLD} calls a Curios slot. */
    private static String key(String id, int index) {
        return id + ':' + index;
    }

    record BaubleCurio(IBauble bauble) implements ICurioItem {
        @Override
        public void curioTick(SlotContext ctx, net.minecraft.world.item.ItemStack stack) {
            EntityLivingBase e = legacy(ctx.entity());
            if (e == null) return;
            bauble.onWornTick(ItemStack.mcc$wrap(stack), e);
            // a mod may have written into the slot array without calling anything
            if (e instanceof EntityPlayer player) legacyconnector.v1_7_10.baubles.common.lib.PlayerHandler.mcc$writeBack(player);
        }

        @Override
        public void onEquip(SlotContext ctx, net.minecraft.world.item.ItemStack prev, net.minecraft.world.item.ItemStack stack) {
            EntityLivingBase e = legacy(ctx.entity());
            if (e != null && TOLD.putOn(ctx.entity(), key(ctx.identifier(), ctx.index()), stack)) bauble.onEquipped(ItemStack.mcc$wrap(stack), e);
        }

        @Override
        public void onUnequip(SlotContext ctx, net.minecraft.world.item.ItemStack next, net.minecraft.world.item.ItemStack stack) {
            EntityLivingBase e = legacy(ctx.entity());
            var worn = e == null ? null : TOLD.takenOff(ctx.entity(), key(ctx.identifier(), ctx.index()), next, stack);
            if (worn != null) bauble.onUnequipped(ItemStack.mcc$wrap(worn), e);
        }

        @Override
        public boolean canEquip(SlotContext ctx, net.minecraft.world.item.ItemStack stack) {
            ItemStack legacyStack = ItemStack.mcc$wrap(stack);
            EntityLivingBase e = legacy(ctx.entity());
            return slotsOf(bauble, legacyStack).contains(ctx.identifier()) && (e == null || bauble.canEquip(legacyStack, e));
        }

        @Override
        public boolean canUnequip(SlotContext ctx, net.minecraft.world.item.ItemStack stack) {
            EntityLivingBase e = legacy(ctx.entity());
            return e == null || bauble.canUnequip(ItemStack.mcc$wrap(stack), e);
        }
    }

    /** Baubles' player inventory as a view over the Curios slots. */
    private static final class BaublesInventory implements IInventory {
        /** Weak: this is kept for the player ({@code PlayerHandler}). */
        private final java.lang.ref.WeakReference<EntityPlayer> player;

        BaublesInventory(EntityPlayer player) {
            this.player = new java.lang.ref.WeakReference<>(player);
        }

        private LivingEntity wearer() {
            EntityPlayer p = player.get();
            return p != null && p.mcc$entity() instanceof LivingEntity living ? living : null;
        }

        private Optional<ICurioStacksHandler> handler(int slot) {
            LivingEntity living = slot < 0 || slot >= INV_ID.length ? null : wearer();
            if (living == null) return Optional.empty();
            return CuriosApi.getCuriosInventory(living).flatMap(h -> h.getStacksHandler(INV_ID[slot]))
                    .filter(h -> INV_INDEX[slot] < h.getSlots());
        }

        @Override
        public int getSizeInventory() {
            return INV_ID.length;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return handler(slot).map(h -> ItemStack.mcc$wrap(h.getStacks().getStackInSlot(INV_INDEX[slot]))).orElse(null);
        }

        @Override
        public ItemStack decrStackSize(int slot, int amount) {
            ItemStack held = getStackInSlot(slot);
            if (held == null) return null;
            if (ItemStack.mcc$get$stackSize(held) > amount) return held.splitStack(amount);
            setInventorySlotContents(slot, null);
            return held;
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int slot) {
            ItemStack held = getStackInSlot(slot);
            if (held != null) setInventorySlotContents(slot, null);
            return held;
        }

        @Override
        public void setInventorySlotContents(int slot, ItemStack stack) {
            handler(slot).ifPresent(h -> {
                h.getStacks().setStackInSlot(INV_INDEX[slot], ItemStack.mcc$toModern(stack));
                TOLD.settle(wearer(), key(INV_ID[slot], INV_INDEX[slot]), h.getStacks().getStackInSlot(INV_INDEX[slot]));
            });
        }

        @Override
        public String getInventoryName() {
            return "Baubles";
        }

        @Override
        public boolean hasCustomInventoryName() {
            return false;
        }

        @Override
        public int getInventoryStackLimit() {
            return 1;
        }

        @Override
        public void markDirty() {
        }

        @Override
        public boolean isUseableByPlayer(EntityPlayer p) {
            return true;
        }

        @Override
        public void openInventory() {
        }

        @Override
        public void closeInventory() {
        }

        @Override
        public boolean isItemValidForSlot(int slot, ItemStack stack) {
            return slot >= 0 && slot < INV_ID.length && stack != null && stack.getItem() instanceof IBauble b && slotsOf(b, stack).contains(INV_ID[slot]);
        }
    }
}
