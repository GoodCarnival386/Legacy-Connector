package org.kylepitcock.legacyconnector.compat.mods.customoregen;

/**
 * Mod-specific (CustomOreGen, 1.12.2, #295): its debug wireframes are built from the positions its generators wrote during the shifted
 * deep-layer pass (legacy y, the floor at 0), so its {@code RenderWorldLastEvent} drawing is moved down by the dimension floor to line up
 * with the veins. Every other mod draws that event from live world positions (entities, tile entities, particles, the camera): moving those
 * hid them under the world (Embers' glow particles, MistyWorld). Remove this class and its one caller in {@code ClientEvents1122.enterOwner}
 * to drop the exception.
 */
public final class GenerationSpaceDrawing {
    private GenerationSpaceDrawing() {}

    /** Whether the mod's world-last drawing uses coordinates of the shifted generation pass. */
    public static boolean drawsGenerationCoordinates(String modId) {
        return "customoregen".equalsIgnoreCase(modId);
    }
}
