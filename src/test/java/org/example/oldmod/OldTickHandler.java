package org.example.oldmod;

import java.util.EnumSet;
import legacyconnector.v1_6_4.cpw.mods.fml.common.ITickHandler;
import legacyconnector.v1_6_4.cpw.mods.fml.common.TickType;

/** A mod's tick handler for tests that tell a mod's class from the layer's own by its name. */
public record OldTickHandler(Runnable onEnd) implements ITickHandler {
    @Override
    public void tickStart(EnumSet<TickType> type, Object... tickData) {}

    @Override
    public void tickEnd(EnumSet<TickType> type, Object... tickData) {
        onEnd.run();
    }

    @Override
    public EnumSet<TickType> ticks() {
        return EnumSet.of(TickType.SERVER);
    }

    @Override
    public String getLabel() {
        return "old mod";
    }
}
