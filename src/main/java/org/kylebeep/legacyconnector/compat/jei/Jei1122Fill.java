package org.kylebeep.legacyconnector.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.transfer.IRecipeTransferError;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Host.Recipe;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Transfer.Basic;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Transfer.Entry;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Transfer.Handler;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Transfer.Info;
import org.kylebeep.legacyconnector.v1_12_2.gui.LegacyMenu1122;

/**
 * {@link Jei1122Transfer} on the modern JEI: a basic registration (slot ranges) and a legacy {@code IRecipeTransferInfo} are handed to its own
 * basic transfer; a plugin's own {@code IRecipeTransferHandler} runs against a legacy recipe layout rebuilt from the shown recipe.
 */
final class Jei1122Fill {
    private static final org.slf4j.Logger LOG = Jei1122Host.LOG;

    private Jei1122Fill() {}

    /** The modern error for a legacy one (what the modern JEI shows on the plus button). */
    static mezz.jei.api.recipe.transfer.IRecipeTransferError modern(mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper helper, IRecipeTransferError legacy) {
        if (legacy == null) return null;
        if (legacy.getType() == IRecipeTransferError.Type.INTERNAL) return helper.createInternalError();
        return helper.createUserErrorWithTooltip(Component.literal(Jei1122Transfer.message(legacy)));
    }

    static void register(IRecipeTransferRegistration registration, List<Entry> entries, Function<String, Jei1122Bridge.Category> categoryOf) {
        if (entries.isEmpty()) return;
        var helper = registration.getTransferHelper();
        java.util.Set<String> done = new java.util.HashSet<>();
        for (Entry first : entries) {
            String uid = first.uid();
            if (!done.add(uid)) continue;
            var category = categoryOf.apply(uid);
            if (category == null) {
                LOG.debug("1.12.2 JEI transfer for {}: not a bridged category (the vanilla ones keep their own transfer)", uid);
                continue;
            }
            List<Entry> mine = new ArrayList<>();
            for (Entry e : entries) if (e.uid().equals(uid)) mine.add(e);
            try {
                registration.addRecipeTransferHandler(new Dispatcher(helper, category, mine), category.type);
            } catch (RuntimeException e) {
                LOG.debug("JEI refused the 1.12.2 transfer handler of {}: {}", uid, e.toString());
            }
        }
    }

    /** One modern handler per bridged category: the first legacy registration that fits the open container does the work. */
    private static final class Dispatcher implements mezz.jei.api.recipe.transfer.IRecipeTransferHandler<LegacyMenu1122, Recipe> {
        private final mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper helper;
        private final Jei1122Bridge.Category category;
        private final List<Entry> entries;
        private final java.util.Map<Entry, mezz.jei.api.recipe.transfer.IRecipeTransferHandler<LegacyMenu1122, Recipe>> basic = new java.util.IdentityHashMap<>();

        Dispatcher(mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper helper, Jei1122Bridge.Category category, List<Entry> entries) {
            this.helper = helper;
            this.category = category;
            this.entries = entries;
            for (Entry e : entries) {
                if (e instanceof Basic b) basic.put(e, helper.createUnregisteredRecipeTransferHandler(new BasicInfo(category, b)));
                else if (e instanceof Info i) basic.put(e, helper.createUnregisteredRecipeTransferHandler(adapt(category, i.info())));
                else if (e instanceof Handler h && h.handler() instanceof legacyconnector.v1_12_2.mezz.jei.transfer.BasicRecipeTransferHandler<?> bh) {
                    basic.put(e, helper.createUnregisteredRecipeTransferHandler(adapt(category, bh.info())));
                }
            }
        }

        @Override
        public Class<? extends LegacyMenu1122> getContainerClass() {
            return LegacyMenu1122.class;
        }

        @Override
        public Optional<MenuType<LegacyMenu1122>> getMenuType() {
            return Optional.empty();
        }

        @Override
        public RecipeType<Recipe> getRecipeType() {
            return category.type;
        }

        @Override
        public mezz.jei.api.recipe.transfer.IRecipeTransferError transferRecipe(LegacyMenu1122 menu, Recipe recipe, IRecipeSlotsView slots, Player player,
                boolean maxTransfer, boolean doTransfer) {
            var container = menu.legacy();
            for (Entry e : entries) {
                try {
                    if (!Jei1122Transfer.accepts(e, container)) continue;
                    var modern = basic.get(e);
                    if (modern != null) return modern.transferRecipe(menu, recipe, slots, player, maxTransfer, doTransfer);
                    return modern(helper, Jei1122Transfer.run(((Handler) e).handler(), menu, recipe, player, maxTransfer, doTransfer));
                } catch (RuntimeException | LinkageError ex) {
                    LOG.debug("1.12.2 JEI transfer of {} failed: {}", e.uid(), ex.toString());
                    return helper.createInternalError();
                }
            }
            return helper.createInternalError();
        }
    }

    /** A slot-range registration as the modern JEI's recipe transfer info. */
    private record BasicInfo(Jei1122Bridge.Category category, Basic basic) implements mezz.jei.api.recipe.transfer.IRecipeTransferInfo<LegacyMenu1122, Recipe> {
        @Override
        public Class<? extends LegacyMenu1122> getContainerClass() {
            return LegacyMenu1122.class;
        }

        @Override
        public Optional<MenuType<LegacyMenu1122>> getMenuType() {
            return Optional.empty();
        }

        @Override
        public RecipeType<Recipe> getRecipeType() {
            return category.type;
        }

        @Override
        public boolean canHandle(LegacyMenu1122 menu, Recipe recipe) {
            return basic.containerClass().isInstance(menu.legacy());
        }

        @Override
        public List<Slot> getRecipeSlots(LegacyMenu1122 menu, Recipe recipe) {
            return Jei1122Transfer.range(menu, basic.recipeStart(), basic.recipeCount());
        }

        @Override
        public List<Slot> getInventorySlots(LegacyMenu1122 menu, Recipe recipe) {
            return Jei1122Transfer.range(menu, basic.inventoryStart(), basic.inventoryCount());
        }
    }

    /** A legacy IRecipeTransferInfo (slot lists the mod computes from its container) as the modern one. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static mezz.jei.api.recipe.transfer.IRecipeTransferInfo<LegacyMenu1122, Recipe> adapt(Jei1122Bridge.Category category, IRecipeTransferInfo info) {
        return new mezz.jei.api.recipe.transfer.IRecipeTransferInfo<>() {
            @Override
            public Class<? extends LegacyMenu1122> getContainerClass() {
                return LegacyMenu1122.class;
            }

            @Override
            public Optional<MenuType<LegacyMenu1122>> getMenuType() {
                return Optional.empty();
            }

            @Override
            public RecipeType<Recipe> getRecipeType() {
                return category.type;
            }

            @Override
            public boolean canHandle(LegacyMenu1122 menu, Recipe recipe) {
                return info.getContainerClass().isInstance(menu.legacy()) && info.canHandle(menu.legacy());
            }

            @Override
            public List<Slot> getRecipeSlots(LegacyMenu1122 menu, Recipe recipe) {
                return Jei1122Transfer.slots(menu, info.getRecipeSlots(menu.legacy()));
            }

            @Override
            public List<Slot> getInventorySlots(LegacyMenu1122 menu, Recipe recipe) {
                return Jei1122Transfer.slots(menu, info.getInventorySlots(menu.legacy()));
            }

            @Override
            public boolean requireCompleteSets(LegacyMenu1122 menu, Recipe recipe) {
                return info.requireCompleteSets();
            }
        };
    }
}
