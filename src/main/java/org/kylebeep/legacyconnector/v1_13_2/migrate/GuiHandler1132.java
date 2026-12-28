package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Forge 25's {@code IGuiHandler}. Nothing in Forge 25 registered or asked one any more ({@code GUIFACTORY} opens a mod's screens); mods kept the class. */
public interface GuiHandler1132 {
    default Object getServerGuiElement(int id, Player player, Level level, int x, int y, int z) {
        return null;
    }

    default Object getClientGuiElement(int id, Player player, Level level, int x, int y, int z) {
        return null;
    }
}
