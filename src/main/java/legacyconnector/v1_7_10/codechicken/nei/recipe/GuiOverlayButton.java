package legacyconnector.v1_7_10.codechicken.nei.recipe;

import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;

/** GTNH NEI's transfer button. The recipe viewer draws its own; what overlay handlers use of it is the state of an ingredient. */
public class GuiOverlayButton {
    /** An ingredient of the recipe and whether the player has it at hand. */
    public static class ItemOverlayState {
        protected PositionedStack slot;
        protected boolean isPresent;

        public ItemOverlayState(PositionedStack slot, boolean isPresent) {
            this.slot = slot;
            this.isPresent = isPresent;
        }

        public boolean isPresent() {
            return isPresent;
        }

        public PositionedStack getSlot() {
            return slot;
        }
    }
}
