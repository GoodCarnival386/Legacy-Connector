package legacyconnector.v1_7_10.codechicken.nei;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import legacyconnector.v1_7_10.codechicken.nei.api.ItemFilter;
import legacyconnector.v1_7_10.codechicken.nei.api.ItemInfo;
import legacyconnector.v1_7_10.codechicken.nei.guihook.GuiContainerManager;
import legacyconnector.v1_7_10.codechicken.nei.item.FluidDrawer;
import legacyconnector.v1_7_10.codechicken.nei.recipe.Badge;
import legacyconnector.v1_7_10.codechicken.nei.recipe.StackInfo;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.EnumChatFormatting;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary;

/** An item slot in an NEI recipe: position (relative to the handler's background) and the stacks it cycles through. */
public class PositionedStack implements Cloneable {
    /** The chance of a stack that is always used up or made, in ten thousandths. */
    public static final int CHANCE_FULL = 10000;

    public int relx;
    public int rely;
    public ItemStack[] items;
    public ItemStack item;
    public int width = 16;
    public int height = 16;
    protected int chance = CHANCE_FULL;
    protected boolean permutated;
    private String acceptsLabel;
    private Function<ItemStack, List<String>> tooltip;
    private List<Badge> badges;

    public PositionedStack(Object object, int x, int y, boolean genPerms) {
        this.items = NEIServerUtils.extractRecipeItems(object);
        this.relx = x;
        this.rely = y;
        if (genPerms) generatePermutations();
        else setPermutationToRender(0);
    }

    public PositionedStack(Object object, int x, int y) {
        this(object, x, y, true);
    }

    /** A stack of any damage becomes each subtype of the item list; a slot that accepts nothing shows fire. */
    public void generatePermutations() {
        if (permutated) return;
        items = ItemList.expandPermutations(items);
        if (items.length == 0) items = new ItemStack[] {new ItemStack(Blocks.fire)};
        permutated = true;
        setPermutationToRender(0);
    }

    public void setMaxSize(int size) {
        for (ItemStack s : items) {
            if (s != null && ItemStack.mcc$get$stackSize(s) > size) ItemStack.mcc$set$stackSize(s, size);
        }
    }

    public PositionedStack copy() {
        try {
            PositionedStack c = (PositionedStack) clone();
            c.items = new ItemStack[items.length];
            for (int i = 0; i < items.length; i++) c.items[i] = items[i] == null ? null : items[i].copy();
            c.item = item == null ? null : item.copy();
            c.badges = badges == null ? null : new ArrayList<>(badges);
            return c;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }

    public void setPermutationToRender(int index) {
        if (items.length == 0) {
            item = null;
            return;
        }
        item = items[Math.floorMod(index, items.length)].copy();
        if (item.getItemDamage() == OreDictionary.WILDCARD_VALUE) item.setItemDamage(0);
    }

    /** The first of the stacks that is the same item, -1 for none. */
    public int getPermutationIndex(ItemStack stack) {
        for (int i = 0; i < items.length; i++) if (NEIServerUtils.areStacksSameType(items[i], stack)) return i;
        return -1;
    }

    /** Shows the stack if it is one of these. */
    public boolean setPermutationToRender(ItemStack stack) {
        int index = getPermutationIndex(stack);
        if (index >= 0) setPermutationToRender(index);
        return index >= 0;
    }

    public boolean contains(ItemStack stack) {
        for (ItemStack s : items) if (NEIServerUtils.areStacksSameTypeCrafting(s, stack)) return true;
        return false;
    }

    public boolean containsWithNBT(ItemStack stack) {
        for (ItemStack s : items) if (legacyconnector.v1_7_10.codechicken.nei.recipe.StackInfo.equalItemAndNBT(s, stack, true)) return true;
        return false;
    }

    /** The stacks that no list hides and the filter takes; a filter that would leave none is not applied. */
    public List<ItemStack> getFilteredPermutations(ItemFilter filter) {
        List<ItemStack> all = new ArrayList<>(java.util.Arrays.asList(items));
        all = filtered(all, s -> !ItemInfo.isHidden(s));
        return filtered(all, filter);
    }

    public List<ItemStack> getFilteredPermutations() {
        return getFilteredPermutations(null);
    }

    private static List<ItemStack> filtered(List<ItemStack> all, ItemFilter filter) {
        if (filter == null) return all;
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack s : all) if (filter.matches(s)) left.add(s);
        return left.isEmpty() ? all : left;
    }

    /** Lines below the item's own tooltip. */
    public void setTooltip(List<String> lines) {
        setTooltipProvider(stack -> lines);
    }

    public void setTooltipProvider(Function<ItemStack, List<String>> provider) {
        tooltip = provider;
    }

    public List<String> getTooltip() {
        return tooltip == null ? null : tooltip.apply(item);
    }

    public void setAcceptsLabel(String label) {
        acceptsLabel = label;
    }

    public String getAcceptsLabel() {
        return acceptsLabel;
    }

    public void setBadges(List<Badge> badges) {
        this.badges = badges;
    }

    /** The texts over the slot, null for those NEI makes from the chance. */
    public List<Badge> getBadges() {
        return badges;
    }

    public void setChance(int chance) {
        this.chance = chance;
    }

    public int getChance() {
        return chance;
    }

    /** NEI draws at the stack's own place, whatever it is given. */
    public void draw(int x, int y) {
        GuiContainerManager.drawItem(relx + (width - 16) / 2, rely + (height - 16) / 2, item);
    }

    /** Whether the point is on the slot or the pixel around it. */
    public boolean contains(int x, int y) {
        return x >= relx - 1 && x < relx + width + 1 && y >= rely - 1 && y < rely + height + 1;
    }

    public boolean contains(Item item) {
        for (ItemStack s : items) if (s != null && s.getItem() == item) return true;
        return false;
    }

    /** A fluid shown as the content of a tank of its own size. */
    public static class Tank extends PositionedStack {
        protected int capacity;
        protected boolean flowingTexture;
        protected boolean amountTooltip = true;
        protected FluidDrawer.FillDirection fillDirection = FluidDrawer.FillDirection.AUTO;

        public Tank(Object object, int x, int y, boolean genPerms) {
            super(object, x, y, genPerms);
        }

        public Tank(Object object, int x, int y) {
            super(object, x, y);
        }

        public Tank(Object object, int x, int y, int width, int height, int capacity) {
            super(object, x, y, false);
            this.width = width;
            this.height = height;
            this.capacity = capacity;
        }

        public Tank setCapacity(int capacity) {
            this.capacity = capacity;
            return this;
        }

        public int getCapacity() {
            return capacity;
        }

        public Tank setFlowingTexture(boolean flowing) {
            flowingTexture = flowing;
            return this;
        }

        public boolean hasFlowingTexture() {
            return flowingTexture;
        }

        public Tank setAmountTooltip(boolean shown) {
            amountTooltip = shown;
            return this;
        }

        public boolean hasAmountTooltip() {
            return amountTooltip;
        }

        public Tank setFillDirection(FluidDrawer.FillDirection direction) {
            fillDirection = direction;
            return this;
        }

        public FluidDrawer.FillDirection getFillDirection() {
            return fillDirection;
        }

        public FluidStack getFluidStack() {
            return StackInfo.getFluid(item);
        }

        /** What was set, without the amount. */
        public List<String> mcc$ownTooltip() {
            return super.getTooltip();
        }

        @Override
        public List<String> getTooltip() {
            List<String> out = new ArrayList<>(), own = super.getTooltip();
            FluidStack fluid = amountTooltip ? getFluidStack() : null;
            if (fluid != null) out.add(EnumChatFormatting.GRAY + NEIClientUtils.translate("recipe.fluid.tank.amount", NEIClientUtils.formatFluid(fluid.amount)));
            if (own != null) out.addAll(own);
            return out;
        }

        @Override
        public void draw(int x, int y) {
            FluidStack fluid = getFluidStack();
            if (fluid == null) super.draw(x, y);
            else FluidDrawer.drawTank(relx, rely, width, height, capacity, fluid, flowingTexture, fillDirection);
        }
    }
}
