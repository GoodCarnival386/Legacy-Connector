package org.kylebeep.legacyconnector.compat.hwyla;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.Event;

/** Fired with the finished tooltip lines: a listener adds and removes some. */
public class WailaTooltipEvent extends Event {
    private final List<Component> currentTip;
    private final ICommonAccessor accessor;

    public WailaTooltipEvent(List<Component> currentTip, ICommonAccessor accessor) {
        this.currentTip = currentTip;
        this.accessor = accessor;
    }

    public List<Component> getCurrentTip() {
        return currentTip;
    }

    public ICommonAccessor getAccessor() {
        return accessor;
    }
}
