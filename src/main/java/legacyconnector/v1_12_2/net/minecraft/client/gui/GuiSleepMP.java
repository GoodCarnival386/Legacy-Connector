package legacyconnector.v1_12_2.net.minecraft.client.gui;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.resources.I18n;
import legacyconnector.v1_12_2.net.minecraft.network.play.client.CPacketEntityAction;

/** 1.12.2's chat screen of a sleeping player, with its "Leave Bed" button. The game's own is announced to mods as one of these. */
public class GuiSleepMP extends GuiChat {
    @Override
    public void initGui() {
        super.initGui();
        buttonList.add(new GuiButton(1, width / 2 - 100, height - 40, I18n.format("multiplayer.stopSleeping")));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            wakeFromSleep();
        } else if (keyCode != 28 && keyCode != 156) {
            super.keyTyped(typedChar, keyCode);
        } else {
            String text = inputField.getText().trim();
            if (!text.isEmpty()) sendChatMessage(text);
            inputField.setText("");
            mc.ingameGUI.getChatGUI().resetScroll();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 1) wakeFromSleep();
        else super.actionPerformed(button);
    }

    private void wakeFromSleep() {
        var connection = net.minecraft.client.Minecraft.getInstance().getConnection();
        var packet = new CPacketEntityAction(Minecraft.mcc$get$player(Minecraft.getMinecraft()), CPacketEntityAction.Action.STOP_SLEEPING).mcc$modern();
        if (connection != null && packet != null) connection.send(packet);
        if (org.kylebeep.legacyconnector.v1_12_2.client.CoremodSitesR8A1122.SLEEP_CANCELLED.listed()) org.kylebeep.legacyconnector.v1_12_2.client.CoremodSitesR8A1122.sleepCancelled();
    }
}
