package legacyconnector.v1_12_2.org.lwjgl.openal;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.EXTEfx;

/** LWJGL 2's {@code EFXUtil} (not in LWJGL 3): asks the sound driver which effects and filters it has, by setting one and looking for the error. */
public final class EFXUtil {
    private EFXUtil() {}

    public static boolean isEfxSupported() {
        if (!AL.isCreated()) throw new OpenALException("OpenAL has not been created.");
        long context = org.lwjgl.openal.ALC10.alcGetCurrentContext();
        return context != 0L && org.lwjgl.openal.ALC10.alcIsExtensionPresent(org.lwjgl.openal.ALC10.alcGetContextsDevice(context), "ALC_EXT_EFX");
    }

    public static boolean isEffectSupported(int effectType) {
        if (effectType != EXTEfx.AL_EFFECT_NULL && (effectType < EXTEfx.AL_EFFECT_REVERB || effectType > EXTEfx.AL_EFFECT_EQUALIZER)
                && effectType != EXTEfx.AL_EFFECT_EAXREVERB) throw new IllegalArgumentException("Unknown or invalid effect type: " + effectType);
        if (!isEfxSupported()) return false;
        AL10.alGetError();
        int effect = EXTEfx.alGenEffects();
        if (AL10.alGetError() != AL10.AL_NO_ERROR) return false;
        EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, effectType);
        boolean known = AL10.alGetError() == AL10.AL_NO_ERROR;
        EXTEfx.alDeleteEffects(effect);
        AL10.alGetError();
        return known;
    }

    public static boolean isFilterSupported(int filterType) {
        if (filterType < EXTEfx.AL_FILTER_NULL || filterType > EXTEfx.AL_FILTER_BANDPASS) throw new IllegalArgumentException("Unknown or invalid filter type: " + filterType);
        if (!isEfxSupported()) return false;
        AL10.alGetError();
        int filter = EXTEfx.alGenFilters();
        if (AL10.alGetError() != AL10.AL_NO_ERROR) return false;
        EXTEfx.alFilteri(filter, EXTEfx.AL_FILTER_TYPE, filterType);
        boolean known = AL10.alGetError() == AL10.AL_NO_ERROR;
        EXTEfx.alDeleteFilters(filter);
        AL10.alGetError();
        return known;
    }
}
