package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.ElementType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.MutableHashedLinkedMap;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Type;

/** Rules from the run-27 scan: subscribers of mods without an entry class, durability(0), tab maps, tolerant JEI callbacks, removed factories. */
class ScanGaps1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static ModFileScanData scanWithModOn(String className) {
        ModFileScanData scan = new ModFileScanData();
        scan.getAnnotations().add(new ModFileScanData.AnnotationData(Type.getType(net.neoforged.fml.common.Mod.class), ElementType.TYPE,
                Type.getObjectType(className.replace('.', '/')), null, Map.of("value", "x")));
        return scan;
    }

    @Test
    void aModWithoutAnEntryClassKeepsItsSubscribersOnItsProvidersPath() {
        assertFalse(org.kylepitcock.legacyconnector.v1_20_1.AutoSubscribers1201.everyModHasAnEntry(scanWithModOn("a.ScalaObjectMod$")));
        assertTrue(org.kylepitcock.legacyconnector.v1_20_1.AutoSubscribers1201.everyModHasAnEntry(scanWithModOn("a.Main_LcModEntry")));
    }

    @Test
    void durabilityZeroIsNotDamageableAndStacksToOne() throws Exception {
        var zero = components(MiscCompat.durability(new Item.Properties().durability(20), 0));
        assertFalse(zero.has(DataComponents.MAX_DAMAGE));
        assertFalse(zero.has(DataComponents.DAMAGE));
        assertEquals(1, zero.get(DataComponents.MAX_STACK_SIZE));
        assertEquals(30, components(MiscCompat.durability(new Item.Properties(), 30)).get(DataComponents.MAX_DAMAGE));
    }

    private static net.minecraft.core.component.DataComponentMap components(Item.Properties p) throws Exception {
        var f = Item.Properties.class.getDeclaredField("components");
        f.setAccessible(true);
        return ((net.minecraft.core.component.DataComponentMap.Builder) f.get(p)).build();
    }

    @Test
    void aTabMapGetsBackWhatTheListenersLeftInTheSets() {
        MutableHashedLinkedMap<ItemStack, CreativeModeTab.TabVisibility> map = new MutableHashedLinkedMap<>(ItemStackLinkedSet.TYPE_AND_TAG);
        map.put(new ItemStack(Items.STICK), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        var parent = new net.neoforged.neoforge.common.util.InsertableLinkedOpenCustomHashSet<ItemStack>(ItemStackLinkedSet.TYPE_AND_TAG);
        parent.add(new ItemStack(Items.STICK));
        parent.add(new ItemStack(Items.STONE));
        var search = new net.neoforged.neoforge.common.util.InsertableLinkedOpenCustomHashSet<ItemStack>(ItemStackLinkedSet.TYPE_AND_TAG);
        search.add(new ItemStack(Items.STICK));
        search.add(new ItemStack(Items.DIRT));
        TabContentsEvents.copyBack(parent, search, map);
        List<String> got = new ArrayList<>();
        for (var e : map) got.add(e.getKey().getItem() + "=" + e.getValue());
        assertEquals(List.of("minecraft:stick=PARENT_AND_SEARCH_TABS", "minecraft:stone=PARENT_TAB_ONLY", "minecraft:dirt=SEARCH_TAB_ONLY"), got);
    }

    @Test
    @SuppressWarnings("removal")
    void aSubtypeInterpreterThatThrowsMeansNoSubtype() {
        IIngredientSubtypeInterpreter<ItemStack> f = JeiCompat.tolerant((stack, context) -> {
            throw new NullPointerException("no tag");
        });
        assertEquals(IIngredientSubtypeInterpreter.NONE, f.apply(new ItemStack(Items.STICK), null));
        assertEquals(IIngredientSubtypeInterpreter.NONE, JeiCompat.<ItemStack>tolerant((s, c) -> null).apply(ItemStack.EMPTY, null));
        assertEquals("a", JeiCompat.<ItemStack>tolerant((s, c) -> "a").apply(ItemStack.EMPTY, null));
    }

    @Test
    void removedAdvancementFactoriesBuildTheirConditions() {
        var location = Round6Compat.locationInBiome(net.minecraft.world.level.biome.Biomes.PLAINS);
        assertTrue(location.biomes().isPresent());
        var located = Round6Compat.locatedAt(location);
        assertTrue(located.player().isPresent());
        assertNotNull(Round6Compat.filledBucket(null));
        assertTrue(Round6Compat.fishedItem(null, null, null).entity().isEmpty());
    }

    @Test
    void aChangedConstructorLookedUpReflectivelyAnswersTheStandIn() throws Exception {
        var c = legacyconnector.v1_20_1.Early1201.classGetDeclaredConstructor(net.minecraft.client.resources.model.ModelBakery.ModelBakerImpl.class,
                net.minecraft.client.resources.model.ModelBakery.class, java.util.function.BiFunction.class, net.minecraft.resources.ResourceLocation.class);
        assertEquals(LegacyModelBakerImpl.class, c.getDeclaringClass());
    }
}
