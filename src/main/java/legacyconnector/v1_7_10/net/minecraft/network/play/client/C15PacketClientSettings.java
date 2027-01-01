package legacyconnector.v1_7_10.net.minecraft.network.play.client;

import java.io.IOException;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.network.Packet;
import legacyconnector.v1_7_10.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_7_10.net.minecraft.world.EnumDifficulty;

/** The client's settings a server knows: language, view distance, chat, cape. */
public class C15PacketClientSettings extends Packet {
    private String field_149530_a;
    private int field_149528_b;
    private EntityPlayer.EnumChatVisibility field_149529_c;
    private boolean field_149526_d;
    private EnumDifficulty field_149527_e;
    private boolean field_149525_f;

    public C15PacketClientSettings() {
    }

    public C15PacketClientSettings(String language, int view, EntityPlayer.EnumChatVisibility chat, boolean colours, EnumDifficulty difficulty, boolean cape) {
        this.field_149530_a = language;
        this.field_149528_b = view;
        this.field_149529_c = chat;
        this.field_149526_d = colours;
        this.field_149527_e = difficulty;
        this.field_149525_f = cape;
    }

    @Override
    public void readPacketData(PacketBuffer data) throws IOException {
        field_149530_a = data.readStringFromBuffer(7);
        field_149528_b = data.readByte();
        field_149529_c = EntityPlayer.EnumChatVisibility.getEnumChatVisibility(data.readByte());
        field_149526_d = data.readBoolean();
        field_149527_e = EnumDifficulty.getDifficultyEnum(data.readByte());
        field_149525_f = data.readBoolean();
    }

    @Override
    public void writePacketData(PacketBuffer data) throws IOException {
        data.writeStringToBuffer(field_149530_a);
        data.writeByte(field_149528_b);
        data.writeByte(field_149529_c.getChatVisibility());
        data.writeBoolean(field_149526_d);
        data.writeByte(field_149527_e.getDifficultyId());
        data.writeBoolean(field_149525_f);
    }

    /** The language. */
    public String func_149524_c() {
        return field_149530_a;
    }

    /** The view distance. */
    public int func_149521_d() {
        return field_149528_b;
    }

    public EntityPlayer.EnumChatVisibility func_149523_e() {
        return field_149529_c;
    }

    /** Whether the chat has colours. */
    public boolean func_149520_f() {
        return field_149526_d;
    }

    public EnumDifficulty func_149518_g() {
        return field_149527_e;
    }

    /** Whether the cape is shown. */
    public boolean func_149519_h() {
        return field_149525_f;
    }

    /** Goes out as the game's own settings with this one's language, view distance and chat. */
    @Override
    public void mcc$sendToServer() {
        org.kylebeep.legacyconnector.v1_7_10.client.ClientNetwork1710.settings(field_149530_a, field_149528_b, field_149529_c.getChatVisibility(), field_149526_d);
    }
}
