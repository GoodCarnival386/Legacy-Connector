package legacyconnector.v1_7_10.codechicken.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** A shortcut may be a modifier alone (a craft preview on CTRL): NEI's KeyManager then asks for that key only. */
class KeyNames1710Test {
    @Test
    void bothKeysOfAModifierCount() {
        for (int key : new int[] {29, 157, 219, 220}) assertEquals(1 << 25, NEIClientConfig.modifierOf(key));
        for (int key : new int[] {42, 54}) assertEquals(1 << 26, NEIClientConfig.modifierOf(key));
        for (int key : new int[] {56, 184}) assertEquals(1 << 27, NEIClientConfig.modifierOf(key));
        assertEquals(0, NEIClientConfig.modifierOf(30));
    }
}
