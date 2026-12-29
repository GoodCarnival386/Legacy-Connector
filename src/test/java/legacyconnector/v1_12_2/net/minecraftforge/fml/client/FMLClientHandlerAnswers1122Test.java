package legacyconnector.v1_12_2.net.minecraftforge.fml.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import legacyconnector.v1_12_2.net.minecraft.network.INetHandler;
import legacyconnector.v1_12_2.net.minecraft.network.login.INetHandlerLoginServer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The client side of FML: where the saves are and which thread works off a packet. */
class FMLClientHandlerAnswers1122Test {
    @TempDir
    static Path gameDir;

    @BeforeAll
    static void bootstrap() {
        GameForTests.boot();
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir);
    }

    @Test
    void theSavesAreInTheGameFolder() throws Exception {
        assertEquals(FMLPaths.GAMEDIR.get().resolve("saves").toFile(), Allocated.of(FMLClientHandler.class).getSavesDirectory());
    }

    private static INetHandler handler(Class<? extends INetHandler> kind) {
        return kind.cast(Proxy.newProxyInstance(kind.getClassLoader(), new Class<?>[] {kind}, (proxy, method, args) -> null));
    }

    /** Every server side handler, the login one too, is worked off on the server's thread. */
    @Test
    void aLoginPacketOfAClientIsWorkedOffWhereItsPlayPacketsAre() throws Exception {
        var client = Allocated.of(FMLClientHandler.class);
        var play = client.getWorldThread(handler(INetHandlerPlayServer.class));
        var login = client.getWorldThread(handler(INetHandlerLoginServer.class));
        assertSame(play, login);
    }
}
