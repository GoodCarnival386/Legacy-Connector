package legacyconnector.v1_7_10.net.minecraft.client.multiplayer;

/** 1.7.10's entry of the multiplayer server list. */
public class ServerData {
    public String serverName;
    public String serverIP;
    public String populationInfo;
    public String serverMOTD;
    public long pingToServer;
    public int version = 5;
    public String gameVersion = "1.7.10";
    public boolean field_78841_f;
    /** The names of players the status reply listed: the server list shows them over the player count. */
    public String playerList;
    /** The server's icon as a base64 PNG (SRG {@code field_147411_m}), or null. */
    private String serverIcon;
    private ServerResourceMode resourceMode = ServerResourceMode.PROMPT;
    private boolean isLanServer;

    public ServerData(String name, String ip) {
        this.serverName = name;
        this.serverIP = ip;
    }

    /** The form with the LAN flag (an entry for a world shared on the local network). */
    public ServerData(String name, String ip, boolean lan) {
        this(name, ip);
        this.isLanServer = lan;
    }

    /** The server's icon as a base64 PNG (what its status reply carried), or null. */
    public String getBase64EncodedIconData() {
        return serverIcon;
    }

    public void setBase64EncodedIconData(String icon) {
        this.serverIcon = icon;
    }

    public boolean isLanServer() {
        return isLanServer;
    }

    /** The SRG name of {@link #copyFrom} (1.7.10's mappings name it {@code copyFrom}); shim code still calls this one. */
    public void func_152583_a(ServerData other) {
        copyFrom(other);
    }

    public void copyFrom(ServerData other) {
        this.serverIP = other.serverIP;
        this.serverName = other.serverName;
        this.resourceMode = other.resourceMode;
        this.serverIcon = other.serverIcon;
    }

    /** What the player chose about the server's own resource pack. */
    public ServerResourceMode getResourceMode() {
        return resourceMode;
    }

    public void setResourceMode(ServerResourceMode mode) {
        this.resourceMode = mode;
    }

    /** The entry as the server list file keeps it; the resource pack choice is left out while the player is to be asked. */
    public legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound getNBTCompound() {
        var out = new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound();
        out.setString("name", serverName);
        out.setString("ip", serverIP);
        if (serverIcon != null) out.setString("icon", serverIcon);
        if (resourceMode == ServerResourceMode.ENABLED) out.setBoolean("acceptTextures", true);
        else if (resourceMode == ServerResourceMode.DISABLED) out.setBoolean("acceptTextures", false);
        return out;
    }

    public static ServerData getServerDataFromNBTCompound(legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound tag) {
        ServerData out = new ServerData(tag.getString("name"), tag.getString("ip"));
        if (tag.hasKey("icon", 8)) out.setBase64EncodedIconData(tag.getString("icon"));
        if (!tag.hasKey("acceptTextures", 1)) out.setResourceMode(ServerResourceMode.PROMPT);
        else out.setResourceMode(tag.getBoolean("acceptTextures") ? ServerResourceMode.ENABLED : ServerResourceMode.DISABLED);
        return out;
    }

    /** Whether the server's own resource pack is taken: always, never, or the player is asked. */
    public enum ServerResourceMode {
        ENABLED("enabled"), DISABLED("disabled"), PROMPT("prompt");

        private final legacyconnector.v1_7_10.net.minecraft.util.IChatComponent mcc$name;

        ServerResourceMode(String name) {
            mcc$name = new legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation("addServer.resourcePack." + name);
        }

        /** The choice's name for the button. */
        public legacyconnector.v1_7_10.net.minecraft.util.IChatComponent getMotd() {
            return mcc$name;
        }
    }
}
