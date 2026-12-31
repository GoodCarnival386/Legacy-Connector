package org.kylebeep.legacyconnector.mixinplugin.late;

import com.mojang.serialization.Dynamic;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import legacyconnector.v1_20_1.Caps1201;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ICapabilityProvider;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.INBTSerializable;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import legacyconnector.v1_20_1.net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStackSimple;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.OldForgeStacks;
import org.kylebeep.legacyconnector.core.data.CompatComponents;
import org.kylebeep.legacyconnector.v1_20_1.migrate.HolderCompat;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ItemStackNbt;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyComponents;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MigrateContext;

/** Data as Forge 1.16.5 (2586) and 1.20.1 (3465) wrote it, through the game's own upgrade and the classes the class path gives, in a JVM of its own. */
public final class OriginalForgeItemsRun {
    private OriginalForgeItemsRun() {}

    private static PrintStream out;
    private static Counter last;

    /** A number a mod keeps in every stick. */
    static final class Counter implements ICapabilityProvider, INBTSerializable<CompoundTag> {
        int value;

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            return LazyOptional.empty();
        }

        @Override
        public CompoundTag serializeNBT() {
            CompoundTag tag = new CompoundTag();
            if (value != 0) tag.putInt("value", value);
            return tag;
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            value = tag.getInt("value");
        }
    }

    private interface Case {
        String run() throws Exception;
    }

    private static void line(String name, Case c) {
        String answer;
        try {
            answer = c.run();
        } catch (Exception | LinkageError e) {
            answer = e.toString();
            e.printStackTrace();
        }
        out.println(name + ": " + answer);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) throws Exception {
        GameForTests.boot();
        register("forge_caps", CompatComponents.FORGE_CAPS, DataComponentType.<CompoundTag>builder().persistent(CompoundTag.CODEC).build());
        register("fluid_content", LegacyComponents.FLUID_CONTENT, DataComponentType.<SimpleFluidContent>builder().persistent(SimpleFluidContent.CODEC).build());
        NeoForge.EVENT_BUS.start();
        NeoForge.EVENT_BUS.addListener((Class) AttachCapabilitiesEvent.class, (Consumer) (Consumer<AttachCapabilitiesEvent<?>>) event -> {
            if (event.getObject() instanceof ItemStack stack && stack.is(Items.STICK)) {
                event.addCapability(ResourceLocation.fromNamespaceAndPath("test", "counter"), last = new Counter());
            }
        });
        out = new PrintStream(new FileOutputStream(args[0]), true);
        line("no mod of these versions", () -> "caps " + caps(read(fixed(References.ITEM_STACK, STICK, 3465))));
        OldForgeStacks.enable();
        for (int from : new int[] {2586, 3465}) {
            line("stack " + from, () -> stack(from));
            line("player " + from, () -> player(from));
            line("entity " + from, () -> entity(from));
            line("fluid " + from, () -> fluid(from));
            line("modifier " + from, () -> modifier(from));
            line("effects " + from, () -> effects(from));
            line("item modifier " + from, () -> itemModifier(from));
        }
        line("chunk", OriginalForgeItemsRun::chunk);
        line("empty data", () -> "caps " + read(fixed(References.ITEM_STACK, "{id:\"minecraft:stick\",Count:1b,ForgeCaps:{}}", 3465)).has(CompatComponents.FORGE_CAPS.get()));
        line("nested in a mod's data", OriginalForgeItemsRun::nested);
        line("tag written again", OriginalForgeItemsRun::reused);
        line("fluid of an earlier build", OriginalForgeItemsRun::earlierFluid);
        line("full or empty", OriginalForgeItemsRun::simple);
        line("another mod's handler", OriginalForgeItemsRun::foreign);
        line("modifier doubled by an earlier build", OriginalForgeItemsRun::doubled);
        line("modifier added unasked", OriginalForgeItemsRun::unasked);
        line("modifier of worn equipment", OriginalForgeItemsRun::worn);
        System.exit(0);
    }

    private static void register(String name, DeferredHolder<DataComponentType<?>, ?> holder, DataComponentType<?> type) throws Exception {
        var types = (MappedRegistry<DataComponentType<?>>) BuiltInRegistries.DATA_COMPONENT_TYPE;
        types.unfreeze();
        Registry.register(types, ResourceLocation.fromNamespaceAndPath("legacyconnector", name), type);
        types.freeze();
        var field = DeferredHolder.class.getDeclaredField("holder");
        field.setAccessible(true);
        field.set(holder, Holder.direct(type));
    }

    private static CompoundTag fixed(com.mojang.datafixers.DSL.TypeReference type, String old, int from) throws Exception {
        return (CompoundTag) DataFixers.getDataFixer().update(type, new Dynamic<>(NbtOps.INSTANCE, (Tag) TagParser.parseTag(old)), from,
                SharedConstants.getCurrentVersion().getDataVersion().getVersion()).getValue();
    }

    private static ItemStack read(Tag stack) {
        return ItemStack.parse(MigrateContext.provider(), stack).orElseThrow();
    }

    /** What the game writes; the mixin that brings the capabilities' data into the component first is not in this JVM. */
    private static Tag write(ItemStack stack) {
        Caps1201.writeBack(stack);
        return stack.save(MigrateContext.provider());
    }

    /** What the mod's provider has after the stack was read. */
    private static int caps(ItemStack stack) {
        last = null;
        Caps1201.attach(stack);
        return last == null ? -1 : last.value;
    }

    private static final String CAPS = "ForgeCaps:{\"test:counter\":{value:7},Parent:{Items:[{Slot:0b,id:\"minecraft:stick\",Count:3b,ForgeCaps:{\"test:counter\":{value:2}}}]}}";
    private static final String STICK = "{id:\"minecraft:stick\",Count:1b,tag:{own:1}," + CAPS + "}";

    private static String stack(int from) throws Exception {
        CompoundTag now = fixed(References.ITEM_STACK, STICK, from);
        ItemStack stack = read(now);
        CompoundTag kept = stack.getOrDefault(CompatComponents.FORGE_CAPS.get(), new CompoundTag());
        ItemStack inside = ItemStackNbt.of(kept.getCompound("Parent").getList("Items", Tag.TAG_COMPOUND).getCompound(0));
        String nested = inside.getCount() + " with " + caps(inside);
        String answer = "own " + ItemStackNbt.getTag(stack).getInt("own") + " left over " + now.contains("ForgeCaps") + " read " + caps(stack) + " nested " + nested;
        ItemStack again = read(write(stack));
        answer += " again " + caps(again);
        last.value = 5;
        ItemStack changed = read(write(again));
        answer += " changed " + caps(changed);
        last.value = 0;
        ItemStack emptied = read(write(changed));
        return answer + " emptied " + caps(emptied) + " " + emptied.has(CompatComponents.FORGE_CAPS.get());
    }

    private static String player(int from) throws Exception {
        CompoundTag now = fixed(References.PLAYER, "{Inventory:[" + STICK.replaceFirst("\\{", "{Slot:3b,") + ",{Slot:4b,id:\"minecraft:shulker_box\",Count:1b,tag:{BlockEntityTag:{Items:["
                + STICK.replaceFirst("\\{", "{Slot:9b,") + "]}}}],EnderItems:[" + STICK.replaceFirst("\\{", "{Slot:1b,") + "]}", from);
        ListTag items = now.getList("Inventory", Tag.TAG_COMPOUND);
        ItemStack box = read(items.getCompound(1));
        ItemStack inBox = box.get(net.minecraft.core.component.DataComponents.CONTAINER).getStackInSlot(9);
        return "slot " + items.getCompound(0).getByte("Slot") + " " + caps(read(items.getCompound(0))) + " box " + caps(inBox)
                + " ender chest " + caps(read(now.getList("EnderItems", Tag.TAG_COMPOUND).getCompound(0)));
    }

    private static String entity(int from) throws Exception {
        CompoundTag now = fixed(References.ENTITY, "{id:\"minecraft:zombie\",HandItems:[" + STICK + ",{}],ForgeCaps:{\"test:mob\":{n:4}}}", from);
        return "held " + caps(read(now.getList("HandItems", Tag.TAG_COMPOUND).getCompound(0))) + " mob " + now.getCompound("ForgeCaps").getCompound("test:mob").getInt("n");
    }

    private static String chunk() throws Exception {
        CompoundTag now = fixed(References.CHUNK, "{DataVersion:2586,__context:{dimension:\"minecraft:overworld\"},Level:{Status:\"full\",xPos:0,zPos:0,Sections:[],Entities:[],"
                + "ForgeCaps:{\"test:chunk\":{n:6}},TileEntities:[{id:\"minecraft:chest\",x:1,y:64,z:1,Items:[" + STICK.replaceFirst("\\{", "{Slot:0b,")
                + "],ForgeCaps:{\"test:chest\":{n:8}}}]}}", 2586);
        CompoundTag chest = now.getList("block_entities", Tag.TAG_COMPOUND).getCompound(0);
        return "chunk " + now.getCompound("ForgeCaps").getCompound("test:chunk").getInt("n") + " chest " + chest.getCompound("ForgeCaps").getCompound("test:chest").getInt("n")
                + " in it " + caps(read(chest.getList("Items", Tag.TAG_COMPOUND).getCompound(0)));
    }

    /** A stack a mod wrote into its own tag: no upgrade reaches it. */
    private static String nested() throws Exception {
        ItemStack stack = ItemStackNbt.of(TagParser.parseTag(STICK));
        String answer = "read " + caps(stack);
        last.value = 5;
        CompoundTag saved = ItemStackNbt.save(stack, new CompoundTag());
        return answer + " written " + saved.getCompound("ForgeCaps").getCompound("test:counter").getInt("value") + " again " + caps(ItemStackNbt.of(saved));
    }

    private static String reused() throws Exception {
        CompoundTag tag = TagParser.parseTag(STICK);
        ItemStack stack = ItemStackNbt.of(tag);
        caps(stack);
        last.value = 0;
        ItemStackNbt.save(stack, tag);
        String answer = "read " + caps(ItemStackNbt.of(tag));
        ItemStackNbt.save(new ItemStack(Items.APPLE), tag);
        return answer + " another item " + tag.contains("ForgeCaps") + " " + ItemStackNbt.of(tag).has(CompatComponents.FORGE_CAPS.get());
    }

    private static String fluid(FluidStack f) {
        return f.isEmpty() ? "none" : BuiltInRegistries.FLUID.getKey(f.getFluid()).getPath() + " " + f.getAmount();
    }

    private static IFluidHandlerItem tank(ItemStack stack) {
        return new FluidHandlerItemStack(LegacyComponents.fluidContent(stack), stack, 1000);
    }

    private static String fluid(ItemStack stack) {
        return fluid(tank(stack).getFluidInTank(0));
    }

    private static final String TANK = "{id:\"minecraft:stick\",Count:1b,tag:{own:1,Fluid:{FluidName:\"minecraft:water\",Amount:750,Tag:{mark:3}}}}";

    private static String inTag(ItemStack stack) {
        CompoundTag tag = ItemStackNbt.getTag(stack);
        return tag == null || !tag.contains("Fluid") ? "-" : tag.getCompound("Fluid").getString("FluidName") + " " + tag.getCompound("Fluid").getInt("Amount");
    }

    private static String fluid(int from) throws Exception {
        ItemStack stack = read(fixed(References.ITEM_STACK, TANK, from));
        FluidStack held = tank(stack).getFluidInTank(0);
        String answer = "read " + fluid(held) + " mark " + (held.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA));
        answer += " drained " + fluid(tank(stack).drain(250, FluidAction.EXECUTE)) + " left " + fluid(stack) + " tag " + inTag(stack);
        ItemStack again = read(stack.save(MigrateContext.provider()));
        answer += " again " + fluid(again);
        tank(again).drain(1000, FluidAction.EXECUTE);
        ItemStack emptied = read(again.save(MigrateContext.provider()));
        answer += " emptied " + fluid(emptied) + " tag " + inTag(emptied);
        tank(emptied).fill(new FluidStack(Fluids.LAVA, 300), FluidAction.EXECUTE);
        ItemStack filled = read(emptied.save(MigrateContext.provider()));
        answer += " filled " + fluid(filled) + " tag " + inTag(filled) + " component " + filled.has(LegacyComponents.FLUID_CONTENT);
        return answer + " own " + ItemStackNbt.getTag(filled).getInt("own");
    }

    /** The old fluid was not seen by an earlier build, and the mod put another one into the item, or emptied it again. */
    private static String earlierFluid() throws Exception {
        ItemStack stack = read(fixed(References.ITEM_STACK, TANK, 3465));
        stack.set(LegacyComponents.FLUID_CONTENT, SimpleFluidContent.copyOf(new FluidStack(Fluids.LAVA, 200)));
        IFluidHandlerItem tank = tank(stack);
        String answer = "tag " + inTag(stack) + " read " + fluid(tank.getFluidInTank(0)) + " component " + stack.has(LegacyComponents.FLUID_CONTENT);
        tank.drain(200, FluidAction.EXECUTE);
        answer += " emptied " + fluid(read(stack.save(MigrateContext.provider())));
        ItemStack empty = read(fixed(References.ITEM_STACK, TANK, 3465));
        empty.set(LegacyComponents.FLUID_CONTENT, SimpleFluidContent.EMPTY);
        return answer + " saved as empty " + fluid(empty) + " tag " + inTag(empty);
    }

    private static String simple() throws Exception {
        ItemStack stack = read(fixed(References.ITEM_STACK, TANK, 3465));
        var tank = new FluidHandlerItemStackSimple.SwapEmpty(LegacyComponents.fluidContent(stack), stack, new ItemStack(Items.BUCKET), 750);
        String answer = "read " + fluid(tank.getFluidInTank(0)) + " drained " + fluid(tank.drain(750, FluidAction.EXECUTE));
        return answer + " tag " + inTag(stack) + " container " + BuiltInRegistries.ITEM.getKey(tank.getContainer().getItem()).getPath();
    }

    private static String foreign() throws Exception {
        ItemStack stack = read(fixed(References.ITEM_STACK, TANK, 3465));
        DataComponentType<SimpleFluidContent> own = DataComponentType.<SimpleFluidContent>builder().persistent(SimpleFluidContent.CODEC).build();
        var tank = new FluidHandlerItemStack(() -> own, stack, 1000);
        String answer = "read " + fluid(tank.getFluidInTank(0));
        tank.fill(new FluidStack(Fluids.LAVA, 300), FluidAction.EXECUTE);
        return answer + " filled " + fluid(tank.getFluidInTank(0)) + " tag " + inTag(stack);
    }

    private static final UUID BONUS = UUID.fromString("0f1e2d3c-4b5a-4678-9abc-def012345678"), SLOWNESS = UUID.fromString("7107de5e-7ce8-4030-940e-514c1f160890");

    private static String ints(UUID id) {
        return "[I;" + (int) (id.getMostSignificantBits() >> 32) + "," + (int) id.getMostSignificantBits() + "," + (int) (id.getLeastSignificantBits() >> 32) + ","
                + (int) id.getLeastSignificantBits() + "]";
    }

    private static String modifier(UUID id, String name, String amount) {
        return "{UUID:" + ints(id) + ",Name:\"" + name + "\",Amount:" + amount + "d,Operation:0}";
    }

    /** The attribute of a player's data after the upgrade. */
    private static AttributeInstance health(int from, String modifier) throws Exception {
        CompoundTag now = fixed(References.PLAYER, "{Attributes:[{Name:\"minecraft:generic.max_health\",Base:20.0d,Modifiers:[" + modifier + "]}]}", from);
        return load(now.getList("attributes", Tag.TAG_COMPOUND).getCompound(0));
    }

    private static AttributeInstance load(CompoundTag saved) {
        AttributeInstance health = new AttributeInstance(Attributes.MAX_HEALTH, a -> {});
        health.load(saved);
        return health;
    }

    private static String value(AttributeInstance a) {
        return String.format(Locale.ROOT, "%.0f/%d", a.getValue(), a.getModifiers().size());
    }

    private static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADD_VALUE;

    private static String modifier(int from) throws Exception {
        AttributeInstance health = health(from, modifier(BONUS, "A bonus", "4.0"));
        AttributeModifier found = HolderCompat.getModifier(health, BONUS);
        String answer = "old " + value(health) + " found " + (found != null && found.amount() == 4) + " has " + health.hasModifier(HolderCompat.modifierId(BONUS));
        // the mod's way to change it
        HolderCompat.removeModifier(health, BONUS);
        answer += " removed " + value(health);
        health.addPermanentModifier(HolderCompat.newModifier(BONUS, "A bonus", 6, ADD));
        health = load(health.save());
        answer += " added " + value(health);
        HolderCompat.removeModifier(health, BONUS);
        return answer + " removed " + value(load(health.save()));
    }

    /** Effects that were active when the world was saved: the mod's took the UUID of the game's slowness. */
    private static String effects(int from) throws Exception {
        AttributeInstance mods = health(from, modifier(SLOWNESS, "effect.test.frost 1", "-4.0")), games = health(from, modifier(SLOWNESS, "effect.minecraft.slowness 0", "-4.0"));
        String answer = "mod " + value(mods);
        mods.removeModifier(HolderCompat.modifierId(SLOWNESS));
        answer += " ended " + value(mods) + " game " + value(games);
        games.removeModifier(ResourceLocation.withDefaultNamespace("effect.slowness"));
        return answer + " ended " + value(games);
    }

    private static String itemModifier(int from) throws Exception {
        ItemStack stack = read(fixed(References.ITEM_STACK, "{id:\"minecraft:stick\",Count:1b,tag:{AttributeModifiers:[{AttributeName:\"minecraft:generic.armor\",Name:\"x\",Amount:2.0d,"
                + "Operation:0,UUID:" + ints(BONUS) + "}]}}", from));
        CompoundTag tag = ItemStackNbt.getTag(stack).getList("AttributeModifiers", Tag.TAG_COMPOUND).getCompound(0);
        return "same " + tag.getUUID("UUID").equals(BONUS) + " " + tag.getDouble("Amount");
    }

    private static String doubled() throws Exception {
        CompoundTag saved = health(3465, modifier(BONUS, "A bonus", "4.0")).save();
        CompoundTag second = new AttributeModifier(HolderCompat.modifierId(BONUS), 6, ADD).save();
        saved.getList("modifiers", Tag.TAG_COMPOUND).add(second);
        return value(load(saved));
    }

    private static String unasked() throws Exception {
        AttributeInstance health = health(3465, modifier(BONUS, "A bonus", "4.0"));
        health.addPermanentModifier(HolderCompat.newModifier(BONUS, "A bonus", 6, ADD));
        String answer = value(health);
        health.addOrUpdateTransientModifier(HolderCompat.newModifier(BONUS, "A bonus", 7, ADD));
        return answer + " " + value(health);
    }

    /** The game takes the modifier of a stack away by the id the stack has, whoever asked for it in between. */
    private static String worn() {
        AttributeInstance health = new AttributeInstance(Attributes.MAX_HEALTH, a -> {});
        ResourceLocation id = ResourceLocation.withDefaultNamespace(BONUS.toString());
        health.addTransientModifier(new AttributeModifier(id, 4, ADD));
        String answer = value(health) + " found " + (HolderCompat.getModifier(health, BONUS) != null);
        health.removeModifier(id);
        return answer + " taken off " + value(health);
    }
}
