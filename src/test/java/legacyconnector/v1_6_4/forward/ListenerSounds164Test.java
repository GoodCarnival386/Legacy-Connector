package legacyconnector.v1_6_4.forward;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.client.audio.ISound;
import legacyconnector.v1_7_10.net.minecraft.client.audio.PositionedSoundRecord;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.Test;

/** playSoundFX of 1.6.4 and older played at a quarter of the volume the mod passed, which counted up to 1. */
class ListenerSounds164Test {
    @Test
    void theModsVolumeIsHeard() {
        var name = new ResourceLocation("random.click");
        assertEquals(0.25F, PositionedSoundRecord.mcc$atListener(name, 1.0F, 1.0F).getVolume());
        assertEquals(0.05F, PositionedSoundRecord.mcc$atListener(name, 0.2F, 1.0F).getVolume(), 1.0E-6F);
        assertEquals(0.25F, PositionedSoundRecord.mcc$atListener(name, 8.0F, 1.0F).getVolume());
        assertEquals(ISound.AttenuationType.NONE, PositionedSoundRecord.mcc$atListener(name, 1.0F, 1.0F).getAttenuationType());
    }
}
