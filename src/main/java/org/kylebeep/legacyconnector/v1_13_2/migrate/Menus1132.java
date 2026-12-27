package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * Containers of 1.13.2 mods. 1.13 had no menu types: {@code NetworkHooks.openGui(player, IInteractionObject, data)} made the container on the server and
 * sent the object's GUI id, and the client asked the mod's {@code GUIFACTORY} extension point for a screen, which made its own container. Here such a
 * container opens through one menu type of the layer, whose packet carries the id and the mod's data ({@code ClientMenus1132} is the client half).
 * <p>
 * A 1.13 container's {@code super()} knows neither a type nor its window id: the opening code records both for this thread and the constructor row
 * (forward/1.13.2/mc-calls.tsv) reads them. A container made outside an opening (a crafting helper) has no type and id 0, like the game's own inventory menu.
 */
public final class Menus1132 {
    private record Opening(int id) {}

    private static final ThreadLocal<Opening> OPENING = new ThreadLocal<>();
    private static final Map<String, Supplier<?>> GUI_FACTORIES = new ConcurrentHashMap<>();
    private static volatile MenuType<AbstractContainerMenu> type;

    private Menus1132() {}

    public static void setMenuType(MenuType<AbstractContainerMenu> menuType) {
        type = menuType;
    }

    public static MenuType<AbstractContainerMenu> layerType() {
        return type;
    }

    /** The menu type for a 1.13 container being constructed now. */
    public static MenuType<?> type() {
        return OPENING.get() == null ? null : type;
    }

    /** The window id for a 1.13 container being constructed now. */
    public static int id() {
        Opening opening = OPENING.get();
        return opening == null ? 0 : opening.id();
    }

    static <T> T opening(int id, Supplier<T> make) {
        Opening outer = OPENING.get();
        OPENING.set(new Opening(id));
        try {
            return make.get();
        } finally {
            if (outer == null) OPENING.remove();
            else OPENING.set(outer);
        }
    }

    public static void openGui(ServerPlayer player, InteractionObject1132 object) {
        openGui(player, object, (Consumer<FriendlyByteBuf>) null);
    }

    public static void openGui(ServerPlayer player, InteractionObject1132 object, BlockPos pos) {
        openGui(player, object, (FriendlyByteBuf buf) -> buf.writeBlockPos(pos));
    }

    public static void openGui(ServerPlayer player, InteractionObject1132 object, Consumer<FriendlyByteBuf> data) {
        String guiId = object.func_174875_k();
        player.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                Component name = object.getDisplayName();
                return name == null ? Component.empty() : name;
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player opener) {
                AbstractContainerMenu menu = opening(id, () -> object.func_174876_a(inventory, opener));
                // a container that extends one of the game's (a portable anvil): the client shows the mod's screen for it, not the game's
                if (menu != null && type != null) menu.menuType = type;
                return menu;
            }
        }, buf -> {
            buf.writeUtf(guiId);
            if (data != null) data.accept(buf);
        });
    }

    /** The layer menu type's client factory. */
    public static AbstractContainerMenu clientMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        return ClientMenus1132.menu(id, inventory, buf);
    }

    /** {@code registerExtensionPoint(ExtensionPoint.GUIFACTORY, supplier)}. */
    public static void registerGuiFactory(String modId, Supplier<?> factory) {
        GUI_FACTORIES.put(modId, factory);
    }

    @SuppressWarnings("unchecked")
    static Function<OpenContainer1132, Object> guiFactory(String modId) {
        Supplier<?> supplier = GUI_FACTORIES.get(modId);
        return supplier == null ? null : (Function<OpenContainer1132, Object>) supplier.get();
    }

    // ------------------------------------------------------------------ IInventory's synchronized fields (gone in 1.14)

    /** A 1.13 inventory class with {@code getField(id)}. */
    public interface FieldGetter {
        int func_174887_a_(int id);
    }

    /** A 1.13 inventory class with {@code setField(id, value)}. */
    public interface FieldSetter {
        void func_174885_b(int id, int value);
    }

    /** A 1.13 inventory class with {@code getFieldCount()}. */
    public interface FieldCounter {
        int func_174890_g();
    }

    public static int getField(Container inventory, int id) {
        return inventory instanceof FieldGetter fields ? fields.func_174887_a_(id) : 0;
    }

    public static void setField(Container inventory, int id, int value) {
        if (inventory instanceof FieldSetter fields) fields.func_174885_b(id, value);
    }

    public static int getFieldCount(Container inventory) {
        return inventory instanceof FieldCounter fields ? fields.func_174890_g() : 0;
    }

    public static int cost(net.minecraft.world.inventory.AnvilMenu menu) {
        return menu.getCost();
    }

    // ------------------------------------------------------------------ the game's own containers, made or extended by a mod

    /** The place a 1.13 container of the game stood at. */
    public static net.minecraft.world.inventory.ContainerLevelAccess access(net.minecraft.world.level.Level level, BlockPos pos) {
        return net.minecraft.world.inventory.ContainerLevelAccess.create(level, pos);
    }

    /** The player's inventory where 1.13's chest took any. */
    public static Inventory playerInventory(Container inventory) {
        return (Inventory) inventory;
    }

    public static MenuType<?> chestType(Container chest) {
        MenuType<?>[] types = {MenuType.GENERIC_9x1, MenuType.GENERIC_9x2, MenuType.GENERIC_9x3, MenuType.GENERIC_9x4, MenuType.GENERIC_9x5, MenuType.GENERIC_9x6};
        return types[Math.max(0, Math.min(types.length, chestRows(chest)) - 1)];
    }

    public static int chestRows(Container chest) {
        return chest.getContainerSize() / 9;
    }

    /** A furnace's four numbers, which its container read from the inventory's fields: the same four in the same order as 1.14's container data. */
    public static net.minecraft.world.inventory.ContainerData fields(Container inventory) {
        return new net.minecraft.world.inventory.ContainerData() {
            @Override
            public int get(int index) {
                return getField(inventory, index);
            }

            @Override
            public void set(int index, int value) {
                setField(inventory, index, value);
            }

            @Override
            public int getCount() {
                return 4;
            }
        };
    }

    /** {@code player.displayGui(object)}: the client knew the game's own names only ({@code "minecraft:anvil"}), a mod's GUI went through Forge. */
    public static void displayGui(Player player, InteractionObject1132 object) {
        if (!(player instanceof ServerPlayer server)) return;
        if (!object.func_174875_k().startsWith("minecraft:")) {
            openGui(server, object);
            return;
        }
        Component name = object.getDisplayName();
        server.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, opener) -> opening(id, () -> object.func_174876_a(inventory, opener)),
                name == null ? Component.empty() : name));
    }

    /** {@code ContainerRepair.maximumCost}, a public number in 1.13.2; the game keeps it in a slot the client is told of. */
    public static void setCost(net.minecraft.world.inventory.AnvilMenu menu, int cost) {
        menu.setMaximumCost(cost);
    }
}
