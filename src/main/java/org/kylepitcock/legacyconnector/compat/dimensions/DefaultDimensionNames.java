package org.kylepitcock.legacyconnector.compat.dimensions;

import java.util.List;

/**
 * The built-in dimension names that {@code dimensions.names = default} stands for ({@code core.DimensionNames}): {@code legacy mod id:dimension
 * id:name}, each mod's default dimension id, checked against its jar (registerDimension call or config default) or its registration in a
 * pack's log. A pack whose config moved a dimension adds an entry for the new id. Data only: removing an entry gives that dimension the
 * plain {@code legacyconnector:dim/<id>} key.
 */
public final class DefaultDimensionNames {
    public static final List<String> ENTRIES = List.of(
            "lotr:100:middle_earth", "lotr:101:utumno",
            "candycraftmod:23:candy_world", "candycraftmod:24:candy_void",
            "abyssalcraft:50:abyssal_wasteland", "abyssalcraft:51:dreadlands", "abyssalcraft:52:omothol", "abyssalcraft:53:dark_realm",
            "alfheim:-105:alfheim", "alfheim:-106:niflheim", "alfheim:-104:domains", "alfheim:-103:helheim",
            "shadowworld:-45:shadow", "shadowworld:-44:cookie", "shadowworld:-43:angel",
            "chromaticraft:60:chroma_dimension",
            "thaumcraft:-42:outer_lands",
            "thaumictinkerer:-19:bedrock",
            "thaumichorizons:69:pocket_plane",
            "eternalfrost:4:freezer",
            "twilightforest:7:twilight_forest",
            "atum:17:atum",
            "witchery:-37:spirit_world", "witchery:-38:torment", "witchery:-39:mirror",
            "extrautilities:-100:deep_dark", "extrautilities:-112:last_millenium");

    private DefaultDimensionNames() {}
}
