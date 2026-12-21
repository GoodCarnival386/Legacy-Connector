package legacyconnector.v1_12_2.net.minecraft.client.gui.toasts;

/**
 * A tutorial hint toast (move, look, punch a tree). Tutorial toasts are the modern game's own; this class is what one is in a mod's own
 * toast stack ({@link GuiToast#mcc$install}), so a mod can tell it apart by class (to hide tutorial hints), and it is drawn as the modern
 * toast.
 */
public class TutorialToast implements IToast {
    private final Object modern;

    private TutorialToast(Object modern) {
        this.modern = modern;
    }

    /** A modern tutorial toast as this class. */
    public static TutorialToast mcc$wrap(Object modern) {
        return new TutorialToast(modern);
    }

    public Object mcc$wrapped() {
        return modern;
    }

    @Override
    public Visibility draw(GuiToast toastGui, long delta) {
        return org.kylepitcock.legacyconnector.v1_12_2.client.LegacyToasts1122.drawModern(modern, delta);
    }
}
