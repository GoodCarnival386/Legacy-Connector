package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Minecraft;

/** The client half of {@link Advancements1165}: the node of the client's advancement tree that holds an advancement. */
public final class AdvancementsClient1165 {
    private AdvancementsClient1165() {}

    static AdvancementNode node(AdvancementHolder holder) {
        var connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : Advancements1165.of(connection.getAdvancements().getTree(), holder);
    }
}
