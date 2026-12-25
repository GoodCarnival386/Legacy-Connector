package org.kylebeep.legacyconnector.v1_13_2.migrate;

/** 1.13's {@code GuiYesNoCallback}, which every screen implemented. */
public interface ConfirmCallback1132 {
    void confirmResult(boolean result, int id);
}
