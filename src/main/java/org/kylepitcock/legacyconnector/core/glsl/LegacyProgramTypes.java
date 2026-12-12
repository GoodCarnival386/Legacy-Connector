package org.kylepitcock.legacyconnector.core.glsl;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.RenderType;
import org.kylepitcock.legacyconnector.compat.IrisState;

/**
 * Render types that draw legacy geometry with a mod's shader program: a wrapper around the type the emulation chose that, after the
 * wrapped type set its state up, replaces the shader by the program's real shader for the type's vertex format. Batching, sorting,
 * depth and blend state stay the wrapped type's. When the real shader cannot be made the wrapped type's own shader stays (unshaded).
 */
public final class LegacyProgramTypes {
    private record Key(RenderType base, int program, float alphaRef) {}

    private static final Map<Key, RenderType> TYPES = new ConcurrentHashMap<>();

    private LegacyProgramTypes() {}

    /**
     * The type to draw with when a mod program is bound now, else {@code base} itself.
     *
     * @param alphaRef the alpha test's reference (GL_GREATER), negative when the test is off
     */
    public static RenderType wrap(RenderType base, float alphaRef) {
        LegacyPrograms.Program p = LegacyPrograms.currentUsable();
        if (p == null) return base;
        LegacyPrograms.geometryWith(p);
        return TYPES.computeIfAbsent(new Key(base, p.id(), alphaRef), k -> {
            RenderType wrapper = new RenderType(base + "/legacy_program_" + k.program(), base.format(), base.mode(), base.bufferSize(),
                    base.affectsCrumbling(), base.sortOnUpload(), () -> {
                        base.setupRenderState();
                        LegacyPrograms.Program prog = LegacyPrograms.program(k.program());
                        if (prog != null && prog.usable()) {
                            var shader = LegacyPrograms.shaderFor(prog, base.format());
                            if (shader != null) {
                                shader.alphaRef(k.alphaRef());
                                RenderSystem.setShader(() -> shader);
                            }
                        }
                    }, base::clearRenderState) {};
            IrisState.copyBatchingClass(base, wrapper);
            return wrapper;
        });
    }
}
