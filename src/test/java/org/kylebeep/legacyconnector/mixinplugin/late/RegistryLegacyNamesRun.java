package org.kylebeep.legacyconnector.mixinplugin.late;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ItemStackNbt;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyItemStackCodec;

/** {@link RegistryLegacyNamesMixinTest}'s process, whose {@code Registry} has the mixin. */
public final class RegistryLegacyNamesRun {
    private RegistryLegacyNamesRun() {}

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        GameForTests.boot();
        try (PrintStream out = new PrintStream(new FileOutputStream(args[0]), true)) {
            out.println("hosted: " + Forge1201Runtime.needed());
            StringBuilder unregistered = new StringBuilder(), changed = new StringBuilder(), unknown = new StringBuilder();
            for (Registry<?> each : BuiltInRegistries.REGISTRY) {
                Registry<Object> registry = (Registry<Object>) each;
                String name = registry.key().location().toString();
                Codec<Object> codec = registry.byNameCodec();
                if (codec.encodeStart(NbtOps.INSTANCE, new Object()).result().isPresent()) unregistered.append(' ').append(name);
                for (Object value : registry) {
                    var written = codec.encodeStart(NbtOps.INSTANCE, value).result();
                    if (written.isEmpty() || codec.parse(NbtOps.INSTANCE, written.get()).result().orElse(null) != value) changed.append(' ').append(name).append('/').append(registry.getId(value));
                }
                Object none = codec.parse(NbtOps.INSTANCE, StringTag.valueOf("nomod:gone")).result().orElse(null);
                if (none != (registry instanceof DefaultedRegistry<Object> d ? d.get(d.getDefaultKey()) : null)) unknown.append(' ').append(name);
            }
            out.println("defaulted:" + List.of(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM, BuiltInRegistries.FLUID, BuiltInRegistries.ENTITY_TYPE).stream()
                    .map(r -> " " + r.key().location() + " " + (r instanceof DefaultedRegistry<?>)).collect(Collectors.joining()));
            out.println("unregistered written as an entry:" + orNone(unregistered));
            out.println("registered not itself again:" + orNone(changed));
            out.println("unknown name not the default:" + orNone(unknown));
            items(out);
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(3);
        }
        System.exit(0);
    }

    private static String orNone(StringBuilder found) {
        return found.isEmpty() ? " none" : found.toString();
    }

    private static void items(PrintStream out) throws Exception {
        OpenItemRegistry open = OpenItemRegistry.open();
        Item never = new Item(new Item.Properties());
        open.restore();
        Codec<ItemStack> codec = LegacyItemStackCodec.legacyCodec();
        ItemStack tagged = new ItemStack(never, 2), component = new ItemStack(never, 2);
        ItemStackNbt.getOrCreateTag(tagged).putInt("own", 7);
        component.set(DataComponents.MAX_STACK_SIZE, 16);
        out.println("item never registered: " + write(codec, new ItemStack(never)) + ", with a tag " + write(codec, tagged) + ", with a component " + write(codec, component));

        // a mod that looks at the answer keeps what it had
        CompoundTag data = TagParser.parseTag("{Stack:{id:\"minecraft:apple\",Count:5}}");
        result(codec, component).ifSuccess(t -> data.put("Stack", t));
        out.println("what the mod had saved: " + name(codec.parse(NbtOps.INSTANCE, data.get("Stack")).getOrThrow()));

        out.println("registered: " + write(codec, new ItemStack(net.minecraft.world.item.Items.APPLE, 5)));
        BuiltInRegistries.ITEM.addAlias(ResourceLocation.withDefaultNamespace("grass"), ResourceLocation.withDefaultNamespace("short_grass"));
        ItemStack renamed = codec.parse(NbtOps.INSTANCE, TagParser.parseTag("{id:\"minecraft:grass\",Count:3}")).getOrThrow();
        out.println("renamed: " + name(renamed) + " written " + ((CompoundTag) result(codec, renamed).getOrThrow()).getString("id"));
        out.println("empty: " + write(codec, ItemStack.EMPTY));
        Tag list = TagParser.parseTag("{L:[{id:\"minecraft:apple\",Count:1},{id:\"nomod:gone\",Count:4},{id:\"minecraft:stick\",Count:2}]}").get("L");
        out.println("a list with an unknown item: " + codec.listOf().parse(NbtOps.INSTANCE, list).result()
                .map(l -> l.stream().map(RegistryLegacyNamesRun::name).collect(Collectors.joining(", "))).orElse("error"));
    }

    /** What the codec answers; one that throws gives no answer to keep the old data by. */
    private static DataResult<Tag> result(Codec<ItemStack> codec, ItemStack stack) {
        return codec.encodeStart(NbtOps.INSTANCE, stack);
    }

    private static String write(Codec<ItemStack> codec, ItemStack stack) {
        try {
            return result(codec, stack).result().map(Tag::toString).orElse("error");
        } catch (RuntimeException e) {
            return "thrown " + e.getClass().getSimpleName();
        }
    }

    private static String name(ItemStack stack) {
        return stack.isEmpty() ? "none" : stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem());
    }
}
