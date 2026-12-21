package legacyconnector.v1_12_2.net.minecraft.client;

/**
 * 1.12.2's mouse helper: the cursor grab and the mouse movement since the last read ({@link #deltaX}, {@link #deltaY}). The modern mouse
 * handler turns the view itself; a mod's tutorial step is handed the movement it reported ({@code Tutorial.handleMouse}).
 */
public class MouseHelper {
    public int deltaX;
    public int deltaY;

    /** Grabs the cursor (mouse look). */
    public void grabMouseCursor() {
        org.kylepitcock.legacyconnector.v1_12_2.client.Tutorials1122.grabMouse(true);
    }

    /** Releases the cursor. */
    public void ungrabMouseCursor() {
        org.kylepitcock.legacyconnector.v1_12_2.client.Tutorials1122.grabMouse(false);
    }

    /** 1.12.2 read the movement since the last call here; the modern mouse handler consumes it, so the last reported movement stays. */
    public void mouseXYChange() {
    }
}
