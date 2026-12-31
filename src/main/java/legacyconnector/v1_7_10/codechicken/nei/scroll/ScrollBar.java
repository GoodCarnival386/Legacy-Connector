package legacyconnector.v1_7_10.codechicken.nei.scroll;

import java.awt.Color;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils;
import legacyconnector.v1_7_10.codechicken.nei.drawable.Drawable;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * The bar of a {@link ScrollContainer}: a track beside the container and a thumb whose length says how much of the content shows. Recipe pages of
 * later NEI versions use it on its own for long output lists. NEI's own bar pictures are not part of the layer: the bar is drawn in plain colours
 * unless a mod sets textures.
 */
public class ScrollBar {
    /** NONE: never; AUTO: when the content is larger; SCROLL: always; OVERLAY: when it is larger, fading out while it is not used. */
    public enum OverflowType {
        NONE, AUTO, SCROLL, OVERLAY
    }

    /** The side of the container the bar is on: START left or top, END right or bottom. */
    public enum ScrollPlace {
        START, END
    }

    public enum ScrollType {
        VERTICAL, HORIZONTAL
    }

    private static final int MINIMUM_THUMB = 6;
    private static final Color TRACK = new Color(0x90B1D4E0), THUMB = new Color(0xF0145DA0), THUMB_USED = new Color(0xF02E8BC0);

    private ScrollType scrollType = ScrollType.VERTICAL;
    private OverflowType overflowType = OverflowType.SCROLL;
    private ScrollPlace scrollPlace = ScrollPlace.END;
    /** Where on the thumb it is held, negative while it is not. */
    private float held = -1;
    private int trackWidth = 6;
    private int thumbPaddingLeft, thumbPaddingRight, thumbPaddingTop, thumbPaddingBottom;
    private int trackPaddingLeft, trackPaddingRight, trackPaddingTop, trackPaddingBottom;
    private Drawable thumbTexture, trackTexture;

    public static ScrollBar defaultScrollBar() {
        return new ScrollBar();
    }

    public static ScrollBar defaultVerticalBar() {
        return new ScrollBar().setTrackWidth(8).setThumbPadding(1, 1, 1, 1);
    }

    public static ScrollBar defaultHorizontalBar() {
        return defaultVerticalBar().setScrollType(ScrollType.HORIZONTAL);
    }

    public ScrollBar setTrackWidth(int width) {
        trackWidth = width;
        return this;
    }

    public ScrollBar setTrackPadding(int left, int top, int right, int bottom) {
        trackPaddingLeft = left;
        trackPaddingTop = top;
        trackPaddingRight = right;
        trackPaddingBottom = bottom;
        return this;
    }

    public ScrollBar setThumbPadding(int left, int top, int right, int bottom) {
        thumbPaddingLeft = left;
        thumbPaddingTop = top;
        thumbPaddingRight = right;
        thumbPaddingBottom = bottom;
        return this;
    }

    private boolean horizontal() {
        return scrollType == ScrollType.HORIZONTAL;
    }

    public int getTrackWidth() {
        return trackTexture == null ? trackWidth : horizontal() ? trackTexture.getHeight() : trackTexture.getWidth();
    }

    protected int getThumbWidth() {
        return thumbTexture == null ? getTrackWidth() : horizontal() ? thumbTexture.getHeight() : thumbTexture.getWidth();
    }

    public ScrollBar setThumbTexture(Drawable texture) {
        thumbTexture = texture;
        return this;
    }

    public ScrollBar setTrackTexture(Drawable texture) {
        trackTexture = texture;
        return this;
    }

    public ScrollBar setOverflowType(OverflowType type) {
        overflowType = type;
        return this;
    }

    public OverflowType getOverflowType() {
        return overflowType;
    }

    public ScrollBar setScrollPlace(ScrollPlace place) {
        scrollPlace = place;
        return this;
    }

    public ScrollPlace getScrollPlace() {
        return scrollPlace;
    }

    public ScrollBar setScrollType(ScrollType type) {
        scrollType = type;
        return this;
    }

    private int getActualSize(ScrollContainer container) {
        return horizontal() ? container.getActualWidth() : container.getActualHeight();
    }

    public int getVisibleSize(ScrollContainer container) {
        return horizontal() ? container.getVisibleWidth() : container.getVisibleHeight();
    }

    private int trackLength(ScrollContainer container) {
        return horizontal() ? container.w - trackPaddingLeft - trackPaddingRight : container.h - trackPaddingTop - trackPaddingBottom;
    }

    private int thumbSpace(ScrollContainer container) {
        return trackLength(container) - (horizontal() ? thumbPaddingLeft + thumbPaddingRight : thumbPaddingTop + thumbPaddingBottom);
    }

    /** How far the thumb is from the start of its space, in pixels. */
    public float getScrollOffset(ScrollContainer container) {
        float room = thumbSpace(container) - calculateMainAxisSize(container);
        float scrolled = horizontal() ? container.getHorizontalScrollOffset() : container.getVerticalScrollOffset();
        return scrolled / (getActualSize(container) - getVisibleSize(container)) * room;
    }

    /** The length of the thumb. */
    public float calculateMainAxisSize(ScrollContainer container) {
        int space = thumbSpace(container);
        int least = thumbTexture == null ? MINIMUM_THUMB : horizontal() ? thumbTexture.getWidth() : thumbTexture.getHeight();
        return Math.max(Math.min(space, (float) space / getActualSize(container) * getVisibleSize(container)), least);
    }

    public Rectangle4i trackBounds(ScrollContainer container) {
        int width = getTrackWidth();
        if (horizontal()) {
            int y = scrollPlace == ScrollPlace.START ? container.y - width - trackPaddingBottom : container.y + container.h + trackPaddingTop;
            return new Rectangle4i(container.x + trackPaddingLeft, y, trackLength(container), width);
        }
        int x = scrollPlace == ScrollPlace.START ? container.x - width - trackPaddingRight : container.x + container.w + trackPaddingLeft;
        return new Rectangle4i(x, container.y + trackPaddingTop, width, trackLength(container));
    }

    public Rectangle4i thumbBounds(ScrollContainer container) {
        int length = (int) calculateMainAxisSize(container), offset = (int) Math.ceil(getScrollOffset(container));
        Rectangle4i track = trackBounds(container);
        if (horizontal()) {
            int y = scrollPlace == ScrollPlace.START ? track.y + track.h - getThumbWidth() - thumbPaddingBottom : track.y + thumbPaddingTop;
            return new Rectangle4i(track.x + thumbPaddingLeft + offset, y, length, track.h - thumbPaddingTop - thumbPaddingBottom);
        }
        int x = scrollPlace == ScrollPlace.START ? track.x + track.w - getThumbWidth() - thumbPaddingRight : track.x + thumbPaddingLeft;
        return new Rectangle4i(x, track.y + thumbPaddingTop + offset, track.w - thumbPaddingLeft - thumbPaddingRight, length);
    }

    public boolean setScrollOffset(ScrollContainer container, int offset) {
        return horizontal() ? container.setHorizontalScrollOffset(offset) : container.setVerticalScrollOffset(offset);
    }

    /** On the thumb: hold it there; beside it on the track: hold its middle, so it jumps to the mouse. */
    public boolean onClick(ScrollContainer container, int mousex, int mousey, int button) {
        if (!trackBounds(container).contains(mousex, mousey)) return false;
        Rectangle4i thumb = thumbBounds(container);
        int mouse = horizontal() ? mousex : mousey, start = horizontal() ? thumb.x : thumb.y, length = horizontal() ? thumb.w : thumb.h;
        held = mouse < start || mouse > start + length ? calculateMainAxisSize(container) / 2 : mouse - start;
        scrollTo(container, mousex, mousey);
        return true;
    }

    public boolean onMouseDragged(ScrollContainer container, int mousex, int mousey, int button, long heldTime) {
        if (!isMouseDragged()) return false;
        scrollTo(container, mousex, mousey);
        return true;
    }

    private void scrollTo(ScrollContainer container, int mousex, int mousey) {
        Rectangle4i track = trackBounds(container);
        int along = horizontal() ? mousex - track.x - thumbPaddingLeft : mousey - track.y - thumbPaddingTop;
        float room = thumbSpace(container) - calculateMainAxisSize(container);
        setScrollOffset(container, (int) ((along - held) * (getActualSize(container) - getVisibleSize(container)) / room));
    }

    public boolean onClickReleased(ScrollContainer container, int mousex, int mousey, int button) {
        if (!isMouseDragged()) return false;
        held = -1;
        return true;
    }

    public boolean isMouseDragged() {
        return held >= 0;
    }

    public void draw(ScrollContainer container, int mousex, int mousey, float opacity) {
        if (overflowType != OverflowType.OVERLAY) opacity = 1;
        else if (opacity <= 0) return;
        Rectangle4i track = trackBounds(container), thumb = thumbBounds(container);
        if (trackTexture != null) drawTexture(trackTexture, track, false, opacity);
        else {
            double third = trackWidth / 3F;
            if (horizontal()) NEIClientUtils.drawRect(track.x, track.y + third, track.w, third, faded(TRACK, opacity));
            else NEIClientUtils.drawRect(track.x + third, track.y, third, track.h, faded(TRACK, opacity));
        }
        if (thumbTexture != null) drawTexture(thumbTexture, thumb, getVisibleSize(container) >= getActualSize(container), opacity);
        else NEIClientUtils.drawRect(thumb.x, thumb.y, thumb.w, thumb.h, faded(isMouseDragged() || thumb.contains(mousex, mousey) ? THUMB_USED : THUMB, opacity));
    }

    private static Color faded(Color color, float opacity) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) (color.getAlpha() * opacity));
    }

    private void drawTexture(Drawable texture, Rectangle4i box, boolean unused, float opacity) {
        float light = unused ? 0.65F : 1;
        GL11.glColor4f(light, light, light, opacity);
        GL11.glEnable(3042);
        GL11.glBlendFunc(770, 771);
        if (horizontal()) texture.draw(box.x, box.y, box.w, texture.getHeight());
        else texture.draw(box.x, box.y, texture.getWidth(), box.h);
    }
}
