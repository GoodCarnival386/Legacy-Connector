package legacyconnector.v1_7_10.codechicken.lib.vec;

/** CodeChickenLib's answer to {@code inverse()} of a transformation that has none. */
public class IrreversibleTransformationException extends RuntimeException {
    public ITransformation<?, ?> t;

    public IrreversibleTransformationException(ITransformation<?, ?> t) {
        this.t = t;
    }

    @Override
    public String getMessage() {
        return "The following transformation is irreversible:\n" + t;
    }
}
