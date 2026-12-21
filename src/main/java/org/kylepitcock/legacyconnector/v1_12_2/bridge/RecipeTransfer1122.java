package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.kylepitcock.legacyconnector.core.network.LegacyNetwork;
import org.kylepitcock.legacyconnector.core.network.LegacyPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * JEI 4's (1.12.2) recipe transfer packet. A plugin's own transfer handler matches the recipe against the open container on the client and
 * sends JEI's packet: which container slot fills which grid slot, the grid and inventory slots, all or one set, whole sets only. JEI 4's
 * server moved the items; the modern JEI has no server side for a legacy packet, so the layer carries it and moves them the same way: it
 * takes one item per filled grid slot from the given slots (as many sets as fit with all or one), clears the grid into the inventory, fills
 * the grid, and puts back or drops what no slot takes. The server checks the request against the player's open container: every slot must
 * exist in it, sources come from the given slots only, the player must be allowed to take them, and the container must still be usable.
 */
public final class RecipeTransfer1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/JEI1122");
    static final String FAMILY = "1.12.2-jei-transfer";
    /** No container has more slots than this; a larger request is not a real one. */
    private static final int MAX_SLOTS = 1024;

    private RecipeTransfer1122() {}

    public static void install() {
        LegacyNetwork.registerReceiver(FAMILY, RecipeTransfer1122::receive);
    }

    /** Client: sends a legacy plugin's transfer request to the server. */
    public static void send(Map<Integer, Integer> recipeMap, List<Integer> craftingSlots, List<Integer> inventorySlots, boolean maxTransfer,
            boolean requireCompleteSets) {
        if (recipeMap == null || craftingSlots == null || inventorySlots == null) return;
        try {
            var payload = new LegacyPayload(FAMILY, "", 0, encode(recipeMap, craftingSlots, inventorySlots, maxTransfer, requireCompleteSets));
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
        } catch (IOException | RuntimeException e) {
            LOG.debug("Could not send a 1.12.2 JEI recipe transfer: {}", e.toString());
        }
    }

    static byte[] encode(Map<Integer, Integer> recipeMap, List<Integer> craftingSlots, List<Integer> inventorySlots, boolean maxTransfer,
            boolean requireCompleteSets) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(recipeMap.size());
        for (var e : recipeMap.entrySet()) {
            out.writeInt(e.getKey());
            out.writeInt(e.getValue());
        }
        writeList(out, craftingSlots);
        writeList(out, inventorySlots);
        out.writeBoolean(maxTransfer);
        out.writeBoolean(requireCompleteSets);
        return bytes.toByteArray();
    }

    private static void writeList(DataOutputStream out, List<Integer> list) throws IOException {
        out.writeInt(list.size());
        for (Integer i : list) out.writeInt(i == null ? -1 : i);
    }

    /** A decoded request. */
    record Request(Map<Integer, Integer> recipeMap, List<Integer> craftingSlots, List<Integer> inventorySlots, boolean maxTransfer,
            boolean requireCompleteSets) {
    }

    static Request decode(byte[] data) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        int n = in.readInt();
        if (n < 0 || n > MAX_SLOTS) throw new IOException("bad slot count " + n);
        Map<Integer, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) map.put(in.readInt(), in.readInt());
        List<Integer> crafting = readList(in);
        List<Integer> inventory = readList(in);
        return new Request(map, crafting, inventory, in.readBoolean(), in.readBoolean());
    }

    private static List<Integer> readList(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > MAX_SLOTS) throw new IOException("bad slot count " + n);
        List<Integer> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(in.readInt());
        return out;
    }

    private static void receive(LegacyPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        Request request;
        try {
            request = decode(payload.data());
        } catch (IOException e) {
            LOG.debug("Dropping a malformed 1.12.2 JEI recipe transfer from {}: {}", player.getGameProfile().getName(), e.toString());
            return;
        }
        context.enqueueWork(() -> {
            var menu = player.containerMenu;
            if (menu == null || !menu.stillValid(player)) return;
            if (transfer(player, menu, request) > 0) menu.broadcastChanges();
        });
    }

    /** Moves the items of a request in {@code menu}; the number of sets put into the grid (0: nothing changed). */
    static int transfer(Player player, AbstractContainerMenu menu, Request r) {
        int size = menu.slots.size();
        for (int i : r.craftingSlots()) if (i < 0 || i >= size) return 0;
        for (int i : r.inventorySlots()) if (i < 0 || i >= size) return 0;
        List<Integer> sources = new ArrayList<>(r.craftingSlots());
        for (int i : r.inventorySlots()) if (!sources.contains(i)) sources.add(i);
        // the item each grid slot needs: one of what the named source slot holds
        Map<Integer, ItemStack> required = new java.util.TreeMap<>();
        for (var e : r.recipeMap().entrySet()) {
            int grid = e.getKey(), source = e.getValue();
            if (!r.craftingSlots().contains(grid) || !sources.contains(source)) return 0;
            ItemStack stack = menu.getSlot(source).getItem();
            if (stack.isEmpty()) return 0;
            required.put(grid, stack.copyWithCount(1));
        }
        if (required.isEmpty()) return 0;

        // what the source slots hold, taken from as sets are counted
        Map<Integer, ItemStack> pool = new HashMap<>();
        for (int i : sources) pool.put(i, menu.getSlot(i).getItem().copy());
        int limit = 1;
        if (r.maxTransfer()) {
            limit = Integer.MAX_VALUE;
            for (var e : required.entrySet()) limit = Math.min(limit, Math.min(e.getValue().getMaxStackSize(), menu.getSlot(e.getKey()).getMaxStackSize(e.getValue())));
        }
        int sets = 0;
        while (sets < limit) {
            Map<Integer, ItemStack> before = copy(pool);
            boolean complete = true;
            for (ItemStack t : required.values()) {
                if (!take(player, menu, pool, sources, t)) {
                    complete = false;
                    break;
                }
            }
            if (!complete) {
                pool.clear();
                pool.putAll(before);
                break;
            }
            sets++;
        }
        Map<Integer, Integer> placed = new HashMap<>();
        if (sets > 0) {
            for (int grid : required.keySet()) placed.put(grid, sets);
        } else {
            if (r.requireCompleteSets()) return 0;
            // a partial set: every grid slot whose item is there gets one
            for (var e : required.entrySet()) if (take(player, menu, pool, sources, e.getValue())) placed.put(e.getKey(), 1);
            if (placed.isEmpty()) return 0;
        }

        // the grid's remaining items go back to the inventory; the grid gets the sets; the source slots keep what was not taken
        List<ItemStack> leftovers = new ArrayList<>();
        for (int grid : r.craftingSlots()) {
            ItemStack rest = pool.getOrDefault(grid, ItemStack.EMPTY);
            if (!rest.isEmpty()) leftovers.add(rest);
            menu.getSlot(grid).set(ItemStack.EMPTY);
        }
        for (int i : r.inventorySlots()) if (!r.craftingSlots().contains(i)) menu.getSlot(i).set(pool.get(i));
        for (var e : placed.entrySet()) menu.getSlot(e.getKey()).set(required.get(e.getKey()).copyWithCount(e.getValue()));
        for (ItemStack rest : leftovers) {
            putBack(menu, r.inventorySlots(), rest);
            if (!rest.isEmpty()) player.getInventory().placeItemBackInInventory(rest);
        }
        return Math.max(sets, 1);
    }

    private static boolean take(Player player, AbstractContainerMenu menu, Map<Integer, ItemStack> pool, List<Integer> sources, ItemStack wanted) {
        for (int i : sources) {
            ItemStack have = pool.get(i);
            if (have == null || have.isEmpty() || !ItemStack.isSameItemSameComponents(have, wanted)) continue;
            if (!menu.getSlot(i).mayPickup(player)) continue;
            have.shrink(1);
            return true;
        }
        return false;
    }

    /** Merges into the inventory slots: stacks of the same item first, then empty slots; {@code stack} keeps what did not fit. */
    private static void putBack(AbstractContainerMenu menu, List<Integer> inventory, ItemStack stack) {
        for (int i : inventory) {
            if (stack.isEmpty()) return;
            var slot = menu.getSlot(i);
            ItemStack in = slot.getItem();
            if (in.isEmpty() || !ItemStack.isSameItemSameComponents(in, stack) || !slot.mayPlace(stack)) continue;
            int room = Math.min(slot.getMaxStackSize(in), in.getMaxStackSize()) - in.getCount();
            if (room <= 0) continue;
            int move = Math.min(room, stack.getCount());
            slot.set(in.copyWithCount(in.getCount() + move));
            stack.shrink(move);
        }
        for (int i : inventory) {
            if (stack.isEmpty()) return;
            var slot = menu.getSlot(i);
            if (!slot.getItem().isEmpty() || !slot.mayPlace(stack)) continue;
            int move = Math.min(slot.getMaxStackSize(stack), stack.getCount());
            slot.set(stack.copyWithCount(move));
            stack.shrink(move);
        }
    }

    private static Map<Integer, ItemStack> copy(Map<Integer, ItemStack> pool) {
        Map<Integer, ItemStack> out = new HashMap<>();
        for (var e : pool.entrySet()) out.put(e.getKey(), e.getValue().copy());
        return out;
    }
}
