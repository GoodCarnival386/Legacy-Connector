package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.mezz.jei.api.gui.IDrawable;
import legacyconnector.v1_12_2.mezz.jei.api.gui.IGlobalGuiHandler;
import legacyconnector.v1_12_2.mezz.jei.api.gui.IRecipeLayout;
import legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredients;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeCategory;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeRegistryPlugin;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IRecipeWrapper;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What JEI and EMI both ask of the 1.12.2 plugins' host, asked without either. */
public class Jei1122HostTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        game();
    }

    public static void game() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** Three planks or logs in, the matching sticks or apples out, as a wrapper that folds two recipes into one page. */
    public static final class Folded implements IRecipeWrapper {
        @Override
        public void getIngredients(IIngredients ingredients) {
            ingredients.setInputLists(ItemStack.class, List.of(List.of(new ItemStack(Items.STICK), new ItemStack(Items.APPLE))));
            ingredients.setOutputLists(ItemStack.class, List.of(List.of(new ItemStack(Items.COAL), new ItemStack(Items.DIAMOND))));
        }
    }

    public static final class Category implements IRecipeCategory<IRecipeWrapper> {
        @Override
        public String getUid() {
            return "mod.folded";
        }

        @Override
        public String getTitle() {
            return "Folded";
        }

        @Override
        public IDrawable getBackground() {
            return null;
        }

        @Override
        public void setRecipe(IRecipeLayout layout, IRecipeWrapper wrapper, IIngredients ingredients) {
            layout.getItemStacks().init(0, true, 4, 5);
            layout.getItemStacks().init(1, false, 60, 5);
            layout.getItemStacks().set(ingredients);
        }
    }

    public static final class Host extends Jei1122Host {
        @Override
        protected Page page(IRecipeCategory<IRecipeWrapper> legacy, String namespace, String path, String uid) {
            return new Page(legacy, uid);
        }

        @Override
        protected Layout drawable(Page page, Recipe recipe, IFocus<?> focus) {
            throw new UnsupportedOperationException();
        }

        public Page folded() {
            return page(new Category(), "mod", "folded", "mod.folded");
        }
    }

    @Test
    void aRecipeIsFoundByWhatItsWrapperSays() {
        var page = new Host().folded();
        var parts = Jei1122Host.partsOf(new Jei1122Host.Recipe(new Folded(), page));
        assertEquals(1, parts.in().size());
        assertEquals(List.of(net.minecraft.world.item.Items.STICK, net.minecraft.world.item.Items.APPLE),
                parts.in().get(0).stream().map(o -> ((net.minecraft.world.item.ItemStack) o).getItem()).toList());
        assertSame(net.minecraft.world.item.Items.DIAMOND, ((net.minecraft.world.item.ItemStack) parts.made().get(0).get(1)).getItem());
    }

    @Test
    void aWrapperThatThrowsHasNoPartsInsteadOfStoppingTheOthers() {
        IRecipeWrapper broken = new IRecipeWrapper() {
            @Override
            public void getIngredients(IIngredients ingredients) {
                throw new IllegalStateException("broken");
            }
        };
        var parts = Jei1122Host.partsOf(new Jei1122Host.Recipe(broken, new Host().folded()));
        assertTrue(parts.in().isEmpty() && parts.made().isEmpty());
    }

    @Test
    void hiddenRecipesAreNotShown() {
        var page = new Host().folded();
        var kept = new Jei1122Host.Recipe(new Folded(), page);
        var hidden = new Jei1122Host.Recipe(new Folded(), page);
        page.recipes.add(kept);
        page.recipes.add(hidden);
        page.hidden.add(hidden.wrapper());
        assertEquals(List.of(kept), page.shown());
    }

    @Test
    void registryPluginsListTheirRecipesAndABrokenOneIsPassedOver() {
        var host = new Host();
        var wrapper = new Folded();
        host.registry.registryPlugins.add(plugin(null));
        host.registry.registryPlugins.add(plugin(wrapper));
        var page = host.folded();
        var found = host.pluginRecipes(page);
        assertEquals(1, found.size());
        assertSame(wrapper, found.get(0).wrapper());
        assertSame(page, found.get(0).category());
    }

    @SuppressWarnings("unchecked")
    private static IRecipeRegistryPlugin plugin(IRecipeWrapper listed) {
        return new IRecipeRegistryPlugin() {
            @Override
            public <V> List<String> getRecipeCategoryUids(IFocus<V> focus) {
                return List.of();
            }

            @Override
            public <T extends IRecipeWrapper, V> List<T> getRecipeWrappers(IRecipeCategory<T> category, IFocus<V> focus) {
                return List.of();
            }

            @Override
            public <T extends IRecipeWrapper> List<T> getRecipeWrappers(IRecipeCategory<T> category) {
                if (listed == null) throw new IllegalStateException("broken");
                return List.of((T) listed);
            }
        };
    }

    @Test
    void globalHandlersKeepTheirAreasClearAndNameWhatIsUnderTheMouse() {
        var host = new Host();
        var stick = new ItemStack(Items.STICK);
        host.registry.globalHandlers.add(new IGlobalGuiHandler() {
            @Override
            public java.util.Collection<java.awt.Rectangle> getGuiExtraAreas() {
                return List.of(new java.awt.Rectangle(1, 2, 3, 4));
            }

            @Override
            public Object getIngredientUnderMouse(int mouseX, int mouseY) {
                return mouseX == 7 ? stick : null;
            }
        });
        assertEquals(List.of(new java.awt.Rectangle(1, 2, 3, 4)), host.globalAreas());
        assertSame(stick, host.ingredientAt(null, 7, 0));
        assertNull(host.ingredientAt(null, 8, 0));
        assertNull(host.placeOf(null));
    }

    /** The placeholder of a fluid whose real stacks carry a tag: filling a bucket with it is no use of its own, making something of it is. */
    @Test
    void aPlaceholderFluidCountsOnlyWhenARecipeReallyUsesIt() {
        var water = new FluidStack(Fluids.WATER, 1000);
        Object bucket = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET);
        Object stick = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
        assertTrue(Jei1122Host.usesPlain(new Jei1122Host.Parts(List.of(List.of((Object) water)), List.of(List.of(stick))), water));
        assertFalse(Jei1122Host.usesPlain(new Jei1122Host.Parts(List.of(List.of(bucket)), List.of(List.of(stick))), water));
        var lava = new FluidStack(Fluids.LAVA, 1000);
        assertFalse(Jei1122Host.usesPlain(new Jei1122Host.Parts(List.of(List.of((Object) lava)), List.of(List.of(stick))), water));
    }

    @Test
    void anAnvilRecipeKeepsItsThreeLists() {
        var modern = VanillaRecipes.modern(new VanillaRecipes.Anvil(new ItemStack(Items.STICK), List.of(new ItemStack(Items.COAL)), List.of(new ItemStack(Items.DIAMOND))), null, 0);
        assertSame(net.minecraft.world.item.Items.STICK, modern.first().get(0).getItem());
        assertSame(net.minecraft.world.item.Items.COAL, modern.second().get(0).getItem());
        assertSame(net.minecraft.world.item.Items.DIAMOND, modern.made().get(0).getItem());
        assertNull(VanillaRecipes.modern("not a recipe", null, 0));
    }

}
