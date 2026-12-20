package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Predicate;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import org.junit.jupiter.api.Test;

/**
 * A 1.18.2 type predicate ({@code type -> type == MY_POI}) handed to a PoiManager query, which tests holders since 1.19: wrapped, it is given the type;
 * unwrapped, the mod's lambda cast the holder to PoiType (ClassCastException ticking every animal in the ATM 7 client run, Blue Skies).
 */
class PoiTypePredicate1182Test {
    @Test
    void theModsTypePredicateIsGivenTheType() {
        PoiType trough = new PoiType(Set.of(), 1, 1);
        PoiType other = new PoiType(Set.of(), 1, 1);
        Predicate<PoiType> modPredicate = type -> type == trough;   // the cast to PoiType is in the lambda's bridge, as in the mod
        Predicate<Holder<PoiType>> wrapped = PoiTypes1182.holderTest(modPredicate);
        assertTrue(wrapped.test(Holder.direct(trough)));
        assertFalse(wrapped.test(Holder.direct(other)));
    }
}
