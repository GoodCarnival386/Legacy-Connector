package org.kylebeep.legacyconnector.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import com.mojang.blaze3d.shaders.Program;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.FileUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.kylebeep.legacyconnector.core.glsl.ExpFogSource;
import org.lwjgl.opengl.GL20C;

/** A stage of one of the game's own core shaders compiled from its file as it is, past everything mods change on the way ({@code Program}). */
public final class GameShaderSource {
    private GameShaderSource() {}

    /** The stage, also known to the game under its name; an exception when the file itself does not compile. */
    public static Program compile(ResourceProvider provider, Program.Type type, String name) throws IOException {
        ResourceLocation id = ResourceLocation.parse(name);
        String path = "shaders/core/" + id.getPath() + type.getExtension();
        String source;
        try (InputStream in = provider.getResourceOrThrow(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path)).open()) {
            source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        int shader = GlStateManager.glCreateShader(type == Program.Type.VERTEX ? GL20C.GL_VERTEX_SHADER : GL20C.GL_FRAGMENT_SHADER);
        GlStateManager.glShaderSource(shader, text(provider, path, source));
        GlStateManager.glCompileShader(shader);
        if (GlStateManager.glGetShaderi(shader, GL20C.GL_COMPILE_STATUS) == 0) {
            String why = GlStateManager.glGetShaderInfoLog(shader, 32768);
            GlStateManager.glDeleteShader(shader);
            throw new IOException("Couldn't compile " + type.getName() + " program " + name + ": " + why);
        }
        Program program = new Own(type, shader, name);
        type.getPrograms().put(name, program);
        return program;
    }

    /** What the driver gets: the includes resolved, and an old mod's exponential fog as in every shader of the game ({@code ProgramExpFogMixin}). */
    static List<String> text(ResourceProvider provider, String path, String source) {
        return List.of(ExpFogSource.transform(String.join("", new Includes(provider, FileUtil.getFullResourcePath(path)).process(source)), ExpFogSource.GAME));
    }

    /** A stage compiled here. The game keeps it under its name and hands it to every shader of the same file. */
    public static final class Own extends Program {
        Own(Type type, int id, String name) {
            super(type, id, name);
        }
    }

    /** The game's include files ({@code #moj_import}), each once, as {@code ShaderInstance} finds them. */
    static final class Includes extends GlslPreprocessor {
        private final ResourceProvider provider;
        private final String folder;
        private final Set<String> done = new HashSet<>();

        Includes(ResourceProvider provider, String folder) {
            this.provider = provider;
            this.folder = folder;
        }

        @Override
        public String applyImport(boolean relative, String path) {
            ResourceLocation file = net.neoforged.neoforge.client.ClientHooks.getShaderImportLocation(folder, relative, path);
            if (!done.add(file.toString())) return null;
            try (Reader reader = provider.openAsReader(file)) {
                java.io.StringWriter text = new java.io.StringWriter();
                reader.transferTo(text);
                return text.toString();
            } catch (IOException e) {
                return "#error " + e.getMessage();
            }
        }
    }
}
