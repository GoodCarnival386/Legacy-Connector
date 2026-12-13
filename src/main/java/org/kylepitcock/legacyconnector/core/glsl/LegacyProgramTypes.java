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
    private record Key(RenderType base, int program) {}

    private record FormatKey(RenderType base, int program, com.mojang.blaze3d.vertex.VertexFormat format,
            com.mojang.blaze3d.vertex.VertexFormat.Mode mode) {}

    private static final Map<FormatKey, RenderType> FORMAT_TYPES = new ConcurrentHashMap<>();
    private static final Map<Key, RenderType> TYPES = new ConcurrentHashMap<>();

    private LegacyProgramTypes() {}

    /** The type to draw with when a mod program is bound now, else {@code base} itself. */
    public static RenderType wrap(RenderType base) {
        LegacyPrograms.Program p = LegacyPrograms.currentUsable();
        if (p == null) return base;
        LegacyPrograms.geometryWith(p);
        return TYPES.computeIfAbsent(new Key(base, p.id()), k -> {
            RenderType wrapper = new RenderType(base + "/legacy_program_" + k.program(), base.format(), base.mode(), base.bufferSize(),
                    base.affectsCrumbling(), base.sortOnUpload(), () -> {
                        base.setupRenderState();
                        LegacyPrograms.Program prog = LegacyPrograms.program(k.program());
                        if (prog != null && prog.usable()) {
                            var shader = LegacyPrograms.shaderFor(prog, base.format());
                            if (shader != null) RenderSystem.setShader(() -> shader);
                        }
                    }, base::clearRenderState) {};
            IrisState.copyBatchingClass(base, wrapper);
            return wrapper;
        });
    }

    /**
     * Like {@link #wrap} for geometry of a vertex format of its own (a mesh carrying a program's user attributes): the type's state, with
     * the program's shader for {@code format}, drawn as {@code mode}.
     */
    public static RenderType wrapWithFormat(RenderType base, LegacyPrograms.Program p, com.mojang.blaze3d.vertex.VertexFormat format,
            com.mojang.blaze3d.vertex.VertexFormat.Mode mode) {
        return FORMAT_TYPES.computeIfAbsent(new FormatKey(base, p.id(), format, mode), k -> {
            RenderType wrapper = new RenderType(base + "/legacy_program_" + k.program() + "_attrs", format, mode, 1536, false, false, () -> {
                base.setupRenderState();
                LegacyPrograms.Program prog = LegacyPrograms.program(k.program());
                if (prog != null && prog.usable()) {
                    var shader = LegacyPrograms.shaderFor(prog, format);
                    if (shader != null) RenderSystem.setShader(() -> shader);
                }
            }, base::clearRenderState) {};
            return wrapper;
        });
    }

    /** Forgets the types of a program that was relinked or deleted (its shaders are closed). */
    static void forget(int program) {
        FORMAT_TYPES.keySet().removeIf(k -> k.program() == program);
    }
}
