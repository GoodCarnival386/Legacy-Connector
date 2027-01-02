package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.concurrent.atomic.AtomicReference;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;
import org.junit.jupiter.api.Test;

/** A mod's own thread that the server thread started was in the server's thread group, so 1.12.2 called it the server. */
class SideOfStartedThreadsTest {
    @Test
    void aThreadOfTheServerThreadIsTheServer() throws InterruptedException {
        var side = new AtomicReference<Side>();
        Thread server = new Thread(() -> {
            FMLCommonHandler.instance().getEffectiveSide();
            Thread own = new Thread(() -> side.set(FMLCommonHandler.instance().getEffectiveSide()), "Preparation Thread");
            own.start();
            try {
                own.join();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }, "Server thread");
        server.start();
        server.join();
        assertEquals(Side.SERVER, side.get());
    }
}
