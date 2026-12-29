package legacyconnector.v1_7_10.codechicken.nei;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** Several widgets as one: the topmost one under the mouse gets the clicks and tooltips, a key goes to them in turn until one takes it. */
public class WidgetContainer extends Widget {
    protected final List<Widget> widgets = new ArrayList<>();
    protected boolean isFocused;

    public void addWidget(Widget widget) {
        widgets.add(widget);
    }

    public void setWidgets(List<Widget> widgets) {
        boolean focused = isFocused;
        clear();
        loseFocus();
        for (Widget widget : widgets) addWidget(widget);
        isFocused = focused;
    }

    public void clear() {
        widgets.clear();
        isFocused = false;
    }

    public List<Widget> getWidgets() {
        return Collections.unmodifiableList(widgets);
    }

    public boolean removeIf(Predicate<Widget> which) {
        return widgets.removeIf(which);
    }

    @Override
    public void draw(int mousex, int mousey) {
        drawWidgets(mousex, mousey);
    }

    protected void drawWidgets(int mousex, int mousey) {
        Rectangle4i box = bounds();
        for (Widget widget : widgets) if (widget.isVisible() && widget.bounds().intersects(box)) widget.draw(mousex, mousey);
    }

    @Override
    public void update() {
        for (Widget widget : widgets) widget.update();
        widgets.sort(Comparator.comparingInt(widget -> widget.z));
    }

    public Widget getWidgetUnderMouse(int mousex, int mousey) {
        return bounds().contains(mousex, mousey) ? topmost(widget -> widget.contains(mousex, mousey)) : null;
    }

    /** The topmost visible widget the test accepts, null for none. */
    private Widget topmost(Predicate<Widget> test) {
        for (int i = widgets.size() - 1; i >= 0; i--) {
            Widget widget = widgets.get(i);
            if (widget.isVisible() && test.test(widget)) return widget;
        }
        return null;
    }

    private void each(Consumer<Widget> call) {
        topmost(widget -> {
            call.accept(widget);
            return false;
        });
    }

    @Override
    public boolean onMouseWheel(int scroll, int mousex, int mousey) {
        Widget widget = getWidgetUnderMouse(mousex, mousey);
        return widget != null && widget.onMouseWheel(scroll, mousex, mousey);
    }

    @Override
    public boolean handleClick(int mousex, int mousey, int button) {
        if (contains(mousex, mousey)) gainFocus();
        Widget widget = getWidgetUnderMouse(mousex, mousey);
        return widget != null && widget.handleClick(mousex, mousey, button);
    }

    @Override
    public boolean handleClickExt(int mousex, int mousey, int button) {
        loseFocus();
        return topmost(widget -> !widget.contains(mousex, mousey) && widget.handleClickExt(mousex, mousey, button)) != null;
    }

    @Override
    public void mouseDragged(int mousex, int mousey, int button, long heldTime) {
        each(widget -> widget.mouseDragged(mousex, mousey, button, heldTime));
    }

    @Override
    public void mouseUp(int mousex, int mousey, int button) {
        each(widget -> widget.mouseUp(mousex, mousey, button));
    }

    @Override
    public boolean handleKeyPress(int keyID, char keyChar) {
        return topmost(widget -> widget.handleKeyPress(keyID, keyChar)) != null;
    }

    @Override
    public void lastKeyTyped(int keyID, char keyChar) {
        each(widget -> widget.lastKeyTyped(keyID, keyChar));
    }

    @Override
    public boolean onHotkeyPressed() {
        for (int i = widgets.size() - 1; i >= 0; i--) if (widgets.get(i).onHotkeyPressed()) return true;
        return false;
    }

    @Override
    public boolean isFocused() {
        return isFocused;
    }

    @Override
    public void loseFocus() {
        for (int i = widgets.size() - 1; i >= 0; i--) if (widgets.get(i).isFocused()) widgets.get(i).loseFocus();
        isFocused = false;
    }

    @Override
    public void gainFocus() {
        var mouse = GuiDraw.getMousePosition();
        Widget widget = getWidgetUnderMouse(mouse.x, mouse.y);
        if (widget == null) loseFocus();
        else if (!widget.isFocused()) {
            loseFocus();
            widget.gainFocus();
        }
        isFocused = true;
    }

    @Override
    public ItemStack getStackMouseOver(int mousex, int mousey) {
        Widget widget = getWidgetUnderMouse(mousex, mousey);
        return widget == null ? null : widget.getStackMouseOver(mousex, mousey);
    }

    @Override
    public void postDraw(int mousex, int mousey) {
        for (Widget widget : widgets) if (widget.isVisible()) widget.postDraw(mousex, mousey);
    }

    @Override
    public void onGuiClick(int mousex, int mousey) {
        each(widget -> widget.onGuiClick(mousex, mousey));
    }

    @Override
    public List<String> handleTooltip(int mousex, int mousey, List<String> tooltip) {
        Widget widget = getWidgetUnderMouse(mousex, mousey);
        return widget == null ? tooltip : widget.handleTooltip(mousex, mousey, tooltip);
    }

    @Override
    public List<String> handleItemTooltip(ItemStack stack, int mousex, int mousey, List<String> tooltip) {
        Widget widget = getWidgetUnderMouse(mousex, mousey);
        return widget == null ? tooltip : widget.handleItemTooltip(stack, mousex, mousey, tooltip);
    }

    @Override
    public Map<String, String> handleHotkeys(int mousex, int mousey, Map<String, String> hotkeys) {
        Widget widget = getWidgetUnderMouse(mousex, mousey);
        return widget == null ? hotkeys : widget.handleHotkeys(mousex, mousey, hotkeys);
    }
}
