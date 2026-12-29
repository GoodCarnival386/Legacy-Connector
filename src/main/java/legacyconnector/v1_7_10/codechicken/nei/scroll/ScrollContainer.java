package legacyconnector.v1_7_10.codechicken.nei.scroll;

import java.awt.Point;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils;
import legacyconnector.v1_7_10.codechicken.nei.Widget;
import legacyconnector.v1_7_10.codechicken.nei.WidgetContainer;
import legacyconnector.v1_7_10.org.lwjgl.input.Mouse;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** Widgets in a box with scroll bars. Their places are relative to the content; {@link #update} moves them to where they show. */
public class ScrollContainer extends WidgetContainer {
    protected static final int MOUSE_SCROLL_SPEED = 16;
    protected static final int KEYBOARD_SCROLL_SPEED = 36;
    protected static final int FADE_TICKS = 24;

    protected int xScroll, yScroll;
    protected int actualWidth, actualHeight;
    protected int paddingInlineStart, paddingInlineEnd, paddingBlockStart, paddingBlockEnd;
    protected final Map<Widget, Point> relativePosition = new HashMap<>();
    protected ScrollBar horizontalScrollBar;
    protected ScrollBar verticalScrollBar;
    /** Ticks until an overlay bar is gone. */
    protected int fade;

    private static boolean shows(ScrollBar bar, int visible, int actual) {
        return bar != null && (bar.getOverflowType() == ScrollBar.OverflowType.SCROLL || bar.getOverflowType() != ScrollBar.OverflowType.NONE && visible < actual);
    }

    /** The box together with the bars beside it (an overlay bar does not count). */
    public Rectangle4i boundsOutside() {
        int left = x, top = y, right = x + w, bottom = y + h;
        for (ScrollBar bar : new ScrollBar[] {canScrollVertical() ? verticalScrollBar : null, canScrollHorizontal() ? horizontalScrollBar : null}) {
            if (bar == null || bar.getOverflowType() == ScrollBar.OverflowType.OVERLAY) continue;
            Rectangle4i track = bar.trackBounds(this);
            left = Math.min(left, track.x);
            top = Math.min(top, track.y);
            right = Math.max(right, track.x + track.w);
            bottom = Math.max(bottom, track.y + track.h);
        }
        return new Rectangle4i(left, top, right - left, bottom - top);
    }

    public Rectangle4i boundsInside() {
        return new Rectangle4i(x + paddingInlineStart, y + paddingBlockStart, getVisibleWidth(), getVisibleHeight());
    }

    private static void putBack(Widget widget, Point place) {
        widget.x = place.x;
        widget.y = place.y;
    }

    @Override
    public void setWidgets(List<Widget> widgets) {
        widgets.forEach(relativePosition::remove);
        super.setWidgets(widgets);
    }

    @Override
    public void clear() {
        relativePosition.forEach(ScrollContainer::putBack);
        super.clear();
        relativePosition.clear();
    }

    @Override
    public boolean removeIf(Predicate<Widget> which) {
        relativePosition.entrySet().removeIf(entry -> {
            if (!which.test(entry.getKey())) return false;
            putBack(entry.getKey(), entry.getValue());
            return true;
        });
        return super.removeIf(which);
    }

    @Override
    public void addWidget(Widget widget) {
        super.addWidget(widget);
        relativePosition.put(widget, new Point(widget.x, widget.y));
    }

    public Point getWidgetPosition(Widget widget) {
        return relativePosition.get(widget);
    }

    public void setPaddingInline(int start, int end) {
        paddingInlineStart = start;
        paddingInlineEnd = end;
    }

    public void setPaddingBlock(int start, int end) {
        paddingBlockStart = start;
        paddingBlockEnd = end;
    }

    public int getVisibleWidth() {
        return w - paddingInlineStart - paddingInlineEnd;
    }

    public int getActualWidth() {
        return actualWidth;
    }

    /** Moves the content; whether it moved. */
    public boolean setHorizontalScrollOffset(int offset) {
        if (!canScrollHorizontal() && getVisibleWidth() >= getActualWidth()) offset = 0;
        int before = xScroll;
        xScroll = Math.max(0, Math.min(getActualWidth() - getVisibleWidth(), offset));
        if (xScroll == before) return false;
        for (Widget widget : widgets) widget.x += before - xScroll;
        fade = FADE_TICKS;
        return true;
    }

    public int getHorizontalScrollOffset() {
        return xScroll;
    }

    public boolean canScrollHorizontal() {
        return shows(horizontalScrollBar, getVisibleWidth(), getActualWidth());
    }

    public ScrollBar getHorizontalScroll() {
        return horizontalScrollBar;
    }

    public ScrollContainer setHorizontalScroll() {
        return setHorizontalScroll(ScrollBar.defaultScrollBar());
    }

    public ScrollContainer setHorizontalScroll(ScrollBar bar) {
        horizontalScrollBar = bar;
        if (bar != null) bar.setScrollType(ScrollBar.ScrollType.HORIZONTAL);
        return this;
    }

    public int getVisibleHeight() {
        return h - paddingBlockStart - paddingBlockEnd;
    }

    public int getActualHeight() {
        return actualHeight;
    }

    /** Moves the content; whether it moved. */
    public boolean setVerticalScrollOffset(int offset) {
        if (!canScrollVertical() && getVisibleHeight() >= getActualHeight()) offset = 0;
        int before = yScroll;
        yScroll = Math.max(0, Math.min(getActualHeight() - getVisibleHeight(), offset));
        if (yScroll == before) return false;
        for (Widget widget : widgets) widget.y += before - yScroll;
        fade = FADE_TICKS;
        return true;
    }

    public int getVerticalScrollOffset() {
        return yScroll;
    }

    public boolean canScrollVertical() {
        return shows(verticalScrollBar, getVisibleHeight(), getActualHeight());
    }

    public ScrollBar getVerticalScroll() {
        return verticalScrollBar;
    }

    public ScrollContainer setVerticalScroll() {
        return setVerticalScroll(ScrollBar.defaultScrollBar());
    }

    public ScrollContainer setVerticalScroll(ScrollBar bar) {
        verticalScrollBar = bar;
        if (bar != null) bar.setScrollType(ScrollBar.ScrollType.VERTICAL);
        return this;
    }

    @Override
    public void draw(int mousex, int mousey) {
        boolean vertical = canScrollVertical(), horizontal = canScrollHorizontal();
        if (!vertical && !horizontal) {
            drawContent(mousex, mousey);
            return;
        }
        if (Mouse.isButtonDown(0)) {
            if (vertical) verticalScrollBar.onMouseDragged(this, mousex, mousey, 0, 0);
            if (horizontal) horizontalScrollBar.onMouseDragged(this, mousex, mousey, 0, 0);
        }
        GuiHelper.useScissor(x + paddingInlineStart, y + paddingBlockStart, getVisibleWidth(), getVisibleHeight(), () -> drawContent(mousex, mousey));
        GL11.glPushAttrib(24640); // enable and colour buffer bits
        float opacity = Math.min(2F * fade, FADE_TICKS) / FADE_TICKS;
        if (vertical) verticalScrollBar.draw(this, mousex, mousey, opacity);
        if (horizontal) horizontalScrollBar.draw(this, mousex, mousey, opacity);
        GL11.glPopAttrib();
    }

    protected void drawContent(int mousex, int mousey) {
        GL11.glPushAttrib(1048575);
        GL11.glPushMatrix();
        GL11.glColor4f(1, 1, 1, 1);
        super.draw(mousex, mousey);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    @Override
    public void update() {
        actualWidth = actualHeight = 0;
        relativePosition.forEach(ScrollContainer::putBack);
        super.update();
        int left = x + paddingInlineStart - xScroll, top = y + paddingBlockStart - yScroll;
        for (Widget widget : widgets) {
            actualWidth = Math.max(actualWidth, widget.x + widget.w);
            actualHeight = Math.max(actualHeight, widget.y + widget.h);
            widget.x += left;
            widget.y += top;
        }
        if (fade > 0) {
            Point mouse = GuiDraw.getMousePosition();
            boolean used = canScrollVertical() && used(verticalScrollBar, mouse) || canScrollHorizontal() && used(horizontalScrollBar, mouse);
            fade = used ? FADE_TICKS : fade - 1;
        }
        setHorizontalScrollOffset(xScroll);
        setVerticalScrollOffset(yScroll);
    }

    private boolean used(ScrollBar bar, Point mouse) {
        return bar.isMouseDragged() || bar.trackBounds(this).contains(mouse.x, mouse.y);
    }

    @Override
    public boolean onMouseWheel(int scroll, int mousex, int mousey) {
        if (super.onMouseWheel(scroll, mousex, mousey)) return true;
        if (!boundsOutside().contains(mousex, mousey)) return false;
        if (canScrollHorizontal() && (NEIClientUtils.shiftKey() || horizontalScrollBar.trackBounds(this).contains(mousex, mousey))) {
            horizontalScrollBar.setScrollOffset(this, xScroll - scroll * MOUSE_SCROLL_SPEED);
            return true;
        }
        if (!canScrollVertical()) return false;
        verticalScrollBar.setScrollOffset(this, yScroll - scroll * MOUSE_SCROLL_SPEED);
        return true;
    }

    @Override
    public boolean handleClick(int mousex, int mousey, int button) {
        return canScrollVertical() && verticalScrollBar.onClick(this, mousex, mousey, button)
                || canScrollHorizontal() && horizontalScrollBar.onClick(this, mousex, mousey, button) || super.handleClick(mousex, mousey, button);
    }

    @Override
    public void mouseDragged(int mousex, int mousey, int button, long heldTime) {
        if (canScrollVertical() && verticalScrollBar.onMouseDragged(this, mousex, mousey, button, heldTime)) return;
        if (canScrollHorizontal() && horizontalScrollBar.onMouseDragged(this, mousex, mousey, button, heldTime)) return;
        super.mouseDragged(mousex, mousey, button, heldTime);
    }

    @Override
    public void mouseUp(int mousex, int mousey, int button) {
        if (canScrollVertical()) verticalScrollBar.onClickReleased(this, mousex, mousey, button);
        if (canScrollHorizontal()) horizontalScrollBar.onClickReleased(this, mousex, mousey, button);
        super.mouseUp(mousex, mousey, button);
    }

    /** The arrow keys (LWJGL 2 codes) scroll while the container has the keyboard. */
    @Override
    public boolean handleKeyPress(int keyID, char keyChar) {
        if (super.handleKeyPress(keyID, keyChar)) return true;
        if (!isFocused()) return false;
        return switch (keyID) {
            case 200 -> canScrollVertical() && verticalScrollBar.setScrollOffset(this, yScroll - KEYBOARD_SCROLL_SPEED);
            case 208 -> canScrollVertical() && verticalScrollBar.setScrollOffset(this, yScroll + KEYBOARD_SCROLL_SPEED);
            case 203 -> canScrollHorizontal() && horizontalScrollBar.setScrollOffset(this, xScroll - KEYBOARD_SCROLL_SPEED);
            case 205 -> canScrollHorizontal() && horizontalScrollBar.setScrollOffset(this, xScroll + KEYBOARD_SCROLL_SPEED);
            default -> false;
        };
    }
}
