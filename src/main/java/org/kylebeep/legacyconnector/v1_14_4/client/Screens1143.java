package org.kylebeep.legacyconnector.v1_14_4.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.player.Input;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Screens and input of 1.14 (forward stage Z0). */
public final class Screens1143 {
    private Screens1143() {}

    /** {@code new MouseSettingsScreen(parent)} took the options from the game. */
    public static Options options() {
        return Minecraft.getInstance().options;
    }

    /** The screen that is open while a mod makes the next one: 1.14's edit-server screen knew only whom to answer, not where it came from. */
    public static Screen openScreen() {
        return Minecraft.getInstance().screen;
    }

    /** {@code ControlsScreen.parentScreen}: a field of the common options screen since 1.15. */
    public static Screen lastScreen(Object screen) {
        return ObfuscationReflectionHelper.getPrivateValue(OptionsSubScreen.class, (OptionsSubScreen) screen, "lastScreen");
    }

    /** {@code ForgeHooksClient.onInputUpdate(player, input)}: a mod that moves the player itself posts the event as the game would. */
    public static void onInputUpdate(Player player, Input input) {
        NeoForge.EVENT_BUS.post(new MovementInputUpdateEvent(player, input));
    }
}
