package org.kylebeep.legacyconnector.compat.hwyla;

import java.awt.Rectangle;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Fired around the drawing of the tooltip. */
public class WailaRenderEvent extends Event {
    private final Rectangle position;

    public WailaRenderEvent(Rectangle position) {
        this.position = position;
    }

    public Rectangle getPosition() {
        return position;
    }

    /** Before the tooltip is drawn; cancelled, it is not. */
    public static class Pre extends WailaRenderEvent implements ICancellableEvent {
        private final ICommonAccessor accessor;

        public Pre(ICommonAccessor accessor, Rectangle position) {
            super(position);
            this.accessor = accessor;
        }

        public ICommonAccessor getAccessor() {
            return accessor;
        }
    }

    public static class Post extends WailaRenderEvent {
        public Post(Rectangle position) {
            super(position);
        }
    }
}
