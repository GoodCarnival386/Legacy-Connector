package legacyconnector.v1_7_10.net.minecraft.client.audio;

/** An entry of a sound event's pool: a weight and something to pick (a sound file, or another event). */
public interface ISoundEventAccessor {
    int func_148721_a();

    /** {@link #func_148721_a} under a readable name: mods implement and call the other one, 1.7.10's names have none for it. */
    default int getWeight() {
        return func_148721_a();
    }

    Object func_148720_g();
}
