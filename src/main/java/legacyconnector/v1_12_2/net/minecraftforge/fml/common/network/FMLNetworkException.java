package legacyconnector.v1_12_2.net.minecraftforge.fml.common.network;

public class FMLNetworkException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public FMLNetworkException(Exception cause) {
        super(cause);
    }

    public FMLNetworkException() {}

    public FMLNetworkException(String message) {
        super(message);
    }
}
