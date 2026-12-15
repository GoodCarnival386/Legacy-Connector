package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Map;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * 1.16 to 1.19.2's {@code BlockStateParser}: a parser object over a reader ({@code new BlockStateParser(reader, forTesting).parse(nbt)}, then the
 * getters). 1.19.3 made it static ({@code parseForBlock}/{@code parseForTesting}), which this runs over the built-in block registry. A tag result
 * ({@code #tag[...]}, only when {@code forTesting}) leaves the state null.
 */
public class BlockStateParser1192 {
    private final StringReader reader;
    private final boolean forTesting;
    private BlockState state;
    private Map<Property<?>, Comparable<?>> properties = Map.of();
    private CompoundTag nbt;

    public BlockStateParser1192(StringReader reader, boolean forTesting) {
        this.reader = reader;
        this.forTesting = forTesting;
    }

    public BlockStateParser1192 parse(boolean allowNbt) throws CommandSyntaxException {
        var lookup = BuiltInRegistries.BLOCK.asLookup();
        if (forTesting) {
            var either = BlockStateParser.parseForTesting(lookup, reader, allowNbt);
            either.ifLeft(this::take);
            either.ifRight(tag -> nbt = tag.nbt());
        } else {
            take(BlockStateParser.parseForBlock(lookup, reader, allowNbt));
        }
        return this;
    }

    private void take(BlockStateParser.BlockResult result) {
        state = result.blockState();
        properties = result.properties();
        nbt = result.nbt();
    }

    public BlockState getState() {
        return state;
    }

    public Map<Property<?>, Comparable<?>> getProperties() {
        return properties;
    }

    public CompoundTag getNbt() {
        return nbt;
    }

    /** 1.16's static {@code BlockStateParser.serialize(state)}. */
    public static String serialize(BlockState state) {
        return BlockStateParser.serialize(state);
    }
}
