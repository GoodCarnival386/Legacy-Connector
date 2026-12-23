package legacyconnector.v1_12_2.net.minecraft.client.gui;

/** A saved server in the server list: name, MOTD and player count (pinged when first drawn), double-click joins. */
public class ServerListEntryNormal implements GuiListExtended.IGuiListEntry {
    /** Asks the servers, five at a time, off the game's thread (finding an address can take seconds). */
    private static final java.util.concurrent.ThreadPoolExecutor EXECUTOR = new java.util.concurrent.ScheduledThreadPoolExecutor(5,
            new com.google.common.util.concurrent.ThreadFactoryBuilder().setNameFormat("Server Pinger #%d").setDaemon(true).build());
    private static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation SERVER_SELECTION_BUTTONS =
            new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("textures/gui/server_selection.png");
    private final GuiMultiplayer owner;
    private final legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData server;
    private long lastClickTime;

    protected ServerListEntryNormal(GuiMultiplayer owner, legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData serverIn) {
        this.owner = owner;
        this.server = serverIn;
    }

    public legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData getServerData() {
        return server;
    }

    @Override
    public void drawEntry(int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected, float partialTicks) {
        if (!server.pinged) {
            server.pinged = true;
            server.pingToServer = -2L;
            server.serverMOTD = "";
            server.populationInfo = "";
            EXECUTOR.submit(() -> {
                try {
                    owner.getOldServerPinger().ping(server);
                } catch (java.net.UnknownHostException e) {
                    server.pingToServer = -1L;
                    server.serverMOTD = legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.DARK_RED + legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format("multiplayer.status.cannot_resolve");
                } catch (Exception e) {
                    server.pingToServer = -1L;
                    server.serverMOTD = legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.DARK_RED + legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format("multiplayer.status.cannot_connect");
                }
            });
        }
        var font = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().fontRenderer;
        if (font == null) return;
        font.drawString(server.serverName, x + 32 + 3, y + 1, 0xFFFFFF);
        if (server.serverMOTD != null) font.drawString(server.serverMOTD, x + 32 + 3, y + 12, 0x808080);
        int counted = server.populationInfo == null ? 0 : font.getStringWidth(server.populationInfo);
        if (counted > 0) font.drawString(server.populationInfo, x + listWidth - counted - 17, y + 1, 0x808080);
        int over = mouseX - x, down = mouseY - y;
        if (counted > 0 && server.playerList != null && over >= listWidth - counted - 17 && over <= listWidth - 17 && down >= 0 && down <= 8) {
            owner.setHoveringText(server.playerList);
        }
        // the join and move arrows over the icon of the row under the mouse (or of every row on a touch screen)
        if (isSelected || net.minecraft.client.Minecraft.getInstance().options.touchscreen().get()) {
            legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(SERVER_SELECTION_BUTTONS);
            Gui.drawRect(x, y, x + 32, y + 32, 0xA0909090);
            legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            arrow(x, y, 0, over > 16 && over < 32);
            if (owner.canMoveUp(this, slotIndex)) arrow(x, y, 96, over < 16 && down < 16);
            if (owner.canMoveDown(this, slotIndex)) arrow(x, y, 64, over < 16 && down > 16);
        }
    }

    private static void arrow(int x, int y, float u, boolean hovered) {
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, hovered ? 32.0F : 0.0F, 32, 32, 256.0F, 256.0F);
    }

    @Override
    public void updatePosition(int slotIndex, int x, int y, float partialTicks) {
    }

    @Override
    public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY) {
        if (owner.mcc$hosted() && relativeX <= 32) {
            if (relativeX > 16 && relativeX < 32) {
                owner.selectServer(slotIndex);
                owner.connectToSelected();
                return true;
            }
            if (relativeX < 16 && relativeY < 16 && owner.canMoveUp(this, slotIndex)) {
                owner.moveServerUp(this, slotIndex, GuiScreen.isShiftKeyDown());
                return true;
            }
            if (relativeX < 16 && relativeY > 16 && owner.canMoveDown(this, slotIndex)) {
                owner.moveServerDown(this, slotIndex, GuiScreen.isShiftKeyDown());
                return true;
            }
        }
        owner.selectServer(slotIndex);
        long now = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getSystemTime();
        if (now - lastClickTime < 250L) {
            // a mod's entry in a list of its own: the owner has no rows to select from
            if (owner.mcc$hosted()) owner.connectToSelected();
            else owner.connectToServer(server);
        }
        lastClickTime = now;
        return false;
    }

    @Override
    public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY) {
    }
}
