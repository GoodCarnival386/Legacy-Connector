package legacyconnector.v1_12_2.net.minecraft.creativetab;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;

/** A creative tab: its label, icon and (for the search/vanilla tabs) nothing else; the bridge builds the modern tab from these. */
public class CreativeTabs {
    /** The tabs in creation order (1.12.2's CREATIVE_TAB_ARRAY, read through {@link #mcc$get$CREATIVE_TAB_ARRAY}). */
    public static final java.util.List<CreativeTabs> mcc$TABS = new java.util.ArrayList<>();
    /** Phantom field: reads are redirected to {@code mcc$get$CREATIVE_TAB_ARRAY} (a snapshot of the tabs as 1.12's array). */
    @Deprecated
    public static CreativeTabs[] CREATIVE_TAB_ARRAY;
    // in 1.12.2's order, whose places are their numbers
    public static final CreativeTabs BUILDING_BLOCKS = new CreativeTabs("buildingBlocks", () -> new ItemStack(org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.gamesItem("brick_block")));
    public static final CreativeTabs DECORATIONS = new CreativeTabs("decorations", () -> new ItemStack(org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.gamesItem("double_plant"), 1, 5));
    public static final CreativeTabs REDSTONE = new CreativeTabs("redstone", () -> new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.REDSTONE));
    public static final CreativeTabs TRANSPORTATION = new CreativeTabs("transportation", () -> new ItemStack(org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.gamesItem("golden_rail")));
    /** The saved hotbars tab and (last) the survival inventory tab: the modern game's own, nothing is listed in them. */
    public static final CreativeTabs HOTBAR = new CreativeTabs("hotbar", () -> new ItemStack(org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.gamesItem("bookshelf")));
    public static final CreativeTabs SEARCH = new CreativeTabs("search", () -> new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.COMPASS)).setBackgroundImageName("item_search.png");
    public static final CreativeTabs MISC = new CreativeTabs("misc", () -> new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.LAVA_BUCKET));
    public static final CreativeTabs FOOD = new CreativeTabs("food", () -> new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.APPLE));
    public static final CreativeTabs TOOLS = new CreativeTabs("tools", () -> new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.IRON_AXE));
    public static final CreativeTabs COMBAT = new CreativeTabs("combat", () -> new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.GOLDEN_SWORD));
    public static final CreativeTabs BREWING = new CreativeTabs("brewing", () -> legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.addPotionToItemStack(new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.POTIONITEM),
            legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.WATER));
    public static final CreativeTabs INVENTORY = new CreativeTabs("inventory", () -> new ItemStack(org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.gamesItem("chest"))).setBackgroundImageName("inventory.png").setNoScrollbar().setNoTitle();
    public static final CreativeTabs MATERIALS = MISC;

    private final int index;
    private final String tabLabel;
    private String backgroundTexture = "items.png";

    /** The icon of the game's own tabs. */
    private java.util.function.Supplier<ItemStack> mcc$icon;

    private CreativeTabs(String label, java.util.function.Supplier<ItemStack> icon) {
        this(label);
        this.mcc$icon = icon;
    }

    public CreativeTabs(String label) {
        this.tabLabel = label;
        synchronized (mcc$TABS) {
            this.index = mcc$TABS.size();
            mcc$TABS.add(this);
        }
    }

    /** Forge's form: tabs are appended in creation order here, so the index is always the next free one. */
    public CreativeTabs(int index, String label) {
        this(label);
    }

    /** The index the next tab gets. */
    public static int getNextID() {
        synchronized (mcc$TABS) {
            return mcc$TABS.size();
        }
    }

    public int getTabIndex() {
        return index;
    }

    public String getTabLabel() {
        return tabLabel;
    }

    /** The older name of {@link #getTranslationKey} (the same method, func_78024_c): an override of either one is the title key. */
    public String getTranslatedTabLabel() {
        return getTranslationKey();
    }

    /** Icon item: mods override one of these. */
    public ItemStack getTabIconItem() {
        return mcc$icon == null ? ItemStack.EMPTY : mcc$icon.get();
    }

    public ItemStack getIconItemStack() {
        ItemStack icon = createIcon();
        int damage = getIconItemDamage();
        if (damage != 0 && icon != null && !icon.isEmpty() && icon.mcc$rawDamage() == 0) {
            icon = icon.copy();
            icon.setItemDamage(damage);
        }
        return icon;
    }

    /** 1.8 to 1.10: the icon's metadata, next to the tab's icon item. */
    public int getIconItemDamage() {
        return 0;
    }

    /** 1.8 to 1.10: a book of the highest level of every enchantment of the given types. */
    public void addEnchantmentBooksToList(java.util.List<ItemStack> items, legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType... types) {
        if (types == null) return;
        for (var enchantment : legacyconnector.v1_12_2.net.minecraft.enchantment.Enchantment.REGISTRY) {
            if (enchantment == null || enchantment.type == null || !java.util.Arrays.asList(types).contains(enchantment.type)) continue;
            items.add(legacyconnector.v1_12_2.net.minecraft.item.ItemEnchantedBook.getEnchantedItemStack(
                    new legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentData(enchantment, enchantment.getMaxLevel())));
        }
    }

    /** Forge 14.23.5.2800+ replaced {@link #getTabIconItem()} by this one; either may be overridden. */
    public ItemStack createIcon() {
        return getTabIconItem();
    }

    public CreativeTabs setBackgroundImageName(String name) {
        this.backgroundTexture = name;
        return this;
    }

    private boolean drawTitle = true;
    private boolean hasScrollbar = true;

    /** Hides the tab's title in the creative inventory (tabs with a title drawn into their background). */
    public CreativeTabs setNoTitle() {
        this.drawTitle = false;
        return this;
    }

    public boolean drawInForegroundOfTab() {
        return drawTitle;
    }

    public CreativeTabs setNoScrollbar() {
        this.hasScrollbar = false;
        return this;
    }

    public boolean shouldHidePlayerInventory() {
        return hasScrollbar;
    }

    public String getBackgroundImageName() {
        return backgroundTexture;
    }

    public boolean hasSearchBar() {
        return this == SEARCH;
    }

    /**
     * 1.12 asked every item for its stacks in this tab ({@code Item.getSubItems} checks the item's tabs itself): an item that never set a tab and
     * lists its stacks only when asked for a given one ({@code if (tab == MyTabs.ITEMS)}) showed there.
     */
    public void displayAllRelevantItems(NonNullList<ItemStack> items) {
        mcc$defaultDisplay(items);
    }

    /** 1.8 to 1.10's form (a plain list): a mod's override is bridged to the one above; its {@code super} call lands here, on the default listing. */
    public void displayAllRelevantItems(java.util.List<ItemStack> items) {
        NonNullList<ItemStack> target = items instanceof NonNullList<ItemStack> n ? n : NonNullList.create();
        mcc$defaultDisplay(target);
        if (target != items) items.addAll(target);
    }

    public final void mcc$defaultDisplay(NonNullList<ItemStack> items) {
        for (Item item : org.kylebeep.legacyconnector.v1_12_2.bridge.Registries1122.ITEMS.mcc$shownOrder()) {
            try {
                item.getSubItems(this, items);
            } catch (RuntimeException | LinkageError e) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Tabs").warn("Item {} failed to list its stacks", item.getRegistryName(), e);
            }
        }
    }

    // ---- area F: names of the later 1.12 mappings, enchantment types, the array view

    public static CreativeTabs[] mcc$get$CREATIVE_TAB_ARRAY() {
        synchronized (mcc$TABS) {
            return mcc$TABS.toArray(new CreativeTabs[0]);
        }
    }

    public int getIndex() {
        return getTabIndex();
    }

    /**
     * The title's translation key (func_78024_c in the later mappings, {@code "itemGroup." + label}): mods override it (Techguns prefixes
     * its mod id, {@code techguns.itemGroup.techguns}) and the creative screen showed {@code I18n.format} of it.
     */
    public String getTranslationKey() {
        return "itemGroup." + getTabLabel();
    }

    public ItemStack getIcon() {
        return getIconItemStack();
    }

    /** Null until they are asked for or set: the game's own tools and combat tabs have some. */
    private legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType[] mcc$enchantmentTypes;

    public legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType[] getRelevantEnchantmentTypes() {
        if (mcc$enchantmentTypes == null) {
            String own = this == TOOLS ? "ALL DIGGER FISHING_ROD BREAKABLE" : this == COMBAT ? "ALL ARMOR ARMOR_FEET ARMOR_HEAD ARMOR_LEGS ARMOR_CHEST BOW WEAPON WEARABLE BREAKABLE" : "";
            mcc$enchantmentTypes = own.isEmpty() ? new legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType[0]
                    : java.util.Arrays.stream(own.split(" ")).map(legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType::valueOf).toArray(legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType[]::new);
        }
        return mcc$enchantmentTypes;
    }

    public CreativeTabs setRelevantEnchantmentTypes(legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType... types) {
        this.mcc$enchantmentTypes = types == null ? new legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType[0] : types;
        return this;
    }

    public boolean hasRelevantEnchantmentType(legacyconnector.v1_12_2.net.minecraft.enchantment.EnumEnchantmentType type) {
        if (type == null) return false;
        for (var t : getRelevantEnchantmentTypes()) if (t == type) return true;
        return false;
    }

    // ---- area F: the tab's place and look in the creative screen (the modern screen lays tabs out itself)

    public int getTabPage() {
        return getTabIndex() > 11 ? (getTabIndex() - 12) / 10 + 1 : 0;
    }

    public int getColumn() {
        return getTabIndex() > 11 ? (getTabIndex() - 12) % 10 % 5 : getTabIndex() % 6;
    }

    public boolean isOnTopRow() {
        return getTabIndex() > 11 ? (getTabIndex() - 12) % 10 < 5 : getTabIndex() < 6;
    }

    public boolean isAlignedRight() {
        return getColumn() == 5 || this == HOTBAR;
    }

    public boolean hasScrollbar() {
        return hasScrollbar;
    }

    public int getSearchbarWidth() {
        return 89;
    }

    public int getLabelColor() {
        return 4210752;
    }

    public legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation getBackgroundImage() {
        return new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("textures/gui/container/creative_inventory/tab_" + getBackgroundImageName());
    }
}
