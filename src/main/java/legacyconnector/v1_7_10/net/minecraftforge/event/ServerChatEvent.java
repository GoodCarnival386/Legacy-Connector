package legacyconnector.v1_7_10.net.minecraftforge.event;

import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Cancelable;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation;

/** A chat message a player sent to the server. */
@Cancelable
public class ServerChatEvent extends Event {
    public final String message;
    public final String username;
    public final EntityPlayerMP player;
    public ChatComponentTranslation component;
    /** 1.4.7 and 1.5: the line broadcast to everyone, "&lt;name&gt; message"; rewritten through {@link #mcc$line}. */
    public String line;

    /** The line as those versions rewrote it: from now on the line of the other versions' mods too; null drops it. */
    public void mcc$line(String text) {
        line = text;
        component = text == null ? null : new ChatComponentTranslation("%s", text);
    }

    public ServerChatEvent(EntityPlayerMP player, String message, ChatComponentTranslation component) {
        this.message = message;
        this.player = player;
        this.username = player == null ? "" : player.getCommandSenderName();
        this.component = component;
        this.line = "<" + this.username + "> " + message;
    }
}
