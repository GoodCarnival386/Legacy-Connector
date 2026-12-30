package org.kylebeep.legacyconnector.core.glsl;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Uniforms of 1.20.1's core shaders that 1.21.1's no longer declare, for a mod that puts lines of its own into the game's shader sources: a line that
 * names one does not compile in 1.21.1's text of the same shader.
 *
 * <p>{@code IViewRotMat}: 1.20.1 handed entity positions over turned by the camera, and the shaders turned them back with this matrix. 1.21.1 hands them
 * over unturned (its {@code fog_distance(Position, FogShape)} stands where {@code IViewRotMat * Position} was), so the matrix that gives the same
 * position is the identity.
 */
public final class RemovedUniforms {
    private static final Pattern USED = Pattern.compile("\\bIViewRotMat\\b");
    private static final Pattern DECLARED = Pattern.compile("\\bmat3\\s+IViewRotMat\\b");
    private static final Pattern LEADING = Pattern.compile("(?m)^[ \\t]*#[ \\t]*(?:version|extension)\\b[^\\n]*(?:\\n|\\z)");
    static final String VIEW_ROTATION = "const mat3 IViewRotMat = mat3(1.0);\n";

    private RemovedUniforms() {}

    /** The parts of a shader source, as the game hands them to the driver, with the removed uniforms they use but do not declare. */
    public static List<String> declare(List<String> parts) {
        boolean used = false;
        for (String part : parts) if (part.contains("IViewRotMat")) used = true;
        if (!used) return parts;
        String all = withoutComments(String.join("", parts));
        if (!USED.matcher(all).find() || DECLARED.matcher(all).find()) return parts;
        List<String> out = new ArrayList<>(parts);
        // behind the #version line, which must stay the first, and the #extension lines after it
        String first = out.get(0);
        int at = 0;
        Matcher m = LEADING.matcher(first);
        while (m.find()) at = m.end();
        String head = first.substring(0, at);
        out.set(0, head + (head.isEmpty() || head.endsWith("\n") ? "" : "\n") + VIEW_ROTATION + first.substring(at));
        return out;
    }

    private static String withoutComments(String s) {
        return s.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
    }
}
