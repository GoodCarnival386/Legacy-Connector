package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.component.WritableBookContent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.kylepitcock.legacyconnector.core.EnchantmentWorld;

/** What a 1.12.2 mod (and a hosted 1.8.9 to 1.11.2 one) keeps in a stack's tag and the game keeps in a component is the same thing, both ways. */
class ItemData1122Test {
    private EnchantmentWorld world;

    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
        legacyconnector.v1_12_2.net.minecraft.item.Item.getItemFromBlock(legacyconnector.v1_12_2.net.minecraft.init.Blocks.CHEST); // its item, as in the game
    }

    @BeforeEach
    void enterWorld() {
        world = new EnchantmentWorld("minecraft:sharpness").join();
    }

    @AfterEach
    void leaveWorld() {
        EnchantmentWorld.leave();
    }

    /** One kind of data: a value a mod writes and the component it is, and another one the game writes and the tag it is. */
    enum Kind {
        NAME(Items.DIAMOND_SWORD, DataComponents.CUSTOM_NAME, "{display:{Name:\"Old blade\"}}", Component.literal("Old blade"),
                "{display:{Name:\"Anvil\"}}", Component.literal("Anvil")),
        LORE(Items.DIAMOND_SWORD, DataComponents.LORE, "{display:{Lore:[\"one\",\"two\"]}}", lore("one", "two"), "{display:{Lore:[\"three\"]}}", lore("three")),
        LOC_NAME(Items.DIAMOND_SWORD, DataComponents.ITEM_NAME, "{display:{LocName:\"item.a.name\"}}", Component.translatable("item.a.name"),
                "{display:{LocName:\"item.b.name\"}}", Component.translatable("item.b.name")),
        COLOUR(Items.LEATHER_CHESTPLATE, DataComponents.DYED_COLOR, "{display:{color:1193046}}", new DyedItemColor(0x123456, true),
                "{display:{color:255}}", new DyedItemColor(255, true)),
        QUILL(Items.WRITABLE_BOOK, DataComponents.WRITABLE_BOOK_CONTENT, "{pages:[\"one\",\"two\"]}", quill("one", "two"), "{pages:[\"three\"]}", quill("three")),
        REPAIR_COST(Items.DIAMOND_SWORD, DataComponents.REPAIR_COST, "{RepairCost:3}", 3, "{RepairCost:7}", 7),
        UNBREAKABLE(Items.DIAMOND_SWORD, DataComponents.UNBREAKABLE, "{Unbreakable:1b}", new Unbreakable(true), "{Unbreakable:1b}", new Unbreakable(true)),
        MODIFIERS(Items.DIAMOND_SWORD, DataComponents.ATTRIBUTE_MODIFIERS,
                "{AttributeModifiers:[" + modifier("generic.attackSpeed", "legacyconnector:modifier/00000000-0000-0001-0000-000000000002", 5, 0, 1, 2, ",Slot:\"mainhand\"") + "]}",
                modifiers(Attributes.ATTACK_SPEED, 5, AttributeModifier.Operation.ADD_VALUE, 1, 2, EquipmentSlotGroup.MAINHAND),
                "{AttributeModifiers:[" + modifier("generic.maxHealth", "legacyconnector:modifier/00000000-0000-0003-0000-000000000004", 0.5, 2, 3, 4, "") + "]}",
                modifiers(Attributes.MAX_HEALTH, 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, 3, 4, EquipmentSlotGroup.ANY)),
        POTION(Items.POTION, DataComponents.POTION_CONTENTS, "{Potion:\"minecraft:long_swiftness\",CustomPotionColor:255}",
                new PotionContents(Optional.of(Potions.LONG_SWIFTNESS), Optional.of(255), List.of()),
                "{CustomPotionEffects:[{Id:19b,Amplifier:1b,Duration:40,Ambient:0b,ShowParticles:1b}]}",
                new PotionContents(Optional.empty(), Optional.empty(), List.of(new MobEffectInstance(MobEffects.POISON, 40, 1, false, true)))),
        HEAD(Items.PLAYER_HEAD, DataComponents.PROFILE, "{SkullOwner:\"Someone\"}", new ResolvableProfile(Optional.of("Someone"), Optional.empty(), new PropertyMap()),
                "{SkullOwner:{Id:\"00000000-0000-0001-0000-000000000002\",Name:\"Other\",Properties:{textures:[{Value:\"v\",Signature:\"s\"}]}}}", profile()),
        STAR(Items.FIREWORK_STAR, DataComponents.FIREWORK_EXPLOSION, "{Explosion:{Type:1b,Colors:[I;255],Flicker:0b,Trail:0b}}", explosion(FireworkExplosion.Shape.LARGE_BALL, 255),
                "{Explosion:{Type:4b,Colors:[I;7],Flicker:0b,Trail:0b}}", explosion(FireworkExplosion.Shape.BURST, 7)),
        CHEST(Items.CHEST, DataComponents.CONTAINER, "{BlockEntityTag:{Items:[{Slot:1b,id:\"minecraft:diamond\",Count:3b,Damage:0s}]}}",
                ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.DIAMOND, 3))),
                "{BlockEntityTag:{Items:[{Slot:0b,id:\"minecraft:stick\",Count:1b,Damage:0s}]}}", ItemContainerContents.fromItems(List.of(new ItemStack(Items.STICK))));

        final Item item;
        final DataComponentType<Object> type;
        final String modTag, gameTag;
        final Object modValue, gameValue;

        @SuppressWarnings("unchecked")
        <T> Kind(Item item, DataComponentType<T> type, String modTag, T modValue, String gameTag, T gameValue) {
            this.item = item;
            this.type = (DataComponentType<Object>) type;
            this.modTag = modTag;
            this.modValue = modValue;
            this.gameTag = gameTag;
            this.gameValue = gameValue;
        }

        ItemStack stack() {
            return new ItemStack(item);
        }

        ItemStack fromMod() {
            ItemStack stack = stack();
            Stacks1122.view(stack).setTagCompound(new NBTTagCompound(tag(modTag)));
            return stack;
        }

        ItemStack fromGame() {
            ItemStack stack = stack();
            stack.set(type, gameValue);
            return stack;
        }

        Object untouched() {
            return stack().get(type);
        }
    }

    private static CompoundTag tag(String snbt) {
        try {
            return TagParser.parseTag(snbt);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new AssertionError(snbt, e);
        }
    }

    private static ItemLore lore(String... lines) {
        return new ItemLore(Arrays.stream(lines).<Component>map(Component::literal).toList());
    }

    private static WritableBookContent quill(String... pages) {
        return new WritableBookContent(Arrays.stream(pages).map(Filterable::passThrough).toList());
    }

    private static FireworkExplosion explosion(FireworkExplosion.Shape shape, int colour) {
        return new FireworkExplosion(shape, it.unimi.dsi.fastutil.ints.IntList.of(colour), it.unimi.dsi.fastutil.ints.IntList.of(), false, false);
    }

    private static String modifier(String attribute, String name, double amount, int operation, long most, long least, String more) {
        return "{AttributeName:\"" + attribute + "\",Name:\"" + name + "\",Amount:" + amount + "d,Operation:" + operation + ",UUIDMost:" + most + "L,UUIDLeast:" + least + "L" + more + "}";
    }

    private static ItemAttributeModifiers modifiers(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation, long most, long least, EquipmentSlotGroup slot) {
        var id = ResourceLocation.fromNamespaceAndPath("legacyconnector", "modifier/" + new UUID(most, least));
        return new ItemAttributeModifiers(List.of(new ItemAttributeModifiers.Entry(attribute, new AttributeModifier(id, amount, operation), slot)), true);
    }

    private static ResolvableProfile profile() {
        var properties = new PropertyMap();
        properties.put("textures", new Property("textures", "v", "s"));
        return new ResolvableProfile(Optional.of("Other"), Optional.of(new UUID(1, 2)), properties);
    }

    private static CompoundTag shown(ItemStack stack) {
        NBTTagCompound now = Stacks1122.view(stack).getTagCompound();
        return now == null ? new CompoundTag() : now.mcc$modern();
    }

    /** A mod's edit of the view's tag, flushed as at the end of its call. */
    private static void write(ItemStack stack, String key, int value) {
        var view = Stacks1122.view(stack);
        view.setTagInfo(key, new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagInt(value));
        view.mcc$commit();
    }

    private static CompoundTag with(String snbt, int other) {
        CompoundTag out = tag(snbt);
        out.putInt("other", other);
        return out;
    }

    private static legacyconnector.v1_12_2.net.minecraft.item.ItemStack legacy(Kind kind, String snbt) {
        var out = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(Stacks1122.fromModern(kind.stack()).getItem(), 1, Stacks1122.fromModern(kind.stack()).getMetadata());
        out.setTagCompound(new NBTTagCompound(tag(snbt)));
        return out;
    }

    // ------------------------------------------------------------------ the live view

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aTagTheModAssignsIsTheComponent(Kind kind) {
        ItemStack stack = kind.fromMod();
        assertEquals(kind.modValue, stack.get(kind.type));
        assertEquals(tag(kind.modTag), shown(stack));
        ItemStack games = kind.stack();
        games.set(kind.type, kind.modValue);
        assertEquals(games.getComponentsPatch(), stack.getComponentsPatch(), "the same item as the game's own");
    }

    /** {@code stack.setTagCompound(new NBTTagCompound()); stack.getTagCompound().setTag(...)}, with the changes written back in between. */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void anEmptyTagTheModSetsIsThereToWriteTo(Kind kind) {
        ItemStack stack = kind.stack();
        var view = Stacks1122.view(stack);
        NBTTagCompound mine = new NBTTagCompound();
        view.setTagCompound(mine);
        assertSame(mine, view.getTagCompound());
        view.mcc$commit();
        assertSame(mine, view.getTagCompound());
        for (String key : tag(kind.modTag).getAllKeys()) mine.setTag(key, new NBTTagCompound(tag(kind.modTag)).getTag(key));
        view.mcc$commit();
        assertEquals(kind.modValue, stack.get(kind.type));
        assertSame(mine, view.getTagCompound());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void whatTheGameWroteIsInTheTag(Kind kind) {
        assertEquals(tag(kind.gameTag), shown(kind.fromGame()));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aNewerValueOfTheGameBeatsTheModsOwn(Kind kind) {
        ItemStack stack = kind.fromMod();
        write(stack, "other", 1);
        stack.set(kind.type, kind.gameValue);
        assertEquals(with(kind.gameTag, 1), shown(stack));
        write(stack, "other", 2);
        assertEquals(kind.gameValue, stack.get(kind.type), "another key written");
        assertEquals(with(kind.gameTag, 2), shown(stack));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aTagHeldFromBeforeDoesNotUndoTheGame(Kind kind) {
        ItemStack stack = kind.fromMod();
        var view = Stacks1122.view(stack);
        NBTTagCompound held = view.getTagCompound();
        stack.set(kind.type, kind.gameValue);
        held.setInteger("other", 2);
        view.mcc$commit();
        assertEquals(kind.gameValue, stack.get(kind.type));
        assertEquals(2, stack.get(DataComponents.CUSTOM_DATA).copyTag().getInt("other"));
        assertEquals(with(kind.gameTag, 2), shown(stack));
        assertSame(held, view.getTagCompound());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void whatTheModRemovesIsGone(Kind kind) {
        ItemStack stack = kind.fromGame();
        write(stack, "other", 1);
        var view = Stacks1122.view(stack);
        for (String key : tag(kind.gameTag).getAllKeys()) view.getTagCompound().removeTag(key);
        view.mcc$commit();
        assertEquals(kind.untouched(), stack.get(kind.type));
        assertEquals(tag("{other:1}"), shown(stack));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aStackWithoutATagHasNone(Kind kind) {
        ItemStack stack = kind.fromGame();
        var view = Stacks1122.view(stack);
        view.getTagCompound();
        view.setTagCompound(null);
        assertTrue(ItemStack.isSameItemSameComponents(kind.stack(), stack), () -> stack.getComponentsPatch().toString());
        assertFalse(view.hasTagCompound());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void whatTheGameRemovesStaysGone(Kind kind) {
        ItemStack stack = kind.fromMod();
        write(stack, "other", 1);
        stack.remove(kind.type);
        assertEquals(tag("{other:1}"), shown(stack));
        write(stack, "other", 2);
        assertNull(stack.get(kind.type));
    }

    /** Stacks saved before the layer turned the key into a component have it in their custom data. */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void aKeyInTheSavedDataBecomesTheComponent(Kind kind) {
        ItemStack stack = kind.stack();
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag(kind.modTag)));
        assertEquals(tag(kind.modTag), shown(stack));
        write(stack, "other", 1);
        assertEquals(kind.modValue, stack.get(kind.type));
        assertEquals(tag("{other:1}"), stack.get(DataComponents.CUSTOM_DATA).copyTag());
    }

    // ------------------------------------------------------------------ the converted copy

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aCopyIsTheSameBothWays(Kind kind) {
        ItemStack made = Stacks1122.toModern(legacy(kind, kind.modTag)), games = kind.stack();
        games.set(kind.type, kind.modValue);
        assertEquals(games.getComponentsPatch(), made.getComponentsPatch());
        var copy = Stacks1122.fromModern(kind.fromGame());
        assertEquals(tag(kind.gameTag), copy.getTagCompound().mcc$modern());
        assertEquals(kind.fromGame().getComponentsPatch(), Stacks1122.toModern(copy).getComponentsPatch());
        assertEquals(kind.fromGame().getComponentsPatch(), Stacks1122.toModern(copy.copy()).getComponentsPatch(), "a legacy copy of it");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aCopyChangedByTheModIsWhatTheModMadeOfIt(Kind kind) {
        var copy = Stacks1122.fromModern(kind.fromGame());
        copy.setTagCompound(new NBTTagCompound(tag(kind.modTag)));
        assertEquals(kind.modValue, Stacks1122.toModern(copy).get(kind.type));
        copy = Stacks1122.fromModern(kind.fromGame());
        copy.setTagCompound(null);
        assertTrue(ItemStack.isSameItemSameComponents(kind.stack(), Stacks1122.toModern(copy)));
    }

    // ------------------------------------------------------------------ what one side cannot say

    @Test
    void aStyledNameTheOldTextCannotSayStaysOnTheStack() {
        Component styled = Component.literal("Rune").withStyle(Style.EMPTY.withFont(ResourceLocation.withDefaultNamespace("alt")).withColor(0x123456));
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        stack.set(DataComponents.CUSTOM_NAME, styled);
        write(stack, "other", 1);
        assertEquals(styled, stack.get(DataComponents.CUSTOM_NAME));
        assertEquals(styled, Stacks1122.toModern(Stacks1122.fromModern(stack)).get(DataComponents.CUSTOM_NAME));
    }

    @Test
    void formattingCodesReadBackAsTheyWereWritten() {
        for (String text : List.of("\u00a7cRed \u00a7lbold", "\u00a7r\u00a7cRed", "\u00a7c\u00a7cRed", "plain")) {
            ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
            Stacks1122.view(stack).setStackDisplayName(text);
            assertEquals(text, shown(stack).getCompound("display").getString("Name"));
            assertNull(stack.get(DataComponents.CUSTOM_DATA), text);
            stack.remove(DataComponents.CUSTOM_NAME);
            assertFalse(Stacks1122.view(stack).hasDisplayName(), text);
        }
    }

    @Test
    void theModsOwnKeysBesideVanillasStay() {
        String own = "{display:{Name:\"n\",glow:1b},BlockEntityTag:{energy:5,Items:[{Slot:0b,id:\"minecraft:stick\",Count:1b,Damage:0s}]}}";
        ItemStack stack = new ItemStack(Items.CHEST);
        Stacks1122.view(stack).setTagCompound(new NBTTagCompound(tag(own)));
        assertEquals(tag(own), shown(stack));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("m"));
        write(stack, "other", 1);
        assertEquals(tag("{display:{Name:\"m\",glow:1b},BlockEntityTag:{energy:5,Items:[{Slot:0b,id:\"minecraft:stick\",Count:1b,Damage:0s}]},other:1}"), shown(stack));
    }

    @Test
    void modifiersOfUnknownAttributesAndTheirNamesStay() {
        String own = "{AttributeModifiers:[" + modifier("generic.attackDamage", "Weapon modifier", 9, 0, 1, 2, "") + "," + modifier("mod.magic", "Magic", 2, 0, 3, 4, "") + "]}";
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        Stacks1122.view(stack).setTagCompound(new NBTTagCompound(tag(own)));
        assertEquals(modifiers(Attributes.ATTACK_DAMAGE, 9, AttributeModifier.Operation.ADD_VALUE, 1, 2, EquipmentSlotGroup.ANY), stack.get(DataComponents.ATTRIBUTE_MODIFIERS));
        assertEquals(tag(own), shown(stack.copy()));
    }

    @Test
    void anUnknownPotionStaysInTheTag() {
        String own = "{Potion:\"somemod:gone\"}";
        ItemStack stack = new ItemStack(Items.POTION);
        Stacks1122.view(stack).setTagCompound(new NBTTagCompound(tag(own)));
        assertEquals(tag(own), shown(stack.copy()));
    }

    @Test
    void anUnbreakableToolTakesNoDamageAndKeepsWhatItHad() {
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        stack.setDamageValue(5);
        write(stack, "Unbreakable", 1);
        var view = Stacks1122.view(stack);
        assertFalse(view.isItemStackDamageable());
        assertEquals(5, view.getItemDamage());
        assertEquals(5, Stacks1122.fromModern(stack).getItemDamage());
        assertEquals(5, Stacks1122.toModern(Stacks1122.fromModern(stack)).getDamageValue());
    }

    /** An item 1.12.2 never had: the copy of its components legacy code can carry around is not the item's data. */
    @Test
    void writingToALaterItemLeavesNoCopyOfItsComponents() {
        ItemStack stack = new ItemStack(Items.NETHERITE_SWORD);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("n"));
        for (int i = 1; i < 4; i++) {
            write(stack, "other", i);
            assertEquals(tag("{other:" + i + "}"), stack.get(DataComponents.CUSTOM_DATA).copyTag());
            stack = stack.copy();
        }
        assertEquals(stack.getComponentsPatch(), Stacks1122.toModern(Stacks1122.fromModern(stack)).getComponentsPatch());
    }

    // ------------------------------------------------------------------ hidden tooltip parts, adventure mode

    @Test
    void hideFlagsAreTheTooltipFlagsOfTheComponents() {
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        Stacks1122.view(stack).setTagCompound(new NBTTagCompound(tag("{Unbreakable:1b,HideFlags:38}"))); // modifiers, unbreakable, other
        assertEquals(new Unbreakable(false), stack.get(DataComponents.UNBREAKABLE));
        assertFalse(stack.get(DataComponents.ATTRIBUTE_MODIFIERS).showInTooltip());
        assertTrue(stack.has(DataComponents.HIDE_ADDITIONAL_TOOLTIP));
        assertEquals(tag("{Unbreakable:1b,HideFlags:38}"), shown(stack), "the item's own modifiers are not the stack's");
        var view = Stacks1122.view(stack);
        view.getTagCompound().removeTag("HideFlags");
        view.mcc$commit();
        assertEquals(new Unbreakable(true), stack.get(DataComponents.UNBREAKABLE));
        view.setTagCompound(null);
        assertTrue(stack.getComponentsPatch().isEmpty(), () -> stack.getComponentsPatch().toString());
    }

    @Test
    void whatTheGameHidesIsInTheFlags() {
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        stack.set(DataComponents.UNBREAKABLE, new Unbreakable(false));
        assertEquals(tag("{Unbreakable:1b,HideFlags:4}"), shown(stack));
        assertEquals(stack.getComponentsPatch(), Stacks1122.toModern(Stacks1122.fromModern(stack)).getComponentsPatch());
    }

    @Test
    void aFlagWrittenBeforeWhatItHidesIsKeptForIt() {
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        write(stack, "HideFlags", 1);
        assertEquals(tag("{HideFlags:1}"), shown(stack));
        world.enchant(stack, DataComponents.ENCHANTMENTS, "minecraft:sharpness", 2);
        write(stack, "other", 1);
        assertEquals(stack.get(DataComponents.ENCHANTMENTS).withTooltip(false), stack.get(DataComponents.ENCHANTMENTS));
        assertEquals(1, shown(stack).getInt("HideFlags"));
        assertEquals(2, world.level(stack, DataComponents.ENCHANTMENTS, "minecraft:sharpness"));
    }

    @Test
    void enchantmentsAndTheFlagHidingThemInOneTag() {
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        Stacks1122.view(stack).setTagCompound(new NBTTagCompound(tag("{ench:[{id:16s,lvl:2s}],HideFlags:1}")));
        assertEquals(2, world.level(stack, DataComponents.ENCHANTMENTS, "minecraft:sharpness"));
        assertEquals(stack.get(DataComponents.ENCHANTMENTS).withTooltip(false), stack.get(DataComponents.ENCHANTMENTS));
        assertEquals(tag("{ench:[{id:16s,lvl:2s}],HideFlags:1}"), shown(stack));
        assertEquals(stack.getComponentsPatch(), Stacks1122.toModern(Stacks1122.fromModern(stack)).getComponentsPatch());
    }

    @Test
    void theBlocksAdventureModeAllowsAreTheComponents() {
        String own = "{CanDestroy:[\"minecraft:dirt\"],CanPlaceOn:[\"minecraft:obsidian\",\"somemod:gone\"]}";
        ItemStack stack = new ItemStack(Items.DIAMOND_PICKAXE);
        Stacks1122.view(stack).setTagCompound(new NBTTagCompound(tag(own)));
        assertTrue(stack.has(DataComponents.CAN_BREAK));
        assertTrue(stack.has(DataComponents.CAN_PLACE_ON));
        assertEquals(tag(own), shown(stack.copy()));
        ItemStack games = new ItemStack(Items.DIAMOND_PICKAXE);
        games.set(DataComponents.CAN_BREAK, new net.minecraft.world.item.AdventureModePredicate(
                List.of(net.minecraft.advancements.critereon.BlockPredicate.Builder.block().of(net.minecraft.world.level.block.Blocks.OBSIDIAN).build()), true));
        assertEquals(tag("{CanDestroy:[\"minecraft:obsidian\"]}"), shown(games));
        var view = Stacks1122.view(stack);
        view.setTagCompound(null);
        assertTrue(stack.getComponentsPatch().isEmpty());
    }

    @Test
    void aRocketsFlightAndExplosionsAreItsTag() {
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
        Stacks1122.view(stack).setTagCompound(new NBTTagCompound(tag("{Fireworks:{Flight:2b,Explosions:[{Type:1b,Colors:[I;255]}]}}")));
        assertEquals(new Fireworks(2, List.of(explosion(FireworkExplosion.Shape.LARGE_BALL, 255))), stack.get(DataComponents.FIREWORKS));
        assertEquals(tag("{Fireworks:{Flight:2b,Explosions:[{Type:1b,Colors:[I;255]}]}}"), shown(stack.copy()));
        stack.set(DataComponents.FIREWORKS, new Fireworks(3, List.of()));
        assertEquals(tag("{Fireworks:{Flight:3b,Explosions:[]}}"), shown(stack));
    }
}
