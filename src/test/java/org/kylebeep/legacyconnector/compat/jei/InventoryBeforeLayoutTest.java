package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Proxy;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.gui.handlers.IScreenHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** JEI asks for the inventory's place when it is about to open: before it has a size there is none ("Received invalid gui properties"). */
class InventoryBeforeLayoutTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    @SuppressWarnings("unchecked")
    void noPropertiesBeforeTheScreenHasASize() throws Exception {
        IScreenHandler<InventoryScreen>[] handler = new IScreenHandler[1];
        new LegacyInventoryJeiPlugin().registerGuiHandlers((IGuiHandlerRegistration) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {IGuiHandlerRegistration.class}, (p, m, args) -> {
                    if (m.getName().equals("addGuiScreenHandler")) handler[0] = (IScreenHandler<InventoryScreen>) args[1];
                    return null;
                }));
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        InventoryScreen screen = (InventoryScreen) ((sun.misc.Unsafe) f.get(null)).allocateInstance(InventoryScreen.class);
        assertNull(handler[0].apply(screen));
        screen.width = 640;
        screen.height = 360;
        IGuiProperties p = handler[0].apply(screen);
        assertNotNull(p);
        assertEquals(640, p.screenWidth());
        assertEquals(360, p.screenHeight());
    }
}
