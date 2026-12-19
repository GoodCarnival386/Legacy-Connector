package org.kylepitcock.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** The successor chain of ended vertex builders (an armor model kept writing to the builder the buffer source ended, pack client run 42). */
class StaleBuildersTest {
    static final class B {
        B next;
        boolean building;

        B(boolean building) {
            this.building = building;
        }
    }

    private static B live(B b) {
        return StaleBuilders.live(b, x -> x.next, x -> x.building);
    }

    @Test
    void anEndedBuilderWritesToTheBuilderThatFollowedIt() {
        B ended = new B(false);
        B next = new B(true);
        ended.next = next;
        assertSame(next, live(ended));
    }

    @Test
    void theChainIsFollowedPastBatchesThatEndedToo() {
        B a = new B(false);
        B b = new B(false);
        B c = new B(true);
        a.next = b;
        b.next = c;
        assertSame(c, live(a));
    }

    @Test
    void noSuccessorOrACycleLeavesTheWriteAsItWas() {
        assertNull(live(new B(false)));
        B a = new B(false);
        B b = new B(false);
        a.next = b;
        b.next = a;
        assertNull(live(a));
    }
}
