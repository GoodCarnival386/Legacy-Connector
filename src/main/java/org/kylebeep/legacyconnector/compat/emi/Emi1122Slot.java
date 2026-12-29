package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.TankWidget;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Host.Kind;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Host.Layout;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Host.Placed;

/**
 * A slot of a 1.12.2 recipe page on EMI. The page's background already has the slot's frame, so none is drawn. A slot with several stacks shows
 * one a second by the clock, so that slots with lists of the same length stay in step (a wrapper folding many recipes into one page).
 */
final class Emi1122Slot extends SlotWidget {
    private static final float OVER_FLUID = 2;
    private final Placed placed;
    private final List<EmiStack> stacks;
    /** The entries of the list to show, in turn. */
    private final int[] shown;
    private final List<TankWidget> tanks = new ArrayList<>();
    private final Bounds place;

    /** How the page is shown; while the slot draws, it is in the page's own pixels. */
    private org.kylebeep.legacyconnector.compat.nei.PageFit fit = org.kylebeep.legacyconnector.compat.nei.PageFit.FULL;
    private boolean drawing;

    Emi1122Slot fit(org.kylebeep.legacyconnector.compat.nei.PageFit fit) {
        this.fit = fit;
        return this;
    }

    private Emi1122Slot(Placed placed, List<EmiStack> stacks, int[] shown) {
        super(stacks.isEmpty() ? EmiStack.EMPTY : stacks.get(0), placed.x - 1, placed.y - 1);
        this.placed = placed;
        this.stacks = stacks;
        this.shown = shown;
        int w = placed.kind == Kind.ITEM ? 16 : placed.width(), h = placed.kind == Kind.ITEM ? 16 : placed.height();
        this.place = new Bounds(placed.x - 1, placed.y - 1, w + 2, h + 2);
        if (placed.kind == Kind.FLUID) {
            for (EmiStack s : stacks) tanks.add(new TankWidget(s, placed.x - 1, placed.y - 1, w + 2, h + 2, Math.max(1, placed.capacity())));
        }
        drawBack(false);
    }

    /**
     * The slots of a page. {@code asked}: what the page was opened for, or null; a slot of the asked side with that stack shows only its matching
     * entries, and so do the slots linked with it.
     */
    static List<Emi1122Slot> of(List<Placed> placed, Predicate<EmiStack> asked, boolean uses) {
        List<List<EmiStack>> stacks = new ArrayList<>();
        for (Placed p : placed) stacks.add(Emi1122Stacks.of(p.stacks));
        int[][] shown = new int[placed.size()][];
        for (List<Placed> group : Layout.linked(placed)) {
            int[] found = null;
            for (Placed p : group) if (found == null && p.input == uses) found = matching(stacks.get(placed.indexOf(p)), asked);
            for (Placed p : group) shown[placed.indexOf(p)] = found == null ? every(p.stacks.size()) : found;
        }
        List<Emi1122Slot> out = new ArrayList<>();
        for (int i = 0; i < shown.length; i++) {
            Placed p = placed.get(i);
            if (shown[i] == null) shown[i] = p.input == uses ? matching(stacks.get(i), asked) : null;
            if (shown[i] == null) shown[i] = every(stacks.get(i).size());
            out.add(new Emi1122Slot(p, stacks.get(i), shown[i]));
        }
        return out;
    }

    /** The places of the asked stack in a list, or null when it is not there. */
    static int[] matching(List<EmiStack> stacks, Predicate<EmiStack> asked) {
        if (asked == null) return null;
        int[] out = java.util.stream.IntStream.range(0, stacks.size()).filter(i -> !stacks.get(i).isEmpty() && asked.test(stacks.get(i))).toArray();
        return out.length == 0 ? null : out;
    }

    private static int[] every(int size) {
        return java.util.stream.IntStream.range(0, size).toArray();
    }

    /** The entry shown at a time, -1 for an empty slot. */
    static int at(int[] shown, long millis) {
        return shown.length == 0 ? -1 : shown[EmiSteps.at(millis, shown.length)];
    }

    private int now() {
        return at(shown, System.currentTimeMillis());
    }

    @Override
    public EmiIngredient getStack() {
        int i = now();
        return i < 0 ? EmiStack.EMPTY : stacks.get(i);
    }

    boolean isInput() {
        return placed.input;
    }

    int index() {
        return placed.index();
    }

    boolean isItem() {
        return placed.kind == Kind.ITEM;
    }

    /** All a player may put here. */
    EmiIngredient all() {
        return stacks.isEmpty() ? EmiStack.EMPTY : EmiIngredient.of(stacks);
    }

    @Override
    public Bounds getBounds() {
        return drawing ? place : EmiPageFit.out(fit, place);
    }

    @Override
    public void render(GuiGraphics draw, int mouseX, int mouseY, float delta) {
        drawing = true;
        fit.push(draw);
        try {
            super.render(draw, fit.x(mouseX), fit.y(mouseY), delta);
        } finally {
            draw.pose().popPose();
            drawing = false;
        }
    }

    @Override
    public void drawBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int edge = placed.kind == Kind.FLUID ? 0 : -1;
        if (placed.background() != null) Emi1122Host.drawn(placed.background(), graphics, placed.x + edge, placed.y + edge);
    }

    @Override
    public void drawStack(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int i = now();
        if (i >= 0 && placed.drawsItself()) placed.draw(graphics, Emi1122Stacks.modern(stacks.get(i)), placed.x, placed.y);
        else if (i >= 0 && placed.kind == Kind.FLUID) tanks.get(i).drawStack(graphics, mouseX, mouseY, delta);
        else if (i >= 0 && stacks.get(i) instanceof Emi1122Stacks.Own own) placed.drawnAs(own.type).draw(graphics, own.value, placed.x, placed.y);
        else if (i >= 0) stacks.get(i).render(graphics, placed.x, placed.y, delta);
        if (placed.kind == Kind.FLUID && placed.overlay() != null && !placed.drawsItself()) {
            // the tank's scale marks lie over the fluid, which EMI draws at height 1, with the depth test on in a page's first slot
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, OVER_FLUID);
            Emi1122Host.drawn(placed.overlay(), graphics, placed.x, placed.y);
            graphics.pose().popPose();
        }
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
        if (!(getStack() instanceof Emi1122Stacks.Own own)) return super.getTooltip(mouseX, mouseY);
        List<ClientTooltipComponent> out = own.tooltip(placed.drawnAs(own.type));
        addSlotTooltip(out);
        return out;
    }

    @Override
    protected void addSlotTooltip(List<ClientTooltipComponent> list) {
        if (placed.kind == Kind.FLUID && placed.showsCapacity()) {
            list.add(line(Component.literal(String.format("%,d / %,d mB", getStack().getAmount(), placed.capacity())).withStyle(ChatFormatting.GRAY)));
        }
        if (placed.hasTooltips()) for (Component c : placed.tooltip(Emi1122Stacks.modern(getStack()))) list.add(line(c));
        super.addSlotTooltip(list);
    }

    private static ClientTooltipComponent line(Component c) {
        return ClientTooltipComponent.create(c.getVisualOrderText());
    }
}
