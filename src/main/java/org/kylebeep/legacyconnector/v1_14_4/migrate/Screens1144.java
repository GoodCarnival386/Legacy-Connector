package org.kylebeep.legacyconnector.v1_14_4.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.options.MouseSettingsScreen;

/** Constructors of the game's screens as 1.14 had them (stage Z0's call table names them). */
public final class Screens1144 {
    private Screens1144() {}

    public static MouseSettingsScreen mouseSettings(Screen parent) {
        return new MouseSettingsScreen(parent, Minecraft.getInstance().options);
    }

    /** 1.14 gave the list's width, the screen's height and the list's top and bottom. */
    public static ServerSelectionList serverList(JoinMultiplayerScreen screen, Minecraft mc, int width, int height, int top, int bottom, int itemHeight) {
        return new ServerSelectionList(screen, mc, width, bottom - top, top, itemHeight);
    }
}
