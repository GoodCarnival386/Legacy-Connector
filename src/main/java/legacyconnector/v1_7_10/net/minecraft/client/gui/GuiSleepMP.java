package legacyconnector.v1_7_10.net.minecraft.client.gui;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.resources.I18n;
import legacyconnector.v1_7_10.net.minecraft.network.play.client.C0BPacketEntityAction;

/**
 * 1.7.10's chat screen of a sleeping player (a "Leave Bed" button over the chat line). Displaying this class itself opens the modern in-bed chat screen (see
 * ClientGui); it only means something while the player sleeps. A mod's subclass runs this one.
 */
public class GuiSleepMP extends GuiChat {
    public GuiSleepMP() {
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.add(new GuiButton(1, width / 2 - 100, height - 40, I18n.format("multiplayer.stopSleeping")));
    }

    @Override
    protected void keyTyped(char c, int keyCode) {
        if (keyCode == 1) {
            wakeFromSleep();
        } else if (keyCode != 28 && keyCode != 156) {
            super.keyTyped(c, keyCode);
        } else {
            String text = inputField.getText().trim();
            if (!text.isEmpty()) submitChatMessage(text);
            inputField.setText("");
            mc.ingameGUI.getChatGUI().resetScroll();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1) wakeFromSleep();
        else super.actionPerformed(button);
    }

    private void wakeFromSleep() {
        var player = Minecraft.mcc$get$thePlayer(mc);
        if (player != null && player.sendQueue != null) player.sendQueue.addToSendQueue(new C0BPacketEntityAction(player, 3));
        var site = org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites.Client.SLEEP_CANCELLED;
        if (site.listed() && site.active()) site.fire();
    }
}
